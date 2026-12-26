package com.chronoscroll.app.domain.usecase

import com.chronoscroll.app.domain.lunar.ChineseLunarCalendar
import com.chronoscroll.app.domain.model.RecurrenceType
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import java.time.LocalDate

/**
 * Pure helper evaluating recurrence rollover dates for timers with [RecurrenceType] != NONE.
 * Auto-conversion from Countdown to Count-up is handled dynamically inside LongTermTimeCalculator
 * without mutating the reference target date.
 */
object TimerAutoFlowProcessor {

    fun nextRecurringDate(timer: TimerEvent, today: LocalDate): LocalDate? {
        if (timer.type != TimerType.COUNTDOWN) return null
        val rec = timer.recurrence
        if (rec.type == RecurrenceType.NONE) return null
        if (!timer.targetDate.isBefore(today)) return null

        var next = timer.targetDate
        return when (rec.type) {
            RecurrenceType.NONE -> null
            RecurrenceType.MONTHLY -> {
                while (next.isBefore(today)) {
                    next = next.plusMonths(1)
                }
                next
            }
            RecurrenceType.YEARLY -> {
                if (rec.useLunar && rec.lunarMonth != null && rec.lunarDay != null) {
                    ChineseLunarCalendar.nextSolarDateForLunar(
                        lunarMonth = rec.lunarMonth,
                        lunarDay = rec.lunarDay,
                        isLeapMonth = rec.isLunarLeapMonth,
                        onOrAfter = today
                    )
                } else {
                    while (next.isBefore(today)) {
                        next = next.plusYears(1)
                    }
                    next
                }
            }
            RecurrenceType.CUSTOM_DAYS -> {
                val interval = rec.customIntervalDays
                if (interval <= 0) return null
                while (next.isBefore(today)) {
                    next = next.plusDays(interval.toLong())
                }
                next
            }
        }
    }

    fun applyRecurrenceIfNeeded(timer: TimerEvent, today: LocalDate): TimerEvent {
        val nextTarget = nextRecurringDate(timer, today) ?: return timer
        return timer.copy(
            startDate = today,
            targetDate = nextTarget,
            updatedAtEpochMillis = System.currentTimeMillis()
        )
    }
}
