package com.chronoscroll.app.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.data.storage.BackgroundImageStorage
import com.chronoscroll.app.domain.lunar.ChineseLunarCalendar
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.Milestone
import com.chronoscroll.app.domain.model.MilestoneNote
import com.chronoscroll.app.domain.model.RecurrenceConfig
import com.chronoscroll.app.domain.model.ReminderConfig
import com.chronoscroll.app.domain.model.TimeCalculationResult
import com.chronoscroll.app.domain.model.TimerBackgroundConfig
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerModuleType
import com.chronoscroll.app.ui.components.ClockSnapshot
import com.chronoscroll.app.ui.components.DateFormatters
import com.chronoscroll.app.widget.glance.WidgetUpdateHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class TimerDetailUiState(
    val isLoading: Boolean = true,
    val timer: TimerEvent? = null,
    val category: Category? = null,
    val calculation: TimeCalculationResult? = null,
    val milestones: List<Milestone> = emptyList(),
    val notes: List<MilestoneNote> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val today: LocalDate = LocalDate.now()
)

class TimerDetailViewModel(
    private val container: AppContainer,
    private val timerId: Long
) : ViewModel() {

    val imageStorage: BackgroundImageStorage get() = container.imageStorage
    private val clockSnapshot = MutableStateFlow(ClockSnapshot.now())

    val uiState: StateFlow<TimerDetailUiState> = combine(
        container.timerRepository.observeTimerById(timerId),
        container.timerRepository.observeMilestones(timerId),
        container.timerRepository.observeNotes(timerId),
        combine(
            container.categoryRepository.observeCategories(),
            container.preferencesDataStore.preferencesFlow
        ) { cats, prefs -> cats to prefs },
        clockSnapshot
    ) { timer, milestones, notes, catsAndPrefs, clock ->
        val (categories, prefs) = catsAndPrefs
        if (timer == null) {
            TimerDetailUiState(isLoading = false, timer = null, preferences = prefs, today = clock.today)
        } else {
            val calc = container.timeCalculator.calculate(
                timer = timer,
                nowDate = clock.today,
                nowInstant = clock.nowInstant,
                zoneId = clock.zoneId
            )
            TimerDetailUiState(
                isLoading = false,
                timer = timer,
                category = timer.categoryId?.let { id -> categories.firstOrNull { it.id == id } },
                calculation = calc,
                milestones = milestones,
                notes = notes,
                preferences = prefs,
                today = clock.today
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TimerDetailUiState()
    )

    fun refreshClock(snapshot: ClockSnapshot) {
        clockSnapshot.value = snapshot
    }

    fun cycleUnit() {
        val timer = uiState.value.timer ?: return
        viewModelScope.launch {
            container.timerRepository.updatePreferredUnit(timer.id, timer.preferredUnit.next())
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun togglePin() {
        val timer = uiState.value.timer ?: return
        viewModelScope.launch {
            container.timerRepository.setPinned(timer.id, !timer.isPinned)
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun archiveTimer(onDone: () -> Unit) {
        val timer = uiState.value.timer ?: return
        viewModelScope.launch {
            container.timerRepository.setArchived(timer.id, true)
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
            onDone()
        }
    }

    fun deleteTimer(onDone: () -> Unit) {
        val timer = uiState.value.timer ?: return
        viewModelScope.launch {
            container.timerRepository.deleteTimer(timer.id)
            container.cleanupOrphanedBackgrounds()
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
            onDone()
        }
    }

    fun updateBackground(config: TimerBackgroundConfig) {
        val timer = uiState.value.timer ?: return
        viewModelScope.launch {
            container.timerRepository.updateTimer(timer.copy(background = config))
            container.cleanupOrphanedBackgrounds()
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun updateReminder(config: ReminderConfig) {
        val timer = uiState.value.timer ?: return
        viewModelScope.launch {
            container.timerRepository.updateTimer(timer.copy(reminder = config))
        }
    }

    /**
     * Soft-hide protection: disabling a module ONLY removes it from `enabledModules`.
     * Existing milestones and milestone notes remain safely persisted in Room DB.
     */
    fun toggleModule(module: TimerModuleType) {
        val timer = uiState.value.timer ?: return
        val nextModules = timer.enabledModules.toMutableSet()
        val enabling = if (module in nextModules) {
            nextModules.remove(module)
            false
        } else {
            nextModules.add(module)
            true
        }

        // Smart default: when adding Progress Bar later without a startDate, use createdAtDate
        val updatedStartDate = if (enabling && module == TimerModuleType.PROGRESS_BAR && timer.startDate == null) {
            timer.createdAtDate
        } else {
            timer.startDate
        }

        // Smart default: when adding Recurrence/Lunar, pre-fill lunar month/day from targetDate
        val updatedRecurrence = if (enabling && module == TimerModuleType.RECURRENCE_LUNAR && timer.recurrence.lunarMonth == null) {
            val lunar = runCatching { ChineseLunarCalendar.solarToLunar(timer.targetDate) }.getOrNull()
            if (lunar != null) {
                timer.recurrence.copy(
                    lunarMonth = lunar.month,
                    lunarDay = lunar.day,
                    isLunarLeapMonth = lunar.isLeapMonth
                )
            } else {
                timer.recurrence
            }
        } else {
            timer.recurrence
        }

        viewModelScope.launch {
            container.timerRepository.updateTimer(
                timer.copy(
                    enabledModules = nextModules,
                    startDate = updatedStartDate,
                    recurrence = updatedRecurrence
                )
            )
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun updateStartDate(date: LocalDate) {
        val timer = uiState.value.timer ?: return
        viewModelScope.launch {
            container.timerRepository.updateTimer(
                if (timer.type == com.chronoscroll.app.domain.model.TimerType.COUNTUP) {
                    timer.copy(targetDate = date, startDate = date)
                } else {
                    timer.copy(startDate = date)
                }
            )
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    // Milestones CRUD
    fun addMilestone(title: String, targetDate: LocalDate) {
        val timer = uiState.value.timer ?: return
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            container.timerRepository.insertMilestone(
                Milestone(
                    timerId = timer.id,
                    title = trimmed,
                    targetDate = targetDate,
                    sortOrder = uiState.value.milestones.size
                )
            )
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun toggleMilestone(milestone: Milestone) {
        viewModelScope.launch {
            container.timerRepository.toggleMilestoneCompleted(milestone.id, !milestone.isCompleted)
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun deleteMilestone(id: Long) {
        viewModelScope.launch {
            container.timerRepository.deleteMilestone(id)
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    // Notes CRUD (auto-stamped with current progress label)
    fun addNote(content: String) {
        val state = uiState.value
        val timer = state.timer ?: return
        val trimmed = content.trim()
        if (trimmed.isEmpty()) return
        val stamp = state.calculation?.progressStampLabel ?: "时间记录"
        viewModelScope.launch {
            container.timerRepository.insertNote(
                MilestoneNote(
                    timerId = timer.id,
                    content = trimmed,
                    progressStampLabel = stamp
                )
            )
        }
    }

    fun updateNote(note: MilestoneNote, newContent: String) {
        val trimmed = newContent.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            container.timerRepository.updateNote(note.copy(content = trimmed))
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            container.timerRepository.deleteNote(id)
        }
    }

    // Recurrence & Lunar updates
    fun updateRecurrence(config: RecurrenceConfig, updatedTargetDate: LocalDate? = null) {
        val timer = uiState.value.timer ?: return
        viewModelScope.launch {
            container.timerRepository.updateTimer(
                timer.copy(
                    recurrence = config,
                    targetDate = updatedTargetDate ?: timer.targetDate
                )
            )
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun buildShareText(): String {
        val state = uiState.value
        val timer = state.timer ?: return ""
        val calc = state.calculation ?: return timer.title
        val dateStr = DateFormatters.formatChineseDate(timer.targetDate)
        val unitText = calc.unitDisplay(timer.preferredUnit)
        val phrase = if (calc.prefixLabel.isNotEmpty()) "${calc.prefixLabel} $unitText" else unitText
        return "【时间卷轴】${timer.title}\n$phrase\n目标/起始日期：$dateStr"
    }

    class Factory(
        private val container: AppContainer,
        private val timerId: Long
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TimerDetailViewModel(container, timerId) as T
        }
    }
}
