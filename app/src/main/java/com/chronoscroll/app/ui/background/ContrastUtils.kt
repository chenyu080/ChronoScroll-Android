package com.chronoscroll.app.ui.background

import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.Color
import java.io.File
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure-Kotlin WCAG 2.1 luminance/contrast math, HEX parsing, and HSV conversion helpers.
 */
object ContrastUtils {

    const val DEEP_INK_ARGB = 0xFF152033L
    const val PURE_WHITE_ARGB = 0xFFFFFFFFL
    const val SIGNAL_VERMILION_ARGB = 0xFFF24423L
    const val SIGNAL_VERMILION_DARK_ARGB = 0xFFFF6D52L

    private val photoLuminanceCache = ConcurrentHashMap<String, Double>()

    private fun linearizeChannel(channel255: Int): Double {
        val srgb = channel255.coerceIn(0, 255) / 255.0
        return if (srgb <= 0.03928) {
            srgb / 12.92
        } else {
            ((srgb + 0.055) / 1.055).pow(2.4)
        }
    }

    fun relativeLuminance(argb: Long): Double {
        val r = ((argb shr 16) and 0xFF).toInt()
        val g = ((argb shr 8) and 0xFF).toInt()
        val b = (argb and 0xFF).toInt()
        return 0.2126 * linearizeChannel(r) +
            0.7152 * linearizeChannel(g) +
            0.0722 * linearizeChannel(b)
    }

    fun contrastRatio(argb1: Long, argb2: Long): Double {
        val l1 = relativeLuminance(argb1)
        val l2 = relativeLuminance(argb2)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05) / (darker + 0.05)
    }

    /**
     * Picks Deep Ink Navy (#152033) or Pure White (#FFFFFF) given an effective WCAG luminance.
     */
    fun autoContrastForLuminance(avgLuminance: Double): Long {
        val lum = avgLuminance.coerceIn(0.0, 1.0)
        val inkLum = relativeLuminance(DEEP_INK_ARGB)
        val whiteLum = relativeLuminance(PURE_WHITE_ARGB)
        val inkContrast = (max(lum, inkLum) + 0.05) / (min(lum, inkLum) + 0.05)
        val whiteContrast = (max(lum, whiteLum) + 0.05) / (min(lum, whiteLum) + 0.05)
        return if (inkContrast >= whiteContrast) DEEP_INK_ARGB else PURE_WHITE_ARGB
    }

    /**
     * Samples the average WCAG relative luminance across the central text region (15%..85%)
     * of a local background photo after applying black scrim and opacity blending.
     */
    fun samplePhotoEffectiveLuminance(
        photoPath: String?,
        scrimOpacity: Float,
        bgOpacity: Float = 1f,
        fallbackSolidArgb: Long = 0xFFFAF9F6L
    ): Double? {
        if (photoPath.isNullOrBlank()) return null
        val file = File(photoPath)
        if (!file.exists()) return null

        val clampedScrim = scrimOpacity.coerceIn(0f, 1f)
        val clampedOpacity = bgOpacity.coerceIn(0f, 1f)
        val cacheKey = "$photoPath|${file.lastModified()}|${(clampedScrim * 100f).roundToInt()}|${(clampedOpacity * 100f).roundToInt()}|$fallbackSolidArgb"
        photoLuminanceCache[cacheKey]?.let { return it }

        val computed = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(photoPath, bounds)
            val srcW = bounds.outWidth
            val srcH = bounds.outHeight
            if (srcW <= 0 || srcH <= 0) return@runCatching null

            var sampleSize = 1
            val largest = max(srcW, srcH)
            while ((largest / sampleSize) > 64) {
                sampleSize *= 2
            }
            val bitmap = BitmapFactory.decodeFile(
                photoPath,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: return@runCatching null

            val w = bitmap.width
            val h = bitmap.height
            val startX = (w * 0.15f).toInt().coerceIn(0, (w - 1).coerceAtLeast(0))
            val endX = (w * 0.85f).toInt().coerceIn(startX, (w - 1).coerceAtLeast(0))
            val startY = (h * 0.15f).toInt().coerceIn(0, (h - 1).coerceAtLeast(0))
            val endY = (h * 0.85f).toInt().coerceIn(startY, (h - 1).coerceAtLeast(0))

            val fbR = ((fallbackSolidArgb shr 16) and 0xFF).toInt()
            val fbG = ((fallbackSolidArgb shr 8) and 0xFF).toInt()
            val fbB = (fallbackSolidArgb and 0xFF).toInt()
            val scrimKeep = 1f - clampedScrim
            val invOpacity = 1f - clampedOpacity

            var sumLum = 0.0
            var count = 0
            for (y in startY..endY) {
                for (x in startX..endX) {
                    val px = bitmap.getPixel(x, y)
                    val r = (((px ushr 16) and 0xFF) * scrimKeep * clampedOpacity + fbR * invOpacity)
                        .roundToInt().coerceIn(0, 255)
                    val g = (((px ushr 8) and 0xFF) * scrimKeep * clampedOpacity + fbG * invOpacity)
                        .roundToInt().coerceIn(0, 255)
                    val b = ((px and 0xFF) * scrimKeep * clampedOpacity + fbB * invOpacity)
                        .roundToInt().coerceIn(0, 255)
                    val blended = (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
                    sumLum += relativeLuminance(blended)
                    count++
                }
            }
            bitmap.recycle()
            if (count > 0) sumLum / count else null
        }.getOrNull()

        if (computed != null) {
            photoLuminanceCache[cacheKey] = computed
        }
        return computed
    }

    /**
     * Picks Deep Ink Navy (#152033) or Pure White (#FFFFFF) based on higher WCAG contrast ratio.
     */
    fun autoContrastForegroundArgb(backgroundArgb: Long): Long {
        val inkContrast = contrastRatio(backgroundArgb, DEEP_INK_ARGB)
        val whiteContrast = contrastRatio(backgroundArgb, PURE_WHITE_ARGB)
        return if (inkContrast >= whiteContrast) DEEP_INK_ARGB else PURE_WHITE_ARGB
    }

    fun isDarkColor(backgroundArgb: Long): Boolean =
        autoContrastForegroundArgb(backgroundArgb) == PURE_WHITE_ARGB

    fun parseHexColorOrNull(input: String): Long? {
        val cleaned = input.trim().removePrefix("#")
        if (cleaned.length != 6) return null
        val rgb = cleaned.toLongOrNull(16) ?: return null
        return 0xFF000000L or rgb
    }

    fun formatHexColor(argb: Long): String {
        val rgb = argb and 0x00FFFFFFL
        return String.format(Locale.US, "#%06X", rgb)
    }

    fun hsvToArgb(hue: Float, saturation: Float, value: Float): Long {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = v - c
        val (rPrime, gPrime, bPrime) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        val r = ((rPrime + m) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((gPrime + m) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((bPrime + m) * 255f).roundToInt().coerceIn(0, 255)
        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    fun argbToHsv(argb: Long): FloatArray {
        val r = (((argb shr 16) and 0xFF).toFloat()) / 255f
        val g = (((argb shr 8) and 0xFF).toFloat()) / 255f
        val b = ((argb and 0xFF).toFloat()) / 255f
        val maxC = max(r, max(g, b))
        val minC = min(r, min(g, b))
        val delta = maxC - minC

        val hue = when {
            delta == 0f -> 0f
            maxC == r -> 60f * (((g - b) / delta) % 6f)
            maxC == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }

        val sat = if (maxC == 0f) 0f else delta / maxC
        return floatArrayOf(hue, sat, maxC)
    }

    data class SurfacePalette(
        val primaryText: Color,
        val secondaryText: Color,
        val accent: Color,
        val border: Color,
        val chipContainer: Color,
        val isDarkSurface: Boolean
    )

    fun resolveSurfacePaletteForSolid(backgroundArgb: Long): SurfacePalette {
        val dark = isDarkColor(backgroundArgb)
        return if (dark) {
            SurfacePalette(
                primaryText = Color.White,
                secondaryText = Color.White.copy(alpha = 0.74f),
                accent = Color(SIGNAL_VERMILION_DARK_ARGB),
                border = Color.White.copy(alpha = 0.28f),
                chipContainer = Color.White.copy(alpha = 0.14f),
                isDarkSurface = true
            )
        } else {
            SurfacePalette(
                primaryText = Color(DEEP_INK_ARGB),
                secondaryText = Color(DEEP_INK_ARGB).copy(alpha = 0.64f),
                accent = Color(SIGNAL_VERMILION_ARGB),
                border = Color(DEEP_INK_ARGB).copy(alpha = 0.16f),
                chipContainer = Color(DEEP_INK_ARGB).copy(alpha = 0.08f),
                isDarkSurface = false
            )
        }
    }

    fun resolveSurfacePaletteForPhoto(
        photoPath: String? = null,
        scrimOpacity: Float = 0.35f
    ): SurfacePalette {
        val lum = samplePhotoEffectiveLuminance(photoPath = photoPath, scrimOpacity = scrimOpacity)
        val useDarkText = lum != null && autoContrastForLuminance(lum) == DEEP_INK_ARGB
        return if (useDarkText) {
            SurfacePalette(
                primaryText = Color(DEEP_INK_ARGB),
                secondaryText = Color(DEEP_INK_ARGB).copy(alpha = 0.72f),
                accent = Color(SIGNAL_VERMILION_ARGB),
                border = Color(DEEP_INK_ARGB).copy(alpha = 0.22f),
                chipContainer = Color.White.copy(alpha = 0.60f),
                isDarkSurface = false
            )
        } else {
            SurfacePalette(
                primaryText = Color.White,
                secondaryText = Color.White.copy(alpha = 0.80f),
                accent = Color(SIGNAL_VERMILION_DARK_ARGB),
                border = Color.White.copy(alpha = 0.42f),
                chipContainer = Color.Black.copy(alpha = 0.30f),
                isDarkSurface = true
            )
        }
    }
}
