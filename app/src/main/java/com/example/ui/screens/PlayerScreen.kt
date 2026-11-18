package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.example.R
import com.example.data.MediaTrack
import com.example.data.MediaType
import com.example.data.QueueFilter
import com.example.ui.components.AudioVisualizerStage
import com.example.ui.components.MediaDetailsSheet
import com.example.ui.components.PlaybackControlsPanel
import com.example.ui.components.VideoStage
import com.example.viewmodel.PlaybackErrorState
import com.example.viewmodel.PlayerUiState

@Composable
fun PlayerScreen(
    player: Player,
    uiState: PlayerUiState,
    isExpandedWidth: Boolean,
    onOpenAnyMedia: () -> Unit,
    onOpenAudioFiles: () -> Unit,
    onPickVideo: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleVideoScale: () -> Unit,
    onToggleImmersive: () -> Unit,
    onExitImmersive: () -> Unit,
    onShowDetails: (Boolean) -> Unit,
    onDismissError: () -> Unit,
    onSelectTrack: (String) -> Unit,
    onRemoveTrack: (String) -> Unit,
    onClearQueue: () -> Unit,
    onFilterSelected: (QueueFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTrack = uiState.currentTrack

    // Exit immersive video cleanly on system back gesture
    BackHandler(enabled = uiState.isImmersiveVideo) {
        onExitImmersive()
    }

    if (uiState.isImmersiveVideo && activeTrack != null && activeTrack.mediaType == MediaType.VIDEO) {
        VideoStage(
            player = player,
            track = activeTrack,
            isPlaying = uiState.isPlaying,
            playbackStatus = uiState.playbackStatus,
            currentPositionMs = uiState.currentPositionMs,
            durationMs = uiState.effectiveDurationMs,
            videoScaleMode = uiState.videoScaleMode,
            keepScreenOn = uiState.keepScreenOn,
            isImmersive = true,
            onTogglePlayPause = onTogglePlayPause,
            onStop = onStop,
            onSeekTo = onSeekTo,
            onSeekRelative = onSeekRelative,
            onCycleScaleMode = onCycleVideoScale,
            onToggleImmersive = onToggleImmersive,
            modifier = Modifier.fillMaxSize()
        )
        return
    }

    if (isExpandedWidth) {
        Row(modifier = modifier.fillMaxSize()) {
            PlayerPrimaryPane(
                player = player,
                uiState = uiState,
                onOpenAnyMedia = onOpenAnyMedia,
                onOpenAudioFiles = onOpenAudioFiles,
                onPickVideo = onPickVideo,
                onTogglePlayPause = onTogglePlayPause,
                onStop = onStop,
                onSeekTo = onSeekTo,
                onSeekRelative = onSeekRelative,
                onPrevious = onPrevious,
                onNext = onNext,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
                onSpeedSelected = onSpeedSelected,
                onCycleRepeat = onCycleRepeat,
                onToggleShuffle = onToggleShuffle,
                onCycleVideoScale = onCycleVideoScale,
                onToggleImmersive = onToggleImmersive,
                onShowDetails = { onShowDetails(true) },
                onDismissError = onDismissError,
                modifier = Modifier
                    .weight(1.35f)
                    .fillMaxHeight()
            )
            VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            QueuePanelContent(
                uiState = uiState,
                onSelectTrack = onSelectTrack,
                onRemoveTrack = onRemoveTrack,
                onClearQueue = onClearQueue,
                onFilterSelected = onFilterSelected,
                onOpenAnyMedia = onOpenAnyMedia,
                onPickVideo = onPickVideo,
                modifier = Modifier
                    .weight(0.95f)
                    .fillMaxHeight()
            )
        }
    } else {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            PlayerPrimaryPane(
                player = player,
                uiState = uiState,
                onOpenAnyMedia = onOpenAnyMedia,
                onOpenAudioFiles = onOpenAudioFiles,
                onPickVideo = onPickVideo,
                onTogglePlayPause = onTogglePlayPause,
                onStop = onStop,
                onSeekTo = onSeekTo,
                onSeekRelative = onSeekRelative,
                onPrevious = onPrevious,
                onNext = onNext,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
                onSpeedSelected = onSpeedSelected,
                onCycleRepeat = onCycleRepeat,
                onToggleShuffle = onToggleShuffle,
                onCycleVideoScale = onCycleVideoScale,
                onToggleImmersive = onToggleImmersive,
                onShowDetails = { onShowDetails(true) },
                onDismissError = onDismissError,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            )
        }
    }

    if (uiState.showDetailsSheet && activeTrack != null) {
        MediaDetailsSheet(
            track = activeTrack,
            effectiveDurationMs = uiState.effectiveDurationMs,
            onDismiss = { onShowDetails(false) }
        )
    }
}

@Composable
private fun PlayerPrimaryPane(
    player: Player,
    uiState: PlayerUiState,
    onOpenAnyMedia: () -> Unit,
    onOpenAudioFiles: () -> Unit,
    onPickVideo: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onToggleMute: () -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleVideoScale: () -> Unit,
    onToggleImmersive: () -> Unit,
    onShowDetails: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val track = uiState.currentTrack

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Brand Header + Quick Open File Action
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            FilledTonalButton(
                onClick = onOpenAnyMedia,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("header_open_files_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.action_open_media_files))
            }
        }

        if (uiState.isLoadingFiles) {
            LinearProgressIndicator(
                color = colorScheme.primary,
                trackColor = colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(4.dp))
            )
        }

        // Error Banner
        AnimatedVisibility(visible = uiState.errorState is PlaybackErrorState.Error) {
            val error = uiState.errorState as? PlaybackErrorState.Error
            if (error != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = colorScheme.onErrorContainer
                        )
                        Text(
                            text = error.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onDismissError,
                            modifier = Modifier.testTag("error_dismiss_button")
                        ) {
                            Text(
                                text = stringResource(R.string.error_dismiss),
                                color = colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }
        }

        if (track == null) {
            EmptyPlayerStage(
                onOpenAnyMedia = onOpenAnyMedia,
                onOpenAudioFiles = onOpenAudioFiles,
                onPickVideo = onPickVideo
            )
        } else {
            ActiveMediaStage(
                player = player,
                track = track,
                uiState = uiState,
                onTogglePlayPause = onTogglePlayPause,
                onStop = onStop,
                onSeekTo = onSeekTo,
                onSeekRelative = onSeekRelative,
                onCycleVideoScale = onCycleVideoScale,
                onToggleImmersive = onToggleImmersive
            )

            // Track Title & Metadata Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colorScheme.onBackground,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.testTag("active_track_title")
                )
                val metaLine = buildList {
                    add(track.artist ?: stringResource(R.string.unknown_artist))
                    add(track.shortFormatLabel)
                    track.resolutionLabel?.let { add(it) }
                }.joinToString(" · ")
                Text(
                    text = metaLine,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            PlaybackControlsPanel(
                isPlaying = uiState.isPlaying,
                currentPositionMs = uiState.currentPositionMs,
                durationMs = uiState.effectiveDurationMs,
                volume = uiState.volume,
                isMuted = uiState.isMuted,
                playbackSpeed = uiState.playbackSpeed,
                repeatMode = uiState.repeatMode,
                shuffleEnabled = uiState.shuffleEnabled,
                hasMultipleItems = uiState.queue.size > 1,
                onTogglePlayPause = onTogglePlayPause,
                onStop = onStop,
                onSeekTo = onSeekTo,
                onSeekRelative = onSeekRelative,
                onPrevious = onPrevious,
                onNext = onNext,
                onVolumeChange = onVolumeChange,
                onToggleMute = onToggleMute,
                onSpeedSelected = onSpeedSelected,
                onCycleRepeat = onCycleRepeat,
                onToggleShuffle = onToggleShuffle,
                onShowDetails = onShowDetails
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ActiveMediaStage(
    player: Player,
    track: MediaTrack,
    uiState: PlayerUiState,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSeekRelative: (Long) -> Unit,
    onCycleVideoScale: () -> Unit,
    onToggleImmersive: () -> Unit
) {
    if (track.mediaType == MediaType.VIDEO) {
        VideoStage(
            player = player,
            track = track,
            isPlaying = uiState.isPlaying,
            playbackStatus = uiState.playbackStatus,
            currentPositionMs = uiState.currentPositionMs,
            durationMs = uiState.effectiveDurationMs,
            videoScaleMode = uiState.videoScaleMode,
            keepScreenOn = uiState.keepScreenOn,
            isImmersive = false,
            onTogglePlayPause = onTogglePlayPause,
            onStop = onStop,
            onSeekTo = onSeekTo,
            onSeekRelative = onSeekRelative,
            onCycleScaleMode = onCycleVideoScale,
            onToggleImmersive = onToggleImmersive,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 10f)
                .heightIn(min = 210.dp, max = 380.dp)
        )
    } else {
        AudioVisualizerStage(
            track = track,
            artwork = uiState.currentArtwork,
            isPlaying = uiState.isPlaying,
            playbackStatus = uiState.playbackStatus,
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
        )
    }
}

@Composable
private fun EmptyPlayerStage(
    onOpenAnyMedia: () -> Unit,
    onOpenAudioFiles: () -> Unit,
    onPickVideo: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(28.dp))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Studio Visual Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_player_backdrop_1795044028225),
                    contentDescription = stringResource(R.string.cd_artwork_backdrop),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    colorScheme.background.copy(alpha = 0.15f),
                                    colorScheme.surface.copy(alpha = 0.96f)
                                )
                            )
                        )
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = colorScheme.primaryContainer.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 20.dp, bottom = 12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.empty_stage_eyebrow),
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.empty_stage_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.empty_stage_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onOpenAnyMedia,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("empty_open_files_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_open_media_files),
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenAudioFiles,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("empty_open_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AudioFile,
                            contentDescription = null,
                            tint = colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.action_open_audio))
                    }

                    OutlinedButton(
                        onClick = onPickVideo,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("empty_pick_video_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VideoLibrary,
                            contentDescription = null,
                            tint = colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.action_pick_video))
                    }
                }
            }
        }
    }
}
