package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.remote.LocalWebTvServer
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMasajidunPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WebTvAccessScreen(
    server: LocalWebTvServer,
    onBack: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status by server.status.collectAsStateWithLifecycle()
    var isExporting by remember { mutableStateOf(false) }
    var exportMessage by remember { mutableStateOf<String?>(null) }

    val exportedOkMsg = stringResource(R.string.web_tv_export_success)
    val exportedErrMsg = stringResource(R.string.web_tv_export_error)
    val copiedMsg = stringResource(R.string.web_tv_copied)
    val noBrowserMsg = stringResource(R.string.web_tv_no_browser)

    val zipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        isExporting = true
        exportMessage = null
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        LocalWebTvServer.exportStandaloneWebZip(context, out)
                    } != null
                } catch (_: Exception) {
                    false
                }
            }
            isExporting = false
            exportMessage = if (ok) exportedOkMsg else exportedErrMsg
        }
    }

    AdminScaffold(
        title = stringResource(R.string.web_tv_screen_title),
        subtitle = stringResource(R.string.web_tv_screen_subtitle),
        onBack = onBack,
        actions = {
            if (status.isRunning) {
                IconButton(
                    onClick = { server.refreshAddresses() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("web_tv_refresh_ip")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.cd_web_tv_refresh),
                        tint = palette.goldAccent
                    )
                }
            }
        }
    ) {
        // Option 1: Local Wi-Fi Live Web TV Server
        AdminSectionCard(
            title = stringResource(R.string.web_tv_local_title),
            description = stringResource(R.string.web_tv_local_desc)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Wifi,
                    contentDescription = null,
                    tint = if (status.isRunning) palette.statusOnline else palette.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(
                        if (status.isRunning) R.string.web_tv_status_running else R.string.web_tv_status_stopped
                    ),
                    color = if (status.isRunning) palette.statusOnline else palette.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            AdminSwitchRow(
                title = stringResource(R.string.web_tv_toggle_title),
                subtitle = stringResource(R.string.web_tv_toggle_subtitle),
                checked = status.isRunning,
                testTag = "web_tv_server_switch",
                onCheckedChange = { enabled ->
                    if (enabled) server.start() else server.stop()
                }
            )

            status.errorMessage?.let { err ->
                Text(
                    text = err,
                    color = palette.statusOffline,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (status.isRunning) {
                if (status.urls.isEmpty()) {
                    Text(
                        text = stringResource(R.string.web_tv_no_wifi_ip),
                        color = palette.statusOffline,
                        fontSize = 12.sp
                    )
                } else {
                    status.urls.forEachIndexed { idx, baseUrl ->
                        val kioskUrl = "$baseUrl/?tv=1"
                        WebTvUrlCard(
                            label = stringResource(R.string.web_tv_url_kiosk_label),
                            url = kioskUrl,
                            copyTag = "web_tv_copy_kiosk_$idx",
                            openTag = "web_tv_open_kiosk_$idx",
                            onCopy = { copyToClipboard(context, kioskUrl, copiedMsg) },
                            onOpen = { openUrlInBrowser(context, kioskUrl, noBrowserMsg) }
                        )
                        WebTvUrlCard(
                            label = stringResource(R.string.web_tv_url_standard_label),
                            url = baseUrl,
                            copyTag = "web_tv_copy_std_$idx",
                            openTag = "web_tv_open_std_$idx",
                            onCopy = { copyToClipboard(context, baseUrl, copiedMsg) },
                            onOpen = { openUrlInBrowser(context, baseUrl, noBrowserMsg) }
                        )
                    }
                    Text(
                        text = stringResource(R.string.web_tv_keep_open_note),
                        color = palette.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Option 2: Export Standalone Web ZIP for Free Online Hosting
        AdminSectionCard(
            title = stringResource(R.string.web_tv_export_title),
            description = stringResource(R.string.web_tv_export_desc)
        ) {
            Button(
                onClick = { zipLauncher.launch("masajidun-web.zip") },
                enabled = !isExporting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("web_tv_export_zip_button")
            ) {
                if (isExporting) {
                    CircularProgressIndicator(
                        color = palette.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.web_tv_exporting), fontWeight = FontWeight.Bold)
                } else {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.web_tv_export_button), fontWeight = FontWeight.Bold)
                }
            }

            exportMessage?.let { msg ->
                Text(
                    text = msg,
                    color = if (msg == exportedOkMsg) palette.statusOnline else palette.statusOffline,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Usage Guide & Read-Only Safety Note
        AdminSectionCard(
            title = stringResource(R.string.web_tv_guide_title)
        ) {
            Text(
                text = stringResource(R.string.web_tv_guide_body),
                color = palette.textSecondary,
                fontSize = 12.sp,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.surfaceElevated)
                    .border(1.dp, palette.borderSubtle, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = stringResource(R.string.web_tv_safety_note),
                    color = palette.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun WebTvUrlCard(
    label: String,
    url: String,
    copyTag: String,
    openTag: String,
    onCopy: () -> Unit,
    onOpen: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.surfaceElevated)
            .border(1.dp, palette.goldAccent.copy(alpha = 0.45f), shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            color = palette.goldAccent,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = url,
            color = palette.textPrimary,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onCopy,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag(copyTag)
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.web_tv_copy_button), fontSize = 13.sp)
            }
            OutlinedButton(
                onClick = onOpen,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag(openTag)
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(stringResource(R.string.web_tv_open_button), fontSize = 13.sp)
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String, toastMessage: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("Masajidun Web TV URL", text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}

private fun openUrlInBrowser(context: Context, url: String, errorMessage: String) {
    val parsed = Uri.parse(url)
    if (parsed.scheme != "http" && parsed.scheme != "https") return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, parsed).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
    }
}
