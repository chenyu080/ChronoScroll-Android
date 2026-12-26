package com.chronoscroll.app.domain.model

import java.util.Locale

data class TimeCalculationResult(
    val effectiveType: TimerType,
    val isAutoConverted: Boolean,
    val isEnded: Boolean,
    val isToday: Boolean,
    val isFutureStartForCountUp: Boolean,
    /**
     * Unsigned total days count used for hero display & sorting.
     */
    val totalDays: Long,
    val totalWeeks: Long,
    val remainingDaysAfterWeeks: Long,
    val years: Int,
    val months: Int,
    val days: Int,
    val remainingHours: Long? = null,
    val remainingMinutes: Long? = null,
    /**
     * Semantic prefix copy:
     * - Countdown: "还剩" (or "" when "就是今天" / "已结束")
     * - Count-up (includeStartDay = false): "已过去" (or "" when "今天开始")
     * - Count-up (includeStartDay = true): "第"
     */
    val prefixLabel: String,
    /**
     * Primary hero value with unit (e.g., "1 天", "就是今天", "今天开始", "3 小时 20 分", "100 天").
     */
    val primaryFormatted: String,
    /**
     * Full readable stamp for Milestone Notes (e.g., "第 100 天", "已过去 12 天", "还剩 45 天", "就是今天").
     */
    val progressStampLabel: String,
    val progressPercent: Double? = null
) {
    val progressFormatted: String?
        get() = progressPercent?.let { String.format(Locale.US, "%.1f%%", it) }

    fun formatYmd(): String {
        if (isEnded) return "已结束"
        if (isFutureStartForCountUp) {
            return if (totalDays == 1L) "明天开始" else "${totalDays} 天后开始"
        }
        val hasPreciseHm = effectiveType == TimerType.COUNTDOWN && remainingHours != null && remainingMinutes != null
        if (hasPreciseHm && totalDays == 0L) {
            return formatHoursMinutes(remainingHours!!, remainingMinutes!!)
        }
        if (isToday && totalDays == 0L) {
            return if (effectiveType == TimerType.COUNTDOWN) "就是今天" else "今天开始"
        }
        val parts = buildList {
            if (years > 0) add("${years}年")
            if (months > 0) add("${months}个月")
            if (days > 0 || isEmpty()) add("${days}天")
        }
        val base = parts.joinToString("")
        if (hasPreciseHm) {
            val hm = formatHoursMinutesOrEmpty(remainingHours!!, remainingMinutes!!)
            return if (hm.isNotEmpty()) "$base $hm" else base
        }
        return base
    }

    fun formatTotalDays(): String {
        if (isEnded) return "已结束"
        if (isFutureStartForCountUp) {
            return if (totalDays == 1L) "明天开始" else "${totalDays} 天后开始"
        }
        val hasPreciseHm = effectiveType == TimerType.COUNTDOWN && remainingHours != null && remainingMinutes != null
        if (hasPreciseHm && totalDays == 0L) {
            return formatHoursMinutes(remainingHours!!, remainingMinutes!!)
        }
        if (isToday && totalDays == 0L) {
            return if (effectiveType == TimerType.COUNTDOWN) "就是今天" else "今天开始"
        }
        val base = "$totalDays 天"
        if (hasPreciseHm) {
            val hm = formatHoursMinutesOrEmpty(remainingHours!!, remainingMinutes!!)
            return if (hm.isNotEmpty()) "$base $hm" else base
        }
        return base
    }

    fun formatTotalWeeks(): String {
        if (isEnded) return "已结束"
        if (isFutureStartForCountUp) {
            return if (totalDays == 1L) "明天开始" else "${totalDays} 天后开始"
        }
        val hasPreciseHm = effectiveType == TimerType.COUNTDOWN && remainingHours != null && remainingMinutes != null
        if (hasPreciseHm && totalDays == 0L) {
            return formatHoursMinutes(remainingHours!!, remainingMinutes!!)
        }
        if (isToday && totalDays == 0L) {
            return if (effectiveType == TimerType.COUNTDOWN) "就是今天" else "今天开始"
        }
        val base = if (totalWeeks == 0L) {
            "$totalDays 天"
        } else if (remainingDaysAfterWeeks == 0L) {
            "$totalWeeks 周"
        } else {
            "$totalWeeks 周 $remainingDaysAfterWeeks 天"
        }
        if (hasPreciseHm) {
            val hm = formatHoursMinutesOrEmpty(remainingHours!!, remainingMinutes!!)
            return if (hm.isNotEmpty()) "$base $hm" else base
        }
        return base
    }

    fun unitDisplay(unit: TimeUnitFormat): String = when (unit) {
        TimeUnitFormat.YMD -> formatYmd()
        TimeUnitFormat.TOTAL_DAYS -> formatTotalDays()
        TimeUnitFormat.TOTAL_WEEKS -> formatTotalWeeks()
    }

    companion object {
        fun formatHoursMinutes(hours: Long, minutes: Long): String {
            return when {
                hours > 0L && minutes > 0L -> "$hours 小时 $minutes 分"
                hours > 0L -> "$hours 小时"
                minutes > 0L -> "$minutes 分"
                else -> "不足 1 分"
            }
        }

        fun formatHoursMinutesOrEmpty(hours: Long, minutes: Long): String {
            return if (hours <= 0L && minutes <= 0L) {
                ""
            } else {
                formatHoursMinutes(hours, minutes)
            }
        }
    }
}
