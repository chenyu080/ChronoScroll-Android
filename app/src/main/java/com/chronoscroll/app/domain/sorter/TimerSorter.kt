package com.chronoscroll.app.domain.sorter

import com.chronoscroll.app.domain.model.HomeTab
import com.chronoscroll.app.domain.model.SortMode
import com.chronoscroll.app.domain.model.TimeCalculationResult
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.domain.model.TimerWithDetails

data class TimerWithCalculation(
    val details: TimerWithDetails,
    val calculation: TimeCalculationResult
) {
    val timer: TimerEvent get() = details.timer
}

/**
 * Implements the 4-tier 「智能默认」 hierarchy plus Manual Drag and Created Time sort modes.
 *
 * On 「全部」 tab (SMART_DEFAULT):
 * - Tier 1: Pinned timers (both types, ordered by user drag/pin order)
 * - Tier 2: Active Countdowns, nearest-first
 * - Tier 3: Active Count-ups (including auto-converted Countdowns), longest-elapsed-first
 * - Tier 4: Ended/zeroed unarchived Countdowns, sunk to bottom
 */
object TimerSorter {

    fun sortAndFilter(
        items: List<TimerWithCalculation>,
        tab: HomeTab,
        sortMode: SortMode,
        categoryId: Long? = null
    ): List<TimerWithCalculation> {
        val filtered = items.filter { item ->
            val matchesCategory = categoryId == null || item.timer.categoryId == categoryId
            val matchesTab = when (tab) {
                HomeTab.ALL -> true
                HomeTab.COUNTDOWN -> item.calculation.effectiveType == TimerType.COUNTDOWN
                HomeTab.COUNTUP -> item.calculation.effectiveType == TimerType.COUNTUP
            }
            matchesCategory && matchesTab
        }

        return when (sortMode) {
            SortMode.MANUAL_DRAG -> filtered.sortedWith(
                compareBy<TimerWithCalculation> { !it.timer.isPinned }
                    .thenBy { it.timer.manualOrder }
                    .thenBy { it.timer.createdAtEpochMillis }
            )
            SortMode.CREATED_TIME -> filtered.sortedWith(
                compareBy<TimerWithCalculation> { !it.timer.isPinned }
                    .thenByDescending { it.timer.createdAtEpochMillis }
            )
            SortMode.SMART_DEFAULT -> when (tab) {
                HomeTab.ALL -> filtered.sortedWith(smartDefaultComparator)
                HomeTab.COUNTDOWN -> filtered.sortedWith(countdownTabComparator)
                HomeTab.COUNTUP -> filtered.sortedWith(countUpTabComparator)
            }
        }
    }

    private fun smartTier(item: TimerWithCalculation): Int = when {
        item.timer.isPinned -> 1
        item.calculation.effectiveType == TimerType.COUNTDOWN && !item.calculation.isEnded -> 2
        item.calculation.effectiveType == TimerType.COUNTUP -> 3
        else -> 4 // Ended/zeroed unarchived countdown
    }

    private val smartDefaultComparator = Comparator<TimerWithCalculation> { a, b ->
        val tierA = smartTier(a)
        val tierB = smartTier(b)
        if (tierA != tierB) return@Comparator tierA.compareTo(tierB)

        when (tierA) {
            1 -> compareValuesBy(a, b, { it.timer.manualOrder }, { it.timer.createdAtEpochMillis })
            2 -> compareValuesBy(
                a, b,
                { it.calculation.totalDays },
                { it.calculation.remainingHours ?: Long.MAX_VALUE },
                { it.calculation.remainingMinutes ?: Long.MAX_VALUE },
                { it.timer.targetDate },
                { it.timer.createdAtEpochMillis }
            )
            3 -> {
                // Future-start count-ups sit after active elapsed count-ups
                val aFuture = if (a.calculation.isFutureStartForCountUp) 1 else 0
                val bFuture = if (b.calculation.isFutureStartForCountUp) 1 else 0
                if (aFuture != bFuture) {
                    aFuture.compareTo(bFuture)
                } else if (aFuture == 0) {
                    // Longest elapsed first
                    b.calculation.totalDays.compareTo(a.calculation.totalDays)
                        .takeIf { it != 0 }
                        ?: a.timer.createdAtEpochMillis.compareTo(b.timer.createdAtEpochMillis)
                } else {
                    a.calculation.totalDays.compareTo(b.calculation.totalDays)
                }
            }
            else -> compareValuesBy(b, a, { it.timer.targetDate }, { it.timer.updatedAtEpochMillis })
        }
    }

    private val countdownTabComparator = Comparator<TimerWithCalculation> { a, b ->
        val aPin = if (a.timer.isPinned) 0 else 1
        val bPin = if (b.timer.isPinned) 0 else 1
        if (aPin != bPin) return@Comparator aPin.compareTo(bPin)
        if (aPin == 0) {
            return@Comparator compareValuesBy(a, b, { it.timer.manualOrder }, { it.timer.createdAtEpochMillis })
        }
        val aEnded = if (a.calculation.isEnded) 1 else 0
        val bEnded = if (b.calculation.isEnded) 1 else 0
        if (aEnded != bEnded) return@Comparator aEnded.compareTo(bEnded)
        if (aEnded == 0) {
            compareValuesBy(
                a, b,
                { it.calculation.totalDays },
                { it.calculation.remainingHours ?: Long.MAX_VALUE },
                { it.calculation.remainingMinutes ?: Long.MAX_VALUE },
                { it.timer.targetDate }
            )
        } else {
            compareValuesBy(b, a, { it.timer.targetDate })
        }
    }

    private val countUpTabComparator = Comparator<TimerWithCalculation> { a, b ->
        val aPin = if (a.timer.isPinned) 0 else 1
        val bPin = if (b.timer.isPinned) 0 else 1
        if (aPin != bPin) return@Comparator aPin.compareTo(bPin)
        if (aPin == 0) {
            return@Comparator compareValuesBy(a, b, { it.timer.manualOrder }, { it.timer.createdAtEpochMillis })
        }
        val aFuture = if (a.calculation.isFutureStartForCountUp) 1 else 0
        val bFuture = if (b.calculation.isFutureStartForCountUp) 1 else 0
        if (aFuture != bFuture) return@Comparator aFuture.compareTo(bFuture)
        if (aFuture == 0) {
            b.calculation.totalDays.compareTo(a.calculation.totalDays)
                .takeIf { it != 0 }
                ?: a.timer.createdAtEpochMillis.compareTo(b.timer.createdAtEpochMillis)
        } else {
            a.calculation.totalDays.compareTo(b.calculation.totalDays)
        }
    }
}
