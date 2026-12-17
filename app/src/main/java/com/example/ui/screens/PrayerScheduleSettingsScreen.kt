package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.AUTO_SYNC_INTERVAL_OPTIONS_HOURS
import com.example.data.model.AsrSchool
import com.example.data.model.CalculationMethod
import com.example.data.model.CitySearchResult
import com.example.data.model.IndonesiaTimezone
import com.example.data.model.LocationInputMode
import com.example.data.model.MosqueSettings
import com.example.data.model.buildPrayerScheduleLocationSuffix
import com.example.data.model.computeNextAutoSyncMillis
import com.example.data.model.formatCoordinate
import com.example.data.model.formatShortTime
import com.example.data.model.formatSyncTimestamp
import com.example.data.model.inferIndonesiaTimezone
import com.example.data.model.isValidLatitude
import com.example.data.model.isValidLongitude
import com.example.data.model.parseCoordinateValue
import com.example.data.model.parseCoordinates
import com.example.data.model.tryParseLatLngPair
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.bestReadableOnColor
import com.example.ui.viewmodel.MasajidunUiState
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PrayerScheduleSettingsScreen(
    state: MasajidunUiState,
    onBack: () -> Unit,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit,
    onForceSync: () -> Unit,
    onSearchCities: (String) -> Unit,
    onClearCitySearch: () -> Unit,
    onSelectCity: (CitySearchResult) -> Unit,
    onSelectFreeformCity: (city: String, country: String, timezone: IndonesiaTimezone) -> Unit,
    onSaveCoordinateLocation: (
        latitude: Double,
        longitude: Double,
        label: String,
        timezone: IndonesiaTimezone,
        method: CalculationMethod,
        school: AsrSchool,
        ihtiyatSubuh: Int,
        ihtiyatDzuhur: Int,
        ihtiyatAshar: Int,
        ihtiyatMaghrib: Int,
        ihtiyatIsya: Int
    ) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settings = state.settings

    DisposableEffect(Unit) {
        onDispose { onClearCitySearch() }
    }

    var activeMode by remember(settings.locationInputMode) { mutableStateOf(settings.locationInputMode) }
    var latText by remember(settings.latitude) { mutableStateOf(formatCoordinate(settings.latitude)) }
    var lngText by remember(settings.longitude) { mutableStateOf(formatCoordinate(settings.longitude)) }
    var locationLabel by remember(settings.mosqueLocationLabel) { mutableStateOf(settings.mosqueLocationLabel) }
    var selectedTz by remember(settings.timezone) { mutableStateOf(settings.timezone) }
    var selectedMethod by remember(settings.calculationMethod) { mutableStateOf(settings.calculationMethod) }
    var selectedSchool by remember(settings.asrSchool) { mutableStateOf(settings.asrSchool) }
    var ihtiyatSubuh by remember(settings.ihtiyatSubuh) { mutableIntStateOf(settings.ihtiyatSubuh) }
    var ihtiyatDzuhur by remember(settings.ihtiyatDzuhur) { mutableIntStateOf(settings.ihtiyatDzuhur) }
    var ihtiyatAshar by remember(settings.ihtiyatAshar) { mutableIntStateOf(settings.ihtiyatAshar) }
    var ihtiyatMaghrib by remember(settings.ihtiyatMaghrib) { mutableIntStateOf(settings.ihtiyatMaghrib) }
    var ihtiyatIsya by remember(settings.ihtiyatIsya) { mutableIntStateOf(settings.ihtiyatIsya) }
    var isLocating by remember { mutableStateOf(false) }

    val parsedLat = parseCoordinateValue(latText)
    val parsedLng = parseCoordinateValue(lngText)
    val latError = latText.isNotBlank() && (parsedLat == null || !isValidLatitude(parsedLat))
    val lngError = lngText.isNotBlank() && (parsedLng == null || !isValidLongitude(parsedLng))
    val coordsValid = parseCoordinates(latText, lngText) != null

    val msgGpsUnavailable = stringResource(R.string.prayer_gps_unavailable)
    val msgGpsDenied = stringResource(R.string.prayer_gps_denied)
    val msgSaved = stringResource(R.string.prayer_msg_saved)
    val msgInvalidCoords = stringResource(R.string.prayer_msg_invalid_coords)

    fun notify(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun startLocationDetection() {
        if (isLocating) return
        scope.launch {
            isLocating = true
            val detected = fetchCurrentDeviceLocation(context)
            isLocating = false
            if (detected != null) {
                latText = formatCoordinate(detected.latitude)
                lngText = formatCoordinate(detected.longitude)
                locationLabel = detected.label
                selectedTz = detected.timezone
                activeMode = LocationInputMode.COORDINATES
                onSaveCoordinateLocation(
                    detected.latitude,
                    detected.longitude,
                    detected.label,
                    detected.timezone,
                    selectedMethod,
                    selectedSchool,
                    ihtiyatSubuh,
                    ihtiyatDzuhur,
                    ihtiyatAshar,
                    ihtiyatMaghrib,
                    ihtiyatIsya
                )
                notify(context.getString(R.string.prayer_gps_success, detected.label, detected.timezone.code))
            } else {
                notify(msgGpsUnavailable)
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startLocationDetection() else notify(msgGpsDenied)
    }

    Scaffold(
        containerColor = palette.backgroundTop,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.backgroundBottom,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.goldAccent
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.prayer_settings_title),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.prayer_settings_subtitle),
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 820.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SyncStatusHeroCard(state = state, onForceSync = onForceSync)

                AdminSectionCard(
                    title = stringResource(R.string.prayer_location_mode_title),
                    description = stringResource(R.string.prayer_location_mode_desc)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LocationModeToggleButton(
                            label = LocationInputMode.CITY.label,
                            icon = Icons.Default.LocationCity,
                            selected = activeMode == LocationInputMode.CITY,
                            testTag = "location_mode_city",
                            modifier = Modifier.weight(1f),
                            onClick = { activeMode = LocationInputMode.CITY }
                        )
                        LocationModeToggleButton(
                            label = LocationInputMode.COORDINATES.label,
                            icon = Icons.Default.MyLocation,
                            selected = activeMode == LocationInputMode.COORDINATES,
                            testTag = "location_mode_coordinates",
                            modifier = Modifier.weight(1f),
                            onClick = { activeMode = LocationInputMode.COORDINATES }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    if (activeMode == LocationInputMode.CITY) {
                        CityPickerSection(
                            settings = settings,
                            isOnline = state.isOnline,
                            onlineResults = state.citySearchResults,
                            isSearching = state.isSearchingCities,
                            searchError = state.citySearchError,
                            selectedTimezone = selectedTz,
                            onSearchQueryChanged = onSearchCities,
                            onSelectCity = { city ->
                                onSelectCity(city)
                                notify(
                                    context.getString(
                                        R.string.prayer_msg_city_selected,
                                        city.name,
                                        city.timezone.code
                                    )
                                )
                            },
                            onSelectFreeformCity = { cityName, countryName, tz ->
                                onSelectFreeformCity(cityName, countryName, tz)
                                notify(
                                    context.getString(
                                        R.string.prayer_msg_city_selected,
                                        "$cityName, $countryName",
                                        tz.code
                                    )
                                )
                            }
                        )
                    } else {
                        CoordinateInputSection(
                            latText = latText,
                            lngText = lngText,
                            locationLabel = locationLabel,
                            latError = latError,
                            lngError = lngError,
                            isLocating = isLocating,
                            onLatChange = { raw ->
                                val pasted = tryParseLatLngPair(raw)
                                if (pasted != null) {
                                    latText = formatCoordinate(pasted.latitude)
                                    lngText = formatCoordinate(pasted.longitude)
                                    selectedTz = inferIndonesiaTimezone(null, pasted.longitude)
                                } else {
                                    latText = raw
                                }
                            },
                            onLngChange = { raw ->
                                val pasted = tryParseLatLngPair(raw)
                                if (pasted != null) {
                                    latText = formatCoordinate(pasted.latitude)
                                    lngText = formatCoordinate(pasted.longitude)
                                    selectedTz = inferIndonesiaTimezone(null, pasted.longitude)
                                } else {
                                    lngText = raw
                                    parseCoordinateValue(raw)?.takeIf { isValidLongitude(it) }?.let { lng ->
                                        selectedTz = inferIndonesiaTimezone(null, lng)
                                    }
                                }
                            },
                            onLocationLabelChange = { locationLabel = it },
                            onDetectLocation = {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    startLocationDetection()
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            }
                        )
                    }
                }

                AdminSectionCard(title = stringResource(R.string.prayer_auto_sync_title)) {
                    AdminSwitchRow(
                        title = stringResource(R.string.prayer_auto_sync_switch_title),
                        subtitle = stringResource(R.string.prayer_auto_sync_switch_subtitle),
                        checked = settings.autoSyncEnabled,
                        testTag = "toggle_auto_sync",
                        onCheckedChange = { enabled ->
                            onSaveSettings { it.copy(autoSyncEnabled = enabled) }
                        }
                    )
                    if (settings.autoSyncEnabled) {
                        Text(
                            text = stringResource(R.string.prayer_auto_sync_interval_label),
                            color = palette.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AUTO_SYNC_INTERVAL_OPTIONS_HOURS.forEach { hours ->
                                FilterChip(
                                    selected = settings.autoSyncIntervalHours == hours,
                                    onClick = { onSaveSettings { it.copy(autoSyncIntervalHours = hours) } },
                                    label = {
                                        Text(
                                            text = stringResource(R.string.prayer_interval_hours, hours),
                                            fontSize = 12.sp
                                        )
                                    },
                                    modifier = Modifier.testTag("sync_interval_${hours}h")
                                )
                            }
                        }
                    }
                }

                AdminSectionCard(title = stringResource(R.string.prayer_tz_method_title)) {
                    Text(
                        text = stringResource(R.string.prayer_tz_label),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IndonesiaTimezone.entries.forEach { tz ->
                            FilterChip(
                                selected = selectedTz == tz,
                                onClick = { selectedTz = tz },
                                label = { Text(tz.fullLabel, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.primary.copy(alpha = 0.22f),
                                    selectedLabelColor = palette.textPrimary
                                ),
                                modifier = Modifier.testTag("tz_${tz.code.lowercase(Locale.ROOT)}")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.prayer_method_label),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CalculationMethod.entries.forEach { method ->
                            SelectableOptionRow(
                                title = method.label,
                                subtitle = null,
                                selected = selectedMethod == method,
                                testTag = "calc_method_${method.name.lowercase(Locale.ROOT)}",
                                onClick = { selectedMethod = method }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.prayer_school_label),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        AsrSchool.entries.forEach { school ->
                            SelectableOptionRow(
                                title = school.label,
                                subtitle = school.subtitle,
                                selected = selectedSchool == school,
                                testTag = "asr_school_${school.name.lowercase(Locale.ROOT)}",
                                onClick = { selectedSchool = school }
                            )
                        }
                    }
                }

                AdminSectionCard(
                    title = stringResource(R.string.prayer_ihtiyat_title),
                    description = stringResource(R.string.prayer_ihtiyat_desc)
                ) {
                    MinuteStepperRow("Subuh", ihtiyatSubuh, -10..10, testTagPrefix = "ihtiyat_subuh") { ihtiyatSubuh = it }
                    MinuteStepperRow("Dzuhur", ihtiyatDzuhur, -10..10, testTagPrefix = "ihtiyat_dzuhur") { ihtiyatDzuhur = it }
                    MinuteStepperRow("Ashar", ihtiyatAshar, -10..10, testTagPrefix = "ihtiyat_ashar") { ihtiyatAshar = it }
                    MinuteStepperRow("Maghrib", ihtiyatMaghrib, -10..10, testTagPrefix = "ihtiyat_maghrib") { ihtiyatMaghrib = it }
                    MinuteStepperRow("Isya", ihtiyatIsya, -10..10, testTagPrefix = "ihtiyat_isya") { ihtiyatIsya = it }
                }

                Button(
                    onClick = {
                        if (activeMode == LocationInputMode.COORDINATES) {
                            val coords = parseCoordinates(latText, lngText)
                            if (coords == null) {
                                notify(msgInvalidCoords)
                                return@Button
                            }
                            onSaveCoordinateLocation(
                                coords.latitude,
                                coords.longitude,
                                locationLabel,
                                selectedTz,
                                selectedMethod,
                                selectedSchool,
                                ihtiyatSubuh,
                                ihtiyatDzuhur,
                                ihtiyatAshar,
                                ihtiyatMaghrib,
                                ihtiyatIsya
                            )
                        } else {
                            val prevSuffix = buildPrayerScheduleLocationSuffix(settings)
                            val previewUpdated = settings.copy(
                                locationInputMode = LocationInputMode.CITY,
                                timezone = selectedTz,
                                calculationMethod = selectedMethod,
                                asrSchool = selectedSchool
                            )
                            onSaveSettings {
                                it.copy(
                                    locationInputMode = LocationInputMode.CITY,
                                    timezone = selectedTz,
                                    calculationMethod = selectedMethod,
                                    asrSchool = selectedSchool,
                                    ihtiyatSubuh = ihtiyatSubuh,
                                    ihtiyatDzuhur = ihtiyatDzuhur,
                                    ihtiyatAshar = ihtiyatAshar,
                                    ihtiyatMaghrib = ihtiyatMaghrib,
                                    ihtiyatIsya = ihtiyatIsya
                                )
                            }
                            if (prevSuffix == buildPrayerScheduleLocationSuffix(previewUpdated)) {
                                onForceSync()
                            }
                        }
                        notify(msgSaved)
                    },
                    enabled = activeMode == LocationInputMode.CITY || coordsValid,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("save_prayer_settings")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.prayer_save_and_sync), fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SyncStatusHeroCard(
    state: MasajidunUiState,
    onForceSync: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val settings = state.settings
    val sched = state.prayerSchedule

    AdminSectionCard(
        title = stringResource(R.string.prayer_sync_status_title),
        description = stringResource(
            if (state.isOnline) R.string.prayer_status_online_desc else R.string.prayer_status_offline_desc
        )
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val statusColor = when {
                state.isSyncingPrayer -> palette.goldAccent
                !state.isOnline -> palette.statusOffline
                sched != null && !sched.isFromCache -> palette.statusOnline
                else -> palette.primary
            }
            val statusLabel = when {
                state.isSyncingPrayer -> stringResource(R.string.prayer_badge_syncing)
                !state.isOnline -> stringResource(R.string.prayer_badge_offline)
                sched != null && !sched.isFromCache -> stringResource(R.string.prayer_badge_live)
                else -> stringResource(R.string.prayer_badge_cache)
            }
            StatusPill(
                text = statusLabel,
                backgroundColor = statusColor,
                textColor = bestReadableOnColor(statusColor)
            )
            StatusPill(
                text = settings.locationInputMode.label,
                backgroundColor = palette.surfaceElevated,
                textColor = palette.textPrimary
            )
            if (sched != null) {
                StatusPill(
                    text = stringResource(R.string.prayer_cache_days, sched.cachedDaysAhead),
                    backgroundColor = palette.surfaceElevated,
                    textColor = palette.textSecondary
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = settings.mosqueLocationLabel,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                val coordText = if (settings.useCityEndpoint) {
                    "${settings.selectedCityName}, ${settings.selectedCountryName} • ${settings.timezone.code}"
                } else {
                    "${formatCoordinate(settings.latitude)}, ${formatCoordinate(settings.longitude)} • ${settings.timezone.code}"
                }
                Text(text = coordText, color = palette.textSecondary, fontSize = 12.sp)
            }
        }

        if (sched != null) {
            val lastSyncFormatted = formatSyncTimestamp(sched.syncedAtMillis, settings.timezone.zoneId)
            val nextSyncLabel = if (settings.autoSyncEnabled) {
                val nextMs = computeNextAutoSyncMillis(sched.syncedAtMillis, settings.autoSyncIntervalHours)
                stringResource(R.string.prayer_next_sync, formatShortTime(nextMs, settings.timezone.zoneId))
            } else {
                stringResource(R.string.prayer_auto_sync_off)
            }
            Text(
                text = "${sched.sourceLabel} • ${sched.methodLabel}",
                color = palette.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "${stringResource(R.string.prayer_last_sync, lastSyncFormatted)} • $nextSyncLabel",
                color = palette.textSecondary,
                fontSize = 11.sp
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surfaceElevated)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                state.prayerSlots.forEach { slot ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = slot.prayer.label,
                            color = palette.goldAccent,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = slot.time24,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        } else if (state.prayerSyncError == null) {
            Text(
                text = stringResource(R.string.prayer_not_synced),
                color = palette.textSecondary,
                fontSize = 13.sp
            )
        }

        if (state.prayerSyncError != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.statusOffline.copy(alpha = 0.14f))
                    .border(1.dp, palette.statusOffline.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = palette.statusOffline,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = state.prayerSyncError,
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        OutlinedButton(
            onClick = onForceSync,
            enabled = !state.isSyncingPrayer,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("force_sync_button")
        ) {
            if (state.isSyncingPrayer) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = palette.goldAccent
                )
            } else {
                Icon(Icons.Default.Sync, contentDescription = null, tint = palette.goldAccent)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    if (state.isSyncingPrayer) R.string.prayer_syncing_now else R.string.prayer_sync_now
                ),
                color = palette.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun LocationModeToggleButton(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) palette.primary.copy(alpha = 0.22f) else palette.surfaceElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.goldAccent else palette.borderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) palette.goldAccent else palette.textSecondary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            color = if (selected) palette.textPrimary else palette.textSecondary,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CoordinateInputSection(
    latText: String,
    lngText: String,
    locationLabel: String,
    latError: Boolean,
    lngError: Boolean,
    isLocating: Boolean,
    onLatChange: (String) -> Unit,
    onLngChange: (String) -> Unit,
    onLocationLabelChange: (String) -> Unit,
    onDetectLocation: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    Text(
        text = stringResource(R.string.prayer_coord_desc),
        color = palette.textSecondary,
        fontSize = 12.sp
    )
    OutlinedButton(
        onClick = onDetectLocation,
        enabled = !isLocating,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("detect_gps_button")
    ) {
        if (isLocating) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = palette.goldAccent
            )
        } else {
            Icon(Icons.Default.MyLocation, contentDescription = null, tint = palette.goldAccent)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(if (isLocating) R.string.prayer_detecting_gps else R.string.prayer_detect_gps),
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold
        )
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = latText,
            onValueChange = onLatChange,
            label = { Text(stringResource(R.string.prayer_lat_label), fontSize = 12.sp) },
            isError = latError,
            supportingText = if (latError) {
                { Text(stringResource(R.string.prayer_lat_error), fontSize = 10.sp) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag("input_latitude")
        )
        OutlinedTextField(
            value = lngText,
            onValueChange = onLngChange,
            label = { Text(stringResource(R.string.prayer_lng_label), fontSize = 12.sp) },
            isError = lngError,
            supportingText = if (lngError) {
                { Text(stringResource(R.string.prayer_lng_error), fontSize = 10.sp) }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .testTag("input_longitude")
        )
    }

    OutlinedTextField(
        value = locationLabel,
        onValueChange = onLocationLabelChange,
        label = { Text(stringResource(R.string.prayer_location_label_field)) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("input_location_label")
    )
}

@Composable
private fun SelectableOptionRow(
    title: String,
    subtitle: String?,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.surfaceHighlight else palette.surfaceElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) palette.goldAccent else palette.borderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (selected) palette.goldAccent else palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
            if (subtitle != null) {
                Text(text = subtitle, color = palette.textSecondary, fontSize = 11.sp)
            }
        }
        if (selected) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
