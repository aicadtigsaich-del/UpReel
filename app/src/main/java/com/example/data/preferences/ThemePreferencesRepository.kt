package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "upreel_settings")

data class ThemeWallpaperConfig(
    val uri: String = "",
    val mediaType: String = "", // "", "image", or "video"
    val dimAlpha: Float = 0.34f
)

data class AppSettingsConfig(
    val language: String = "English",
    val region: String = "United States",
    val pushLikes: Boolean = true,
    val pushComments: Boolean = true,
    val pushFollows: Boolean = true,
    val pushMessages: Boolean = true,
    val animatedThumbnails: Boolean = true,
    val hideLocationInfo: Boolean = false,
    val bestFanIds: Set<String> = emptySet()
)

class ThemePreferencesRepository(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val wallpaperUriKey = stringPreferencesKey("theme_wallpaper_uri")
    private val wallpaperMediaTypeKey = stringPreferencesKey("theme_wallpaper_media_type")
    private val wallpaperDimAlphaKey = floatPreferencesKey("theme_wallpaper_dim_alpha")

    private val languageKey = stringPreferencesKey("app_language")
    private val regionKey = stringPreferencesKey("app_region")
    private val pushLikesKey = booleanPreferencesKey("push_likes")
    private val pushCommentsKey = booleanPreferencesKey("push_comments")
    private val pushFollowsKey = booleanPreferencesKey("push_follows")
    private val pushMessagesKey = booleanPreferencesKey("push_messages")
    private val animatedThumbnailsKey = booleanPreferencesKey("animated_thumbnails")
    private val hideLocationInfoKey = booleanPreferencesKey("hide_location_info")
    private val bestFanIdsKey = stringSetPreferencesKey("best_fan_ids")

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[darkModeKey] ?: true
    }

    val themeWallpaperFlow: Flow<ThemeWallpaperConfig> = context.dataStore.data.map { prefs ->
        ThemeWallpaperConfig(
            uri = prefs[wallpaperUriKey].orEmpty(),
            mediaType = prefs[wallpaperMediaTypeKey].orEmpty(),
            dimAlpha = (prefs[wallpaperDimAlphaKey] ?: 0.34f).coerceIn(0.10f, 0.82f)
        )
    }

    val appSettingsFlow: Flow<AppSettingsConfig> = context.dataStore.data.map { prefs ->
        AppSettingsConfig(
            language = prefs[languageKey] ?: "English",
            region = prefs[regionKey] ?: "United States",
            pushLikes = prefs[pushLikesKey] ?: true,
            pushComments = prefs[pushCommentsKey] ?: true,
            pushFollows = prefs[pushFollowsKey] ?: true,
            pushMessages = prefs[pushMessagesKey] ?: true,
            animatedThumbnails = prefs[animatedThumbnailsKey] ?: true,
            hideLocationInfo = prefs[hideLocationInfoKey] ?: false,
            bestFanIds = prefs[bestFanIdsKey] ?: emptySet()
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[darkModeKey] = enabled
        }
    }

    suspend fun setThemeWallpaper(uri: String, mediaType: String) {
        context.dataStore.edit { prefs ->
            prefs[wallpaperUriKey] = uri
            prefs[wallpaperMediaTypeKey] = if (mediaType == "video") "video" else "image"
        }
    }

    suspend fun setThemeWallpaperDim(dimAlpha: Float) {
        context.dataStore.edit { prefs ->
            prefs[wallpaperDimAlphaKey] = dimAlpha.coerceIn(0.10f, 0.82f)
        }
    }

    suspend fun clearThemeWallpaper() {
        context.dataStore.edit { prefs ->
            prefs[wallpaperUriKey] = ""
            prefs[wallpaperMediaTypeKey] = ""
            prefs[wallpaperDimAlphaKey] = 0.34f
        }
    }

    suspend fun setLanguage(language: String) {
        context.dataStore.edit { prefs -> prefs[languageKey] = language }
    }

    suspend fun setRegion(region: String) {
        context.dataStore.edit { prefs -> prefs[regionKey] = region }
    }

    suspend fun setPushNotificationPreferences(
        likes: Boolean,
        comments: Boolean,
        follows: Boolean,
        messages: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[pushLikesKey] = likes
            prefs[pushCommentsKey] = comments
            prefs[pushFollowsKey] = follows
            prefs[pushMessagesKey] = messages
        }
    }

    suspend fun setAnimatedThumbnails(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[animatedThumbnailsKey] = enabled }
    }

    suspend fun setHideLocationInfo(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[hideLocationInfoKey] = enabled }
    }

    suspend fun toggleBestFan(userId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[bestFanIdsKey] ?: emptySet()
            prefs[bestFanIdsKey] = if (userId in current) current - userId else current + userId
        }
    }
}
