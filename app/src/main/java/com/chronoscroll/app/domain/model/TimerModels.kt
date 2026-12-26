package com.chronoscroll.app.domain.model

import java.time.LocalDate

data class TimerBackgroundConfig(
    val mode: BackgroundMode = BackgroundMode.FOLLOW_GLOBAL,
    val solidColorArgb: Long? = null,
    val photoPath: String? = null,
    val scrimOpacity: Float = 0.35f,
    val blurRadius: Float = 0f
)

data class RecurrenceConfig(
    val type: RecurrenceType = RecurrenceType.NONE,
    val customIntervalDays: Int = 0,
    val useLunar: Boolean = false,
    val lunarMonth: Int? = null,
    val lunarDay: Int? = null,
    val isLunarLeapMonth: Boolean = false
)

data class ReminderConfig(
    val notifyOnDay: Boolean = false,
    val advanceNotifyDays: List<Int> = emptyList(),
    val notifyHundredDayMilestone: Boolean = false,
    val notifyAnniversary: Boolean = false,
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0
)

data class TimerEvent(
    val id: Long = 0,
    val title: String,
    val type: TimerType,
    /**
     * Timezone-agnostic ISO LocalDate for date-only timers (YYYY-MM-DD).
     * Never shifts by ±1 day when traveling across timezones.
     */
    val targetDate: LocalDate,
    /**
     * Optional start date for the Interval Progress Bar block.
     * Defaults to [createdAtDate] in UI/calculation when null.
     */
    val startDate: LocalDate? = null,
    val hasTimePrecision: Boolean = false,
    /**
     * UTC epoch milliseconds used strictly when [hasTimePrecision] is true.
     */
    val targetEpochMillis: Long? = null,
    val includeStartDay: Boolean = false,
    val expirationRule: ExpirationRule = ExpirationRule.STOP_AT_ZERO,
    val categoryId: Long? = null,
    val isPinned: Boolean = false,
    val manualOrder: Int = 0,
    val isArchived: Boolean = false,
    val archivedAtEpochMillis: Long? = null,
    val preferredUnit: TimeUnitFormat = TimeUnitFormat.TOTAL_DAYS,
    val enabledModules: Set<TimerModuleType> = emptySet(),
    val background: TimerBackgroundConfig = TimerBackgroundConfig(),
    val recurrence: RecurrenceConfig = RecurrenceConfig(),
    val reminder: ReminderConfig = ReminderConfig(),
    val createdAtDate: LocalDate = LocalDate.now(),
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

data class Milestone(
    val id: Long = 0,
    val timerId: Long,
    val title: String,
    val targetDate: LocalDate,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

data class MilestoneNote(
    val id: Long = 0,
    val timerId: Long,
    val content: String,
    /**
     * Snapshot of the timer's progress label at creation time (e.g., "第 100 天", "还剩 45 天").
     */
    val progressStampLabel: String,
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

data class Category(
    val id: Long = 0,
    val name: String,
    val colorArgb: Long = 0xFF152033L,
    val isDefault: Boolean = false,
    val sortOrder: Int = 0
)

data class TimerWithDetails(
    val timer: TimerEvent,
    val category: Category? = null,
    val milestones: List<Milestone> = emptyList(),
    val notes: List<MilestoneNote> = emptyList()
)
