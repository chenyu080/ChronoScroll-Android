package com.chronoscroll.app.widget.glance

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.widget.receiver.Board4x2WidgetReceiver
import com.chronoscroll.app.widget.receiver.Focus2x2WidgetReceiver
import com.chronoscroll.app.widget.receiver.Ruler4x1WidgetReceiver
import com.chronoscroll.app.widget.receiver.Strip2x1WidgetReceiver

object WidgetUpdateHelper {

    private fun widgetDescriptorForAppWidgetId(
        context: Context,
        appWidgetId: Int
    ): Pair<WidgetSizeType, GlanceAppWidget>? {
        val className = runCatching {
            AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)?.provider?.className
        }.getOrNull().orEmpty()
        return when {
            className.endsWith(Strip2x1WidgetReceiver::class.java.simpleName) ->
                WidgetSizeType.STRIP_2X1 to Strip2x1GlanceWidget()
            className.endsWith(Focus2x2WidgetReceiver::class.java.simpleName) ->
                WidgetSizeType.FOCUS_2X2 to Focus2x2GlanceWidget()
            className.endsWith(Ruler4x1WidgetReceiver::class.java.simpleName) ->
                WidgetSizeType.RULER_4X1 to Ruler4x1GlanceWidget()
            className.endsWith(Board4x2WidgetReceiver::class.java.simpleName) ->
                WidgetSizeType.BOARD_4X2 to Board4x2GlanceWidget()
            else -> null
        }
    }

    /**
     * Updates ONLY the exact GlanceAppWidget subclass owning [appWidgetId], pushing a
     * fresh DataStore nonce + snapshot so Glance's AppWidgetSession always recomposes.
     */
    suspend fun refreshWidget(context: Context, appWidgetId: Int) {
        val appContext = context.applicationContext
        val (sizeType, widget) = widgetDescriptorForAppWidgetId(appContext, appWidgetId) ?: return
        val glanceId = runCatching {
            GlanceAppWidgetManager(appContext).getGlanceIdBy(appWidgetId)
        }.getOrNull() ?: return

        val snapshot = runCatching {
            WidgetSnapshotStore.loadFreshSnapshot(appContext, appWidgetId, sizeType)
        }.getOrNull()
        if (snapshot != null) {
            val nonce = System.nanoTime()
            WidgetSnapshotStore.put(appWidgetId, nonce, snapshot)
            runCatching {
                updateAppWidgetState(appContext, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                    prefs.toMutablePreferences().apply {
                        this[WIDGET_REFRESH_NONCE_KEY] = nonce
                    }
                }
            }
        }
        runCatching { widget.update(appContext, glanceId) }
    }

    suspend fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        val awm = AppWidgetManager.getInstance(appContext)
        val receivers = listOf(
            Strip2x1WidgetReceiver::class.java,
            Focus2x2WidgetReceiver::class.java,
            Ruler4x1WidgetReceiver::class.java,
            Board4x2WidgetReceiver::class.java
        )
        receivers.forEach { cls ->
            val ids = runCatching { awm.getAppWidgetIds(ComponentName(appContext, cls)) }
                .getOrDefault(IntArray(0))
            ids.forEach { id ->
                refreshWidget(appContext, id)
            }
        }
    }
}
