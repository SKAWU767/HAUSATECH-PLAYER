package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.playerDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hausatech_player_prefs"
)

data class PlayerPreferences(
    val volume: Float = 1.0f,
    val playbackSpeed: Float = 1.0f,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val shuffleEnabled: Boolean = false,
    val videoScaleMode: VideoScaleMode = VideoScaleMode.FIT,
    val keepScreenOn: Boolean = true,
    val savedQueue: List<MediaTrack> = emptyList()
)

class PlayerPreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val VOLUME = floatPreferencesKey("volume")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val VIDEO_SCALE_MODE = stringPreferencesKey("video_scale_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val SAVED_QUEUE = stringPreferencesKey("saved_queue")
    }

    val preferencesFlow: Flow<PlayerPreferences> = context.playerDataStore.data.map { prefs ->
        val repeatMode = prefs[Keys.REPEAT_MODE]
            ?.let { runCatching { RepeatModeOption.valueOf(it) }.getOrNull() }
            ?: RepeatModeOption.OFF

        val videoScaleMode = prefs[Keys.VIDEO_SCALE_MODE]
            ?.let { runCatching { VideoScaleMode.valueOf(it) }.getOrNull() }
            ?: VideoScaleMode.FIT

        val queue = prefs[Keys.SAVED_QUEUE]
            ?.takeIf { it.isNotBlank() }
            ?.let { raw -> runCatching { json.decodeFromString<List<MediaTrack>>(raw) }.getOrNull() }
            ?: emptyList()

        PlayerPreferences(
            volume = (prefs[Keys.VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            playbackSpeed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
            repeatMode = repeatMode,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            videoScaleMode = videoScaleMode,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
            savedQueue = queue
        )
    }

    suspend fun setVolume(volume: Float) {
        context.playerDataStore.edit { it[Keys.VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setPlaybackSpeed(speed: Float) {
        context.playerDataStore.edit { it[Keys.PLAYBACK_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setRepeatMode(mode: RepeatModeOption) {
        context.playerDataStore.edit { it[Keys.REPEAT_MODE] = mode.name }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.playerDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setVideoScaleMode(mode: VideoScaleMode) {
        context.playerDataStore.edit { it[Keys.VIDEO_SCALE_MODE] = mode.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.playerDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun saveQueue(queue: List<MediaTrack>) {
        val encoded = json.encodeToString(queue.take(50))
        context.playerDataStore.edit { it[Keys.SAVED_QUEUE] = encoded }
    }
}
