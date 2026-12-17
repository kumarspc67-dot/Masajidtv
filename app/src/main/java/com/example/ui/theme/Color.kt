package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.data.model.DisplayTheme

data class MasajidunPalette(
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val ambientGlow: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val surfaceHighlight: Color,
    val primary: Color,
    val onPrimary: Color,
    val goldAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderSubtle: Color,
    val tickerBackground: Color,
    val tickerText: Color,
    val statusOnline: Color,
    val statusOffline: Color,
    val alertBanner: Color,
    val ornamentColor: Color = goldAccent
)

val SholatRoomVeil = Color(0xFF030506)
val SholatInkPrimary = Color(0xFFF1F5F9)
val SholatInkSecondary = Color(0xFFCBD5E1)
val SholatInkMuted = Color(0xFF94A3B8)
val TvBezelOuter = Color(0xFF232830)
val ClockShadowOnDark = Color(0x66000000)
val ClockShadowOnLight = Color(0x40FFFFFF)

fun paletteForTheme(theme: DisplayTheme): MasajidunPalette = when (theme) {
    DisplayTheme.EMERALD_GOLD -> MasajidunPalette(
        isDark = true,
        backgroundTop = Color(0xFF041C1A),
        backgroundBottom = Color(0xFF020C0B),
        ambientGlow = Color(0xFF14B88A).copy(alpha = 0.14f),
        surfaceCard = Color(0xFF06201D).copy(alpha = 0.86f),
        surfaceElevated = Color(0xFF0A2E29),
        surfaceHighlight = Color(0xFF0F4C3E),
        primary = Color(0xFF10B981),
        onPrimary = Color(0xFF021610),
        goldAccent = Color(0xFFE3BE64),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFC5DDD6),
        borderSubtle = Color(0xFFFFFFFF).copy(alpha = 0.14f),
        tickerBackground = Color(0xFF031412),
        tickerText = Color(0xFFF8FAFC),
        statusOnline = Color(0xFF34D399),
        statusOffline = Color(0xFFF87171),
        alertBanner = Color(0xFFD97706)
    )

    DisplayTheme.ISLAMIC_DARK -> MasajidunPalette(
        isDark = true,
        backgroundTop = Color(0xFF0B0E13),
        backgroundBottom = Color(0xFF040507),
        ambientGlow = Color(0xFFEAB308).copy(alpha = 0.11f),
        surfaceCard = Color(0xFF12161E).copy(alpha = 0.88f),
        surfaceElevated = Color(0xFF1A202C),
        surfaceHighlight = Color(0xFF292414),
        primary = Color(0xFFEAB308),
        onPrimary = Color(0xFF0B0D10),
        goldAccent = Color(0xFFFACC15),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFCBD5E1),
        borderSubtle = Color(0xFFFFFFFF).copy(alpha = 0.13f),
        tickerBackground = Color(0xFF080A0E),
        tickerText = Color(0xFFF8FAFC),
        statusOnline = Color(0xFF4ADE80),
        statusOffline = Color(0xFFFB7185),
        alertBanner = Color(0xFFB45309)
    )

    DisplayTheme.WHITE_ELEGANT -> MasajidunPalette(
        isDark = false,
        backgroundTop = Color(0xFFF6F4EE),
        backgroundBottom = Color(0xFFE9ECE6),
        ambientGlow = Color(0xFF059669).copy(alpha = 0.08f),
        surfaceCard = Color(0xFFFFFFFF).copy(alpha = 0.90f),
        surfaceElevated = Color(0xFFF2F3EE),
        surfaceHighlight = Color(0xFFD1FAE5),
        primary = Color(0xFF047857),
        onPrimary = Color(0xFFFFFFFF),
        goldAccent = Color(0xFFA16207),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF334155),
        borderSubtle = Color(0xFF0F172A).copy(alpha = 0.10f),
        tickerBackground = Color(0xFF063B2D),
        tickerText = Color(0xFFF8FAFC),
        statusOnline = Color(0xFF059669),
        statusOffline = Color(0xFFDC2626),
        alertBanner = Color(0xFFD97706)
    )

    DisplayTheme.ROYAL_GREEN -> MasajidunPalette(
        isDark = true,
        backgroundTop = Color(0xFF052E21),
        backgroundBottom = Color(0xFF02160F),
        ambientGlow = Color(0xFF34D399).copy(alpha = 0.16f),
        surfaceCard = Color(0xFF093B2B).copy(alpha = 0.88f),
        surfaceElevated = Color(0xFF0E4D38),
        surfaceHighlight = Color(0xFF14664A),
        primary = Color(0xFF34D399),
        onPrimary = Color(0xFF022117),
        goldAccent = Color(0xFFFBBF24),
        textPrimary = Color(0xFFECFDF5),
        textSecondary = Color(0xFFB8E8D4),
        borderSubtle = Color(0xFFFFFFFF).copy(alpha = 0.15f),
        tickerBackground = Color(0xFF031D14),
        tickerText = Color(0xFFF8FAFC),
        statusOnline = Color(0xFF6EE7B7),
        statusOffline = Color(0xFFFCA5A5),
        alertBanner = Color(0xFFD97706)
    )

    DisplayTheme.MIDNIGHT_BLUE -> MasajidunPalette(
        isDark = true,
        backgroundTop = Color(0xFF071327),
        backgroundBottom = Color(0xFF030812),
        ambientGlow = Color(0xFF38BDF8).copy(alpha = 0.14f),
        surfaceCard = Color(0xFF0D1D3B).copy(alpha = 0.88f),
        surfaceElevated = Color(0xFF14284E),
        surfaceHighlight = Color(0xFF1C3A70),
        primary = Color(0xFF38BDF8),
        onPrimary = Color(0xFF031226),
        goldAccent = Color(0xFFF5B841),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFC2DFF5),
        borderSubtle = Color(0xFFFFFFFF).copy(alpha = 0.14f),
        tickerBackground = Color(0xFF040C1A),
        tickerText = Color(0xFFF8FAFC),
        statusOnline = Color(0xFF34D399),
        statusOffline = Color(0xFFF87171),
        alertBanner = Color(0xFFD97706)
    )
}
