package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AlertToneType
import com.example.data.model.MosqueSettings
import com.example.ui.theme.LocalMasajidunPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IqamahSettingsScreen(
    settings: MosqueSettings,
    onBack: () -> Unit,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit,
    onTestAlertTone: (AlertToneType) -> Unit,
    onSimulateOnDashboard: () -> Unit,
    onTestIqamahPreview: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var azanSec by remember(settings.azanDurationSeconds) { mutableIntStateOf(settings.azanDurationSeconds) }
    var iqSubuh by remember(settings.iqamahSubuhMinutes) { mutableIntStateOf(settings.iqamahSubuhMinutes) }
    var iqDzuhur by remember(settings.iqamahDzuhurMinutes) { mutableIntStateOf(settings.iqamahDzuhurMinutes) }
    var iqAshar by remember(settings.iqamahAsharMinutes) { mutableIntStateOf(settings.iqamahAsharMinutes) }
    var iqMaghrib by remember(settings.iqamahMaghribMinutes) { mutableIntStateOf(settings.iqamahMaghribMinutes) }
    var iqIsya by remember(settings.iqamahIsyaMinutes) { mutableIntStateOf(settings.iqamahIsyaMinutes) }
    var sholatMin by remember(settings.sholatDurationMinutes) { mutableIntStateOf(settings.sholatDurationMinutes) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    AdminScaffold(
        title = "Pengaturan Iqamah & Sholat",
        subtitle = "Jeda hitung mundur, bunyi alarm, dan kedipan panel utama",
        onBack = onBack
    ) {
        if (savedMsg != null) {
            Text(savedMsg!!, color = palette.statusOnline, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        AdminSectionCard("Otomatisasi Mode Masjid") {
            AdminSwitchRow(
                title = "Aktifkan Transisi Otomatis Azan -> Iqamah -> Sholat",
                subtitle = "Jam otomatis beralih mode saat waktu azan tiba",
                checked = settings.autoPrayerModeEnabled,
                testTag = "toggle_auto_prayer_mode",
                onCheckedChange = { v -> onSaveSettings { it.copy(autoPrayerModeEnabled = v) } }
            )
            AdminSwitchRow(
                title = "Aktifkan Mode Jumat Otomatis",
                subtitle = "Menampilkan informasi Khutbah Jumat setiap hari Jumat saat Dzuhur",
                checked = settings.autoJumatModeEnabled,
                testTag = "toggle_auto_jumat_mode",
                onCheckedChange = { v -> onSaveSettings { it.copy(autoJumatModeEnabled = v) } }
            )
        }

        AdminSectionCard(
            title = "Notifikasi Bunyi & Kedipan Panel Utama",
            description = "Berbunyi atau berkedip otomatis saat waktu salat tiba dan akhir hitung mundur iqamah"
        ) {
            AdminSwitchRow(
                title = "Bunyi Alarm Azan & Iqamah",
                subtitle = "Memutar nada saat azan tiba, saat hitung mundur dimulai, dan saat iqamah berbunyi",
                checked = settings.alertSoundEnabled,
                testTag = "toggle_alert_sound",
                onCheckedChange = { v -> onSaveSettings { it.copy(alertSoundEnabled = v) } }
            )
            AdminSwitchRow(
                title = "Kedipan Visual di Panel Utama",
                subtitle = "Bingkai layar dan kartu hitung mundur berkedip halus saat azan & menjelang iqamah",
                checked = settings.alertBlinkEnabled,
                testTag = "toggle_alert_blink",
                onCheckedChange = { v -> onSaveSettings { it.copy(alertBlinkEnabled = v) } }
            )
            AdminSwitchRow(
                title = "Bunyi Hitung Mundur Akhir Iqamah",
                subtitle = "Bunyi bip tiap detik pada detik-detik terakhir sebelum iqamah",
                checked = settings.iqamahFinalBeepEnabled,
                testTag = "toggle_iqamah_final_beep",
                onCheckedChange = { v -> onSaveSettings { it.copy(iqamahFinalBeepEnabled = v) } }
            )
            AdminSwitchRow(
                title = "Peringatan Menjelang Azan (10 dtk)",
                subtitle = "Kartu salat berkedip 10 detik dan berbunyi lembut 5 detik sebelum azan tiba",
                checked = settings.preAzanAlertEnabled,
                testTag = "toggle_pre_azan_alert",
                onCheckedChange = { v -> onSaveSettings { it.copy(preAzanAlertEnabled = v) } }
            )
            MinuteStepperRow(
                label = "Durasi Peringatan Akhir Iqamah",
                value = settings.iqamahWarningSeconds.coerceIn(5, 30),
                range = 5..30,
                step = 5,
                unit = "dtk",
                testTagPrefix = "iqamah_warning_sec"
            ) { v ->
                onSaveSettings { it.copy(iqamahWarningSeconds = v) }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Jenis Nada Peringatan",
                color = palette.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AlertToneType.entries.forEach { tone ->
                    FilterChip(
                        selected = settings.alertToneType == tone,
                        onClick = { onSaveSettings { it.copy(alertToneType = tone) } },
                        label = { Text(tone.label, fontSize = 13.sp) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("tone_${tone.name.lowercase()}")
                    )
                }
            }
            Text(
                text = settings.alertToneType.description,
                color = palette.textSecondary,
                fontSize = 12.sp
            )
            OutlinedButton(
                onClick = { onTestAlertTone(settings.alertToneType) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("test_alert_tone_button")
            ) {
                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = palette.goldAccent)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_test_alert_tone),
                    color = palette.goldAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        AdminSectionCard("Durasi Notifikasi Azan & Mode Sholat") {
            MinuteStepperRow("Durasi Layar Azan (detik)", azanSec, 0..240, step = 15, unit = "dtk") { azanSec = it }
            if (azanSec == 0) {
                Text(
                    text = "0 dtk: saat waktu salat tiba langsung masuk hitung mundur iqamah.",
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
            MinuteStepperRow("Durasi Mode Sholat (menit)", sholatMin, 5..30, step = 1, unit = "mnt") { sholatMin = it }
        }

        AdminSectionCard("Jeda Hitung Mundur Iqamah per Waktu Salat") {
            MinuteStepperRow("Iqamah Subuh", iqSubuh, 1..30, unit = "mnt") { iqSubuh = it }
            MinuteStepperRow("Iqamah Dzuhur", iqDzuhur, 1..30, unit = "mnt") { iqDzuhur = it }
            MinuteStepperRow("Iqamah Ashar", iqAshar, 1..30, unit = "mnt") { iqAshar = it }
            MinuteStepperRow("Iqamah Maghrib", iqMaghrib, 1..30, unit = "mnt") { iqMaghrib = it }
            MinuteStepperRow("Iqamah Isya", iqIsya, 1..30, unit = "mnt") { iqIsya = it }
        }

        Button(
            onClick = {
                onSaveSettings {
                    it.copy(
                        azanDurationSeconds = azanSec,
                        iqamahSubuhMinutes = iqSubuh,
                        iqamahDzuhurMinutes = iqDzuhur,
                        iqamahAsharMinutes = iqAshar,
                        iqamahMaghribMinutes = iqMaghrib,
                        iqamahIsyaMinutes = iqIsya,
                        sholatDurationMinutes = sholatMin
                    )
                }
                savedMsg = "Pengaturan Iqamah & Sholat berhasil disimpan."
            },
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("save_iqamah_settings")
        ) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Simpan Pengaturan Iqamah", fontWeight = FontWeight.Bold)
        }

        Button(
            onClick = onSimulateOnDashboard,
            colors = ButtonDefaults.buttonColors(containerColor = palette.goldAccent, contentColor = palette.onPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("simulate_azan_iqamah_dashboard_button")
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.action_simulate_on_dashboard), fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
            onClick = onTestIqamahPreview,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("test_iqamah_preview_button")
        ) {
            Text("Uji Hitung Mundur Iqamah di Preview TV", color = palette.goldAccent, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun MinuteStepperRow(
    label: String,
    value: Int,
    range: IntRange,
    step: Int = 1,
    unit: String = "mnt",
    testTagPrefix: String? = null,
    onValueChange: (Int) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = palette.textPrimary, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onValueChange((value - step).coerceIn(range)) },
                enabled = value > range.first,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .widthIn(min = 48.dp)
                    .heightIn(min = 48.dp)
                    .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_minus") else Modifier)
            ) { Text("-") }
            Text(
                text = "$value $unit",
                color = palette.goldAccent,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
            OutlinedButton(
                onClick = { onValueChange((value + step).coerceIn(range)) },
                enabled = value < range.last,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .widthIn(min = 48.dp)
                    .heightIn(min = 48.dp)
                    .then(if (testTagPrefix != null) Modifier.testTag("${testTagPrefix}_plus") else Modifier)
            ) { Text("+") }
        }
    }
}
