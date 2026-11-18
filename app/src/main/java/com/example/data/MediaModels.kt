package com.example.data

import kotlinx.serialization.Serializable
import java.util.Locale

@Serializable
enum class MediaType {
    AUDIO,
    VIDEO
}

@Serializable
enum class RepeatModeOption {
    OFF,
    ALL,
    ONE
}

@Serializable
enum class VideoScaleMode {
    FIT,
    CROP,
    STRETCH
}

enum class QueueFilter {
    ALL,
    AUDIO,
    VIDEO
}

enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    PLAYING,
    PAUSED,
    STOPPED,
    ENDED
}

@Serializable
data class MediaTrack(
    val id: String,
    val uriString: String,
    val title: String,
    val displayName: String,
    val artist: String? = null,
    val album: String? = null,
    val mimeType: String? = null,
    val mediaType: MediaType = MediaType.AUDIO,
    val durationMs: Long = 0L,
    val fileSizeBytes: Long = 0L,
    val videoWidth: Int = 0,
    val videoHeight: Int = 0,
    val addedAtEpochMs: Long = System.currentTimeMillis()
) {
    val hasResolution: Boolean
        get() = videoWidth > 0 && videoHeight > 0

    val resolutionLabel: String?
        get() = if (hasResolution) "${videoWidth} × ${videoHeight}" else null

    val shortFormatLabel: String
        get() {
            val fromMime = mimeType
                ?.substringAfter('/')
                ?.substringBefore(';')
                ?.replace("x-", "")
                ?.replace("mpeg", "MP3")
                ?.uppercase(Locale.US)
            if (!fromMime.isNullOrBlank() && fromMime != "*") return fromMime
            val ext = displayName.substringAfterLast('.', "").uppercase(Locale.US)
            return ext.ifBlank { mediaType.name }
        }
}

object MediaFormatters {
    fun formatDuration(durationMs: Long): String {
        val clamped = durationMs.coerceAtLeast(0L)
        val totalSeconds = clamped / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "--"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatSpeed(speed: Float): String {
        return if (speed == speed.toInt().toFloat()) {
            String.format(Locale.US, "%.1fx", speed)
        } else {
            String.format(Locale.US, "%.2fx", speed).trimEnd('0')
        }
    }
}
