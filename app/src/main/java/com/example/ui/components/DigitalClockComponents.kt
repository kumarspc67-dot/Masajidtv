package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ClockStyle
import com.example.data.model.FontScalePreset
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CinzelDisplayFontFamily
import com.example.ui.theme.ClockShadowOnDark
import com.example.ui.theme.ClockShadowOnLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KfgqpcUthmanTahaNaskhFontFamily
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily

@Composable
fun TopMosqueHeader(
    mosqueName: String,
    mosqueLocation: String,
    logoUri: String,
    dayName: String,
    gregorianDate: String,
    hijriDate: String,
    hijriArabic: String,
    timezoneCode: String,
    isOnline: Boolean,
    isFromCache: Boolean,
    isSyncing: Boolean,
    compact: Boolean = false,
    miniPreview: Boolean = false,
    onLocationClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val textShadow = Shadow(
        color = if (palette.isDark) ClockShadowOnDark else ClockShadowOnLight,
        offset = Offset(0f, 1.5f),
        blurRadius = 6f
    )
    val showStatusBadge = !isOnline || isSyncing

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (miniPreview) 2.dp else 4.dp,
                vertical = if (miniPreview) 0.dp else 2.dp
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        val identityModifier = if (onLocationClick != null) {
            Modifier
                .weight(1.3f)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable(
                    onClickLabel = stringResource(R.string.cd_open_prayer_settings),
                    onClick = onLocationClick
                )
                .padding(end = 6.dp)
                .testTag("dashboard_location_header")
        } else {
            Modifier.weight(1.3f)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = identityModifier
        ) {
            MosqueLogoAvatar(
                logoUri = logoUri,
                size = when {
                    miniPreview -> 20.dp
                    compact -> 40.dp
                    else -> 48.dp
                }
            )
            Spacer(modifier = Modifier.width(if (miniPreview) 6.dp else 12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(if (miniPreview) 0.dp else 1.dp)) {
                Text(
                    text = mosqueName,
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontFamily = OutfitFontFamily,
                        fontSize = when {
                            miniPreview -> 9.sp
                            compact -> 16.sp
                            else -> 21.sp
                        },
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.2).sp,
                        shadow = textShadow
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!miniPreview) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = palette.goldAccent.copy(alpha = 0.90f),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = mosqueLocation,
                        style = TextStyle(
                            color = palette.textSecondary,
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = when {
                                miniPreview -> 6.sp
                                compact -> 11.sp
                                else -> 13.sp
                            },
                            fontWeight = FontWeight.Medium,
                            shadow = textShadow
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!compact && !miniPreview) {
                        if (showStatusBadge) {
                            Spacer(modifier = Modifier.width(4.dp))
                            ConnectivityPill(
                                isOnline = isOnline,
                                isFromCache = isFromCache,
                                isSyncing = isSyncing
                            )
                        } else {
                            Spacer(modifier = Modifier.width(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.statusOnline)
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.width(if (miniPreview) 6.dp else 12.dp))

        if (!compact) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$dayName, $gregorianDate",
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontFamily = OutfitFontFamily,
                        fontSize = if (miniPreview) 7.sp else 16.sp,
                        fontWeight = FontWeight.Bold,
                        shadow = textShadow
                    ),
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = hijriDate,
                        style = TextStyle(
                            color = palette.goldAccent,
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = if (miniPreview) 6.sp else 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = textShadow
                        ),
                        maxLines = 1
                    )
                    if (hijriArabic.isNotBlank() && !miniPreview) {
                        Text(
                            text = "·",
                            color = palette.textSecondary.copy(alpha = 0.65f),
                            fontSize = 13.sp
                        )
                        Text(
                            text = hijriArabic,
                            style = TextStyle(
                                color = palette.textSecondary,
                                fontFamily = KfgqpcUthmanTahaNaskhFontFamily,
                                fontSize = 16.sp,
                                shadow = textShadow
                            ),
                            maxLines = 1
                        )
                    }
                }
            }
        } else if (showStatusBadge) {
            ConnectivityPill(
                isOnline = isOnline,
                isFromCache = isFromCache,
                isSyncing = isSyncing
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.surfaceCard.copy(alpha = if (palette.isDark) 0.56f else 0.72f))
                    .border(0.8.dp, palette.borderSubtle, CircleShape)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.statusOnline)
                )
                Text(
                    text = timezoneCode,
                    color = palette.textPrimary,
                    fontFamily = PlusJakartaFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
fun ConnectivityPill(
    isOnline: Boolean,
    isFromCache: Boolean,
    isSyncing: Boolean
) {
    val palette = LocalMasajidunPalette.current
    val color = when {
        !isOnline -> palette.statusOffline
        isSyncing -> palette.goldAccent
        else -> palette.statusOnline
    }
    val label = when {
        !isOnline -> "Offline"
        isSyncing -> "Sinkron..."
        isFromCache -> "Terverifikasi"
        else -> "Online"
    }
    val icon = when {
        !isOnline -> Icons.Default.CloudOff
        isSyncing -> Icons.Default.Sync
        else -> Icons.Default.CloudDone
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .border(0.8.dp, color.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        val syncRotation = if (isSyncing) {
            val transition = rememberInfiniteTransition(label = "connectivity_sync_spin")
            val animated by transition.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1100, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "connectivity_sync_rotation"
            )
            animated
        } else {
            0f
        }
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier
                .size(11.dp)
                .rotate(syncRotation)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun LedDigitalClock(
    hhMm: String,
    seconds: String,
    timezoneCode: String,
    clockStyle: ClockStyle,
    fontScale: FontScalePreset,
    showSeconds: Boolean,
    mainFontSize: TextUnit = 74.sp,
    compact: Boolean = false,
    showTimezone: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val clockFamily: FontFamily = when (clockStyle) {
        ClockStyle.MODERN_FUTURISTIC -> OutfitFontFamily
        ClockStyle.DIGITAL_LED -> ChakraPetchFontFamily
        ClockStyle.CLASSIC_ELEGANT -> CinzelDisplayFontFamily
    }
    val tracking = when (clockStyle) {
        ClockStyle.MODERN_FUTURISTIC -> if (compact) (-0.6).sp else (-2.2).sp
        ClockStyle.DIGITAL_LED -> if (compact) 0.2.sp else 0.5.sp
        ClockStyle.CLASSIC_ELEGANT -> 0.sp
    }
    val scaledSize = mainFontSize * (if (compact) 1f else fontScale.multiplier)
    val parts = hhMm.split(":")
    val hours = parts.getOrElse(0) { "00" }
    val minutes = parts.getOrElse(1) { "00" }

    val secInt = seconds.toIntOrNull() ?: 0
    val colonAlpha by animateFloatAsState(
        targetValue = if (secInt % 2 == 0) 0.96f else 0.42f,
        animationSpec = tween(durationMillis = 360),
        label = "clock_colon_alpha"
    )
    val digitShadow = Shadow(
        color = when {
            !palette.isDark -> ClockShadowOnLight
            clockStyle == ClockStyle.DIGITAL_LED -> palette.primary.copy(alpha = 0.28f)
            else -> ClockShadowOnDark
        },
        offset = Offset(0f, if (compact) 1f else 3f),
        blurRadius = if (compact) 4f else 14f
    )
    val colonColor = when (clockStyle) {
        ClockStyle.DIGITAL_LED -> palette.primary
        ClockStyle.CLASSIC_ELEGANT -> palette.goldAccent
        ClockStyle.MODERN_FUTURISTIC -> palette.textPrimary.copy(alpha = 0.85f)
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        ClockDigitPair(
            value = hours,
            fontFamily = clockFamily,
            fontSize = scaledSize,
            letterSpacing = tracking,
            textColor = palette.textPrimary,
            shadow = digitShadow
        )

        Text(
            text = ":",
            style = TextStyle(
                fontFamily = clockFamily,
                fontSize = scaledSize * 0.86f,
                fontWeight = FontWeight.Bold,
                color = colonColor.copy(alpha = colonAlpha),
                shadow = digitShadow
            ),
            modifier = Modifier.padding(horizontal = if (compact) 1.dp else 3.dp)
        )

        ClockDigitPair(
            value = minutes,
            fontFamily = clockFamily,
            fontSize = scaledSize,
            letterSpacing = tracking,
            textColor = palette.textPrimary,
            shadow = digitShadow
        )

        if (showSeconds) {
            Spacer(modifier = Modifier.width(if (compact) 3.dp else 8.dp))
            Column(
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.Center
            ) {
                AnimatedContent(
                    targetState = seconds,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
                    label = "sec_digit"
                ) { secVal ->
                    Text(
                        text = secVal,
                        style = TextStyle(
                            color = palette.goldAccent,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = (scaledSize.value * 0.31f).coerceIn(if (compact) 8f else 18f, 34f).sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            shadow = digitShadow
                        ),
                        maxLines = 1
                    )
                }
                if (showTimezone) {
                    Text(
                        text = timezoneCode,
                        style = TextStyle(
                            color = palette.textSecondary.copy(alpha = 0.85f),
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = if (compact) 5.sp else 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (compact) 0.5.sp else 1.4.sp,
                            shadow = digitShadow
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockDigitPair(
    value: String,
    fontFamily: FontFamily,
    fontSize: TextUnit,
    letterSpacing: TextUnit,
    textColor: androidx.compose.ui.graphics.Color,
    shadow: Shadow
) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (slideInVertically(tween(260)) { it / 4 } + fadeIn(tween(260))) togetherWith
                (slideOutVertically(tween(200)) { -it / 4 } + fadeOut(tween(200)))
        },
        label = "clock_digit"
    ) { target ->
        Text(
            text = target,
            style = TextStyle(
                fontFamily = fontFamily,
                fontSize = fontSize,
                lineHeight = fontSize * 1.02f,
                letterSpacing = letterSpacing,
                fontWeight = FontWeight.Bold,
                color = textColor,
                fontFeatureSettings = "tnum",
                shadow = shadow
            ),
            maxLines = 1
        )
    }
}

@Composable
fun NextPrayerCountdownBadge(
    nextPrayerLabel: String?,
    countdown: String,
    isBlinking: Boolean = false,
    progressFraction: Float? = null,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val blinkPulse = if (isBlinking) {
        val value by rememberInfiniteTransition(label = "next_prayer_blink").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(550, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "next_prayer_blink_alpha"
        )
        value
    } else {
        0f
    }

    val shape = CircleShape
    val borderColor = if (isBlinking) {
        palette.goldAccent.copy(alpha = 0.55f + 0.45f * blinkPulse)
    } else {
        palette.borderSubtle
    }
    val bgColor = if (isBlinking) {
        palette.alertBanner.copy(alpha = 0.24f + 0.24f * blinkPulse)
    } else {
        palette.surfaceCard.copy(alpha = if (palette.isDark) 0.68f else 0.84f)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .drawWithContent {
                drawContent()
                if (progressFraction != null) {
                    val frac = progressFraction.coerceIn(0f, 1f)
                    if (frac > 0.001f) {
                        val barHeight = (if (compact) 1.5.dp else 2.2.dp).toPx()
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(palette.primary, palette.goldAccent),
                                startX = 0f,
                                endX = size.width
                            ),
                            topLeft = Offset(0f, size.height - barHeight),
                            size = Size(size.width * frac, barHeight)
                        )
                    }
                }
            }
            .border(if (isBlinking) 1.4.dp else 1.dp, borderColor, shape)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 16.dp,
                vertical = if (compact) 3.dp else 8.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 4.dp else 7.dp)
                    .clip(CircleShape)
                    .background(if (isBlinking) palette.goldAccent else palette.primary)
            )
            Text(
                text = when {
                    nextPrayerLabel != null && isBlinking ->
                        stringResource(R.string.prayer_soon_label, nextPrayerLabel)
                    nextPrayerLabel != null ->
                        stringResource(R.string.prayer_toward_label, nextPrayerLabel)
                    else -> "JADWAL SALAT"
                },
                color = if (isBlinking) palette.textPrimary else palette.textSecondary,
                fontFamily = PlusJakartaFontFamily,
                fontSize = if (compact) 6.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (compact) 0.5.sp else 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(if (compact) 7.dp else 13.dp)
                    .background(palette.borderSubtle)
            )
            Text(
                text = "-$countdown",
                style = TextStyle(
                    color = palette.goldAccent,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 7.sp else 15.sp,
                    fontFeatureSettings = "tnum"
                ),
                maxLines = 1
            )
        }
    }
}
