package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.model.BackgroundGradientStyle
import com.example.data.model.DisplayTheme
import com.example.data.model.IslamicOrnamentStyle
import com.example.data.model.MosqueSettings
import com.example.data.model.OrnamentFrameStyle
import com.example.data.model.OrnamentScalePreset

private val SURFACE_WHITE = Color(0xFFFFFFFF)
private val SURFACE_BLACK = Color(0xFF000000)
private val INK_ON_DARK_PRIMARY = Color(0xFFF8FAFC)
private val INK_ON_DARK_SECONDARY = Color(0xFFCBD5E1)
private val INK_ON_LIGHT_PRIMARY = Color(0xFF0F172A)
private val INK_ON_LIGHT_SECONDARY = Color(0xFF334155)
private val DEFAULT_GOLD_ON_DARK = Color(0xFFE0B84C)
private val DEFAULT_GOLD_ON_LIGHT = Color(0xFF9A6700)
private val STATUS_ONLINE_DARK = Color(0xFF34D399)
private val STATUS_ONLINE_LIGHT = Color(0xFF059669)
private val STATUS_OFFLINE_DARK = Color(0xFFF87171)
private val STATUS_OFFLINE_LIGHT = Color(0xFFDC2626)

data class BackdropStyle(
    val gradientStyle: BackgroundGradientStyle = BackgroundGradientStyle.VERTICAL,
    val ornamentStyle: IslamicOrnamentStyle = IslamicOrnamentStyle.MINIMAL_FRAME,
    val frameStyle: OrnamentFrameStyle = OrnamentFrameStyle.CLEAN_MODERN,
    val ornamentScale: OrnamentScalePreset = OrnamentScalePreset.MEDIUM,
    val showTexture: Boolean = true,
    val ambientGlowEnabled: Boolean = true,
    val animationEnabled: Boolean = true,
    val imageDimAlpha: Float = 0.54f
)

data class MosqueInteriorPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val baseTheme: DisplayTheme,
    val bgTopHex: String,
    val bgBottomHex: String,
    val ornamentHex: String,
    val accentHex: String,
    val gradientStyle: BackgroundGradientStyle,
    val ornamentStyle: IslamicOrnamentStyle,
    val frameStyle: OrnamentFrameStyle,
    val patternOpacity: Float,
    val showTexture: Boolean = false
)

val MOSQUE_INTERIOR_PRESETS = listOf(
    MosqueInteriorPreset(
        id = "nabawi_emerald",
        label = "Hijau Nabawi",
        subtitle = "Karpet hijau & emas",
        baseTheme = DisplayTheme.EMERALD_GOLD,
        bgTopHex = "#042419",
        bgBottomHex = "#02100B",
        ornamentHex = "#D4AF37",
        accentHex = "#10B981",
        gradientStyle = BackgroundGradientStyle.VERTICAL,
        ornamentStyle = IslamicOrnamentStyle.MOROCCAN_ZELLIJ,
        frameStyle = OrnamentFrameStyle.MIHRAB_ARCH,
        patternOpacity = 0.34f,
        showTexture = false
    ),
    MosqueInteriorPreset(
        id = "marble_gold",
        label = "Marmer & Emas",
        subtitle = "Interior putih terang",
        baseTheme = DisplayTheme.WHITE_ELEGANT,
        bgTopHex = "#F6F2EA",
        bgBottomHex = "#E8DFCF",
        ornamentHex = "#9E7210",
        accentHex = "#047857",
        gradientStyle = BackgroundGradientStyle.RADIAL_CENTER,
        ornamentStyle = IslamicOrnamentStyle.ARABESQUE_MANDALA,
        frameStyle = OrnamentFrameStyle.DOUBLE_GOLD_BORDER,
        patternOpacity = 0.36f,
        showTexture = false
    ),
    MosqueInteriorPreset(
        id = "teak_brass",
        label = "Kayu Jati",
        subtitle = "Joglo & panel kayu",
        baseTheme = DisplayTheme.ISLAMIC_DARK,
        bgTopHex = "#28160C",
        bgBottomHex = "#120804",
        ornamentHex = "#E0B45C",
        accentHex = "#D97706",
        gradientStyle = BackgroundGradientStyle.VERTICAL,
        ornamentStyle = IslamicOrnamentStyle.TRELLIS_LATTICE,
        frameStyle = OrnamentFrameStyle.CORNER_MEDALLION,
        patternOpacity = 0.38f,
        showTexture = false
    ),
    MosqueInteriorPreset(
        id = "iznik_dome",
        label = "Kubah Turki",
        subtitle = "Keramik biru Utsmani",
        baseTheme = DisplayTheme.MIDNIGHT_BLUE,
        bgTopHex = "#06283D",
        bgBottomHex = "#03121C",
        ornamentHex = "#F0C75E",
        accentHex = "#22D3EE",
        gradientStyle = BackgroundGradientStyle.RADIAL_CENTER,
        ornamentStyle = IslamicOrnamentStyle.OTTOMAN_ARCH,
        frameStyle = OrnamentFrameStyle.MIHRAB_ARCH,
        patternOpacity = 0.38f,
        showTexture = false
    ),
    MosqueInteriorPreset(
        id = "maroon_carpet",
        label = "Marun Klasik",
        subtitle = "Karpet merah & lampu hangat",
        baseTheme = DisplayTheme.ISLAMIC_DARK,
        bgTopHex = "#2E0B16",
        bgBottomHex = "#140409",
        ornamentHex = "#F5C76B",
        accentHex = "#F59E0B",
        gradientStyle = BackgroundGradientStyle.DIAGONAL,
        ornamentStyle = IslamicOrnamentStyle.OCTAGRAM_CORNERS,
        frameStyle = OrnamentFrameStyle.DOUBLE_GOLD_BORDER,
        patternOpacity = 0.42f,
        showTexture = false
    ),
    MosqueInteriorPreset(
        id = "haram_sand",
        label = "Batu Krem",
        subtitle = "Nuansa hangat Masjidil Haram",
        baseTheme = DisplayTheme.WHITE_ELEGANT,
        bgTopHex = "#EFE6D5",
        bgBottomHex = "#DFCFAF",
        ornamentHex = "#8C5E1A",
        accentHex = "#92400E",
        gradientStyle = BackgroundGradientStyle.VERTICAL,
        ornamentStyle = IslamicOrnamentStyle.MOROCCAN_ZELLIJ,
        frameStyle = OrnamentFrameStyle.MIHRAB_ARCH,
        patternOpacity = 0.38f,
        showTexture = false
    ),
    MosqueInteriorPreset(
        id = "obsidian_minimal",
        label = "Obsidian LED",
        subtitle = "Dinding gelap minimalis",
        baseTheme = DisplayTheme.ISLAMIC_DARK,
        bgTopHex = "#0A0C10",
        bgBottomHex = "#030406",
        ornamentHex = "#EAB308",
        accentHex = "#FACC15",
        gradientStyle = BackgroundGradientStyle.SOLID,
        ornamentStyle = IslamicOrnamentStyle.MINIMAL_FRAME,
        frameStyle = OrnamentFrameStyle.CLEAN_MODERN,
        patternOpacity = 0.36f,
        showTexture = false
    ),
    MosqueInteriorPreset(
        id = "andalusia_night",
        label = "Safir Andalusia",
        subtitle = "Biru malam & perak",
        baseTheme = DisplayTheme.MIDNIGHT_BLUE,
        bgTopHex = "#091836",
        bgBottomHex = "#030816",
        ornamentHex = "#93C5FD",
        accentHex = "#38BDF8",
        gradientStyle = BackgroundGradientStyle.DIAGONAL,
        ornamentStyle = IslamicOrnamentStyle.MOROCCAN_ZELLIJ,
        frameStyle = OrnamentFrameStyle.CORNER_MEDALLION,
        patternOpacity = 0.36f,
        showTexture = false
    )
)

val INTERIOR_BG_SWATCHES = listOf(
    TickerColorSwatch("Zamrud Gelap", "#042419", Color(0xFF042419)),
    TickerColorSwatch("Hijau Nabawi", "#06402E", Color(0xFF06402E)),
    TickerColorSwatch("Teal Iznik", "#06283D", Color(0xFF06283D)),
    TickerColorSwatch("Biru Safir", "#091836", Color(0xFF091836)),
    TickerColorSwatch("Indigo Malam", "#17143A", Color(0xFF17143A)),
    TickerColorSwatch("Obsidian", "#0A0C10", Color(0xFF0A0C10)),
    TickerColorSwatch("Arang Beton", "#1E2229", Color(0xFF1E2229)),
    TickerColorSwatch("Abu Batu", "#2D3640", Color(0xFF2D3640)),
    TickerColorSwatch("Kayu Jati", "#28160C", Color(0xFF28160C)),
    TickerColorSwatch("Mahoni Tua", "#381B12", Color(0xFF381B12)),
    TickerColorSwatch("Marun Karpet", "#2E0B16", Color(0xFF2E0B16)),
    TickerColorSwatch("Marmer Gading", "#F6F2EA", Color(0xFFF6F2EA)),
    TickerColorSwatch("Krem Pasir", "#EFE6D5", Color(0xFFEFE6D5)),
    TickerColorSwatch("Putih Sejuk", "#F1F5F2", Color(0xFFF1F5F2))
)

val INTERIOR_ORNAMENT_SWATCHES = listOf(
    TickerColorSwatch("Emas Klasik", "#D4AF37", Color(0xFFD4AF37)),
    TickerColorSwatch("Kuningan", "#E0B45C", Color(0xFFE0B45C)),
    TickerColorSwatch("Champagne", "#F5D78E", Color(0xFFF5D78E)),
    TickerColorSwatch("Perunggu", "#9E7210", Color(0xFF9E7210)),
    TickerColorSwatch("Tembaga", "#8C5E1A", Color(0xFF8C5E1A)),
    TickerColorSwatch("Perak", "#CBD5E1", Color(0xFFCBD5E1)),
    TickerColorSwatch("Biru Perak", "#93C5FD", Color(0xFF93C5FD)),
    TickerColorSwatch("Pirus Iznik", "#5EEAD4", Color(0xFF5EEAD4)),
    TickerColorSwatch("Zamrud Muda", "#6EE7B7", Color(0xFF6EE7B7)),
    TickerColorSwatch("Hijau Tua", "#065F46", Color(0xFF065F46)),
    TickerColorSwatch("Putih Mutiara", "#FFFFFF", Color(0xFFFFFFFF)),
    TickerColorSwatch("Cokelat Tua", "#4A2C18", Color(0xFF4A2C18))
)

val INTERIOR_ACCENT_SWATCHES = listOf(
    TickerColorSwatch("Zamrud", "#10B981", Color(0xFF10B981)),
    TickerColorSwatch("Hijau Tua", "#047857", Color(0xFF047857)),
    TickerColorSwatch("Emas Cerah", "#EAB308", Color(0xFFEAB308)),
    TickerColorSwatch("Amber Hangat", "#D97706", Color(0xFFD97706)),
    TickerColorSwatch("Perunggu Tua", "#92400E", Color(0xFF92400E)),
    TickerColorSwatch("Biru Langit", "#38BDF8", Color(0xFF38BDF8)),
    TickerColorSwatch("Sian Iznik", "#22D3EE", Color(0xFF22D3EE)),
    TickerColorSwatch("Teal", "#0D9488", Color(0xFF0D9488)),
    TickerColorSwatch("Mawar Tua", "#BE123C", Color(0xFFBE123C)),
    TickerColorSwatch("Indigo", "#6366F1", Color(0xFF6366F1))
)

fun MosqueSettings.toBackdropStyle(): BackdropStyle = BackdropStyle(
    gradientStyle = backgroundGradientStyle,
    ornamentStyle = ornamentStyle,
    frameStyle = ornamentFrameStyle,
    ornamentScale = ornamentScale,
    showTexture = showBackdropTexture,
    ambientGlowEnabled = ambientGlowEnabled,
    animationEnabled = ornamentAnimationEnabled,
    imageDimAlpha = backgroundImageDim.coerceIn(0.25f, 0.90f)
)

fun MosqueInteriorPreset.toBackdropStyle(
    animationEnabled: Boolean = false
): BackdropStyle = BackdropStyle(
    gradientStyle = gradientStyle,
    ornamentStyle = ornamentStyle,
    frameStyle = frameStyle,
    ornamentScale = OrnamentScalePreset.MEDIUM,
    showTexture = showTexture,
    ambientGlowEnabled = true,
    animationEnabled = animationEnabled,
    imageDimAlpha = 0.70f
)

fun hasCustomThemeColors(settings: MosqueSettings): Boolean =
    parseHexColorOrNull(settings.customBgTopHex) != null ||
        parseHexColorOrNull(settings.customBgBottomHex) != null ||
        parseHexColorOrNull(settings.customOrnamentHex) != null ||
        parseHexColorOrNull(settings.customAccentHex) != null

fun applyInteriorPreset(
    settings: MosqueSettings,
    preset: MosqueInteriorPreset
): MosqueSettings = settings.copy(
    theme = preset.baseTheme,
    customBgTopHex = preset.bgTopHex,
    customBgBottomHex = preset.bgBottomHex,
    customOrnamentHex = preset.ornamentHex,
    customAccentHex = preset.accentHex,
    backgroundGradientStyle = preset.gradientStyle,
    ornamentStyle = preset.ornamentStyle,
    ornamentFrameStyle = preset.frameStyle,
    patternOpacity = preset.patternOpacity,
    showBackdropTexture = preset.showTexture
)

fun matchingInteriorPresetId(settings: MosqueSettings): String? {
    return MOSQUE_INTERIOR_PRESETS.firstOrNull { preset ->
        settings.customBgTopHex.equals(preset.bgTopHex, ignoreCase = true) &&
            settings.customBgBottomHex.equals(preset.bgBottomHex, ignoreCase = true) &&
            settings.customOrnamentHex.equals(preset.ornamentHex, ignoreCase = true) &&
            settings.customAccentHex.equals(preset.accentHex, ignoreCase = true) &&
            settings.backgroundGradientStyle == preset.gradientStyle &&
            settings.ornamentStyle == preset.ornamentStyle
    }?.id
}

fun activeThemeDisplayLabel(settings: MosqueSettings): String {
    val preset = matchingInteriorPresetId(settings)?.let { id ->
        MOSQUE_INTERIOR_PRESETS.firstOrNull { it.id == id }
    }
    return when {
        preset != null -> preset.label
        hasCustomThemeColors(settings) -> "${settings.theme.displayName} (Kustom)"
        else -> settings.theme.displayName
    }
}

fun resolveMasajidunPaletteFromPreset(preset: MosqueInteriorPreset): MasajidunPalette {
    return resolveMasajidunPalette(
        applyInteriorPreset(MosqueSettings(), preset)
    )
}

fun resolveMasajidunPalette(settings: MosqueSettings): MasajidunPalette {
    val base = paletteForTheme(settings.theme)
    val customTop = parseHexColorOrNull(settings.customBgTopHex)
    val customBottom = parseHexColorOrNull(settings.customBgBottomHex)
    val customOrnament = parseHexColorOrNull(settings.customOrnamentHex)
    val customAccent = parseHexColorOrNull(settings.customAccentHex)

    if (customTop == null && customBottom == null && customOrnament == null && customAccent == null) {
        return base
    }

    val hasCustomBg = customTop != null || customBottom != null
    val bgTop = when {
        customTop != null -> customTop
        customBottom != null -> {
            if (relativeLuminance(customBottom) < 0.25) {
                lerp(customBottom, SURFACE_WHITE, 0.08f)
            } else {
                lerp(customBottom, SURFACE_WHITE, 0.12f)
            }
        }
        else -> base.backgroundTop
    }
    val bgBottom = when {
        customBottom != null -> customBottom
        customTop != null -> {
            if (relativeLuminance(customTop) < 0.25) {
                lerp(customTop, SURFACE_BLACK, 0.48f)
            } else {
                lerp(customTop, SURFACE_BLACK, 0.08f)
            }
        }
        else -> base.backgroundBottom
    }

    val effectiveIsDark = if (hasCustomBg) {
        val avgLum = (relativeLuminance(bgTop) + relativeLuminance(bgBottom)) / 2.0
        avgLum < 0.19
    } else {
        base.isDark
    }

    val surfaceCardOpaque = if (hasCustomBg) {
        if (effectiveIsDark) lerp(bgTop, SURFACE_WHITE, 0.08f) else lerp(bgTop, SURFACE_WHITE, 0.68f)
    } else {
        base.surfaceCard.copy(alpha = 1f)
    }

    val primary = when {
        customAccent != null -> customAccent
        effectiveIsDark == base.isDark -> base.primary
        effectiveIsDark -> lerp(base.primary, SURFACE_WHITE, 0.30f)
        else -> lerp(base.primary, SURFACE_BLACK, 0.34f)
    }
    val onPrimary = if (customAccent != null || effectiveIsDark != base.isDark) {
        bestReadableOnColor(primary)
    } else {
        base.onPrimary
    }

    val baseGold = when {
        effectiveIsDark == base.isDark -> base.goldAccent
        effectiveIsDark -> DEFAULT_GOLD_ON_DARK
        else -> DEFAULT_GOLD_ON_LIGHT
    }
    val ornamentColor = customOrnament ?: baseGold
    val goldAccent = when {
        customOrnament != null && calculateContrastRatio(customOrnament, surfaceCardOpaque) >= 3.0 -> customOrnament
        else -> baseGold
    }

    val surfaceCard = if (hasCustomBg) {
        surfaceCardOpaque.copy(alpha = if (effectiveIsDark) 0.90f else 0.94f)
    } else {
        base.surfaceCard
    }
    val surfaceElevated = if (hasCustomBg) {
        if (effectiveIsDark) lerp(bgTop, SURFACE_WHITE, 0.13f) else lerp(bgTop, SURFACE_WHITE, 0.42f)
    } else {
        base.surfaceElevated
    }
    val surfaceHighlight = if (hasCustomBg) {
        if (effectiveIsDark) lerp(bgTop, primary, 0.24f) else lerp(bgTop, primary, 0.15f)
    } else {
        base.surfaceHighlight
    }

    val textPrimary = if (hasCustomBg) {
        if (effectiveIsDark) INK_ON_DARK_PRIMARY else INK_ON_LIGHT_PRIMARY
    } else {
        base.textPrimary
    }
    val textSecondary = if (hasCustomBg) {
        if (effectiveIsDark) {
            lerp(INK_ON_DARK_SECONDARY, bgTop, 0.08f)
        } else {
            lerp(INK_ON_LIGHT_SECONDARY, bgTop, 0.06f)
        }
    } else {
        base.textSecondary
    }

    val borderSubtle = ornamentColor.copy(alpha = if (effectiveIsDark) 0.34f else 0.28f)
    val ambientGlow = primary.copy(alpha = if (effectiveIsDark) 0.19f else 0.11f)
    val tickerBackground = if (hasCustomBg) {
        if (effectiveIsDark) lerp(bgBottom, SURFACE_BLACK, 0.25f) else lerp(primary, SURFACE_BLACK, 0.58f)
    } else {
        base.tickerBackground
    }
    val tickerText = if (hasCustomBg) {
        if (effectiveIsDark) Color(0xFFFDE68A) else Color(0xFFFEF3C7)
    } else {
        base.tickerText
    }

    return base.copy(
        isDark = effectiveIsDark,
        backgroundTop = bgTop,
        backgroundBottom = bgBottom,
        ambientGlow = ambientGlow,
        surfaceCard = surfaceCard,
        surfaceElevated = surfaceElevated,
        surfaceHighlight = surfaceHighlight,
        primary = primary,
        onPrimary = onPrimary,
        goldAccent = goldAccent,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        borderSubtle = borderSubtle,
        tickerBackground = tickerBackground,
        tickerText = tickerText,
        statusOnline = if (effectiveIsDark) STATUS_ONLINE_DARK else STATUS_ONLINE_LIGHT,
        statusOffline = if (effectiveIsDark) STATUS_OFFLINE_DARK else STATUS_OFFLINE_LIGHT,
        ornamentColor = ornamentColor
    )
}

fun ornamentContrastRatio(palette: MasajidunPalette): Double {
    val midBg = lerp(palette.backgroundTop, palette.backgroundBottom, 0.5f)
    return calculateContrastRatio(palette.ornamentColor, midBg)
}

fun suggestContrastingOrnamentHex(palette: MasajidunPalette): String {
    return if (palette.isDark) "#E0B45C" else "#8C5E1A"
}
