package com.example

import com.example.data.local.AnnouncementEntity
import com.example.data.local.BackupErrorReason
import com.example.data.local.BackupParseResult
import com.example.data.local.MASAJIDUN_BACKUP_SCHEMA_V1
import com.example.data.local.MasajidunBackupSerializer
import com.example.data.local.RunningTextEntity
import com.example.data.model.AsrSchool
import com.example.data.model.CalculationMethod
import com.example.data.model.DisplayTheme
import com.example.data.model.IndonesiaTimezone
import com.example.data.model.LocationInputMode
import com.example.data.model.MosqueSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.charset.StandardCharsets
import java.time.Instant

class MasajidunBackupSerializerTest {

    @Test
    fun roundTripPreservesPrayerSettingsAnnouncementsAndTickersWithoutLocalUris() {
        val settings = MosqueSettings(
            mosqueName = "Masjid Al-Ikhlas",
            mosqueAddress = "Jl. Ahmad Yani No. 12",
            mosqueLocationLabel = "Surabaya, Jawa Timur",
            locationInputMode = LocationInputMode.COORDINATES,
            selectedCityName = "Surabaya",
            selectedCountryName = "Indonesia",
            latitude = -7.2575,
            longitude = 112.7521,
            timezone = IndonesiaTimezone.WIB,
            calculationMethod = CalculationMethod.MUIS,
            asrSchool = AsrSchool.HANAFI,
            autoSyncEnabled = false,
            autoSyncIntervalHours = 12,
            logoUri = "file:///data/user/0/com.aistudio.masajidun.kqzvrm/files/masajidun_media/logo.jpg",
            backgroundImageUri = "file:///data/user/0/secret/bg.jpg",
            theme = DisplayTheme.MIDNIGHT_BLUE,
            customAccentHex = "#D4AF37",
            azanDurationSeconds = 120,
            iqamahSubuhMinutes = 15,
            iqamahDzuhurMinutes = 11,
            iqamahAsharMinutes = 9,
            iqamahMaghribMinutes = 6,
            iqamahIsyaMinutes = 13,
            sholatDurationMinutes = 14,
            hijriAdjustmentDays = -1,
            ihtiyatSubuh = 2,
            ihtiyatDzuhur = -1,
            ihtiyatAshar = 3,
            ihtiyatMaghrib = 1,
            ihtiyatIsya = -2
        )
        val tickers = listOf(
            RunningTextEntity(id = 7, content = "Kedua", isEnabled = false, sortOrder = 2),
            RunningTextEntity(id = 3, content = "Pertama", isEnabled = true, sortOrder = 1)
        )
        val announcements = listOf(
            AnnouncementEntity(
                id = 9,
                title = "Kajian Fiqih",
                description = "Baris 1\nBaris 2",
                category = "KAJIAN",
                speakerOrOrganizer = "Ust. Hasan",
                scheduleText = "Rabu Ba'da Maghrib",
                isActive = true,
                createdAtMillis = 1_750_000_000_000L
            )
        )

        val json = MasajidunBackupSerializer.serialize(
            settings = settings,
            runningTexts = tickers,
            announcements = announcements,
            exportedAt = Instant.parse("2026-12-16T08:30:00Z")
        )

        assertTrue(json.contains(MASAJIDUN_BACKUP_SCHEMA_V1))
        assertFalse(json.contains("logoUri"))
        assertFalse(json.contains("backgroundImageUri"))
        assertFalse(json.contains("file://"))
        assertFalse(json.contains("secret"))
        assertFalse(json.contains("password"))

        val parsed = MasajidunBackupSerializer.parseFromJson(json)
        assertTrue(parsed is BackupParseResult.Success)
        val payload = (parsed as BackupParseResult.Success).payload
        val restored = payload.settings!!
        assertEquals("Masjid Al-Ikhlas", restored.mosqueName)
        assertEquals(LocationInputMode.COORDINATES, restored.locationInputMode)
        assertEquals(-7.2575, restored.latitude, 0.0001)
        assertEquals(112.7521, restored.longitude, 0.0001)
        assertEquals(CalculationMethod.MUIS, restored.calculationMethod)
        assertEquals(AsrSchool.HANAFI, restored.asrSchool)
        assertEquals(12, restored.autoSyncIntervalHours)
        assertEquals(15, restored.iqamahSubuhMinutes)
        assertEquals(-1, restored.hijriAdjustmentDays)
        assertEquals(2, restored.ihtiyatSubuh)
        assertEquals(-2, restored.ihtiyatIsya)
        assertEquals(DisplayTheme.MIDNIGHT_BLUE, restored.theme)
        assertEquals("", restored.logoUri)
        assertEquals("", restored.backgroundImageUri)

        assertEquals(listOf("Pertama", "Kedua"), payload.runningTexts!!.map { it.content })
        assertEquals(listOf(0, 0), payload.runningTexts!!.map { it.id })
        assertEquals(listOf(true, false), payload.runningTexts!!.map { it.isEnabled })

        assertEquals(1, payload.announcements!!.size)
        assertEquals(0, payload.announcements!![0].id)
        assertEquals("Kajian Fiqih", payload.announcements!![0].title)
        assertEquals("Baris 1\nBaris 2", payload.announcements!![0].description)
        assertEquals(1_750_000_000_000L, payload.announcements!![0].createdAtMillis)
    }

    @Test
    fun parseSanitizesUntrustedFieldsIgnoresUnknownCredentialsAndClampsRanges() {
        val webExportedJson = """
            {
              "schema": "masajidun_config_v1",
              "exportedAt": "2026-12-16T00:00:00Z",
              "settings": {
                "mosqueName": "  Masjid\u0000 Nurul\nHuda  ",
                "latitude": 999.0,
                "longitude": -500.0,
                "timezone": "UNKNOWN_TZ",
                "calculationMethod": "FAKE_METHOD",
                "autoSyncIntervalHours": 99,
                "iqamahSubuhMinutes": 0,
                "ihtiyatSubuh": 100,
                "ihtiyatIsya": -100,
                "hijriAdjustmentDays": 10,
                "patternOpacity": 5.0,
                "customBgTopHex": "not-a-color",
                "customAccentHex": "ffaa00",
                "logoUri": "file:///etc/passwd",
                "backgroundImageUri": "javascript:alert(1)",
                "adminPasswordHash": "hacked"
              },
              "runningTexts": [
                { "content": "   ", "isEnabled": true },
                { "content": "Info\u0007 Penting", "isEnabled": true, "sortOrder": 5 }
              ],
              "announcements": [
                { "title": "   ", "description": "skip" },
                { "title": "Agenda", "description": "A\r\nB", "category": "INVALID_CAT" }
              ]
            }
        """.trimIndent()

        val result = MasajidunBackupSerializer.parseFromJson(webExportedJson, nowMillis = 1_760_000_000_000L)
        assertTrue(result is BackupParseResult.Success)
        val payload = (result as BackupParseResult.Success).payload
        val s = payload.settings!!
        assertEquals("Masjid Nurul Huda", s.mosqueName)
        assertEquals(90.0, s.latitude, 0.0001)
        assertEquals(-180.0, s.longitude, 0.0001)
        assertEquals(IndonesiaTimezone.WIB, s.timezone)
        assertEquals(CalculationMethod.KEMENAG_RI, s.calculationMethod)
        assertEquals(24, s.autoSyncIntervalHours)
        assertEquals(1, s.iqamahSubuhMinutes)
        assertEquals(30, s.ihtiyatSubuh)
        assertEquals(-30, s.ihtiyatIsya)
        assertEquals(3, s.hijriAdjustmentDays)
        assertEquals(0.85f, s.patternOpacity, 0.0001f)
        assertEquals("", s.customBgTopHex)
        assertEquals("#FFAA00", s.customAccentHex)
        assertEquals("", s.logoUri)
        assertEquals("", s.backgroundImageUri)

        assertEquals(1, payload.runningTexts!!.size)
        assertEquals("Info Penting", payload.runningTexts!![0].content)
        assertEquals(1, payload.announcements!!.size)
        assertEquals("PENGUMUMAN", payload.announcements!![0].category)
        assertEquals("A\nB", payload.announcements!![0].description)
        assertEquals(1_760_000_000_000L, payload.announcements!![0].createdAtMillis)
    }

    @Test
    fun parseRejectsInvalidEmptyWrongSchemaAndOversizedInputs() {
        assertEquals(
            BackupParseResult.Error(BackupErrorReason.EMPTY_FILE),
            MasajidunBackupSerializer.parseFromJson("   ")
        )
        assertEquals(
            BackupParseResult.Error(BackupErrorReason.INVALID_JSON),
            MasajidunBackupSerializer.parseFromJson("{broken")
        )
        assertEquals(
            BackupParseResult.Error(BackupErrorReason.INVALID_JSON),
            MasajidunBackupSerializer.parseFromJson("""{"schema":"masajidun_config_v1","settings":{"latitude":"oops"}}""")
        )
        assertEquals(
            BackupParseResult.Error(BackupErrorReason.UNSUPPORTED_SCHEMA),
            MasajidunBackupSerializer.parseFromJson("""{"schema":"other_app_v1","settings":{}}""")
        )
        assertEquals(
            BackupParseResult.Error(BackupErrorReason.NO_RESTORABLE_DATA),
            MasajidunBackupSerializer.parseFromJson("""{"schema":"masajidun_config_v1"}""")
        )

        val stream = ByteArrayInputStream("12345678901".toByteArray(StandardCharsets.UTF_8))
        assertNull(MasajidunBackupSerializer.readBoundedBytes(stream, maxBytes = 10))
        val okStream = ByteArrayInputStream("1234567890".toByteArray(StandardCharsets.UTF_8))
        assertNotNull(MasajidunBackupSerializer.readBoundedBytes(okStream, maxBytes = 10))
    }

    @Test
    fun mergeSettingsRespectsSelectionAndPreservesLocalMediaUris() {
        val current = MosqueSettings(
            mosqueName = "Masjid Lama",
            selectedCityName = "Jakarta Pusat",
            iqamahSubuhMinutes = 10,
            theme = DisplayTheme.EMERALD_GOLD,
            logoUri = "file:///data/local/logo.jpg",
            backgroundImageUri = "file:///data/local/bg.jpg"
        )
        val restored = MosqueSettings(
            mosqueName = "Masjid Baru",
            selectedCityName = "Bandung",
            iqamahSubuhMinutes = 14,
            theme = DisplayTheme.WHITE_ELEGANT,
            logoUri = "",
            backgroundImageUri = ""
        )

        val prayerOnly = MasajidunBackupSerializer.mergeSettings(
            current = current,
            restored = restored,
            includePrayerSettings = true,
            includeMosqueAndTheme = false
        )
        assertEquals("Masjid Lama", prayerOnly.mosqueName)
        assertEquals(DisplayTheme.EMERALD_GOLD, prayerOnly.theme)
        assertEquals("Bandung", prayerOnly.selectedCityName)
        assertEquals(14, prayerOnly.iqamahSubuhMinutes)
        assertEquals("file:///data/local/logo.jpg", prayerOnly.logoUri)
        assertEquals("file:///data/local/bg.jpg", prayerOnly.backgroundImageUri)

        val themeOnly = MasajidunBackupSerializer.mergeSettings(
            current = current,
            restored = restored,
            includePrayerSettings = false,
            includeMosqueAndTheme = true
        )
        assertEquals("Masjid Baru", themeOnly.mosqueName)
        assertEquals(DisplayTheme.WHITE_ELEGANT, themeOnly.theme)
        assertEquals("Jakarta Pusat", themeOnly.selectedCityName)
        assertEquals(10, themeOnly.iqamahSubuhMinutes)
        assertEquals("file:///data/local/logo.jpg", themeOnly.logoUri)
    }

    @Test
    fun suggestedFileNameUsesIsoDate() {
        val name = MasajidunBackupSerializer.suggestedFileName(
            zoneId = "Asia/Jakarta",
            now = Instant.parse("2026-12-16T18:00:00Z") // 2026-12-17 01:00 WIB
        )
        assertEquals("masajidun-backup-2026-12-17.json", name)
    }
}
