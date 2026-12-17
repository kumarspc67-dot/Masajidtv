package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.MosqueSettings
import com.example.ui.components.MasajidunBackdrop
import com.example.ui.components.MosqueLogoAvatar
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.activeThemeDisplayLabel
import com.example.ui.theme.resolveRunningTextColors
import com.example.ui.viewmodel.MasajidunUiState

@Composable
fun AdminLoginScreen(
    state: MasajidunUiState,
    onBack: () -> Unit,
    onLoginAttempt: (String, (Boolean) -> Unit) -> Unit,
    onLoginSuccess: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    MasajidunBackdrop(
        backgroundImageUri = state.settings.backgroundImageUri,
        patternOpacity = state.settings.patternOpacity
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(18.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .minimumInteractiveComponentSize()
                    .testTag("login_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = palette.goldAccent
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(palette.surfaceCard)
                    .border(1.5.dp, palette.goldAccent.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MosqueLogoAvatar(logoUri = state.settings.logoUri, size = 64.dp)
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "PANEL ADMIN MASAJIDUN",
                    color = palette.goldAccent,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = state.settings.mosqueName,
                    color = palette.textSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        errorMessage = null
                    },
                    label = { Text("Password Admin") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Tampilkan password"
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            onLoginAttempt(password) { ok ->
                                if (ok) onLoginSuccess() else errorMessage = "Password admin salah."
                            }
                        }
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_password_input")
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage!!,
                        color = palette.statusOffline,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        onLoginAttempt(password) { ok ->
                            if (ok) onLoginSuccess() else errorMessage = "Password admin salah."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("admin_login_button")
                ) {
                    Text("Masuk Panel Admin", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Password bawaan awal: masajidun123\n(Dapat diubah di menu Pengaturan Masjid)",
                    color = palette.textSecondary.copy(alpha = 0.78f),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun AdminHubScreen(
    state: MasajidunUiState,
    onBackToDashboard: () -> Unit,
    onOpenMosqueSettings: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onOpenIqamahSettings: () -> Unit,
    onOpenRunningTextSettings: () -> Unit,
    onOpenThemeSettings: () -> Unit,
    onOpenTvPreview: () -> Unit,
    onOpenWebTvAccess: () -> Unit,
    onOpenBackupRestore: () -> Unit,
    onResetDefaults: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var showResetDialog by remember { mutableStateOf(false) }
    val activeTickerCount = state.runningTexts.count { it.isEnabled }

    AdminScaffold(
        title = "Panel Admin Masjid",
        subtitle = state.settings.mosqueName,
        onBack = onBackToDashboard
    ) {
        // Live System & Local Storage Summary Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surfaceHighlight)
                .border(1.5.dp, palette.goldAccent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "STATUS SISTEM & PENYIMPANAN LOKAL",
                color = palette.goldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Text(
                text = "${state.settings.mosqueName} (${state.settings.timezone.code})",
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Tema: ${activeThemeDisplayLabel(state.settings)} • Motif: ${state.settings.ornamentStyle.label} • Mode: ${state.effectiveMode.label} • Running Text Aktif: $activeTickerCount",
                color = palette.textSecondary,
                fontSize = 12.sp
            )
            Text(
                text = "Semua konfigurasi tersimpan otomatis & permanen di penyimpanan lokal perangkat (DataStore & Room SQLite).",
                color = palette.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        RunningTextFeaturedAdminCard(
            settings = state.settings,
            activeCount = activeTickerCount,
            totalCount = state.runningTexts.size,
            sampleText = state.runningTexts.firstOrNull { it.isEnabled && it.content.isNotBlank() }?.content
                ?: stringResource(R.string.ticker_sample_text),
            onClick = onOpenRunningTextSettings
        )

        AdminHubCard(
            icon = Icons.Default.Mosque,
            title = "Pengaturan Masjid",
            subtitle = "Nama, alamat, logo, background, tanggal Hijriah, jadwal Jumat & keamanan",
            testTag = "hub_mosque_settings",
            onClick = onOpenMosqueSettings
        )
        AdminHubCard(
            icon = Icons.Default.Schedule,
            title = "Pengaturan Jadwal Salat",
            subtitle = "Koordinat Lat/Lng, kota, metode Kemenag/MWL, zona WIB/WITA/WIT & ihtiyat",
            testTag = "hub_prayer_settings",
            onClick = onOpenPrayerSettings
        )
        AdminHubCard(
            icon = Icons.Default.Timer,
            title = "Pengaturan Iqamah & Mode Sholat",
            subtitle = "Durasi azan, jeda countdown iqamah 5 waktu, durasi sholat & mode otomatis",
            testTag = "hub_iqamah_settings",
            onClick = onOpenIqamahSettings
        )
        ThemeFeaturedAdminCard(
            settings = state.settings,
            onClick = onOpenThemeSettings
        )
        AdminHubCard(
            icon = Icons.Default.Tv,
            title = "Preview Tampilan TV (16:9)",
            subtitle = "Simulasi layar TV 16:9 & uji coba semua 7 mode tampilan secara langsung",
            testTag = "hub_tv_preview",
            onClick = onOpenTvPreview
        )
        AdminHubCard(
            icon = Icons.Default.Language,
            title = stringResource(R.string.web_tv_hub_title),
            subtitle = stringResource(R.string.web_tv_hub_subtitle),
            testTag = "hub_web_tv_access",
            onClick = onOpenWebTvAccess
        )
        AdminHubCard(
            icon = Icons.Default.Backup,
            title = stringResource(R.string.backup_hub_title),
            subtitle = stringResource(R.string.backup_hub_subtitle),
            testTag = "hub_backup_restore",
            onClick = onOpenBackupRestore
        )

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = { showResetDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("admin_reset_defaults_button")
            ) {
                Text("Reset Bawaan", color = palette.statusOffline, fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = onBackToDashboard,
                colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
                modifier = Modifier
                    .weight(1.3f)
                    .height(48.dp)
            ) {
                Text("Ke Dashboard Utama", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showResetDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Pengaturan Bawaan?") },
            text = { Text("Semua pengaturan masjid, tema, dan jeda iqamah akan dikembalikan ke nilai awal. Daftar running text dan password admin tetap aman.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetDefaults()
                        showResetDialog = false
                    }
                ) { Text("Ya, Reset") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showResetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}

@Composable
private fun AdminHubCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surfaceCard)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(palette.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = palette.goldAccent, modifier = Modifier.size(26.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = palette.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = palette.textSecondary, fontSize = 12.sp)
        }
    }
}

@Composable
private fun RunningTextFeaturedAdminCard(
    settings: MosqueSettings,
    activeCount: Int,
    totalCount: Int,
    sampleText: String,
    onClick: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val resolved = resolveRunningTextColors(settings, palette)
    val badgeLabel = settings.runningTextBadgeLabel.trim().ifBlank { stringResource(R.string.ticker_sample_info) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(palette.surfaceCard, palette.surfaceElevated)
                )
            )
            .border(1.5.dp, palette.goldAccent.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag("hub_running_text_settings"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.ticker_admin_featured_badge),
                    color = palette.onPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.goldAccent)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
                Text(
                    text = stringResource(R.string.ticker_active_count, activeCount, totalCount),
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceHighlight)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.goldAccent
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.primary.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.ticker_admin_title),
                    color = palette.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.ticker_admin_featured_subtitle),
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(resolved.backgroundStart, resolved.backgroundCenter, resolved.backgroundStart)
                    )
                )
                .border(1.dp, resolved.border, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = badgeLabel.uppercase(),
                color = resolved.onBadge,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.7.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Brush.horizontalGradient(listOf(resolved.badgeStart, resolved.badgeEnd)))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = sampleText,
                color = resolved.text,
                fontSize = 12.sp,
                fontWeight = if (settings.runningTextBold) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ThemeFeaturedAdminCard(
    settings: MosqueSettings,
    onClick: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val activeLabel = activeThemeDisplayLabel(settings)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(listOf(palette.surfaceCard, palette.surfaceElevated))
            )
            .border(1.4.dp, palette.ornamentColor.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag("hub_theme_settings"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = stringResource(R.string.theme_hub_badge),
                    color = palette.onPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.primary)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
                Text(
                    text = settings.ornamentStyle.label,
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.surfaceHighlight)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.goldAccent
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.primary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Palette,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.theme_hub_title),
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.theme_hub_subtitle),
                    color = palette.textSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, palette.ornamentColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
        ) {
            MasajidunBackdrop(
                backgroundImageUri = settings.backgroundImageUri,
                patternOpacity = settings.patternOpacity.coerceAtLeast(0.32f),
                animate = false
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "$activeLabel • ${settings.ornamentFrameStyle.label}",
                        color = palette.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        listOf(palette.backgroundTop, palette.primary, palette.ornamentColor).forEach { swatchColor ->
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(0.8.dp, palette.textPrimary.copy(alpha = 0.45f), CircleShape)
                            )
                        }
                    }
                }
            }
        }
    }
}
