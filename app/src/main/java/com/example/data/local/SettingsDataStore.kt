package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

private val Context.masajidunDataStore: DataStore<Preferences> by preferencesDataStore(name = "masajidun_prefs")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val MOSQUE_NAME = stringPreferencesKey("mosque_name")
        val MOSQUE_ADDRESS = stringPreferencesKey("mosque_address")
        val MOSQUE_LOCATION_LABEL = stringPreferencesKey("mosque_location_label")
        val LOCATION_INPUT_MODE = stringPreferencesKey("location_input_mode")
        val SELECTED_CITY_NAME = stringPreferencesKey("selected_city_name")
        val SELECTED_COUNTRY_NAME = stringPreferencesKey("selected_country_name")
        val USE_CITY_ENDPOINT = booleanPreferencesKey("use_city_endpoint")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TIMEZONE = stringPreferencesKey("timezone")
        val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
        val ASR_SCHOOL = stringPreferencesKey("asr_school")
        val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
        val AUTO_SYNC_INTERVAL_HOURS = intPreferencesKey("auto_sync_interval_hours")
        val LOGO_URI = stringPreferencesKey("logo_uri")
        val BACKGROUND_IMAGE_URI = stringPreferencesKey("background_image_uri")
        val THEME = stringPreferencesKey("theme")
        val CUSTOM_BG_TOP_HEX = stringPreferencesKey("custom_bg_top_hex")
        val CUSTOM_BG_BOTTOM_HEX = stringPreferencesKey("custom_bg_bottom_hex")
        val CUSTOM_ORNAMENT_HEX = stringPreferencesKey("custom_ornament_hex")
        val CUSTOM_ACCENT_HEX = stringPreferencesKey("custom_accent_hex")
        val BACKGROUND_GRADIENT_STYLE = stringPreferencesKey("background_gradient_style")
        val SHOW_BACKDROP_TEXTURE = booleanPreferencesKey("show_backdrop_texture")
        val AMBIENT_GLOW_ENABLED = booleanPreferencesKey("ambient_glow_enabled")
        val BACKGROUND_IMAGE_DIM = floatPreferencesKey("background_image_dim")
        val ORNAMENT_STYLE = stringPreferencesKey("ornament_style")
        val ORNAMENT_FRAME_STYLE = stringPreferencesKey("ornament_frame_style")
        val ORNAMENT_SCALE = stringPreferencesKey("ornament_scale")
        val ORNAMENT_ANIMATION_ENABLED = booleanPreferencesKey("ornament_animation_enabled")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val LAYOUT_PRESET = stringPreferencesKey("layout_preset")
        val PATTERN_OPACITY = floatPreferencesKey("pattern_opacity")
        val AZAN_DURATION_SEC = intPreferencesKey("azan_duration_sec")
        val IQAMAH_SUBUH = intPreferencesKey("iqamah_subuh")
        val IQAMAH_DZUHUR = intPreferencesKey("iqamah_dzuhur")
        val IQAMAH_ASHAR = intPreferencesKey("iqamah_ashar")
        val IQAMAH_MAGHRIB = intPreferencesKey("iqamah_maghrib")
        val IQAMAH_ISYA = intPreferencesKey("iqamah_isya")
        val SHOLAT_DURATION_MIN = intPreferencesKey("sholat_duration_min")
        val AUTO_PRAYER_MODE = booleanPreferencesKey("auto_prayer_mode")
        val AUTO_JUMAT_MODE = booleanPreferencesKey("auto_jumat_mode")
        val ALERT_SOUND_ENABLED = booleanPreferencesKey("alert_sound_enabled")
        val ALERT_BLINK_ENABLED = booleanPreferencesKey("alert_blink_enabled")
        val IQAMAH_FINAL_BEEP_ENABLED = booleanPreferencesKey("iqamah_final_beep_enabled")
        val IQAMAH_WARNING_SECONDS = intPreferencesKey("iqamah_warning_seconds")
        val PRE_AZAN_ALERT_ENABLED = booleanPreferencesKey("pre_azan_alert_enabled")
        val ALERT_TONE_TYPE = stringPreferencesKey("alert_tone_type")
        val HIJRI_ADJUSTMENT = intPreferencesKey("hijri_adjustment")
        val MANUAL_HIJRI = stringPreferencesKey("manual_hijri")
        val JUMAT_KHATIB = stringPreferencesKey("jumat_khatib")
        val JUMAT_IMAM = stringPreferencesKey("jumat_imam")
        val JUMAT_MUADZIN = stringPreferencesKey("jumat_muadzin")
        val JUMAT_TOPIC = stringPreferencesKey("jumat_topic")
        val RUNNING_TEXT_SPEED = floatPreferencesKey("running_text_speed")
        val RUNNING_TEXT_ENABLED = booleanPreferencesKey("running_text_enabled")
        val RUNNING_TEXT_BG_HEX = stringPreferencesKey("running_text_bg_hex")
        val RUNNING_TEXT_COLOR_HEX = stringPreferencesKey("running_text_color_hex")
        val RUNNING_TEXT_BADGE_HEX = stringPreferencesKey("running_text_badge_hex")
        val RUNNING_TEXT_BORDER_HEX = stringPreferencesKey("running_text_border_hex")
        val RUNNING_TEXT_BADGE_LABEL = stringPreferencesKey("running_text_badge_label")
        val RUNNING_TEXT_SEPARATOR = stringPreferencesKey("running_text_separator")
        val RUNNING_TEXT_FONT_SIZE_SP = intPreferencesKey("running_text_font_size_sp")
        val RUNNING_TEXT_BOLD = booleanPreferencesKey("running_text_bold")
        val SHOW_ISLAMIC_INSIGHTS = booleanPreferencesKey("show_islamic_insights")
        val SHOW_SECONDS = booleanPreferencesKey("show_seconds")
        val SHOW_TERBIT_TIME = booleanPreferencesKey("show_terbit_time")
        val FULLSCREEN_DEFAULT = booleanPreferencesKey("fullscreen_default")
        val IHTIYAT_SUBUH = intPreferencesKey("ihtiyat_subuh")
        val IHTIYAT_DZUHUR = intPreferencesKey("ihtiyat_dzuhur")
        val IHTIYAT_ASHAR = intPreferencesKey("ihtiyat_ashar")
        val IHTIYAT_MAGHRIB = intPreferencesKey("ihtiyat_maghrib")
        val IHTIYAT_ISYA = intPreferencesKey("ihtiyat_isya")
        val ADMIN_PASSWORD_HASH = stringPreferencesKey("admin_password_hash")
        val ADMIN_PASSWORD_SALT = stringPreferencesKey("admin_password_salt")
        val UI_STYLE_MIGRATION_VERSION = intPreferencesKey("ui_style_migration_version")
    }

    val settingsFlow: Flow<MosqueSettings> = context.masajidunDataStore.data.map { prefs ->
        val defaults = MosqueSettings()
        MosqueSettings(
            mosqueName = prefs[Keys.MOSQUE_NAME] ?: defaults.mosqueName,
            mosqueAddress = prefs[Keys.MOSQUE_ADDRESS] ?: defaults.mosqueAddress,
            mosqueLocationLabel = prefs[Keys.MOSQUE_LOCATION_LABEL] ?: defaults.mosqueLocationLabel,
            locationInputMode = enumValueOrDefault(prefs[Keys.LOCATION_INPUT_MODE], defaults.locationInputMode),
            selectedCityName = prefs[Keys.SELECTED_CITY_NAME] ?: defaults.selectedCityName,
            selectedCountryName = prefs[Keys.SELECTED_COUNTRY_NAME] ?: defaults.selectedCountryName,
            useCityEndpoint = prefs[Keys.USE_CITY_ENDPOINT] ?: defaults.useCityEndpoint,
            latitude = prefs[Keys.LATITUDE] ?: defaults.latitude,
            longitude = prefs[Keys.LONGITUDE] ?: defaults.longitude,
            timezone = enumValueOrDefault(prefs[Keys.TIMEZONE], defaults.timezone),
            calculationMethod = enumValueOrDefault(prefs[Keys.CALCULATION_METHOD], defaults.calculationMethod),
            asrSchool = enumValueOrDefault(prefs[Keys.ASR_SCHOOL], defaults.asrSchool),
            autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: defaults.autoSyncEnabled,
            autoSyncIntervalHours = (prefs[Keys.AUTO_SYNC_INTERVAL_HOURS] ?: defaults.autoSyncIntervalHours).coerceIn(1, 24),
            logoUri = prefs[Keys.LOGO_URI] ?: defaults.logoUri,
            backgroundImageUri = prefs[Keys.BACKGROUND_IMAGE_URI] ?: defaults.backgroundImageUri,
            theme = enumValueOrDefault(prefs[Keys.THEME], defaults.theme),
            customBgTopHex = prefs[Keys.CUSTOM_BG_TOP_HEX] ?: defaults.customBgTopHex,
            customBgBottomHex = prefs[Keys.CUSTOM_BG_BOTTOM_HEX] ?: defaults.customBgBottomHex,
            customOrnamentHex = prefs[Keys.CUSTOM_ORNAMENT_HEX] ?: defaults.customOrnamentHex,
            customAccentHex = prefs[Keys.CUSTOM_ACCENT_HEX] ?: defaults.customAccentHex,
            backgroundGradientStyle = enumValueOrDefault(prefs[Keys.BACKGROUND_GRADIENT_STYLE], defaults.backgroundGradientStyle),
            showBackdropTexture = prefs[Keys.SHOW_BACKDROP_TEXTURE] ?: defaults.showBackdropTexture,
            ambientGlowEnabled = prefs[Keys.AMBIENT_GLOW_ENABLED] ?: defaults.ambientGlowEnabled,
            backgroundImageDim = (prefs[Keys.BACKGROUND_IMAGE_DIM] ?: defaults.backgroundImageDim).coerceIn(0.25f, 0.90f),
            ornamentStyle = enumValueOrDefault(prefs[Keys.ORNAMENT_STYLE], defaults.ornamentStyle),
            ornamentFrameStyle = enumValueOrDefault(prefs[Keys.ORNAMENT_FRAME_STYLE], defaults.ornamentFrameStyle),
            ornamentScale = enumValueOrDefault(prefs[Keys.ORNAMENT_SCALE], defaults.ornamentScale),
            ornamentAnimationEnabled = prefs[Keys.ORNAMENT_ANIMATION_ENABLED] ?: defaults.ornamentAnimationEnabled,
            clockStyle = enumValueOrDefault(prefs[Keys.CLOCK_STYLE], defaults.clockStyle),
            fontScale = enumValueOrDefault(prefs[Keys.FONT_SCALE], defaults.fontScale),
            layoutPreset = enumValueOrDefault(prefs[Keys.LAYOUT_PRESET], defaults.layoutPreset),
            patternOpacity = (prefs[Keys.PATTERN_OPACITY] ?: defaults.patternOpacity).coerceIn(0f, 0.85f),
            azanDurationSeconds = prefs[Keys.AZAN_DURATION_SEC] ?: defaults.azanDurationSeconds,
            iqamahSubuhMinutes = prefs[Keys.IQAMAH_SUBUH] ?: defaults.iqamahSubuhMinutes,
            iqamahDzuhurMinutes = prefs[Keys.IQAMAH_DZUHUR] ?: defaults.iqamahDzuhurMinutes,
            iqamahAsharMinutes = prefs[Keys.IQAMAH_ASHAR] ?: defaults.iqamahAsharMinutes,
            iqamahMaghribMinutes = prefs[Keys.IQAMAH_MAGHRIB] ?: defaults.iqamahMaghribMinutes,
            iqamahIsyaMinutes = prefs[Keys.IQAMAH_ISYA] ?: defaults.iqamahIsyaMinutes,
            sholatDurationMinutes = prefs[Keys.SHOLAT_DURATION_MIN] ?: defaults.sholatDurationMinutes,
            autoPrayerModeEnabled = prefs[Keys.AUTO_PRAYER_MODE] ?: defaults.autoPrayerModeEnabled,
            autoJumatModeEnabled = prefs[Keys.AUTO_JUMAT_MODE] ?: defaults.autoJumatModeEnabled,
            alertSoundEnabled = prefs[Keys.ALERT_SOUND_ENABLED] ?: defaults.alertSoundEnabled,
            alertBlinkEnabled = prefs[Keys.ALERT_BLINK_ENABLED] ?: defaults.alertBlinkEnabled,
            iqamahFinalBeepEnabled = prefs[Keys.IQAMAH_FINAL_BEEP_ENABLED] ?: defaults.iqamahFinalBeepEnabled,
            iqamahWarningSeconds = prefs[Keys.IQAMAH_WARNING_SECONDS] ?: defaults.iqamahWarningSeconds,
            preAzanAlertEnabled = prefs[Keys.PRE_AZAN_ALERT_ENABLED] ?: defaults.preAzanAlertEnabled,
            alertToneType = enumValueOrDefault(prefs[Keys.ALERT_TONE_TYPE], defaults.alertToneType),
            hijriAdjustmentDays = prefs[Keys.HIJRI_ADJUSTMENT] ?: defaults.hijriAdjustmentDays,
            manualHijriOverride = prefs[Keys.MANUAL_HIJRI] ?: defaults.manualHijriOverride,
            jumatKhatib = prefs[Keys.JUMAT_KHATIB] ?: defaults.jumatKhatib,
            jumatImam = prefs[Keys.JUMAT_IMAM] ?: defaults.jumatImam,
            jumatMuadzin = prefs[Keys.JUMAT_MUADZIN] ?: defaults.jumatMuadzin,
            jumatTopic = prefs[Keys.JUMAT_TOPIC] ?: defaults.jumatTopic,
            runningTextSpeed = prefs[Keys.RUNNING_TEXT_SPEED] ?: defaults.runningTextSpeed,
            runningTextEnabled = prefs[Keys.RUNNING_TEXT_ENABLED] ?: defaults.runningTextEnabled,
            runningTextBgHex = prefs[Keys.RUNNING_TEXT_BG_HEX] ?: defaults.runningTextBgHex,
            runningTextColorHex = prefs[Keys.RUNNING_TEXT_COLOR_HEX] ?: defaults.runningTextColorHex,
            runningTextBadgeHex = prefs[Keys.RUNNING_TEXT_BADGE_HEX] ?: defaults.runningTextBadgeHex,
            runningTextBorderHex = prefs[Keys.RUNNING_TEXT_BORDER_HEX] ?: defaults.runningTextBorderHex,
            runningTextBadgeLabel = prefs[Keys.RUNNING_TEXT_BADGE_LABEL] ?: defaults.runningTextBadgeLabel,
            runningTextSeparator = prefs[Keys.RUNNING_TEXT_SEPARATOR] ?: defaults.runningTextSeparator,
            runningTextFontSizeSp = prefs[Keys.RUNNING_TEXT_FONT_SIZE_SP] ?: defaults.runningTextFontSizeSp,
            runningTextBold = prefs[Keys.RUNNING_TEXT_BOLD] ?: defaults.runningTextBold,
            showIslamicInsights = prefs[Keys.SHOW_ISLAMIC_INSIGHTS] ?: defaults.showIslamicInsights,
            showSeconds = prefs[Keys.SHOW_SECONDS] ?: defaults.showSeconds,
            showTerbitTime = prefs[Keys.SHOW_TERBIT_TIME] ?: defaults.showTerbitTime,
            fullscreenByDefault = prefs[Keys.FULLSCREEN_DEFAULT] ?: defaults.fullscreenByDefault,
            ihtiyatSubuh = prefs[Keys.IHTIYAT_SUBUH] ?: defaults.ihtiyatSubuh,
            ihtiyatDzuhur = prefs[Keys.IHTIYAT_DZUHUR] ?: defaults.ihtiyatDzuhur,
            ihtiyatAshar = prefs[Keys.IHTIYAT_ASHAR] ?: defaults.ihtiyatAshar,
            ihtiyatMaghrib = prefs[Keys.IHTIYAT_MAGHRIB] ?: defaults.ihtiyatMaghrib,
            ihtiyatIsya = prefs[Keys.IHTIYAT_ISYA] ?: defaults.ihtiyatIsya
        )
    }

    suspend fun updateSettings(transform: (MosqueSettings) -> MosqueSettings) {
        val current = settingsFlow.first()
        val updated = transform(current)
        context.masajidunDataStore.edit { prefs ->
            prefs[Keys.MOSQUE_NAME] = updated.mosqueName
            prefs[Keys.MOSQUE_ADDRESS] = updated.mosqueAddress
            prefs[Keys.MOSQUE_LOCATION_LABEL] = updated.mosqueLocationLabel
            prefs[Keys.LOCATION_INPUT_MODE] = updated.locationInputMode.name
            prefs[Keys.SELECTED_CITY_NAME] = updated.selectedCityName
            prefs[Keys.SELECTED_COUNTRY_NAME] = updated.selectedCountryName
            prefs[Keys.USE_CITY_ENDPOINT] = updated.useCityEndpoint
            prefs[Keys.LATITUDE] = updated.latitude
            prefs[Keys.LONGITUDE] = updated.longitude
            prefs[Keys.TIMEZONE] = updated.timezone.name
            prefs[Keys.CALCULATION_METHOD] = updated.calculationMethod.name
            prefs[Keys.ASR_SCHOOL] = updated.asrSchool.name
            prefs[Keys.AUTO_SYNC_ENABLED] = updated.autoSyncEnabled
            prefs[Keys.AUTO_SYNC_INTERVAL_HOURS] = updated.autoSyncIntervalHours.coerceIn(1, 24)
            prefs[Keys.LOGO_URI] = updated.logoUri
            prefs[Keys.BACKGROUND_IMAGE_URI] = updated.backgroundImageUri
            prefs[Keys.THEME] = updated.theme.name
            prefs[Keys.CUSTOM_BG_TOP_HEX] = updated.customBgTopHex
            prefs[Keys.CUSTOM_BG_BOTTOM_HEX] = updated.customBgBottomHex
            prefs[Keys.CUSTOM_ORNAMENT_HEX] = updated.customOrnamentHex
            prefs[Keys.CUSTOM_ACCENT_HEX] = updated.customAccentHex
            prefs[Keys.BACKGROUND_GRADIENT_STYLE] = updated.backgroundGradientStyle.name
            prefs[Keys.SHOW_BACKDROP_TEXTURE] = updated.showBackdropTexture
            prefs[Keys.AMBIENT_GLOW_ENABLED] = updated.ambientGlowEnabled
            prefs[Keys.BACKGROUND_IMAGE_DIM] = updated.backgroundImageDim.coerceIn(0.25f, 0.90f)
            prefs[Keys.ORNAMENT_STYLE] = updated.ornamentStyle.name
            prefs[Keys.ORNAMENT_FRAME_STYLE] = updated.ornamentFrameStyle.name
            prefs[Keys.ORNAMENT_SCALE] = updated.ornamentScale.name
            prefs[Keys.ORNAMENT_ANIMATION_ENABLED] = updated.ornamentAnimationEnabled
            prefs[Keys.CLOCK_STYLE] = updated.clockStyle.name
            prefs[Keys.FONT_SCALE] = updated.fontScale.name
            prefs[Keys.LAYOUT_PRESET] = updated.layoutPreset.name
            prefs[Keys.PATTERN_OPACITY] = updated.patternOpacity.coerceIn(0f, 0.85f)
            prefs[Keys.AZAN_DURATION_SEC] = updated.azanDurationSeconds
            prefs[Keys.IQAMAH_SUBUH] = updated.iqamahSubuhMinutes
            prefs[Keys.IQAMAH_DZUHUR] = updated.iqamahDzuhurMinutes
            prefs[Keys.IQAMAH_ASHAR] = updated.iqamahAsharMinutes
            prefs[Keys.IQAMAH_MAGHRIB] = updated.iqamahMaghribMinutes
            prefs[Keys.IQAMAH_ISYA] = updated.iqamahIsyaMinutes
            prefs[Keys.SHOLAT_DURATION_MIN] = updated.sholatDurationMinutes
            prefs[Keys.AUTO_PRAYER_MODE] = updated.autoPrayerModeEnabled
            prefs[Keys.AUTO_JUMAT_MODE] = updated.autoJumatModeEnabled
            prefs[Keys.ALERT_SOUND_ENABLED] = updated.alertSoundEnabled
            prefs[Keys.ALERT_BLINK_ENABLED] = updated.alertBlinkEnabled
            prefs[Keys.IQAMAH_FINAL_BEEP_ENABLED] = updated.iqamahFinalBeepEnabled
            prefs[Keys.IQAMAH_WARNING_SECONDS] = updated.iqamahWarningSeconds
            prefs[Keys.PRE_AZAN_ALERT_ENABLED] = updated.preAzanAlertEnabled
            prefs[Keys.ALERT_TONE_TYPE] = updated.alertToneType.name
            prefs[Keys.HIJRI_ADJUSTMENT] = updated.hijriAdjustmentDays
            prefs[Keys.MANUAL_HIJRI] = updated.manualHijriOverride
            prefs[Keys.JUMAT_KHATIB] = updated.jumatKhatib
            prefs[Keys.JUMAT_IMAM] = updated.jumatImam
            prefs[Keys.JUMAT_MUADZIN] = updated.jumatMuadzin
            prefs[Keys.JUMAT_TOPIC] = updated.jumatTopic
            prefs[Keys.RUNNING_TEXT_SPEED] = updated.runningTextSpeed
            prefs[Keys.RUNNING_TEXT_ENABLED] = updated.runningTextEnabled
            prefs[Keys.RUNNING_TEXT_BG_HEX] = updated.runningTextBgHex
            prefs[Keys.RUNNING_TEXT_COLOR_HEX] = updated.runningTextColorHex
            prefs[Keys.RUNNING_TEXT_BADGE_HEX] = updated.runningTextBadgeHex
            prefs[Keys.RUNNING_TEXT_BORDER_HEX] = updated.runningTextBorderHex
            prefs[Keys.RUNNING_TEXT_BADGE_LABEL] = updated.runningTextBadgeLabel
            prefs[Keys.RUNNING_TEXT_SEPARATOR] = updated.runningTextSeparator
            prefs[Keys.RUNNING_TEXT_FONT_SIZE_SP] = updated.runningTextFontSizeSp
            prefs[Keys.RUNNING_TEXT_BOLD] = updated.runningTextBold
            prefs[Keys.SHOW_ISLAMIC_INSIGHTS] = updated.showIslamicInsights
            prefs[Keys.SHOW_SECONDS] = updated.showSeconds
            prefs[Keys.SHOW_TERBIT_TIME] = updated.showTerbitTime
            prefs[Keys.FULLSCREEN_DEFAULT] = updated.fullscreenByDefault
            prefs[Keys.IHTIYAT_SUBUH] = updated.ihtiyatSubuh
            prefs[Keys.IHTIYAT_DZUHUR] = updated.ihtiyatDzuhur
            prefs[Keys.IHTIYAT_ASHAR] = updated.ihtiyatAshar
            prefs[Keys.IHTIYAT_MAGHRIB] = updated.ihtiyatMaghrib
            prefs[Keys.IHTIYAT_ISYA] = updated.ihtiyatIsya
        }
    }

    suspend fun migrateLegacyUiDefaultsIfNeeded() {
        val defaults = MosqueSettings()
        context.masajidunDataStore.edit { prefs ->
            val currentVersion = prefs[Keys.UI_STYLE_MIGRATION_VERSION] ?: 0
            if (currentVersion >= 1) return@edit

            val hasCustomHex = !prefs[Keys.CUSTOM_BG_TOP_HEX].isNullOrBlank() ||
                !prefs[Keys.CUSTOM_BG_BOTTOM_HEX].isNullOrBlank()
            val hasCustomPhoto = !prefs[Keys.BACKGROUND_IMAGE_URI].isNullOrBlank()

            if (prefs[Keys.CLOCK_STYLE] == ClockStyle.DIGITAL_LED.name) {
                prefs[Keys.CLOCK_STYLE] = defaults.clockStyle.name
            }
            if (!hasCustomHex) {
                if (prefs[Keys.ORNAMENT_FRAME_STYLE] == OrnamentFrameStyle.MIHRAB_ARCH.name) {
                    prefs[Keys.ORNAMENT_FRAME_STYLE] = defaults.ornamentFrameStyle.name
                }
                if (prefs[Keys.ORNAMENT_STYLE] == com.example.data.model.IslamicOrnamentStyle.OCTAGRAM_CORNERS.name) {
                    prefs[Keys.ORNAMENT_STYLE] = defaults.ornamentStyle.name
                }
                val savedOpacity = prefs[Keys.PATTERN_OPACITY]
                if (savedOpacity != null && savedOpacity >= 0.14f) {
                    prefs[Keys.PATTERN_OPACITY] = defaults.patternOpacity
                }
                if (!hasCustomPhoto) {
                    prefs[Keys.SHOW_BACKDROP_TEXTURE] = true
                }
            }
            prefs[Keys.UI_STYLE_MIGRATION_VERSION] = 1
        }
    }

    suspend fun ensureDefaultAdminPassword() {
        val prefs = context.masajidunDataStore.data.first()
        if (prefs[Keys.ADMIN_PASSWORD_HASH].isNullOrBlank()) {
            setAdminPassword("masajidun123")
        }
    }

    suspend fun verifyAdminPassword(candidate: String): Boolean {
        ensureDefaultAdminPassword()
        val prefs = context.masajidunDataStore.data.first()
        val storedHash = prefs[Keys.ADMIN_PASSWORD_HASH] ?: return false
        val salt = prefs[Keys.ADMIN_PASSWORD_SALT] ?: return false
        return hashPassword(candidate, salt) == storedHash
    }

    suspend fun setAdminPassword(newPassword: String) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val salt = Base64.getEncoder().encodeToString(saltBytes)
        val hash = hashPassword(newPassword, salt)
        context.masajidunDataStore.edit { prefs ->
            prefs[Keys.ADMIN_PASSWORD_SALT] = salt
            prefs[Keys.ADMIN_PASSWORD_HASH] = hash
        }
    }

    private fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(value: String?, default: T): T {
        if (value == null) return default
        return runCatching { enumValueOf<T>(value) }.getOrDefault(default)
    }
}
