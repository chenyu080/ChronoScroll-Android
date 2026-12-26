package com.chronoscroll.app.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.domain.model.SortMode
import com.chronoscroll.app.domain.model.ThemeMode
import com.chronoscroll.app.domain.model.ViewDensity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.chronoScrollDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "chronoscroll_prefs"
)

class UserPreferencesDataStore(context: Context) {

    private val dataStore = context.applicationContext.chronoScrollDataStore

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val DEFAULT_INCLUDE_START_DAY = booleanPreferencesKey("default_include_start_day")
        val VIEW_DENSITY = stringPreferencesKey("view_density")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val GLOBAL_BG_MODE = stringPreferencesKey("global_bg_mode")
        val GLOBAL_BG_COLOR_ARGB = longPreferencesKey("global_bg_color_argb")
        val GLOBAL_BG_IMAGE_PATH = stringPreferencesKey("global_bg_image_path")
        val GLOBAL_BG_SCRIM_OPACITY = floatPreferencesKey("global_bg_scrim_opacity")
        val GLOBAL_BG_BLUR_RADIUS = floatPreferencesKey("global_bg_blur_radius")
        val HOME_CARD_OPACITY = floatPreferencesKey("home_card_opacity")
        val SHOW_PER_TIMER_BG_ON_HOME = booleanPreferencesKey("show_per_timer_bg_on_home")
    }

    val preferencesFlow: Flow<UserPreferences> = dataStore.data.map { prefs ->
        UserPreferences(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { raw -> ThemeMode.entries.firstOrNull { it.name == raw } }
                ?: ThemeMode.LIGHT,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
            defaultIncludeStartDay = prefs[Keys.DEFAULT_INCLUDE_START_DAY] ?: false,
            viewDensity = prefs[Keys.VIEW_DENSITY]
                ?.let { raw -> ViewDensity.entries.firstOrNull { it.name == raw } }
                ?: ViewDensity.COMFORTABLE_CARD,
            sortMode = prefs[Keys.SORT_MODE]
                ?.let { raw -> SortMode.entries.firstOrNull { it.name == raw } }
                ?: SortMode.SMART_DEFAULT,
            globalBgMode = prefs[Keys.GLOBAL_BG_MODE]
                ?.let { raw -> GlobalBackgroundMode.entries.firstOrNull { it.name == raw } }
                ?: GlobalBackgroundMode.SOLID_COLOR,
            globalBgColorArgb = prefs[Keys.GLOBAL_BG_COLOR_ARGB] ?: 0xFFFAF9F6L,
            globalBgImagePath = prefs[Keys.GLOBAL_BG_IMAGE_PATH]?.takeIf { it.isNotBlank() },
            globalBgScrimOpacity = (prefs[Keys.GLOBAL_BG_SCRIM_OPACITY] ?: 0.35f).coerceIn(0f, 1f),
            globalBgBlurRadius = (prefs[Keys.GLOBAL_BG_BLUR_RADIUS] ?: 0f).coerceIn(0f, 25f),
            homeCardOpacity = (prefs[Keys.HOME_CARD_OPACITY] ?: 0.78f).coerceIn(0.50f, 0.95f),
            showPerTimerBgOnHome = prefs[Keys.SHOW_PER_TIMER_BG_ON_HOME] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    suspend fun setDefaultIncludeStartDay(include: Boolean) {
        dataStore.edit { it[Keys.DEFAULT_INCLUDE_START_DAY] = include }
    }

    suspend fun setViewDensity(density: ViewDensity) {
        dataStore.edit { it[Keys.VIEW_DENSITY] = density.name }
    }

    suspend fun setSortMode(mode: SortMode) {
        dataStore.edit { it[Keys.SORT_MODE] = mode.name }
    }

    suspend fun updateGlobalBackground(
        mode: GlobalBackgroundMode,
        colorArgb: Long,
        imagePath: String?,
        scrimOpacity: Float,
        blurRadius: Float
    ) {
        dataStore.edit {
            it[Keys.GLOBAL_BG_MODE] = mode.name
            it[Keys.GLOBAL_BG_COLOR_ARGB] = colorArgb
            if (imagePath.isNullOrBlank()) {
                it.remove(Keys.GLOBAL_BG_IMAGE_PATH)
            } else {
                it[Keys.GLOBAL_BG_IMAGE_PATH] = imagePath
            }
            it[Keys.GLOBAL_BG_SCRIM_OPACITY] = scrimOpacity.coerceIn(0f, 1f)
            it[Keys.GLOBAL_BG_BLUR_RADIUS] = blurRadius.coerceIn(0f, 25f)
        }
    }

    suspend fun setHomeCardOpacity(opacity: Float) {
        dataStore.edit { it[Keys.HOME_CARD_OPACITY] = opacity.coerceIn(0.50f, 0.95f) }
    }

    suspend fun setShowPerTimerBgOnHome(show: Boolean) {
        dataStore.edit { it[Keys.SHOW_PER_TIMER_BG_ON_HOME] = show }
    }

    suspend fun replaceAll(prefs: UserPreferences) {
        dataStore.edit {
            it[Keys.THEME_MODE] = prefs.themeMode.name
            it[Keys.DYNAMIC_COLOR_ENABLED] = prefs.dynamicColorEnabled
            it[Keys.DEFAULT_INCLUDE_START_DAY] = prefs.defaultIncludeStartDay
            it[Keys.VIEW_DENSITY] = prefs.viewDensity.name
            it[Keys.SORT_MODE] = prefs.sortMode.name
            it[Keys.GLOBAL_BG_MODE] = prefs.globalBgMode.name
            it[Keys.GLOBAL_BG_COLOR_ARGB] = prefs.globalBgColorArgb
            if (prefs.globalBgImagePath.isNullOrBlank()) {
                it.remove(Keys.GLOBAL_BG_IMAGE_PATH)
            } else {
                it[Keys.GLOBAL_BG_IMAGE_PATH] = prefs.globalBgImagePath
            }
            it[Keys.GLOBAL_BG_SCRIM_OPACITY] = prefs.globalBgScrimOpacity.coerceIn(0f, 1f)
            it[Keys.GLOBAL_BG_BLUR_RADIUS] = prefs.globalBgBlurRadius.coerceIn(0f, 25f)
            it[Keys.HOME_CARD_OPACITY] = prefs.homeCardOpacity.coerceIn(0.50f, 0.95f)
            it[Keys.SHOW_PER_TIMER_BG_ON_HOME] = prefs.showPerTimerBgOnHome
        }
    }
}
