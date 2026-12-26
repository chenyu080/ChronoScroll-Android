package com.chronoscroll.app.widget.renderer

import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.data.storage.BackgroundImageStorage
import com.chronoscroll.app.domain.model.BackgroundMode
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.domain.model.TimerBackgroundConfig
import com.chronoscroll.app.domain.model.WidgetBgSource
import com.chronoscroll.app.domain.model.WidgetConfig
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.domain.model.WidgetTextColorMode
import com.chronoscroll.app.ui.background.ContrastUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class RenderedWidgetBackground(
    val bgPath: String?,
    val borderPath: String?,
    val isPhoto: Boolean
)

/**
 * Pre-renders rounded, cropped, blurred, and scrimmed widget backgrounds into static PNGs
 * under `filesDir/widget_cache/widget_<appWidgetId>.png` so Glance/RemoteViews never runs
 * expensive live blur/clip shaders inside the launcher process.
 */
object WidgetBitmapRenderer {

    /**
     * Kept strictly under Android's 1 MB RemoteViews Binder IPC limit (uncompressed ARGB_8888):
     * - STRIP_2X1: 360x150 = ~216 KB
     * - FOCUS_2X2: 300x300 = ~360 KB
     * - RULER_4X1: 440x120 = ~211 KB (+ ruler strip 440x40 = ~70 KB)
     * - BOARD_4X2: 440x220 = ~387 KB
     */
    fun dimensionsFor(sizeType: WidgetSizeType): Pair<Int, Int> = when (sizeType) {
        WidgetSizeType.STRIP_2X1 -> 360 to 150
        WidgetSizeType.FOCUS_2X2 -> 300 to 300
        WidgetSizeType.RULER_4X1 -> 440 to 120
        WidgetSizeType.BOARD_4X2 -> 440 to 220
    }

    fun dimensionsForAspect(aspectRatio: Float, maxPixels: Int = 92_000): Pair<Int, Int> {
        val safeAspect = aspectRatio.coerceIn(0.45f, 4.2f)
        val rawH = sqrt(maxPixels.toDouble() / safeAspect.toDouble())
        val rawW = rawH * safeAspect
        val w = ((rawW.roundToInt() / 2) * 2).coerceAtLeast(64)
        val h = ((rawH.roundToInt() / 2) * 2).coerceAtLeast(64)
        return w to h
    }

    fun resolveWidgetAspectRatio(
        context: Context,
        appWidgetId: Int,
        sizeType: WidgetSizeType
    ): Float {
        val opts = runCatching {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        }.getOrNull()
        val minW = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val maxH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
        val minH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val effectiveH = if (maxH > 0) maxH else minH
        return if (minW > 0 && effectiveH > 0) {
            (minW.toFloat() / effectiveH.toFloat()).coerceIn(0.45f, 4.2f)
        } else {
            val (w, h) = dimensionsFor(sizeType)
            (w.toFloat() / h.toFloat().coerceAtLeast(1f)).coerceIn(0.45f, 4.2f)
        }
    }

    fun dimensionsFor(
        context: Context,
        appWidgetId: Int,
        sizeType: WidgetSizeType
    ): Pair<Int, Int> {
        val opts = runCatching {
            AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
        }.getOrNull()
        val minW = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
        val maxH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0) ?: 0
        val minH = opts?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val effectiveH = if (maxH > 0) maxH else minH
        return if (minW > 0 && effectiveH > 0) {
            dimensionsForAspect((minW.toFloat() / effectiveH.toFloat()).coerceIn(0.45f, 4.2f))
        } else {
            dimensionsFor(sizeType)
        }
    }

    private fun isPhotoEffective(
        config: WidgetConfig,
        resolvedTimerBg: TimerBackgroundConfig?,
        globalPrefs: UserPreferences
    ): Triple<Boolean, String?, Float> {
        return when (config.bgSource) {
            WidgetBgSource.CUSTOM_PHOTO -> Triple(
                !config.bgPhotoPath.isNullOrBlank() && File(config.bgPhotoPath).exists(),
                config.bgPhotoPath,
                config.bgScrimOpacity
            )
            WidgetBgSource.FOLLOW_EVENT -> {
                if (resolvedTimerBg?.mode == BackgroundMode.PHOTO &&
                    !resolvedTimerBg.photoPath.isNullOrBlank() &&
                    File(resolvedTimerBg.photoPath).exists()
                ) {
                    Triple(true, resolvedTimerBg.photoPath, resolvedTimerBg.scrimOpacity)
                } else if ((resolvedTimerBg == null || resolvedTimerBg.mode == BackgroundMode.FOLLOW_GLOBAL) &&
                    globalPrefs.globalBgMode == GlobalBackgroundMode.PHOTO &&
                    !globalPrefs.globalBgImagePath.isNullOrBlank() &&
                    File(globalPrefs.globalBgImagePath).exists()
                ) {
                    Triple(true, globalPrefs.globalBgImagePath, globalPrefs.globalBgScrimOpacity)
                } else {
                    Triple(false, null, 0f)
                }
            }
            else -> Triple(false, null, 0f)
        }
    }

    fun resolveEffectiveSolidColorArgb(
        context: Context,
        config: WidgetConfig,
        resolvedTimerBg: TimerBackgroundConfig?,
        globalPrefs: UserPreferences
    ): Long = resolveSolidColorArgb(context, config, resolvedTimerBg, globalPrefs)

    private fun resolveSolidColorArgb(
        context: Context,
        config: WidgetConfig,
        resolvedTimerBg: TimerBackgroundConfig?,
        globalPrefs: UserPreferences
    ): Long = when (config.bgSource) {
        WidgetBgSource.SOLID_COLOR -> config.bgSolidColorArgb
        WidgetBgSource.MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getColor(android.R.color.system_neutral1_50).toLong() and 0xFFFFFFFFL
            } else {
                0xFFFAF9F6L
            }
        }
        WidgetBgSource.FOLLOW_EVENT -> when (resolvedTimerBg?.mode) {
            BackgroundMode.SOLID_COLOR -> resolvedTimerBg.solidColorArgb ?: 0xFFFAF9F6L
            else -> globalPrefs.globalBgColorArgb
        }
        WidgetBgSource.CUSTOM_PHOTO -> config.bgSolidColorArgb
    }

    fun resolveWidgetTextColorArgb(
        context: Context,
        config: WidgetConfig,
        resolvedTimerBg: TimerBackgroundConfig?,
        globalPrefs: UserPreferences
    ): Long = when (config.textColorMode) {
        WidgetTextColorMode.WHITE -> ContrastUtils.PURE_WHITE_ARGB
        WidgetTextColorMode.DEEP_INK -> ContrastUtils.DEEP_INK_ARGB
        WidgetTextColorMode.CUSTOM -> config.customTextColorArgb
        WidgetTextColorMode.AUTO_CONTRAST -> {
            val (hasPhoto, photoPath, effectiveScrim) = isPhotoEffective(config, resolvedTimerBg, globalPrefs)
            val fallbackSolid = resolveSolidColorArgb(context, config, resolvedTimerBg, globalPrefs)
            if (hasPhoto && photoPath != null && config.bgOpacity > 0.01f) {
                val lum = ContrastUtils.samplePhotoEffectiveLuminance(
                    photoPath = photoPath,
                    scrimOpacity = effectiveScrim,
                    bgOpacity = config.bgOpacity,
                    fallbackSolidArgb = fallbackSolid
                )
                if (lum != null) ContrastUtils.autoContrastForLuminance(lum) else ContrastUtils.PURE_WHITE_ARGB
            } else {
                ContrastUtils.autoContrastForegroundArgb(fallbackSolid)
            }
        }
    }

    suspend fun renderAndCacheBackground(
        context: Context,
        config: WidgetConfig,
        resolvedTimerBg: TimerBackgroundConfig?,
        globalPrefs: UserPreferences,
        storage: BackgroundImageStorage
    ): String? = renderAndCacheLayers(
        context = context,
        config = config,
        resolvedTimerBg = resolvedTimerBg,
        globalPrefs = globalPrefs,
        storage = storage
    ).bgPath

    suspend fun renderAndCacheLayers(
        context: Context,
        config: WidgetConfig,
        resolvedTimerBg: TimerBackgroundConfig?,
        globalPrefs: UserPreferences,
        storage: BackgroundImageStorage
    ): RenderedWidgetBackground = withContext(Dispatchers.IO) {
        val outFile = storage.widgetCacheFile(config.appWidgetId)
        val borderFile = storage.widgetBorderCacheFile(config.appWidgetId)
        val clampedOpacity = config.bgOpacity.coerceIn(0f, 1f)
        if (clampedOpacity <= 0.01f && !config.showBorder) {
            storage.deleteFileIfExists(outFile.absolutePath)
            storage.deleteFileIfExists(borderFile.absolutePath)
            return@withContext RenderedWidgetBackground(bgPath = null, borderPath = null, isPhoto = false)
        }

        val (width, height) = dimensionsFor(context, config.appWidgetId, config.sizeType)
        val (hasPhoto, photoPath, effectiveScrim) = isPhotoEffective(config, resolvedTimerBg, globalPrefs)

        if (hasPhoto && photoPath != null && clampedOpacity > 0.01f) {
            val src = BitmapFactory.decodeFile(photoPath)
            if (src != null) {
                val cropped = centerCropBitmap(src, width, height)
                if (cropped !== src) src.recycle()

                val blurAmount = when (config.bgSource) {
                    WidgetBgSource.CUSTOM_PHOTO -> config.bgBlurRadius
                    WidgetBgSource.FOLLOW_EVENT -> resolvedTimerBg?.blurRadius ?: globalPrefs.globalBgBlurRadius
                    else -> 0f
                }
                val processed = if (blurAmount > 0.5f) {
                    val radiusPx = (blurAmount * 1.4f).roundToInt().coerceIn(1, 32)
                    boxBlurBitmap(cropped, radiusPx).also {
                        if (it !== cropped) cropped.recycle()
                    }
                } else {
                    cropped
                }

                // Render full-bleed photo WITHOUT baked border so Glance can apply ContentScale.Crop
                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = (clampedOpacity * 255f).roundToInt().coerceIn(0, 255)
                }
                canvas.drawBitmap(processed, 0f, 0f, paint)
                processed.recycle()

                val scrimAlpha = (effectiveScrim.coerceIn(0f, 0.85f) * clampedOpacity * 255f).roundToInt()
                if (scrimAlpha > 0) {
                    canvas.drawColor(Color.argb(scrimAlpha, 0, 0, 0))
                }

                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    fos.flush()
                }
                bitmap.recycle()

                val borderPath = if (config.showBorder) {
                    val bw = (width / 2).coerceAtLeast(1)
                    val bh = (height / 2).coerceAtLeast(1)
                    val borderBitmap = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
                    val bCanvas = Canvas(borderBitmap)
                    val bRadius = (config.cornerStyle.radiusDp * 0.75f).coerceAtMost(min(bw, bh) / 2f)
                    val fallbackSolid = resolveSolidColorArgb(context, config, resolvedTimerBg, globalPrefs)
                    val lum = ContrastUtils.samplePhotoEffectiveLuminance(
                        photoPath = photoPath,
                        scrimOpacity = effectiveScrim,
                        bgOpacity = clampedOpacity,
                        fallbackSolidArgb = fallbackSolid
                    )
                    val isDarkPhoto = lum == null || ContrastUtils.autoContrastForLuminance(lum) == ContrastUtils.PURE_WHITE_ARGB
                    val strokeColor = if (isDarkPhoto) {
                        Color.argb(80, 255, 255, 255)
                    } else {
                        Color.argb(180, 0xD8, 0xD4, 0xCB)
                    }
                    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        strokeWidth = 1.5f
                        color = strokeColor
                    }
                    val inset = borderPaint.strokeWidth / 2f
                    bCanvas.drawRoundRect(
                        RectF(inset, inset, bw - inset, bh - inset),
                        (bRadius - inset).coerceAtLeast(0f),
                        (bRadius - inset).coerceAtLeast(0f),
                        borderPaint
                    )
                    FileOutputStream(borderFile).use { fos ->
                        borderBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                        fos.flush()
                    }
                    borderBitmap.recycle()
                    borderFile.absolutePath
                } else {
                    storage.deleteFileIfExists(borderFile.absolutePath)
                    null
                }

                return@withContext RenderedWidgetBackground(
                    bgPath = outFile.absolutePath,
                    borderPath = borderPath,
                    isPhoto = true
                )
            }
        }

        // Solid color or border-only fallback: delete any stale photo border overlay
        storage.deleteFileIfExists(borderFile.absolutePath)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val radiusPx = (config.cornerStyle.radiusDp * 1.5f).coerceAtMost(min(width, height) / 2f)
        val rect = RectF(0f, 0f, width.toFloat(), height.toFloat())
        val clipPath = Path().apply { addRoundRect(rect, radiusPx, radiusPx, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(clipPath)
        if (clampedOpacity > 0.01f) {
            val solidArgb = resolveSolidColorArgb(context, config, resolvedTimerBg, globalPrefs)
            val r = ((solidArgb shr 16) and 0xFF).toInt()
            val g = ((solidArgb shr 8) and 0xFF).toInt()
            val b = (solidArgb and 0xFF).toInt()
            val a = (clampedOpacity * 255f).roundToInt().coerceIn(0, 255)
            canvas.drawColor(Color.argb(a, r, g, b))
        }
        canvas.restore()

        if (config.showBorder) {
            val isDarkSurface = ContrastUtils.isDarkColor(
                resolveSolidColorArgb(context, config, resolvedTimerBg, globalPrefs)
            )
            val strokeColor = if (isDarkSurface && clampedOpacity > 0.2f) {
                Color.argb(80, 255, 255, 255)
            } else {
                Color.argb(180, 0xD8, 0xD4, 0xCB)
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = strokeColor
            }
            val inset = borderPaint.strokeWidth / 2f
            canvas.drawRoundRect(
                RectF(inset, inset, width - inset, height - inset),
                (radiusPx - inset).coerceAtLeast(0f),
                (radiusPx - inset).coerceAtLeast(0f),
                borderPaint
            )
        }

        FileOutputStream(outFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
            fos.flush()
        }
        bitmap.recycle()
        RenderedWidgetBackground(bgPath = outFile.absolutePath, borderPath = null, isPhoto = false)
    }

    /**
     * Renders the signature Time Ruler horizontal scale bitmap for the 4×1 / 4×2 widget.
     */
    fun renderRulerStripBitmap(
        progress: Float,
        milestoneFractions: List<Float>,
        accentArgb: Int,
        trackArgb: Int,
        tickArgb: Int,
        widthPx: Int = 440,
        heightPx: Int = 40
    ): Bitmap {
        val clamped = progress.coerceIn(0f, 1f)
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pad = 10f
        val usableW = widthPx - pad * 2f
        val baselineY = heightPx - 8f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = trackArgb
            strokeWidth = 2.5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(pad, baselineY, pad + usableW, baselineY, trackPaint)

        val tickCount = 24
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 1.6f
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0..tickCount) {
            val frac = i.toFloat() / tickCount.toFloat()
            val x = pad + frac * usableW
            val isMajor = i % 6 == 0
            val len = if (isMajor) 14f else 7f
            tickPaint.color = if (frac <= clamped) accentArgb else tickArgb
            canvas.drawLine(x, baselineY, x, baselineY - len, tickPaint)
        }

        // Active fill bar
        val markerX = pad + clamped * usableW
        val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            strokeWidth = 4f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(pad, baselineY, markerX, baselineY, activePaint)

        // Optional milestone dots
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentArgb }
        val dotRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        }
        milestoneFractions.forEach { mf ->
            val mx = pad + mf.coerceIn(0f, 1f) * usableW
            canvas.drawCircle(mx, baselineY - 16f, 3.8f, dotPaint)
            canvas.drawCircle(mx, baselineY - 16f, 3.8f, dotRingPaint)
        }

        // Signal Vermilion vertical cursor marker
        val cursorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            strokeWidth = 3.5f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawLine(markerX, baselineY + 4f, markerX, 6f, cursorPaint)
        canvas.drawCircle(markerX, 6f, 4f, dotPaint)

        return bitmap
    }

    private fun centerCropBitmap(src: Bitmap, targetW: Int, targetH: Int): Bitmap {
        val scale = max(targetW.toFloat() / src.width, targetH.toFloat() / src.height)
        val scaledW = (src.width * scale).roundToInt()
        val scaledH = (src.height * scale).roundToInt()
        val scaled = Bitmap.createScaledBitmap(src, scaledW, scaledH, true)
        val left = ((scaledW - targetW) / 2).coerceAtLeast(0)
        val top = ((scaledH - targetH) / 2).coerceAtLeast(0)
        val cropped = Bitmap.createBitmap(
            targetW,
            targetH,
            Bitmap.Config.ARGB_8888
        )
        val c = Canvas(cropped)
        c.drawBitmap(
            scaled,
            Rect(left, top, left + targetW, top + targetH),
            Rect(0, 0, targetW, targetH),
            null
        )
        if (scaled !== src) scaled.recycle()
        return cropped
    }

    /**
     * Smooth 3-pass separable box blur approximation of Gaussian blur (zero RenderScript dependency).
     */
    private fun boxBlurBitmap(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        val r = radius.coerceIn(1, 32)
        if (w <= 1 || h <= 1) return src

        val srcPixels = IntArray(w * h)
        val tempPixels = IntArray(w * h)
        src.getPixels(srcPixels, 0, w, 0, 0, w, h)
        val window = r * 2 + 1

        repeat(3) {
            // Horizontal pass: srcPixels -> tempPixels
            for (y in 0 until h) {
                val rowOffset = y * w
                var sumA = 0
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (i in -r..r) {
                    val px = srcPixels[rowOffset + i.coerceIn(0, w - 1)]
                    sumA += (px ushr 24) and 0xFF
                    sumR += (px ushr 16) and 0xFF
                    sumG += (px ushr 8) and 0xFF
                    sumB += px and 0xFF
                }
                for (x in 0 until w) {
                    tempPixels[rowOffset + x] =
                        ((sumA / window) shl 24) or
                            ((sumR / window) shl 16) or
                            ((sumG / window) shl 8) or
                            (sumB / window)

                    val removePx = srcPixels[rowOffset + (x - r).coerceIn(0, w - 1)]
                    val addPx = srcPixels[rowOffset + (x + r + 1).coerceIn(0, w - 1)]
                    sumA += ((addPx ushr 24) and 0xFF) - ((removePx ushr 24) and 0xFF)
                    sumR += ((addPx ushr 16) and 0xFF) - ((removePx ushr 16) and 0xFF)
                    sumG += ((addPx ushr 8) and 0xFF) - ((removePx ushr 8) and 0xFF)
                    sumB += (addPx and 0xFF) - (removePx and 0xFF)
                }
            }

            // Vertical pass: tempPixels -> srcPixels
            for (x in 0 until w) {
                var sumA = 0
                var sumR = 0
                var sumG = 0
                var sumB = 0
                for (i in -r..r) {
                    val px = tempPixels[i.coerceIn(0, h - 1) * w + x]
                    sumA += (px ushr 24) and 0xFF
                    sumR += (px ushr 16) and 0xFF
                    sumG += (px ushr 8) and 0xFF
                    sumB += px and 0xFF
                }
                for (y in 0 until h) {
                    srcPixels[y * w + x] =
                        ((sumA / window) shl 24) or
                            ((sumR / window) shl 16) or
                            ((sumG / window) shl 8) or
                            (sumB / window)

                    val removePx = tempPixels[(y - r).coerceIn(0, h - 1) * w + x]
                    val addPx = tempPixels[(y + r + 1).coerceIn(0, h - 1) * w + x]
                    sumA += ((addPx ushr 24) and 0xFF) - ((removePx ushr 24) and 0xFF)
                    sumR += ((addPx ushr 16) and 0xFF) - ((removePx ushr 16) and 0xFF)
                    sumG += ((addPx ushr 8) and 0xFF) - ((removePx ushr 8) and 0xFF)
                    sumB += (addPx and 0xFF) - (removePx and 0xFF)
                }
            }
        }

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(srcPixels, 0, w, 0, 0, w, h)
        return out
    }
}
