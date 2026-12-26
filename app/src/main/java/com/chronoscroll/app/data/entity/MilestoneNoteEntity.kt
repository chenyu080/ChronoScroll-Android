package com.chronoscroll.app.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "milestone_notes",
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
data class MilestoneNoteEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timerId: Long,
    val content: String,
    val progressStampLabel: String,
    val createdAtEpochMillis: Long
)
