package com.chronoscroll.app

import com.chronoscroll.app.domain.calculator.LongTermTimeCalculator
import com.chronoscroll.app.domain.model.ExpirationRule
import com.chronoscroll.app.domain.model.TimeUnitFormat
import com.chronoscroll.app.domain.model.TimerEvent
import com.chronoscroll.app.domain.model.TimerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

class LongTermTimeCalculatorTest {

    private val calculator = LongTermTimeCalculator()

    @Test
    fun countdown_tomorrow_showsRemainingOneDay() {
        val today = LocalDate.of(2026, 6, 1)
        val timer = TimerEvent(
            title = "交稿",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2026, 6, 2),
            createdAtDate = LocalDate.of(2026, 5, 1)
        )

        val result = calculator.calculate(timer, nowDate = today)

        assertEquals(TimerType.COUNTDOWN, result.effectiveType)
        assertFalse(result.isEnded)
        assertFalse(result.isToday)
        assertEquals(1L, result.totalDays)
        assertEquals("还剩", result.prefixLabel)
        assertEquals("1 天", result.primaryFormatted)
        assertEquals("还剩 1 天", result.progressStampLabel)
    }

    @Test
    fun countdown_today_dateOnly_showsJustToday() {
        val today = LocalDate.of(2026, 6, 1)
        val timer = TimerEvent(
            title = "发布会",
            type = TimerType.COUNTDOWN,
            targetDate = today,
            createdAtDate = LocalDate.of(2026, 5, 1)
        )

        val result = calculator.calculate(timer, nowDate = today)

        assertTrue(result.isToday)
        assertFalse(result.isEnded)
        assertEquals(0L, result.totalDays)
        assertEquals("", result.prefixLabel)
        assertEquals("就是今天", result.primaryFormatted)
        assertEquals("就是今天", result.progressStampLabel)
        assertEquals("100.0%", result.progressFormatted)
    }

    @Test
    fun countdown_today_hourMinutePrecision_showsExactHoursAndMinutes() {
        val zone = ZoneId.of("Asia/Shanghai")
        val nowZoned = ZonedDateTime.of(2026, 6, 1, 10, 0, 0, 0, zone)
        val targetZoned = ZonedDateTime.of(2026, 6, 1, 13, 25, 0, 0, zone)
        val timer = TimerEvent(
            title = "面试",
            type = TimerType.COUNTDOWN,
            targetDate = targetZoned.toLocalDate(),
            hasTimePrecision = true,
            targetEpochMillis = targetZoned.toInstant().toEpochMilli(),
            createdAtDate = LocalDate.of(2026, 5, 1)
        )

        val result = calculator.calculate(
            timer = timer,
            nowDate = nowZoned.toLocalDate(),
            nowInstant = nowZoned.toInstant(),
            zoneId = zone
        )

        assertTrue(result.isToday)
        assertEquals("还剩", result.prefixLabel)
        assertEquals(3L, result.remainingHours)
        assertEquals(25L, result.remainingMinutes)
        assertEquals("3 小时 25 分", result.primaryFormatted)
    }

    @Test
    fun countdown_expired_stopAtZero_marksEnded() {
        val today = LocalDate.of(2026, 6, 10)
        val timer = TimerEvent(
            title = "考试",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2026, 6, 5),
            expirationRule = ExpirationRule.STOP_AT_ZERO,
            createdAtDate = LocalDate.of(2026, 5, 1)
        )

        val result = calculator.calculate(timer, nowDate = today)

        assertEquals(TimerType.COUNTDOWN, result.effectiveType)
        assertTrue(result.isEnded)
        assertEquals(0L, result.totalDays)
        assertEquals("已结束", result.primaryFormatted)
    }

    @Test
    fun countdown_expired_autoConvert_becomesCountUp() {
        val today = LocalDate.of(2026, 6, 10)
        val timer = TimerEvent(
            title = "搬家",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2026, 6, 5),
            expirationRule = ExpirationRule.AUTO_CONVERT_TO_COUNTUP,
            includeStartDay = false,
            createdAtDate = LocalDate.of(2026, 5, 1)
        )

        val result = calculator.calculate(timer, nowDate = today)

        assertEquals(TimerType.COUNTUP, result.effectiveType)
        assertTrue(result.isAutoConverted)
        assertFalse(result.isEnded)
        assertEquals(5L, result.totalDays)
        assertEquals("已过去", result.prefixLabel)
        assertEquals("5 天", result.primaryFormatted)
    }

    @Test
    fun countUp_excludeStartDay_semantics() {
        val start = LocalDate.of(2026, 3, 10)
        val timer = TimerEvent(
            title = "戒糖",
            type = TimerType.COUNTUP,
            targetDate = start,
            includeStartDay = false,
            createdAtDate = start
        )

        val day0 = calculator.calculate(timer, nowDate = start)
        assertEquals(0L, day0.totalDays)
        assertEquals("", day0.prefixLabel)
        assertEquals("今天开始", day0.primaryFormatted)

        val day1 = calculator.calculate(timer, nowDate = start.plusDays(1))
        assertEquals(1L, day1.totalDays)
        assertEquals("已过去", day1.prefixLabel)
        assertEquals("1 天", day1.primaryFormatted)
        assertNull(day1.progressPercent)
    }

    @Test
    fun countUp_includeStartDay_semantics() {
        val start = LocalDate.of(2026, 3, 10)
        val timer = TimerEvent(
            title = "纪念日",
            type = TimerType.COUNTUP,
            targetDate = start,
            includeStartDay = true,
            createdAtDate = start
        )

        val day1 = calculator.calculate(timer, nowDate = start)
        assertEquals(1L, day1.totalDays)
        assertEquals("第", day1.prefixLabel)
        assertEquals("1 天", day1.primaryFormatted)
        assertEquals("第 1 天", day1.progressStampLabel)

        val day2 = calculator.calculate(timer, nowDate = start.plusDays(1))
        assertEquals(2L, day2.totalDays)
        assertEquals("第 2 天", day2.progressStampLabel)

        val day100 = calculator.calculate(timer, nowDate = start.plusDays(99))
        assertEquals(100L, day100.totalDays)
        assertEquals("第 100 天", day100.progressStampLabel)
    }

    @Test
    fun leapYear_and_period_calendarPrecision() {
        // 2024 is leap year: Feb 28 -> Mar 1 is 2 days
        val leapTimer = TimerEvent(
            title = "闰年测试",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2024, 3, 1),
            createdAtDate = LocalDate.of(2024, 2, 1)
        )
        val leapResult = calculator.calculate(leapTimer, nowDate = LocalDate.of(2024, 2, 28))
        assertEquals(2L, leapResult.totalDays)
        assertEquals("2天", leapResult.formatYmd())

        // 2023 is non-leap year: Feb 28 -> Mar 1 is 1 day
        val nonLeapTimer = leapTimer.copy(targetDate = LocalDate.of(2023, 3, 1))
        val nonLeapResult = calculator.calculate(nonLeapTimer, nowDate = LocalDate.of(2023, 2, 28))
        assertEquals(1L, nonLeapResult.totalDays)

        // Jan 31 -> Mar 1 in leap year 2024: 1 month 1 day, 30 days
        val periodTimer = TimerEvent(
            title = "跨月",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2024, 3, 1),
            createdAtDate = LocalDate.of(2024, 1, 1)
        )
        val periodResult = calculator.calculate(periodTimer, nowDate = LocalDate.of(2024, 1, 31))
        assertEquals(30L, periodResult.totalDays)
        assertEquals(1, periodResult.months)
        assertEquals(1, periodResult.days)
        assertEquals("1个月1天", periodResult.formatYmd())

        // 2020-02-29 -> 2024-02-29: exactly 4 years, 1461 days
        val fourYearTimer = TimerEvent(
            title = "四年",
            type = TimerType.COUNTUP,
            targetDate = LocalDate.of(2020, 2, 29),
            includeStartDay = false,
            createdAtDate = LocalDate.of(2020, 2, 29)
        )
        val fourYearResult = calculator.calculate(fourYearTimer, nowDate = LocalDate.of(2024, 2, 29))
        assertEquals(1461L, fourYearResult.totalDays)
        assertEquals(4, fourYearResult.years)
        assertEquals(0, fourYearResult.months)
        assertEquals(0, fourYearResult.days)
        assertEquals("4年", fourYearResult.formatYmd())
    }

    @Test
    fun timezoneSafety_dateOnlyUnchangedAcrossZones_andUtcPrecisionConsistent() {
        val fixedDate = LocalDate.of(2026, 7, 1)
        val dateOnlyTimer = TimerEvent(
            title = "生日",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2026, 7, 11),
            createdAtDate = LocalDate.of(2026, 6, 1)
        )

        val zones = listOf(ZoneId.of("UTC"), ZoneId.of("Asia/Shanghai"), ZoneId.of("America/Los_Angeles"))
        zones.forEach { zone ->
            val res = calculator.calculate(
                timer = dateOnlyTimer,
                nowDate = fixedDate,
                nowInstant = Instant.parse("2026-07-01T23:30:00Z"),
                zoneId = zone
            )
            assertEquals("Date-only diff must remain identical in $zone", 10L, res.totalDays)
        }

        // UTC epoch H:M countdown remains identical duration regardless of observer zone
        val nowInstant = Instant.parse("2026-07-01T12:00:00Z")
        val targetInstant = Instant.parse("2026-07-01T17:45:00Z")
        val preciseTimer = TimerEvent(
            title = "发射",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2026, 7, 1),
            hasTimePrecision = true,
            targetEpochMillis = targetInstant.toEpochMilli(),
            createdAtDate = LocalDate.of(2026, 6, 1)
        )
        zones.forEach { zone ->
            val res = calculator.calculate(
                timer = preciseTimer,
                nowDate = nowInstant.atZone(zone).toLocalDate(),
                nowInstant = nowInstant,
                zoneId = zone
            )
            assertEquals(5L, res.remainingHours)
            assertEquals(45L, res.remainingMinutes)
        }
    }

    @Test
    fun progressPercentage_clampedAndOneDecimal_withCreatedAtFallback() {
        // 42.6% example: elapsed 426 / total 1000
        val start = LocalDate.of(2025, 1, 1)
        val end = start.plusDays(1000)
        val timer = TimerEvent(
            title = "长期计划",
            type = TimerType.COUNTDOWN,
            startDate = start,
            targetDate = end,
            createdAtDate = start
        )
        assertEquals("42.6%", calculator.calculate(timer, nowDate = start.plusDays(426)).progressFormatted)
        assertEquals("0.0%", calculator.calculate(timer, nowDate = start.minusDays(10)).progressFormatted)
        assertEquals("100.0%", calculator.calculate(timer, nowDate = end.plusDays(10)).progressFormatted)

        // Fallback to createdAtDate when startDate is null
        val fallbackTimer = timer.copy(startDate = null, createdAtDate = start)
        assertEquals("42.6%", calculator.calculate(fallbackTimer, nowDate = start.plusDays(426)).progressFormatted)
    }

    @Test
    fun unitCycling_formatsYmdDaysWeeks() {
        assertEquals(TimeUnitFormat.TOTAL_DAYS, TimeUnitFormat.YMD.next())
        assertEquals(TimeUnitFormat.TOTAL_WEEKS, TimeUnitFormat.TOTAL_DAYS.next())
        assertEquals(TimeUnitFormat.YMD, TimeUnitFormat.TOTAL_WEEKS.next())

        val timer = TimerEvent(
            title = "阅读",
            type = TimerType.COUNTDOWN,
            targetDate = LocalDate.of(2026, 1, 17),
            createdAtDate = LocalDate.of(2026, 1, 1)
        )
        val result = calculator.calculate(timer, nowDate = LocalDate.of(2026, 1, 1))
        assertEquals("16天", result.unitDisplay(TimeUnitFormat.YMD))
        assertEquals("16 天", result.unitDisplay(TimeUnitFormat.TOTAL_DAYS))
        assertEquals("2 周 2 天", result.unitDisplay(TimeUnitFormat.TOTAL_WEEKS))
    }

    @Test
    fun countdown_precise_over24Hours_retainsWholeDaysAcrossAllUnits() {
        val zone = ZoneId.of("Asia/Shanghai")
        val nowZoned = ZonedDateTime.of(2026, 12, 26, 0, 29, 0, 0, zone)
        val targetZoned = ZonedDateTime.of(2027, 1, 25, 9, 0, 0, 0, zone)
        val timer = TimerEvent(
            title = "精准远期",
            type = TimerType.COUNTDOWN,
            targetDate = targetZoned.toLocalDate(),
            hasTimePrecision = true,
            targetEpochMillis = targetZoned.toInstant().toEpochMilli(),
            createdAtDate = nowZoned.toLocalDate()
        )

        val result = calculator.calculate(
            timer = timer,
            nowDate = nowZoned.toLocalDate(),
            nowInstant = nowZoned.toInstant(),
            zoneId = zone
        )

        assertFalse(result.isToday)
        assertEquals(30L, result.totalDays)
        assertEquals(4L, result.totalWeeks)
        assertEquals(2L, result.remainingDaysAfterWeeks)
        assertEquals(8L, result.remainingHours)
        assertEquals(31L, result.remainingMinutes)
        assertEquals("30 天 8 小时 31 分", result.primaryFormatted)
        assertEquals("还剩 30 天 8 小时 31 分", result.progressStampLabel)
        assertEquals("30天 8 小时 31 分", result.unitDisplay(TimeUnitFormat.YMD))
        assertEquals("30 天 8 小时 31 分", result.unitDisplay(TimeUnitFormat.TOTAL_DAYS))
        assertEquals("4 周 2 天 8 小时 31 分", result.unitDisplay(TimeUnitFormat.TOTAL_WEEKS))
    }

    @Test
    fun countdown_precise_exactly24Hours_and_crossingMidnight_and_targetTimeBeforeNowTime() {
        val zone = ZoneId.of("Asia/Shanghai")

        // Exactly 24 hours
        val nowExact = ZonedDateTime.of(2026, 12, 26, 9, 0, 0, 0, zone)
        val targetExact = ZonedDateTime.of(2026, 12, 27, 9, 0, 0, 0, zone)
        val exactTimer = TimerEvent(
            title = "恰好一天",
            type = TimerType.COUNTDOWN,
            targetDate = targetExact.toLocalDate(),
            hasTimePrecision = true,
            targetEpochMillis = targetExact.toInstant().toEpochMilli(),
            createdAtDate = nowExact.toLocalDate()
        )
        val exactRes = calculator.calculate(exactTimer, nowExact.toLocalDate(), nowExact.toInstant(), zone)
        assertEquals(1L, exactRes.totalDays)
        assertEquals(0L, exactRes.remainingHours)
        assertEquals(0L, exactRes.remainingMinutes)
        assertEquals("1 天", exactRes.primaryFormatted)
        assertEquals("1天", exactRes.unitDisplay(TimeUnitFormat.YMD))
        assertEquals("1 天", exactRes.unitDisplay(TimeUnitFormat.TOTAL_DAYS))

        // Under 24h crossing midnight (23:00 -> next day 08:30 = 9h 30m)
        val nowLate = ZonedDateTime.of(2026, 12, 26, 23, 0, 0, 0, zone)
        val targetMorning = ZonedDateTime.of(2026, 12, 27, 8, 30, 0, 0, zone)
        val crossMidnightTimer = exactTimer.copy(
            targetDate = targetMorning.toLocalDate(),
            targetEpochMillis = targetMorning.toInstant().toEpochMilli()
        )
        val crossRes = calculator.calculate(crossMidnightTimer, nowLate.toLocalDate(), nowLate.toInstant(), zone)
        assertFalse(crossRes.isToday)
        assertEquals(0L, crossRes.totalDays)
        assertEquals(9L, crossRes.remainingHours)
        assertEquals(30L, crossRes.remainingMinutes)
        assertEquals("9 小时 30 分", crossRes.primaryFormatted)
        assertEquals("9 小时 30 分", crossRes.unitDisplay(TimeUnitFormat.TOTAL_DAYS))
        assertEquals("9 小时 30 分", crossRes.unitDisplay(TimeUnitFormat.TOTAL_WEEKS))

        // Multi-day where target local time is earlier than current local time (Dec 26 10:00 -> Dec 28 08:00 = 1d 22h)
        val nowDay = ZonedDateTime.of(2026, 12, 26, 10, 0, 0, 0, zone)
        val targetEarlier = ZonedDateTime.of(2026, 12, 28, 8, 0, 0, 0, zone)
        val earlierTimer = exactTimer.copy(
            targetDate = targetEarlier.toLocalDate(),
            targetEpochMillis = targetEarlier.toInstant().toEpochMilli()
        )
        val earlierRes = calculator.calculate(earlierTimer, nowDay.toLocalDate(), nowDay.toInstant(), zone)
        assertEquals(1L, earlierRes.totalDays)
        assertEquals(1, earlierRes.days)
        assertEquals(22L, earlierRes.remainingHours)
        assertEquals(0L, earlierRes.remainingMinutes)
        assertEquals("1 天 22 小时", earlierRes.primaryFormatted)
        assertEquals("1天 22 小时", earlierRes.unitDisplay(TimeUnitFormat.YMD))
    }
}
