package com.chronoscroll.app.ui.background

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.chronoscroll.app.data.datastore.UserPreferences
import com.chronoscroll.app.domain.model.BackgroundMode
import com.chronoscroll.app.domain.model.GlobalBackgroundMode
import com.chronoscroll.app.domain.model.TimerBackgroundConfig
import com.chronoscroll.app.ui.theme.DarkCanvas
import com.chronoscroll.app.ui.theme.WarmOffWhite
import java.io.File

data class ResolvedDetailBackdrop(
    val isPhoto: Boolean,
    val solidColorArgb: Long,
    val photoPath: String?,
    val scrimOpacity: Float,
    val blurRadius: Float,
    val usesGlobalPaperThemeFallback: Boolean
)

fun resolveEffectiveBackgroundForDetail(
    timerBg: TimerBackgroundConfig,
    prefs: UserPreferences,
    isDarkTheme: Boolean
): ResolvedDetailBackdrop {
    return when (timerBg.mode) {
        BackgroundMode.SOLID_COLOR -> ResolvedDetailBackdrop(
            isPhoto = false,
            solidColorArgb = timerBg.solidColorArgb ?: 0xFFFAF9F6L,
            photoPath = null,
            scrimOpacity = 0f,
            blurRadius = 0f,
            usesGlobalPaperThemeFallback = false
        )
        BackgroundMode.PHOTO -> {
            if (!timerBg.photoPath.isNullOrBlank() && File(timerBg.photoPath).exists()) {
                ResolvedDetailBackdrop(
                    isPhoto = true,
                    solidColorArgb = 0xFF152033L,
                    photoPath = timerBg.photoPath,
                    scrimOpacity = timerBg.scrimOpacity,
                    blurRadius = timerBg.blurRadius,
                    usesGlobalPaperThemeFallback = false
                )
            } else {
                ResolvedDetailBackdrop(
                    isPhoto = false,
                    solidColorArgb = if (isDarkTheme) 0xFF152033L else 0xFFFFFFFFL,
                    photoPath = null,
                    scrimOpacity = 0f,
                    blurRadius = 0f,
                    usesGlobalPaperThemeFallback = true
                )
            }
        }
        BackgroundMode.FOLLOW_GLOBAL -> {
            if (prefs.globalBgMode == GlobalBackgroundMode.PHOTO &&
                !prefs.globalBgImagePath.isNullOrBlank() &&
                File(prefs.globalBgImagePath).exists()
            ) {
                ResolvedDetailBackdrop(
                    isPhoto = true,
                    solidColorArgb = 0xFF152033L,
                    photoPath = prefs.globalBgImagePath,
                    scrimOpacity = prefs.globalBgScrimOpacity,
                    blurRadius = prefs.globalBgBlurRadius,
                    usesGlobalPaperThemeFallback = false
                )
            } else {
                val isDefaultPaper = (prefs.globalBgColorArgb and 0x00FFFFFFL) == 0x00FAF9F6L
                ResolvedDetailBackdrop(
                    isPhoto = false,
                    solidColorArgb = if (isDefaultPaper && isDarkTheme) 0xFF152033L else if (isDefaultPaper) 0xFFFFFFFFL else prefs.globalBgColorArgb,
                    photoPath = null,
                    scrimOpacity = 0f,
                    blurRadius = 0f,
                    usesGlobalPaperThemeFallback = isDefaultPaper
                )
            }
        }
    }
}

fun hasActiveGlobalPhoto(prefs: UserPreferences): Boolean =
    prefs.globalBgMode == GlobalBackgroundMode.PHOTO &&
        !prefs.globalBgImagePath.isNullOrBlank() &&
        File(prefs.globalBgImagePath).exists()

/**
 * Tier 1 (Bottom Layer) — Fixed root canvas behind the Home HorizontalPager.
 */
@Composable
fun GlobalBackgroundCanvas(
    preferences: UserPreferences,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val isDefaultPaper = (preferences.globalBgColorArgb and 0x00FFFFFFL) == 0x00FAF9F6L
    if (hasActiveGlobalPhoto(preferences)) {
        val imagePath = preferences.globalBgImagePath!!
        val scrimColor = if (isDarkTheme) DarkCanvas else WarmOffWhite
        Box(modifier = modifier.fillMaxSize()) {
            AsyncImage(
                model = File(imagePath),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (preferences.globalBgBlurRadius > 0.5f) {
                            Modifier.blur(preferences.globalBgBlurRadius.dp)
                        } else {
                            Modifier
                        }
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor.copy(alpha = preferences.globalBgScrimOpacity.coerceIn(0f, 0.9f)))
            )
        }
    } else {
        val bgColor = if (isDefaultPaper && isDarkTheme) {
            MaterialTheme.colorScheme.background
        } else {
            Color(preferences.globalBgColorArgb)
        }
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(bgColor)
        )
    }
}

/**
 * Tier 3 (Top Layer) — 100% opaque backdrop rendered inside clipped 16.dp card bounds
 * for timers with an independent solid color or photo override.
 */
@Composable
fun TimerCardBackgroundBackdrop(
    background: TimerBackgroundConfig,
    modifier: Modifier = Modifier
) {
    when (background.mode) {
        BackgroundMode.SOLID_COLOR -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Color(background.solidColorArgb ?: 0xFFFAF9F6L))
            )
        }
        BackgroundMode.PHOTO -> {
            val path = background.photoPath
            if (!path.isNullOrBlank() && File(path).exists()) {
                Box(modifier = modifier.fillMaxSize()) {
                    AsyncImage(
                        model = File(path),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (background.blurRadius > 0.5f) {
                                    Modifier.blur(background.blurRadius.dp)
                                } else {
                                    Modifier
                                }
                            )
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = background.scrimOpacity.coerceIn(0f, 0.85f)))
                    )
                }
            } else {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .background(Color(0xFF152033L))
                )
            }
        }
        BackgroundMode.FOLLOW_GLOBAL -> Unit
    }
}
