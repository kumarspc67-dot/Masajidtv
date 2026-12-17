package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AnnouncementEntity
import com.example.data.model.IslamicContentLibrary
import com.example.data.model.LayoutPreset
import com.example.data.model.PrayerTimeSlot
import com.example.ui.theme.ClockShadowOnDark
import com.example.ui.theme.ClockShadowOnLight
import com.example.ui.theme.KfgqpcUthmanTahaNaskhFontFamily
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.viewmodel.MasajidunUiState

private const val DEFAULT_PRAYER_WINDOW_SECONDS = 14_400L

/**
 * Estimates elapsed fraction (0f..1f) between the previous prayer and the upcoming prayer
 * so the countdown badge shows a calm Masajid-style progress bar along its bottom edge.
 */
fun computePrayerWindowProgress(
    slots: List<PrayerTimeSlot>,
    secondsUntilNextPrayer: Long?
): Float? {
    if (secondsUntilNextPrayer == null || slots.isEmpty()) return null
    val nextIndex = slots.indexOfFirst { it.isNext }
    if (nextIndex == -1) return null

    val totalSeconds = if (slots.size < 2) {
        DEFAULT_PRAYER_WINDOW_SECONDS
    } else {
        val prevIndex = (nextIndex - 1 + slots.size) % slots.size
        val nextMin = slots[nextIndex].hour * 60 + slots[nextIndex].minute
        val prevMin = slots[prevIndex].hour * 60 + slots[prevIndex].minute
        val windowMinutes = ((nextMin - prevMin) + 1440) % 1440
        if (windowMinutes == 0) DEFAULT_PRAYER_WINDOW_SECONDS else windowMinutes * 60L
    }

    val elapsed = (totalSeconds - secondsUntilNextPrayer).coerceIn(0L, totalSeconds)
    return elapsed.toFloat() / totalSeconds.toFloat()
}

@Composable
fun NormalDashboardHero(
    state: MasajidunUiState,
    isWideTv: Boolean,
    isMiniPreview: Boolean,
    prayerProgress: Float?,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val settings = state.settings
    val skyShadow = Shadow(
        color = if (palette.isDark) ClockShadowOnDark else ClockShadowOnLight,
        offset = Offset(0f, 1.5f),
        blurRadius = 8f
    )

    if (isWideTv) {
        BoxWithConstraints(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val useFocusLayout = settings.layoutPreset == LayoutPreset.FOCUS_CLOCK ||
                !settings.showIslamicInsights

            if (useFocusLayout) {
                val clockSize = when {
                    isMiniPreview -> 36.sp
                    maxWidth < 720.dp -> 72.sp
                    maxWidth < 920.dp -> 88.sp
                    else -> 104.sp
                }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isMiniPreview) 4.dp else 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    LedDigitalClock(
                        hhMm = state.formattedClockHhMm,
                        seconds = state.formattedSeconds,
                        timezoneCode = settings.timezone.code,
                        clockStyle = settings.clockStyle,
                        fontScale = settings.fontScale,
                        showSeconds = settings.showSeconds,
                        mainFontSize = clockSize,
                        compact = isMiniPreview
                    )
                    Spacer(modifier = Modifier.height(if (isMiniPreview) 5.dp else 14.dp))
                    NextPrayerCountdownBadge(
                        nextPrayerLabel = state.nextPrayerName?.label,
                        countdown = state.nextPrayerCountdown,
                        isBlinking = state.isPreAzanWarning && settings.alertBlinkEnabled,
                        progressFraction = prayerProgress,
                        compact = isMiniPreview
                    )
                    if (settings.showIslamicInsights && !isMiniPreview) {
                        Spacer(modifier = Modifier.height(18.dp))
                        val verses = IslamicContentLibrary.quranVerses
                        val verse = verses[Math.floorMod(state.insightTick, verses.size)]
                        Text(
                            text = "\"${verse.translation}\"  —  ${verse.surahName}: ${verse.ayatNumber}",
                            style = TextStyle(
                                color = palette.textPrimary.copy(alpha = 0.86f),
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 19.sp,
                                shadow = skyShadow
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 620.dp)
                        )
                    }
                }
            } else {
                // Default CLASSIC_16_9: "Masajid Split"
                val clockSize = when {
                    isMiniPreview -> 26.sp
                    maxWidth < 720.dp -> 56.sp
                    maxWidth < 920.dp -> 70.sp
                    else -> 84.sp
                }
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isMiniPreview) 10.dp else 28.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.98f)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.Center
                    ) {
                        LedDigitalClock(
                            hhMm = state.formattedClockHhMm,
                            seconds = state.formattedSeconds,
                            timezoneCode = settings.timezone.code,
                            clockStyle = settings.clockStyle,
                            fontScale = settings.fontScale,
                            showSeconds = settings.showSeconds,
                            mainFontSize = clockSize,
                            compact = isMiniPreview
                        )
                        Spacer(modifier = Modifier.height(if (isMiniPreview) 4.dp else 14.dp))
                        NextPrayerCountdownBadge(
                            nextPrayerLabel = state.nextPrayerName?.label,
                            countdown = state.nextPrayerCountdown,
                            isBlinking = state.isPreAzanWarning && settings.alertBlinkEnabled,
                            progressFraction = prayerProgress,
                            compact = isMiniPreview
                        )
                        if (!isMiniPreview && state.prayerSchedule != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "${state.prayerSchedule.methodLabel} · ${state.prayerSchedule.sourceLabel}",
                                style = TextStyle(
                                    color = palette.textSecondary.copy(alpha = 0.82f),
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    shadow = skyShadow
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.02f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        MasajidInfoSlideStage(
                            announcements = state.announcements,
                            insightTick = state.insightTick,
                            compact = false,
                            miniPreview = isMiniPreview,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                        )
                    }
                }
            }
        }
    } else {
        // Portrait phone / foldable layout
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // Open borderless date + Hijri stack over the sky
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(
                    text = "${state.formattedDayName}, ${state.formattedGregorianDate}",
                    style = TextStyle(
                        color = palette.textPrimary.copy(alpha = 0.94f),
                        fontFamily = OutfitFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        shadow = skyShadow
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = state.formattedHijriDate,
                    style = TextStyle(
                        color = palette.goldAccent,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = skyShadow
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.formattedHijriArabic.isNotBlank()) {
                    Text(
                        text = state.formattedHijriArabic,
                        style = TextStyle(
                            color = palette.textSecondary.copy(alpha = 0.88f),
                            fontFamily = KfgqpcUthmanTahaNaskhFontFamily,
                            fontSize = 17.sp,
                            shadow = skyShadow
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }

            // Monumental unboxed hero clock
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = if (settings.layoutPreset == LayoutPreset.FOCUS_CLOCK) 18.dp else 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LedDigitalClock(
                    hhMm = state.formattedClockHhMm,
                    seconds = state.formattedSeconds,
                    timezoneCode = settings.timezone.code,
                    clockStyle = settings.clockStyle,
                    fontScale = settings.fontScale,
                    showSeconds = settings.showSeconds,
                    mainFontSize = if (settings.layoutPreset == LayoutPreset.FOCUS_CLOCK) 76.sp else 70.sp,
                    showTimezone = false
                )
                NextPrayerCountdownBadge(
                    nextPrayerLabel = state.nextPrayerName?.label,
                    countdown = state.nextPrayerCountdown,
                    isBlinking = state.isPreAzanWarning && settings.alertBlinkEnabled,
                    progressFraction = prayerProgress
                )
            }

            // Unified frosted prayer schedule (vertical list in INFORMATIVE_GRID, 3x2 dock otherwise)
            if (settings.layoutPreset == LayoutPreset.INFORMATIVE_GRID && state.prayerSlots.isNotEmpty()) {
                val panelShape = RoundedCornerShape(20.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(panelShape)
                        .background(palette.surfaceCard.copy(alpha = if (palette.isDark) 0.76f else 0.88f))
                        .border(1.dp, palette.borderSubtle, panelShape)
                        .padding(8.dp)
                ) {
                    PrayerScheduleVerticalList(
                        slots = state.prayerSlots,
                        terbitTime = state.prayerSchedule?.terbitTime,
                        showTerbit = settings.showTerbitTime,
                        blinkNextSlot = state.isPreAzanWarning && settings.alertBlinkEnabled
                    )
                }
            } else {
                PrayerScheduleRow(
                    slots = state.prayerSlots,
                    terbitTime = state.prayerSchedule?.terbitTime,
                    showTerbit = settings.showTerbitTime,
                    fontScale = settings.fontScale,
                    isOnline = state.isOnline,
                    syncError = state.prayerSyncError,
                    onRetrySync = onRetrySync,
                    compactGrid = true,
                    blinkNextSlot = state.isPreAzanWarning && settings.alertBlinkEnabled
                )
            }

            if (settings.showIslamicInsights) {
                MasajidInfoSlideStage(
                    announcements = state.announcements,
                    insightTick = state.insightTick,
                    compact = true,
                    miniPreview = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.prayerSchedule != null) {
                Text(
                    text = "${state.prayerSchedule.methodLabel} · ${state.prayerSchedule.sourceLabel}",
                    style = TextStyle(
                        color = palette.textSecondary.copy(alpha = 0.78f),
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 11.sp,
                        shadow = skyShadow
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}

@Composable
fun MasajidSidebarLayout(
    state: MasajidunUiState,
    isMiniPreview: Boolean,
    prayerProgress: Float?,
    isPreview: Boolean,
    edgeHorizontal: Dp,
    edgeVertical: Dp,
    bottomPaddingForControlBar: Dp,
    onRetrySync: () -> Unit,
    onOpenPrayerSettings: () -> Unit,
    onOpenRunningTextAdmin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val settings = state.settings
    val sidebarShape = RoundedCornerShape(if (isMiniPreview) 10.dp else 22.dp)
    val skyShadow = Shadow(
        color = if (palette.isDark) ClockShadowOnDark else ClockShadowOnLight,
        offset = Offset(0f, 1.5f),
        blurRadius = 8f
    )
    val showStatusBadge = !state.isOnline || state.isSyncingPrayer

    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(
                start = edgeHorizontal,
                end = edgeHorizontal,
                top = edgeVertical,
                bottom = bottomPaddingForControlBar + edgeVertical
            ),
        horizontalArrangement = Arrangement.spacedBy(if (isMiniPreview) 8.dp else 18.dp)
    ) {
        // Left docked frosted sidebar
        BoxWithConstraints(
            modifier = Modifier
                .weight(0.36f)
                .fillMaxHeight()
                .clip(sidebarShape)
                .background(palette.surfaceCard.copy(alpha = if (palette.isDark) 0.78f else 0.88f))
                .border(if (isMiniPreview) 0.6.dp else 1.dp, palette.borderSubtle, sidebarShape)
                .padding(if (isMiniPreview) 6.dp else 16.dp)
        ) {
            val sidebarClockSize = when {
                isMiniPreview -> 15.sp
                maxWidth < 240.dp -> 32.sp
                maxWidth < 310.dp -> 42.sp
                else -> 50.sp
            }
            val isNarrowSidebar = isMiniPreview || maxWidth < 250.dp
            val canClickLocation = !isPreview && !state.isFullscreen

            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (canClickLocation) {
                                Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(
                                        onClickLabel = stringResource(R.string.cd_open_prayer_settings),
                                        onClick = onOpenPrayerSettings
                                    )
                                    .testTag("dashboard_location_header")
                            } else {
                                Modifier
                            }
                        )
                ) {
                    MosqueLogoAvatar(
                        logoUri = settings.logoUri,
                        size = if (isMiniPreview) 14.dp else 36.dp
                    )
                    Spacer(modifier = Modifier.width(if (isMiniPreview) 4.dp else 10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.mosqueName,
                            color = palette.textPrimary,
                            fontFamily = OutfitFontFamily,
                            fontSize = if (isMiniPreview) 7.sp else 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (!isMiniPreview) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = palette.goldAccent.copy(alpha = 0.88f),
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            Text(
                                text = settings.mosqueLocationLabel,
                                color = palette.textSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = if (isMiniPreview) 5.sp else 11.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(if (isMiniPreview) 3.dp else 10.dp))

                LedDigitalClock(
                    hhMm = state.formattedClockHhMm,
                    seconds = state.formattedSeconds,
                    timezoneCode = settings.timezone.code,
                    clockStyle = settings.clockStyle,
                    fontScale = settings.fontScale,
                    showSeconds = settings.showSeconds && !isMiniPreview,
                    mainFontSize = sidebarClockSize,
                    compact = isMiniPreview,
                    showTimezone = !isMiniPreview
                )

                Spacer(modifier = Modifier.height(if (isMiniPreview) 2.dp else 8.dp))

                NextPrayerCountdownBadge(
                    nextPrayerLabel = state.nextPrayerName?.label,
                    countdown = state.nextPrayerCountdown,
                    isBlinking = state.isPreAzanWarning && settings.alertBlinkEnabled,
                    progressFraction = prayerProgress,
                    compact = isNarrowSidebar
                )

                HorizontalDivider(
                    thickness = if (isMiniPreview) 0.5.dp else 0.8.dp,
                    color = palette.borderSubtle,
                    modifier = Modifier.padding(vertical = if (isMiniPreview) 3.dp else 10.dp)
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .then(if (!isMiniPreview) Modifier.verticalScroll(rememberScrollState()) else Modifier),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.prayerSlots.isNotEmpty()) {
                        PrayerScheduleVerticalList(
                            slots = state.prayerSlots,
                            terbitTime = state.prayerSchedule?.terbitTime,
                            showTerbit = settings.showTerbitTime,
                            blinkNextSlot = state.isPreAzanWarning && settings.alertBlinkEnabled,
                            miniPreview = isMiniPreview
                        )
                    } else {
                        PrayerScheduleRow(
                            slots = state.prayerSlots,
                            terbitTime = state.prayerSchedule?.terbitTime,
                            showTerbit = settings.showTerbitTime,
                            fontScale = settings.fontScale,
                            isOnline = state.isOnline,
                            syncError = state.prayerSyncError,
                            onRetrySync = onRetrySync,
                            compactGrid = false,
                            miniPreview = isMiniPreview
                        )
                    }
                }
            }
        }

        // Right open scenic stage
        Column(
            modifier = Modifier
                .weight(0.64f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showStatusBadge && !isMiniPreview) {
                    ConnectivityPill(
                        isOnline = state.isOnline,
                        isFromCache = state.prayerSchedule?.isFromCache ?: false,
                        isSyncing = state.isSyncingPrayer
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${state.formattedDayName}, ${state.formattedGregorianDate}",
                        style = TextStyle(
                            color = palette.textPrimary,
                            fontFamily = OutfitFontFamily,
                            fontSize = if (isMiniPreview) 7.sp else 17.sp,
                            fontWeight = FontWeight.Bold,
                            shadow = skyShadow
                        ),
                        maxLines = 1
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = state.formattedHijriDate,
                            style = TextStyle(
                                color = palette.goldAccent,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = if (isMiniPreview) 6.sp else 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                shadow = skyShadow
                            ),
                            maxLines = 1
                        )
                        if (state.formattedHijriArabic.isNotBlank() && !isMiniPreview) {
                            Text(
                                text = "·",
                                color = palette.textSecondary.copy(alpha = 0.65f),
                                fontSize = 13.sp
                            )
                            Text(
                                text = state.formattedHijriArabic,
                                style = TextStyle(
                                    color = palette.textSecondary,
                                    fontFamily = KfgqpcUthmanTahaNaskhFontFamily,
                                    fontSize = 16.sp,
                                    shadow = skyShadow
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = if (isMiniPreview) 4.dp else 14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (settings.showIslamicInsights) {
                    MasajidInfoSlideStage(
                        announcements = state.announcements,
                        insightTick = state.insightTick,
                        compact = false,
                        miniPreview = isMiniPreview,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                    )
                }
            }

            if (settings.runningTextEnabled) {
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

@Composable
fun MasajidInfoSlideStage(
    announcements: List<AnnouncementEntity>,
    insightTick: Int,
    compact: Boolean,
    miniPreview: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val activeAnnouncements = remember(announcements) {
        announcements.filter { it.isActive && it.title.isNotBlank() }
    }
    val hasAnnouncements = activeAnnouncements.isNotEmpty()
    val totalSlides = if (hasAnnouncements) 4 else 3
    val activeSlide = Math.floorMod(insightTick, totalSlides)

    MihrabFrameBox(
        highlightGold = false,
        cornerRadius = if (miniPreview) 9.dp else 22.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = when {
                        miniPreview -> 7.dp
                        compact -> 18.dp
                        else -> 24.dp
                    },
                    vertical = when {
                        miniPreview -> 6.dp
                        compact -> 16.dp
                        else -> 20.dp
                    }
                ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Crossfade(
                targetState = activeSlide,
                animationSpec = tween(durationMillis = 420),
                label = "masajid_slide_stage",
                modifier = Modifier.fillMaxWidth()
            ) { slideIndex ->
                val contentKind = if (hasAnnouncements) slideIndex else slideIndex + 1
                when (contentKind) {
                    0 -> {
                        val cycleIndex = Math.floorMod(insightTick / totalSlides, activeAnnouncements.size)
                        AnnouncementSlideContent(
                            announcement = activeAnnouncements[cycleIndex],
                            compact = compact,
                            miniPreview = miniPreview
                        )
                    }
                    1 -> {
                        val verses = IslamicContentLibrary.quranVerses
                        val verse = verses[Math.floorMod(insightTick, verses.size)]
                        IslamicVerseSlideContent(
                            tag = "${stringResource(R.string.slide_tag_verse)} · ${verse.surahName}: ${verse.ayatNumber}",
                            icon = Icons.Default.MenuBook,
                            arabic = verse.arabic,
                            translation = verse.translation,
                            compact = compact,
                            miniPreview = miniPreview
                        )
                    }
                    2 -> {
                        val hadiths = IslamicContentLibrary.shortHadiths
                        val hadith = hadiths[Math.floorMod(insightTick, hadiths.size)]
                        IslamicVerseSlideContent(
                            tag = "${stringResource(R.string.slide_tag_hadith)} · ${hadith.narrator}",
                            icon = Icons.Default.AutoAwesome,
                            arabic = hadith.arabic,
                            translation = hadith.translation,
                            compact = compact,
                            miniPreview = miniPreview
                        )
                    }
                    else -> {
                        val asmaList = IslamicContentLibrary.asmaulHusna
                        val duaList = IslamicContentLibrary.dailyDuas
                        val asma = asmaList[Math.floorMod(insightTick * 7, asmaList.size)]
                        val dua = duaList[Math.floorMod(insightTick, duaList.size)]
                        AsmaulHusnaSlideContent(
                            tag = "${stringResource(R.string.slide_tag_asmaul_husna)} · #${asma.number}",
                            arabic = asma.arabic,
                            latin = asma.latin,
                            meaning = asma.meaning,
                            duaTitle = dua.title,
                            duaTranslation = dua.translation,
                            compact = compact,
                            miniPreview = miniPreview
                        )
                    }
                }
            }

            if (!miniPreview) {
                Spacer(modifier = Modifier.height(if (compact) 12.dp else 16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalSlides) { index ->
                        val isSelected = index == activeSlide
                        val dotWidth by animateDpAsState(
                            targetValue = if (isSelected) 18.dp else 5.dp,
                            animationSpec = tween(durationMillis = 280),
                            label = "slide_dot_width"
                        )
                        Box(
                            modifier = Modifier
                                .width(dotWidth)
                                .height(5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) palette.goldAccent
                                    else palette.textSecondary.copy(alpha = 0.34f)
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SlideEyebrow(
    icon: ImageVector,
    label: String,
    miniPreview: Boolean
) {
    val palette = LocalMasajidunPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (miniPreview) 3.dp else 5.dp),
        modifier = Modifier
            .clip(CircleShape)
            .background(palette.primary.copy(alpha = if (palette.isDark) 0.18f else 0.12f))
            .border(0.6.dp, palette.primary.copy(alpha = 0.28f), CircleShape)
            .padding(
                horizontal = if (miniPreview) 5.dp else 10.dp,
                vertical = if (miniPreview) 1.5.dp else 4.dp
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.goldAccent,
            modifier = Modifier.size(if (miniPreview) 6.dp else 12.dp)
        )
        Text(
            text = label,
            color = palette.primary,
            fontFamily = PlusJakartaFontFamily,
            fontSize = if (miniPreview) 5.sp else 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = if (miniPreview) 0.3.sp else 0.9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AnnouncementSlideContent(
    announcement: AnnouncementEntity,
    compact: Boolean,
    miniPreview: Boolean
) {
    val palette = LocalMasajidunPalette.current
    val tagLabel = when (announcement.category.uppercase()) {
        "KAJIAN" -> "KAJIAN MASJID"
        "INFAQ" -> "INFO INFAQ"
        else -> stringResource(R.string.slide_tag_announcement)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(if (miniPreview) 3.dp else 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SlideEyebrow(
                icon = Icons.Default.Campaign,
                label = tagLabel,
                miniPreview = miniPreview
            )
            if (announcement.scheduleText.isNotBlank() && !miniPreview) {
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = announcement.scheduleText,
                        color = palette.goldAccent,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Text(
            text = announcement.title,
            color = palette.textPrimary,
            fontFamily = OutfitFontFamily,
            fontSize = when {
                miniPreview -> 8.sp
                compact -> 18.sp
                else -> 22.sp
            },
            fontWeight = FontWeight.Bold,
            lineHeight = when {
                miniPreview -> 10.sp
                compact -> 24.sp
                else -> 28.sp
            },
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (announcement.description.isNotBlank()) {
            Text(
                text = announcement.description,
                color = palette.textSecondary,
                fontFamily = PlusJakartaFontFamily,
                fontSize = when {
                    miniPreview -> 5.5.sp
                    compact -> 13.sp
                    else -> 14.sp
                },
                lineHeight = when {
                    miniPreview -> 7.5.sp
                    compact -> 19.sp
                    else -> 21.sp
                },
                maxLines = if (miniPreview) 2 else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (announcement.speakerOrOrganizer.isNotBlank() && !miniPreview) {
            Text(
                text = stringResource(R.string.slide_speaker_prefix, announcement.speakerOrOrganizer),
                color = palette.textPrimary.copy(alpha = 0.88f),
                fontFamily = PlusJakartaFontFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun IslamicVerseSlideContent(
    tag: String,
    icon: ImageVector,
    arabic: String,
    translation: String,
    compact: Boolean,
    miniPreview: Boolean
) {
    val palette = LocalMasajidunPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (miniPreview) 3.dp else 10.dp)
    ) {
        SlideEyebrow(icon = icon, label = tag, miniPreview = miniPreview)
        Text(
            text = arabic,
            color = palette.goldAccent,
            fontFamily = KfgqpcUthmanTahaNaskhFontFamily,
            fontSize = when {
                miniPreview -> 9.sp
                compact -> 23.sp
                else -> 26.sp
            },
            lineHeight = when {
                miniPreview -> 13.sp
                compact -> 38.sp
                else -> 42.sp
            },
            textAlign = TextAlign.Center,
            maxLines = if (miniPreview) 2 else 4,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "\"$translation\"",
            color = palette.textPrimary.copy(alpha = 0.92f),
            fontFamily = PlusJakartaFontFamily,
            fontSize = when {
                miniPreview -> 5.5.sp
                compact -> 13.sp
                else -> 14.sp
            },
            lineHeight = when {
                miniPreview -> 7.5.sp
                compact -> 19.sp
                else -> 21.sp
            },
            textAlign = TextAlign.Center,
            maxLines = if (miniPreview) 2 else 3,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AsmaulHusnaSlideContent(
    tag: String,
    arabic: String,
    latin: String,
    meaning: String,
    duaTitle: String,
    duaTranslation: String,
    compact: Boolean,
    miniPreview: Boolean
) {
    val palette = LocalMasajidunPalette.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(if (miniPreview) 2.dp else 6.dp)
    ) {
        SlideEyebrow(icon = Icons.Default.AutoAwesome, label = tag, miniPreview = miniPreview)
        Text(
            text = arabic,
            color = palette.goldAccent,
            fontFamily = KfgqpcUthmanTahaNaskhFontFamily,
            fontSize = when {
                miniPreview -> 13.sp
                compact -> 34.sp
                else -> 40.sp
            },
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        Text(
            text = "$latin — $meaning",
            color = palette.textPrimary,
            fontFamily = OutfitFontFamily,
            fontSize = when {
                miniPreview -> 6.sp
                compact -> 15.sp
                else -> 17.sp
            },
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!miniPreview) {
            Text(
                text = "$duaTitle: \"$duaTranslation\"",
                color = palette.textSecondary,
                fontFamily = PlusJakartaFontFamily,
                fontSize = 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
