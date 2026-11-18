package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.MediaMetadataExtractor
import com.example.data.MediaTrack
import com.example.data.MediaType
import com.example.data.PlaybackStatus
import com.example.data.PlayerPreferencesRepository
import com.example.data.QueueFilter
import com.example.data.RepeatModeOption
import com.example.data.VideoScaleMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MediaPlayerViewModel(application: Application) : AndroidViewModel(application) {

    private val metadataExtractor = MediaMetadataExtractor(application)
    private val preferencesRepository = PlayerPreferencesRepository(application)
    private val artworkCache = mutableMapOf<String, Bitmap?>()

    private val exoPlayer: ExoPlayer = ExoPlayer.Builder(application)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build(),
            true
        )
        .setHandleAudioBecomingNoisy(true)
        .build()

    val player: Player
        get() = exoPlayer

    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    private var positionTickerJob: Job? = null
    private var lastNonZeroVolume: Float = 1.0f
    private var explicitlyStopped: Boolean = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                explicitlyStopped = false
            }
            syncPlaybackSnapshot()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_READY) {
                val playerDuration = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                if (playerDuration != null) {
                    updateCurrentTrackDurationIfMissing(playerDuration)
                }
            }
            syncPlaybackSnapshot()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val newIndex = exoPlayer.currentMediaItemIndex
            val queue = _uiState.value.queue
            if (newIndex in queue.indices) {
                _uiState.update {
                    it.copy(
                        currentTrackIndex = newIndex,
                        currentPositionMs = 0L,
                        durationMs = exoPlayer.duration.takeIf { d -> d > 0L && d != C.TIME_UNSET }
                            ?: queue[newIndex].durationMs,
                        errorState = PlaybackErrorState.None
                    )
                }
                loadArtworkForTrack(queue[newIndex])
            }
            syncPlaybackSnapshot()
        }

        override fun onVideoSizeChanged(videoSize: androidx.media3.common.VideoSize) {
            if (videoSize.width > 0 && videoSize.height > 0) {
                val idx = _uiState.value.currentTrackIndex
                _uiState.update { state ->
                    if (idx in state.queue.indices) {
                        val updated = state.queue.toMutableList()
                        val item = updated[idx]
                        updated[idx] = item.copy(
                            mediaType = MediaType.VIDEO,
                            videoWidth = videoSize.width,
                            videoHeight = videoSize.height
                        )
                        state.copy(queue = updated)
                    } else {
                        state
                    }
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val currentTitle = _uiState.value.currentTrack?.title
            val detail = error.localizedMessage?.takeIf { it.isNotBlank() }
                ?: "Unable to play this local media file."
            _uiState.update {
                it.copy(
                    isPlaying = false,
                    playbackStatus = PlaybackStatus.IDLE,
                    errorState = PlaybackErrorState.Error(
                        message = detail,
                        trackTitle = currentTitle
                    )
                )
            }
        }
    }

    init {
        exoPlayer.addListener(playerListener)
        restorePreferencesAndQueue()
        startPositionTicker()
    }

    private fun restorePreferencesAndQueue() {
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            lastNonZeroVolume = if (prefs.volume > 0f) prefs.volume else 1.0f

            exoPlayer.volume = prefs.volume
            exoPlayer.playbackParameters = PlaybackParameters(prefs.playbackSpeed)
            exoPlayer.repeatMode = prefs.repeatMode.toPlayerRepeatMode()
            exoPlayer.shuffleModeEnabled = prefs.shuffleEnabled

            val accessibleQueue = withContext(Dispatchers.IO) {
                val resolver = getApplication<Application>().contentResolver
                prefs.savedQueue.filter { track ->
                    runCatching {
                        val uri = Uri.parse(track.uriString)
                        resolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
                    }.getOrDefault(false)
                }
            }

            _uiState.update {
                it.copy(
                    volume = prefs.volume,
                    isMuted = prefs.volume <= 0.001f,
                    playbackSpeed = prefs.playbackSpeed,
                    repeatMode = prefs.repeatMode,
                    shuffleEnabled = prefs.shuffleEnabled,
                    videoScaleMode = prefs.videoScaleMode,
                    keepScreenOn = prefs.keepScreenOn,
                    queue = accessibleQueue,
                    currentTrackIndex = if (accessibleQueue.isNotEmpty()) 0 else -1
                )
            }

            if (accessibleQueue.isNotEmpty()) {
                val mediaItems = accessibleQueue.map { track ->
                    MediaItem.Builder()
                        .setMediaId(track.id)
                        .setUri(Uri.parse(track.uriString))
                        .build()
                }
                exoPlayer.setMediaItems(mediaItems, 0, 0L)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = false
                loadArtworkForTrack(accessibleQueue.first())
            } else if (prefs.savedQueue.isNotEmpty()) {
                preferencesRepository.saveQueue(emptyList())
            }
        }
    }

    private fun startPositionTicker() {
        positionTickerJob?.cancel()
        positionTickerJob = viewModelScope.launch {
            while (isActive) {
                if (_uiState.value.hasMediaLoaded && !explicitlyStopped) {
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    val dur = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET }
                        ?: _uiState.value.effectiveDurationMs
                    val buffered = exoPlayer.bufferedPosition.coerceAtLeast(0L)
                    _uiState.update { state ->
                        if (state.currentPositionMs != pos ||
                            state.durationMs != dur ||
                            state.bufferedPositionMs != buffered
                        ) {
                            state.copy(
                                currentPositionMs = pos,
                                durationMs = dur,
                                bufferedPositionMs = buffered
                            )
                        } else {
                            state
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    fun loadMediaUris(uris: List<Uri>, replaceQueue: Boolean = false) {
        if (uris.isEmpty()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingFiles = true, errorState = PlaybackErrorState.None) }

            val resolver = getApplication<Application>().contentResolver
            uris.forEach { uri ->
                runCatching {
                    resolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
            }

            val extractedTracks = uris.map { uri -> metadataExtractor.extractTrack(uri) }
            val existingQueue = if (replaceQueue) emptyList() else _uiState.value.queue
            val startIndex = existingQueue.size
            val updatedQueue = existingQueue + extractedTracks

            explicitlyStopped = false

            if (replaceQueue || existingQueue.isEmpty()) {
                val items = updatedQueue.map { track ->
                    MediaItem.Builder()
                        .setMediaId(track.id)
                        .setUri(Uri.parse(track.uriString))
                        .build()
                }
                exoPlayer.setMediaItems(items, 0, 0L)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
            } else {
                val newItems = extractedTracks.map { track ->
                    MediaItem.Builder()
                        .setMediaId(track.id)
                        .setUri(Uri.parse(track.uriString))
                        .build()
                }
                exoPlayer.addMediaItems(newItems)
                exoPlayer.seekTo(startIndex, 0L)
                exoPlayer.prepare()
                exoPlayer.playWhenReady = true
            }

            val activeIndex = if (replaceQueue || existingQueue.isEmpty()) 0 else startIndex
            val activeTrack = updatedQueue[activeIndex]

            _uiState.update {
                it.copy(
                    queue = updatedQueue,
                    currentTrackIndex = activeIndex,
                    currentPositionMs = 0L,
                    durationMs = activeTrack.durationMs,
                    isLoadingFiles = false,
                    errorState = PlaybackErrorState.None
                )
            }

            loadArtworkForTrack(activeTrack)
            preferencesRepository.saveQueue(updatedQueue)
            syncPlaybackSnapshot()
        }
    }

    fun togglePlayPause() {
        val state = _uiState.value
        if (!state.hasMediaLoaded) return

        if (exoPlayer.isPlaying) {
            exoPlayer.pause()
        } else {
            explicitlyStopped = false
            when (exoPlayer.playbackState) {
                Player.STATE_IDLE -> {
                    rebuildPlayerQueueAndPlay(state.currentTrackIndex.coerceAtLeast(0))
                }
                Player.STATE_ENDED -> {
                    exoPlayer.seekTo(0L)
                    exoPlayer.play()
                }
                else -> {
                    exoPlayer.play()
                }
            }
        }
        syncPlaybackSnapshot()
    }

    fun stopPlayback() {
        if (!_uiState.value.hasMediaLoaded) return
        explicitlyStopped = true
        exoPlayer.playWhenReady = false
        exoPlayer.pause()
        exoPlayer.seekTo(0L)
        exoPlayer.stop()
        _uiState.update {
            it.copy(
                isPlaying = false,
                playbackStatus = PlaybackStatus.STOPPED,
                currentPositionMs = 0L,
                isImmersiveVideo = false
            )
        }
    }

    fun seekTo(positionMs: Long) {
        val state = _uiState.value
        if (!state.hasMediaLoaded) return
        val maxDuration = state.effectiveDurationMs
        val clamped = if (maxDuration > 0L) positionMs.coerceIn(0L, maxDuration) else positionMs.coerceAtLeast(0L)

        if (exoPlayer.playbackState == Player.STATE_IDLE) {
            explicitlyStopped = false
            rebuildPlayerQueueAndPlay(state.currentTrackIndex.coerceAtLeast(0), startPositionMs = clamped, autoPlay = false)
        } else {
            exoPlayer.seekTo(clamped)
        }
        _uiState.update { it.copy(currentPositionMs = clamped) }
    }

    fun seekRelative(deltaMs: Long) {
        val target = (_uiState.value.currentPositionMs + deltaMs).coerceAtLeast(0L)
        seekTo(target)
    }

    fun skipToNext() {
        val queue = _uiState.value.queue
        if (queue.isEmpty()) return
        explicitlyStopped = false
        if (exoPlayer.playbackState == Player.STATE_IDLE) {
            val nextIdx = (_uiState.value.currentTrackIndex + 1) % queue.size
            rebuildPlayerQueueAndPlay(nextIdx)
            return
        }
        if (exoPlayer.hasNextMediaItem()) {
            exoPlayer.seekToNextMediaItem()
            exoPlayer.play()
        } else {
            exoPlayer.seekTo(0, 0L)
            exoPlayer.play()
        }
        syncPlaybackSnapshot()
    }

    fun skipToPrevious() {
        val queue = _uiState.value.queue
        if (queue.isEmpty()) return
        explicitlyStopped = false
        if (exoPlayer.currentPosition > 3000L && exoPlayer.playbackState != Player.STATE_IDLE) {
            exoPlayer.seekTo(0L)
            _uiState.update { it.copy(currentPositionMs = 0L) }
            return
        }
        if (exoPlayer.playbackState == Player.STATE_IDLE) {
            val prevIdx = (_uiState.value.currentTrackIndex - 1 + queue.size) % queue.size
            rebuildPlayerQueueAndPlay(prevIdx)
            return
        }
        if (exoPlayer.hasPreviousMediaItem()) {
            exoPlayer.seekToPreviousMediaItem()
            exoPlayer.play()
        } else {
            exoPlayer.seekTo(queue.lastIndex, 0L)
            exoPlayer.play()
        }
        syncPlaybackSnapshot()
    }

    fun selectTrack(trackId: String) {
        val index = _uiState.value.queue.indexOfFirst { it.id == trackId }
        if (index < 0) return
        explicitlyStopped = false
        if (exoPlayer.playbackState == Player.STATE_IDLE || exoPlayer.mediaItemCount != _uiState.value.queue.size) {
            rebuildPlayerQueueAndPlay(index)
        } else {
            exoPlayer.seekTo(index, 0L)
            exoPlayer.prepare()
            exoPlayer.play()
        }
        val track = _uiState.value.queue[index]
        _uiState.update {
            it.copy(
                currentTrackIndex = index,
                currentPositionMs = 0L,
                durationMs = track.durationMs,
                errorState = PlaybackErrorState.None
            )
        }
        loadArtworkForTrack(track)
        syncPlaybackSnapshot()
    }

    fun removeTrack(trackId: String) {
        val state = _uiState.value
        val removeIdx = state.queue.indexOfFirst { it.id == trackId }
        if (removeIdx < 0) return

        val updatedQueue = state.queue.toMutableList().apply { removeAt(removeIdx) }
        val wasCurrent = removeIdx == state.currentTrackIndex

        if (updatedQueue.isEmpty()) {
            clearQueue()
            return
        }

        val newIndex = when {
            removeIdx < state.currentTrackIndex -> state.currentTrackIndex - 1
            wasCurrent -> removeIdx.coerceAtMost(updatedQueue.lastIndex)
            else -> state.currentTrackIndex
        }

        if (exoPlayer.mediaItemCount == state.queue.size) {
            exoPlayer.removeMediaItem(removeIdx)
        } else {
            rebuildPlayerQueueAndPlay(newIndex, autoPlay = state.isPlaying)
        }

        val nextTrack = updatedQueue.getOrNull(newIndex)
        _uiState.update {
            it.copy(
                queue = updatedQueue,
                currentTrackIndex = newIndex,
                durationMs = if (wasCurrent) nextTrack?.durationMs ?: 0L else it.durationMs,
                currentPositionMs = if (wasCurrent) 0L else it.currentPositionMs,
                isImmersiveVideo = if (nextTrack?.mediaType != MediaType.VIDEO) false else it.isImmersiveVideo
            )
        }
        if (wasCurrent && nextTrack != null) {
            loadArtworkForTrack(nextTrack)
        }
        viewModelScope.launch { preferencesRepository.saveQueue(updatedQueue) }
        syncPlaybackSnapshot()
    }

    fun clearQueue() {
        explicitlyStopped = false
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        _uiState.update {
            it.copy(
                queue = emptyList(),
                currentTrackIndex = -1,
                isPlaying = false,
                playbackStatus = PlaybackStatus.IDLE,
                currentPositionMs = 0L,
                durationMs = 0L,
                bufferedPositionMs = 0L,
                currentArtwork = null,
                isImmersiveVideo = false,
                showDetailsSheet = false,
                errorState = PlaybackErrorState.None
            )
        }
        viewModelScope.launch { preferencesRepository.saveQueue(emptyList()) }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (clamped > 0.001f) {
            lastNonZeroVolume = clamped
        }
        exoPlayer.volume = clamped
        _uiState.update {
            it.copy(volume = clamped, isMuted = clamped <= 0.001f)
        }
        viewModelScope.launch { preferencesRepository.setVolume(clamped) }
    }

    fun toggleMute() {
        val current = _uiState.value
        if (current.isMuted) {
            setVolume(lastNonZeroVolume.coerceIn(0.2f, 1.0f))
        } else {
            if (current.volume > 0.001f) {
                lastNonZeroVolume = current.volume
            }
            setVolume(0f)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        exoPlayer.playbackParameters = PlaybackParameters(clamped)
        _uiState.update { it.copy(playbackSpeed = clamped) }
        viewModelScope.launch { preferencesRepository.setPlaybackSpeed(clamped) }
    }

    fun cycleRepeatMode() {
        val next = when (_uiState.value.repeatMode) {
            RepeatModeOption.OFF -> RepeatModeOption.ALL
            RepeatModeOption.ALL -> RepeatModeOption.ONE
            RepeatModeOption.ONE -> RepeatModeOption.OFF
        }
        setRepeatMode(next)
    }

    fun setRepeatMode(mode: RepeatModeOption) {
        exoPlayer.repeatMode = mode.toPlayerRepeatMode()
        _uiState.update { it.copy(repeatMode = mode) }
        viewModelScope.launch { preferencesRepository.setRepeatMode(mode) }
    }

    fun toggleShuffle() {
        setShuffleEnabled(!_uiState.value.shuffleEnabled)
    }

    fun setShuffleEnabled(enabled: Boolean) {
        exoPlayer.shuffleModeEnabled = enabled
        _uiState.update { it.copy(shuffleEnabled = enabled) }
        viewModelScope.launch { preferencesRepository.setShuffleEnabled(enabled) }
    }

    fun cycleVideoScaleMode() {
        val next = when (_uiState.value.videoScaleMode) {
            VideoScaleMode.FIT -> VideoScaleMode.CROP
            VideoScaleMode.CROP -> VideoScaleMode.STRETCH
            VideoScaleMode.STRETCH -> VideoScaleMode.FIT
        }
        setVideoScaleMode(next)
    }

    fun setVideoScaleMode(mode: VideoScaleMode) {
        _uiState.update { it.copy(videoScaleMode = mode) }
        viewModelScope.launch { preferencesRepository.setVideoScaleMode(mode) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        _uiState.update { it.copy(keepScreenOn = enabled) }
        viewModelScope.launch { preferencesRepository.setKeepScreenOn(enabled) }
    }

    fun setQueueFilter(filter: QueueFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun toggleImmersiveVideo() {
        if (!_uiState.value.isCurrentVideo) return
        _uiState.update { it.copy(isImmersiveVideo = !it.isImmersiveVideo) }
    }

    fun exitImmersiveVideo() {
        _uiState.update { it.copy(isImmersiveVideo = false) }
    }

    fun setShowDetailsSheet(show: Boolean) {
        _uiState.update { it.copy(showDetailsSheet = show) }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorState = PlaybackErrorState.None) }
    }

    private fun rebuildPlayerQueueAndPlay(
        startIndex: Int,
        startPositionMs: Long = 0L,
        autoPlay: Boolean = true
    ) {
        val queue = _uiState.value.queue
        if (queue.isEmpty()) return
        val safeIdx = startIndex.coerceIn(0, queue.lastIndex)
        val items = queue.map { track ->
            MediaItem.Builder()
                .setMediaId(track.id)
                .setUri(Uri.parse(track.uriString))
                .build()
        }
        exoPlayer.setMediaItems(items, safeIdx, startPositionMs)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = autoPlay
    }

    private fun updateCurrentTrackDurationIfMissing(durationMs: Long) {
        val idx = _uiState.value.currentTrackIndex
        _uiState.update { state ->
            if (idx in state.queue.indices && state.queue[idx].durationMs <= 0L) {
                val updated = state.queue.toMutableList()
                updated[idx] = updated[idx].copy(durationMs = durationMs)
                state.copy(queue = updated, durationMs = durationMs)
            } else {
                state.copy(durationMs = durationMs)
            }
        }
    }

    private fun loadArtworkForTrack(track: MediaTrack) {
        val cached = artworkCache[track.uriString]
        if (artworkCache.containsKey(track.uriString)) {
            _uiState.update { it.copy(currentArtwork = cached) }
            return
        }
        viewModelScope.launch {
            val bitmap = metadataExtractor.extractArtwork(Uri.parse(track.uriString))
            artworkCache[track.uriString] = bitmap
            if (_uiState.value.currentTrack?.uriString == track.uriString) {
                _uiState.update { it.copy(currentArtwork = bitmap) }
            }
        }
    }

    private fun syncPlaybackSnapshot() {
        val status = when {
            explicitlyStopped -> PlaybackStatus.STOPPED
            exoPlayer.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            exoPlayer.playbackState == Player.STATE_ENDED -> PlaybackStatus.ENDED
            exoPlayer.isPlaying -> PlaybackStatus.PLAYING
            exoPlayer.playbackState == Player.STATE_READY -> PlaybackStatus.PAUSED
            else -> PlaybackStatus.IDLE
        }
        val duration = exoPlayer.duration.takeIf { it > 0L && it != C.TIME_UNSET }
            ?: _uiState.value.effectiveDurationMs
        val pos = if (explicitlyStopped) 0L else exoPlayer.currentPosition.coerceAtLeast(0L)

        _uiState.update {
            it.copy(
                isPlaying = exoPlayer.isPlaying,
                playbackStatus = status,
                currentPositionMs = pos,
                durationMs = duration
            )
        }
    }

    private fun RepeatModeOption.toPlayerRepeatMode(): Int = when (this) {
        RepeatModeOption.OFF -> Player.REPEAT_MODE_OFF
        RepeatModeOption.ALL -> Player.REPEAT_MODE_ALL
        RepeatModeOption.ONE -> Player.REPEAT_MODE_ONE
    }

    override fun onCleared() {
        positionTickerJob?.cancel()
        exoPlayer.removeListener(playerListener)
        exoPlayer.release()
        super.onCleared()
    }
}
