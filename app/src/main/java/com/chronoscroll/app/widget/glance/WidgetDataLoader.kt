package com.chronoscroll.app.widget.glance

import android.content.Context
import com.chronoscroll.app.ChronoScrollApplication
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.TimeCalculationResult
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.WidgetBoardSource
import com.chronoscroll.app.domain.model.WidgetConfig
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.domain.model.WidgetUnitMode
import com.chronoscroll.app.widget.renderer.WidgetBitmapRenderer
import com.chronoscroll.app.widget.renderer.WidgetPresets
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

data class WidgetTimerItem(
    val timer: TimerEvent,
    val category: Category?,
    val calculation: TimeCalculationResult,
    val displayValue: String
)

data class LoadedWidgetData(
    val config: WidgetConfig,
    val globalPrefs: UserPreferences,
    val primaryItem: WidgetTimerItem?,
    val boardItems: List<WidgetTimerItem>,
    val milestoneFractions: List<Float>,
    val textColorArgb: Long
)

object WidgetDataLoader {

    suspend fun load(
        context: Context,
        appWidgetId: Int,
        sizeType: WidgetSizeType
    ): LoadedWidgetData {
        val container = (context.applicationContext as ChronoScrollApplication).container
        val prefs = container.preferencesDataStore.preferencesFlow.first()
        val activeTimers = container.timerRepository.getActiveTimersOnce()
        val categories = container.categoryRepository.getAllCategoriesOnce().associateBy { it.id }

        val storedConfig = container.widgetRepository.getWidgetConfig(appWidgetId)
        val config = storedConfig ?: WidgetPresets.applyPresetToConfig(
            WidgetConfig(appWidgetId = appWidgetId, sizeType = sizeType),
            com.chronoscroll.app.domain.model.WidgetPresetType.PAPER_MINIMAL
        )

        val today = LocalDate.now()
        val nowInstant = Instant.now()
        val zoneId = ZoneId.systemDefault()

        fun buildItem(timer: TimerEvent): WidgetTimerItem {
            val calc = container.timeCalculator.calculate(timer, today, nowInstant, zoneId)
            val text = formatWidgetDisplayValue(timer, calc, config.unitMode)
            return WidgetTimerItem(
                timer = timer,
                category = timer.categoryId?.let { categories[it] },
                calculation = calc,
                displayValue = text
            )
        }

        val primaryTimer = when {
            config.timerId != null -> activeTimers.firstOrNull { it.id == config.timerId }
            else -> activeTimers.firstOrNull { it.isPinned } ?: activeTimers.firstOrNull()
        }
        val primaryItem = primaryTimer?.let(::buildItem)

        val boardTimers: List<TimerEvent> = when (config.boardSource) {
            WidgetBoardSource.ALL_PINNED -> {
                val pinned = activeTimers.filter { it.isPinned }
                (if (pinned.isNotEmpty()) pinned else activeTimers).take(4)
            }
            WidgetBoardSource.BY_CATEGORY -> {
                activeTimers.filter { it.categoryId == config.boardCategoryId }.take(4)
            }
            WidgetBoardSource.MANUAL_SELECTION -> {
                val map = activeTimers.associateBy { it.id }
                config.boardSelectedTimerIds.mapNotNull { map[it] }.take(4)
            }
        }
        val boardItems = boardTimers.map(::buildItem)

        // Milestone fractions along [startDate..targetDate] for Time Ruler dots
        val milestoneFractions = if (primaryTimer != null && sizeType == WidgetSizeType.RULER_4X1) {
            val milestones = container.timerRepository.getMilestonesOnce(primaryTimer.id)
            val start = primaryTimer.startDate ?: primaryTimer.createdAtDate
            val end = primaryTimer.targetDate
            val span = ChronoUnit.DAYS.between(start, end)
            if (span > 0L) {
                milestones.mapNotNull { ms ->
                    val offset = ChronoUnit.DAYS.between(start, ms.targetDate)
                    (offset.toFloat() / span.toFloat()).takeIf { it in 0f..1f }
                }
            } else {
                emptyList()
            }
        } else {
            emptyList()
        }

        val effectiveTimerBg = if (sizeType == WidgetSizeType.BOARD_4X2) {
            boardItems.firstOrNull()?.timer?.background
        } else {
            primaryTimer?.background
        }
        val textColorArgb = WidgetBitmapRenderer.resolveWidgetTextColorArgb(
            context = context,
            config = config,
            resolvedTimerBg = effectiveTimerBg,
            globalPrefs = prefs
        )

        return LoadedWidgetData(
            config = config,
            globalPrefs = prefs,
            primaryItem = primaryItem,
            boardItems = boardItems,
            milestoneFractions = milestoneFractions,
            textColorArgb = textColorArgb
        )
    }

    fun formatWidgetDisplayValue(
        timer: TimerEvent,
        calc: TimeCalculationResult,
        mode: WidgetUnitMode
    ): String = when (mode) {
        WidgetUnitMode.FOLLOW_APP -> calc.unitDisplay(timer.preferredUnit)
        WidgetUnitMode.DAYS_ONLY -> calc.formatTotalDays()
        WidgetUnitMode.YMD -> calc.formatYmd()
        WidgetUnitMode.PERCENTAGE -> calc.progressFormatted ?: calc.formatTotalDays()
    }
}
