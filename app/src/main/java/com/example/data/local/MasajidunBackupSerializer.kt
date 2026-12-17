package com.example.data.local

import com.example.data.model.AlertToneType
import com.example.data.model.AsrSchool
import com.example.data.model.BackgroundGradientStyle
import com.example.data.model.CalculationMethod
import com.example.data.model.ClockStyle
import com.example.data.model.DisplayTheme
import com.example.data.model.FontScalePreset
import com.example.data.model.IndonesiaTimezone
import com.example.data.model.IslamicOrnamentStyle
import com.example.data.model.LayoutPreset
import com.example.data.model.LocationInputMode
import com.example.data.model.MosqueSettings
import com.example.data.model.OrnamentFrameStyle
import com.example.data.model.OrnamentScalePreset
import com.example.ui.theme.normalizeHexOrNull
import com.squareup.moshi.JsonClass
import com.squareup.moshi.JsonDataException
import com.squareup.moshi.JsonEncodingException
import com.squareup.moshi.Moshi
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

const val MASAJIDUN_BACKUP_SCHEMA_V1 = "masajidun_config_v1"
const val MAX_BACKUP_FILE_BYTES = 2 * 1024 * 1024 // 2 MB
private const val MAX_RUNNING_TEXT_ITEMS = 200
private const val MAX_ANNOUNCEMENT_ITEMS = 200
private const val MIN_VALID_EPOCH_MILLIS = 946_684_800_000L // 2000-01-01
private const val MAX_VALID_EPOCH_MILLIS = 4_102_444_800_000L // 2100-01-01

private val ALLOWED_ANNOUNCEMENT_CATEGORIES = setOf("KAJIAN", "PENGUMUMAN", "INFAQ")

data class BackupExportSummary(
    val mosqueName: String,
    val announcementCount: Int,
    val runningTextCount: Int,
    val byteSize: Int
)

data class RestoreOptions(
    val includePrayerSettings: Boolean = true,
    val includeMosqueAndTheme: Boolean = true,
    val includeAnnouncements: Boolean = true,
    val includeRunningTexts: Boolean = true
) {
    val hasAnySelected: Boolean
        get() = includePrayerSettings || includeMosqueAndTheme || includeAnnouncements || includeRunningTexts
}

data class MasajidunBackupPayload(
    val schema: String,
    val exportedAt: String?,
    val settings: MosqueSettings?,
    val runningTexts: List<RunningTextEntity>?,
    val announcements: List<AnnouncementEntity>?
) {
    val hasSettings: Boolean get() = settings != null
    val hasRunningTexts: Boolean get() = runningTexts != null
    val hasAnnouncements: Boolean get() = announcements != null
}

sealed class BackupParseResult {
    data class Success(val payload: MasajidunBackupPayload) : BackupParseResult()
    data class Error(val reason: BackupErrorReason) : BackupParseResult()
}

enum class BackupErrorReason {
    EMPTY_FILE,
    FILE_TOO_LARGE,
    INVALID_JSON,
    UNSUPPORTED_SCHEMA,
    NO_RESTORABLE_DATA,
    READ_FAILED
}

@JsonClass(generateAdapter = true)
internal data class MasajidunBackupDto(
    val schema: String? = null,
    val exportedAt: String? = null,
    val settings: BackupSettingsDto? = null,
    val runningTexts: List<BackupRunningTextDto>? = null,
    val announcements: List<BackupAnnouncementDto>? = null
)

/**
 * Strictly allowlisted settings for JSON backup/restore.
 * Compatible with the Masajidun web version's masajidun_config_v1 schema.
 * Intentionally excludes device-local file URIs (logoUri, backgroundImageUri) and admin credentials.
 */
@JsonClass(generateAdapter = true)
internal data class BackupSettingsDto(
    val mosqueName: String? = null,
    val mosqueAddress: String? = null,
    val mosqueLocationLabel: String? = null,
    val locationInputMode: String? = null,
    val selectedCityName: String? = null,
    val selectedCountryName: String? = null,
    val useCityEndpoint: Boolean? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val timezone: String? = null,
    val calculationMethod: String? = null,
    val asrSchool: String? = null,
    val autoSyncEnabled: Boolean? = null,
    val autoSyncIntervalHours: Int? = null,
    val theme: String? = null,
    val customBgTopHex: String? = null,
    val customBgBottomHex: String? = null,
    val customOrnamentHex: String? = null,
    val customAccentHex: String? = null,
    val backgroundGradientStyle: String? = null,
    val showBackdropTexture: Boolean? = null,
    val ambientGlowEnabled: Boolean? = null,
    val backgroundImageDim: Float? = null,
    val ornamentStyle: String? = null,
    val ornamentFrameStyle: String? = null,
    val ornamentScale: String? = null,
    val ornamentAnimationEnabled: Boolean? = null,
    val clockStyle: String? = null,
    val fontScale: String? = null,
    val layoutPreset: String? = null,
    val patternOpacity: Float? = null,
    val azanDurationSeconds: Int? = null,
    val iqamahSubuhMinutes: Int? = null,
    val iqamahDzuhurMinutes: Int? = null,
    val iqamahAsharMinutes: Int? = null,
    val iqamahMaghribMinutes: Int? = null,
    val iqamahIsyaMinutes: Int? = null,
    val sholatDurationMinutes: Int? = null,
    val autoPrayerModeEnabled: Boolean? = null,
    val autoJumatModeEnabled: Boolean? = null,
    val alertSoundEnabled: Boolean? = null,
    val alertBlinkEnabled: Boolean? = null,
    val iqamahFinalBeepEnabled: Boolean? = null,
    val iqamahWarningSeconds: Int? = null,
    val preAzanAlertEnabled: Boolean? = null,
    val alertToneType: String? = null,
    val hijriAdjustmentDays: Int? = null,
    val manualHijriOverride: String? = null,
    val jumatKhatib: String? = null,
    val jumatImam: String? = null,
    val jumatMuadzin: String? = null,
    val jumatTopic: String? = null,
    val runningTextSpeed: Float? = null,
    val runningTextEnabled: Boolean? = null,
    val runningTextBgHex: String? = null,
    val runningTextColorHex: String? = null,
    val runningTextBadgeHex: String? = null,
    val runningTextBorderHex: String? = null,
    val runningTextBadgeLabel: String? = null,
    val runningTextSeparator: String? = null,
    val runningTextFontSizeSp: Int? = null,
    val runningTextBold: Boolean? = null,
    val showIslamicInsights: Boolean? = null,
    val showSeconds: Boolean? = null,
    val showTerbitTime: Boolean? = null,
    val fullscreenByDefault: Boolean? = null,
    val ihtiyatSubuh: Int? = null,
    val ihtiyatDzuhur: Int? = null,
    val ihtiyatAshar: Int? = null,
    val ihtiyatMaghrib: Int? = null,
    val ihtiyatIsya: Int? = null
)

@JsonClass(generateAdapter = true)
internal data class BackupRunningTextDto(
    val id: Int? = null,
    val content: String? = null,
    val isEnabled: Boolean? = null,
    val sortOrder: Int? = null
)

@JsonClass(generateAdapter = true)
internal data class BackupAnnouncementDto(
    val id: Int? = null,
    val title: String? = null,
    val description: String? = null,
    val category: String? = null,
    val speakerOrOrganizer: String? = null,
    val scheduleText: String? = null,
    val isActive: Boolean? = null,
    val createdAtMillis: Long? = null
)

object MasajidunBackupSerializer {
    private val moshi: Moshi = Moshi.Builder().build()
    private val backupAdapter = moshi.adapter(MasajidunBackupDto::class.java).indent("  ")

    fun suggestedFileName(zoneId: String = "Asia/Jakarta", now: Instant = Instant.now()): String {
        val zone = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneId.of("Asia/Jakarta"))
        val date = now.atZone(zone).toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
        return "masajidun-backup-$date.json"
    }

    fun serialize(
        settings: MosqueSettings,
        runningTexts: List<RunningTextEntity>,
        announcements: List<AnnouncementEntity>,
        exportedAt: Instant = Instant.now()
    ): String {
        val sortedTickers = runningTexts
            .sortedWith(compareBy<RunningTextEntity> { it.sortOrder }.thenBy { it.id })
            .take(MAX_RUNNING_TEXT_ITEMS)
            .mapIndexed { idx, item ->
                BackupRunningTextDto(
                    id = idx + 1,
                    content = cleanSingleLine(item.content, 400),
                    isEnabled = item.isEnabled,
                    sortOrder = idx + 1
                )
            }
            .filter { !it.content.isNullOrBlank() }

        val sortedAnnouncements = announcements
            .sortedByDescending { it.createdAtMillis }
            .take(MAX_ANNOUNCEMENT_ITEMS)
            .mapIndexed { idx, item ->
                BackupAnnouncementDto(
                    id = idx + 1,
                    title = cleanSingleLine(item.title, 200),
                    description = cleanMultiline(item.description, 1000),
                    category = sanitizeCategory(item.category),
                    speakerOrOrganizer = cleanSingleLine(item.speakerOrOrganizer, 140),
                    scheduleText = cleanSingleLine(item.scheduleText, 140),
                    isActive = item.isActive,
                    createdAtMillis = item.createdAtMillis
                )
            }
            .filter { !it.title.isNullOrBlank() }

        val dto = MasajidunBackupDto(
            schema = MASAJIDUN_BACKUP_SCHEMA_V1,
            exportedAt = exportedAt.toString(),
            settings = settings.toBackupDto(),
            runningTexts = sortedTickers,
            announcements = sortedAnnouncements
        )
        return backupAdapter.toJson(dto)
    }

    /**
     * Reads at most [maxBytes] from [input]. Returns null if the stream exceeds [maxBytes].
     */
    @Throws(IOException::class)
    fun readBoundedBytes(input: InputStream, maxBytes: Int = MAX_BACKUP_FILE_BYTES): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            total += read
            if (total > maxBytes) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    fun parseFromBytes(bytes: ByteArray, nowMillis: Long = System.currentTimeMillis()): BackupParseResult {
        if (bytes.isEmpty()) return BackupParseResult.Error(BackupErrorReason.EMPTY_FILE)
        if (bytes.size > MAX_BACKUP_FILE_BYTES) return BackupParseResult.Error(BackupErrorReason.FILE_TOO_LARGE)
        val text = String(bytes, StandardCharsets.UTF_8).removePrefix("\uFEFF")
        return parseFromJson(text, nowMillis)
    }

    fun parseFromJson(rawJson: String, nowMillis: Long = System.currentTimeMillis()): BackupParseResult {
        val trimmed = rawJson.removePrefix("\uFEFF").trim()
        if (trimmed.isEmpty()) return BackupParseResult.Error(BackupErrorReason.EMPTY_FILE)
        val dto = try {
            backupAdapter.fromJson(trimmed)
        } catch (_: JsonDataException) {
            return BackupParseResult.Error(BackupErrorReason.INVALID_JSON)
        } catch (_: JsonEncodingException) {
            return BackupParseResult.Error(BackupErrorReason.INVALID_JSON)
        } catch (_: IOException) {
            return BackupParseResult.Error(BackupErrorReason.INVALID_JSON)
        } catch (_: Exception) {
            return BackupParseResult.Error(BackupErrorReason.INVALID_JSON)
        } ?: return BackupParseResult.Error(BackupErrorReason.INVALID_JSON)

        if (dto.schema != MASAJIDUN_BACKUP_SCHEMA_V1) {
            return BackupParseResult.Error(BackupErrorReason.UNSUPPORTED_SCHEMA)
        }

        val parsedSettings = dto.settings?.toSanitizedModel()
        val parsedTickers = dto.runningTexts?.let { list ->
            list.take(MAX_RUNNING_TEXT_ITEMS)
                .mapNotNull { item ->
                    val content = cleanSingleLine(item.content.orEmpty(), 400)
                    if (content.isBlank()) null else Triple(item.sortOrder ?: Int.MAX_VALUE, content, item.isEnabled != false)
                }
                .sortedBy { it.first }
                .mapIndexed { idx, (_, content, enabled) ->
                    RunningTextEntity(
                        id = 0,
                        content = content,
                        isEnabled = enabled,
                        sortOrder = idx + 1
                    )
                }
        }
        val parsedAnnouncements = dto.announcements?.let { list ->
            list.take(MAX_ANNOUNCEMENT_ITEMS)
                .mapNotNull { item ->
                    val title = cleanSingleLine(item.title.orEmpty(), 200)
                    if (title.isBlank()) null else item.copy(title = title)
                }
                .mapIndexed { idx, item ->
                    val rawTs = item.createdAtMillis
                    val safeTs = if (rawTs != null && rawTs in MIN_VALID_EPOCH_MILLIS..MAX_VALID_EPOCH_MILLIS) {
                        rawTs
                    } else {
                        nowMillis - idx * 1000L
                    }
                    AnnouncementEntity(
                        id = 0,
                        title = item.title.orEmpty(),
                        description = cleanMultiline(item.description.orEmpty(), 1000),
                        category = sanitizeCategory(item.category),
                        speakerOrOrganizer = cleanSingleLine(item.speakerOrOrganizer.orEmpty(), 140),
                        scheduleText = cleanSingleLine(item.scheduleText.orEmpty(), 140),
                        isActive = item.isActive != false,
                        createdAtMillis = safeTs
                    )
                }
        }

        if (parsedSettings == null && parsedTickers == null && parsedAnnouncements == null) {
            return BackupParseResult.Error(BackupErrorReason.NO_RESTORABLE_DATA)
        }

        val cleanExportedAt = dto.exportedAt
            ?.let { cleanSingleLine(it, 64) }
            ?.takeIf { it.isNotBlank() }

        return BackupParseResult.Success(
            MasajidunBackupPayload(
                schema = MASAJIDUN_BACKUP_SCHEMA_V1,
                exportedAt = cleanExportedAt,
                settings = parsedSettings,
                runningTexts = parsedTickers,
                announcements = parsedAnnouncements
            )
        )
    }

    /**
     * Merges selected sections from [restored] onto [current], always preserving device-local
     * [MosqueSettings.logoUri] and [MosqueSettings.backgroundImageUri].
     */
    fun mergeSettings(
        current: MosqueSettings,
        restored: MosqueSettings,
        includePrayerSettings: Boolean,
        includeMosqueAndTheme: Boolean
    ): MosqueSettings {
        var result = current
        if (includePrayerSettings) {
            result = result.copy(
                mosqueLocationLabel = restored.mosqueLocationLabel,
                locationInputMode = restored.locationInputMode,
                selectedCityName = restored.selectedCityName,
                selectedCountryName = restored.selectedCountryName,
                useCityEndpoint = restored.useCityEndpoint,
                latitude = restored.latitude,
                longitude = restored.longitude,
                timezone = restored.timezone,
                calculationMethod = restored.calculationMethod,
                asrSchool = restored.asrSchool,
                autoSyncEnabled = restored.autoSyncEnabled,
                autoSyncIntervalHours = restored.autoSyncIntervalHours,
                azanDurationSeconds = restored.azanDurationSeconds,
                iqamahSubuhMinutes = restored.iqamahSubuhMinutes,
                iqamahDzuhurMinutes = restored.iqamahDzuhurMinutes,
                iqamahAsharMinutes = restored.iqamahAsharMinutes,
                iqamahMaghribMinutes = restored.iqamahMaghribMinutes,
                iqamahIsyaMinutes = restored.iqamahIsyaMinutes,
                sholatDurationMinutes = restored.sholatDurationMinutes,
                autoPrayerModeEnabled = restored.autoPrayerModeEnabled,
                autoJumatModeEnabled = restored.autoJumatModeEnabled,
                alertSoundEnabled = restored.alertSoundEnabled,
                alertBlinkEnabled = restored.alertBlinkEnabled,
                iqamahFinalBeepEnabled = restored.iqamahFinalBeepEnabled,
                iqamahWarningSeconds = restored.iqamahWarningSeconds,
                preAzanAlertEnabled = restored.preAzanAlertEnabled,
                alertToneType = restored.alertToneType,
                hijriAdjustmentDays = restored.hijriAdjustmentDays,
                manualHijriOverride = restored.manualHijriOverride,
                ihtiyatSubuh = restored.ihtiyatSubuh,
                ihtiyatDzuhur = restored.ihtiyatDzuhur,
                ihtiyatAshar = restored.ihtiyatAshar,
                ihtiyatMaghrib = restored.ihtiyatMaghrib,
                ihtiyatIsya = restored.ihtiyatIsya
            )
        }
        if (includeMosqueAndTheme) {
            result = result.copy(
                mosqueName = restored.mosqueName,
                mosqueAddress = restored.mosqueAddress,
                theme = restored.theme,
                customBgTopHex = restored.customBgTopHex,
                customBgBottomHex = restored.customBgBottomHex,
                customOrnamentHex = restored.customOrnamentHex,
                customAccentHex = restored.customAccentHex,
                backgroundGradientStyle = restored.backgroundGradientStyle,
                showBackdropTexture = restored.showBackdropTexture,
                ambientGlowEnabled = restored.ambientGlowEnabled,
                backgroundImageDim = restored.backgroundImageDim,
                ornamentStyle = restored.ornamentStyle,
                ornamentFrameStyle = restored.ornamentFrameStyle,
                ornamentScale = restored.ornamentScale,
                ornamentAnimationEnabled = restored.ornamentAnimationEnabled,
                clockStyle = restored.clockStyle,
                fontScale = restored.fontScale,
                layoutPreset = restored.layoutPreset,
                patternOpacity = restored.patternOpacity,
                jumatKhatib = restored.jumatKhatib,
                jumatImam = restored.jumatImam,
                jumatMuadzin = restored.jumatMuadzin,
                jumatTopic = restored.jumatTopic,
                runningTextSpeed = restored.runningTextSpeed,
                runningTextEnabled = restored.runningTextEnabled,
                runningTextBgHex = restored.runningTextBgHex,
                runningTextColorHex = restored.runningTextColorHex,
                runningTextBadgeHex = restored.runningTextBadgeHex,
                runningTextBorderHex = restored.runningTextBorderHex,
                runningTextBadgeLabel = restored.runningTextBadgeLabel,
                runningTextSeparator = restored.runningTextSeparator,
                runningTextFontSizeSp = restored.runningTextFontSizeSp,
                runningTextBold = restored.runningTextBold,
                showIslamicInsights = restored.showIslamicInsights,
                showSeconds = restored.showSeconds,
                showTerbitTime = restored.showTerbitTime,
                fullscreenByDefault = restored.fullscreenByDefault
            )
        }
        return result.copy(
            logoUri = current.logoUri,
            backgroundImageUri = current.backgroundImageUri
        )
    }

    fun formatExportedAtLabel(exportedAt: String?, zoneId: String = "Asia/Jakarta"): String? {
        if (exportedAt.isNullOrBlank()) return null
        return runCatching {
            val instant = Instant.parse(exportedAt)
            val zone = runCatching { ZoneId.of(zoneId) }.getOrDefault(ZoneId.of("Asia/Jakarta"))
            instant.atZone(zone).format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale("id", "ID")))
        }.getOrElse { exportedAt.take(19).replace('T', ' ') }
    }
}

private fun MosqueSettings.toBackupDto() = BackupSettingsDto(
    mosqueName = mosqueName,
    mosqueAddress = mosqueAddress,
    mosqueLocationLabel = mosqueLocationLabel,
    locationInputMode = locationInputMode.name,
    selectedCityName = selectedCityName,
    selectedCountryName = selectedCountryName,
    useCityEndpoint = useCityEndpoint,
    latitude = latitude,
    longitude = longitude,
    timezone = timezone.name,
    calculationMethod = calculationMethod.name,
    asrSchool = asrSchool.name,
    autoSyncEnabled = autoSyncEnabled,
    autoSyncIntervalHours = autoSyncIntervalHours,
    theme = theme.name,
    customBgTopHex = customBgTopHex,
    customBgBottomHex = customBgBottomHex,
    customOrnamentHex = customOrnamentHex,
    customAccentHex = customAccentHex,
    backgroundGradientStyle = backgroundGradientStyle.name,
    showBackdropTexture = showBackdropTexture,
    ambientGlowEnabled = ambientGlowEnabled,
    backgroundImageDim = backgroundImageDim,
    ornamentStyle = ornamentStyle.name,
    ornamentFrameStyle = ornamentFrameStyle.name,
    ornamentScale = ornamentScale.name,
    ornamentAnimationEnabled = ornamentAnimationEnabled,
    clockStyle = clockStyle.name,
    fontScale = fontScale.name,
    layoutPreset = layoutPreset.name,
    patternOpacity = patternOpacity,
    azanDurationSeconds = azanDurationSeconds,
    iqamahSubuhMinutes = iqamahSubuhMinutes,
    iqamahDzuhurMinutes = iqamahDzuhurMinutes,
    iqamahAsharMinutes = iqamahAsharMinutes,
    iqamahMaghribMinutes = iqamahMaghribMinutes,
    iqamahIsyaMinutes = iqamahIsyaMinutes,
    sholatDurationMinutes = sholatDurationMinutes,
    autoPrayerModeEnabled = autoPrayerModeEnabled,
    autoJumatModeEnabled = autoJumatModeEnabled,
    alertSoundEnabled = alertSoundEnabled,
    alertBlinkEnabled = alertBlinkEnabled,
    iqamahFinalBeepEnabled = iqamahFinalBeepEnabled,
    iqamahWarningSeconds = iqamahWarningSeconds,
    preAzanAlertEnabled = preAzanAlertEnabled,
    alertToneType = alertToneType.name,
    hijriAdjustmentDays = hijriAdjustmentDays,
    manualHijriOverride = manualHijriOverride,
    jumatKhatib = jumatKhatib,
    jumatImam = jumatImam,
    jumatMuadzin = jumatMuadzin,
    jumatTopic = jumatTopic,
    runningTextSpeed = runningTextSpeed,
    runningTextEnabled = runningTextEnabled,
    runningTextBgHex = runningTextBgHex,
    runningTextColorHex = runningTextColorHex,
    runningTextBadgeHex = runningTextBadgeHex,
    runningTextBorderHex = runningTextBorderHex,
    runningTextBadgeLabel = runningTextBadgeLabel,
    runningTextSeparator = runningTextSeparator,
    runningTextFontSizeSp = runningTextFontSizeSp,
    runningTextBold = runningTextBold,
    showIslamicInsights = showIslamicInsights,
    showSeconds = showSeconds,
    showTerbitTime = showTerbitTime,
    fullscreenByDefault = fullscreenByDefault,
    ihtiyatSubuh = ihtiyatSubuh,
    ihtiyatDzuhur = ihtiyatDzuhur,
    ihtiyatAshar = ihtiyatAshar,
    ihtiyatMaghrib = ihtiyatMaghrib,
    ihtiyatIsya = ihtiyatIsya
)

private fun BackupSettingsDto.toSanitizedModel(): MosqueSettings {
    val d = MosqueSettings()
    return MosqueSettings(
        mosqueName = cleanSingleLine(mosqueName.orEmpty(), 140).ifBlank { d.mosqueName },
        mosqueAddress = if (mosqueAddress != null) cleanSingleLine(mosqueAddress, 300) else d.mosqueAddress,
        mosqueLocationLabel = cleanSingleLine(mosqueLocationLabel.orEmpty(), 160).ifBlank { d.mosqueLocationLabel },
        locationInputMode = enumOrDefault(locationInputMode, d.locationInputMode),
        selectedCityName = cleanSingleLine(selectedCityName.orEmpty(), 120).ifBlank { d.selectedCityName },
        selectedCountryName = cleanSingleLine(selectedCountryName.orEmpty(), 100).ifBlank { d.selectedCountryName },
        useCityEndpoint = useCityEndpoint ?: d.useCityEndpoint,
        latitude = finiteDouble(latitude, d.latitude).coerceIn(-90.0, 90.0),
        longitude = finiteDouble(longitude, d.longitude).coerceIn(-180.0, 180.0),
        timezone = enumOrDefault(timezone, d.timezone),
        calculationMethod = enumOrDefault(calculationMethod, d.calculationMethod),
        asrSchool = enumOrDefault(asrSchool, d.asrSchool),
        autoSyncEnabled = autoSyncEnabled ?: d.autoSyncEnabled,
        autoSyncIntervalHours = (autoSyncIntervalHours ?: d.autoSyncIntervalHours).coerceIn(1, 24),
        logoUri = "",
        backgroundImageUri = "",
        theme = enumOrDefault(theme, d.theme),
        customBgTopHex = cleanHex(customBgTopHex),
        customBgBottomHex = cleanHex(customBgBottomHex),
        customOrnamentHex = cleanHex(customOrnamentHex),
        customAccentHex = cleanHex(customAccentHex),
        backgroundGradientStyle = enumOrDefault(backgroundGradientStyle, d.backgroundGradientStyle),
        showBackdropTexture = showBackdropTexture ?: d.showBackdropTexture,
        ambientGlowEnabled = ambientGlowEnabled ?: d.ambientGlowEnabled,
        backgroundImageDim = finiteFloat(backgroundImageDim, d.backgroundImageDim).coerceIn(0.25f, 0.90f),
        ornamentStyle = enumOrDefault(ornamentStyle, d.ornamentStyle),
        ornamentFrameStyle = enumOrDefault(ornamentFrameStyle, d.ornamentFrameStyle),
        ornamentScale = enumOrDefault(ornamentScale, d.ornamentScale),
        ornamentAnimationEnabled = ornamentAnimationEnabled ?: d.ornamentAnimationEnabled,
        clockStyle = enumOrDefault(clockStyle, d.clockStyle),
        fontScale = enumOrDefault(fontScale, d.fontScale),
        layoutPreset = enumOrDefault(layoutPreset, d.layoutPreset),
        patternOpacity = finiteFloat(patternOpacity, d.patternOpacity).coerceIn(0f, 0.85f),
        azanDurationSeconds = (azanDurationSeconds ?: d.azanDurationSeconds).coerceIn(0, 600),
        iqamahSubuhMinutes = (iqamahSubuhMinutes ?: d.iqamahSubuhMinutes).coerceIn(1, 60),
        iqamahDzuhurMinutes = (iqamahDzuhurMinutes ?: d.iqamahDzuhurMinutes).coerceIn(1, 60),
        iqamahAsharMinutes = (iqamahAsharMinutes ?: d.iqamahAsharMinutes).coerceIn(1, 60),
        iqamahMaghribMinutes = (iqamahMaghribMinutes ?: d.iqamahMaghribMinutes).coerceIn(1, 60),
        iqamahIsyaMinutes = (iqamahIsyaMinutes ?: d.iqamahIsyaMinutes).coerceIn(1, 60),
        sholatDurationMinutes = (sholatDurationMinutes ?: d.sholatDurationMinutes).coerceIn(1, 60),
        autoPrayerModeEnabled = autoPrayerModeEnabled ?: d.autoPrayerModeEnabled,
        autoJumatModeEnabled = autoJumatModeEnabled ?: d.autoJumatModeEnabled,
        alertSoundEnabled = alertSoundEnabled ?: d.alertSoundEnabled,
        alertBlinkEnabled = alertBlinkEnabled ?: d.alertBlinkEnabled,
        iqamahFinalBeepEnabled = iqamahFinalBeepEnabled ?: d.iqamahFinalBeepEnabled,
        iqamahWarningSeconds = (iqamahWarningSeconds ?: d.iqamahWarningSeconds).coerceIn(3, 60),
        preAzanAlertEnabled = preAzanAlertEnabled ?: d.preAzanAlertEnabled,
        alertToneType = enumOrDefault(alertToneType, d.alertToneType),
        hijriAdjustmentDays = (hijriAdjustmentDays ?: d.hijriAdjustmentDays).coerceIn(-3, 3),
        manualHijriOverride = if (manualHijriOverride != null) cleanSingleLine(manualHijriOverride, 80) else d.manualHijriOverride,
        jumatKhatib = if (jumatKhatib != null) cleanSingleLine(jumatKhatib, 160) else d.jumatKhatib,
        jumatImam = if (jumatImam != null) cleanSingleLine(jumatImam, 160) else d.jumatImam,
        jumatMuadzin = if (jumatMuadzin != null) cleanSingleLine(jumatMuadzin, 160) else d.jumatMuadzin,
        jumatTopic = if (jumatTopic != null) cleanSingleLine(jumatTopic, 260) else d.jumatTopic,
        runningTextSpeed = finiteFloat(runningTextSpeed, d.runningTextSpeed).coerceIn(0.4f, 2.5f),
        runningTextEnabled = runningTextEnabled ?: d.runningTextEnabled,
        runningTextBgHex = cleanHex(runningTextBgHex),
        runningTextColorHex = cleanHex(runningTextColorHex),
        runningTextBadgeHex = cleanHex(runningTextBadgeHex),
        runningTextBorderHex = cleanHex(runningTextBorderHex),
        runningTextBadgeLabel = cleanSingleLine(runningTextBadgeLabel.orEmpty(), 32).ifBlank { d.runningTextBadgeLabel },
        runningTextSeparator = cleanSingleLine(runningTextSeparator.orEmpty(), 8).ifBlank { d.runningTextSeparator },
        runningTextFontSizeSp = (runningTextFontSizeSp ?: d.runningTextFontSizeSp).coerceIn(12, 26),
        runningTextBold = runningTextBold ?: d.runningTextBold,
        showIslamicInsights = showIslamicInsights ?: d.showIslamicInsights,
        showSeconds = showSeconds ?: d.showSeconds,
        showTerbitTime = showTerbitTime ?: d.showTerbitTime,
        fullscreenByDefault = fullscreenByDefault ?: d.fullscreenByDefault,
        ihtiyatSubuh = (ihtiyatSubuh ?: d.ihtiyatSubuh).coerceIn(-30, 30),
        ihtiyatDzuhur = (ihtiyatDzuhur ?: d.ihtiyatDzuhur).coerceIn(-30, 30),
        ihtiyatAshar = (ihtiyatAshar ?: d.ihtiyatAshar).coerceIn(-30, 30),
        ihtiyatMaghrib = (ihtiyatMaghrib ?: d.ihtiyatMaghrib).coerceIn(-30, 30),
        ihtiyatIsya = (ihtiyatIsya ?: d.ihtiyatIsya).coerceIn(-30, 30)
    )
}

private fun cleanSingleLine(raw: String, maxLen: Int): String {
    val sb = StringBuilder(raw.length.coerceAtMost(maxLen))
    for (ch in raw) {
        if (ch == '\r' || ch == '\n' || ch == '\t') {
            sb.append(' ')
        } else if (ch >= ' ' && ch != '\u007F') {
            sb.append(ch)
        }
    }
    return sb.toString().trim().take(maxLen)
}

private fun cleanMultiline(raw: String, maxLen: Int): String {
    val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
    val sb = StringBuilder(normalized.length.coerceAtMost(maxLen))
    for (ch in normalized) {
        if (ch == '\n' || (ch >= ' ' && ch != '\u007F')) {
            sb.append(ch)
        }
    }
    return sb.toString().trim().take(maxLen)
}

private fun cleanHex(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    return normalizeHexOrNull(raw) ?: ""
}

private fun sanitizeCategory(raw: String?): String {
    val upper = raw.orEmpty().trim().uppercase(Locale.US)
    return if (upper in ALLOWED_ANNOUNCEMENT_CATEGORIES) upper else "PENGUMUMAN"
}

private fun finiteDouble(value: Double?, fallback: Double): Double =
    if (value != null && value.isFinite()) value else fallback

private fun finiteFloat(value: Float?, fallback: Float): Float =
    if (value != null && value.isFinite()) value else fallback

private inline fun <reified T : Enum<T>> enumOrDefault(value: String?, default: T): T {
    if (value.isNullOrBlank()) return default
    return runCatching { enumValueOf<T>(value.trim()) }.getOrDefault(default)
}
