package com.chronoscroll.app.ui.editor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.data.storage.BackgroundImageStorage
import com.chronoscroll.app.domain.model.BackgroundMode
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.ExpirationRule
import com.chronoscroll.app.domain.model.QuickBlockPreset
import com.chronoscroll.app.domain.model.TimerBackgroundConfig
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerModuleType
import com.chronoscroll.app.domain.model.TimerType
import com.chronoscroll.app.widget.glance.WidgetUpdateHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

data class TimerEditorUiState(
    val isEditing: Boolean = false,
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val title: String = "",
    val type: TimerType = TimerType.COUNTDOWN,
    val targetDate: LocalDate = LocalDate.now().plusDays(7),
    val hasTimePrecision: Boolean = false,
    val targetHour: Int = 9,
    val targetMinute: Int = 0,
    val categoryId: Long? = null,
    val expirationRule: ExpirationRule = ExpirationRule.STOP_AT_ZERO,
    val includeStartDay: Boolean = false,
    val selectedPreset: QuickBlockPreset? = null,
    val categories: List<Category> = emptyList(),
    val background: TimerBackgroundConfig = TimerBackgroundConfig(),
    val globalPreferences: UserPreferences = UserPreferences(),
    val backgroundSummary: String = "跟随全局背景",
    val errorMessage: String? = null
)

class TimerEditorViewModel(
    private val container: AppContainer,
    private val editingTimerId: Long?
) : ViewModel() {

    val imageStorage: BackgroundImageStorage get() = container.imageStorage

    private val _uiState = MutableStateFlow(TimerEditorUiState(isEditing = editingTimerId != null))
    val uiState: StateFlow<TimerEditorUiState> = _uiState.asStateFlow()

    private var originalTimer: TimerEvent? = null

    init {
        viewModelScope.launch {
            container.categoryRepository.observeCategories().collect { cats ->
                _uiState.update { state ->
                    val resolvedCat = state.categoryId?.takeIf { id -> cats.any { it.id == id } }
                        ?: if (!state.isLoaded && !state.isEditing) cats.firstOrNull()?.id else state.categoryId
                    state.copy(categories = cats, categoryId = resolvedCat)
                }
            }
        }

        viewModelScope.launch {
            container.preferencesDataStore.preferencesFlow.collect { prefs ->
                _uiState.update { it.copy(globalPreferences = prefs) }
            }
        }

        viewModelScope.launch {
            if (editingTimerId != null) {
                val existing = container.timerRepository.getTimerByIdOnce(editingTimerId)
                originalTimer = existing
                if (existing != null) {
                    val zoned = existing.targetEpochMillis?.let {
                        Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                    }
                    _uiState.update {
                        it.copy(
                            isLoaded = true,
                            title = existing.title,
                            type = existing.type,
                            targetDate = existing.targetDate,
                            hasTimePrecision = existing.hasTimePrecision,
                            targetHour = zoned?.hour ?: 9,
                            targetMinute = zoned?.minute ?: 0,
                            categoryId = existing.categoryId,
                            expirationRule = existing.expirationRule,
                            includeStartDay = existing.includeStartDay,
                            background = existing.background,
                            backgroundSummary = summarizeBackground(existing.background)
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoaded = true, errorMessage = "未找到该计时事件") }
                }
            } else {
                val prefs = container.preferencesDataStore.preferencesFlow.first()
                _uiState.update {
                    it.copy(
                        isLoaded = true,
                        includeStartDay = prefs.defaultIncludeStartDay
                    )
                }
            }
        }
    }

    fun updateTitle(value: String) {
        _uiState.update { it.copy(title = value, errorMessage = null) }
    }

    fun updateType(type: TimerType) {
        _uiState.update { state ->
            val suggestedDate = if (!state.isEditing && state.type != type) {
                if (type == TimerType.COUNTUP) LocalDate.now() else LocalDate.now().plusDays(7)
            } else {
                state.targetDate
            }
            state.copy(type = type, targetDate = suggestedDate)
        }
    }

    fun updateTargetDate(date: LocalDate) {
        _uiState.update { it.copy(targetDate = date) }
    }

    fun updateHasTimePrecision(enabled: Boolean) {
        _uiState.update { it.copy(hasTimePrecision = enabled) }
    }

    fun updateTargetTime(hour: Int, minute: Int) {
        _uiState.update { it.copy(targetHour = hour, targetMinute = minute) }
    }

    fun selectCategory(categoryId: Long?) {
        _uiState.update { it.copy(categoryId = categoryId) }
    }

    fun updateExpirationRule(rule: ExpirationRule) {
        _uiState.update { it.copy(expirationRule = rule) }
    }

    fun updateIncludeStartDay(include: Boolean) {
        _uiState.update { it.copy(includeStartDay = include) }
    }

    fun updateBackground(config: TimerBackgroundConfig) {
        _uiState.update {
            it.copy(
                background = config,
                backgroundSummary = summarizeBackground(config)
            )
        }
    }

    private fun summarizeBackground(config: TimerBackgroundConfig): String = when (config.mode) {
        BackgroundMode.FOLLOW_GLOBAL -> "跟随全局背景"
        BackgroundMode.SOLID_COLOR -> "独立纯色背景"
        BackgroundMode.PHOTO -> "独立照片背景"
    }

    fun togglePreset(preset: QuickBlockPreset) {
        _uiState.update { state ->
            if (state.selectedPreset == preset) {
                state.copy(selectedPreset = null)
            } else {
                state.copy(
                    selectedPreset = preset,
                    includeStartDay = preset.defaultIncludeStartDay
                )
            }
        }
    }

    fun addCustomCategory(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            runCatching {
                val newId = container.categoryRepository.insertCategory(
                    Category(name = trimmed, sortOrder = _uiState.value.categories.size)
                )
                if (newId > 0L) {
                    _uiState.update { it.copy(categoryId = newId) }
                }
            }
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            container.categoryRepository.deleteCategory(categoryId)
            _uiState.update { state ->
                if (state.categoryId == categoryId) state.copy(categoryId = null) else state
            }
        }
    }

    fun save(onSaved: (Long) -> Unit) {
        val state = _uiState.value
        val trimmedTitle = state.title.trim()
        if (trimmedTitle.isEmpty()) {
            _uiState.update { it.copy(errorMessage = "请输入事件名称") }
            return
        }
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }

        val targetEpochMillis = if (state.hasTimePrecision) {
            ZonedDateTime.of(
                state.targetDate,
                LocalTime.of(state.targetHour, state.targetMinute),
                ZoneId.systemDefault()
            ).toInstant().toEpochMilli()
        } else {
            null
        }

        viewModelScope.launch {
            val savedId = if (state.isEditing && originalTimer != null) {
                val updated = originalTimer!!.copy(
                    title = trimmedTitle,
                    type = state.type,
                    targetDate = state.targetDate,
                    hasTimePrecision = state.hasTimePrecision,
                    targetEpochMillis = targetEpochMillis,
                    categoryId = state.categoryId,
                    expirationRule = state.expirationRule,
                    includeStartDay = state.includeStartDay,
                    background = state.background,
                    updatedAtEpochMillis = System.currentTimeMillis()
                )
                container.timerRepository.updateTimer(updated)
                updated.id
            } else {
                val modules: Set<TimerModuleType> = state.selectedPreset?.defaultModules ?: emptySet()
                val newTimer = TimerEvent(
                    title = trimmedTitle,
                    type = state.type,
                    targetDate = state.targetDate,
                    startDate = if (TimerModuleType.PROGRESS_BAR in modules) LocalDate.now() else null,
                    hasTimePrecision = state.hasTimePrecision,
                    targetEpochMillis = targetEpochMillis,
                    includeStartDay = state.includeStartDay,
                    expirationRule = state.expirationRule,
                    categoryId = state.categoryId,
                    enabledModules = modules,
                    background = state.background,
                    createdAtDate = LocalDate.now(),
                    createdAtEpochMillis = System.currentTimeMillis(),
                    updatedAtEpochMillis = System.currentTimeMillis()
                )
                container.timerRepository.insertTimer(newTimer)
            }
            container.cleanupOrphanedBackgrounds()
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
            _uiState.update { it.copy(isSaving = false) }
            onSaved(savedId)
        }
    }

    class Factory(
        private val container: AppContainer,
        private val editingTimerId: Long?
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TimerEditorViewModel(container, editingTimerId) as T
        }
    }
}
