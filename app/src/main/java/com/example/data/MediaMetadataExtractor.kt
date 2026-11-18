package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.UUID

class MediaMetadataExtractor(private val context: Context) {

    suspend fun extractTrack(uri: Uri): MediaTrack = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "Media File"
        var fileSize = 0L

        runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        fileSize = cursor.getLong(sizeIdx)
                    }
                }
            }
        }

        val resolvedMime = runCatching { resolver.getType(uri) }.getOrNull()
        var titleFromTags: String? = null
        var artist: String? = null
        var album: String? = null
        var durationMs = 0L
        var videoWidth = 0
        var videoHeight = 0
        var hasVideoTrack = false
        var retrieverMime: String? = null

        val retriever = MediaMetadataRetriever()
        runCatching {
            retriever.setDataSource(context, uri)
            titleFromTags = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST)
            album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(0L) ?: 0L
            videoWidth = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            videoHeight = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0
            hasVideoTrack = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO)
                ?.equals("yes", ignoreCase = true) == true
            retrieverMime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
        }
        runCatching { retriever.release() }

        val finalMime = resolvedMime ?: retrieverMime
        val mediaType = detectMediaType(
            mimeType = finalMime,
            displayName = displayName,
            hasVideoTrack = hasVideoTrack || (videoWidth > 0 && videoHeight > 0)
        )

        val fallbackTitle = displayName.substringBeforeLast('.').ifBlank { displayName }
        val cleanTitle = titleFromTags?.trim()?.takeIf { it.isNotEmpty() } ?: fallbackTitle

        MediaTrack(
            id = UUID.randomUUID().toString(),
            uriString = uri.toString(),
            title = cleanTitle,
            displayName = displayName,
            artist = artist?.trim()?.takeIf { it.isNotEmpty() },
            album = album?.trim()?.takeIf { it.isNotEmpty() },
            mimeType = finalMime,
            mediaType = mediaType,
            durationMs = durationMs,
            fileSizeBytes = fileSize,
            videoWidth = videoWidth,
            videoHeight = videoHeight
        )
    }

    suspend fun extractArtwork(uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val bitmap = runCatching {
            retriever.setDataSource(context, uri)
            val embedded = retriever.embeddedPicture
            if (embedded != null && embedded.isNotEmpty()) {
                BitmapFactory.decodeByteArray(embedded, 0, embedded.size)
            } else {
                null
            }
        }.getOrNull()
        runCatching { retriever.release() }
        bitmap
    }

    private fun detectMediaType(
        mimeType: String?,
        displayName: String,
        hasVideoTrack: Boolean
    ): MediaType {
        if (hasVideoTrack) return MediaType.VIDEO
        if (mimeType?.startsWith("video/", ignoreCase = true) == true) return MediaType.VIDEO
        if (mimeType?.startsWith("audio/", ignoreCase = true) == true) return MediaType.AUDIO
        val ext = displayName.substringAfterLast('.', "").lowercase(Locale.US)
        return if (ext in VIDEO_EXTENSIONS) MediaType.VIDEO else MediaType.AUDIO
    }

    companion object {
        private val VIDEO_EXTENSIONS = setOf(
            "mp4", "mkv", "webm", "mov", "avi", "3gp", "m4v", "ts", "flv", "wmv"
        )
    }
}
