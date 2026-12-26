package com.chronoscroll.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.ui.background.ContrastUtils
import com.chronoscroll.app.ui.background.hasActiveGlobalPhoto
import com.chronoscroll.app.ui.navigation.ChronoScrollNavHost
import com.chronoscroll.app.ui.theme.ChronoScrollTheme
import com.chronoscroll.app.ui.theme.ChronoTheme
import com.chronoscroll.app.widget.glance.WidgetIntentExtras

class MainActivity : ComponentActivity() {

    private val pendingOpenRequest = mutableStateOf<Pair<Long, Long>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractTimerId(intent)?.let { id ->
            pendingOpenRequest.value = id to System.nanoTime()
        }

        val appContainer = (application as ChronoScrollApplication).container
        setContent {
            val prefs by appContainer.preferencesDataStore.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            val openRequest by pendingOpenRequest
            var isHomeRoute by remember { mutableStateOf(true) }

            ChronoScrollTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColorEnabled
            ) {
                val isDark = ChronoTheme.colors.isDark
                val useDarkSystemBarBg = if (isHomeRoute) {
                    isDark ||
                        hasActiveGlobalPhoto(prefs) ||
                        (prefs.globalBgMode == GlobalBackgroundMode.SOLID_COLOR &&
                            ContrastUtils.isDarkColor(prefs.globalBgColorArgb))
                } else {
                    isDark
                }
                LaunchedEffect(useDarkSystemBarBg) {
                    val style = if (useDarkSystemBarBg) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                    enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                }

                ChronoScrollNavHost(
                    container = appContainer,
                    pendingOpenRequest = openRequest,
                    onPendingTimerHandled = { pendingOpenRequest.value = null },
                    onIsHomeRouteChange = { isHomeRoute = it }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTimerId(intent)?.let { id ->
            pendingOpenRequest.value = id to System.nanoTime()
        }
    }

    private fun extractTimerId(intent: Intent?): Long? {
        val raw = intent?.getLongExtra(WidgetIntentExtras.EXTRA_OPEN_TIMER_ID, -1L) ?: -1L
        return raw.takeIf { it > 0L }
    }
}
