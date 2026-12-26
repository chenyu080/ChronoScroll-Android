package com.chronoscroll.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.HomeTab
import com.chronoscroll.app.domain.model.SortMode
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerWithDetails
import com.chronoscroll.app.domain.model.ViewDensity
import com.chronoscroll.app.domain.sorter.TimerWithCalculation
import com.chronoscroll.app.domain.usecase.TimerAutoFlowProcessor
import com.chronoscroll.app.ui.components.ClockSnapshot
import com.chronoscroll.app.widget.glance.WidgetUpdateHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

data class HomeUiState(
    val isLoading: Boolean = true,
    val allItems: List<TimerWithCalculation> = emptyList(),
    val countdownItems: List<TimerWithCalculation> = emptyList(),
    val countUpItems: List<TimerWithCalculation> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedCategoryId: Long? = null,
    val viewDensity: ViewDensity = ViewDensity.COMFORTABLE_CARD,
    val sortMode: SortMode = SortMode.SMART_DEFAULT,
    val hasActivePreciseTimers: Boolean = false,
    val preferences: UserPreferences = UserPreferences()
) {
    fun itemsForTab(tab: HomeTab): List<TimerWithCalculation> = when (tab) {
        HomeTab.ALL -> allItems
        HomeTab.COUNTDOWN -> countdownItems
        HomeTab.COUNTUP -> countUpItems
    }
}

class HomeViewModel(private val container: AppContainer) : ViewModel() {

    private val selectedCategoryId = MutableStateFlow<Long?>(null)
    private val clockSnapshot = MutableStateFlow(ClockSnapshot.now())

    val uiState: StateFlow<HomeUiState> = combine(
        container.timerRepository.observeActiveTimers(),
        container.categoryRepository.observeCategories(),
        container.preferencesDataStore.preferencesFlow,
        selectedCategoryId,
        clockSnapshot
    ) { timers, categories, prefs, categoryFilter, clock ->
        val categoryMap = categories.associateBy { it.id }
        val calculated = timers.map { timer ->
            val details = TimerWithDetails(
                timer = timer,
                category = timer.categoryId?.let { categoryMap[it] }
            )
            val result = container.timeCalculator.calculate(
                timer = timer,
                nowDate = clock.today,
                nowInstant = clock.nowInstant,
                zoneId = clock.zoneId
            )
            TimerWithCalculation(details = details, calculation = result)
        }

        val validFilter = if (categoryFilter != null && categories.any { it.id == categoryFilter }) {
            categoryFilter
        } else {
            null
        }

        HomeUiState(
            isLoading = false,
            allItems = container.timerSorter.sortAndFilter(calculated, HomeTab.ALL, prefs.sortMode, validFilter),
            countdownItems = container.timerSorter.sortAndFilter(calculated, HomeTab.COUNTDOWN, prefs.sortMode, validFilter),
            countUpItems = container.timerSorter.sortAndFilter(calculated, HomeTab.COUNTUP, prefs.sortMode, validFilter),
            categories = categories,
            selectedCategoryId = validFilter,
            viewDensity = prefs.viewDensity,
            sortMode = prefs.sortMode,
            hasActivePreciseTimers = calculated.any { it.timer.hasTimePrecision && !it.calculation.isEnded },
            preferences = prefs
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    init {
        processRecurringRollovers(LocalDate.now())
    }

    fun refreshClock(snapshot: ClockSnapshot) {
        val dateChanged = clockSnapshot.value.today != snapshot.today
        clockSnapshot.value = snapshot
        if (dateChanged) {
            processRecurringRollovers(snapshot.today)
        }
    }

    fun processRecurringRollovers(today: LocalDate) {
        viewModelScope.launch {
            val active = container.timerRepository.getActiveTimersOnce()
            active.forEach { timer ->
                val rolled = TimerAutoFlowProcessor.applyRecurrenceIfNeeded(timer, today)
                if (rolled.targetDate != timer.targetDate) {
                    container.timerRepository.updateTimer(rolled)
                }
            }
        }
    }

    fun selectCategory(categoryId: Long?) {
        selectedCategoryId.value = categoryId
    }

    fun toggleViewDensity() {
        viewModelScope.launch {
            val next = if (uiState.value.viewDensity == ViewDensity.COMFORTABLE_CARD) {
                ViewDensity.COMPACT_LIST
            } else {
                ViewDensity.COMFORTABLE_CARD
            }
            container.preferencesDataStore.setViewDensity(next)
        }
    }

    fun setSortMode(mode: SortMode) {
        viewModelScope.launch {
            container.preferencesDataStore.setSortMode(mode)
        }
    }

    fun cycleUnit(timer: TimerEvent) {
        viewModelScope.launch {
            container.timerRepository.updatePreferredUnit(timer.id, timer.preferredUnit.next())
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun togglePin(timer: TimerEvent) {
        viewModelScope.launch {
            container.timerRepository.setPinned(timer.id, !timer.isPinned)
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun archiveTimer(timer: TimerEvent) {
        viewModelScope.launch {
            container.timerRepository.setArchived(timer.id, true)
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun deleteTimer(timer: TimerEvent) {
        viewModelScope.launch {
            container.timerRepository.deleteTimer(timer.id)
            container.cleanupOrphanedBackgrounds()
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun reorderTimers(orderedIds: List<Long>) {
        if (orderedIds.isEmpty()) return
        viewModelScope.launch {
            val updates = orderedIds.mapIndexed { index, id -> id to index }
            container.timerRepository.updateManualOrders(updates)
        }
    }

    fun addCategory(name: String) {
        viewModelScope.launch {
            val currentCount = uiState.value.categories.size
            runCatching {
                container.categoryRepository.insertCategory(
                    Category(name = name.trim(), sortOrder = currentCount)
                )
            }
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(container) as T
        }
    }
}
