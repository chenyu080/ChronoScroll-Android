package com.chronoscroll.app

import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.widget.renderer.WidgetBitmapRenderer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetBitmapRendererTest {

    @Test
    fun widgetBitmapDimensions_stayStrictlyBelowBinderLimit() {
        WidgetSizeType.entries.forEach { size ->
            val (w, h) = WidgetBitmapRenderer.dimensionsFor(size)
            val bgBytes = w * h * 4
            val borderBytes = (w / 2) * (h / 2) * 4
            assertTrue(
                "Widget $size uncompressed bitmap ($bgBytes bytes) exceeds 500 KB budget",
                bgBytes <= 500_000
            )
            assertTrue(
                "Widget $size uncompressed bg+border (${bgBytes + borderBytes} bytes) exceeds 500 KB budget",
                bgBytes + borderBytes <= 500_000
            )
        }
    }

    @Test
    fun dimensionsForAspect_preservesRatioAndBudgetAcrossExtremes() {
        listOf(0.45f, 1.0f, 2.0f, 3.67f, 4.2f).forEach { aspect ->
            val (w, h) = WidgetBitmapRenderer.dimensionsForAspect(aspect)
            val actualRatio = w.toFloat() / h.toFloat()
            assertEquals("Aspect ratio drift for $aspect", aspect, actualRatio, 0.05f)
            val bgBytes = w * h * 4
            val borderBytes = (w / 2) * (h / 2) * 4
            assertTrue(
                "Aspect $aspect bg+border (${bgBytes + borderBytes} bytes) exceeds 500 KB budget",
                bgBytes + borderBytes <= 500_000
            )
        }
    }
}
