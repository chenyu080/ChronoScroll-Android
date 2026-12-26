package com.chronoscroll.app.widget.config

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.data.storage.StagedImage
import com.chronoscroll.app.domain.model.Category
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.WidgetBgSource
import com.chronoscroll.app.domain.model.WidgetBoardSource
import com.chronoscroll.app.domain.model.WidgetConfig
import com.chronoscroll.app.domain.model.WidgetPresetType
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.domain.model.WidgetTemplate
import com.chronoscroll.app.domain.model.WidgetTextColorMode
import com.chronoscroll.app.ui.background.NormalizedCropRect
import com.chronoscroll.app.widget.glance.WidgetUpdateHelper
import com.chronoscroll.app.widget.renderer.WidgetBitmapRenderer
import com.chronoscroll.app.widget.renderer.WidgetPresets
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WidgetConfigUiState(
    val isLoaded: Boolean = false,
    val isSaving: Boolean = false,
    val config: WidgetConfig,
    val timers: List<TimerEvent> = emptyList(),
    val categories: List<Category> = emptyList(),
    val templates: List<WidgetTemplate> = emptyList(),
    val globalPrefs: UserPreferences = UserPreferences(),
    val pendingCrop: StagedImage? = null,
    val errorMessage: String? = null
)

class WidgetConfigViewModel(
    private val container: AppContainer,
    private val appWidgetId: Int,
    private val initialSizeType: WidgetSizeType
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        WidgetConfigUiState(
            config = WidgetPresets.applyPresetToConfig(
                WidgetConfig(appWidgetId = appWidgetId, sizeType = initialSizeType),
                WidgetPresetType.PAPER_MINIMAL
            )
        )
    )
    val uiState: StateFlow<WidgetConfigUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val prefs = container.preferencesDataStore.preferencesFlow.first()
            val timers = container.timerRepository.getActiveTimersOnce()
            val categories = container.categoryRepository.getAllCategoriesOnce()
            val existing = container.widgetRepository.getWidgetConfig(appWidgetId)
            val activeIds = timers.map { it.id }.toSet()
            val baseConfig = if (existing != null) {
                existing.copy(
                    timerId = existing.timerId?.takeIf { it in activeIds },
                    boardCategoryId = existing.boardCategoryId?.takeIf { id -> categories.any { it.id == id } }
                        ?: categories.firstOrNull()?.id,
                    boardSelectedTimerIds = existing.boardSelectedTimerIds
                        .filter { it in activeIds }
                        .distinct()
                        .take(4)
                )
            } else {
                WidgetPresets.applyPresetToConfig(
                    WidgetConfig(
                        appWidgetId = appWidgetId,
                        sizeType = initialSizeType,
                        timerId = timers.firstOrNull { it.isPinned }?.id ?: timers.firstOrNull()?.id,
                        boardCategoryId = categories.firstOrNull()?.id
                    ),
                    WidgetPresetType.PAPER_MINIMAL
                )
            }
            _uiState.update {
                it.copy(
                    isLoaded = true,
                    config = baseConfig,
                    timers = timers,
                    categories = categories,
                    globalPrefs = prefs
                )
            }
        }

        viewModelScope.launch {
            container.widgetRepository.observeTemplates().collect { list ->
                _uiState.update { it.copy(templates = list) }
            }
        }
    }

    fun updateConfig(transform: (WidgetConfig) -> WidgetConfig) {
        _uiState.update { it.copy(config = transform(it.config)) }
    }

    fun applyPreset(preset: WidgetPresetType) {
        _uiState.update { it.copy(config = WidgetPresets.applyPresetToConfig(it.config, preset)) }
    }

    fun resetToCurrentPreset() {
        val currentPreset = _uiState.value.config.preset
        applyPreset(currentPreset)
    }

    fun applyTemplate(template: WidgetTemplate) {
        _uiState.update { it.copy(config = WidgetPresets.applyTemplateToConfig(it.config, template)) }
    }

    fun saveAsTemplate(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            container.widgetRepository.saveTemplate(WidgetPresets.toTemplate(_uiState.value.config, trimmed))
        }
    }

    fun importCustomPhoto(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            val staged = container.imageStorage.stageUriForCrop(uri)
            if (staged == null) {
                _uiState.update { it.copy(errorMessage = "图片读取失败，请尝试选择其他格式的照片") }
                return@launch
            }
            _uiState.update { it.copy(pendingCrop = staged) }
        }
    }

    fun startRecropCurrentPhoto() {
        val currentPath = _uiState.value.config.bgPhotoPath ?: return
        val staged = container.imageStorage.probeLocalImage(currentPath)
        if (staged != null) {
            _uiState.update { it.copy(pendingCrop = staged, errorMessage = null) }
        } else {
            _uiState.update { it.copy(errorMessage = "当前照片文件不存在，请重新选择") }
        }
    }

    fun cancelCrop() {
        _uiState.value.pendingCrop?.let { container.imageStorage.discardStagedImage(it) }
        _uiState.update { it.copy(pendingCrop = null) }
    }

    fun confirmCrop(cropRect: NormalizedCropRect) {
        val staged = _uiState.value.pendingCrop ?: return
        _uiState.update { it.copy(pendingCrop = null) }
        viewModelScope.launch {
            val savedPath = container.imageStorage.cropAndSaveStagedImage(staged, cropRect)
            if (savedPath == null) {
                _uiState.update { it.copy(errorMessage = "图片裁剪保存失败，请重试") }
                return@launch
            }
            _uiState.update {
                it.copy(
                    config = it.config.copy(
                        bgSource = WidgetBgSource.CUSTOM_PHOTO,
                        bgPhotoPath = savedPath,
                        bgOpacity = if (it.config.bgOpacity < 0.2f) 1.0f else it.config.bgOpacity,
                        textColorMode = if (it.config.textColorMode == WidgetTextColorMode.DEEP_INK) {
                            WidgetTextColorMode.AUTO_CONTRAST
                        } else {
                            it.config.textColorMode
                        }
                    )
                )
            }
        }
    }

    fun saveAndRender(context: Context, onDone: () -> Unit) {
        val state = _uiState.value
        if (state.isSaving) return
        _uiState.update { it.copy(isSaving = true) }

        val appContext = context.applicationContext
        val widgetId = state.config.appWidgetId

        viewModelScope.launch {
            val selectedTimer = if (state.config.sizeType == WidgetSizeType.BOARD_4X2) {
                val boardFirst = when (state.config.boardSource) {
                    WidgetBoardSource.ALL_PINNED -> state.timers.firstOrNull { it.isPinned } ?: state.timers.firstOrNull()
                    WidgetBoardSource.BY_CATEGORY -> state.timers.firstOrNull { it.categoryId == state.config.boardCategoryId }
                    WidgetBoardSource.MANUAL_SELECTION -> {
                        val map = state.timers.associateBy { it.id }
                        state.config.boardSelectedTimerIds.firstNotNullOfOrNull { map[it] }
                    }
                }
                boardFirst
            } else {
                state.timers.firstOrNull { it.id == state.config.timerId }
                    ?: state.timers.firstOrNull { it.isPinned }
                    ?: state.timers.firstOrNull()
            }
            val cachedPath = WidgetBitmapRenderer.renderAndCacheBackground(
                context = appContext,
                config = state.config,
                resolvedTimerBg = selectedTimer?.background,
                globalPrefs = state.globalPrefs,
                storage = container.imageStorage
            )
            val finalConfig = state.config.copy(
                cachedBgPath = cachedPath,
                updatedAtEpochMillis = System.currentTimeMillis()
            )
            container.widgetRepository.saveWidgetConfig(finalConfig)
            container.cleanupOrphanedBackgrounds()
            WidgetUpdateHelper.refreshWidget(appContext, widgetId)
            _uiState.update { it.copy(isSaving = false) }
            onDone()
            container.applicationScope.launch {
                delay(400L)
                WidgetUpdateHelper.refreshWidget(appContext, widgetId)
            }
        }
    }

    class Factory(
        private val container: AppContainer,
        private val appWidgetId: Int,
        private val initialSizeType: WidgetSizeType
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return WidgetConfigViewModel(container, appWidgetId, initialSizeType) as T
        }
    }
}
