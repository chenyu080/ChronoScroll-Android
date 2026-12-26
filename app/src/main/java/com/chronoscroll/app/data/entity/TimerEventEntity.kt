package com.chronoscroll.app.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "timer_events",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["isArchived"]),
        Index(value = ["isPinned"])
    ]
)
data class TimerEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val type: String,
    val targetDateIso: String,
    val startDateIso: String? = null,
    val hasTimePrecision: Boolean = false,
    val targetEpochMillis: Long? = null,
    val includeStartDay: Boolean = false,
    val expirationRule: String,
    val categoryId: Long? = null,
    val isPinned: Boolean = false,
    val manualOrder: Int = 0,
    val isArchived: Boolean = false,
    val archivedAtEpochMillis: Long? = null,
    val preferredUnit: String,
    val enabledModulesJson: String = "[]",
    val backgroundMode: String,
    val bgSolidColorArgb: Long? = null,
    val bgPhotoPath: String? = null,
    val bgScrimOpacity: Float = 0.35f,
    val bgBlurRadius: Float = 0f,
    val recurrenceType: String,
    val customIntervalDays: Int = 0,
    val useLunar: Boolean = false,
    val lunarMonth: Int? = null,
    val lunarDay: Int? = null,
    val isLunarLeapMonth: Boolean = false,
    val notifyOnDay: Boolean = false,
    val advanceNotifyDaysJson: String = "[]",
    val notifyHundredDayMilestone: Boolean = false,
    val notifyAnniversary: Boolean = false,
    val notifyHour: Int = 9,
    val notifyMinute: Int = 0,
    val createdAtDateIso: String,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long
)
