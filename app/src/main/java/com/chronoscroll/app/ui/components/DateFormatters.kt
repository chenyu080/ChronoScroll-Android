package com.chronoscroll.app.ui.components

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object DateFormatters {
    private val chineseDateFormatter = DateTimeFormatter.ofPattern("yyyy年MM月dd日", Locale.SIMPLIFIED_CHINESE)
    private val shortDateFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd", Locale.US)
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("yyyy.MM.dd HH:mm", Locale.US)

    fun formatChineseDate(date: LocalDate): String = date.format(chineseDateFormatter)

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatDateTime(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
        Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(dateTimeFormatter)

    fun formatHourMinute(hour: Int, minute: Int): String =
        String.format(Locale.US, "%02d:%02d", hour, minute)

    /**
     * Replaces spaces before Chinese time units with non-breaking spaces so a number and its
     * unit never split across lines when wrapping on narrow cards or detail headers.
     */
    fun formatHeroDisplayText(raw: String): String =
        raw.replace(" 天", "\u00A0天")
            .replace(" 周", "\u00A0周")
            .replace(" 小时", "\u00A0小时")
            .replace(" 分", "\u00A0分")
}
