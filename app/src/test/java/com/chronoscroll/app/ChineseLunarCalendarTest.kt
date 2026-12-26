package com.chronoscroll.app

import com.chronoscroll.app.domain.lunar.ChineseLunarCalendar
import com.chronoscroll.app.domain.model.LunarDate
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ChineseLunarCalendarTest {

    @Test
    fun knownSolarToLunarAndBack_exactMatch() {
        val cases = listOf(
            LocalDate.of(2000, 2, 5) to LunarDate(2000, 1, 1, false),
            LocalDate.of(2020, 5, 23) to LunarDate(2020, 4, 1, true),
            LocalDate.of(2023, 3, 22) to LunarDate(2023, 2, 1, true),
            LocalDate.of(2024, 2, 10) to LunarDate(2024, 1, 1, false),
            LocalDate.of(2025, 1, 29) to LunarDate(2025, 1, 1, false),
            LocalDate.of(2025, 7, 25) to LunarDate(2025, 6, 1, true),
            LocalDate.of(2026, 2, 17) to LunarDate(2026, 1, 1, false)
        )

        cases.forEach { (solar, expectedLunar) ->
            val actualLunar = ChineseLunarCalendar.solarToLunar(solar)
            assertEquals("solarToLunar failed for $solar", expectedLunar, actualLunar)

            val roundTripSolar = ChineseLunarCalendar.lunarToSolar(
                year = expectedLunar.year,
                month = expectedLunar.month,
                day = expectedLunar.day,
                isLeapMonth = expectedLunar.isLeapMonth
            )
            assertEquals("lunarToSolar failed for $expectedLunar", solar, roundTripSolar)
        }
    }

    @Test
    fun leapMonthAndDisplayStrings_areCorrect() {
        assertEquals(4, ChineseLunarCalendar.leapMonthOfYear(2020))
        assertEquals(2, ChineseLunarCalendar.leapMonthOfYear(2023))
        assertEquals(6, ChineseLunarCalendar.leapMonthOfYear(2025))
        assertEquals(0, ChineseLunarCalendar.leapMonthOfYear(2024))

        val leapJuneFirst = ChineseLunarCalendar.solarToLunar(LocalDate.of(2025, 7, 25))
        assertEquals("闰六月初一", leapJuneFirst.displayMonthDay())
        assertEquals("乙巳年", leapJuneFirst.ganZhiYear())
        assertEquals("蛇", leapJuneFirst.zodiac())
    }

    @Test
    fun nextSolarDateForLunar_handlesRolloverAndDayClamping() {
        // Spring Festival 2025 is 2025-01-29; asking on 2025-01-30 returns 2026-02-17
        val nextCny = ChineseLunarCalendar.nextSolarDateForLunar(
            lunarMonth = 1,
            lunarDay = 1,
            isLeapMonth = false,
            onOrAfter = LocalDate.of(2025, 1, 30)
        )
        assertEquals(LocalDate.of(2026, 2, 17), nextCny)

        // Leap month fallback: 2025 has leap 6th month, 2026 does not -> falls back to regular 6th month
        val nextAfterLeap = ChineseLunarCalendar.nextSolarDateForLunar(
            lunarMonth = 6,
            lunarDay = 1,
            isLeapMonth = true,
            onOrAfter = LocalDate.of(2025, 8, 1)
        )
        val resolvedLunar = ChineseLunarCalendar.solarToLunar(nextAfterLeap)
        assertEquals(2026, resolvedLunar.year)
        assertEquals(6, resolvedLunar.month)
        assertEquals(1, resolvedLunar.day)

        // 30th day clamp in a 29-day lunar month should never throw
        val clamped = ChineseLunarCalendar.nextSolarDateForLunar(
            lunarMonth = 12,
            lunarDay = 30,
            isLeapMonth = false,
            onOrAfter = LocalDate.of(2026, 1, 1)
        )
        val clampedLunar = ChineseLunarCalendar.solarToLunar(clamped)
        assertEquals(12, clampedLunar.month)
        assertEquals(true, clampedLunar.day == 29 || clampedLunar.day == 30)
    }
}
