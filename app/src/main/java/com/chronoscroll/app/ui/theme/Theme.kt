package com.chronoscroll.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.chronoscroll.app.domain.model.ThemeMode

private val ChronoLightColorScheme = lightColorScheme(
    primary = DeepInkNavy,
    onPrimary = WarmOffWhite,
    primaryContainer = SoftPaperVariant,
    onPrimaryContainer = DeepInkNavy,
    secondary = SignalVermilion,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFEAE5),
    onSecondaryContainer = DeepInkNavy,
    tertiary = SignalVermilion,
    onTertiary = Color.White,
    background = WarmOffWhite,
    onBackground = DeepInkNavy,
    surface = WarmOffWhite,
    onSurface = DeepInkNavy,
    surfaceVariant = SoftPaperVariant,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = PurePaper,
    surfaceContainerLow = WarmOffWhite,
    surfaceContainer = Color(0xFFF6F4EF),
    surfaceContainerHigh = SoftPaperVariant,
    surfaceContainerHighest = Color(0xFFEBE8E0),
    outline = HairlineLight,
    outlineVariant = HairlineLight
)

private val ChronoDarkColorScheme = darkColorScheme(
    primary = DarkPrimaryText,
    onPrimary = DeepInkNavy,
    primaryContainer = DarkSurfaceVariant,
    onPrimaryContainer = DarkPrimaryText,
    secondary = SignalVermilionDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF42211D),
    onSecondaryContainer = Color(0xFFFFDDD6),
    tertiary = SignalVermilionDark,
    onTertiary = Color.White,
    background = DarkCanvas,
    onBackground = DarkPrimaryText,
    surface = DarkInkSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkMutedText,
    surfaceContainerLowest = DarkCanvas,
    surfaceContainerLow = DarkInkSurface,
    surfaceContainer = Color(0xFF1A253A),
    surfaceContainerHigh = DarkSurfaceVariant,
    surfaceContainerHighest = Color(0xFF25344E),
    outline = HairlineDark,
    outlineVariant = HairlineDark
)

@Immutable
data class ChronoExtendedColors(
    val accent: Color,
    val hairline: Color,
    val mutedText: Color,
    val paperSurface: Color,
    val isDark: Boolean
)

val LocalChronoColors = staticCompositionLocalOf {
    ChronoExtendedColors(
        accent = SignalVermilion,
        hairline = HairlineLight,
        mutedText = MutedInk,
        paperSurface = PurePaper,
        isDark = false
    )
}

@Composable
fun ChronoScrollTheme(
    themeMode: ThemeMode = ThemeMode.LIGHT,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isDark -> ChronoDarkColorScheme
        else -> ChronoLightColorScheme
    }

    val extendedColors = if (isDark) {
        ChronoExtendedColors(
            accent = SignalVermilionDark,
            hairline = HairlineDark,
            mutedText = DarkMutedText,
            paperSurface = DarkInkSurface,
            isDark = true
        )
    } else {
        ChronoExtendedColors(
            accent = SignalVermilion,
            hairline = HairlineLight,
            mutedText = MutedInk,
            paperSurface = PurePaper,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalChronoColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ChronoTypography,
            shapes = ChronoShapes,
            content = content
        )
    }
}

object ChronoTheme {
    val colors: ChronoExtendedColors
        @Composable get() = LocalChronoColors.current
}
