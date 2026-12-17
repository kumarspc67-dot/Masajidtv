package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DisplayMode
import com.example.data.model.LayoutPreset
import com.example.ui.components.AzanModeContent
import com.example.ui.components.FullscreenModeHud
import com.example.ui.components.FullscreenModePickerSheet
import com.example.ui.components.IqamahModeContent
import com.example.ui.components.IstirahatModeContent
import com.example.ui.components.JumatModeContent
import com.example.ui.components.MasajidSidebarLayout
import com.example.ui.components.MasajidunBackdrop
import com.example.ui.components.NormalDashboardHero
import com.example.ui.components.PengumumanModeContent
import com.example.ui.components.PrayerScheduleRow
import com.example.ui.components.RunningTextMarqueeBar
import com.example.ui.components.SholatModeContent
import com.example.ui.components.TopMosqueHeader
import com.example.ui.components.computePrayerWindowProgress
import com.example.ui.components.displayModeShortLabelRes
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.SholatRoomVeil
import com.example.ui.viewmodel.MasajidunUiState
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    state: MasajidunUiState,
    onRetrySync: () -> Unit,
    onSelectMode: (DisplayMode?) -> Unit,
    onLaunchFullscreenMode: (DisplayMode?) -> Unit,
    onCycleMode: (Int) -> Unit,
    onSkipAzanToIqamah: () -> Unit,
    onToggleMute: () -> Unit,
    onStartSimulation: () -> Unit,
    onStopSimulation: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onExitFullscreen: () -> Unit,
    onOpenIslamicHub: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenRunningTextAdmin: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onOpenTvPreview: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var showModeSheet by remember { mutableStateOf(false) }
    var hudVisible by remember { mutableStateOf(true) }
    var hudInteractionTick by remember { mutableIntStateOf(0) }
    val isAlertPhaseActive = state.effectiveMode == DisplayMode.AZAN ||
        state.effectiveMode == DisplayMode.IQAMAH ||
        state.isPreAzanWarning

    BackHandler(enabled = state.isFullscreen) {
        showModeSheet = false
        onExitFullscreen()
    }

    LaunchedEffect(state.isFullscreen) {
        if (state.isFullscreen) {
            hudVisible = true
            hudInteractionTick++
        }
    }

    LaunchedEffect(state.isFullscreen, hudVisible, showModeSheet, hudInteractionTick) {
        if (state.isFullscreen && hudVisible && !showModeSheet) {
            delay(4800L)
            hudVisible = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(state.isFullscreen) {
                if (state.isFullscreen) {
                    detectTapGestures {
                        hudVisible = !hudVisible
                        hudInteractionTick++
                    }
                }
            }
    ) {
        MasajidunDisplayCanvas(
            state = state,
            onRetrySync = onRetrySync,
            onSkipAzanToIqamah = onSkipAzanToIqamah,
            onToggleMute = onToggleMute,
            onOpenRunningTextAdmin = onOpenRunningTextAdmin,
            onOpenPrayerSettings = onOpenPrayerSettings,
            isPreview = false,
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (!state.isFullscreen) {
                        Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    } else {
                        Modifier.displayCutoutPadding()
                    }
                )
        )

        // Clearly labeled dismissible pill when fast simulation is running
        AnimatedVisibility(
            visible = state.isSimulationRunning,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = if (state.isFullscreen && hudVisible) 64.dp else 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onStopSimulation)
                    .testTag("stop_simulation_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.statusOffline.copy(alpha = 0.95f))
                        .border(1.2.dp, palette.goldAccent, CircleShape)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = stringResource(R.string.action_stop_simulation_full),
                        tint = palette.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${stringResource(R.string.label_simulation_active)} • ${stringResource(R.string.action_stop_simulation)}",
                        color = palette.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp
                    )
                }
            }
        }

        // Auto-hiding floating HUD with 7-mode dock while in fullscreen mode
        AnimatedVisibility(
            visible = state.isFullscreen && hudVisible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(260)),
            modifier = Modifier.fillMaxSize()
        ) {
            FullscreenModeHud(
                activeMode = state.effectiveMode,
                isAutoMode = state.manualModeOverride == null && !state.isSimulationRunning,
                isSimulationRunning = state.isSimulationRunning,
                showMuteButton = isAlertPhaseActive && state.settings.alertSoundEnabled,
                isMuted = state.isAlertMuted,
                onToggleMute = {
                    hudInteractionTick++
                    onToggleMute()
                },
                onPrevMode = {
                    hudInteractionTick++
                    onCycleMode(-1)
                },
                onNextMode = {
                    hudInteractionTick++
                    onCycleMode(1)
                },
                onSelectMode = { mode ->
                    hudInteractionTick++
                    onSelectMode(mode)
                },
                onSelectAuto = {
                    hudInteractionTick++
                    onStopSimulation()
                },
                onOpenModeSheet = {
                    hudInteractionTick++
                    showModeSheet = true
                },
                onExitFullscreen = {
                    showModeSheet = false
                    onExitFullscreen()
                }
            )
        }

        // Control Bar when NOT in fullscreen
        AnimatedVisibility(
            visible = !state.isFullscreen,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            DashboardBottomControlBar(
                activeMode = state.effectiveMode,
                isManualOverride = state.manualModeOverride != null,
                isSimulationRunning = state.isSimulationRunning,
                onModeClick = { showModeSheet = true },
                onIslamicHubClick = onOpenIslamicHub,
                onTvPreviewClick = onOpenTvPreview,
                onFullscreenClick = onToggleFullscreen,
                onAdminClick = onOpenAdmin
            )
        }
    }

    if (showModeSheet) {
        FullscreenModePickerSheet(
            activeMode = state.effectiveMode,
            isAutoMode = state.manualModeOverride == null && !state.isSimulationRunning,
            isFullscreen = state.isFullscreen,
            isSimulationRunning = state.isSimulationRunning,
            alertSoundEnabled = state.settings.alertSoundEnabled,
            alertBlinkEnabled = state.settings.alertBlinkEnabled,
            onDismiss = {
                showModeSheet = false
                if (state.isFullscreen) hudInteractionTick++
            },
            onSelectMode = { mode ->
                onSelectMode(mode)
                if (state.isFullscreen) hudInteractionTick++
            },
            onLaunchFullscreenMode = { mode ->
                onLaunchFullscreenMode(mode)
            },
            onSelectAuto = {
                onStopSimulation()
                if (state.isFullscreen) hudInteractionTick++
            },
            onToggleSimulation = {
                if (state.isSimulationRunning) {
                    onStopSimulation()
                } else {
                    onStartSimulation()
                }
                if (state.isFullscreen) hudInteractionTick++
            },
            onToggleFullscreen = onToggleFullscreen
        )
    }
}

@Composable
fun MasajidunDisplayCanvas(
    state: MasajidunUiState,
    onRetrySync: () -> Unit,
    isPreview: Boolean,
    onSkipAzanToIqamah: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onOpenRunningTextAdmin: () -> Unit = {},
    onOpenPrayerSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val settings = state.settings

    val isLiveFullscreen = state.isFullscreen && !isPreview

    MasajidunBackdrop(
        backgroundImageUri = settings.backgroundImageUri,
        patternOpacity = settings.patternOpacity
    ) {
        // Full-bleed subtle atmospheric veil tailored to each of the 7 display modes
        ModeAtmosphereOverlay(
            mode = state.effectiveMode,
            isUrgent = state.isUrgentBlink
        )

        BoxWithConstraints(modifier = modifier.fillMaxSize()) {
            val isWideTv = (maxWidth >= 600.dp || isPreview) && maxWidth > maxHeight
            val isMiniPreview = isPreview && maxWidth < 520.dp
            val prayerProgress = remember(state.prayerSlots, state.secondsUntilNextPrayer) {
                computePrayerWindowProgress(state.prayerSlots, state.secondsUntilNextPrayer)
            }
            val bottomPaddingForControlBar = if (!isPreview && !state.isFullscreen) 64.dp else 0.dp
            val edgeHorizontal = when {
                isMiniPreview -> 8.dp
                isLiveFullscreen && isWideTv -> 26.dp
                isLiveFullscreen -> 16.dp
                isWideTv -> 22.dp
                else -> 14.dp
            }
            val edgeVertical = when {
                isMiniPreview -> 6.dp
                isLiveFullscreen && isWideTv -> 18.dp
                isLiveFullscreen -> 12.dp
                isWideTv -> 14.dp
                else -> 8.dp
            }
            val isSidebarLayout = isWideTv &&
                state.effectiveMode == DisplayMode.NORMAL &&
                settings.layoutPreset == LayoutPreset.INFORMATIVE_GRID

            if (isSidebarLayout) {
                MasajidSidebarLayout(
                    state = state,
                    isMiniPreview = isMiniPreview,
                    prayerProgress = prayerProgress,
                    isPreview = isPreview,
                    edgeHorizontal = edgeHorizontal,
                    edgeVertical = edgeVertical,
                    bottomPaddingForControlBar = bottomPaddingForControlBar,
                    onRetrySync = onRetrySync,
                    onOpenPrayerSettings = onOpenPrayerSettings,
                    onOpenRunningTextAdmin = onOpenRunningTextAdmin
                )
            } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = edgeHorizontal,
                        end = edgeHorizontal,
                        top = edgeVertical,
                        bottom = bottomPaddingForControlBar + edgeVertical
                    ),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. Top Header (hidden during SHOLAT; delicate compact strip during fullscreen ISTIRAHAT)
                when {
                    state.effectiveMode == DisplayMode.SHOLAT -> Unit
                    isLiveFullscreen && state.effectiveMode == DisplayMode.ISTIRAHAT -> {
                        IstirahatCompactTopStrip(
                            mosqueName = settings.mosqueName,
                            hijriDate = state.formattedHijriDate,
                            dayName = state.formattedDayName,
                            gregorianDate = state.formattedGregorianDate
                        )
                    }
                    else -> {
                        TopMosqueHeader(
                            mosqueName = settings.mosqueName,
                            mosqueLocation = settings.mosqueLocationLabel,
                            logoUri = settings.logoUri,
                            dayName = state.formattedDayName,
                            gregorianDate = state.formattedGregorianDate,
                            hijriDate = state.formattedHijriDate,
                            hijriArabic = state.formattedHijriArabic,
                            timezoneCode = settings.timezone.code,
                            isOnline = state.isOnline,
                            isFromCache = state.prayerSchedule?.isFromCache ?: false,
                            isSyncing = state.isSyncingPrayer,
                            compact = !isWideTv,
                            miniPreview = isMiniPreview,
                            onLocationClick = if (!isPreview && !state.isFullscreen) onOpenPrayerSettings else null
                        )
                    }
                }

                // 2. Center Dynamic Content by 7 Display Modes
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(
                            vertical = when {
                                state.effectiveMode == DisplayMode.SHOLAT -> 0.dp
                                isMiniPreview -> 3.dp
                                else -> 8.dp
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(
                        targetState = state.effectiveMode,
                        transitionSpec = {
                            (fadeIn(tween(340)) + scaleIn(initialScale = 0.985f, animationSpec = tween(340))) togetherWith
                                fadeOut(tween(220))
                        },
                        label = "display_mode_transition"
                    ) { mode ->
                        when (mode) {
                            DisplayMode.NORMAL -> NormalDashboardHero(
                                state = state,
                                isWideTv = isWideTv,
                                isMiniPreview = isMiniPreview,
                                prayerProgress = prayerProgress,
                                onRetrySync = onRetrySync
                            )

                            DisplayMode.AZAN -> AzanModeContent(
                                prayerName = state.activePrayerEvent,
                                remainingSeconds = state.azanRemainingSeconds,
                                totalSeconds = state.azanTotalSeconds,
                                mosqueName = settings.mosqueName,
                                blinkEnabled = settings.alertBlinkEnabled,
                                soundEnabled = settings.alertSoundEnabled,
                                isMuted = state.isAlertMuted,
                                isPreview = isPreview,
                                onSkipToIqamah = onSkipAzanToIqamah,
                                onToggleMute = onToggleMute
                            )

                            DisplayMode.IQAMAH -> IqamahModeContent(
                                prayerName = state.activePrayerEvent,
                                remainingSeconds = state.iqamahRemainingSeconds,
                                totalSeconds = state.iqamahTotalSeconds,
                                warningSeconds = settings.iqamahWarningSeconds,
                                isIqamahReached = state.isIqamahBannerActive,
                                blinkEnabled = settings.alertBlinkEnabled,
                                soundEnabled = settings.alertSoundEnabled,
                                isMuted = state.isAlertMuted,
                                isPreview = isPreview,
                                onToggleMute = onToggleMute
                            )

                            DisplayMode.SHOLAT -> SholatModeContent(
                                prayerName = state.activePrayerEvent,
                                hhMm = state.formattedClockHhMm,
                                remainingSeconds = state.sholatRemainingSeconds
                            )

                            DisplayMode.JUMAT -> JumatModeContent(
                                settings = settings,
                                hhMm = state.formattedClockHhMm
                            )

                            DisplayMode.PENGUMUMAN -> PengumumanModeContent(
                                announcements = state.announcements,
                                hhMm = state.formattedClockHhMm
                            )

                            DisplayMode.ISTIRAHAT -> IstirahatModeContent(
                                hhMm = state.formattedClockHhMm,
                                insightTick = state.insightTick,
                                isFullscreen = isLiveFullscreen
                            )
                        }
                    }
                }

                // 3. Unified Prayer Times Dock (shown in NORMAL mode on wide TV)
                if (state.effectiveMode == DisplayMode.NORMAL && isWideTv) {
                    PrayerScheduleRow(
                        slots = state.prayerSlots,
                        terbitTime = state.prayerSchedule?.terbitTime,
                        showTerbit = settings.showTerbitTime,
                        fontScale = settings.fontScale,
                        isOnline = state.isOnline,
                        syncError = state.prayerSyncError,
                        onRetrySync = onRetrySync,
                        compactGrid = false,
                        blinkNextSlot = state.isPreAzanWarning && settings.alertBlinkEnabled,
                        miniPreview = isMiniPreview
                    )
                    Spacer(modifier = Modifier.height(if (isMiniPreview) 4.dp else 8.dp))
                }

                // 4. Bottom Running Text (hidden in Sholat mode so jamaah are undisturbed)
                if (state.effectiveMode != DisplayMode.SHOLAT && settings.runningTextEnabled) {
                    RunningTextMarqueeBar(
                        items = state.runningTexts,
                        settings = settings,
                        showEditHint = !isPreview && !state.isFullscreen,
                        compact = isMiniPreview,
                        onClick = if (!isPreview && !state.isFullscreen) onOpenRunningTextAdmin else null,
                        modifier = Modifier.testTag("dashboard_running_text_bar")
                    )
                }
            }
            }

        }

        if (state.isVisualAlertBlinking) {
            val blinkColor = when {
                state.effectiveMode == DisplayMode.IQAMAH && !state.isIqamahBannerActive ->
                    palette.statusOffline
                else -> palette.goldAccent
            }
            PanelAlertBlinkOverlay(
                accentColor = blinkColor,
                isUrgent = state.isUrgentBlink,
                isPreview = isPreview
            )
        }
    }
}

@Composable
private fun ModeAtmosphereOverlay(
    mode: DisplayMode,
    isUrgent: Boolean
) {
    val palette = LocalMasajidunPalette.current
    val sholatVeilAlpha by animateFloatAsState(
        targetValue = if (mode == DisplayMode.SHOLAT) 0.88f else 0f,
        animationSpec = tween(durationMillis = 480),
        label = "sholat_veil_alpha"
    )

    if (sholatVeilAlpha > 0.005f) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SholatRoomVeil.copy(alpha = sholatVeilAlpha))
        )
    }

    Crossfade(
        targetState = mode,
        animationSpec = tween(durationMillis = 420),
        label = "mode_atmosphere_tint"
    ) { target ->
        Canvas(modifier = Modifier.fillMaxSize()) {
            when (target) {
                DisplayMode.AZAN -> {
                    val center = Offset(size.width * 0.5f, size.height * 0.44f)
                    val radius = size.maxDimension * 0.58f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.goldAccent.copy(alpha = 0.20f), Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        center = center,
                        radius = radius
                    )
                }
                DisplayMode.IQAMAH -> {
                    val glowColor = if (isUrgent) palette.statusOffline else palette.goldAccent
                    val center = Offset(size.width * 0.5f, size.height * 0.50f)
                    val radius = size.maxDimension * 0.54f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(glowColor.copy(alpha = 0.16f), Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        center = center,
                        radius = radius
                    )
                }
                DisplayMode.JUMAT -> {
                    val topCenter = Offset(size.width * 0.5f, size.height * 0.14f)
                    val radius = size.maxDimension * 0.62f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = 0.16f),
                                palette.goldAccent.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = topCenter,
                            radius = radius
                        ),
                        center = topCenter,
                        radius = radius
                    )
                }
                DisplayMode.ISTIRAHAT -> {
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.Transparent,
                                palette.backgroundBottom.copy(alpha = 0.26f)
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.5f),
                            radius = size.maxDimension * 0.72f
                        )
                    )
                }
                DisplayMode.SHOLAT -> {
                    val center = Offset(size.width * 0.5f, size.height * 0.46f)
                    val radius = size.minDimension * 0.48f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(palette.goldAccent.copy(alpha = 0.06f), Color.Transparent),
                            center = center,
                            radius = radius
                        ),
                        center = center,
                        radius = radius
                    )
                }
                DisplayMode.NORMAL, DisplayMode.PENGUMUMAN -> Unit
            }
        }
    }
}

@Composable
private fun IstirahatCompactTopStrip(
    mosqueName: String,
    hijriDate: String,
    dayName: String,
    gregorianDate: String
) {
    val palette = LocalMasajidunPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = Icons.Default.Mosque,
                contentDescription = null,
                tint = palette.goldAccent.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = mosqueName,
                color = palette.textPrimary.copy(alpha = 0.88f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = "$dayName, $gregorianDate • $hijriDate",
            color = palette.goldAccent.copy(alpha = 0.88f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PanelAlertBlinkOverlay(
    accentColor: Color,
    isUrgent: Boolean,
    isPreview: Boolean
) {
    val pulse by rememberInfiniteTransition(label = "panel_alert_blink").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isUrgent) 480 else 780,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "panel_alert_pulse"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val edgeThickness = (if (isPreview) 14.dp else if (isUrgent) 34.dp else 22.dp).toPx()
        val edgeAlpha = if (isUrgent) 0.08f + 0.30f * pulse else 0.04f + 0.16f * pulse
        val strokeAlpha = if (isUrgent) 0.30f + 0.70f * pulse else 0.18f + 0.48f * pulse
        val strokeWidth = (if (isPreview) 2.5.dp else if (isUrgent) (3.0f + 2.8f * pulse).dp else 2.5.dp).toPx()
        val edgeColor = accentColor.copy(alpha = edgeAlpha)

        // Four uniform edge vignette washes for both wide 16:9 and tall portrait screens
        drawRect(
            brush = Brush.verticalGradient(listOf(edgeColor, Color.Transparent), 0f, edgeThickness),
            topLeft = Offset.Zero,
            size = Size(size.width, edgeThickness)
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, edgeColor),
                size.height - edgeThickness,
                size.height
            ),
            topLeft = Offset(0f, size.height - edgeThickness),
            size = Size(size.width, edgeThickness)
        )
        drawRect(
            brush = Brush.horizontalGradient(listOf(edgeColor, Color.Transparent), 0f, edgeThickness),
            topLeft = Offset.Zero,
            size = Size(edgeThickness, size.height)
        )
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, edgeColor),
                size.width - edgeThickness,
                size.width
            ),
            topLeft = Offset(size.width - edgeThickness, 0f),
            size = Size(edgeThickness, size.height)
        )

        val inset = strokeWidth / 2f
        val corner = (if (isPreview) 10.dp else 14.dp).toPx()
        drawRoundRect(
            color = accentColor.copy(alpha = strokeAlpha),
            topLeft = Offset(inset, inset),
            size = Size(size.width - strokeWidth, size.height - strokeWidth),
            cornerRadius = CornerRadius(corner, corner),
            style = Stroke(width = strokeWidth)
        )
    }
}

@Composable
private fun DashboardBottomControlBar(
    activeMode: DisplayMode,
    isManualOverride: Boolean,
    isSimulationRunning: Boolean,
    onModeClick: () -> Unit,
    onIslamicHubClick: () -> Unit,
    onTvPreviewClick: () -> Unit,
    onFullscreenClick: () -> Unit,
    onAdminClick: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 520.dp)
            .clip(CircleShape)
            .background(palette.surfaceElevated.copy(alpha = if (palette.isDark) 0.88f else 0.94f))
            .border(width = 1.dp, color = palette.borderSubtle, shape = CircleShape)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        ControlBarItem(
            icon = Icons.Default.GridView,
            label = when {
                isSimulationRunning -> "Simulasi"
                isManualOverride -> stringResource(displayModeShortLabelRes(activeMode))
                else -> stringResource(R.string.nav_label_seven_modes)
            },
            highlight = isSimulationRunning || isManualOverride,
            onClick = onModeClick,
            testTag = "nav_mode_button",
            modifier = Modifier.weight(1f)
        )
        ControlBarItem(
            icon = Icons.Default.MenuBook,
            label = "Islami",
            onClick = onIslamicHubClick,
            testTag = "nav_islamic_hub",
            modifier = Modifier.weight(1f)
        )
        ControlBarItem(
            icon = Icons.Default.Tv,
            label = "TV 16:9",
            onClick = onTvPreviewClick,
            testTag = "nav_tv_preview",
            modifier = Modifier.weight(1f)
        )
        ControlBarItem(
            icon = Icons.Default.Fullscreen,
            label = "Penuh",
            onClick = onFullscreenClick,
            testTag = "nav_fullscreen",
            modifier = Modifier.weight(1f)
        )
        ControlBarItem(
            icon = Icons.Default.AdminPanelSettings,
            label = "Admin",
            highlight = true,
            onClick = onAdminClick,
            testTag = "nav_admin",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ControlBarItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlight: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val tint = if (highlight) palette.goldAccent else palette.textPrimary.copy(alpha = 0.88f)
    val pillBg = if (highlight) palette.goldAccent.copy(alpha = 0.14f) else Color.Transparent

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .background(pillBg)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 5.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
        Text(
            text = label,
            color = tint,
            fontFamily = PlusJakartaFontFamily,
            fontSize = 10.sp,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
