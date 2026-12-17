package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.model.MosqueSettings
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

private val TICKER_INK_DARK = Color(0xFF0A0F0D)
private val TICKER_INK_LIGHT = Color(0xFFF8FAFC)

data class RunningTextResolvedColors(
    val backgroundStart: Color,
    val backgroundCenter: Color,
    val text: Color,
    val badgeStart: Color,
    val badgeEnd: Color,
    val onBadge: Color,
    val border: Color,
    val isCustom: Boolean
)

data class TickerColorSwatch(
    val name: String,
    val hex: String,
    val color: Color
)

data class TickerColorPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val bgHex: String,
    val textHex: String,
    val badgeHex: String,
    val borderHex: String
)

data class RunningTextTemplate(
    val chipLabel: String,
    val content: String
)

enum class ContrastRating(val label: String) {
    HIGH("Sangat Jelas"),
    MEDIUM("Cukup Jelas"),
    LOW("Kontras Rendah")
}

val RUNNING_TEXT_COLOR_PRESETS = listOf(
    TickerColorPreset(
        id = "theme",
        label = "Ikuti Tema",
        subtitle = "Selaras tema aktif",
        bgHex = "",
        textHex = "",
        badgeHex = "",
        borderHex = ""
    ),
    TickerColorPreset(
        id = "emerald_gold",
        label = "Zamrud Emas",
        subtitle = "Klasik masjid",
        bgHex = "#031A13",
        textHex = "#FDE68A",
        badgeHex = "#D4AF37",
        borderHex = "#D4AF37"
    ),
    TickerColorPreset(
        id = "led_amber",
        label = "LED Hitam Emas",
        subtitle = "Tegas & kontras",
        bgHex = "#08090C",
        textHex = "#FACC15",
        badgeHex = "#EAB308",
        borderHex = "#FACC15"
    ),
    TickerColorPreset(
        id = "led_crimson",
        label = "Merah Penting",
        subtitle = "Info mendesak",
        bgHex = "#3B0712",
        textHex = "#FFFFFF",
        badgeHex = "#EF4444",
        borderHex = "#FCA5A5"
    ),
    TickerColorPreset(
        id = "sapphire_night",
        label = "Safir Malam",
        subtitle = "Biru elegan",
        bgHex = "#071733",
        textHex = "#E0F2FE",
        badgeHex = "#38BDF8",
        borderHex = "#F59E0B"
    ),
    TickerColorPreset(
        id = "nabawi_green",
        label = "Hijau Nabawi",
        subtitle = "Sejuk & terang",
        bgHex = "#064E3B",
        textHex = "#FEFCE8",
        badgeHex = "#FBBF24",
        borderHex = "#34D399"
    ),
    TickerColorPreset(
        id = "ivory_clean",
        label = "Putih Gading",
        subtitle = "Cerah & bersih",
        bgHex = "#F8FAF7",
        textHex = "#064E3B",
        badgeHex = "#047857",
        borderHex = "#B45309"
    ),
    TickerColorPreset(
        id = "royal_maroon",
        label = "Marun Kerajaan",
        subtitle = "Hangat & mewah",
        bgHex = "#2E0B16",
        textHex = "#FEF3C7",
        badgeHex = "#F59E0B",
        borderHex = "#FBBF24"
    )
)

val TICKER_BG_SWATCHES = listOf(
    TickerColorSwatch("Zamrud Gelap", "#031A13", Color(0xFF031A13)),
    TickerColorSwatch("Hijau Nabawi", "#064E3B", Color(0xFF064E3B)),
    TickerColorSwatch("Obsidian LED", "#08090C", Color(0xFF08090C)),
    TickerColorSwatch("Arang Tua", "#18181B", Color(0xFF18181B)),
    TickerColorSwatch("Biru Safir", "#071733", Color(0xFF071733)),
    TickerColorSwatch("Biru Indigo", "#1E1B4B", Color(0xFF1E1B4B)),
    TickerColorSwatch("Merah Tua", "#3B0712", Color(0xFF3B0712)),
    TickerColorSwatch("Marun", "#2E0B16", Color(0xFF2E0B16)),
    TickerColorSwatch("Cokelat Kayu", "#2C1810", Color(0xFF2C1810)),
    TickerColorSwatch("Teal Dalam", "#042F2E", Color(0xFF042F2E)),
    TickerColorSwatch("Putih Gading", "#F8FAF7", Color(0xFFF8FAF7)),
    TickerColorSwatch("Krem Hangat", "#FEF3C7", Color(0xFFFEF3C7))
)

val TICKER_TEXT_SWATCHES = listOf(
    TickerColorSwatch("Putih Bersih", "#FFFFFF", Color(0xFFFFFFFF)),
    TickerColorSwatch("Emas Muda", "#FDE68A", Color(0xFFFDE68A)),
    TickerColorSwatch("Kuning LED", "#FACC15", Color(0xFFFACC15)),
    TickerColorSwatch("Krem Gading", "#FEFCE8", Color(0xFFFEFCE8)),
    TickerColorSwatch("Hijau Mint", "#6EE7B7", Color(0xFF6EE7B7)),
    TickerColorSwatch("Hijau LED", "#4ADE80", Color(0xFF4ADE80)),
    TickerColorSwatch("Biru Es", "#E0F2FE", Color(0xFFE0F2FE)),
    TickerColorSwatch("Sian Terang", "#67E8F9", Color(0xFF67E8F9)),
    TickerColorSwatch("Oranye Lembut", "#FDBA74", Color(0xFFFDBA74)),
    TickerColorSwatch("Merah Muda", "#FECDD3", Color(0xFFFECDD3)),
    TickerColorSwatch("Hijau Tua", "#064E3B", Color(0xFF064E3B)),
    TickerColorSwatch("Hitam Pekat", "#0F172A", Color(0xFF0F172A))
)

val TICKER_ACCENT_SWATCHES = listOf(
    TickerColorSwatch("Emas Klasik", "#D4AF37", Color(0xFFD4AF37)),
    TickerColorSwatch("Amber Cerah", "#F59E0B", Color(0xFFF59E0B)),
    TickerColorSwatch("Kuning Emas", "#EAB308", Color(0xFFEAB308)),
    TickerColorSwatch("Zamrud", "#10B981", Color(0xFF10B981)),
    TickerColorSwatch("Hijau Tua", "#047857", Color(0xFF047857)),
    TickerColorSwatch("Merah Cerah", "#EF4444", Color(0xFFEF4444)),
    TickerColorSwatch("Mawar Tua", "#BE123C", Color(0xFFBE123C)),
    TickerColorSwatch("Biru Langit", "#38BDF8", Color(0xFF38BDF8)),
    TickerColorSwatch("Tembaga", "#B45309", Color(0xFFB45309)),
    TickerColorSwatch("Putih Mutiara", "#F8FAFC", Color(0xFFF8FAFC))
)

val RUNNING_TEXT_BADGE_PRESETS = listOf(
    "INFO MASJID",
    "PENGUMUMAN",
    "KAJIAN",
    "PENTING",
    "DKM"
)

val RUNNING_TEXT_SEPARATORS = listOf("✦", "•", "◆", "★", "|", "—")

val RUNNING_TEXT_QUICK_TEMPLATES = listOf(
    RunningTextTemplate(
        chipLabel = "Selamat Datang",
        content = "Selamat datang di masjid kami — Mari makmurkan rumah Allah dengan salat berjamaah."
    ),
    RunningTextTemplate(
        chipLabel = "Silent HP",
        content = "Mohon matikan atau aktifkan mode senyap (silent) pada ponsel selama berada di dalam masjid."
    ),
    RunningTextTemplate(
        chipLabel = "Rapatkan Shaf",
        content = "Luruskan dan rapatkan shaf sebelum takbiratul ihram demi kesempurnaan salat berjamaah."
    ),
    RunningTextTemplate(
        chipLabel = "Infaq Masjid",
        content = "Mari salurkan infaq dan sedekah terbaik untuk kemakmuran serta operasional masjid."
    ),
    RunningTextTemplate(
        chipLabel = "Kajian Rutin",
        content = "Kajian rutin ba'da Maghrib terbuka untuk umum. Mari ajak keluarga dan sahabat."
    ),
    RunningTextTemplate(
        chipLabel = "Sholat Jumat",
        content = "Jumat berkah — Harap datang lebih awal, simak khutbah dengan tenang, dan jaga kekhusyukan."
    ),
    RunningTextTemplate(
        chipLabel = "Kerja Bakti",
        content = "Undangan kerja bakti bersih-bersih masjid Ahad pagi pukul 06.30. Kehadiran jamaah sangat diharapkan."
    ),
    RunningTextTemplate(
        chipLabel = "Kebersihan",
        content = "Mari bersama menjaga kebersihan, ketertiban, dan keamanan lingkungan masjid."
    )
)

fun normalizeHexOrNull(raw: String): String? {
    val cleaned = raw.trim().removePrefix("#").uppercase()
    if (cleaned.length != 6) return null
    if (cleaned.any { it !in '0'..'9' && it !in 'A'..'F' }) return null
    return "#$cleaned"
}

fun parseHexColorOrNull(raw: String): Color? {
    val normalized = normalizeHexOrNull(raw) ?: return null
    val rgb = normalized.substring(1).toIntOrNull(16) ?: return null
    val r = (rgb shr 16) and 0xFF
    val g = (rgb shr 8) and 0xFF
    val b = rgb and 0xFF
    return Color(red = r / 255f, green = g / 255f, blue = b / 255f, alpha = 1f)
}

fun formatColorHex(color: Color): String {
    val r = (color.red * 255f + 0.5f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f + 0.5f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f + 0.5f).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(r, g, b)
}

fun relativeLuminance(color: Color): Double {
    fun linearize(channel: Float): Double {
        val c = channel.toDouble().coerceIn(0.0, 1.0)
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * linearize(color.red) +
        0.7152 * linearize(color.green) +
        0.0722 * linearize(color.blue)
}

fun calculateContrastRatio(foreground: Color, background: Color): Double {
    val l1 = relativeLuminance(foreground)
    val l2 = relativeLuminance(background)
    return (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
}

fun contrastRatingFor(ratio: Double): ContrastRating = when {
    ratio >= 4.5 -> ContrastRating.HIGH
    ratio >= 3.0 -> ContrastRating.MEDIUM
    else -> ContrastRating.LOW
}

fun bestReadableOnColor(background: Color): Color {
    val darkContrast = calculateContrastRatio(TICKER_INK_DARK, background)
    val lightContrast = calculateContrastRatio(TICKER_INK_LIGHT, background)
    return if (lightContrast >= darkContrast) TICKER_INK_LIGHT else TICKER_INK_DARK
}

fun suggestContrastingTextHex(background: Color): String {
    return if (relativeLuminance(background) < 0.32) "#FFFFFF" else "#0F172A"
}

fun resolveRunningTextColors(
    settings: MosqueSettings,
    palette: MasajidunPalette
): RunningTextResolvedColors {
    val customBg = parseHexColorOrNull(settings.runningTextBgHex)
    val customText = parseHexColorOrNull(settings.runningTextColorHex)
    val customBadge = parseHexColorOrNull(settings.runningTextBadgeHex)
    val customBorder = parseHexColorOrNull(settings.runningTextBorderHex)
    val isCustom = customBg != null || customText != null || customBadge != null || customBorder != null

    val bgStart = customBg ?: palette.tickerBackground
    val bgCenter = if (customBg != null) {
        if (relativeLuminance(customBg) < 0.28) {
            lerp(customBg, TICKER_INK_LIGHT, 0.09f)
        } else {
            lerp(customBg, TICKER_INK_DARK, 0.06f)
        }
    } else {
        palette.surfaceElevated.copy(alpha = 0.85f)
    }

    val badgeStart = customBadge ?: palette.goldAccent
    val badgeEnd = if (customBadge != null) {
        if (relativeLuminance(customBadge) < 0.35) {
            lerp(customBadge, TICKER_INK_LIGHT, 0.14f)
        } else {
            lerp(customBadge, TICKER_INK_DARK, 0.12f)
        }
    } else {
        palette.primary
    }
    val onBadge = if (customBadge != null) {
        bestReadableOnColor(customBadge)
    } else {
        palette.onPrimary
    }

    return RunningTextResolvedColors(
        backgroundStart = bgStart,
        backgroundCenter = bgCenter,
        text = customText ?: palette.tickerText,
        badgeStart = badgeStart,
        badgeEnd = badgeEnd,
        onBadge = onBadge,
        border = customBorder ?: palette.goldAccent.copy(alpha = 0.45f),
        isCustom = isCustom
    )
}

fun matchingPresetId(settings: MosqueSettings): String? {
    return RUNNING_TEXT_COLOR_PRESETS.firstOrNull { preset ->
        settings.runningTextBgHex.equals(preset.bgHex, ignoreCase = true) &&
            settings.runningTextColorHex.equals(preset.textHex, ignoreCase = true) &&
            settings.runningTextBadgeHex.equals(preset.badgeHex, ignoreCase = true) &&
            settings.runningTextBorderHex.equals(preset.borderHex, ignoreCase = true)
    }?.id
}
