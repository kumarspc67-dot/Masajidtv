package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.AnnouncementEntity
import com.example.data.local.BackupExportSummary
import com.example.data.local.BackupParseResult
import com.example.data.local.MasajidunBackupPayload
import com.example.data.local.RestoreOptions
import com.example.data.local.RunningTextEntity
import com.example.data.model.AUTO_SYNC_RETRY_BACKOFF_MILLIS
import com.example.data.model.AlertToneType
import com.example.data.model.AsrSchool
import com.example.data.model.CalculationMethod
import com.example.data.model.CitySearchResult
import com.example.data.model.DisplayMode
import com.example.data.model.IndonesiaTimezone
import com.example.data.model.LocationInputMode
import com.example.data.model.MosqueSettings
import com.example.data.model.PrayerName
import com.example.data.model.PrayerTimeSlot
import com.example.data.model.VerifiedPrayerSchedule
import com.example.data.model.buildPrayerScheduleLocationSuffix
import com.example.data.model.isPrayerScheduleStale
import com.example.data.repository.MasajidunRepository
import com.example.ui.audio.PrayerAlertEvent
import com.example.ui.audio.PrayerAlertEventType
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class MasajidunUiState(
    val settings: MosqueSettings = MosqueSettings(),
    val currentTime: ZonedDateTime = ZonedDateTime.now(ZoneId.of("Asia/Jakarta")),
    val formattedClockHhMm: String = "00:00",
    val formattedSeconds: String = "00",
    val formattedDayName: String = "Senin",
    val formattedGregorianDate: String = "",
    val formattedHijriDate: String = "Sinkronisasi Kalender Hijriah...",
    val formattedHijriArabic: String = "",
    val prayerSchedule: VerifiedPrayerSchedule? = null,
    val prayerSlots: List<PrayerTimeSlot> = emptyList(),
    val nextPrayerName: PrayerName? = null,
    val nextPrayerCountdown: String = "--:--:--",
    val secondsUntilNextPrayer: Long? = null,
    val isSyncingPrayer: Boolean = false,
    val prayerSyncError: String? = null,
    val lastSyncedLocationSuffix: String? = null,
    val citySearchResults: List<CitySearchResult> = emptyList(),
    val isSearchingCities: Boolean = false,
    val citySearchError: String? = null,
    val isOnline: Boolean = true,
    val effectiveMode: DisplayMode = DisplayMode.NORMAL,
    val manualModeOverride: DisplayMode? = null,
    val activePrayerEvent: PrayerName = PrayerName.DZUHUR,
    val azanRemainingSeconds: Int = 0,
    val azanTotalSeconds: Int = 90,
    val iqamahRemainingSeconds: Int = 0,
    val iqamahTotalSeconds: Int = 600,
    val isIqamahBannerActive: Boolean = false,
    val sholatRemainingSeconds: Int = 0,
    val isPreAzanWarning: Boolean = false,
    val isVisualAlertBlinking: Boolean = false,
    val isUrgentBlink: Boolean = false,
    val isSimulationRunning: Boolean = false,
    val isAlertMuted: Boolean = false,
    val runningTexts: List<RunningTextEntity> = emptyList(),
    val announcements: List<AnnouncementEntity> = emptyList(),
    val isAdminAuthenticated: Boolean = false,
    val isFullscreen: Boolean = false,
    val insightTick: Int = 0,
    val statusMessage: String? = null
)

class MasajidunViewModel(
    private val repository: MasajidunRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MasajidunUiState())
    val uiState: StateFlow<MasajidunUiState> = _uiState.asStateFlow()

    private val _alertEvents = MutableSharedFlow<PrayerAlertEvent>(extraBufferCapacity = 16)
    val alertEvents: SharedFlow<PrayerAlertEvent> = _alertEvents.asSharedFlow()

    private val indonesiaLocale = Locale("id", "ID")
    private var simulationState: AlertSimulationState? = null
    private var manualTimerState: ManualTimerState? = null
    private var autoAzanSkip: AutoAzanSkip? = null
    private var nextRunId: Long = 1L
    private var nextEventId: Long = 1L
    private var lastModeEventKey: String? = null
    private var lastTickEventKey: String? = null
    private var lastEventDateIso: String? = null
    private var syncJob: Job? = null
    private var citySearchJob: Job? = null
    private var lastSyncFailureMillis: Long = 0L
    private var lastPeriodicCheckMinuteKey: String? = null
    private var hasLoadedSettings: Boolean = false

    init {
        viewModelScope.launch {
            repository.initializeDefaultsIfNeeded()
        }
        observeSettings()
        observeLists()
        observeConnectivity()
        startRealtimeClockLoop()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            var lastSyncSuffix: String? = null
            var lastIhtiyatKey: List<Int>? = null
            var lastAutoSyncEnabled: Boolean? = null
            repository.settingsFlow.collect { settings ->
                hasLoadedSettings = true
                val wasFirstFullscreen = _uiState.value.settings.fullscreenByDefault != settings.fullscreenByDefault
                _uiState.update { state ->
                    state.copy(
                        settings = settings,
                        isFullscreen = if (wasFirstFullscreen) settings.fullscreenByDefault else state.isFullscreen
                    )
                }
                recalculateClockAndPrayers(isClockTick = false)

                val syncSuffix = buildPrayerScheduleLocationSuffix(settings)
                val ihtiyatKey = listOf(
                    settings.ihtiyatSubuh,
                    settings.ihtiyatDzuhur,
                    settings.ihtiyatAshar,
                    settings.ihtiyatMaghrib,
                    settings.ihtiyatIsya
                )
                val autoSyncJustEnabled = lastAutoSyncEnabled == false && settings.autoSyncEnabled
                lastAutoSyncEnabled = settings.autoSyncEnabled

                when {
                    syncSuffix != lastSyncSuffix -> {
                        lastSyncSuffix = syncSuffix
                        lastIhtiyatKey = ihtiyatKey
                        lastSyncFailureMillis = 0L
                        syncPrayerTimes(forceRefresh = false, settingsOverride = settings)
                    }
                    ihtiyatKey != lastIhtiyatKey -> {
                        lastIhtiyatKey = ihtiyatKey
                        reapplyIhtiyatFromCache(settings)
                    }
                    autoSyncJustEnabled -> {
                        val currentSchedule = _uiState.value.prayerSchedule
                        val stale = currentSchedule == null || isPrayerScheduleStale(
                            syncedAtMillis = currentSchedule.syncedAtMillis,
                            nowMillis = System.currentTimeMillis(),
                            intervalHours = settings.autoSyncIntervalHours
                        )
                        if (stale && _uiState.value.isOnline) {
                            lastSyncFailureMillis = 0L
                            syncPrayerTimes(forceRefresh = true, settingsOverride = settings)
                        }
                    }
                }
            }
        }
    }

    private fun observeLists() {
        viewModelScope.launch {
            repository.runningTextsFlow.collect { texts ->
                _uiState.update { it.copy(runningTexts = texts) }
            }
        }
        viewModelScope.launch {
            repository.announcementsFlow.collect { items ->
                _uiState.update { it.copy(announcements = items) }
            }
        }
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            repository.isOnlineFlow.collect { online ->
                val prev = _uiState.value
                val wasOffline = !prev.isOnline
                _uiState.update { it.copy(isOnline = online) }
                if (hasLoadedSettings && online && (prev.prayerSchedule == null || (wasOffline && prev.settings.autoSyncEnabled))) {
                    lastSyncFailureMillis = 0L
                    syncPrayerTimes(forceRefresh = false, settingsOverride = prev.settings)
                }
            }
        }
    }

    private fun startRealtimeClockLoop() {
        viewModelScope.launch {
            recalculateClockAndPrayers(isClockTick = false)
            while (true) {
                val delayMs = (1000L - (System.currentTimeMillis() % 1000L)).coerceIn(80L, 1000L)
                delay(delayMs)
                recalculateClockAndPrayers(isClockTick = true)
            }
        }
    }

    private fun recalculateClockAndPrayers(
        isClockTick: Boolean,
        isUserTriggered: Boolean = false
    ) {
        val currentState = _uiState.value
        val settings = currentState.settings
        val zone = runCatching { ZoneId.of(settings.timezone.zoneId) }
            .getOrDefault(ZoneId.of("Asia/Jakarta"))
        val now = ZonedDateTime.now(zone)
        val nowSec = now.withNano(0)

        val dayName = formatIndonesianDay(nowSec.dayOfWeek)
        val gregorian = nowSec.format(DateTimeFormatter.ofPattern("d MMMM yyyy", indonesiaLocale))
        val hhMm = nowSec.format(DateTimeFormatter.ofPattern("HH:mm"))
        val sec = nowSec.format(DateTimeFormatter.ofPattern("ss"))

        val schedule = currentState.prayerSchedule
        val hijriText = when {
            settings.manualHijriOverride.isNotBlank() -> settings.manualHijriOverride
            schedule != null -> "${schedule.hijriDay} ${schedule.hijriMonthEn} ${schedule.hijriYear} H"
            else -> "Menunggu sinkronisasi Hijriah"
        }
        val hijriArabic = if (schedule != null && settings.manualHijriOverride.isBlank()) {
            "${schedule.hijriDay} ${schedule.hijriMonthAr} ${schedule.hijriYear} هـ"
        } else ""

        val todayIso = nowSec.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
        if (lastEventDateIso != null && lastEventDateIso != todayIso) {
            lastModeEventKey = null
            lastTickEventKey = null
            autoAzanSkip = null
        }
        lastEventDateIso = todayIso

        val nowMillis = System.currentTimeMillis()
        val canAutoRetry = (nowMillis - lastSyncFailureMillis) >= AUTO_SYNC_RETRY_BACKOFF_MILLIS
        if (schedule != null && schedule.gregorianDateIso != todayIso && !currentState.isSyncingPrayer && canAutoRetry) {
            syncPrayerTimes(forceRefresh = false, settingsOverride = settings)
        } else if (isClockTick && settings.autoSyncEnabled && currentState.isOnline && !currentState.isSyncingPrayer && canAutoRetry) {
            val minuteKey = "$todayIso|$hhMm"
            if (minuteKey != lastPeriodicCheckMinuteKey) {
                lastPeriodicCheckMinuteKey = minuteKey
                if (schedule == null) {
                    syncPrayerTimes(forceRefresh = false, settingsOverride = settings)
                } else if (isPrayerScheduleStale(schedule.syncedAtMillis, nowMillis, settings.autoSyncIntervalHours)) {
                    syncPrayerTimes(forceRefresh = true, settingsOverride = settings)
                }
            }
        }

        val computedSlots = computeSlotsStatus(schedule, nowSec)
        val nextSlot = computedSlots.firstOrNull { it.isNext }
        val countdown = PrayerCountdownEvaluator.computeCountdownToNext(computedSlots, nowSec)

        val eval = PrayerCountdownEvaluator.evaluate(
            settings = settings,
            nowSec = nowSec,
            slots = computedSlots,
            simulation = simulationState,
            manual = manualTimerState,
            autoAzanSkip = autoAzanSkip,
            isClockTick = isClockTick
        )
        simulationState = eval.updatedSimulation
        manualTimerState = eval.updatedManual
        if (eval.clearAutoAzanSkip) {
            autoAzanSkip = null
        }

        val returnedToNormal = currentState.effectiveMode != DisplayMode.NORMAL &&
            eval.mode == DisplayMode.NORMAL
        val effectiveMuted = if (returnedToNormal) false else currentState.isAlertMuted

        val warningSec = settings.iqamahWarningSeconds.coerceIn(3, 60)
        val secondsUntilNext = countdown.secondsRemaining
        val isPreAzanWarning = eval.mode == DisplayMode.NORMAL &&
            settings.autoPrayerModeEnabled &&
            settings.preAzanAlertEnabled &&
            secondsUntilNext != null &&
            secondsUntilNext in 1L..PRE_AZAN_WARNING_SEC
        val isInIqamahWarning = eval.mode == DisplayMode.IQAMAH &&
            !eval.isIqamahBannerActive &&
            eval.iqamahRemainingSec in 1..warningSec
        val isUrgentBlink = settings.alertBlinkEnabled && (
            eval.mode == DisplayMode.AZAN ||
                isInIqamahWarning ||
                (eval.mode == DisplayMode.IQAMAH && eval.isIqamahBannerActive)
            )
        val isVisualAlertBlinking = settings.alertBlinkEnabled && (isUrgentBlink || isPreAzanWarning)

        val soundAllowed = settings.alertSoundEnabled && !effectiveMuted
        dispatchAlertEvents(
            eval = eval,
            todayIso = todayIso,
            nextPrayer = nextSlot?.prayer,
            secondsUntilNext = secondsUntilNext,
            isPreAzanWarning = isPreAzanWarning,
            isInIqamahWarning = isInIqamahWarning,
            iqamahFinalBeepEnabled = settings.iqamahFinalBeepEnabled,
            toneType = settings.alertToneType,
            soundAllowed = soundAllowed,
            isClockTick = isClockTick,
            isUserTriggered = isUserTriggered
        )

        val newInsightTick = if (nowSec.second % 15 == 0) {
            nowSec.minute * 4 + nowSec.second / 15
        } else {
            currentState.insightTick
        }

        _uiState.update {
            it.copy(
                currentTime = nowSec,
                formattedClockHhMm = hhMm,
                formattedSeconds = sec,
                formattedDayName = dayName,
                formattedGregorianDate = gregorian,
                formattedHijriDate = hijriText,
                formattedHijriArabic = hijriArabic,
                prayerSlots = computedSlots,
                nextPrayerName = nextSlot?.prayer,
                nextPrayerCountdown = countdown.formatted,
                secondsUntilNextPrayer = secondsUntilNext,
                effectiveMode = eval.mode,
                manualModeOverride = eval.updatedManual?.mode,
                activePrayerEvent = eval.activePrayer,
                azanRemainingSeconds = eval.azanRemainingSec,
                azanTotalSeconds = eval.azanTotalSec,
                iqamahRemainingSeconds = eval.iqamahRemainingSec,
                iqamahTotalSeconds = eval.iqamahTotalSec,
                isIqamahBannerActive = eval.isIqamahBannerActive,
                sholatRemainingSeconds = eval.sholatRemainingSec,
                isPreAzanWarning = isPreAzanWarning,
                isVisualAlertBlinking = isVisualAlertBlinking,
                isUrgentBlink = isUrgentBlink,
                isSimulationRunning = eval.isSimulationRunning,
                isAlertMuted = effectiveMuted,
                insightTick = newInsightTick
            )
        }
    }

    private fun dispatchAlertEvents(
        eval: ModeEvalOutput,
        todayIso: String,
        nextPrayer: PrayerName?,
        secondsUntilNext: Long?,
        isPreAzanWarning: Boolean,
        isInIqamahWarning: Boolean,
        iqamahFinalBeepEnabled: Boolean,
        toneType: AlertToneType,
        soundAllowed: Boolean,
        isClockTick: Boolean,
        isUserTriggered: Boolean
    ) {
        var modeEventFired = false
        val modeKey = eval.modeEventKey
        if (modeKey != null && modeKey != lastModeEventKey) {
            lastModeEventKey = modeKey
            val eventType = eval.modeEventType
            val suppressStaleAuto = eval.isAutoMode && !isUserTriggered && eval.phaseElapsedSec > 2L
            if (eventType != null && soundAllowed && !suppressStaleAuto) {
                emitAlert(eventType, toneType, eval.activePrayer)
                modeEventFired = true
            }
        } else if (modeKey == null) {
            lastModeEventKey = null
        }

        if (modeEventFired || !soundAllowed || !isClockTick) return

        if (isInIqamahWarning && iqamahFinalBeepEnabled) {
            val tickKey = "${eval.eventScopeKey}:iq_tick:${eval.iqamahRemainingSec}"
            if (tickKey != lastTickEventKey) {
                lastTickEventKey = tickKey
                emitAlert(PrayerAlertEventType.IQAMAH_COUNTDOWN_TICK, toneType, eval.activePrayer)
            }
            return
        }

        if (isPreAzanWarning && nextPrayer != null && secondsUntilNext in 1L..PRE_AZAN_BEEP_SEC) {
            val tickKey = "pre:$todayIso:${nextPrayer.name}:$secondsUntilNext"
            if (tickKey != lastTickEventKey) {
                lastTickEventKey = tickKey
                emitAlert(PrayerAlertEventType.PRE_AZAN_TICK, toneType, nextPrayer)
            }
        }
    }

    private fun emitAlert(type: PrayerAlertEventType, toneType: AlertToneType, prayer: PrayerName) {
        _alertEvents.tryEmit(
            PrayerAlertEvent(
                type = type,
                toneType = toneType,
                prayer = prayer,
                id = nextEventId++
            )
        )
    }



    private fun computeSlotsStatus(
        schedule: VerifiedPrayerSchedule?,
        now: ZonedDateTime
    ): List<PrayerTimeSlot> {
        if (schedule == null) return emptyList()
        val nowMinutes = now.hour * 60 + now.minute
        val rawSlots = schedule.slots
        val nextIdx = rawSlots.indexOfFirst { (it.hour * 60 + it.minute) > nowMinutes }
        val effectiveNextIdx = if (nextIdx == -1) 0 else nextIdx
        val currentActiveIdx = when {
            nextIdx == -1 -> rawSlots.lastIndex
            nextIdx == 0 -> rawSlots.lastIndex
            else -> nextIdx - 1
        }
        return rawSlots.mapIndexed { index, slot ->
            slot.copy(
                isNext = index == effectiveNextIdx,
                isCurrentActive = index == currentActiveIdx
            )
        }
    }



    private fun reapplyIhtiyatFromCache(settings: MosqueSettings) {
        val targetSuffix = buildPrayerScheduleLocationSuffix(settings)
        viewModelScope.launch {
            val cached = repository.getCachedTodaySchedule(settings) ?: return@launch
            if (buildPrayerScheduleLocationSuffix(_uiState.value.settings) != targetSuffix) return@launch
            val preserveLiveFlag = _uiState.value.prayerSchedule?.isFromCache == false
            _uiState.update {
                it.copy(
                    prayerSchedule = cached.copy(isFromCache = !preserveLiveFlag),
                    lastSyncedLocationSuffix = targetSuffix
                )
            }
            recalculateClockAndPrayers(isClockTick = false)
        }
    }

    fun syncPrayerTimes(
        forceRefresh: Boolean = true,
        settingsOverride: MosqueSettings? = null
    ) {
        val targetSettings = settingsOverride ?: _uiState.value.settings
        val targetSuffix = buildPrayerScheduleLocationSuffix(targetSettings)
        if (forceRefresh) {
            lastSyncFailureMillis = 0L
        }
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            _uiState.update { it.copy(isSyncingPrayer = true, prayerSyncError = null) }
            val result = repository.getOrSyncTodayPrayerSchedule(
                settings = targetSettings,
                forceNetworkRefresh = forceRefresh
            )
            if (buildPrayerScheduleLocationSuffix(_uiState.value.settings) != targetSuffix) {
                return@launch
            }
            result.onSuccess { outcome ->
                lastSyncFailureMillis = if (outcome.warningMessage != null) System.currentTimeMillis() else 0L
                _uiState.update {
                    it.copy(
                        prayerSchedule = outcome.schedule,
                        lastSyncedLocationSuffix = targetSuffix,
                        isSyncingPrayer = false,
                        prayerSyncError = outcome.warningMessage
                    )
                }
                recalculateClockAndPrayers(isClockTick = false)
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) throw err
                lastSyncFailureMillis = System.currentTimeMillis()
                _uiState.update { state ->
                    val staleDifferentLocation = state.lastSyncedLocationSuffix != null &&
                        state.lastSyncedLocationSuffix != targetSuffix
                    state.copy(
                        prayerSchedule = if (staleDifferentLocation) null else state.prayerSchedule,
                        prayerSlots = if (staleDifferentLocation) emptyList() else state.prayerSlots,
                        isSyncingPrayer = false,
                        prayerSyncError = err.message ?: "Gagal menyinkronkan jadwal salat."
                    )
                }
            }
        }
    }

    fun searchCities(query: String) {
        citySearchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            _uiState.update {
                it.copy(citySearchResults = emptyList(), isSearchingCities = false, citySearchError = null)
            }
            return
        }
        if (!_uiState.value.isOnline) {
            _uiState.update {
                it.copy(citySearchResults = emptyList(), isSearchingCities = false, citySearchError = null)
            }
            return
        }
        citySearchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearchingCities = true, citySearchError = null) }
            delay(380L)
            repository.searchCitiesOnline(trimmed)
                .onSuccess { results ->
                    _uiState.update {
                        it.copy(citySearchResults = results, isSearchingCities = false, citySearchError = null)
                    }
                }
                .onFailure { err ->
                    if (err is kotlinx.coroutines.CancellationException) throw err
                    _uiState.update {
                        it.copy(
                            isSearchingCities = false,
                            citySearchError = "Pencarian kota online sedang tidak tersedia. Menampilkan daftar kota lokal."
                        )
                    }
                }
        }
    }

    fun clearCitySearch() {
        citySearchJob?.cancel()
        _uiState.update {
            it.copy(citySearchResults = emptyList(), isSearchingCities = false, citySearchError = null)
        }
    }

    fun selectCity(city: CitySearchResult) {
        updateSettings { current ->
            current.copy(
                locationInputMode = LocationInputMode.CITY,
                selectedCityName = city.name,
                selectedCountryName = city.country.ifBlank { "Indonesia" },
                useCityEndpoint = false,
                mosqueLocationLabel = city.displayLabel,
                latitude = city.latitude,
                longitude = city.longitude,
                timezone = city.timezone
            )
        }
    }

    fun selectFreeformCity(cityName: String, countryName: String, timezone: IndonesiaTimezone) {
        val cleanCity = cityName.trim()
        val cleanCountry = countryName.trim().ifBlank { "Indonesia" }
        if (cleanCity.isEmpty()) return
        updateSettings { current ->
            current.copy(
                locationInputMode = LocationInputMode.CITY,
                selectedCityName = cleanCity,
                selectedCountryName = cleanCountry,
                useCityEndpoint = true,
                mosqueLocationLabel = "$cleanCity, $cleanCountry",
                timezone = timezone
            )
        }
    }

    fun saveCoordinateLocation(
        latitude: Double,
        longitude: Double,
        locationLabel: String,
        timezone: IndonesiaTimezone,
        calculationMethod: CalculationMethod,
        asrSchool: AsrSchool,
        ihtiyatSubuh: Int,
        ihtiyatDzuhur: Int,
        ihtiyatAshar: Int,
        ihtiyatMaghrib: Int,
        ihtiyatIsya: Int,
        forceSyncNow: Boolean = true
    ) {
        val prevSettings = _uiState.value.settings
        val updated = prevSettings.copy(
            locationInputMode = LocationInputMode.COORDINATES,
            useCityEndpoint = false,
            latitude = latitude,
            longitude = longitude,
            mosqueLocationLabel = locationLabel.trim().ifBlank { prevSettings.mosqueLocationLabel },
            timezone = timezone,
            calculationMethod = calculationMethod,
            asrSchool = asrSchool,
            ihtiyatSubuh = ihtiyatSubuh,
            ihtiyatDzuhur = ihtiyatDzuhur,
            ihtiyatAshar = ihtiyatAshar,
            ihtiyatMaghrib = ihtiyatMaghrib,
            ihtiyatIsya = ihtiyatIsya
        )
        viewModelScope.launch {
            repository.updateSettings { updated }
            if (forceSyncNow && buildPrayerScheduleLocationSuffix(prevSettings) == buildPrayerScheduleLocationSuffix(updated)) {
                syncPrayerTimes(forceRefresh = true, settingsOverride = updated)
            }
        }
    }

    fun selectDisplayMode(mode: DisplayMode?, prayerForTest: PrayerName? = null) {
        val settings = _uiState.value.settings
        val targetPrayer = prayerForTest ?: _uiState.value.nextPrayerName ?: PrayerName.DZUHUR
        simulationState = null
        autoAzanSkip = null
        lastTickEventKey = null

        val currentState = _uiState.value
        val isAutoNonNormal = currentState.manualModeOverride == null &&
            !currentState.isSimulationRunning &&
            currentState.effectiveMode != DisplayMode.NORMAL
        val effectiveOverride = when {
            mode == null -> null
            mode == DisplayMode.NORMAL && settings.autoPrayerModeEnabled && !isAutoNonNormal -> null
            else -> mode
        }
        manualTimerState = effectiveOverride?.let { selected ->
            val azanTot = if (selected == DisplayMode.AZAN) {
                settings.azanDurationSeconds.coerceAtLeast(15)
            } else {
                settings.azanDurationSeconds.coerceAtLeast(1)
            }
            val iqTot = (settings.iqamahMinutesFor(targetPrayer) * 60).coerceAtLeast(60)
            ManualTimerState(
                mode = selected,
                runId = nextRunId++,
                activePrayer = targetPrayer,
                azanRemainingSec = azanTot,
                azanTotalSec = azanTot,
                iqamahRemainingSec = iqTot,
                iqamahTotalSec = iqTot,
                isIqamahBannerActive = false,
                bannerRemainingSec = 0,
                sholatRemainingSec = (settings.sholatDurationMinutes * 60).coerceAtLeast(60)
            )
        }
        _uiState.update { it.copy(isAlertMuted = false) }
        recalculateClockAndPrayers(isClockTick = false, isUserTriggered = effectiveOverride != null)
    }

    fun startAzanIqamahSimulation(prayer: PrayerName? = null) {
        val targetPrayer = prayer ?: _uiState.value.nextPrayerName ?: PrayerName.DZUHUR
        manualTimerState = null
        autoAzanSkip = null
        lastTickEventKey = null
        simulationState = AlertSimulationState(
            runId = nextRunId++,
            prayer = targetPrayer
        )
        _uiState.update { it.copy(isAlertMuted = false) }
        recalculateClockAndPrayers(isClockTick = false, isUserTriggered = true)
    }

    fun stopSimulationAndReturnAuto() {
        simulationState = null
        manualTimerState = null
        autoAzanSkip = null
        lastTickEventKey = null
        _uiState.update { it.copy(isAlertMuted = false) }
        recalculateClockAndPrayers(isClockTick = false, isUserTriggered = false)
    }

    fun skipAzanToIqamah() {
        val current = _uiState.value
        if (current.effectiveMode != DisplayMode.AZAN) return
        val sim = simulationState
        if (sim != null) {
            simulationState = sim.copy(elapsedSec = sim.azanSec)
            lastTickEventKey = null
            recalculateClockAndPrayers(isClockTick = false, isUserTriggered = true)
            return
        }
        val manual = manualTimerState
        if (manual != null) {
            val iqTot = (current.settings.iqamahMinutesFor(manual.activePrayer) * 60).coerceAtLeast(60)
            manualTimerState = manual.copy(
                mode = DisplayMode.IQAMAH,
                runId = nextRunId++,
                azanRemainingSec = 0,
                iqamahRemainingSec = iqTot,
                iqamahTotalSec = iqTot,
                isIqamahBannerActive = false,
                bannerRemainingSec = 0
            )
            lastTickEventKey = null
            recalculateClockAndPrayers(isClockTick = false, isUserTriggered = true)
            return
        }
        val nowSec = current.currentTime.withNano(0)
        val todayIso = nowSec.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
        autoAzanSkip = AutoAzanSkip(
            slotKey = "$todayIso|${current.activePrayerEvent.name}",
            iqamahStartEpochSec = nowSec.toEpochSecond()
        )
        lastTickEventKey = null
        recalculateClockAndPrayers(isClockTick = false, isUserTriggered = true)
    }

    fun toggleMuteAlert() {
        _uiState.update { it.copy(isAlertMuted = !it.isAlertMuted) }
    }

    fun playTestAlertTone(toneType: AlertToneType) {
        val prayer = _uiState.value.nextPrayerName ?: PrayerName.DZUHUR
        emitAlert(PrayerAlertEventType.TEST_TONE, toneType, prayer)
    }

    fun toggleFullscreen() {
        _uiState.update { it.copy(isFullscreen = !it.isFullscreen) }
    }

    fun setFullscreen(enabled: Boolean) {
        _uiState.update { it.copy(isFullscreen = enabled) }
    }

    fun launchFullscreenMode(mode: DisplayMode?) {
        selectDisplayMode(mode)
        setFullscreen(true)
    }

    fun cycleDisplayMode(delta: Int) {
        val next = com.example.ui.components.nextDisplayMode(_uiState.value.effectiveMode, delta)
        selectDisplayMode(next)
    }

    fun authenticateAdmin(password: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.verifyAdminPassword(password)
            _uiState.update { it.copy(isAdminAuthenticated = ok) }
            onResult(ok)
        }
    }

    fun logoutAdmin() {
        _uiState.update { it.copy(isAdminAuthenticated = false) }
    }

    fun changeAdminPassword(newPassword: String, onComplete: () -> Unit) {
        if (newPassword.length < 4) return
        viewModelScope.launch {
            repository.updateAdminPassword(newPassword)
            showToastMessage("Password admin berhasil diperbarui")
            onComplete()
        }
    }

    fun updateSettings(transform: (MosqueSettings) -> MosqueSettings) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }

    fun savePickedLogoUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.persistPickedImageToInternalStorage(uri, "mosque_logo")
            repository.updateSettings { it.copy(logoUri = savedPath) }
            showToastMessage("Logo masjid diperbarui")
        }
    }

    fun savePickedBackgroundUri(uri: Uri) {
        viewModelScope.launch {
            val savedPath = repository.persistPickedImageToInternalStorage(uri, "mosque_bg")
            repository.updateSettings { it.copy(backgroundImageUri = savedPath) }
            showToastMessage("Gambar background diperbarui")
        }
    }

    fun addRunningText(content: String) {
        viewModelScope.launch { repository.addRunningText(content) }
    }

    fun toggleRunningText(item: RunningTextEntity) {
        viewModelScope.launch { repository.updateRunningText(item.copy(isEnabled = !item.isEnabled)) }
    }

    fun updateRunningTextContent(item: RunningTextEntity, newContent: String) {
        viewModelScope.launch { repository.updateRunningText(item.copy(content = newContent)) }
    }

    fun deleteRunningText(id: Int) {
        viewModelScope.launch { repository.deleteRunningText(id) }
    }

    fun moveRunningText(index: Int, moveUp: Boolean) {
        val list = _uiState.value.runningTexts
        val targetIndex = if (moveUp) index - 1 else index + 1
        if (index !in list.indices || targetIndex !in list.indices) return
        viewModelScope.launch {
            repository.swapRunningTextOrder(list[index], list[targetIndex])
        }
    }

    fun setAllRunningTextsEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAllRunningTextsEnabled(enabled) }
    }

    fun resetRunningTextStyle() {
        val defaults = MosqueSettings()
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(
                    runningTextSpeed = defaults.runningTextSpeed,
                    runningTextEnabled = defaults.runningTextEnabled,
                    runningTextBgHex = defaults.runningTextBgHex,
                    runningTextColorHex = defaults.runningTextColorHex,
                    runningTextBadgeHex = defaults.runningTextBadgeHex,
                    runningTextBorderHex = defaults.runningTextBorderHex,
                    runningTextBadgeLabel = defaults.runningTextBadgeLabel,
                    runningTextSeparator = defaults.runningTextSeparator,
                    runningTextFontSizeSp = defaults.runningTextFontSizeSp,
                    runningTextBold = defaults.runningTextBold
                )
            }
        }
    }

    fun resetThemeAndOrnament() {
        val defaults = MosqueSettings()
        viewModelScope.launch {
            repository.updateSettings { current ->
                current.copy(
                    theme = defaults.theme,
                    customBgTopHex = defaults.customBgTopHex,
                    customBgBottomHex = defaults.customBgBottomHex,
                    customOrnamentHex = defaults.customOrnamentHex,
                    customAccentHex = defaults.customAccentHex,
                    backgroundGradientStyle = defaults.backgroundGradientStyle,
                    showBackdropTexture = defaults.showBackdropTexture,
                    ambientGlowEnabled = defaults.ambientGlowEnabled,
                    backgroundImageDim = defaults.backgroundImageDim,
                    ornamentStyle = defaults.ornamentStyle,
                    ornamentFrameStyle = defaults.ornamentFrameStyle,
                    ornamentScale = defaults.ornamentScale,
                    ornamentAnimationEnabled = defaults.ornamentAnimationEnabled,
                    clockStyle = defaults.clockStyle,
                    patternOpacity = defaults.patternOpacity
                )
            }
        }
    }

    fun resetSettingsToDefault() {
        viewModelScope.launch {
            repository.updateSettings { MosqueSettings() }
            showToastMessage("Pengaturan dikembalikan ke bawaan")
        }
    }

    suspend fun exportBackupToUri(uri: Uri): Result<BackupExportSummary> {
        return repository.exportBackupToUri(uri)
    }

    suspend fun readBackupFromUri(uri: Uri): BackupParseResult {
        return repository.readBackupFromUri(uri)
    }

    suspend fun restoreBackup(
        payload: MasajidunBackupPayload,
        options: RestoreOptions
    ): Result<Unit> {
        val previous = _uiState.value.settings
        return repository.restoreBackup(payload, options).map { updated ->
            if (updated != null && options.includePrayerSettings) {
                val hijriChanged = updated.hijriAdjustmentDays != previous.hijriAdjustmentDays
                val sameLocation = buildPrayerScheduleLocationSuffix(updated) ==
                    buildPrayerScheduleLocationSuffix(previous)
                if (hijriChanged && sameLocation) {
                    syncPrayerTimes(forceRefresh = true, settingsOverride = updated)
                }
            }
        }
    }

    fun addAnnouncement(
        title: String,
        description: String,
        category: String,
        speaker: String,
        scheduleText: String
    ) {
        viewModelScope.launch {
            repository.addAnnouncement(
                AnnouncementEntity(
                    title = title.trim(),
                    description = description.trim(),
                    category = category,
                    speakerOrOrganizer = speaker.trim(),
                    scheduleText = scheduleText.trim(),
                    isActive = true
                )
            )
        }
    }

    fun updateAnnouncement(item: AnnouncementEntity) {
        viewModelScope.launch { repository.updateAnnouncement(item) }
    }

    fun toggleAnnouncement(item: AnnouncementEntity) {
        viewModelScope.launch { repository.updateAnnouncement(item.copy(isActive = !item.isActive)) }
    }

    fun deleteAnnouncement(id: Int) {
        viewModelScope.launch { repository.deleteAnnouncement(id) }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun showToastMessage(msg: String) {
        _uiState.update { it.copy(statusMessage = msg) }
    }

    private fun formatIndonesianDay(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.MONDAY -> "Senin"
        DayOfWeek.TUESDAY -> "Selasa"
        DayOfWeek.WEDNESDAY -> "Rabu"
        DayOfWeek.THURSDAY -> "Kamis"
        DayOfWeek.FRIDAY -> "Jumat"
        DayOfWeek.SATURDAY -> "Sabtu"
        DayOfWeek.SUNDAY -> "Ahad"
    }

    companion object {
        private const val PRE_AZAN_WARNING_SEC = 10L
        private const val PRE_AZAN_BEEP_SEC = 5L
    }

    class Factory(private val repository: MasajidunRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MasajidunViewModel(repository) as T
        }
    }
}
