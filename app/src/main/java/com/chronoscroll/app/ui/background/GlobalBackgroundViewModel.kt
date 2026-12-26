package com.chronoscroll.app.ui.background

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.chronoscroll.app.AppContainer
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.data.storage.StagedImage
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.widget.glance.WidgetUpdateHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GlobalBackgroundViewModel(private val container: AppContainer) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = container.preferencesDataStore.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = UserPreferences()
        )

    private val _isImportingPhoto = MutableStateFlow(false)
    val isImportingPhoto: StateFlow<Boolean> = _isImportingPhoto.asStateFlow()

    private val _importError = MutableStateFlow<String?>(null)
    val importError: StateFlow<String?> = _importError.asStateFlow()

    private val _pendingCrop = MutableStateFlow<StagedImage?>(null)
    val pendingCrop: StateFlow<StagedImage?> = _pendingCrop.asStateFlow()

    fun clearImportError() {
        _importError.value = null
    }

    fun stageGlobalPhoto(uri: Uri) {
        viewModelScope.launch {
            _isImportingPhoto.value = true
            _importError.value = null
            val staged = container.imageStorage.stageUriForCrop(uri)
            if (staged != null) {
                _pendingCrop.value = staged
            } else {
                _importError.value = "图片读取失败，请尝试选择其他格式的照片"
            }
            _isImportingPhoto.value = false
        }
    }

    fun startRecropCurrentPhoto() {
        val currentPath = preferences.value.globalBgImagePath ?: return
        val staged = container.imageStorage.probeLocalImage(currentPath)
        if (staged != null) {
            _pendingCrop.value = staged
        } else {
            _importError.value = "当前图片文件不存在，请重新选择"
        }
    }

    fun cancelCrop() {
        _pendingCrop.value?.let { container.imageStorage.discardStagedImage(it) }
        _pendingCrop.value = null
    }

    fun confirmCrop(cropRect: NormalizedCropRect) {
        val staged = _pendingCrop.value ?: return
        _pendingCrop.value = null
        viewModelScope.launch {
            _isImportingPhoto.value = true
            val savedPath = container.imageStorage.cropAndSaveStagedImage(staged, cropRect)
            if (savedPath != null) {
                val current = container.preferencesDataStore.preferencesFlow.first()
                container.preferencesDataStore.updateGlobalBackground(
                    mode = GlobalBackgroundMode.PHOTO,
                    colorArgb = current.globalBgColorArgb,
                    imagePath = savedPath,
                    scrimOpacity = current.globalBgScrimOpacity,
                    blurRadius = current.globalBgBlurRadius
                )
                container.cleanupOrphanedBackgrounds()
                WidgetUpdateHelper.refreshAllWidgets(container.appContext)
            } else {
                _importError.value = "图片裁剪保存失败，请重试"
            }
            _isImportingPhoto.value = false
        }
    }

    fun setSolidColor(argb: Long) {
        viewModelScope.launch {
            val current = container.preferencesDataStore.preferencesFlow.first()
            container.preferencesDataStore.updateGlobalBackground(
                mode = GlobalBackgroundMode.SOLID_COLOR,
                colorArgb = argb,
                imagePath = current.globalBgImagePath,
                scrimOpacity = current.globalBgScrimOpacity,
                blurRadius = current.globalBgBlurRadius
            )
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun switchToPhotoMode() {
        viewModelScope.launch {
            val current = container.preferencesDataStore.preferencesFlow.first()
            container.preferencesDataStore.updateGlobalBackground(
                mode = GlobalBackgroundMode.PHOTO,
                colorArgb = current.globalBgColorArgb,
                imagePath = current.globalBgImagePath,
                scrimOpacity = current.globalBgScrimOpacity,
                blurRadius = current.globalBgBlurRadius
            )
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    fun importGlobalPhoto(uri: Uri) {
        viewModelScope.launch {
            _isImportingPhoto.value = true
            _importError.value = null
            val path = container.imageStorage.importImageFromUri(uri)
            if (path != null) {
                val current = container.preferencesDataStore.preferencesFlow.first()
                container.preferencesDataStore.updateGlobalBackground(
                    mode = GlobalBackgroundMode.PHOTO,
                    colorArgb = current.globalBgColorArgb,
                    imagePath = path,
                    scrimOpacity = current.globalBgScrimOpacity,
                    blurRadius = current.globalBgBlurRadius
                )
                container.cleanupOrphanedBackgrounds()
                WidgetUpdateHelper.refreshAllWidgets(container.appContext)
            } else {
                _importError.value = "图片导入失败，请尝试选择其他格式的照片"
            }
            _isImportingPhoto.value = false
        }
    }

    fun updatePhotoScrim(scrim: Float) {
        viewModelScope.launch {
            val current = container.preferencesDataStore.preferencesFlow.first()
            container.preferencesDataStore.updateGlobalBackground(
                mode = current.globalBgMode,
                colorArgb = current.globalBgColorArgb,
                imagePath = current.globalBgImagePath,
                scrimOpacity = scrim,
                blurRadius = current.globalBgBlurRadius
            )
        }
    }

    fun updatePhotoBlur(blur: Float) {
        viewModelScope.launch {
            val current = container.preferencesDataStore.preferencesFlow.first()
            container.preferencesDataStore.updateGlobalBackground(
                mode = current.globalBgMode,
                colorArgb = current.globalBgColorArgb,
                imagePath = current.globalBgImagePath,
                scrimOpacity = current.globalBgScrimOpacity,
                blurRadius = blur
            )
        }
    }

    fun updateHomeCardOpacity(opacity: Float) {
        viewModelScope.launch {
            container.preferencesDataStore.setHomeCardOpacity(opacity)
        }
    }

    fun setShowPerTimerBgOnHome(show: Boolean) {
        viewModelScope.launch {
            container.preferencesDataStore.setShowPerTimerBgOnHome(show)
        }
    }

    fun resetToDefaultPaper() {
        viewModelScope.launch {
            container.preferencesDataStore.updateGlobalBackground(
                mode = GlobalBackgroundMode.SOLID_COLOR,
                colorArgb = 0xFFFAF9F6L,
                imagePath = null,
                scrimOpacity = 0.35f,
                blurRadius = 0f
            )
            container.preferencesDataStore.setHomeCardOpacity(0.78f)
            container.cleanupOrphanedBackgrounds()
            WidgetUpdateHelper.refreshAllWidgets(container.appContext)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GlobalBackgroundViewModel(container) as T
        }
    }
}
