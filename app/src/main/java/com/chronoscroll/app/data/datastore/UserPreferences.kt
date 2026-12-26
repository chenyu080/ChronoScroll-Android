package com.chronoscroll.app.data.datastore

import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.domain.model.SortMode
import com.chronoscroll.app.domain.model.ThemeMode
import com.chronoscroll.app.domain.model.ViewDensity

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val dynamicColorEnabled: Boolean = false,
    val defaultIncludeStartDay: Boolean = false,
    val viewDensity: ViewDensity = ViewDensity.COMFORTABLE_CARD,
    val sortMode: SortMode = SortMode.SMART_DEFAULT,
    val globalBgMode: GlobalBackgroundMode = GlobalBackgroundMode.SOLID_COLOR,
    val globalBgColorArgb: Long = 0xFFFAF9F6L,
    val globalBgImagePath: String? = null,
    val globalBgScrimOpacity: Float = 0.35f,
    val globalBgBlurRadius: Float = 0f,
    val homeCardOpacity: Float = 0.78f,
    val showPerTimerBgOnHome: Boolean = true
)
