package com.chronoscroll.app

import com.chronoscroll.app.ui.background.ContrastUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContrastUtilsTest {

    @Test
    fun autoContrast_selectsInkOnLightAndWhiteOnDark() {
        // Warm Off-White (#FAF9F6) -> Deep Ink Navy (#152033)
        assertEquals(ContrastUtils.DEEP_INK_ARGB, ContrastUtils.autoContrastForegroundArgb(0xFFFAF9F6L))
        assertFalse(ContrastUtils.isDarkColor(0xFFFAF9F6L))

        // Deep Ink Navy (#152033) -> Pure White (#FFFFFF)
        assertEquals(ContrastUtils.PURE_WHITE_ARGB, ContrastUtils.autoContrastForegroundArgb(0xFF152033L))
        assertTrue(ContrastUtils.isDarkColor(0xFF152033L))

        // Contrast ratio of pure white on pure black is 21.0
        val ratio = ContrastUtils.contrastRatio(0xFFFFFFFFL, 0xFF000000L)
        assertEquals(21.0, ratio, 0.01)
    }

    @Test
    fun hexParseAndFormat_roundTripsCleanly() {
        assertEquals(0xFFF24423L, ContrastUtils.parseHexColorOrNull("#F24423"))
        assertEquals(0xFF152033L, ContrastUtils.parseHexColorOrNull("152033"))
        assertNull(ContrastUtils.parseHexColorOrNull("#12345"))
        assertNull(ContrastUtils.parseHexColorOrNull("#ZZZZZZ"))
        assertEquals("#FAF9F6", ContrastUtils.formatHexColor(0xFFFAF9F6L))
    }

    @Test
    fun hsvAndArgb_roundTripsAccurately() {
        val sample = 0xFFF24423L
        val hsv = ContrastUtils.argbToHsv(sample)
        val reconstructed = ContrastUtils.hsvToArgb(hsv[0], hsv[1], hsv[2])
        assertEquals(sample, reconstructed)

        val navy = 0xFF152033L
        val navyHsv = ContrastUtils.argbToHsv(navy)
        assertEquals(navy, ContrastUtils.hsvToArgb(navyHsv[0], navyHsv[1], navyHsv[2]))
    }

    @Test
    fun autoContrastForLuminance_handlesLightAndDarkPhotos() {
        // Bright photo with 0% scrim (~0.90 luminance) -> Deep Ink Navy
        assertEquals(ContrastUtils.DEEP_INK_ARGB, ContrastUtils.autoContrastForLuminance(0.90))
        // Darkened photo with 67% scrim (~0.08 luminance) -> Pure White
        assertEquals(ContrastUtils.PURE_WHITE_ARGB, ContrastUtils.autoContrastForLuminance(0.08))
    }
}
