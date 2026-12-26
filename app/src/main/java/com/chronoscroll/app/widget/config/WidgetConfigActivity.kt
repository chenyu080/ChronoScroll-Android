package com.chronoscroll.app.widget.config

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.chronoscroll.app.ChronoScrollApplication
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.ui.theme.ChronoScrollTheme
import com.chronoscroll.app.widget.receiver.Board4x2WidgetReceiver
import com.chronoscroll.app.widget.receiver.Focus2x2WidgetReceiver
import com.chronoscroll.app.widget.receiver.Ruler4x1WidgetReceiver
import com.chronoscroll.app.widget.receiver.Strip2x1WidgetReceiver

class WidgetConfigActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        val resultIntent = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        setResult(RESULT_CANCELED, resultIntent)

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val sizeType = inferWidgetSizeType(appWidgetId)
        val container = (application as ChronoScrollApplication).container

        setContent {
            val prefs by container.preferencesDataStore.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
            ChronoScrollTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.dynamicColorEnabled
            ) {
                val vm: WidgetConfigViewModel = viewModel(
                    factory = WidgetConfigViewModel.Factory(container, appWidgetId, sizeType)
                )
                WidgetConfigScreen(
                    viewModel = vm,
                    onCancel = { finish() },
                    onSaved = {
                        setResult(RESULT_OK, resultIntent)
                        finish()
                    }
                )
            }
        }
    }

    private fun inferWidgetSizeType(appWidgetId: Int): WidgetSizeType {
        val explicit = intent?.getStringExtra(EXTRA_WIDGET_SIZE_TYPE)
        if (explicit != null) {
            WidgetSizeType.entries.firstOrNull { it.name == explicit }?.let { return it }
        }
        val info = AppWidgetManager.getInstance(this).getAppWidgetInfo(appWidgetId)
        val className = info?.provider?.className.orEmpty()
        return when {
            className.endsWith(Strip2x1WidgetReceiver::class.java.simpleName) -> WidgetSizeType.STRIP_2X1
            className.endsWith(Focus2x2WidgetReceiver::class.java.simpleName) -> WidgetSizeType.FOCUS_2X2
            className.endsWith(Ruler4x1WidgetReceiver::class.java.simpleName) -> WidgetSizeType.RULER_4X1
            className.endsWith(Board4x2WidgetReceiver::class.java.simpleName) -> WidgetSizeType.BOARD_4X2
            else -> WidgetSizeType.FOCUS_2X2
        }
    }

    companion object {
        const val EXTRA_WIDGET_SIZE_TYPE = "extra_widget_size_type"
    }
}
