package com.example.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.core.glass.GlassDefaults
import com.example.core.glass.GlassOptics

enum class AppearanceMode(val label: String, val badgeLabel: String) {
    LIGHT("Light", "LIGHT"),
    DARK("Dark", "DARK"),
    SYSTEM("Follow System", "SYSTEM")
}

val LocalGlassPalette = staticCompositionLocalOf { LightGlassPalette }
val LocalGlassOptics = staticCompositionLocalOf { GlassDefaults.Balanced }

object GlassTheme {
    val palette: GlassPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassPalette.current

    val optics: GlassOptics
        @Composable
        @ReadOnlyComposable
        get() = LocalGlassOptics.current
}

@Composable
fun GlassPhoneTheme(
    appearanceMode: AppearanceMode = AppearanceMode.LIGHT,
    glassOptics: GlassOptics = GlassDefaults.Balanced,
    content: @Composable () -> Unit
) {
    val isDark = when (appearanceMode) {
        AppearanceMode.LIGHT -> false
        AppearanceMode.DARK -> true
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
    }

    val palette = if (isDark) DarkGlassPalette else LightGlassPalette

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accentBlue,
            secondary = palette.accentGreen,
            error = palette.accentRed,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.cardSurface,
            onPrimary = palette.primaryText,
            onBackground = palette.primaryText,
            onSurface = palette.primaryText,
            onSurfaceVariant = palette.secondaryText,
            outline = palette.separator
        )
    } else {
        lightColorScheme(
            primary = palette.accentBlue,
            secondary = palette.accentGreen,
            error = palette.accentRed,
            background = palette.background,
            surface = palette.surface,
            surfaceVariant = palette.cardSurface,
            onPrimary = palette.cardSurface,
            onBackground = palette.primaryText,
            onSurface = palette.primaryText,
            onSurfaceVariant = palette.secondaryText,
            outline = palette.separator
        )
    }

    CompositionLocalProvider(
        LocalGlassPalette provides palette,
        LocalGlassOptics provides glassOptics
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GlassMaterialTypography,
            content = content
        )
    }
}
