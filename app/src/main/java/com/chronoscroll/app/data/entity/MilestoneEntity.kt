package com.chronoscroll.app.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = TimerEventEntity::class,
            parentColumns = ["id"],
            childColumns = ["timerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["timerId"])]
)
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timerId: Long,
    val title: String,
    val targetDateIso: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtEpochMillis: Long
)
