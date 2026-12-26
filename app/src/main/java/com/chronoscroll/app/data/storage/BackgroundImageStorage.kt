package com.chronoscroll.app.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.util.Log
import com.chronoscroll.app.ui.background.NormalizedCropRect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class StagedImage(
    val filePath: String,
    val width: Int,
    val height: Int,
    val isTemporary: Boolean
)

/**
 * Manages internal storage for background images (`filesDir/backgrounds/`),
 * crop staging images (`cacheDir/`), and pre-rendered widget bitmaps (`filesDir/widget_cache/`).
 */
class BackgroundImageStorage(context: Context) {

    private val appContext = context.applicationContext

    val backgroundsDir: File
        get() = File(appContext.filesDir, BACKGROUNDS_DIR_NAME).apply { mkdirs() }

    val widgetCacheDir: File
        get() = File(appContext.filesDir, WIDGET_CACHE_DIR_NAME).apply { mkdirs() }

    fun widgetCacheFile(appWidgetId: Int): File =
        File(widgetCacheDir, "widget_${appWidgetId}.png")

    fun widgetBorderCacheFile(appWidgetId: Int): File =
        File(widgetCacheDir, "widget_${appWidgetId}_border.png")

    /**
     * Stages a gallery URI into a readable upright JPEG in `cacheDir` (max 2048px edge)
     * so the interactive PhotoCropDialog can let the user pan/zoom and pick any sub-region.
     */
    suspend fun stageUriForCrop(uri: Uri): StagedImage? = withContext(Dispatchers.IO) {
        val rawTemp = File(appContext.cacheDir, "import_raw_${UUID.randomUUID()}.tmp")
        try {
            val input = appContext.contentResolver.openInputStream(uri)
                ?: run {
                    Log.e(TAG, "openInputStream returned null for uri=$uri")
                    return@withContext null
                }
            input.use { src ->
                FileOutputStream(rawTemp).use { dst ->
                    src.copyTo(dst)
                    dst.flush()
                }
            }
            if (!rawTemp.exists() || rawTemp.length() == 0L) return@withContext null

            val decoded = decodeWithImageDecoder(rawTemp, STAGE_MAX_EDGE_PX)
                ?: decodeWithBitmapFactory(rawTemp, STAGE_MAX_EDGE_PX)
                ?: return@withContext null

            val stagedFile = File(appContext.cacheDir, "crop_stage_${UUID.randomUUID()}.jpg")
            FileOutputStream(stagedFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                fos.flush()
            }
            val w = decoded.width
            val h = decoded.height
            decoded.recycle()

            if (stagedFile.exists() && stagedFile.length() > 0L) {
                StagedImage(filePath = stagedFile.absolutePath, width = w, height = h, isTemporary = true)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to stage image for crop uri=$uri", e)
            null
        } finally {
            runCatching { if (rawTemp.exists()) rawTemp.delete() }
        }
    }

    /**
     * Probes an existing saved local background photo so users can re-crop it anytime.
     */
    fun probeLocalImage(path: String?): StagedImage? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        return if (bounds.outWidth > 0 && bounds.outHeight > 0) {
            StagedImage(filePath = path, width = bounds.outWidth, height = bounds.outHeight, isTemporary = false)
        } else {
            null
        }
    }

    /**
     * Crops the exact region defined by [cropRect] from [staged] and saves a JPEG 85%
     * (max 1440px edge) inside `filesDir/backgrounds/`.
     */
    suspend fun cropAndSaveStagedImage(
        staged: StagedImage,
        cropRect: NormalizedCropRect
    ): String? = withContext(Dispatchers.IO) {
        try {
            val src = BitmapFactory.decodeFile(staged.filePath) ?: return@withContext null
            val leftPx = (cropRect.left * src.width).roundToInt().coerceIn(0, (src.width - 1).coerceAtLeast(0))
            val topPx = (cropRect.top * src.height).roundToInt().coerceIn(0, (src.height - 1).coerceAtLeast(0))
            val cropW = ((cropRect.right - cropRect.left) * src.width).roundToInt()
                .coerceIn(1, src.width - leftPx)
            val cropH = ((cropRect.bottom - cropRect.top) * src.height).roundToInt()
                .coerceIn(1, src.height - topPx)

            val cropped = Bitmap.createBitmap(src, leftPx, topPx, cropW, cropH)
            if (cropped !== src) src.recycle()

            val maxEdge = max(cropped.width, cropped.height)
            val finalBitmap = if (maxEdge > MAX_EDGE_PX) {
                val scale = MAX_EDGE_PX.toFloat() / maxEdge.toFloat()
                Bitmap.createScaledBitmap(
                    cropped,
                    (cropped.width * scale).roundToInt().coerceAtLeast(1),
                    (cropped.height * scale).roundToInt().coerceAtLeast(1),
                    true
                ).also { if (it !== cropped) cropped.recycle() }
            } else {
                cropped
            }

            val outFile = File(backgroundsDir, "bg_${UUID.randomUUID()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
                fos.flush()
            }
            finalBitmap.recycle()

            if (outFile.exists() && outFile.length() > 0L) outFile.absolutePath else null
        } catch (e: Exception) {
            Log.e(TAG, "Failed to crop and save image", e)
            null
        } finally {
            if (staged.isTemporary) {
                deleteFileIfExists(staged.filePath)
            }
        }
    }

    fun discardStagedImage(staged: StagedImage) {
        if (staged.isTemporary) {
            deleteFileIfExists(staged.filePath)
        }
    }

    suspend fun importImageFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        val staged = stageUriForCrop(uri) ?: return@withContext null
        cropAndSaveStagedImage(staged, NormalizedCropRect(0f, 0f, 1f, 1f))
    }

    private fun decodeWithImageDecoder(file: File, maxEdgeLimit: Int): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        return runCatching {
            val source = ImageDecoder.createSource(file)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val w = info.size.width
                val h = info.size.height
                val largest = max(w, h)
                if (largest > maxEdgeLimit) {
                    val scale = maxEdgeLimit.toFloat() / largest.toFloat()
                    decoder.setTargetSize(
                        (w * scale).roundToInt().coerceAtLeast(1),
                        (h * scale).roundToInt().coerceAtLeast(1)
                    )
                }
            }
        }.onFailure { e ->
            Log.w(TAG, "ImageDecoder failed, falling back to BitmapFactory", e)
        }.getOrNull()
    }

    private fun decodeWithBitmapFactory(file: File, maxEdgeLimit: Int): Bitmap? {
        val path = file.absolutePath
        // NOTE: BitmapFactory.decodeFile returns null when inJustDecodeBounds = true by design!
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)

        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) {
            Log.e(TAG, "Invalid image bounds (${srcW}x${srcH}) for path=$path")
            return null
        }

        val decodeOptions = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(srcW, srcH, maxEdgeLimit)
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(path, decodeOptions) ?: return null

        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val oriented = applyExifOrientation(raw, orientation)
        if (oriented !== raw) raw.recycle()
        return oriented
    }

    fun deleteFileIfExists(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        return file.exists() && file.delete()
    }

    fun deleteWidgetCache(appWidgetId: Int): Boolean {
        val bgDeleted = deleteFileIfExists(widgetCacheFile(appWidgetId).absolutePath)
        val borderDeleted = deleteFileIfExists(widgetBorderCacheFile(appWidgetId).absolutePath)
        return bgDeleted || borderDeleted
    }

    fun cleanupOrphanedBackgrounds(referencedPaths: Set<String>) {
        val dir = backgroundsDir
        val files = dir.listFiles() ?: return
        files.forEach { file ->
            if (file.isFile && file.absolutePath !in referencedPaths) {
                file.delete()
            }
        }
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var inSampleSize = 1
        val largest = max(width, height)
        while ((largest / inSampleSize) > maxEdge * 2) {
            inSampleSize *= 2
        }
        return inSampleSize.coerceAtLeast(1)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return runCatching {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        }.getOrDefault(bitmap)
    }

    companion object {
        private const val TAG = "BackgroundImageStorage"
        const val BACKGROUNDS_DIR_NAME = "backgrounds"
        const val WIDGET_CACHE_DIR_NAME = "widget_cache"
        const val STAGE_MAX_EDGE_PX = 2048
        const val MAX_EDGE_PX = 1440
        const val JPEG_QUALITY = 85
    }
}
