package com.chronoscroll.app

import com.chronoscroll.app.domain.model.RecurrenceConfig
import com.chronoscroll.app.domain.model.RecurrenceType
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.domain.usecase.TimerAutoFlowProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class TimerAutoFlowProcessorTest {

    @Test
    fun monthlyAndYearlyRecurrence_rollsForwardPastToday() {
        val monthly = TimerEvent(
            title = "房租",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2026, 3, 15),
            recurrence = RecurrenceConfig(type = RecurrenceType.MONTHLY)
        )
        assertEquals(
            LocalDate.of(2026, 6, 15),
            TimerAutoFlowProcessor.nextRecurringDate(monthly, today = LocalDate.of(2026, 6, 1))
        )
        assertNull(TimerAutoFlowProcessor.nextRecurringDate(monthly, today = LocalDate.of(2026, 3, 15)))

        val yearly = TimerEvent(
            title = "生日",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2025, 8, 20),
            recurrence = RecurrenceConfig(type = RecurrenceType.YEARLY)
        )
        assertEquals(
            LocalDate.of(2026, 8, 20),
            TimerAutoFlowProcessor.nextRecurringDate(yearly, today = LocalDate.of(2026, 6, 1))
        )
    }

    @Test
    fun customDaysAndLunarYearlyRecurrence_rollsForwardCorrectly() {
        val custom = TimerEvent(
            title = "体检",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2026, 1, 1),
            recurrence = RecurrenceConfig(type = RecurrenceType.CUSTOM_DAYS, customIntervalDays = 30)
        )
        assertEquals(
            LocalDate.of(2026, 3, 2),
            TimerAutoFlowProcessor.nextRecurringDate(custom, today = LocalDate.of(2026, 2, 10))
        )

        // Lunar Spring Festival 2025-01-29 -> rolls to 2026-02-17 when evaluated on 2025-02-01
        val lunarCny = TimerEvent(
            title = "春节",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2025, 1, 29),
            recurrence = RecurrenceConfig(
                type = RecurrenceType.YEARLY,
                useLunar = true,
                lunarMonth = 1,
                lunarDay = 1,
                isLunarLeapMonth = false
            )
        )
        assertEquals(
            LocalDate.of(2026, 2, 17),
            TimerAutoFlowProcessor.nextRecurringDate(lunarCny, today = LocalDate.of(2025, 2, 1))
        )
    }
}
