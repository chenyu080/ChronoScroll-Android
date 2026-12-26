package com.chronoscroll.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "widget_configs")
data class WidgetConfigEntity(
    @PrimaryKey
    val appWidgetId: Int,
    val sizeType: String,
    val preset: String,
    val timerId: Long? = null,
    val boardSource: String,
    val boardCategoryId: Long? = null,
    val boardSelectedTimerIdsJson: String = "[]",
    val bgSource: String,
    val bgSolidColorArgb: Long,
    val bgPhotoPath: String? = null,
    val bgOpacity: Float = 1.0f,
    val bgScrimOpacity: Float = 0.35f,
    val bgBlurRadius: Float = 0f,
    val cornerStyle: String,
    val showBorder: Boolean = true,
    val textAlign: String,
    val fontScale: Float = 1.0f,
    val textColorMode: String,
    val customTextColorArgb: Long,
    val enableDropShadow: Boolean = false,
    val unitMode: String,
    val showTargetDate: Boolean = true,
    val showCategoryTag: Boolean = true,
    val showMiniProgressBar: Boolean = true,
    val tapAction: String,
    val cachedBgPath: String? = null,
    val updatedAtEpochMillis: Long
)
