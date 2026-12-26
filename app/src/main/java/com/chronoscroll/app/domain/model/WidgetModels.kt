package com.chronoscroll.app.domain.model

enum class WidgetSizeType {
    STRIP_2X1,
    FOCUS_2X2,
    RULER_4X1,
    BOARD_4X2
}

enum class WidgetPresetType(val displayName: String) {
    PAPER_MINIMAL("纸感极简"),
    WALLPAPER_BLEND("壁纸融合"),
    TIME_RULER("时间标尺"),
    ATMOSPHERE_CARD("氛围卡片")
}

enum class WidgetBoardSource(val displayName: String) {
    ALL_PINNED("全部置顶"),
    BY_CATEGORY("指定分类"),
    MANUAL_SELECTION("手动勾选")
}

enum class WidgetBgSource(val displayName: String) {
    FOLLOW_EVENT("跟随事件"),
    SOLID_COLOR("纯色"),
    CUSTOM_PHOTO("自定义图片"),
    MATERIAL_YOU("跟随系统动态色")
}

enum class WidgetCornerStyle(val displayName: String, val radiusDp: Int) {
    SHARP("方角", 4),
    SMALL("微圆", 12),
    SYSTEM_ROUND("系统圆角", 24)
}

enum class WidgetTextAlign(val displayName: String) {
    START("左对齐"),
    CENTER("居中"),
    END("右对齐")
}

enum class WidgetTextColorMode(val displayName: String) {
    AUTO_CONTRAST("自动对比"),
    WHITE("纯白"),
    DEEP_INK("深墨蓝"),
    CUSTOM("自定义")
}

enum class WidgetUnitMode(val displayName: String) {
    FOLLOW_APP("跟随应用"),
    DAYS_ONLY("仅天数"),
    YMD("年月日"),
    PERCENTAGE("进度百分比")
}

enum class WidgetTapAction(val displayName: String) {
    OPEN_DETAIL("打开详情"),
    CYCLE_UNIT("切换单位")
}

data class WidgetConfig(
    val appWidgetId: Int,
    val sizeType: WidgetSizeType,
    val preset: WidgetPresetType = WidgetPresetType.PAPER_MINIMAL,
    val timerId: Long? = null,
    val boardSource: WidgetBoardSource = WidgetBoardSource.ALL_PINNED,
    val boardCategoryId: Long? = null,
    val boardSelectedTimerIds: List<Long> = emptyList(),
    val bgSource: WidgetBgSource = WidgetBgSource.FOLLOW_EVENT,
    val bgSolidColorArgb: Long = 0xFFFAF9F6L,
    val bgPhotoPath: String? = null,
    val bgOpacity: Float = 1.0f,
    val bgScrimOpacity: Float = 0.35f,
    val bgBlurRadius: Float = 0f,
    val cornerStyle: WidgetCornerStyle = WidgetCornerStyle.SYSTEM_ROUND,
    val showBorder: Boolean = true,
    val textAlign: WidgetTextAlign = WidgetTextAlign.START,
    val fontScale: Float = 1.0f,
    val textColorMode: WidgetTextColorMode = WidgetTextColorMode.AUTO_CONTRAST,
    val customTextColorArgb: Long = 0xFF152033L,
    val enableDropShadow: Boolean = false,
    val unitMode: WidgetUnitMode = WidgetUnitMode.FOLLOW_APP,
    val showTargetDate: Boolean = true,
    val showCategoryTag: Boolean = true,
    val showMiniProgressBar: Boolean = true,
    val tapAction: WidgetTapAction = WidgetTapAction.OPEN_DETAIL,
    val cachedBgPath: String? = null,
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

data class WidgetTemplate(
    val id: Long = 0,
    val name: String,
    val sizeType: WidgetSizeType,
    val preset: WidgetPresetType,
    val bgSource: WidgetBgSource,
    val bgSolidColorArgb: Long,
    val bgPhotoPath: String? = null,
    val bgOpacity: Float,
    val bgScrimOpacity: Float,
    val bgBlurRadius: Float,
    val cornerStyle: WidgetCornerStyle,
    val showBorder: Boolean,
    val textAlign: WidgetTextAlign,
    val fontScale: Float,
    val textColorMode: WidgetTextColorMode,
    val customTextColorArgb: Long,
    val enableDropShadow: Boolean,
    val unitMode: WidgetUnitMode,
    val showTargetDate: Boolean,
    val showCategoryTag: Boolean,
    val showMiniProgressBar: Boolean,
    val tapAction: WidgetTapAction,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)
