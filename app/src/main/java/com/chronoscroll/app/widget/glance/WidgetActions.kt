package com.chronoscroll.app.widget.glance

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.chronoscroll.app.ChronoScrollApplication
import com.chronoscroll.app.MainActivity
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.widget.config.WidgetConfigActivity

object WidgetIntentExtras {
    const val EXTRA_OPEN_TIMER_ID = "extra_open_timer_id"
}

val TimerIdParamKey = ActionParameters.Key<Long>("timer_id")

fun openTimerDetailIntent(context: Context, timerId: Long): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        data = Uri.parse("chronoscroll://timer/$timerId")
        putExtra(WidgetIntentExtras.EXTRA_OPEN_TIMER_ID, timerId)
    }

fun openWidgetConfigIntent(context: Context, appWidgetId: Int, sizeType: WidgetSizeType): Intent =
    Intent(context, WidgetConfigActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
        data = Uri.parse("chronoscroll://widget-config/$appWidgetId")
        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        putExtra(WidgetConfigActivity.EXTRA_WIDGET_SIZE_TYPE, sizeType.name)
    }

class CycleWidgetUnitAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val timerId = parameters[TimerIdParamKey] ?: return
        val app = context.applicationContext as? ChronoScrollApplication ?: return
        val timer = app.container.timerRepository.getTimerByIdOnce(timerId) ?: return
        app.container.timerRepository.updatePreferredUnit(timerId, timer.preferredUnit.next())
        WidgetUpdateHelper.refreshAllWidgets(context)
    }
}
