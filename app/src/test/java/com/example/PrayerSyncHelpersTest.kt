package com.example

import com.example.data.model.AsrSchool
import com.example.data.model.CalculationMethod
import com.example.data.model.CitySearchResult
import com.example.data.model.INDONESIAN_CITY_PRESETS
import com.example.data.model.IndonesiaTimezone
import com.example.data.model.LocationInputMode
import com.example.data.model.MosqueSettings
import com.example.data.model.buildPrayerScheduleKey
import com.example.data.model.buildPrayerScheduleLocationSuffix
import com.example.data.model.computeNextAutoSyncMillis
import com.example.data.model.filterCuratedCities
import com.example.data.model.findNearestCityPreset
import com.example.data.model.formatCoordinate
import com.example.data.model.inferIndonesiaTimezone
import com.example.data.model.isPrayerScheduleStale
import com.example.data.model.mergeCitySearchResults
import com.example.data.model.parseCoordinates
import com.example.data.model.tryParseLatLngPair
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class PrayerSyncHelpersTest {

    @Test
    fun parseCoordinates_acceptsDotAndCommaAndRejectsOutOfRange() {
        val valid = parseCoordinates(" -6.1865 ", "106.8341")
        assertNotNull(valid)
        assertEquals(-6.1865, valid!!.latitude, 1e-6)
        assertEquals(106.8341, valid.longitude, 1e-6)

        val commaDecimal = parseCoordinates("-6,9175", "107,6191")
        assertNotNull(commaDecimal)
        assertEquals(-6.9175, commaDecimal!!.latitude, 1e-6)
        assertEquals(107.6191, commaDecimal.longitude, 1e-6)

        assertNull(parseCoordinates("90.1", "106.8"))
        assertNull(parseCoordinates("-90.1", "106.8"))
        assertNull(parseCoordinates("-6.2", "180.5"))
        assertNull(parseCoordinates("-6.2", "-180.1"))
        assertNull(parseCoordinates("abc", "106.8"))
        assertNull(parseCoordinates("NaN", "106.8"))
        assertNull(parseCoordinates("", ""))
    }

    @Test
    fun tryParseLatLngPair_parsesGoogleMapsFormat() {
        val plain = tryParseLatLngPair("-6.1754, 106.8272")
        assertNotNull(plain)
        assertEquals(-6.1754, plain!!.latitude, 1e-6)
        assertEquals(106.8272, plain.longitude, 1e-6)

        val parens = tryParseLatLngPair("(-7.7956, 110.3695)")
        assertNotNull(parens)
        assertEquals(-7.7956, parens!!.latitude, 1e-6)
        assertEquals(110.3695, parens.longitude, 1e-6)

        assertNull(tryParseLatLngPair("-6.1754"))
        assertNull(tryParseLatLngPair("-6.1754, 106.8272, 15"))
        assertNull(tryParseLatLngPair("99.0, 106.8272"))
    }

    @Test
    fun formatCoordinate_alwaysUsesDotUnderCommaLocale() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("id-ID"))
            assertEquals("-6.1865", formatCoordinate(-6.186512))
            assertEquals("106.8341", formatCoordinate(106.8341))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun inferIndonesiaTimezone_usesIanaIdsAndLongitudeBands() {
        assertEquals(IndonesiaTimezone.WIB, inferIndonesiaTimezone("Asia/Jakarta", 120.0))
        assertEquals(IndonesiaTimezone.WIB, inferIndonesiaTimezone("Asia/Pontianak", 120.0))
        assertEquals(IndonesiaTimezone.WITA, inferIndonesiaTimezone("Asia/Makassar", 106.0))
        assertEquals(IndonesiaTimezone.WITA, inferIndonesiaTimezone("Asia/Ujung_Pandang", 106.0))
        assertEquals(IndonesiaTimezone.WIT, inferIndonesiaTimezone("Asia/Jayapura", 106.0))

        assertEquals(IndonesiaTimezone.WIB, inferIndonesiaTimezone(null, 106.8341))
        assertEquals(IndonesiaTimezone.WITA, inferIndonesiaTimezone("Unknown/Zone", 119.4327))
        assertEquals(IndonesiaTimezone.WIT, inferIndonesiaTimezone("", 140.7181))
    }

    @Test
    fun buildPrayerScheduleKey_distinguishesModeSchoolAndSanitizesCityTokens() {
        val base = MosqueSettings(
            locationInputMode = LocationInputMode.COORDINATES,
            useCityEndpoint = false,
            latitude = -6.1865,
            longitude = 106.8341,
            calculationMethod = CalculationMethod.KEMENAG_RI,
            asrSchool = AsrSchool.STANDARD,
            timezone = IndonesiaTimezone.WIB,
            hijriAdjustmentDays = 0,
            ihtiyatSubuh = 2
        )
        val differentIhtiyat = base.copy(ihtiyatSubuh = 5, ihtiyatMaghrib = 4)
        assertEquals(
            buildPrayerScheduleLocationSuffix(base),
            buildPrayerScheduleLocationSuffix(differentIhtiyat)
        )

        val hanafi = base.copy(asrSchool = AsrSchool.HANAFI)
        assertNotEquals(
            buildPrayerScheduleKey("2026-12-16", base),
            buildPrayerScheduleKey("2026-12-16", hanafi)
        )

        val cityMode = base.copy(
            locationInputMode = LocationInputMode.CITY,
            useCityEndpoint = true,
            selectedCityName = "  Garut|Kota%Barat_1 ",
            selectedCountryName = "Indonesia"
        )
        val citySuffix = buildPrayerScheduleLocationSuffix(cityMode)
        assertTrue(citySuffix.startsWith("city|garut kota barat 1|indonesia|"))
        assertFalse(citySuffix.contains("%"))
        assertFalse(citySuffix.contains("_"))
        assertEquals(
            "2026-12-16|$citySuffix",
            buildPrayerScheduleKey("2026-12-16", cityMode)
        )
    }

    @Test
    fun stalenessAndNextAutoSync_clampIntervalAndCheckBoundaries() {
        val hour = 60L * 60L * 1000L
        val synced = 1_700_000_000_000L

        assertTrue(isPrayerScheduleStale(0L, synced, 6))
        assertFalse(isPrayerScheduleStale(synced, synced + 6 * hour - 1L, 6))
        assertTrue(isPrayerScheduleStale(synced, synced + 6 * hour, 6))

        // Interval coerced to [1, 24]
        assertEquals(synced + 1 * hour, computeNextAutoSyncMillis(synced, 0))
        assertEquals(synced + 24 * hour, computeNextAutoSyncMillis(synced, 99))
    }

    @Test
    fun findNearestCityPreset_matchesNearbyAndRejectsFarAway() {
        val nearBandung = findNearestCityPreset(-6.9200, 107.6100)
        assertNotNull(nearBandung)
        assertEquals("Bandung", nearBandung!!.name)

        assertNull(findNearestCityPreset(35.6762, 139.6503)) // Tokyo
        assertTrue(INDONESIAN_CITY_PRESETS.size >= 40)
    }

    @Test
    fun filterCuratedCities_ranksExactPrefixAndRespectsTimezone() {
        val witaOnly = filterCuratedCities("", IndonesiaTimezone.WITA)
        assertTrue(witaOnly.isNotEmpty())
        assertTrue(witaOnly.all { it.timezone == IndonesiaTimezone.WITA })

        val bandungMatches = filterCuratedCities("bandung")
        assertTrue(bandungMatches.isNotEmpty())
        assertEquals("Bandung", bandungMatches.first().name)
    }

    @Test
    fun mergeCitySearchResults_deduplicatesNearbySameNamePreferringCurated() {
        val curated = listOf(
            CitySearchResult(
                id = "preset:bandung",
                name = "Bandung",
                region = "Jawa Barat",
                country = "Indonesia",
                latitude = -6.9175,
                longitude = 107.6191,
                timezone = IndonesiaTimezone.WIB,
                isFromOnlineSearch = false
            )
        )
        val online = listOf(
            CitySearchResult(
                id = "geo:1",
                name = "bandung",
                region = "West Java",
                country = "Indonesia",
                latitude = -6.9222,
                longitude = 107.6069,
                timezone = IndonesiaTimezone.WIB,
                isFromOnlineSearch = true
            ),
            CitySearchResult(
                id = "geo:2",
                name = "Bandung",
                region = "Jawa Timur",
                country = "Indonesia",
                latitude = -8.1700,
                longitude = 111.7900,
                timezone = IndonesiaTimezone.WIB,
                isFromOnlineSearch = true
            )
        )

        val merged = mergeCitySearchResults(curated, online)
        assertEquals(2, merged.size)
        assertFalse(merged[0].isFromOnlineSearch)
        assertEquals("geo:2", merged[1].id)
    }
}
