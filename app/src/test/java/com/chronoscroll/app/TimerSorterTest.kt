package com.chronoscroll.app

import com.chronoscroll.app.domain.calculator.LongTermTimeCalculator
import com.chronoscroll.app.domain.model.ExpirationRule
import com.chronoscroll.app.domain.model.HomeTab
import com.chronoscroll.app.domain.model.SortMode
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.domain.model.TimerWithDetails
import com.chronoscroll.app.domain.sorter.TimerSorter
import com.chronoscroll.app.domain.sorter.TimerWithCalculation
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class TimerSorterTest {

    private val calculator = LongTermTimeCalculator()
    private val today = LocalDate.of(2026, 6, 10)

    private fun wrap(event: TimerEvent): TimerWithCalculation =
        TimerWithCalculation(
            details = TimerWithDetails(timer = event),
            calculation = calculator.calculate(event, nowDate = today)
        )

    @Test
    fun smartDefault_allTab_followsFourTierHierarchy() {
        val pinnedCountUp = wrap(
            TimerEvent(
                id = 1, title = "Pinned Up", type = TimerType.COUNTUP,
                targetDate = today.minusDays(5), isPinned = true, manualOrder = 2,
                createdAtEpochMillis = 100
            )
        )
        val pinnedCountdown = wrap(
            TimerEvent(
                id = 2, title = "Pinned Down", type = TimerType.COUNTDOWN,
                targetDate = today.plusDays(30), isPinned = true, manualOrder = 1,
                createdAtEpochMillis = 200
            )
        )
        val nearCountdown = wrap(
            TimerEvent(
                id = 3, title = "Near Down", type = TimerType.COUNTDOWN,
                targetDate = today.plusDays(3), createdAtEpochMillis = 300
            )
        )
        val farCountdown = wrap(
            TimerEvent(
                id = 4, title = "Far Down", type = TimerType.COUNTDOWN,
                targetDate = today.plusDays(20), createdAtEpochMillis = 400
            )
        )
        val longCountUp = wrap(
            TimerEvent(
                id = 5, title = "Long Up", type = TimerType.COUNTUP,
                targetDate = today.minusDays(200), createdAtEpochMillis = 500
            )
        )
        val shortCountUp = wrap(
            TimerEvent(
                id = 6, title = "Short Up", type = TimerType.COUNTUP,
                targetDate = today.minusDays(10), createdAtEpochMillis = 600
            )
        )
        val autoConverted = wrap(
            TimerEvent(
                id = 7, title = "Auto Converted", type = TimerType.COUNTDOWN,
                targetDate = today.minusDays(50),
                expirationRule = ExpirationRule.AUTO_CONVERT_TO_COUNTUP,
                createdAtEpochMillis = 700
            )
        )
        val endedCountdown = wrap(
            TimerEvent(
                id = 8, title = "Ended Down", type = TimerType.COUNTDOWN,
                targetDate = today.minusDays(2),
                expirationRule = ExpirationRule.STOP_AT_ZERO,
                createdAtEpochMillis = 800
            )
        )

        val sorted = TimerSorter.sortAndFilter(
            items = listOf(
                endedCountdown, shortCountUp, farCountdown, pinnedCountUp,
                autoConverted, nearCountdown, longCountUp, pinnedCountdown
            ),
            tab = HomeTab.ALL,
            sortMode = SortMode.SMART_DEFAULT
        )

        assertEquals(
            listOf(2L, 1L, 3L, 4L, 5L, 7L, 6L, 8L),
            sorted.map { it.timer.id }
        )

        // Verify auto-converted countdown flows into COUNTUP tab and not COUNTDOWN tab
        val countUpTab = TimerSorter.sortAndFilter(sorted, HomeTab.COUNTUP, SortMode.SMART_DEFAULT)
        assertEquals(listOf(1L, 5L, 7L, 6L), countUpTab.map { it.timer.id })

        val countdownTab = TimerSorter.sortAndFilter(sorted, HomeTab.COUNTDOWN, SortMode.SMART_DEFAULT)
        assertEquals(listOf(2L, 3L, 4L, 8L), countdownTab.map { it.timer.id })
    }

    @Test
    fun manualDrag_createdTime_andCategoryFilter() {
        val a = wrap(
            TimerEvent(
                id = 10, title = "A", type = TimerType.COUNTDOWN,
                targetDate = today.plusDays(10), manualOrder = 2,
                categoryId = 1L, createdAtEpochMillis = 1000
            )
        )
        val b = wrap(
            TimerEvent(
                id = 11, title = "B", type = TimerType.COUNTUP,
                targetDate = today.minusDays(5), manualOrder = 0,
                categoryId = 2L, createdAtEpochMillis = 3000
            )
        )
        val c = wrap(
            TimerEvent(
                id = 12, title = "C", type = TimerType.COUNTDOWN,
                targetDate = today.plusDays(2), manualOrder = 1,
                categoryId = 1L, createdAtEpochMillis = 2000
            )
        )

        val drag = TimerSorter.sortAndFilter(listOf(a, b, c), HomeTab.ALL, SortMode.MANUAL_DRAG)
        assertEquals(listOf(11L, 12L, 10L), drag.map { it.timer.id })

        val created = TimerSorter.sortAndFilter(listOf(a, b, c), HomeTab.ALL, SortMode.CREATED_TIME)
        assertEquals(listOf(11L, 12L, 10L), created.map { it.timer.id })

        val cat1Only = TimerSorter.sortAndFilter(listOf(a, b, c), HomeTab.ALL, SortMode.SMART_DEFAULT, categoryId = 1L)
        assertEquals(listOf(12L, 10L), cat1Only.map { it.timer.id })
    }
}
