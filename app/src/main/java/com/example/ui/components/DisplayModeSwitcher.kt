package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DisplayMode
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.MasajidunPalette
import com.example.ui.theme.SholatInkPrimary
import com.example.ui.theme.SholatRoomVeil
import java.util.Locale

fun nextDisplayMode(current: DisplayMode, delta: Int): DisplayMode {
    val entries = DisplayMode.entries
    val count = entries.size
    val targetIndex = ((current.ordinal + delta) % count + count) % count
    return entries[targetIndex]
}

fun displayModeIcon(mode: DisplayMode): ImageVector = when (mode) {
    DisplayMode.NORMAL -> Icons.Default.Schedule
    DisplayMode.AZAN -> Icons.Default.NotificationsActive
    DisplayMode.IQAMAH -> Icons.Default.Timer
    DisplayMode.SHOLAT -> Icons.Default.PhoneDisabled
    DisplayMode.JUMAT -> Icons.Default.Mosque
    DisplayMode.PENGUMUMAN -> Icons.Default.Campaign
    DisplayMode.ISTIRAHAT -> Icons.Default.SelfImprovement
}

fun displayModeShortLabelRes(mode: DisplayMode): Int = when (mode) {
    DisplayMode.NORMAL -> R.string.mode_short_normal
    DisplayMode.AZAN -> R.string.mode_short_azan
    DisplayMode.IQAMAH -> R.string.mode_short_iqamah
    DisplayMode.SHOLAT -> R.string.mode_short_sholat
    DisplayMode.JUMAT -> R.string.mode_short_jumat
    DisplayMode.PENGUMUMAN -> R.string.mode_short_pengumuman
    DisplayMode.ISTIRAHAT -> R.string.mode_short_istirahat
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullscreenModePickerSheet(
    activeMode: DisplayMode,
    isAutoMode: Boolean,
    isFullscreen: Boolean,
    isSimulationRunning: Boolean,
    alertSoundEnabled: Boolean,
    alertBlinkEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelectMode: (DisplayMode) -> Unit,
    onLaunchFullscreenMode: (DisplayMode) -> Unit,
    onSelectAuto: () -> Unit,
    onToggleSimulation: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val activeShortLabel = stringResource(displayModeShortLabelRes(activeMode))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.surfaceElevated,
        contentColor = palette.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 820.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 6.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mode_sheet_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.mode_sheet_subtitle),
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilterChip(
                    selected = isAutoMode,
                    onClick = {
                        onSelectAuto()
                        onDismiss()
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.mode_auto_label),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.primary.copy(alpha = 0.24f),
                        selectedLabelColor = palette.goldAccent,
                        selectedLeadingIconColor = palette.goldAccent
                    ),
                    modifier = Modifier.testTag("mode_auto_reset")
                )
            }

            // 2-column visual gallery for all 7 distinct display modes
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DisplayMode.entries.chunked(2).forEach { rowModes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowModes.forEach { mode ->
                            DisplayModeGalleryCard(
                                mode = mode,
                                isSelected = !isSimulationRunning && activeMode == mode,
                                isFullscreen = isFullscreen,
                                onSelect = {
                                    onSelectMode(mode)
                                    onDismiss()
                                },
                                onLaunchFullscreen = {
                                    onLaunchFullscreenMode(mode)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowModes.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Fast Azan -> Iqamah -> Sholat simulation button
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedButton(
                    onClick = {
                        onToggleSimulation()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("mode_sheet_simulation_button")
                ) {
                    Icon(
                        imageVector = if (isSimulationRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = if (isSimulationRunning) palette.statusOffline else palette.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            if (isSimulationRunning) {
                                R.string.action_stop_simulation_full
                            } else {
                                R.string.action_simulate_azan_iqamah
                            }
                        ),
                        color = if (isSimulationRunning) palette.statusOffline else palette.textPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                val soundLabel = if (alertSoundEnabled) "Aktif" else "Nonaktif"
                val blinkLabel = if (alertBlinkEnabled) "Aktif" else "Nonaktif"
                Text(
                    text = "Uji cepat alur Azan → Iqamah → Sholat (±27 dtk) • Bunyi: $soundLabel • Kedipan: $blinkLabel",
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Primary fullscreen toggle CTA
            Button(
                onClick = {
                    onToggleFullscreen()
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isFullscreen) palette.surfaceHighlight else palette.primary,
                    contentColor = if (isFullscreen) palette.textPrimary else palette.onPrimary
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("mode_sheet_toggle_fullscreen_button")
            ) {
                Icon(
                    imageVector = if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isFullscreen) {
                        stringResource(R.string.action_fullscreen_exit)
                    } else {
                        stringResource(R.string.mode_launch_selected_fullscreen, activeShortLabel)
                    },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun DisplayModeGalleryCard(
    mode: DisplayMode,
    isSelected: Boolean,
    isFullscreen: Boolean,
    onSelect: () -> Unit,
    onLaunchFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val numberText = String.format(Locale.US, "%02d", mode.ordinal + 1)
    val shortLabel = stringResource(displayModeShortLabelRes(mode))

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) palette.surfaceHighlight else palette.surfaceCard)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) palette.goldAccent else palette.borderSubtle,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onSelect)
            .padding(10.dp)
            .testTag("mode_option_${mode.name.lowercase(Locale.ROOT)}"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Miniature layout schematic thumbnail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(
                    width = 1.dp,
                    color = if (isSelected) palette.goldAccent.copy(alpha = 0.7f) else palette.borderSubtle,
                    shape = RoundedCornerShape(10.dp)
                )
        ) {
            DisplayModeSchematicPreview(
                mode = mode,
                palette = palette,
                modifier = Modifier.fillMaxSize()
            )
            Text(
                text = numberText,
                color = if (mode == DisplayMode.SHOLAT) SholatInkPrimary else palette.goldAccent,
                fontSize = 9.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(5.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(
                        (if (mode == DisplayMode.SHOLAT) SholatRoomVeil else palette.backgroundBottom)
                            .copy(alpha = 0.78f)
                    )
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = stringResource(R.string.mode_active_badge),
                    tint = palette.goldAccent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(16.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = displayModeIcon(mode),
                        contentDescription = null,
                        tint = if (isSelected) palette.goldAccent else palette.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = shortLabel,
                        color = if (isSelected) palette.goldAccent else palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = mode.subtitle,
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isFullscreen) {
                IconButton(
                    onClick = onLaunchFullscreen,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("mode_launch_fullscreen_${mode.name.lowercase(Locale.ROOT)}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Fullscreen,
                        contentDescription = stringResource(R.string.cd_launch_mode_fullscreen, mode.label),
                        tint = palette.goldAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DisplayModeSchematicPreview(
    mode: DisplayMode,
    palette: MasajidunPalette,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 6.dp.toPx()
        val r = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        val isSholat = mode == DisplayMode.SHOLAT
        val bgTop = if (isSholat) SholatRoomVeil else palette.backgroundTop
        val bgBottom = if (isSholat) SholatRoomVeil else palette.backgroundBottom
        val card = if (isSholat) SholatInkPrimary.copy(alpha = 0.08f) else palette.surfaceElevated.copy(alpha = 0.92f)
        val gold = palette.goldAccent
        val primary = palette.primary
        val ink = (if (isSholat) SholatInkPrimary else palette.textPrimary).copy(alpha = 0.72f)
        val muted = (if (isSholat) SholatInkPrimary else palette.textSecondary).copy(alpha = 0.38f)

        drawRect(Brush.verticalGradient(listOf(bgTop, bgBottom)))

        when (mode) {
            DisplayMode.NORMAL -> {
                // Header + centerpiece clock + 5 prayer slots + ticker
                drawRoundRect(card, Offset(pad, pad), Size(w - pad * 2, h * 0.14f), r)
                drawRoundRect(card, Offset(pad, h * 0.28f), Size(w * 0.56f, h * 0.38f), r)
                drawRoundRect(gold.copy(alpha = 0.7f), Offset(pad, h * 0.28f), Size(w * 0.56f, h * 0.38f), r, style = Stroke(1.dp.toPx()))
                drawRoundRect(ink, Offset(pad + w * 0.10f, h * 0.42f), Size(w * 0.36f, h * 0.10f), r)
                drawRoundRect(card, Offset(pad + w * 0.60f, h * 0.28f), Size(w - pad * 2 - w * 0.60f, h * 0.38f), r)
                val gap = 2.5.dp.toPx()
                val slotW = (w - pad * 2 - gap * 4) / 5f
                for (i in 0 until 5) {
                    val col = if (i == 2) primary.copy(alpha = 0.75f) else card
                    drawRoundRect(col, Offset(pad + i * (slotW + gap), h * 0.73f), Size(slotW, h * 0.17f), r)
                }
            }
            DisplayMode.AZAN -> {
                // Warm golden halo + centered callout + progress bar
                drawCircle(
                    Brush.radialGradient(listOf(gold.copy(alpha = 0.35f), Color.Transparent), Offset(w / 2f, h * 0.45f), h * 0.55f),
                    radius = h * 0.55f,
                    center = Offset(w / 2f, h * 0.45f)
                )
                drawCircle(gold, radius = h * 0.14f, center = Offset(w / 2f, h * 0.34f), style = Stroke(1.4.dp.toPx()))
                drawRoundRect(gold.copy(alpha = 0.85f), Offset(w * 0.28f, h * 0.55f), Size(w * 0.44f, h * 0.10f), r)
                drawRoundRect(ink, Offset(w * 0.20f, h * 0.71f), Size(w * 0.60f, h * 0.10f), r)
            }
            DisplayMode.IQAMAH -> {
                // Giant countdown box + progress bar
                drawRoundRect(gold.copy(alpha = 0.55f), Offset(w * 0.32f, h * 0.16f), Size(w * 0.36f, h * 0.08f), r)
                drawRoundRect(card, Offset(w * 0.18f, h * 0.31f), Size(w * 0.64f, h * 0.42f), r)
                drawRoundRect(gold, Offset(w * 0.18f, h * 0.31f), Size(w * 0.64f, h * 0.42f), r, style = Stroke(1.4.dp.toPx()))
                drawRoundRect(ink, Offset(w * 0.30f, h * 0.44f), Size(w * 0.40f, h * 0.13f), r)
                drawRoundRect(primary, Offset(w * 0.26f, h * 0.63f), Size(w * 0.32f, h * 0.04f), r)
                drawRoundRect(muted, Offset(w * 0.26f, h * 0.80f), Size(w * 0.48f, h * 0.06f), r)
            }
            DisplayMode.SHOLAT -> {
                // Ultra-calm dim screen with tiny centered glow & text
                drawCircle(gold.copy(alpha = 0.12f), radius = h * 0.32f, center = Offset(w / 2f, h / 2f))
                drawCircle(gold.copy(alpha = 0.7f), radius = h * 0.09f, center = Offset(w / 2f, h * 0.36f))
                drawRoundRect(ink.copy(alpha = 0.75f), Offset(w * 0.20f, h * 0.54f), Size(w * 0.60f, h * 0.09f), r)
                drawRoundRect(muted, Offset(w * 0.30f, h * 0.69f), Size(w * 0.40f, h * 0.06f), r)
            }
            DisplayMode.JUMAT -> {
                // Top title + 3 officer cards + khutbah topic banner
                drawRoundRect(gold.copy(alpha = 0.8f), Offset(w * 0.22f, h * 0.14f), Size(w * 0.56f, h * 0.10f), r)
                val gap = 3.dp.toPx()
                val cw = (w - pad * 2 - gap * 2) / 3f
                for (i in 0 until 3) {
                    drawRoundRect(card, Offset(pad + i * (cw + gap), h * 0.34f), Size(cw, h * 0.28f), r)
                    drawRoundRect(primary.copy(alpha = 0.6f), Offset(pad + i * (cw + gap) + 3.dp.toPx(), h * 0.40f), Size(cw - 6.dp.toPx(), h * 0.06f), r)
                }
                drawRoundRect(card, Offset(pad, h * 0.70f), Size(w - pad * 2, h * 0.18f), r)
                drawRoundRect(gold.copy(alpha = 0.65f), Offset(pad, h * 0.70f), Size(w - pad * 2, h * 0.18f), r, style = Stroke(0.9.dp.toPx()))
            }
            DisplayMode.PENGUMUMAN -> {
                // Header + 2x2 bulletin board grid
                drawRoundRect(gold.copy(alpha = 0.75f), Offset(pad, h * 0.13f), Size(w * 0.52f, h * 0.10f), r)
                val gap = 3.5.dp.toPx()
                val cw = (w - pad * 2 - gap) / 2f
                val ch = h * 0.27f
                for (row in 0 until 2) {
                    for (col in 0 until 2) {
                        val x = pad + col * (cw + gap)
                        val y = h * 0.31f + row * (ch + gap)
                        drawRoundRect(card, Offset(x, y), Size(cw, ch), r)
                        drawRoundRect(primary.copy(alpha = 0.6f), Offset(x + 3.dp.toPx(), y + 3.dp.toPx()), Size(cw * 0.4f, 2.5.dp.toPx()), r)
                    }
                }
            }
            DisplayMode.ISTIRAHAT -> {
                // Tranquil centered verse frame + subtle bottom asmaul husna pill
                drawRoundRect(primary.copy(alpha = 0.65f), Offset(w * 0.36f, h * 0.14f), Size(w * 0.28f, h * 0.10f), r)
                drawRoundRect(card, Offset(w * 0.14f, h * 0.30f), Size(w * 0.72f, h * 0.38f), r)
                drawRoundRect(gold.copy(alpha = 0.55f), Offset(w * 0.14f, h * 0.30f), Size(w * 0.72f, h * 0.38f), r, style = Stroke(0.9.dp.toPx()))
                drawRoundRect(gold.copy(alpha = 0.8f), Offset(w * 0.26f, h * 0.42f), Size(w * 0.48f, h * 0.08f), r)
                drawRoundRect(muted, Offset(w * 0.22f, h * 0.55f), Size(w * 0.56f, h * 0.05f), r)
                drawRoundRect(card, Offset(w * 0.24f, h * 0.75f), Size(w * 0.52f, h * 0.12f), r)
            }
        }
    }
}

@Composable
fun FullscreenModeHud(
    activeMode: DisplayMode,
    isAutoMode: Boolean,
    isSimulationRunning: Boolean,
    showMuteButton: Boolean,
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    onPrevMode: () -> Unit,
    onNextMode: () -> Unit,
    onSelectMode: (DisplayMode) -> Unit,
    onSelectAuto: () -> Unit,
    onOpenModeSheet: () -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val listState = rememberLazyListState()

    LaunchedEffect(activeMode, isAutoMode) {
        val targetIndex = if (isAutoMode) 0 else activeMode.ordinal + 1
        listState.animateScrollToItem((targetIndex - 1).coerceAtLeast(0))
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val showStepButtons = maxWidth >= 460.dp
        // Top HUD bar: active mode indicator + quick controls
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(palette.backgroundBottom.copy(alpha = 0.84f))
                    .border(1.dp, palette.goldAccent.copy(alpha = 0.55f), CircleShape)
                    .clickable(onClick = onOpenModeSheet)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("fullscreen_active_mode_pill")
            ) {
                Text(
                    text = stringResource(R.string.mode_counter_badge, activeMode.ordinal + 1),
                    color = palette.onPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.goldAccent)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Text(
                    text = activeMode.label,
                    color = palette.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = stringResource(
                        if (isAutoMode) R.string.mode_auto_label else R.string.mode_manual_label
                    ),
                    color = palette.primary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showMuteButton) {
                    HudCircleIconButton(
                        icon = if (isMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                        contentDescription = stringResource(
                            if (isMuted) R.string.cd_unmute_alert else R.string.cd_mute_alert
                        ),
                        tint = palette.goldAccent,
                        testTag = "fullscreen_mute_button",
                        onClick = onToggleMute
                    )
                }
                if (showStepButtons) {
                    HudCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_prev_mode),
                        tint = palette.textPrimary,
                        testTag = "fullscreen_prev_mode_button",
                        onClick = onPrevMode
                    )
                    HudCircleIconButton(
                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_next_mode),
                        tint = palette.textPrimary,
                        testTag = "fullscreen_next_mode_button",
                        onClick = onNextMode
                    )
                }
                HudCircleIconButton(
                    icon = Icons.Default.GridView,
                    contentDescription = stringResource(R.string.cd_open_all_modes),
                    tint = palette.goldAccent,
                    testTag = "fullscreen_mode_button",
                    onClick = onOpenModeSheet
                )
                HudCircleIconButton(
                    icon = Icons.Default.FullscreenExit,
                    contentDescription = stringResource(R.string.action_fullscreen_exit),
                    tint = palette.textPrimary,
                    testTag = "exit_fullscreen_button",
                    onClick = onExitFullscreen
                )
            }
        }

        // Bottom floating 7-mode quick switcher dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = 12.dp, vertical = 12.dp)
                .widthIn(max = 860.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = stringResource(R.string.mode_fullscreen_hud_hint),
                color = palette.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.backgroundBottom.copy(alpha = 0.72f))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            )

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.backgroundBottom.copy(alpha = 0.90f))
                    .border(1.2.dp, palette.goldAccent.copy(alpha = 0.55f), CircleShape)
                    .padding(vertical = 4.dp)
            ) {
                LazyRow(
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "auto") {
                        FullscreenDockPill(
                            icon = Icons.Default.AutoAwesome,
                            label = stringResource(R.string.mode_auto_label),
                            selected = isAutoMode && !isSimulationRunning,
                            testTag = "fullscreen_dock_auto",
                            onClick = onSelectAuto
                        )
                    }
                    itemsIndexed(DisplayMode.entries, key = { _, m -> m.name }) { _, mode ->
                        FullscreenDockPill(
                            icon = displayModeIcon(mode),
                            label = stringResource(displayModeShortLabelRes(mode)),
                            selected = !isSimulationRunning && !isAutoMode && activeMode == mode,
                            isCurrentActive = activeMode == mode,
                            testTag = "fullscreen_dock_${mode.name.lowercase(Locale.ROOT)}",
                            onClick = { onSelectMode(mode) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(
            containerColor = Color.Transparent,
            contentColor = tint
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(palette.backgroundBottom.copy(alpha = 0.86f))
                .border(1.dp, palette.borderSubtle, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun FullscreenDockPill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    isCurrentActive: Boolean = selected
) {
    val palette = LocalMasajidunPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(
                when {
                    selected -> palette.goldAccent
                    isCurrentActive -> palette.primary.copy(alpha = 0.24f)
                    else -> palette.surfaceCard.copy(alpha = 0.72f)
                }
            )
            .border(
                width = if (selected || isCurrentActive) 1.2.dp else 0.8.dp,
                color = when {
                    selected -> palette.goldAccent
                    isCurrentActive -> palette.primary
                    else -> palette.borderSubtle
                },
                shape = CircleShape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = when {
                selected -> palette.onPrimary
                isCurrentActive -> palette.goldAccent
                else -> palette.textSecondary
            },
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            color = when {
                selected -> palette.onPrimary
                isCurrentActive -> palette.textPrimary
                else -> palette.textPrimary.copy(alpha = 0.88f)
            },
            fontSize = 12.sp,
            fontWeight = if (selected || isCurrentActive) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
