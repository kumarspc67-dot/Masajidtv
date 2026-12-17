package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.model.DisplayTheme
import com.example.data.model.MosqueSettings

val LocalMasajidunPalette = staticCompositionLocalOf {
    paletteForTheme(DisplayTheme.EMERALD_GOLD)
}

val LocalBackdropStyle = staticCompositionLocalOf {
    BackdropStyle()
}

@Composable
fun MasajidunTheme(
    settings: MosqueSettings = MosqueSettings(),
    content: @Composable () -> Unit
) {
    val palette = remember(
        settings.theme,
        settings.customBgTopHex,
        settings.customBgBottomHex,
        settings.customOrnamentHex,
        settings.customAccentHex
    ) {
        resolveMasajidunPalette(settings)
    }
    val backdropStyle = remember(
        settings.backgroundGradientStyle,
        settings.ornamentStyle,
        settings.ornamentFrameStyle,
        settings.ornamentScale,
        settings.showBackdropTexture,
        settings.ambientGlowEnabled,
        settings.ornamentAnimationEnabled,
        settings.backgroundImageDim
    ) {
        settings.toBackdropStyle()
    }
    val colorScheme = if (palette.isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.goldAccent,
            onSecondary = palette.onPrimary,
            tertiary = palette.surfaceHighlight,
            background = palette.backgroundTop,
            onBackground = palette.textPrimary,
            surface = palette.surfaceCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = palette.statusOffline
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            secondary = palette.goldAccent,
            onSecondary = palette.onPrimary,
            tertiary = palette.surfaceHighlight,
            background = palette.backgroundTop,
            onBackground = palette.textPrimary,
            surface = palette.surfaceCard,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.surfaceElevated,
            onSurfaceVariant = palette.textSecondary,
            outline = palette.borderSubtle,
            error = palette.statusOffline
        )
    }

    CompositionLocalProvider(
        LocalMasajidunPalette provides palette,
        LocalBackdropStyle provides backdropStyle
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MasajidunTypography,
            content = content
        )
    }
}
