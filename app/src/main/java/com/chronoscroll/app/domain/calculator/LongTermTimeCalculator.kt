package com.chronoscroll.app.domain.calculator

import com.chronoscroll.app.domain.model.ExpirationRule
import com.chronoscroll.app.domain.model.TimeCalculationResult
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.Period
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/**
 * Stateless dynamic time engine for 时间卷轴 (ChronoScroll).
 *
 * Never persists computed day counters — computes all values strictly from reference dates/instants
 * against the supplied current clock.
 *
 * - Date-only events use timezone-agnostic [LocalDate] diffs.
 * - Hour:Minute precision events use UTC epoch milliseconds ([Instant]) for exact global countdowns.
 */
class LongTermTimeCalculator {

    fun calculate(
        timer: TimerEvent,
        nowDate: LocalDate = LocalDate.now(),
        nowInstant: Instant = Instant.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): TimeCalculationResult {
        val progressPercent = computeProgressPercent(timer, nowDate)

        // Hour:Minute precision countdown/count-up using UTC epoch millis
        if (timer.hasTimePrecision && timer.targetEpochMillis != null) {
            val targetInstant = Instant.ofEpochMilli(timer.targetEpochMillis)
            val targetLocalDate = targetInstant.atZone(zoneId).toLocalDate()
            return calculatePrecise(
                timer = timer,
                nowDate = nowDate,
                nowInstant = nowInstant,
                targetInstant = targetInstant,
                targetLocalDate = targetLocalDate,
                zoneId = zoneId,
                progressPercent = progressPercent
            )
        }

        // Default timezone-safe date-only calculation
        return when (timer.type) {
            TimerType.COUNTDOWN -> calculateDateOnlyCountdown(timer, nowDate, progressPercent)
            TimerType.COUNTUP -> calculateDateOnlyCountUp(
                startDate = timer.targetDate,
                nowDate = nowDate,
                includeStartDay = timer.includeStartDay,
                isAutoConverted = false,
                progressPercent = progressPercent
            )
        }
    }

    private fun calculatePrecise(
        timer: TimerEvent,
        nowDate: LocalDate,
        nowInstant: Instant,
        targetInstant: Instant,
        targetLocalDate: LocalDate,
        zoneId: ZoneId,
        progressPercent: Double?
    ): TimeCalculationResult {
        val diffMillis = targetInstant.toEpochMilli() - nowInstant.toEpochMilli()
        val duration = Duration.ofMillis(diffMillis)

        return if (timer.type == TimerType.COUNTDOWN) {
            if (diffMillis > 0L) {
                val totalMinutes = duration.toMinutes()
                val exactWholeDays = totalMinutes / (24L * 60L)
                val remHours = (totalMinutes / 60L) % 24L
                val remMinutes = totalMinutes % 60L
                if (exactWholeDays == 0L) {
                    val daysDiff = ChronoUnit.DAYS.between(nowDate, targetLocalDate)
                    val hmText = TimeCalculationResult.formatHoursMinutes(remHours, remMinutes)
                    TimeCalculationResult(
                        effectiveType = TimerType.COUNTDOWN,
                        isAutoConverted = false,
                        isEnded = false,
                        isToday = daysDiff <= 0L,
                        isFutureStartForCountUp = false,
                        totalDays = 0L,
                        totalWeeks = 0L,
                        remainingDaysAfterWeeks = 0L,
                        years = 0,
                        months = 0,
                        days = 0,
                        remainingHours = remHours,
                        remainingMinutes = remMinutes,
                        prefixLabel = "还剩",
                        primaryFormatted = hmText,
                        progressStampLabel = "还剩 $hmText",
                        progressPercent = progressPercent
                    )
                } else {
                    val nowZoned = nowInstant.atZone(zoneId)
                    val targetZoned = targetInstant.atZone(zoneId)
                    val periodEndDate = if (targetZoned.toLocalTime().isBefore(nowZoned.toLocalTime())) {
                        targetZoned.toLocalDate().minusDays(1)
                    } else {
                        targetZoned.toLocalDate()
                    }
                    val period = Period.between(nowZoned.toLocalDate(), periodEndDate)
                    val hmSuffix = TimeCalculationResult.formatHoursMinutesOrEmpty(remHours, remMinutes)
                    val primaryFormatted = if (hmSuffix.isEmpty()) {
                        "$exactWholeDays 天"
                    } else {
                        "$exactWholeDays 天 $hmSuffix"
                    }
                    TimeCalculationResult(
                        effectiveType = TimerType.COUNTDOWN,
                        isAutoConverted = false,
                        isEnded = false,
                        isToday = false,
                        isFutureStartForCountUp = false,
                        totalDays = exactWholeDays,
                        totalWeeks = exactWholeDays / 7L,
                        remainingDaysAfterWeeks = exactWholeDays % 7L,
                        years = period.years.coerceAtLeast(0),
                        months = period.months.coerceAtLeast(0),
                        days = period.days.coerceAtLeast(0),
                        remainingHours = remHours,
                        remainingMinutes = remMinutes,
                        prefixLabel = "还剩",
                        primaryFormatted = primaryFormatted,
                        progressStampLabel = "还剩 $primaryFormatted",
                        progressPercent = progressPercent
                    )
                }
            } else {
                // Reached or passed target instant
                if (timer.expirationRule == ExpirationRule.AUTO_CONVERT_TO_COUNTUP) {
                    val elapsedMillis = -diffMillis
                    val elapsedDays = elapsedMillis / MILLIS_PER_DAY
                    val effectiveStartDate = targetLocalDate
                    val period = if (!effectiveStartDate.isAfter(nowDate)) {
                        Period.between(effectiveStartDate, nowDate)
                    } else {
                        Period.ZERO
                    }
                    val totalElapsedDays = if (timer.includeStartDay) {
                        elapsedDays + 1L
                    } else {
                        elapsedDays
                    }
                    val prefix = if (timer.includeStartDay) "第" else "已过去"
                    val primary = if (totalElapsedDays == 0L && !timer.includeStartDay) {
                        "今天开始"
                    } else {
                        "$totalElapsedDays 天"
                    }
                    val stamp = when {
                        timer.includeStartDay -> "第 $totalElapsedDays 天"
                        totalElapsedDays == 0L -> "今天开始"
                        else -> "已过去 $totalElapsedDays 天"
                    }
                    TimeCalculationResult(
                        effectiveType = TimerType.COUNTUP,
                        isAutoConverted = true,
                        isEnded = false,
                        isToday = totalElapsedDays == 0L,
                        isFutureStartForCountUp = false,
                        totalDays = totalElapsedDays,
                        totalWeeks = totalElapsedDays / 7L,
                        remainingDaysAfterWeeks = totalElapsedDays % 7L,
                        years = period.years.coerceAtLeast(0),
                        months = period.months.coerceAtLeast(0),
                        days = period.days.coerceAtLeast(0),
                        prefixLabel = prefix,
                        primaryFormatted = primary,
                        progressStampLabel = stamp,
                        progressPercent = 100.0.takeIf { progressPercent != null }
                    )
                } else {
                    TimeCalculationResult(
                        effectiveType = TimerType.COUNTDOWN,
                        isAutoConverted = false,
                        isEnded = true,
                        isToday = false,
                        isFutureStartForCountUp = false,
                        totalDays = 0L,
                        totalWeeks = 0L,
                        remainingDaysAfterWeeks = 0L,
                        years = 0,
                        months = 0,
                        days = 0,
                        prefixLabel = "",
                        primaryFormatted = "已结束",
                        progressStampLabel = "已结束",
                        progressPercent = 100.0.takeIf { progressPercent != null }
                    )
                }
            }
        } else {
            // Precise count-up: compute days/period from targetLocalDate
            calculateDateOnlyCountUp(
                startDate = targetLocalDate,
                nowDate = nowDate,
                includeStartDay = timer.includeStartDay,
                isAutoConverted = false,
                progressPercent = progressPercent
            )
        }
    }

    private fun calculateDateOnlyCountdown(
        timer: TimerEvent,
        nowDate: LocalDate,
        progressPercent: Double?
    ): TimeCalculationResult {
        val diffDays = ChronoUnit.DAYS.between(nowDate, timer.targetDate)
        return when {
            diffDays > 0L -> {
                val period = Period.between(nowDate, timer.targetDate)
                TimeCalculationResult(
                    effectiveType = TimerType.COUNTDOWN,
                    isAutoConverted = false,
                    isEnded = false,
                    isToday = false,
                    isFutureStartForCountUp = false,
                    totalDays = diffDays,
                    totalWeeks = ChronoUnit.WEEKS.between(nowDate, timer.targetDate),
                    remainingDaysAfterWeeks = diffDays % 7L,
                    years = period.years,
                    months = period.months,
                    days = period.days,
                    prefixLabel = "还剩",
                    primaryFormatted = "$diffDays 天",
                    progressStampLabel = "还剩 $diffDays 天",
                    progressPercent = progressPercent
                )
            }
            diffDays == 0L -> {
                TimeCalculationResult(
                    effectiveType = TimerType.COUNTDOWN,
                    isAutoConverted = false,
                    isEnded = false,
                    isToday = true,
                    isFutureStartForCountUp = false,
                    totalDays = 0L,
                    totalWeeks = 0L,
                    remainingDaysAfterWeeks = 0L,
                    years = 0,
                    months = 0,
                    days = 0,
                    prefixLabel = "",
                    primaryFormatted = "就是今天",
                    progressStampLabel = "就是今天",
                    progressPercent = progressPercent?.let { 100.0 }
                )
            }
            else -> {
                // Past target date
                if (timer.expirationRule == ExpirationRule.AUTO_CONVERT_TO_COUNTUP) {
                    calculateDateOnlyCountUp(
                        startDate = timer.targetDate,
                        nowDate = nowDate,
                        includeStartDay = timer.includeStartDay,
                        isAutoConverted = true,
                        progressPercent = progressPercent?.let { 100.0 }
                    )
                } else {
                    TimeCalculationResult(
                        effectiveType = TimerType.COUNTDOWN,
                        isAutoConverted = false,
                        isEnded = true,
                        isToday = false,
                        isFutureStartForCountUp = false,
                        totalDays = 0L,
                        totalWeeks = 0L,
                        remainingDaysAfterWeeks = 0L,
                        years = 0,
                        months = 0,
                        days = 0,
                        prefixLabel = "",
                        primaryFormatted = "已结束",
                        progressStampLabel = "已结束",
                        progressPercent = progressPercent?.let { 100.0 }
                    )
                }
            }
        }
    }

    private fun calculateDateOnlyCountUp(
        startDate: LocalDate,
        nowDate: LocalDate,
        includeStartDay: Boolean,
        isAutoConverted: Boolean,
        progressPercent: Double?
    ): TimeCalculationResult {
        val rawDays = ChronoUnit.DAYS.between(startDate, nowDate)
        if (rawDays < 0L) {
            val daysUntilStart = -rawDays
            val period = Period.between(nowDate, startDate)
            return TimeCalculationResult(
                effectiveType = TimerType.COUNTUP,
                isAutoConverted = isAutoConverted,
                isEnded = false,
                isToday = false,
                isFutureStartForCountUp = true,
                totalDays = daysUntilStart,
                totalWeeks = daysUntilStart / 7L,
                remainingDaysAfterWeeks = daysUntilStart % 7L,
                years = period.years,
                months = period.months,
                days = period.days,
                prefixLabel = "",
                primaryFormatted = if (daysUntilStart == 1L) "明天开始" else "$daysUntilStart 天后开始",
                progressStampLabel = if (daysUntilStart == 1L) "明天开始" else "$daysUntilStart 天后开始",
                progressPercent = progressPercent
            )
        }

        val countedDays = if (includeStartDay) rawDays + 1L else rawDays
        val periodEnd = if (includeStartDay) nowDate.plusDays(1) else nowDate
        val period = Period.between(startDate, periodEnd)

        val prefixLabel: String
        val primaryFormatted: String
        val progressStampLabel: String
        if (includeStartDay) {
            prefixLabel = "第"
            primaryFormatted = "$countedDays 天"
            progressStampLabel = "第 $countedDays 天"
        } else {
            if (countedDays == 0L) {
                prefixLabel = ""
                primaryFormatted = "今天开始"
                progressStampLabel = "今天开始"
            } else {
                prefixLabel = "已过去"
                primaryFormatted = "$countedDays 天"
                progressStampLabel = "已过去 $countedDays 天"
            }
        }

        return TimeCalculationResult(
            effectiveType = TimerType.COUNTUP,
            isAutoConverted = isAutoConverted,
            isEnded = false,
            isToday = rawDays == 0L,
            isFutureStartForCountUp = false,
            totalDays = countedDays,
            totalWeeks = countedDays / 7L,
            remainingDaysAfterWeeks = countedDays % 7L,
            years = period.years,
            months = period.months,
            days = period.days,
            prefixLabel = prefixLabel,
            primaryFormatted = primaryFormatted,
            progressStampLabel = progressStampLabel,
            progressPercent = progressPercent
        )
    }

    /**
     * Computes interval progress between `startDate ?: createdAtDate` and `targetDate`.
     * Clamped strictly to `0.0..100.0`. Returns null for open-ended count-ups without a distinct end.
     */
    fun computeProgressPercent(timer: TimerEvent, nowDate: LocalDate): Double? {
        if (timer.type != TimerType.COUNTDOWN) return null
        val start = timer.startDate ?: timer.createdAtDate
        val end = timer.targetDate
        val totalDays = ChronoUnit.DAYS.between(start, end)
        if (totalDays <= 0L) {
            return if (!nowDate.isBefore(end)) 100.0 else 0.0
        }
        val elapsedDays = ChronoUnit.DAYS.between(start, nowDate)
        val rawPercent = (elapsedDays.toDouble() / totalDays.toDouble()) * 100.0
        return rawPercent.coerceIn(0.0, 100.0)
    }

    companion object {
        private const val MILLIS_PER_DAY = 86_400_000L
    }
}
