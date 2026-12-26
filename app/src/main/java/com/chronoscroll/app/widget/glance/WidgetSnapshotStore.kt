package com.chronoscroll.app.widget.glance

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.datastore.preferences.core.longPreferencesKey
import com.chronoscroll.app.ChronoScrollApplication
import com.chronoscroll.app.domain.model.WidgetSizeType
import com.chronoscroll.app.widget.renderer.WidgetBitmapRenderer
import java.io.File
import java.util.concurrent.ConcurrentHashMap

val WIDGET_REFRESH_NONCE_KEY = longPreferencesKey("widget_refresh_nonce")

data class WidgetSnapshot(
    val data: LoadedWidgetData,
    val bgBitmap: Bitmap?,
    val borderBitmap: Bitmap?,
    val isPhotoBg: Boolean,
    val fallbackSolidArgb: Long
)

object WidgetSnapshotStore {

    private val snapshots = ConcurrentHashMap<Int, Pair<Long, WidgetSnapshot>>()

    fun put(appWidgetId: Int, nonce: Long, snapshot: WidgetSnapshot) {
        snapshots[appWidgetId] = nonce to snapshot
    }

    fun getForNonce(appWidgetId: Int, nonce: Long): WidgetSnapshot? {
        if (nonce <= 0L) return null
        val entry = snapshots[appWidgetId] ?: return null
        return if (entry.first == nonce) entry.second else null
    }

    suspend fun loadFreshSnapshot(
        context: Context,
        appWidgetId: Int,
        sizeType: WidgetSizeType
    ): WidgetSnapshot {
        val appContext = context.applicationContext
        val data = WidgetDataLoader.load(appContext, appWidgetId, sizeType)
        val container = (appContext as ChronoScrollApplication).container

        val effectiveTimerBg = if (sizeType == WidgetSizeType.BOARD_4X2) {
            data.boardItems.firstOrNull()?.timer?.background
        } else {
            data.primaryItem?.timer?.background
        }

        val rendered = runCatching {
            WidgetBitmapRenderer.renderAndCacheLayers(
                context = appContext,
                config = data.config,
                resolvedTimerBg = effectiveTimerBg,
                globalPrefs = data.globalPrefs,
                storage = container.imageStorage
            )
        }.getOrNull()

        val effectiveBgPath = rendered?.bgPath ?: data.config.cachedBgPath
        if (rendered != null && rendered.bgPath != data.config.cachedBgPath) {
            val stored = container.widgetRepository.getWidgetConfig(appWidgetId)
            if (stored != null) {
                container.widgetRepository.saveWidgetConfig(stored.copy(cachedBgPath = rendered.bgPath))
            }
        }

        val bgBitmap = effectiveBgPath
            ?.takeIf { File(it).exists() }
            ?.let { BitmapFactory.decodeFile(it) }
        val borderBitmap = rendered?.borderPath
            ?.takeIf { File(it).exists() }
            ?.let { BitmapFactory.decodeFile(it) }
        val fallbackSolidArgb = WidgetBitmapRenderer.resolveEffectiveSolidColorArgb(
            context = appContext,
            config = data.config,
            resolvedTimerBg = effectiveTimerBg,
            globalPrefs = data.globalPrefs
        )

        return WidgetSnapshot(
            data = data,
            bgBitmap = bgBitmap,
            borderBitmap = borderBitmap,
            isPhotoBg = rendered?.isPhoto == true && bgBitmap != null,
            fallbackSolidArgb = fallbackSolidArgb
        )
    }
}
