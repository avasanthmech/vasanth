package com.tamillive.tv.data.repo

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) { AUTO("Auto"), LIGHT("Light"), DARK("Dark") }
enum class AspectMode(val label: String) { FIT("Fit"), FILL("Fill"), STRETCH("Stretch") }
enum class BufferMode(val label: String, val hint: String) {
    FAST("Fast start", "Starts quickly, may rebuffer on weak networks"),
    BALANCED("Balanced", "Good for most connections"),
    STABLE("Stable", "Bigger buffer, fewer stalls on slow networks")
}

data class AppSettings(
    val theme: ThemeMode = ThemeMode.DARK,
    val language: String = "Tamil",
    val resumeLast: Boolean = false,
    val lastChannel: String = "",
    val hideDead: Boolean = true,
    /** Preferred max video height; -1 = Auto. */
    val quality: Int = -1,
    val aspect: AspectMode = AspectMode.FIT,
    val buffer: BufferMode = BufferMode.BALANCED,
    val autoFallback: Boolean = true,
    val lastSyncAt: Long = 0L
)

private val Context.dataStore by preferencesDataStore("tamil_tv_settings")

class SettingsRepository(private val context: Context) {
    object Keys {
        val THEME = stringPreferencesKey("theme")
        val LANGUAGE = stringPreferencesKey("language")
        val RESUME = booleanPreferencesKey("resume_last")
        val LAST_CHANNEL = stringPreferencesKey("last_channel")
        val HIDE_DEAD = booleanPreferencesKey("hide_dead")
        val QUALITY = intPreferencesKey("quality")
        val ASPECT = stringPreferencesKey("aspect")
        val BUFFER = stringPreferencesKey("buffer")
        val AUTO_FALLBACK = booleanPreferencesKey("auto_fallback")
        val LAST_SYNC = longPreferencesKey("last_sync")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            theme = p.enumOf(Keys.THEME, ThemeMode.DARK),
            language = p[Keys.LANGUAGE] ?: "Tamil",
            resumeLast = p[Keys.RESUME] ?: false,
            lastChannel = p[Keys.LAST_CHANNEL] ?: "",
            hideDead = p[Keys.HIDE_DEAD] ?: true,
            quality = p[Keys.QUALITY] ?: -1,
            aspect = p.enumOf(Keys.ASPECT, AspectMode.FIT),
            buffer = p.enumOf(Keys.BUFFER, BufferMode.BALANCED),
            autoFallback = p[Keys.AUTO_FALLBACK] ?: true,
            lastSyncAt = p[Keys.LAST_SYNC] ?: 0L
        )
    }

    suspend fun <T> set(key: Preferences.Key<T>, value: T) {
        context.dataStore.edit { it[key] = value }
    }

    suspend fun setEnum(key: Preferences.Key<String>, value: Enum<*>) = set(key, value.name)

    private inline fun <reified E : Enum<E>> Preferences.enumOf(key: Preferences.Key<String>, default: E): E =
        this[key]?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
}
