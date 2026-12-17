package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ReaderTextScale(val label: String, val multiplier: Float, val webZoomPercent: Int) {
    SMALL("Small", 0.9f, 90),
    NORMAL("Normal", 1.0f, 100),
    LARGE("Large", 1.18f, 118),
    XLARGE("Extra Large", 1.35f, 135)
}

enum class LaunchTab {
    PORTAL,
    HEADLINES
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val readerTextScale: ReaderTextScale = ReaderTextScale.NORMAL,
    val launchTab: LaunchTab = LaunchTab.PORTAL
)

private val Context.yalarasanDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "yalarasan_preferences"
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val READER_TEXT_SCALE = stringPreferencesKey("reader_text_scale")
        val LAUNCH_TAB = stringPreferencesKey("launch_tab")
    }

    val preferencesFlow: Flow<UserPreferences> = context.yalarasanDataStore.data.map { prefs ->
        val theme = prefs[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        val scale = prefs[Keys.READER_TEXT_SCALE]?.let {
            runCatching { ReaderTextScale.valueOf(it) }.getOrNull()
        } ?: ReaderTextScale.NORMAL
        val tab = prefs[Keys.LAUNCH_TAB]?.let { runCatching { LaunchTab.valueOf(it) }.getOrNull() }
            ?: LaunchTab.PORTAL
        UserPreferences(
            themeMode = theme,
            readerTextScale = scale,
            launchTab = tab
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.yalarasanDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setReaderTextScale(scale: ReaderTextScale) {
        context.yalarasanDataStore.edit { it[Keys.READER_TEXT_SCALE] = scale.name }
    }

    suspend fun setLaunchTab(tab: LaunchTab) {
        context.yalarasanDataStore.edit { it[Keys.LAUNCH_TAB] = tab.name }
    }
}
