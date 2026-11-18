package com.example.viewmodel

import android.graphics.Bitmap
import com.example.data.MediaTrack
import com.example.data.MediaType
import com.example.data.PlaybackStatus
import com.example.data.QueueFilter
import com.example.data.RepeatModeOption
import com.example.data.VideoScaleMode

sealed interface PlaybackErrorState {
    data object None : PlaybackErrorState
    data class Error(val message: String, val trackTitle: String? = null) : PlaybackErrorState
}

data class PlayerUiState(
    val queue: List<MediaTrack> = emptyList(),
    val currentTrackIndex: Int = -1,
    val isPlaying: Boolean = false,
    val playbackStatus: PlaybackStatus = PlaybackStatus.IDLE,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val bufferedPositionMs: Long = 0L,
    val volume: Float = 1.0f,
    val isMuted: Boolean = false,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val shuffleEnabled: Boolean = false,
    val videoScaleMode: VideoScaleMode = VideoScaleMode.FIT,
    val keepScreenOn: Boolean = true,
    val selectedFilter: QueueFilter = QueueFilter.ALL,
    val isImmersiveVideo: Boolean = false,
    val currentArtwork: Bitmap? = null,
    val showDetailsSheet: Boolean = false,
    val isLoadingFiles: Boolean = false,
    val errorState: PlaybackErrorState = PlaybackErrorState.None
) {
    val currentTrack: MediaTrack?
        get() = queue.getOrNull(currentTrackIndex)

    val hasMediaLoaded: Boolean
        get() = currentTrack != null

    val isCurrentVideo: Boolean
        get() = currentTrack?.mediaType == MediaType.VIDEO

    val filteredQueue: List<MediaTrack>
        get() = when (selectedFilter) {
            QueueFilter.ALL -> queue
            QueueFilter.AUDIO -> queue.filter { it.mediaType == MediaType.AUDIO }
            QueueFilter.VIDEO -> queue.filter { it.mediaType == MediaType.VIDEO }
        }

    val effectiveDurationMs: Long
        get() = when {
            durationMs > 0L -> durationMs
            (currentTrack?.durationMs ?: 0L) > 0L -> currentTrack?.durationMs ?: 0L
            else -> 0L
        }
}
