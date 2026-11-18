package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MediaFormatters
import com.example.data.RepeatModeOption
import com.example.ui.theme.MonoTimecodeStyle

private val SPEED_OPTIONS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@Composable
fun PlaybackControlsPanel(
    isPlaying: Boolean,
    currentPositionMs: Long,
    durationMs: Long,
    volume: Float,
    isMuted: Boolean,
    playbackSpeed: Float,
    repeatMode: RepeatModeOption,
    shuffleEnabled: Boolean,
    hasMultipleItems: Boolean,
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
    onShowDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubFraction by remember { mutableFloatStateOf(0f) }
    var speedMenuExpanded by remember { mutableStateOf(false) }

    val safeDuration = durationMs.coerceAtLeast(1L)
    val sliderValue = if (isScrubbing) {
        scrubFraction
    } else if (durationMs > 0L) {
        (currentPositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val displayPositionMs = if (isScrubbing && durationMs > 0L) {
        (scrubFraction * safeDuration).toLong()
    } else {
        currentPositionMs
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(24.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Timeline Seek Bar & Tabular Timecodes
            Slider(
                value = sliderValue,
                enabled = durationMs > 0L,
                onValueChange = { fraction ->
                    isScrubbing = true
                    scrubFraction = fraction
                },
                onValueChangeFinished = {
                    isScrubbing = false
                    if (durationMs > 0L) {
                        onSeekTo((scrubFraction * safeDuration).toLong())
                    }
                },
                colors = SliderDefaults.colors(
                    thumbColor = colorScheme.primary,
                    activeTrackColor = colorScheme.primary,
                    inactiveTrackColor = colorScheme.surfaceVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("playback_seek_slider")
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = MediaFormatters.formatDuration(displayPositionMs),
                    style = MonoTimecodeStyle,
                    color = colorScheme.onSurface
                )
                Text(
                    text = MediaFormatters.formatDuration(durationMs),
                    style = MonoTimecodeStyle,
                    color = colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary Transport Deck: Previous, Rewind 10s, Play/Pause, Stop, Forward 10s, Next
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPrevious,
                    enabled = hasMultipleItems || currentPositionMs > 0L,
                    modifier = Modifier.testTag("control_previous_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipPrevious,
                        contentDescription = stringResource(R.string.control_previous),
                        tint = colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = { onSeekRelative(-10_000L) },
                    modifier = Modifier.testTag("control_rewind_10_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Replay10,
                        contentDescription = stringResource(R.string.control_seek_back),
                        tint = colorScheme.onSurface
                    )
                }

                // Primary Play / Pause button
                Surface(
                    onClick = onTogglePlayPause,
                    shape = CircleShape,
                    color = colorScheme.primary,
                    contentColor = colorScheme.onPrimary,
                    modifier = Modifier
                        .size(62.dp)
                        .testTag("control_play_pause_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) {
                                stringResource(R.string.control_pause)
                            } else {
                                stringResource(R.string.control_play)
                            },
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }

                // Explicit Stop button (core feature from README)
                Surface(
                    onClick = onStop,
                    shape = CircleShape,
                    color = colorScheme.surfaceVariant,
                    contentColor = colorScheme.onSurface,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("control_stop_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = stringResource(R.string.control_stop),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                IconButton(
                    onClick = { onSeekRelative(10_000L) },
                    modifier = Modifier.testTag("control_forward_10_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Forward10,
                        contentDescription = stringResource(R.string.control_seek_forward),
                        tint = colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = onNext,
                    enabled = hasMultipleItems,
                    modifier = Modifier.testTag("control_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = stringResource(R.string.control_next),
                        tint = if (hasMultipleItems) colorScheme.onSurface else colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Secondary Row: Volume Slider + Mute + Shuffle + Repeat + Speed + File Info
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("control_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = if (isMuted) {
                            stringResource(R.string.control_unmute)
                        } else {
                            stringResource(R.string.control_mute)
                        },
                        tint = if (isMuted) colorScheme.error else colorScheme.onSurfaceVariant
                    )
                }

                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = colorScheme.secondary,
                        activeTrackColor = colorScheme.secondary,
                        inactiveTrackColor = colorScheme.outline
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("control_volume_slider")
                )

                IconButton(
                    onClick = onToggleShuffle,
                    modifier = Modifier.testTag("control_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = stringResource(R.string.control_shuffle),
                        tint = if (shuffleEnabled) colorScheme.primary else colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onCycleRepeat,
                    modifier = Modifier.testTag("control_repeat_button")
                ) {
                    Icon(
                        imageVector = if (repeatMode == RepeatModeOption.ONE) {
                            Icons.Rounded.RepeatOne
                        } else {
                            Icons.Rounded.Repeat
                        },
                        contentDescription = when (repeatMode) {
                            RepeatModeOption.OFF -> stringResource(R.string.control_repeat_off)
                            RepeatModeOption.ALL -> stringResource(R.string.control_repeat_all)
                            RepeatModeOption.ONE -> stringResource(R.string.control_repeat_one)
                        },
                        tint = if (repeatMode != RepeatModeOption.OFF) {
                            colorScheme.primary
                        } else {
                            colorScheme.onSurfaceVariant
                        }
                    )
                }

                Box {
                    Surface(
                        onClick = { speedMenuExpanded = true },
                        shape = RoundedCornerShape(10.dp),
                        color = if (playbackSpeed != 1.0f) {
                            colorScheme.primaryContainer
                        } else {
                            colorScheme.surface
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("control_speed_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = stringResource(R.string.control_speed),
                                tint = if (playbackSpeed != 1.0f) {
                                    colorScheme.onPrimaryContainer
                                } else {
                                    colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = MediaFormatters.formatSpeed(playbackSpeed),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (playbackSpeed != 1.0f) {
                                    colorScheme.onPrimaryContainer
                                } else {
                                    colorScheme.onSurface
                                }
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = speedMenuExpanded,
                        onDismissRequest = { speedMenuExpanded = false }
                    ) {
                        SPEED_OPTIONS.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = MediaFormatters.formatSpeed(option),
                                        style = MonoTimecodeStyle,
                                        color = if (option == playbackSpeed) {
                                            colorScheme.primary
                                        } else {
                                            colorScheme.onSurface
                                        }
                                    )
                                },
                                onClick = {
                                    speedMenuExpanded = false
                                    onSpeedSelected(option)
                                }
                            )
                        }
                    }
                }

                IconButton(
                    onClick = onShowDetails,
                    modifier = Modifier.testTag("control_details_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = stringResource(R.string.control_file_info),
                        tint = colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
