package com.chronoscroll.app.ui.background

import kotlin.math.max

/**
 * Normalized crop rectangle relative to the source bitmap (each coordinate in 0f..1f).
 */
data class NormalizedCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/**
 * Pure-Kotlin geometry helpers for interactive pinch-to-zoom & pan cropping inside a target frame.
 */
object CropMath {

    fun computeCoverScale(imageW: Float, imageH: Float, frameW: Float, frameH: Float): Float {
        if (imageW <= 0f || imageH <= 0f || frameW <= 0f || frameH <= 0f) return 1f
        return max(frameW / imageW, frameH / imageH)
    }

    /**
     * Clamps translation offsets so the scaled image ALWAYS fully covers the crop frame
     * without leaving blank bars or gaps inside the frame.
     */
    fun clampPanOffset(
        offsetX: Float,
        offsetY: Float,
        imageW: Float,
        imageH: Float,
        frameW: Float,
        frameH: Float,
        zoom: Float
    ): Pair<Float, Float> {
        val safeZoom = zoom.coerceAtLeast(1f)
        val baseScale = computeCoverScale(imageW, imageH, frameW, frameH)
        val displayedW = imageW * baseScale * safeZoom
        val displayedH = imageH * baseScale * safeZoom
        val maxOffsetX = ((displayedW - frameW) / 2f).coerceAtLeast(0f)
        val maxOffsetY = ((displayedH - frameH) / 2f).coerceAtLeast(0f)
        return offsetX.coerceIn(-maxOffsetX, maxOffsetX) to offsetY.coerceIn(-maxOffsetY, maxOffsetY)
    }

    /**
     * Converts current viewport zoom & pan offsets into a normalized crop rect (`0f..1f`)
     * mapped onto the source image dimensions.
     */
    fun computeNormalizedCropRect(
        imageW: Float,
        imageH: Float,
        frameW: Float,
        frameH: Float,
        zoom: Float,
        offsetX: Float,
        offsetY: Float
    ): NormalizedCropRect {
        if (imageW <= 0f || imageH <= 0f || frameW <= 0f || frameH <= 0f) {
            return NormalizedCropRect(0f, 0f, 1f, 1f)
        }
        val safeZoom = zoom.coerceAtLeast(1f)
        val (clampedX, clampedY) = clampPanOffset(offsetX, offsetY, imageW, imageH, frameW, frameH, safeZoom)
        val totalScale = computeCoverScale(imageW, imageH, frameW, frameH) * safeZoom
        val displayedW = imageW * totalScale
        val displayedH = imageH * totalScale

        // Image center relative to frame center is (clampedX, clampedY)
        val frameLeftOnImage = ((displayedW - frameW) / 2f - clampedX) / totalScale
        val frameTopOnImage = ((displayedH - frameH) / 2f - clampedY) / totalScale
        val cropWOnImage = frameW / totalScale
        val cropHOnImage = frameH / totalScale

        val left = (frameLeftOnImage / imageW).coerceIn(0f, 1f)
        val top = (frameTopOnImage / imageH).coerceIn(0f, 1f)
        val right = ((frameLeftOnImage + cropWOnImage) / imageW).coerceIn(left, 1f)
        val bottom = ((frameTopOnImage + cropHOnImage) / imageH).coerceIn(top, 1f)
        return NormalizedCropRect(left = left, top = top, right = right, bottom = bottom)
    }
}
