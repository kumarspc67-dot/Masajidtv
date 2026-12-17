package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.BackupErrorReason
import com.example.data.local.BackupExportSummary
import com.example.data.local.BackupParseResult
import com.example.data.local.MasajidunBackupPayload
import com.example.data.local.MasajidunBackupSerializer
import com.example.data.local.RestoreOptions
import com.example.data.model.LocationInputMode
import com.example.data.model.MosqueSettings
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.activeThemeDisplayLabel
import com.example.ui.viewmodel.MasajidunUiState
import kotlinx.coroutines.launch
import java.util.Locale

private enum class BackupBannerTone { SUCCESS, ERROR }

private data class BackupStatusBanner(
    val message: String,
    val tone: BackupBannerTone
)

@Composable
fun BackupRestoreScreen(
    state: MasajidunUiState,
    onBack: () -> Unit,
    onExportBackup: suspend (Uri) -> Result<BackupExportSummary>,
    onReadBackup: suspend (Uri) -> BackupParseResult,
    onRestoreBackup: suspend (MasajidunBackupPayload, RestoreOptions) -> Result<Unit>
) {
    val palette = LocalMasajidunPalette.current
    val scope = rememberCoroutineScope()
    var isExporting by remember { mutableStateOf(false) }
    var isImporting by remember { mutableStateOf(false) }
    var banner by remember { mutableStateOf<BackupStatusBanner?>(null) }
    var pendingPayload by remember { mutableStateOf<MasajidunBackupPayload?>(null) }

    val exportSuccessTemplate = stringResource(R.string.backup_export_success)
    val exportErrorMsg = stringResource(R.string.backup_export_error)
    val restoreSuccessMsg = stringResource(R.string.backup_restore_success)
    val restoreErrorMsg = stringResource(R.string.backup_restore_error)
    val errEmpty = stringResource(R.string.backup_err_empty)
    val errTooLarge = stringResource(R.string.backup_err_too_large)
    val errInvalidJson = stringResource(R.string.backup_err_invalid_json)
    val errUnsupportedSchema = stringResource(R.string.backup_err_unsupported_schema)
    val errNoData = stringResource(R.string.backup_err_no_data)
    val errReadFailed = stringResource(R.string.backup_err_read_failed)

    val isBusy = isExporting || isImporting

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isExporting = true
        banner = null
        scope.launch {
            val result = onExportBackup(uri)
            isExporting = false
            banner = result.fold(
                onSuccess = { summary ->
                    BackupStatusBanner(
                        message = String.format(
                            Locale("id", "ID"),
                            exportSuccessTemplate,
                            summary.announcementCount,
                            summary.runningTextCount,
                            formatByteSize(summary.byteSize)
                        ),
                        tone = BackupBannerTone.SUCCESS
                    )
                },
                onFailure = {
                    BackupStatusBanner(message = exportErrorMsg, tone = BackupBannerTone.ERROR)
                }
            )
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isImporting = true
        banner = null
        scope.launch {
            val parsed = onReadBackup(uri)
            isImporting = false
            when (parsed) {
                is BackupParseResult.Success -> pendingPayload = parsed.payload
                is BackupParseResult.Error -> {
                    val msg = when (parsed.reason) {
                        BackupErrorReason.EMPTY_FILE -> errEmpty
                        BackupErrorReason.FILE_TOO_LARGE -> errTooLarge
                        BackupErrorReason.INVALID_JSON -> errInvalidJson
                        BackupErrorReason.UNSUPPORTED_SCHEMA -> errUnsupportedSchema
                        BackupErrorReason.NO_RESTORABLE_DATA -> errNoData
                        BackupErrorReason.READ_FAILED -> errReadFailed
                    }
                    banner = BackupStatusBanner(message = msg, tone = BackupBannerTone.ERROR)
                }
            }
        }
    }

    val activeAnnouncements = state.announcements.count { it.isActive }
    val activeTickers = state.runningTexts.count { it.isEnabled }
    val locationSummary = formatLocationSummary(state.settings)

    AdminScaffold(
        title = stringResource(R.string.backup_screen_title),
        subtitle = stringResource(R.string.backup_screen_subtitle),
        onBack = onBack
    ) {
        // Current Local Data Snapshot
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surfaceHighlight)
                .border(1.5.dp, palette.goldAccent.copy(alpha = 0.55f), RoundedCornerShape(18.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.backup_snapshot_header),
                color = palette.goldAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.sp
            )
            Text(
                text = state.settings.mosqueName,
                color = palette.textPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            SnapshotMetricRow(
                icon = Icons.Default.Schedule,
                text = stringResource(
                    R.string.backup_snapshot_prayer,
                    locationSummary,
                    state.settings.timezone.code,
                    state.settings.calculationMethod.shortLabel
                )
            )
            SnapshotMetricRow(
                icon = Icons.Default.Campaign,
                text = stringResource(
                    R.string.backup_snapshot_content,
                    state.announcements.size,
                    activeAnnouncements,
                    state.runningTexts.size,
                    activeTickers
                )
            )
            SnapshotMetricRow(
                icon = Icons.Default.Palette,
                text = stringResource(
                    R.string.backup_snapshot_theme,
                    activeThemeDisplayLabel(state.settings),
                    state.settings.ornamentStyle.label
                )
            )
        }

        // Feedback Banner
        banner?.let { current ->
            val accent = if (current.tone == BackupBannerTone.SUCCESS) palette.statusOnline else palette.statusOffline
            val icon = if (current.tone == BackupBannerTone.SUCCESS) Icons.Default.CheckCircle else Icons.Default.ErrorOutline
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                    .padding(14.dp)
                    .testTag("backup_status_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
                Text(
                    text = current.message,
                    color = palette.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 18.sp
                )
            }
        }

        // Section 1: Export / Backup JSON
        AdminSectionCard(
            title = stringResource(R.string.backup_export_title),
            description = stringResource(R.string.backup_export_desc)
        ) {
            Text(
                text = stringResource(R.string.backup_export_includes),
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = {
                    val fileName = MasajidunBackupSerializer.suggestedFileName(state.settings.timezone.zoneId)
                    createDocLauncher.launch(fileName)
                },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("backup_export_json_button")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        color = palette.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_exporting), fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_export_button), fontWeight = FontWeight.Bold)
                }
            }
        }

        // Section 2: Import / Restore JSON
        AdminSectionCard(
            title = stringResource(R.string.backup_import_title),
            description = stringResource(R.string.backup_import_desc)
        ) {
            OutlinedButton(
                onClick = {
                    openDocLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                },
                enabled = !isBusy,
                border = ButtonDefaults.outlinedButtonBorder(enabled = !isBusy).copy(
                    brush = SolidColor(palette.goldAccent.copy(alpha = 0.7f))
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("backup_import_json_button")
            ) {
                if (isImporting) {
                    CircularProgressIndicator(
                        color = palette.goldAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.backup_importing),
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(
                        Icons.Default.UploadFile,
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        stringResource(R.string.backup_import_button),
                        color = palette.goldAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Security & Compatibility Note
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(palette.surfaceCard)
                .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.surfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = stringResource(R.string.backup_safety_note),
                color = palette.textSecondary,
                fontSize = 11.5.sp,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }

    pendingPayload?.let { payload ->
        RestoreConfirmationDialog(
            payload = payload,
            timezoneZoneId = state.settings.timezone.zoneId,
            isRestoring = isImporting,
            onDismiss = { if (!isImporting) pendingPayload = null },
            onConfirm = { options ->
                isImporting = true
                banner = null
                scope.launch {
                    val result = onRestoreBackup(payload, options)
                    isImporting = false
                    pendingPayload = null
                    banner = result.fold(
                        onSuccess = {
                            BackupStatusBanner(message = restoreSuccessMsg, tone = BackupBannerTone.SUCCESS)
                        },
                        onFailure = {
                            BackupStatusBanner(message = restoreErrorMsg, tone = BackupBannerTone.ERROR)
                        }
                    )
                }
            }
        )
    }
}

@Composable
private fun SnapshotMetricRow(icon: ImageVector, text: String) {
    val palette = LocalMasajidunPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = palette.primary, modifier = Modifier.size(16.dp))
        Text(
            text = text,
            color = palette.textSecondary,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
    }
}

@Composable
private fun RestoreConfirmationDialog(
    payload: MasajidunBackupPayload,
    timezoneZoneId: String,
    isRestoring: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (RestoreOptions) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var includePrayer by remember(payload) { mutableStateOf(payload.hasSettings) }
    var includeTheme by remember(payload) { mutableStateOf(payload.hasSettings) }
    var includeAnnouncements by remember(payload) { mutableStateOf(payload.hasAnnouncements) }
    var includeTickers by remember(payload) { mutableStateOf(payload.hasRunningTexts) }

    val options = RestoreOptions(
        includePrayerSettings = includePrayer && payload.hasSettings,
        includeMosqueAndTheme = includeTheme && payload.hasSettings,
        includeAnnouncements = includeAnnouncements && payload.hasAnnouncements,
        includeRunningTexts = includeTickers && payload.hasRunningTexts
    )

    val exportedLabel = remember(payload.exportedAt, timezoneZoneId) {
        MasajidunBackupSerializer.formatExportedAtLabel(payload.exportedAt, timezoneZoneId)
    }
    val announcementCount = payload.announcements?.size ?: 0
    val tickerCount = payload.runningTexts?.size ?: 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.backup_dialog_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surfaceElevated)
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    payload.settings?.let { s ->
                        Text(
                            text = s.mosqueName,
                            color = palette.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${formatLocationSummary(s)} • ${s.timezone.code} • ${s.calculationMethod.shortLabel}",
                            color = palette.textSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    if (exportedLabel != null) {
                        Text(
                            text = stringResource(R.string.backup_dialog_exported_at, exportedLabel),
                            color = palette.goldAccent,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.backup_dialog_choose_sections),
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )

                RestoreOptionRow(
                    title = stringResource(R.string.backup_opt_prayer_title),
                    subtitle = stringResource(R.string.backup_opt_prayer_sub),
                    checked = includePrayer,
                    enabled = payload.hasSettings,
                    onToggle = { includePrayer = !includePrayer }
                )
                RestoreOptionRow(
                    title = stringResource(R.string.backup_opt_theme_title),
                    subtitle = stringResource(R.string.backup_opt_theme_sub),
                    checked = includeTheme,
                    enabled = payload.hasSettings,
                    onToggle = { includeTheme = !includeTheme }
                )
                RestoreOptionRow(
                    title = stringResource(R.string.backup_opt_announcements_title, announcementCount),
                    subtitle = if (payload.hasAnnouncements) {
                        stringResource(R.string.backup_opt_announcements_sub)
                    } else {
                        stringResource(R.string.backup_opt_not_in_file)
                    },
                    checked = includeAnnouncements,
                    enabled = payload.hasAnnouncements,
                    onToggle = { includeAnnouncements = !includeAnnouncements }
                )
                RestoreOptionRow(
                    title = stringResource(R.string.backup_opt_tickers_title, tickerCount),
                    subtitle = if (payload.hasRunningTexts) {
                        stringResource(R.string.backup_opt_tickers_sub)
                    } else {
                        stringResource(R.string.backup_opt_not_in_file)
                    },
                    checked = includeTickers,
                    enabled = payload.hasRunningTexts,
                    onToggle = { includeTickers = !includeTickers }
                )

                Text(
                    text = stringResource(R.string.backup_dialog_warning),
                    color = palette.statusOffline,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(options) },
                enabled = options.hasAnySelected && !isRestoring,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("backup_confirm_restore_button")
            ) {
                Text(stringResource(R.string.backup_dialog_confirm), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isRestoring,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("backup_cancel_restore_button")
            ) {
                Text(stringResource(R.string.backup_dialog_cancel))
            }
        }
    )
}

@Composable
private fun RestoreOptionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (checked && enabled) palette.primary.copy(alpha = 0.12f) else palette.surfaceCard)
            .border(
                width = 1.dp,
                color = if (checked && enabled) palette.primary.copy(alpha = 0.5f) else palette.borderSubtle,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(enabled = enabled, role = Role.Checkbox, onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Checkbox(
            checked = checked && enabled,
            onCheckedChange = null,
            enabled = enabled,
            colors = CheckboxDefaults.colors(checkedColor = palette.primary)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = if (enabled) palette.textPrimary else palette.textSecondary.copy(alpha = 0.6f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                color = palette.textSecondary.copy(alpha = if (enabled) 0.9f else 0.55f),
                fontSize = 11.sp,
                lineHeight = 14.sp
            )
        }
    }
}

private fun formatLocationSummary(settings: MosqueSettings): String {
    return if (settings.locationInputMode == LocationInputMode.CITY && settings.selectedCityName.isNotBlank()) {
        settings.selectedCityName
    } else {
        String.format(Locale.US, "%.4f, %.4f", settings.latitude, settings.longitude)
    }
}

private fun formatByteSize(bytes: Int): String {
    return if (bytes >= 1024) {
        String.format(Locale("id", "ID"), "%.1f KB", bytes / 1024.0)
    } else {
        "$bytes B"
    }
}
