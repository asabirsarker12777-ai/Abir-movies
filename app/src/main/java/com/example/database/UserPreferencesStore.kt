package com.example.database

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.api.ApiEndpointConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore by preferencesDataStore(name = "abir_movies_prefs")

data class LocalUserPreferences(
    val apiBaseUrl: String = ApiEndpointConfig.DEFAULT_BASE_URL,
    val preferredLanguage: String = "en",
    val defaultQuality: String = "AUTO",
    val subtitlesEnabled: Boolean = true,
    val autoPlayNextEpisode: Boolean = true,
    val appearanceMode: String = "OBSIDIAN_DARK"
)

class UserPreferencesStore(private val context: Context) {

    private object Keys {
        val API_BASE_URL = stringPreferencesKey("api_base_url")
        val PREFERRED_LANGUAGE = stringPreferencesKey("preferred_language")
        val DEFAULT_QUALITY = stringPreferencesKey("default_quality")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val AUTO_PLAY_NEXT = booleanPreferencesKey("auto_play_next")
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
    }

    val preferencesFlow: Flow<LocalUserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        val rawStoredUrl = prefs[Keys.API_BASE_URL].orEmpty()
        val resolvedUrl = if (ApiEndpointConfig.validateHttpsServerUrl(rawStoredUrl) == null) {
            ApiEndpointConfig.normalizeUrl(rawStoredUrl)
        } else {
            ApiEndpointConfig.DEFAULT_BASE_URL
        }
        LocalUserPreferences(
            apiBaseUrl = resolvedUrl,
            preferredLanguage = prefs[Keys.PREFERRED_LANGUAGE] ?: "en",
            defaultQuality = prefs[Keys.DEFAULT_QUALITY] ?: "AUTO",
            subtitlesEnabled = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            autoPlayNextEpisode = prefs[Keys.AUTO_PLAY_NEXT] ?: true,
            appearanceMode = prefs[Keys.APPEARANCE_MODE] ?: "OBSIDIAN_DARK"
        )
    }

    suspend fun setApiBaseUrl(url: String) {
        val normalized = ApiEndpointConfig.normalizeUrl(url)
        if (ApiEndpointConfig.validateHttpsServerUrl(normalized) != null) return
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.API_BASE_URL] = normalized
        }
    }

    suspend fun setPreferredLanguage(languageCode: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.PREFERRED_LANGUAGE] = languageCode.take(16).ifBlank { "en" }
        }
    }

    suspend fun setDefaultQuality(quality: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_QUALITY] = quality
        }
    }

    suspend fun setSubtitlesEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.SUBTITLES_ENABLED] = enabled
        }
    }

    suspend fun setAutoPlayNextEpisode(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.AUTO_PLAY_NEXT] = enabled
        }
    }

    suspend fun setAppearanceMode(mode: String) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.APPEARANCE_MODE] = mode
        }
    }
}
