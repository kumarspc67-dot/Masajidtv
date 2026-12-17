package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.model.DisplayTheme
import com.example.data.model.MosqueSettings
import com.example.ui.theme.ContrastRating
import com.example.ui.theme.bestReadableOnColor
import com.example.ui.theme.calculateContrastRatio
import com.example.ui.theme.contrastRatingFor
import com.example.ui.theme.formatColorHex
import com.example.ui.theme.matchingPresetId
import com.example.ui.theme.normalizeHexOrNull
import com.example.ui.theme.paletteForTheme
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.resolveRunningTextColors
import com.example.ui.theme.suggestContrastingTextHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RunningTextPaletteTest {

    @Test
    fun normalizeAndParseHex_handlesValidAndInvalidInputs() {
        assertEquals("#D4AF37", normalizeHexOrNull("  d4af37 "))
        assertEquals("#031A13", normalizeHexOrNull("#031a13"))
        assertNull(normalizeHexOrNull(""))
        assertNull(normalizeHexOrNull("#FFF"))
        assertNull(normalizeHexOrNull("#GGGGGG"))
        assertNull(normalizeHexOrNull("#1234567"))

        val parsed = parseHexColorOrNull("#D4AF37")
        assertNotNull(parsed)
        assertEquals("#D4AF37", formatColorHex(parsed!!))
        assertNull(parseHexColorOrNull("invalid"))
    }

    @Test
    fun contrastRatioAndRating_followWcagBoundaries() {
        val bwRatio = calculateContrastRatio(Color.Black, Color.White)
        assertEquals(21.0, bwRatio, 0.05)

        val sameRatio = calculateContrastRatio(Color(0xFF064E3B), Color(0xFF064E3B))
        assertEquals(1.0, sameRatio, 0.001)

        assertEquals(ContrastRating.HIGH, contrastRatingFor(4.5))
        assertEquals(ContrastRating.HIGH, contrastRatingFor(12.0))
        assertEquals(ContrastRating.MEDIUM, contrastRatingFor(3.0))
        assertEquals(ContrastRating.MEDIUM, contrastRatingFor(4.49))
        assertEquals(ContrastRating.LOW, contrastRatingFor(2.99))
    }

    @Test
    fun readableForegroundAndSuggestion_pickContrastingInk() {
        val darkBg = Color(0xFF031A13)
        val lightBg = Color(0xFFF8FAF7)

        assertEquals("#FFFFFF", suggestContrastingTextHex(darkBg))
        assertEquals("#0F172A", suggestContrastingTextHex(lightBg))

        assertTrue(calculateContrastRatio(bestReadableOnColor(darkBg), darkBg) >= 10.0)
        assertTrue(calculateContrastRatio(bestReadableOnColor(lightBg), lightBg) >= 10.0)
    }

    @Test
    fun resolveRunningTextColors_usesThemeDefaultsWhenEmptyAndCustomWhenSet() {
        val palette = paletteForTheme(DisplayTheme.EMERALD_GOLD)
        val defaultResolved = resolveRunningTextColors(MosqueSettings(), palette)
        assertFalse(defaultResolved.isCustom)
        assertEquals(palette.tickerBackground, defaultResolved.backgroundStart)
        assertEquals(palette.tickerText, defaultResolved.text)

        val customSettings = MosqueSettings(
            runningTextBgHex = "#3B0712",
            runningTextColorHex = "#FFFFFF",
            runningTextBadgeHex = "#EF4444",
            runningTextBorderHex = "#FCA5A5"
        )
        val customResolved = resolveRunningTextColors(customSettings, palette)
        assertTrue(customResolved.isCustom)
        assertEquals("#3B0712", formatColorHex(customResolved.backgroundStart))
        assertEquals("#FFFFFF", formatColorHex(customResolved.text))
        assertEquals("#EF4444", formatColorHex(customResolved.badgeStart))
        assertEquals("#FCA5A5", formatColorHex(customResolved.border))
    }

    @Test
    fun matchingPresetId_identifiesThemePresetAndCustom() {
        assertEquals("theme", matchingPresetId(MosqueSettings()))
        val crimson = MosqueSettings(
            runningTextBgHex = "#3b0712",
            runningTextColorHex = "#ffffff",
            runningTextBadgeHex = "#ef4444",
            runningTextBorderHex = "#fca5a5"
        )
        assertEquals("led_crimson", matchingPresetId(crimson))
        assertNull(matchingPresetId(crimson.copy(runningTextColorHex = "#FDE68A")))
    }
}
