package com.chronoscroll.app

import com.chronoscroll.app.ui.background.CropMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropMathTest {

    @Test
    fun coverScale_and_clampPanOffset_neverExposesGaps() {
        // 1600x900 photo inside a 400x400 square frame
        val scale = CropMath.computeCoverScale(1600f, 900f, 400f, 400f)
        assertEquals(400f / 900f, scale, 0.0001f)

        // At zoom=1, vertical overflow is 0 so vertical pan clamps to 0
        val (cx, cy) = CropMath.clampPanOffset(
            offsetX = 9999f,
            offsetY = 9999f,
            imageW = 1600f,
            imageH = 900f,
            frameW = 400f,
            frameH = 400f,
            zoom = 1f
        )
        assertEquals(0f, cy, 0.01f)
        assertTrue(cx > 0f && cx < 200f)
    }

    @Test
    fun normalizedCropRect_staysWithinZeroToOne_andZoomShrinksSelection() {
        val full = CropMath.computeNormalizedCropRect(
            imageW = 1000f,
            imageH = 1000f,
            frameW = 300f,
            frameH = 300f,
            zoom = 1f,
            offsetX = 0f,
            offsetY = 0f
        )
        assertEquals(0f, full.left, 0.001f)
        assertEquals(0f, full.top, 0.001f)
        assertEquals(1f, full.right, 0.001f)
        assertEquals(1f, full.bottom, 0.001f)

        val zoomed = CropMath.computeNormalizedCropRect(
            imageW = 1000f,
            imageH = 1000f,
            frameW = 300f,
            frameH = 300f,
            zoom = 2f,
            offsetX = 0f,
            offsetY = 0f
        )
        assertEquals(0.25f, zoomed.left, 0.001f)
        assertEquals(0.25f, zoomed.top, 0.001f)
        assertEquals(0.75f, zoomed.right, 0.001f)
        assertEquals(0.75f, zoomed.bottom, 0.001f)
    }
}
