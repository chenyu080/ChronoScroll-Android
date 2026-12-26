package com.chronoscroll.app.data.notification

import com.chronoscroll.app.domain.model.TimeCalculationResult
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import java.time.LocalDate

data class DueAlert(
    val key: String,
    val title: String,
    val body: String
)

/**
 * Pure Kotlin evaluator for day-of, multi-stage advance alerts (1/3/7/30 days),
 * 100-day milestones, and anniversary notifications.
 */
object NotificationEvaluator {

    fun evaluateAlerts(
        timer: TimerEvent,
        calc: TimeCalculationResult,
        today: LocalDate
    ): List<DueAlert> {
        val alerts = mutableListOf<DueAlert>()
        val reminder = timer.reminder

        // Day-of alert
        if (reminder.notifyOnDay && calc.isToday && !calc.isEnded && !calc.isFutureStartForCountUp) {
            val body = if (calc.effectiveType == TimerType.COUNTDOWN) {
                "就是今天！请留意「${timer.title}」"
            } else {
                "「${timer.title}」已于今天开启记录"
            }
            alerts += DueAlert(key = "day_of_$today", title = timer.title, body = body)
        }

        // Advance alerts for countdowns (1, 3, 7, 30 days)
        if (calc.effectiveType == TimerType.COUNTDOWN && !calc.isEnded && calc.totalDays > 0L) {
            reminder.advanceNotifyDays.distinct().forEach { daysBefore ->
                if (daysBefore > 0 && calc.totalDays == daysBefore.toLong()) {
                    alerts += DueAlert(
                        key = "advance_${daysBefore}_$today",
                        title = timer.title,
                        body = "距离「${timer.title}」还剩 $daysBefore 天"
                    )
                }
            }
        }

        // Count-up 100-day milestone alerts
        if (reminder.notifyHundredDayMilestone &&
            calc.effectiveType == TimerType.COUNTUP &&
            !calc.isFutureStartForCountUp &&
            calc.totalDays > 0L &&
            calc.totalDays % 100L == 0L
        ) {
            alerts += DueAlert(
                key = "hundred_${calc.totalDays}",
                title = "整百天里程碑 · ${timer.title}",
                body = "${calc.prefixLabel} ${calc.totalDays} 天！继续记录重要时光"
            )
        }

        // Count-up annual anniversary alerts
        if (reminder.notifyAnniversary &&
            calc.effectiveType == TimerType.COUNTUP &&
            !calc.isFutureStartForCountUp &&
            calc.years > 0 &&
            calc.months == 0 &&
            calc.days == 0
        ) {
            alerts += DueAlert(
                key = "anniversary_${calc.years}",
                title = "整周年纪念 · ${timer.title}",
                body = "「${timer.title}」已迎来第 ${calc.years} 周年（共 ${calc.totalDays} 天）"
            )
        }

        return alerts
    }
}
