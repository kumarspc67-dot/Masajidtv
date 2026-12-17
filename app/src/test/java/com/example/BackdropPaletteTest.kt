package com.example

import com.example.data.model.BackgroundGradientStyle
import com.example.data.model.DisplayTheme
import com.example.data.model.IslamicOrnamentStyle
import com.example.data.model.MosqueSettings
import com.example.ui.theme.MOSQUE_INTERIOR_PRESETS
import com.example.ui.theme.activeThemeDisplayLabel
import com.example.ui.theme.applyInteriorPreset
import com.example.ui.theme.calculateContrastRatio
import com.example.ui.theme.formatColorHex
import com.example.ui.theme.hasCustomThemeColors
import com.example.ui.theme.matchingInteriorPresetId
import com.example.ui.theme.normalizeHexOrNull
import com.example.ui.theme.ornamentContrastRatio
import com.example.ui.theme.paletteForTheme
import com.example.ui.theme.resolveMasajidunPalette
import com.example.ui.theme.resolveMasajidunPaletteFromPreset
import com.example.ui.theme.suggestContrastingOrnamentHex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackdropPaletteTest {

    @Test
    fun resolveMasajidunPalette_withoutCustomHexMatchesBaseTheme() {
        DisplayTheme.entries.forEach { theme ->
            val settings = MosqueSettings(theme = theme)
            assertEquals(paletteForTheme(theme), resolveMasajidunPalette(settings))
            assertFalse(hasCustomThemeColors(settings))
        }
    }

    @Test
    fun resolveMasajidunPalette_autoFlipsDarkAndLightWithReadableText() {
        val lightOnDarkBase = resolveMasajidunPalette(
            MosqueSettings(
                theme = DisplayTheme.EMERALD_GOLD,
                customBgTopHex = "#F6F2EA",
                customBgBottomHex = "#E8DFCF"
            )
        )
        assertFalse(lightOnDarkBase.isDark)
        assertTrue(calculateContrastRatio(lightOnDarkBase.textPrimary, lightOnDarkBase.backgroundTop) >= 7.0)

        val darkOnLightBase = resolveMasajidunPalette(
            MosqueSettings(
                theme = DisplayTheme.WHITE_ELEGANT,
                customBgTopHex = "#28160C",
                customBgBottomHex = "#120804"
            )
        )
        assertTrue(darkOnLightBase.isDark)
        assertTrue(calculateContrastRatio(darkOnLightBase.textPrimary, darkOnLightBase.backgroundTop) >= 7.0)
    }

    @Test
    fun resolveMasajidunPalette_ignoresInvalidHexAndAppliesOverrides() {
        val invalid = resolveMasajidunPalette(
            MosqueSettings(
                theme = DisplayTheme.ROYAL_GREEN,
                customBgTopHex = "not-a-hex",
                customOrnamentHex = "#12"
            )
        )
        assertEquals(paletteForTheme(DisplayTheme.ROYAL_GREEN), invalid)

        val overridden = resolveMasajidunPalette(
            MosqueSettings(
                theme = DisplayTheme.EMERALD_GOLD,
                customOrnamentHex = "#93C5FD",
                customAccentHex = "#FACC15"
            )
        )
        assertEquals("#93C5FD", formatColorHex(overridden.ornamentColor))
        assertEquals("#FACC15", formatColorHex(overridden.primary))
        assertTrue(calculateContrastRatio(overridden.onPrimary, overridden.primary) >= 7.0)
    }

    @Test
    fun resolveMasajidunPalette_keepsHeadingGoldReadableWhenOrnamentIsLowContrast() {
        val lowContrast = resolveMasajidunPalette(
            MosqueSettings(
                theme = DisplayTheme.ISLAMIC_DARK,
                customBgTopHex = "#0A0C10",
                customBgBottomHex = "#050608",
                customOrnamentHex = "#0D1016"
            )
        )
        assertEquals("#0D1016", formatColorHex(lowContrast.ornamentColor))
        assertTrue(ornamentContrastRatio(lowContrast) < 1.35)
        assertTrue(calculateContrastRatio(lowContrast.goldAccent, lowContrast.backgroundTop) >= 4.5)
    }

    @Test
    fun allInteriorPresets_haveValidHexUniqueIdsAndStrongContrast() {
        assertEquals(8, MOSQUE_INTERIOR_PRESETS.size)
        val ids = MOSQUE_INTERIOR_PRESETS.map { it.id }.toSet()
        assertEquals(MOSQUE_INTERIOR_PRESETS.size, ids.size)

        MOSQUE_INTERIOR_PRESETS.forEach { preset ->
            assertNotNull("Invalid bgTop on ${preset.id}", normalizeHexOrNull(preset.bgTopHex))
            assertNotNull("Invalid bgBottom on ${preset.id}", normalizeHexOrNull(preset.bgBottomHex))
            assertNotNull("Invalid ornament on ${preset.id}", normalizeHexOrNull(preset.ornamentHex))
            assertNotNull("Invalid accent on ${preset.id}", normalizeHexOrNull(preset.accentHex))

            val resolved = resolveMasajidunPaletteFromPreset(preset)
            assertTrue(
                "Text contrast too low on ${preset.id}",
                calculateContrastRatio(resolved.textPrimary, resolved.backgroundTop) >= 7.0
            )
            assertTrue(
                "Ornament contrast too low on ${preset.id}",
                ornamentContrastRatio(resolved) >= 3.0
            )
        }
    }

    @Test
    fun applyAndMatchInteriorPreset_tracksSelectionAndDisplayLabel() {
        val preset = MOSQUE_INTERIOR_PRESETS.first { it.id == "teak_brass" }
        val applied = applyInteriorPreset(MosqueSettings(), preset)
        assertEquals("teak_brass", matchingInteriorPresetId(applied))
        assertEquals(preset.label, activeThemeDisplayLabel(applied))
        assertEquals(IslamicOrnamentStyle.TRELLIS_LATTICE, applied.ornamentStyle)
        assertEquals(BackgroundGradientStyle.VERTICAL, applied.backgroundGradientStyle)

        val tweaked = applied.copy(customOrnamentHex = "#FFFFFF")
        assertNull(matchingInteriorPresetId(tweaked))
        assertTrue(activeThemeDisplayLabel(tweaked).contains("Kustom"))
    }

    @Test
    fun suggestContrastingOrnamentHex_differsForDarkAndLight() {
        val dark = paletteForTheme(DisplayTheme.ISLAMIC_DARK)
        val light = paletteForTheme(DisplayTheme.WHITE_ELEGANT)
        assertEquals("#E0B45C", suggestContrastingOrnamentHex(dark))
        assertEquals("#8C5E1A", suggestContrastingOrnamentHex(light))
    }
}
