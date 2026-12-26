package com.chronoscroll.app.domain.lunar

import com.chronoscroll.app.domain.model.LunarDate
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Pure-Kotlin offline Chinese Lunar Calendar converter covering 1900–2100.
 *
 * Bit encoding for each year entry (index = year - 1900):
 * - Bits 0..3 (`0x000F`): leap month number (0 if none, 1..12 otherwise)
 * - Bits 4..15 (`0x8000` down to `0x0010`): 12 regular months (1 = 30 days, 0 = 29 days)
 * - Bit 16 (`0x10000`): leap month length (1 = 30 days, 0 = 29 days)
 *
 * Anchor: Lunar 1900-01-01 == Solar 1900-01-31.
 */
object ChineseLunarCalendar {

    const val MIN_YEAR = 1900
    const val MAX_YEAR = 2100
    private val BASE_SOLAR_DATE: LocalDate = LocalDate.of(1900, 1, 31)

    // Standard 1900-2100 Chinese lunar calendar bitmask table (201 entries)
    private val LUNAR_INFO = intArrayOf(
        // 1900-1909
        0x04bd8, 0x04ae0, 0x0a570, 0x054d5, 0x0d260, 0x0d950, 0x16554, 0x056a0, 0x09ad0, 0x055d2,
        // 1910-1919
        0x04ae0, 0x0a5b6, 0x0a4d0, 0x0d250, 0x1d255, 0x0b540, 0x0d6a0, 0x0ada2, 0x095b0, 0x14977,
        // 1920-1929
        0x04970, 0x0a4b0, 0x0b4b5, 0x06a50, 0x06d40, 0x1ab54, 0x02b60, 0x09570, 0x052f2, 0x04970,
        // 1930-1939
        0x06566, 0x0d4a0, 0x0ea50, 0x06e95, 0x05ad0, 0x02b60, 0x186e3, 0x092e0, 0x1c8d7, 0x0c950,
        // 1940-1949
        0x0d4a0, 0x1d8a6, 0x0b550, 0x056a0, 0x1a5b4, 0x025d0, 0x092d0, 0x0d2b2, 0x0a950, 0x0b557,
        // 1950-1959
        0x06ca0, 0x0b550, 0x15355, 0x04da0, 0x0a5b0, 0x14573, 0x052b0, 0x0a9a8, 0x0e950, 0x06aa0,
        // 1960-1969
        0x0aea6, 0x0ab50, 0x04b60, 0x0aae4, 0x0a570, 0x05260, 0x0f263, 0x0d950, 0x05b57, 0x056a0,
        // 1970-1979
        0x096d0, 0x04dd5, 0x04ad0, 0x0a4d0, 0x0d4d4, 0x0d250, 0x0d558, 0x0b540, 0x0b6a0, 0x195a6,
        // 1980-1989
        0x095b0, 0x049b0, 0x0a974, 0x0a4b0, 0x0b27a, 0x06a50, 0x06d40, 0x0af46, 0x0ab60, 0x09570,
        // 1990-1999
        0x04af5, 0x04970, 0x064b0, 0x074a3, 0x0ea50, 0x06b58, 0x055c0, 0x0ab60, 0x096d5, 0x092e0,
        // 2000-2009
        0x0c960, 0x0d954, 0x0d4a0, 0x0da50, 0x07552, 0x056a0, 0x0abb7, 0x025d0, 0x092d0, 0x0cab5,
        // 2010-2019
        0x0a950, 0x0b4a0, 0x0baa4, 0x0ad50, 0x055d9, 0x04ba0, 0x0a5b0, 0x15176, 0x052b0, 0x0a930,
        // 2020-2029
        0x07954, 0x06aa0, 0x0ad50, 0x05b52, 0x04b60, 0x0a6e6, 0x0a4e0, 0x0d260, 0x0ea65, 0x0d530,
        // 2030-2039
        0x05aa0, 0x076a3, 0x096d0, 0x04afb, 0x04ad0, 0x0a4d0, 0x1d0b6, 0x0d250, 0x0d520, 0x0dd45,
        // 2040-2049
        0x0b5a0, 0x056d0, 0x055b2, 0x049b0, 0x0a577, 0x0a4b0, 0x0aa50, 0x1b255, 0x06d20, 0x0ada0,
        // 2050-2059
        0x14b63, 0x09370, 0x049f8, 0x04970, 0x064b0, 0x168a6, 0x0ea50, 0x06b20, 0x1a6c4, 0x0aae0,
        // 2060-2069
        0x0a2e0, 0x0d2e3, 0x0c960, 0x0d557, 0x0d4a0, 0x0da50, 0x05d55, 0x056a0, 0x0a6d0, 0x055d4,
        // 2070-2079
        0x052d0, 0x0a9b8, 0x0a950, 0x0b4a0, 0x0b6a6, 0x0ad50, 0x055a0, 0x0aba4, 0x0a5b0, 0x052b0,
        // 2080-2089
        0x0b273, 0x06930, 0x07337, 0x06aa0, 0x0ad50, 0x14b55, 0x04b60, 0x0a570, 0x054e4, 0x0d160,
        // 2090-2099
        0x0e968, 0x0d520, 0x0daa0, 0x16aa6, 0x056d0, 0x04ae0, 0x0a9d4, 0x0a2d0, 0x0d150, 0x0f252,
        // 2100
        0x0d520
    )

    fun leapMonthOfYear(year: Int): Int {
        require(year in MIN_YEAR..MAX_YEAR) { "Lunar year $year out of range ($MIN_YEAR..$MAX_YEAR)" }
        return LUNAR_INFO[year - MIN_YEAR] and 0xF
    }

    fun daysInLeapMonth(year: Int): Int {
        val leapMonth = leapMonthOfYear(year)
        if (leapMonth == 0) return 0
        return if ((LUNAR_INFO[year - MIN_YEAR] and 0x10000) != 0) 30 else 29
    }

    fun daysInLunarMonth(year: Int, month: Int, isLeapMonth: Boolean = false): Int {
        require(year in MIN_YEAR..MAX_YEAR) { "Lunar year $year out of range ($MIN_YEAR..$MAX_YEAR)" }
        require(month in 1..12) { "Lunar month $month out of range (1..12)" }
        if (isLeapMonth) {
            return if (leapMonthOfYear(year) == month) daysInLeapMonth(year) else 0
        }
        val mask = 0x10000 shr month
        return if ((LUNAR_INFO[year - MIN_YEAR] and mask) != 0) 30 else 29
    }

    fun daysInLunarYear(year: Int): Int {
        require(year in MIN_YEAR..MAX_YEAR) { "Lunar year $year out of range ($MIN_YEAR..$MAX_YEAR)" }
        var sum = 348 // 12 * 29
        val info = LUNAR_INFO[year - MIN_YEAR]
        var mask = 0x8000
        while (mask > 0x8) {
            if ((info and mask) != 0) sum += 1
            mask = mask shr 1
        }
        return sum + daysInLeapMonth(year)
    }

    fun solarToLunar(solarDate: LocalDate): LunarDate {
        require(!solarDate.isBefore(BASE_SOLAR_DATE)) {
            "Solar date $solarDate is earlier than supported minimum $BASE_SOLAR_DATE"
        }
        var offset = ChronoUnit.DAYS.between(BASE_SOLAR_DATE, solarDate).toInt()

        var year = MIN_YEAR
        while (year <= MAX_YEAR) {
            val yearDays = daysInLunarYear(year)
            if (offset < yearDays) break
            offset -= yearDays
            year++
        }
        require(year <= MAX_YEAR) { "Solar date $solarDate exceeds supported lunar year $MAX_YEAR" }

        val leapMonth = leapMonthOfYear(year)
        var month = 1
        var isLeap = false
        while (month <= 12) {
            val daysInMonth = if (isLeap) {
                daysInLeapMonth(year)
            } else {
                daysInLunarMonth(year, month, false)
            }
            if (offset < daysInMonth) break
            offset -= daysInMonth

            if (leapMonth > 0 && month == leapMonth && !isLeap) {
                isLeap = true
            } else {
                if (isLeap) {
                    isLeap = false
                }
                month++
            }
        }
        return LunarDate(year = year, month = month, day = offset + 1, isLeapMonth = isLeap)
    }

    fun lunarToSolar(year: Int, month: Int, day: Int, isLeapMonth: Boolean = false): LocalDate {
        require(year in MIN_YEAR..MAX_YEAR) { "Lunar year $year out of range ($MIN_YEAR..$MAX_YEAR)" }
        require(month in 1..12) { "Lunar month $month out of range (1..12)" }

        val leapMonth = leapMonthOfYear(year)
        val effectiveLeap = isLeapMonth && leapMonth == month
        val maxDay = daysInLunarMonth(year, month, effectiveLeap)
        require(day in 1..maxDay) {
            "Lunar day $day out of range (1..$maxDay) for $year-${if (effectiveLeap) "leap " else ""}$month"
        }

        var offset = 0L
        for (y in MIN_YEAR until year) {
            offset += daysInLunarYear(y)
        }
        for (m in 1 until month) {
            offset += daysInLunarMonth(year, m, false)
            if (leapMonth == m) {
                offset += daysInLeapMonth(year)
            }
        }
        if (effectiveLeap) {
            offset += daysInLunarMonth(year, month, false)
        }
        offset += (day - 1)
        return BASE_SOLAR_DATE.plusDays(offset)
    }

    /**
     * Resolves the next solar date on or after [onOrAfter] matching the target lunar month/day.
     * Gracefully clamps 30th day to 29th in short months and falls back to the regular month
     * when a requested leap month does not exist in a given year.
     */
    fun nextSolarDateForLunar(
        lunarMonth: Int,
        lunarDay: Int,
        isLeapMonth: Boolean = false,
        onOrAfter: LocalDate
    ): LocalDate {
        val currentLunar = solarToLunar(onOrAfter)
        for (candidateYear in currentLunar.year..MAX_YEAR) {
            val useLeap = isLeapMonth && leapMonthOfYear(candidateYear) == lunarMonth
            val maxDay = daysInLunarMonth(candidateYear, lunarMonth, useLeap)
            val clampedDay = lunarDay.coerceIn(1, maxDay)
            val candidateSolar = lunarToSolar(candidateYear, lunarMonth, clampedDay, useLeap)
            if (!candidateSolar.isBefore(onOrAfter)) {
                return candidateSolar
            }
        }
        throw IllegalArgumentException("Cannot resolve next lunar date beyond $MAX_YEAR")
    }
}
