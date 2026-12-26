package com.chronoscroll.app.widget.receiver

import android.appwidget.AppWidgetManager
import android.content.Context
import android.os.Bundle
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.chronoscroll.app.ChronoScrollApplication
import com.chronoscroll.app.widget.glance.Board4x2GlanceWidget
import com.chronoscroll.app.widget.glance.Focus2x2GlanceWidget
import com.chronoscroll.app.widget.glance.Ruler4x1GlanceWidget
import com.chronoscroll.app.widget.glance.Strip2x1GlanceWidget
import com.chronoscroll.app.widget.glance.WidgetUpdateHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

abstract class BaseChronoWidgetReceiver : GlanceAppWidgetReceiver() {

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        // NOTE: GlanceAppWidgetReceiver already calls goAsync() inside super.
        // Calling goAsync() a second time returns null and causes an NPE on finish().
        val app = context.applicationContext as? ChronoScrollApplication ?: return
        app.container.applicationScope.launch {
            delay(150L)
            runCatching { WidgetUpdateHelper.refreshWidget(app, appWidgetId) }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val app = context.applicationContext as? ChronoScrollApplication ?: return
        app.container.applicationScope.launch {
            runCatching {
                appWidgetIds.forEach { widgetId ->
                    app.container.widgetRepository.deleteWidgetConfig(widgetId)
                    app.container.imageStorage.deleteWidgetCache(widgetId)
                }
                app.container.cleanupOrphanedBackgrounds()
            }
        }
    }
}

class Strip2x1WidgetReceiver : BaseChronoWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = Strip2x1GlanceWidget()
}

class Focus2x2WidgetReceiver : BaseChronoWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = Focus2x2GlanceWidget()
}

class Ruler4x1WidgetReceiver : BaseChronoWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = Ruler4x1GlanceWidget()
}

class Board4x2WidgetReceiver : BaseChronoWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = Board4x2GlanceWidget()
}
