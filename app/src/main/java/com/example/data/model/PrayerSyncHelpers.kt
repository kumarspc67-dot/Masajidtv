package com.example.data.model

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

const val MIN_LATITUDE = -90.0
const val MAX_LATITUDE = 90.0
const val MIN_LONGITUDE = -180.0
const val MAX_LONGITUDE = 180.0
const val AUTO_SYNC_RETRY_BACKOFF_MILLIS = 5 * 60 * 1000L
val AUTO_SYNC_INTERVAL_OPTIONS_HOURS = listOf(1, 6, 12, 24)

data class ParsedCoordinates(
    val latitude: Double,
    val longitude: Double
)

fun parseCoordinateValue(raw: String): Double? {
    return raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
}

fun isValidLatitude(value: Double): Boolean = value.isFinite() && value in MIN_LATITUDE..MAX_LATITUDE

fun isValidLongitude(value: Double): Boolean = value.isFinite() && value in MIN_LONGITUDE..MAX_LONGITUDE

fun parseCoordinates(latRaw: String, lngRaw: String): ParsedCoordinates? {
    val lat = parseCoordinateValue(latRaw) ?: return null
    val lng = parseCoordinateValue(lngRaw) ?: return null
    if (!isValidLatitude(lat) || !isValidLongitude(lng)) return null
    return ParsedCoordinates(latitude = lat, longitude = lng)
}

fun tryParseLatLngPair(raw: String): ParsedCoordinates? {
    val cleaned = raw.trim().removePrefix("(").removeSuffix(")")
    val parts = cleaned.split(",")
    if (parts.size != 2) return null
    return parseCoordinates(parts[0], parts[1])
}

fun formatCoordinate(value: Double, decimals: Int = 4): String {
    return String.format(Locale.US, "%.${decimals}f", value)
}

fun inferIndonesiaTimezone(timezoneId: String?, longitude: Double): IndonesiaTimezone {
    return when (timezoneId?.trim()) {
        "Asia/Jakarta", "Asia/Pontianak" -> IndonesiaTimezone.WIB
        "Asia/Makassar", "Asia/Ujung_Pandang" -> IndonesiaTimezone.WITA
        "Asia/Jayapura" -> IndonesiaTimezone.WIT
        else -> when {
            longitude < 114.2 -> IndonesiaTimezone.WIB
            longitude < 125.5 -> IndonesiaTimezone.WITA
            else -> IndonesiaTimezone.WIT
        }
    }
}

private fun sanitizeKeyToken(raw: String): String {
    return raw.trim()
        .lowercase(Locale.ROOT)
        .replace('|', ' ')
        .replace('%', ' ')
        .replace('_', ' ')
        .replace(Regex("\\s+"), " ")
}

fun buildPrayerScheduleLocationSuffix(settings: MosqueSettings): String {
    val base = if (
        settings.locationInputMode == LocationInputMode.CITY &&
        settings.useCityEndpoint &&
        settings.selectedCityName.isNotBlank()
    ) {
        val city = sanitizeKeyToken(settings.selectedCityName)
        val country = sanitizeKeyToken(settings.selectedCountryName.ifBlank { "Indonesia" })
        "city|$city|$country"
    } else {
        val lat = formatCoordinate(settings.latitude, decimals = 4)
        val lng = formatCoordinate(settings.longitude, decimals = 4)
        "coord|$lat|$lng"
    }
    return "$base|${settings.calculationMethod.apiId}|${settings.asrSchool.apiId}|${settings.timezone.zoneId}|${settings.hijriAdjustmentDays}"
}

fun buildPrayerScheduleKey(dateIso: String, settings: MosqueSettings): String {
    return "$dateIso|${buildPrayerScheduleLocationSuffix(settings)}"
}

fun isPrayerScheduleStale(
    syncedAtMillis: Long,
    nowMillis: Long,
    intervalHours: Int
): Boolean {
    if (syncedAtMillis <= 0L) return true
    val safeHours = intervalHours.coerceIn(1, 24)
    val intervalMillis = safeHours * 60L * 60L * 1000L
    return (nowMillis - syncedAtMillis) >= intervalMillis
}

fun computeNextAutoSyncMillis(syncedAtMillis: Long, intervalHours: Int): Long {
    val safeHours = intervalHours.coerceIn(1, 24)
    return syncedAtMillis + safeHours * 60L * 60L * 1000L
}

fun formatSyncTimestamp(epochMillis: Long, zoneId: String): String {
    if (epochMillis <= 0L) return "-"
    val zone = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneId.of("Asia/Jakarta"))
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale("id", "ID"))
    return Instant.ofEpochMilli(epochMillis).atZone(zone).format(formatter)
}

fun formatShortTime(epochMillis: Long, zoneId: String): String {
    if (epochMillis <= 0L) return "-"
    val zone = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneId.of("Asia/Jakarta"))
    val formatter = DateTimeFormatter.ofPattern("HH:mm", Locale("id", "ID"))
    return Instant.ofEpochMilli(epochMillis).atZone(zone).format(formatter)
}

fun haversineDistanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return 2 * earthRadiusKm * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

fun findNearestCityPreset(
    latitude: Double,
    longitude: Double,
    maxDistanceKm: Double = 60.0
): IndonesianCityPreset? {
    val best = INDONESIAN_CITY_PRESETS.minByOrNull { preset ->
        haversineDistanceKm(latitude, longitude, preset.latitude, preset.longitude)
    } ?: return null
    val dist = haversineDistanceKm(latitude, longitude, best.latitude, best.longitude)
    return if (dist <= maxDistanceKm) best else null
}

fun IndonesianCityPreset.toCitySearchResult(): CitySearchResult = CitySearchResult(
    id = "preset:${name.lowercase(Locale.ROOT)}:${province.lowercase(Locale.ROOT)}",
    name = name,
    region = province,
    country = "Indonesia",
    latitude = latitude,
    longitude = longitude,
    timezone = timezone,
    isFromOnlineSearch = false
)

fun filterCuratedCities(
    query: String,
    timezoneFilter: IndonesiaTimezone? = null
): List<CitySearchResult> {
    val q = query.trim().lowercase(Locale.ROOT)
    return INDONESIAN_CITY_PRESETS
        .asSequence()
        .filter { timezoneFilter == null || it.timezone == timezoneFilter }
        .filter { preset ->
            q.isEmpty() ||
                preset.name.lowercase(Locale.ROOT).contains(q) ||
                preset.province.lowercase(Locale.ROOT).contains(q)
        }
        .sortedByDescending { preset ->
            when {
                q.isEmpty() -> 0
                preset.name.equals(q, ignoreCase = true) -> 3
                preset.name.lowercase(Locale.ROOT).startsWith(q) -> 2
                else -> 1
            }
        }
        .map { it.toCitySearchResult() }
        .toList()
}

fun mergeCitySearchResults(
    curated: List<CitySearchResult>,
    online: List<CitySearchResult>,
    limit: Int = 18
): List<CitySearchResult> {
    val merged = mutableListOf<CitySearchResult>()
    fun isDuplicate(candidate: CitySearchResult): Boolean {
        return merged.any { existing ->
            existing.name.equals(candidate.name, ignoreCase = true) &&
                haversineDistanceKm(
                    existing.latitude,
                    existing.longitude,
                    candidate.latitude,
                    candidate.longitude
                ) < 15.0
        }
    }
    for (item in curated) {
        if (!isDuplicate(item)) merged.add(item)
    }
    for (item in online) {
        if (!isDuplicate(item)) merged.add(item)
    }
    return merged.take(limit)
}
