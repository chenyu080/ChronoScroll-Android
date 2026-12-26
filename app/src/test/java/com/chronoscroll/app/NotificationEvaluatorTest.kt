package com.chronoscroll.app

import com.chronoscroll.app.data.notification.NotificationEvaluator
import com.chronoscroll.app.domain.calculator.LongTermTimeCalculator
import com.chronoscroll.app.domain.model.ReminderConfig
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NotificationEvaluatorTest {

    private val calculator = LongTermTimeCalculator()

    @Test
    fun countdown_triggersDayOfAndAdvanceAlerts() {
        val today = LocalDate.of(2026, 6, 1)
        val dayOfTimer = TimerEvent(
            id = 1,
            title = "交稿",
            type = TimerType.COUNTDOWN,
            targetDate = today,
            reminder = ReminderConfig(notifyOnDay = true, advanceNotifyDays = listOf(1, 3, 7))
        )
        val dayOfAlerts = NotificationEvaluator.evaluateAlerts(
            dayOfTimer,
            calculator.calculate(dayOfTimer, nowDate = today),
            today
        )
        assertEquals(1, dayOfAlerts.size)
        assertTrue(dayOfAlerts.first().key.startsWith("day_of_"))

        val sevenDaysOut = dayOfTimer.copy(targetDate = today.plusDays(7))
        val advAlerts = NotificationEvaluator.evaluateAlerts(
            sevenDaysOut,
            calculator.calculate(sevenDaysOut, nowDate = today),
            today
        )
        assertEquals(1, advAlerts.size)
        assertTrue(advAlerts.first().key.startsWith("advance_7_"))
    }

    @Test
    fun countUp_triggersHundredDayAndAnniversaryAlerts() {
        val start = LocalDate.of(2025, 6, 1)
        val timer = TimerEvent(
            id = 2,
            title = "习惯",
            type = TimerType.COUNTUP,
            targetDate = start,
            includeStartDay = false,
            reminder = ReminderConfig(notifyHundredDayMilestone = true, notifyAnniversary = true)
        )

        val hundredDay = start.plusDays(100)
        val hundredAlerts = NotificationEvaluator.evaluateAlerts(
            timer,
            calculator.calculate(timer, nowDate = hundredDay),
            hundredDay
        )
        assertEquals(listOf("hundred_100"), hundredAlerts.map { it.key })

        val oneYear = start.plusYears(1)
        val annivAlerts = NotificationEvaluator.evaluateAlerts(
            timer,
            calculator.calculate(timer, nowDate = oneYear),
            oneYear
        )
        assertEquals(listOf("anniversary_1"), annivAlerts.map { it.key })
    }
}
