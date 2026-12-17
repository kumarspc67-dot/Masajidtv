package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.MosqueSettings
import com.example.ui.components.MosqueLogoAvatar
import com.example.ui.theme.LocalMasajidunPalette

@Composable
fun MosqueSettingsScreen(
    settings: MosqueSettings,
    onBack: () -> Unit,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit,
    onPickLogo: (Uri) -> Unit,
    onPickBackground: (Uri) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var name by remember(settings.mosqueName) { mutableStateOf(settings.mosqueName) }
    var address by remember(settings.mosqueAddress) { mutableStateOf(settings.mosqueAddress) }
    var locationLabel by remember(settings.mosqueLocationLabel) { mutableStateOf(settings.mosqueLocationLabel) }
    var hijriAdj by remember(settings.hijriAdjustmentDays) { mutableIntStateOf(settings.hijriAdjustmentDays) }
    var manualHijri by remember(settings.manualHijriOverride) { mutableStateOf(settings.manualHijriOverride) }
    var jumatKhatib by remember(settings.jumatKhatib) { mutableStateOf(settings.jumatKhatib) }
    var jumatImam by remember(settings.jumatImam) { mutableStateOf(settings.jumatImam) }
    var jumatMuadzin by remember(settings.jumatMuadzin) { mutableStateOf(settings.jumatMuadzin) }
    var jumatTopic by remember(settings.jumatTopic) { mutableStateOf(settings.jumatTopic) }

    var savedBanner by remember { mutableStateOf<String?>(null) }

    // Android Photo Picker (Zero storage permission required, Play Policy compliant)
    val logoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickLogo(uri)
    }

    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) onPickBackground(uri)
    }

    AdminScaffold(
        title = "Pengaturan Masjid",
        subtitle = "Identitas, Media, Kalender Hijriah & Jadwal Jumat",
        onBack = onBack
    ) {
        if (savedBanner != null) {
            Text(savedBanner!!, color = palette.statusOnline, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        AdminSectionCard("Identitas Masjid") {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Nama Masjid") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_mosque_name")
            )
            OutlinedTextField(
                value = locationLabel,
                onValueChange = { locationLabel = it },
                label = { Text("Kota / Wilayah") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("input_mosque_location")
            )
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Alamat Lengkap Masjid") },
                modifier = Modifier.fillMaxWidth().testTag("input_mosque_address")
            )
        }

        AdminSectionCard("Logo Masjid & Gambar Background") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MosqueLogoAvatar(logoUri = settings.logoUri, size = 56.dp)
                Button(
                    onClick = {
                        logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.testTag("pick_logo_button")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Unggah Logo")
                }
                if (settings.logoUri.isNotBlank()) {
                    OutlinedButton(onClick = { onSaveSettings { it.copy(logoUri = "") } }) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Reset Logo")
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.weight(1f).testTag("pick_bg_button")
                ) {
                    Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (settings.backgroundImageUri.isBlank()) "Unggah Background" else "Ganti Background")
                }
                if (settings.backgroundImageUri.isNotBlank()) {
                    OutlinedButton(onClick = { onSaveSettings { it.copy(backgroundImageUri = "") } }) {
                        Text("Reset")
                    }
                }
            }
        }

        AdminSectionCard(
            title = "Pengaturan Tanggal Hijriah",
            description = "Koreksi rukyatul hilal (-2 s.d. +2 hari) atau isi manual jika diperlukan."
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(onClick = { if (hijriAdj > -2) hijriAdj-- }) { Text("-1 Hari") }
                Text("Koreksi: ${if (hijriAdj >= 0) "+$hijriAdj" else "$hijriAdj"} hari", color = palette.goldAccent, fontWeight = FontWeight.Bold)
                OutlinedButton(onClick = { if (hijriAdj < 2) hijriAdj++ }) { Text("+1 Hari") }
            }
            OutlinedTextField(
                value = manualHijri,
                onValueChange = { manualHijri = it },
                label = { Text("Override Manual Tanggal Hijriah (opsional)") },
                placeholder = { Text("Kosongkan untuk tanggal otomatis terverifikasi") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        AdminSectionCard("Petugas & Tema Khutbah Jumat") {
            OutlinedTextField(value = jumatKhatib, onValueChange = { jumatKhatib = it }, label = { Text("Khatib") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = jumatImam, onValueChange = { jumatImam = it }, label = { Text("Imam") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = jumatMuadzin, onValueChange = { jumatMuadzin = it }, label = { Text("Muadzin / Bilal") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = jumatTopic, onValueChange = { jumatTopic = it }, label = { Text("Tema Khutbah") }, modifier = Modifier.fillMaxWidth())
        }

        AdminSectionCard("Fitur Tampilan Dashboard") {
            AdminSwitchRow(
                title = "Tampilkan Detik Real-Time",
                subtitle = "Menampilkan detik berjalan pada jam utama",
                checked = settings.showSeconds,
                testTag = "toggle_show_seconds",
                onCheckedChange = { v -> onSaveSettings { it.copy(showSeconds = v) } }
            )
            AdminSwitchRow(
                title = "Tampilkan Mutiara Islami (Ayat/Hadis/Asmaul Husna)",
                subtitle = "Panel rotasi inspirasi Islami di samping jam utama",
                checked = settings.showIslamicInsights,
                testTag = "toggle_islamic_insights",
                onCheckedChange = { v -> onSaveSettings { it.copy(showIslamicInsights = v) } }
            )
            AdminSwitchRow(
                title = "Tampilkan Waktu Syuruq / Terbit",
                subtitle = "Menampilkan kartu waktu terbit matahari",
                checked = settings.showTerbitTime,
                testTag = "toggle_terbit",
                onCheckedChange = { v -> onSaveSettings { it.copy(showTerbitTime = v) } }
            )
            AdminSwitchRow(
                title = "Buka Langsung Mode Fullscreen TV",
                subtitle = "Otomatis masuk mode layar penuh saat aplikasi dibuka",
                checked = settings.fullscreenByDefault,
                testTag = "toggle_fullscreen_default",
                onCheckedChange = { v -> onSaveSettings { it.copy(fullscreenByDefault = v) } }
            )
        }

        Button(
            onClick = {
                onSaveSettings {
                    it.copy(
                        mosqueName = name.trim().ifBlank { it.mosqueName },
                        mosqueAddress = address.trim(),
                        mosqueLocationLabel = locationLabel.trim().ifBlank { it.mosqueLocationLabel },
                        hijriAdjustmentDays = hijriAdj,
                        manualHijriOverride = manualHijri.trim(),
                        jumatKhatib = jumatKhatib.trim(),
                        jumatImam = jumatImam.trim(),
                        jumatMuadzin = jumatMuadzin.trim(),
                        jumatTopic = jumatTopic.trim()
                    )
                }
                savedBanner = "Pengaturan masjid berhasil disimpan permanen."
            },
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_mosque_settings")
        ) {
            Icon(Icons.Default.Save, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Simpan Pengaturan Masjid", fontWeight = FontWeight.Bold)
        }
    }
}
