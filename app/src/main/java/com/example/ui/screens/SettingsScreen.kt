package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MediaFormatters
import com.example.data.RepeatModeOption
import com.example.data.VideoScaleMode
import com.example.ui.theme.MonoTimecodeStyle
import com.example.viewmodel.PlayerUiState
import kotlin.math.roundToInt

private val SETTINGS_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: PlayerUiState,
    onVolumeChange: (Float) -> Unit,
    onSpeedSelected: (Float) -> Unit,
    onVideoScaleSelected: (VideoScaleMode) -> Unit,
    onRepeatModeSelected: (RepeatModeOption) -> Unit,
    onShuffleChanged: (Boolean) -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colorScheme.onBackground
            )

            // Audio & Speed Card
            SettingsSectionCard(title = stringResource(R.string.settings_section_audio)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_volume_label),
                        style = MaterialTheme.typography.titleSmall,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = "${(uiState.volume * 100f).roundToInt()}%",
                        style = MonoTimecodeStyle,
                        color = colorScheme.primary
                    )
                }

                Slider(
                    value = uiState.volume,
                    onValueChange = onVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = colorScheme.primary,
                        activeTrackColor = colorScheme.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_volume_slider")
                )

                HorizontalDivider(color = colorScheme.outlineVariant)

                Text(
                    text = stringResource(R.string.settings_speed_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SETTINGS_SPEEDS.forEach { speed ->
                        FilterChip(
                            selected = uiState.playbackSpeed == speed,
                            onClick = { onSpeedSelected(speed) },
                            label = {
                                Text(
                                    text = MediaFormatters.formatSpeed(speed),
                                    style = MonoTimecodeStyle
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.primaryContainer,
                                selectedLabelColor = colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("settings_speed_${speed}")
                        )
                    }
                }
            }

            // Video Display Card
            SettingsSectionCard(title = stringResource(R.string.settings_section_video)) {
                Text(
                    text = stringResource(R.string.settings_aspect_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VideoScaleMode.entries.forEach { mode ->
                        val label = when (mode) {
                            VideoScaleMode.FIT -> stringResource(R.string.aspect_fit)
                            VideoScaleMode.CROP -> stringResource(R.string.aspect_crop)
                            VideoScaleMode.STRETCH -> stringResource(R.string.aspect_stretch)
                        }
                        FilterChip(
                            selected = uiState.videoScaleMode == mode,
                            onClick = { onVideoScaleSelected(mode) },
                            label = { Text(text = label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.secondaryContainer,
                                selectedLabelColor = colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("settings_scale_${mode.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = colorScheme.outlineVariant)

                ToggleSettingRow(
                    title = stringResource(R.string.settings_keep_screen_on_label),
                    description = stringResource(R.string.settings_keep_screen_on_desc),
                    checked = uiState.keepScreenOn,
                    onCheckedChange = onKeepScreenOnChanged,
                    testTag = "settings_keep_screen_switch"
                )
            }

            // Behavior Card
            SettingsSectionCard(title = stringResource(R.string.settings_section_behavior)) {
                Text(
                    text = stringResource(R.string.settings_repeat_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = colorScheme.onSurface
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RepeatModeOption.entries.forEach { mode ->
                        val label = when (mode) {
                            RepeatModeOption.OFF -> stringResource(R.string.control_repeat_off)
                            RepeatModeOption.ALL -> stringResource(R.string.control_repeat_all)
                            RepeatModeOption.ONE -> stringResource(R.string.control_repeat_one)
                        }
                        FilterChip(
                            selected = uiState.repeatMode == mode,
                            onClick = { onRepeatModeSelected(mode) },
                            label = { Text(text = label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colorScheme.primaryContainer,
                                selectedLabelColor = colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("settings_repeat_${mode.name.lowercase()}")
                        )
                    }
                }

                HorizontalDivider(color = colorScheme.outlineVariant)

                ToggleSettingRow(
                    title = stringResource(R.string.settings_shuffle_label),
                    description = stringResource(R.string.settings_shuffle_desc),
                    checked = uiState.shuffleEnabled,
                    onCheckedChange = onShuffleChanged,
                    testTag = "settings_shuffle_switch"
                )
            }

            // About Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.settings_about_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.settings_about_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, colorScheme.outlineVariant, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
