package com.chronoscroll.app.domain.model

enum class TimerType {
    COUNTDOWN,
    COUNTUP
}

enum class ExpirationRule {
    STOP_AT_ZERO,
    AUTO_CONVERT_TO_COUNTUP
}

enum class TimeUnitFormat {
    YMD,
    TOTAL_DAYS,
    TOTAL_WEEKS;

    fun next(): TimeUnitFormat = when (this) {
        YMD -> TOTAL_DAYS
        TOTAL_DAYS -> TOTAL_WEEKS
        TOTAL_WEEKS -> YMD
    }
}

enum class TimerModuleType {
    PROGRESS_BAR,
    MILESTONES,
    NOTES,
    RECURRENCE_LUNAR
}

enum class RecurrenceType {
    NONE,
    MONTHLY,
    YEARLY,
    CUSTOM_DAYS
}

enum class BackgroundMode {
    FOLLOW_GLOBAL,
    SOLID_COLOR,
    PHOTO
}

enum class GlobalBackgroundMode {
    SOLID_COLOR,
    PHOTO
}

enum class SortMode {
    SMART_DEFAULT,
    MANUAL_DRAG,
    CREATED_TIME
}

enum class ViewDensity {
    COMPACT_LIST,
    COMFORTABLE_CARD
}

enum class ThemeMode {
    LIGHT,
    DARK,
    SYSTEM
}

enum class HomeTab {
    ALL,
    COUNTDOWN,
    COUNTUP
}

enum class QuickBlockPreset(
    val displayName: String,
    val description: String,
    val defaultModules: Set<TimerModuleType>,
    val defaultIncludeStartDay: Boolean
) {
    GOAL_EFFICIENCY(
        displayName = "目标效率",
        description = "预置进度条与里程碑，不计起始日",
        defaultModules = setOf(TimerModuleType.PROGRESS_BAR, TimerModuleType.MILESTONES),
        defaultIncludeStartDay = false
    ),
    LIFE_MEMORY(
        displayName = "生活纪念",
        description = "预置周期农历与节点笔记，计入起始日",
        defaultModules = setOf(TimerModuleType.RECURRENCE_LUNAR, TimerModuleType.NOTES),
        defaultIncludeStartDay = true
    )
}
