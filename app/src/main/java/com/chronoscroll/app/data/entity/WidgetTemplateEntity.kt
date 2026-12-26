package com.chronoscroll.app.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "widget_templates")
data class WidgetTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val sizeType: String,
    val preset: String,
    val bgSource: String,
    val bgSolidColorArgb: Long,
    val bgPhotoPath: String? = null,
    val bgOpacity: Float,
    val bgScrimOpacity: Float,
    val bgBlurRadius: Float,
    val cornerStyle: String,
    val showBorder: Boolean,
    val textAlign: String,
    val fontScale: Float,
    val textColorMode: String,
    val customTextColorArgb: Long,
    val enableDropShadow: Boolean,
    val unitMode: String,
    val showTargetDate: Boolean,
    val showCategoryTag: Boolean,
    val showMiniProgressBar: Boolean,
    val tapAction: String,
    val createdAtEpochMillis: Long
)
