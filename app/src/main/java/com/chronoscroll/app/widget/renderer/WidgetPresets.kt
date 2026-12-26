package com.chronoscroll.app.widget.renderer

import com.chronoscroll.app.domain.model.WidgetBgSource
import com.chronoscroll.app.domain.model.WidgetConfig
import com.chronoscroll.app.domain.model.WidgetCornerStyle
import com.chronoscroll.app.domain.model.WidgetPresetType
import com.chronoscroll.app.domain.model.WidgetTemplate
import com.chronoscroll.app.domain.model.WidgetTextColorMode
import java.io.File

object WidgetPresets {

    fun applyPresetToConfig(base: WidgetConfig, preset: WidgetPresetType): WidgetConfig = when (preset) {
        WidgetPresetType.PAPER_MINIMAL -> base.copy(
            preset = preset,
            bgSource = WidgetBgSource.SOLID_COLOR,
            bgSolidColorArgb = 0xFFFAF9F6L,
            bgOpacity = 1.0f,
            bgScrimOpacity = 0.0f,
            bgBlurRadius = 0f,
            cornerStyle = WidgetCornerStyle.SYSTEM_ROUND,
            showBorder = true,
            textColorMode = WidgetTextColorMode.AUTO_CONTRAST,
            enableDropShadow = false,
            showMiniProgressBar = true
        )
        WidgetPresetType.WALLPAPER_BLEND -> base.copy(
            preset = preset,
            bgSource = WidgetBgSource.SOLID_COLOR,
            bgSolidColorArgb = 0xFF000000L,
            bgOpacity = 0.0f,
            bgScrimOpacity = 0.0f,
            bgBlurRadius = 0f,
            cornerStyle = WidgetCornerStyle.SYSTEM_ROUND,
            showBorder = false,
            textColorMode = WidgetTextColorMode.WHITE,
            enableDropShadow = true,
            showMiniProgressBar = false
        )
        WidgetPresetType.TIME_RULER -> base.copy(
            preset = preset,
            bgSource = WidgetBgSource.SOLID_COLOR,
            bgSolidColorArgb = 0xFFFAF9F6L,
            bgOpacity = 1.0f,
            bgScrimOpacity = 0.0f,
            bgBlurRadius = 0f,
            cornerStyle = WidgetCornerStyle.SMALL,
            showBorder = true,
            textColorMode = WidgetTextColorMode.AUTO_CONTRAST,
            enableDropShadow = false,
            showMiniProgressBar = true
        )
        WidgetPresetType.ATMOSPHERE_CARD -> base.copy(
            preset = preset,
            bgSource = WidgetBgSource.FOLLOW_EVENT,
            bgOpacity = 1.0f,
            bgScrimOpacity = 0.35f,
            bgBlurRadius = 0f,
            cornerStyle = WidgetCornerStyle.SYSTEM_ROUND,
            showBorder = true,
            textColorMode = WidgetTextColorMode.AUTO_CONTRAST,
            enableDropShadow = false,
            showMiniProgressBar = true
        )
    }

    fun applyTemplateToConfig(base: WidgetConfig, template: WidgetTemplate): WidgetConfig {
        val resolvedPhotoPath = template.bgPhotoPath?.takeIf { it.isNotBlank() && File(it).exists() }
            ?: if (template.bgSource == WidgetBgSource.CUSTOM_PHOTO) base.bgPhotoPath else null
        return base.copy(
            preset = template.preset,
            bgSource = template.bgSource,
            bgSolidColorArgb = template.bgSolidColorArgb,
            bgPhotoPath = resolvedPhotoPath,
            bgOpacity = template.bgOpacity,
            bgScrimOpacity = template.bgScrimOpacity,
            bgBlurRadius = template.bgBlurRadius,
            cornerStyle = template.cornerStyle,
            showBorder = template.showBorder,
            textAlign = template.textAlign,
            fontScale = template.fontScale,
            textColorMode = template.textColorMode,
            customTextColorArgb = template.customTextColorArgb,
            enableDropShadow = template.enableDropShadow,
            unitMode = template.unitMode,
            showTargetDate = template.showTargetDate,
            showCategoryTag = template.showCategoryTag,
            showMiniProgressBar = template.showMiniProgressBar,
            tapAction = template.tapAction
        )
    }

    fun toTemplate(config: WidgetConfig, name: String): WidgetTemplate = WidgetTemplate(
        name = name.trim(),
        sizeType = config.sizeType,
        preset = config.preset,
        bgSource = config.bgSource,
        bgSolidColorArgb = config.bgSolidColorArgb,
        bgPhotoPath = config.bgPhotoPath?.takeIf { config.bgSource == WidgetBgSource.CUSTOM_PHOTO },
        bgOpacity = config.bgOpacity,
        bgScrimOpacity = config.bgScrimOpacity,
        bgBlurRadius = config.bgBlurRadius,
        cornerStyle = config.cornerStyle,
        showBorder = config.showBorder,
        textAlign = config.textAlign,
        fontScale = config.fontScale,
        textColorMode = config.textColorMode,
        customTextColorArgb = config.customTextColorArgb,
        enableDropShadow = config.enableDropShadow,
        unitMode = config.unitMode,
        showTargetDate = config.showTargetDate,
        showCategoryTag = config.showCategoryTag,
        showMiniProgressBar = config.showMiniProgressBar,
        tapAction = config.tapAction
    )
}
