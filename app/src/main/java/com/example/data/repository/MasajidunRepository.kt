package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.AnnouncementDao
import com.example.data.local.AnnouncementEntity
import com.example.data.local.BackupErrorReason
import com.example.data.local.BackupExportSummary
import com.example.data.local.BackupParseResult
import com.example.data.local.MasajidunBackupPayload
import com.example.data.local.MasajidunBackupSerializer
import com.example.data.local.MasajidunDatabase
import com.example.data.local.PrayerScheduleDao
import com.example.data.local.PrayerScheduleEntity
import com.example.data.local.RestoreOptions
import com.example.data.local.RunningTextDao
import com.example.data.local.RunningTextEntity
import com.example.data.local.SettingsDataStore
import com.example.data.model.AsrSchool
import com.example.data.model.CitySearchResult
import com.example.data.model.LocationInputMode
import com.example.data.model.MosqueSettings
import com.example.data.model.PrayerName
import com.example.data.model.PrayerTimeSlot
import com.example.data.model.VerifiedPrayerSchedule
import com.example.data.model.buildPrayerScheduleKey
import com.example.data.model.buildPrayerScheduleLocationSuffix
import com.example.data.model.inferIndonesiaTimezone
import com.example.data.model.isPrayerScheduleStale
import com.example.data.remote.AladhanApiService
import com.example.data.remote.AladhanDayData
import com.example.data.remote.GeocodingApiService
import com.example.data.remote.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class PrayerSyncOutcome(
    val schedule: VerifiedPrayerSchedule,
    val warningMessage: String? = null
)

class MasajidunRepository(
    private val context: Context,
    private val settingsDataStore: SettingsDataStore,
    private val database: MasajidunDatabase,
    private val apiService: AladhanApiService,
    private val geocodingApiService: GeocodingApiService,
    private val networkMonitor: NetworkMonitor
) {
    private val prayerDao: PrayerScheduleDao = database.prayerScheduleDao()
    private val runningTextDao: RunningTextDao = database.runningTextDao()
    private val announcementDao: AnnouncementDao = database.announcementDao()

    val settingsFlow: Flow<MosqueSettings> = settingsDataStore.settingsFlow
    val runningTextsFlow: Flow<List<RunningTextEntity>> = runningTextDao.observeAll()
    val announcementsFlow: Flow<List<AnnouncementEntity>> = announcementDao.observeAll()
    val isOnlineFlow: StateFlow<Boolean> = networkMonitor.isOnline

    suspend fun initializeDefaultsIfNeeded() {
        settingsDataStore.migrateLegacyUiDefaultsIfNeeded()
        settingsDataStore.ensureDefaultAdminPassword()
        if (runningTextDao.count() == 0) {
            runningTextDao.insertAll(
                listOf(
                    RunningTextEntity(
                        content = "Selamat datang di Masjid — Mari makmurkan rumah Allah dengan salat berjamaah.",
                        isEnabled = true,
                        sortOrder = 1
                    ),
                    RunningTextEntity(
                        content = "Harap matikan atau aktifkan mode senyap (silent) pada handphone saat berada di dalam masjid.",
                        isEnabled = true,
                        sortOrder = 2
                    ),
                    RunningTextEntity(
                        content = "Luruskan dan rapatkan shaf sebelum takbiratul ihram demi kesempurnaan salat berjamaah.",
                        isEnabled = true,
                        sortOrder = 3
                    ),
                    RunningTextEntity(
                        content = "Mari bersedekah dan berinfaq untuk pembangunan serta operasional pendidikan masjid.",
                        isEnabled = true,
                        sortOrder = 4
                    ),
                    RunningTextEntity(
                        content = "Kajian Rutin Ba'da Maghrib setiap Selasa & Kamis bersama para asatidz.",
                        isEnabled = true,
                        sortOrder = 5
                    )
                )
            )
        }
        if (announcementDao.count() == 0) {
            announcementDao.insertAll(
                listOf(
                    AnnouncementEntity(
                        title = "Kajian Tafsir Al-Qur'an & Adab Penuntut Ilmu",
                        description = "Terbuka untuk jamaah ikhwan dan akhwat. Disediakan kitab panduan dan hidangan hangat.",
                        category = "KAJIAN",
                        speakerOrOrganizer = "Ust. H. Ahmad Fauzan, Lc., M.A.",
                        scheduleText = "Setiap Selasa, Ba'da Maghrib s.d. Isya"
                    ),
                    AnnouncementEntity(
                        title = "Program Infaq Pembangunan & Sarana Pendidikan TPA",
                        description = "Salurkan infaq terbaik Anda melalui kotak amal masjid atau rekening DKM untuk kenyamanan jamaah.",
                        category = "INFAQ",
                        speakerOrOrganizer = "Pengurus DKM Masjid",
                        scheduleText = "Dibuka Setiap Hari"
                    ),
                    AnnouncementEntity(
                        title = "Kajian Subuh Akhir Pekan: Fiqih Ibadah Harian",
                        description = "Pembahasan tuntas seputar thaharah dan tata cara salat sesuai sunnah Nabi.",
                        category = "KAJIAN",
                        speakerOrOrganizer = "Ust. Muhammad Ridwan, M.Pd.I.",
                        scheduleText = "Ahad Pagi, Ba'da Subuh s.d. Syuruq"
                    )
                )
            )
        }
    }

    suspend fun updateSettings(transform: (MosqueSettings) -> MosqueSettings) {
        settingsDataStore.updateSettings(transform)
    }

    suspend fun verifyAdminPassword(password: String): Boolean {
        return settingsDataStore.verifyAdminPassword(password)
    }

    suspend fun updateAdminPassword(newPassword: String) {
        settingsDataStore.setAdminPassword(newPassword)
    }

    suspend fun addRunningText(content: String) {
        if (content.isNotBlank()) {
            val nextOrder = runningTextDao.maxSortOrder() + 1
            runningTextDao.insert(
                RunningTextEntity(
                    content = content.trim(),
                    isEnabled = true,
                    sortOrder = nextOrder
                )
            )
        }
    }

    suspend fun setAllRunningTextsEnabled(enabled: Boolean) {
        runningTextDao.setAllEnabled(enabled)
    }

    suspend fun updateRunningText(item: RunningTextEntity) {
        runningTextDao.update(item)
    }

    suspend fun deleteRunningText(id: Int) {
        runningTextDao.deleteById(id)
    }

    suspend fun swapRunningTextOrder(first: RunningTextEntity, second: RunningTextEntity) {
        val firstOrder = first.sortOrder
        val secondOrder = second.sortOrder
        if (firstOrder == secondOrder) {
            runningTextDao.update(first.copy(sortOrder = second.id))
            runningTextDao.update(second.copy(sortOrder = first.id))
        } else {
            runningTextDao.update(first.copy(sortOrder = secondOrder))
            runningTextDao.update(second.copy(sortOrder = firstOrder))
        }
    }

    suspend fun addAnnouncement(item: AnnouncementEntity) {
        announcementDao.insert(item)
    }

    suspend fun updateAnnouncement(item: AnnouncementEntity) {
        announcementDao.update(item)
    }

    suspend fun deleteAnnouncement(id: Int) {
        announcementDao.deleteById(id)
    }

    suspend fun exportBackupToUri(uri: Uri): Result<BackupExportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val settings = settingsDataStore.settingsFlow.first()
            val tickers = runningTextDao.observeAll().first()
            val announcements = announcementDao.observeAll().first()
            val json = MasajidunBackupSerializer.serialize(
                settings = settings,
                runningTexts = tickers,
                announcements = announcements
            )
            val bytes = json.toByteArray(StandardCharsets.UTF_8)
            val stream = runCatching { context.contentResolver.openOutputStream(uri, "wt") }.getOrNull()
                ?: context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Tidak dapat membuka file tujuan.")
            stream.use { out ->
                out.write(bytes)
                out.flush()
            }
            BackupExportSummary(
                mosqueName = settings.mosqueName,
                announcementCount = announcements.size,
                runningTextCount = tickers.size,
                byteSize = bytes.size
            )
        }
    }

    suspend fun readBackupFromUri(uri: Uri): BackupParseResult = withContext(Dispatchers.IO) {
        try {
            val stream = context.contentResolver.openInputStream(uri)
                ?: return@withContext BackupParseResult.Error(BackupErrorReason.READ_FAILED)
            val bytes = stream.use { input ->
                MasajidunBackupSerializer.readBoundedBytes(input)
            } ?: return@withContext BackupParseResult.Error(BackupErrorReason.FILE_TOO_LARGE)
            MasajidunBackupSerializer.parseFromBytes(bytes)
        } catch (_: SecurityException) {
            BackupParseResult.Error(BackupErrorReason.READ_FAILED)
        } catch (_: IOException) {
            BackupParseResult.Error(BackupErrorReason.READ_FAILED)
        } catch (_: Exception) {
            BackupParseResult.Error(BackupErrorReason.READ_FAILED)
        }
    }

    suspend fun restoreBackup(
        payload: MasajidunBackupPayload,
        options: RestoreOptions
    ): Result<MosqueSettings?> = withContext(Dispatchers.IO) {
        runCatching {
            val replaceAnnouncements = options.includeAnnouncements && payload.announcements != null
            val replaceTickers = options.includeRunningTexts && payload.runningTexts != null
            if (replaceAnnouncements || replaceTickers) {
                database.withTransaction {
                    if (replaceAnnouncements) {
                        announcementDao.deleteAll()
                        val items = payload.announcements.orEmpty()
                        if (items.isNotEmpty()) announcementDao.insertAll(items)
                    }
                    if (replaceTickers) {
                        runningTextDao.deleteAll()
                        val items = payload.runningTexts.orEmpty()
                        if (items.isNotEmpty()) runningTextDao.insertAll(items)
                    }
                }
            }
            val restoreSettings = payload.settings != null &&
                (options.includePrayerSettings || options.includeMosqueAndTheme)
            if (restoreSettings) {
                var saved: MosqueSettings? = null
                settingsDataStore.updateSettings { current ->
                    MasajidunBackupSerializer.mergeSettings(
                        current = current,
                        restored = payload.settings!!,
                        includePrayerSettings = options.includePrayerSettings,
                        includeMosqueAndTheme = options.includeMosqueAndTheme
                    ).also { saved = it }
                }
                saved
            } else {
                null
            }
        }
    }

    fun buildScheduleKey(dateIso: String, settings: MosqueSettings): String {
        return buildPrayerScheduleKey(dateIso, settings)
    }

    suspend fun searchCitiesOnline(query: String): Result<List<CitySearchResult>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return@withContext Result.success(emptyList())
        if (!networkMonitor.isOnline.value) {
            return@withContext Result.failure(IllegalStateException("Offline"))
        }
        runCatching {
            val response = geocodingApiService.searchCities(name = trimmed, count = 12, language = "id")
            val raw = response.results.orEmpty()
            raw.sortedByDescending { place ->
                when (place.countryCode?.uppercase()) {
                    "ID" -> 2
                    "MY", "SG", "BN", "SA" -> 1
                    else -> 0
                }
            }.map { place ->
                CitySearchResult(
                    id = "om:${place.id}",
                    name = place.name.trim(),
                    region = place.admin1.orEmpty().trim(),
                    country = place.country.orEmpty().trim().ifBlank { "Indonesia" },
                    latitude = place.latitude,
                    longitude = place.longitude,
                    timezone = inferIndonesiaTimezone(place.timezone, place.longitude),
                    isFromOnlineSearch = true
                )
            }
        }
    }

    suspend fun getCachedTodaySchedule(settings: MosqueSettings): VerifiedPrayerSchedule? =
        withContext(Dispatchers.IO) {
            val zone = runCatching { ZoneId.of(settings.timezone.zoneId) }
                .getOrDefault(ZoneId.of("Asia/Jakarta"))
            val todayIso = LocalDate.now(zone).format(DateTimeFormatter.ISO_LOCAL_DATE)
            val suffix = buildPrayerScheduleLocationSuffix(settings)
            val cached = prayerDao.getSchedule("$todayIso|$suffix") ?: return@withContext null
            val cachedDays = prayerDao.countForLocationSuffix(suffix, todayIso).coerceAtLeast(1)
            cached.toVerifiedModel(settings, isFromCache = true, cachedDaysAhead = cachedDays)
        }

    suspend fun getOrSyncTodayPrayerSchedule(
        settings: MosqueSettings,
        forceNetworkRefresh: Boolean = false
    ): Result<PrayerSyncOutcome> = withContext(Dispatchers.IO) {
        val zone = runCatching { ZoneId.of(settings.timezone.zoneId) }
            .getOrDefault(ZoneId.of("Asia/Jakarta"))
        val today = LocalDate.now(zone)
        val todayIso = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val locationSuffix = buildPrayerScheduleLocationSuffix(settings)
        val key = "$todayIso|$locationSuffix"
        val nowMillis = System.currentTimeMillis()

        val cached = prayerDao.getSchedule(key)
        val cachedDays = if (cached != null) {
            prayerDao.countForLocationSuffix(locationSuffix, todayIso).coerceAtLeast(1)
        } else {
            0
        }
        val shouldRefreshStale = cached != null &&
            settings.autoSyncEnabled &&
            networkMonitor.isOnline.value &&
            isPrayerScheduleStale(cached.syncedAtMillis, nowMillis, settings.autoSyncIntervalHours)

        if (cached != null && !forceNetworkRefresh && !shouldRefreshStale) {
            return@withContext Result.success(
                PrayerSyncOutcome(
                    schedule = cached.toVerifiedModel(settings, isFromCache = true, cachedDaysAhead = cachedDays)
                )
            )
        }

        if (!networkMonitor.isOnline.value) {
            return@withContext if (cached != null) {
                val warning = if (forceNetworkRefresh) {
                    "Koneksi terputus. Menampilkan jadwal terverifikasi dari cache lokal."
                } else {
                    null
                }
                Result.success(
                    PrayerSyncOutcome(
                        schedule = cached.toVerifiedModel(settings, isFromCache = true, cachedDaysAhead = cachedDays),
                        warningMessage = warning
                    )
                )
            } else {
                Result.failure(
                    IllegalStateException(
                        "Tidak ada koneksi internet dan jadwal untuk ${settings.mosqueLocationLabel} belum tersimpan di cache."
                    )
                )
            }
        }

        return@withContext runCatching {
            val monthDays = fetchMonthlyDays(today.year, today.monthValue, settings)
            val entities = monthDays.map { it.toEntity(settings, nowMillis) }
            prayerDao.upsertAll(entities)

            // Prefetch next month near month-end so 24/7 displays transition smoothly offline
            if (today.dayOfMonth >= today.lengthOfMonth() - 2) {
                val nextMonth = today.plusMonths(1)
                runCatching {
                    val nextEntities = fetchMonthlyDays(nextMonth.year, nextMonth.monthValue, settings)
                        .map { it.toEntity(settings, nowMillis) }
                    prayerDao.upsertAll(nextEntities)
                }
            }

            // Keep cache tidy by dropping entries older than 45 days
            val cutoffIso = today.minusDays(45).format(DateTimeFormatter.ISO_LOCAL_DATE)
            runCatching { prayerDao.deleteOlderThan(cutoffIso) }

            val todayEntity = entities.firstOrNull { it.gregorianDateIso == todayIso }
                ?: run {
                    val ddMmYyyy = today.format(DateTimeFormatter.ofPattern("dd-MM-yyyy"))
                    val single = fetchSingleDay(ddMmYyyy, settings)
                    single.toEntity(settings, nowMillis).also {
                        prayerDao.upsertAll(listOf(it))
                    }
                }
            validateScheduleTimes(todayEntity)

            val updatedCachedDays = prayerDao.countForLocationSuffix(locationSuffix, todayIso).coerceAtLeast(1)
            PrayerSyncOutcome(
                schedule = todayEntity.toVerifiedModel(
                    settings = settings,
                    isFromCache = false,
                    cachedDaysAhead = updatedCachedDays
                )
            )
        }.recoverCatching { throwable ->
            if (throwable is kotlinx.coroutines.CancellationException) throw throwable
            val friendly = friendlySyncError(throwable, settings)
            if (cached != null) {
                PrayerSyncOutcome(
                    schedule = cached.toVerifiedModel(settings, isFromCache = true, cachedDaysAhead = cachedDays),
                    warningMessage = "$friendly Menampilkan jadwal dari cache lokal."
                )
            } else {
                throw IllegalStateException(friendly, throwable)
            }
        }
    }

    private suspend fun fetchMonthlyDays(
        year: Int,
        month: Int,
        settings: MosqueSettings
    ): List<AladhanDayData> {
        val useCity = settings.locationInputMode == LocationInputMode.CITY &&
            settings.useCityEndpoint &&
            settings.selectedCityName.isNotBlank()
        val response = if (useCity) {
            apiService.getMonthlyCalendarByCity(
                year = year,
                month = month,
                city = settings.selectedCityName.trim(),
                country = settings.selectedCountryName.trim().ifBlank { "Indonesia" },
                method = settings.calculationMethod.apiId,
                school = settings.asrSchool.apiId,
                timezone = settings.timezone.zoneId,
                adjustment = settings.hijriAdjustmentDays
            )
        } else {
            apiService.getMonthlyCalendar(
                year = year,
                month = month,
                latitude = settings.latitude,
                longitude = settings.longitude,
                method = settings.calculationMethod.apiId,
                school = settings.asrSchool.apiId,
                timezone = settings.timezone.zoneId,
                adjustment = settings.hijriAdjustmentDays
            )
        }
        if (response.code != 200 || response.data.isEmpty()) {
            throw IllegalStateException("Respons API tidak valid (${response.status}).")
        }
        return response.data
    }

    private suspend fun fetchSingleDay(
        ddMmYyyy: String,
        settings: MosqueSettings
    ): AladhanDayData {
        val useCity = settings.locationInputMode == LocationInputMode.CITY &&
            settings.useCityEndpoint &&
            settings.selectedCityName.isNotBlank()
        val response = if (useCity) {
            apiService.getTimingsByCityForDate(
                ddMmYyyy = ddMmYyyy,
                city = settings.selectedCityName.trim(),
                country = settings.selectedCountryName.trim().ifBlank { "Indonesia" },
                method = settings.calculationMethod.apiId,
                school = settings.asrSchool.apiId,
                timezone = settings.timezone.zoneId,
                adjustment = settings.hijriAdjustmentDays
            )
        } else {
            apiService.getTimingsForDate(
                ddMmYyyy = ddMmYyyy,
                latitude = settings.latitude,
                longitude = settings.longitude,
                method = settings.calculationMethod.apiId,
                school = settings.asrSchool.apiId,
                timezone = settings.timezone.zoneId,
                adjustment = settings.hijriAdjustmentDays
            )
        }
        if (response.code != 200) {
            throw IllegalStateException("Respons API tidak valid (${response.status}).")
        }
        return response.data
    }

    private fun validateScheduleTimes(entity: PrayerScheduleEntity) {
        val times = listOf(entity.subuh, entity.dzuhur, entity.ashar, entity.maghrib, entity.isya)
        val allValid = times.all { raw -> runCatching { LocalTime.parse(raw) }.isSuccess }
        if (!allValid) {
            throw IllegalStateException("Format waktu salat dari server tidak valid.")
        }
    }

    private fun friendlySyncError(throwable: Throwable, settings: MosqueSettings): String {
        return when {
            throwable is IOException -> "Gagal terhubung ke server Aladhan API. Periksa koneksi internet."
            throwable is retrofit2.HttpException && throwable.code() == 400 ->
                if (settings.useCityEndpoint) {
                    "Kota \"${settings.selectedCityName}\" tidak ditemukan di server Aladhan API."
                } else {
                    "Parameter koordinat atau metode perhitungan ditolak server."
                }
            throwable is retrofit2.HttpException ->
                "Server Aladhan API bermasalah (HTTP ${throwable.code()})."
            else -> throwable.message ?: "Gagal menyinkronkan jadwal salat."
        }
    }

    suspend fun persistPickedImageToInternalStorage(uri: Uri, prefix: String): String =
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "masajidun_media").apply { mkdirs() }
            val dest = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            Uri.fromFile(dest).toString()
        }

    private fun AladhanDayData.toEntity(settings: MosqueSettings, nowMillis: Long): PrayerScheduleEntity {
        val parts = date.gregorian.date.split("-")
        val isoDate = if (parts.size == 3) "${parts[2]}-${parts[1]}-${parts[0]}" else date.gregorian.date
        val key = buildScheduleKey(isoDate, settings)
        val sourceText = when {
            settings.locationInputMode == LocationInputMode.CITY && settings.selectedCityName.isNotBlank() ->
                "Aladhan API • ${settings.selectedCityName}"
            else -> "Aladhan API • Koordinat"
        }
        val schoolShort = if (settings.asrSchool == AsrSchool.HANAFI) "Hanafi" else "Syafi'i"
        return PrayerScheduleEntity(
            scheduleKey = key,
            gregorianDateIso = isoDate,
            hijriDay = date.hijri.day,
            hijriMonthEn = translateHijriMonthToIndonesian(date.hijri.month.number, date.hijri.month.en),
            hijriMonthAr = date.hijri.month.ar,
            hijriYear = date.hijri.year,
            subuh = cleanTime(timings.fajr),
            terbit = cleanTime(timings.sunrise),
            dzuhur = cleanTime(timings.dhuhr),
            ashar = cleanTime(timings.asr),
            maghrib = cleanTime(timings.maghrib),
            isya = cleanTime(timings.isha),
            sourceLabel = sourceText,
            methodLabel = "${settings.calculationMethod.shortLabel} • $schoolShort",
            syncedAtMillis = nowMillis
        )
    }

    private fun PrayerScheduleEntity.toVerifiedModel(
        settings: MosqueSettings,
        isFromCache: Boolean,
        cachedDaysAhead: Int
    ): VerifiedPrayerSchedule {
        val slots = listOf(
            createSlot(PrayerName.SUBUH, subuh, settings.ihtiyatSubuh),
            createSlot(PrayerName.DZUHUR, dzuhur, settings.ihtiyatDzuhur),
            createSlot(PrayerName.ASHAR, ashar, settings.ihtiyatAshar),
            createSlot(PrayerName.MAGHRIB, maghrib, settings.ihtiyatMaghrib),
            createSlot(PrayerName.ISYA, isya, settings.ihtiyatIsya)
        )
        return VerifiedPrayerSchedule(
            gregorianDateIso = gregorianDateIso,
            hijriDay = hijriDay,
            hijriMonthEn = hijriMonthEn,
            hijriMonthAr = hijriMonthAr,
            hijriYear = hijriYear,
            terbitTime = terbit,
            slots = slots,
            sourceLabel = sourceLabel,
            methodLabel = methodLabel,
            isFromCache = isFromCache,
            syncedAtMillis = syncedAtMillis,
            cachedDaysAhead = cachedDaysAhead
        )
    }

    private fun createSlot(prayer: PrayerName, rawTime: String, ihtiyatMinutes: Int): PrayerTimeSlot {
        val parsed = runCatching { LocalTime.parse(rawTime) }.getOrDefault(LocalTime.MIDNIGHT)
        val adjusted = parsed.plusMinutes(ihtiyatMinutes.toLong())
        return PrayerTimeSlot(
            prayer = prayer,
            time24 = adjusted.format(DateTimeFormatter.ofPattern("HH:mm")),
            hour = adjusted.hour,
            minute = adjusted.minute
        )
    }

    private fun cleanTime(raw: String): String {
        return raw.substringBefore(" ").trim().take(5)
    }

    private fun translateHijriMonthToIndonesian(monthNumber: Int, fallback: String): String {
        return when (monthNumber) {
            1 -> "Muharram"
            2 -> "Safar"
            3 -> "Rabiul Awal"
            4 -> "Rabiul Akhir"
            5 -> "Jumadil Awal"
            6 -> "Jumadil Akhir"
            7 -> "Rajab"
            8 -> "Sya'ban"
            9 -> "Ramadhan"
            10 -> "Syawal"
            11 -> "Dzulqa'dah"
            12 -> "Dzulhijjah"
            else -> fallback
        }
    }
}
