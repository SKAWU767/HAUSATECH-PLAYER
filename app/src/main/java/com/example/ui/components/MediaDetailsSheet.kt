package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MediaFormatters
import com.example.data.MediaTrack
import com.example.ui.theme.MonoTimecodeStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDetailsSheet(
    track: MediaTrack,
    effectiveDurationMs: Long,
    onDismiss: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.details_title),
                style = MaterialTheme.typography.headlineSmall,
                color = colorScheme.onSurface
            )

            HorizontalDivider(color = colorScheme.outlineVariant)

            DetailRow(
                label = stringResource(R.string.details_file_name),
                value = track.displayName
            )
            DetailRow(
                label = stringResource(R.string.details_type),
                value = "${track.mediaType.name} (${track.mimeType ?: track.shortFormatLabel})"
            )
            DetailRow(
                label = stringResource(R.string.details_duration),
                value = MediaFormatters.formatDuration(effectiveDurationMs),
                useMono = true
            )
            DetailRow(
                label = stringResource(R.string.details_size),
                value = MediaFormatters.formatFileSize(track.fileSizeBytes),
                useMono = true
            )
            if (track.resolutionLabel != null) {
                DetailRow(
                    label = stringResource(R.string.details_resolution),
                    value = track.resolutionLabel ?: "",
                    useMono = true
                )
            }
            if (!track.artist.isNullOrBlank()) {
                DetailRow(
                    label = stringResource(R.string.details_artist),
                    value = track.artist
                )
            }
            if (!track.album.isNullOrBlank()) {
                DetailRow(
                    label = stringResource(R.string.details_album),
                    value = track.album
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
    useMono: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 16.dp)
        )
        Text(
            text = value,
            style = if (useMono) MonoTimecodeStyle else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
