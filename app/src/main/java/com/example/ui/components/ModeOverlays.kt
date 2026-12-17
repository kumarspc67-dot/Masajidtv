package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneDisabled
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AnnouncementEntity
import com.example.data.model.IslamicContentLibrary
import com.example.data.model.MosqueSettings
import com.example.data.model.PrayerName
import com.example.ui.theme.AmiriArabicFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.SholatInkMuted
import com.example.ui.theme.SholatInkPrimary
import com.example.ui.theme.SholatInkSecondary
import java.util.Locale

@Composable
fun AzanModeContent(
    prayerName: PrayerName,
    remainingSeconds: Int,
    totalSeconds: Int,
    mosqueName: String,
    blinkEnabled: Boolean,
    soundEnabled: Boolean,
    isMuted: Boolean,
    isPreview: Boolean,
    onSkipToIqamah: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val blinkPulse = rememberAlertBlinkPulse(enabled = blinkEnabled, durationMillis = 480, label = "azan")
    val iconScale = if (blinkEnabled) 0.96f + 0.09f * blinkPulse else 1f
    val rawProgress = (remainingSeconds.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 350),
        label = "azan_progress"
    )
    val formattedRemaining = formatMmSs(remainingSeconds)

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxHeight < 240.dp || maxWidth < 320.dp
        val isMedium = maxHeight < 380.dp && !isCompact

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = if (isCompact) 10.dp else 20.dp, vertical = if (isCompact) 4.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (!isCompact) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(if (isMedium) 76.dp else 98.dp)
                ) {
                    if (blinkEnabled) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val baseRadius = size.minDimension * 0.36f
                            val haloRadius = baseRadius + size.minDimension * 0.14f * blinkPulse
                            drawCircle(
                                color = palette.goldAccent.copy(alpha = (1f - blinkPulse) * 0.55f),
                                radius = haloRadius,
                                style = Stroke(width = 3.dp.toPx())
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .scale(iconScale)
                            .clip(CircleShape)
                            .background(palette.goldAccent.copy(alpha = 0.16f + 0.22f * blinkPulse))
                            .border(
                                width = (2.0f + 1.2f * blinkPulse).dp,
                                color = palette.goldAccent.copy(alpha = 0.72f + 0.28f * blinkPulse),
                                shape = CircleShape
                            )
                            .padding(if (isMedium) 14.dp else 18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = palette.goldAccent,
                            modifier = Modifier.size(if (isMedium) 32.dp else 40.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(if (isMedium) 8.dp else 14.dp))
                Text(
                    text = "حَيَّ عَلَى الصَّلَاةِ • حَيَّ عَلَى الْفَلَاحِ",
                    color = palette.goldAccent,
                    fontFamily = AmiriArabicFontFamily,
                    fontSize = if (isMedium) 24.sp else 30.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(if (isMedium) 6.dp else 10.dp))
            }

            // Blinking arrival badge
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.goldAccent.copy(alpha = 0.16f + 0.34f * blinkPulse))
                    .border(
                        width = if (blinkEnabled) (1.2f + 1.0f * blinkPulse).dp else 1.2.dp,
                        color = palette.goldAccent.copy(alpha = 0.65f + 0.35f * blinkPulse),
                        shape = CircleShape
                    )
                    .padding(
                        horizontal = if (isCompact) 10.dp else 18.dp,
                        vertical = if (isCompact) 2.dp else 6.dp
                    )
            ) {
                Text(
                    text = stringResource(R.string.alert_azan_arrived_badge),
                    color = if (blinkEnabled && blinkPulse > 0.6f) palette.textPrimary else palette.goldAccent,
                    fontSize = if (isCompact) 10.sp else if (isMedium) 14.sp else 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (isCompact) 1.2.sp else 2.6.sp,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 8.dp))
            Text(
                text = "SHOLAT ${prayerName.label}",
                color = palette.textPrimary,
                fontFamily = OrbitronFontFamily,
                fontSize = if (isCompact) 22.sp else if (isMedium) 36.sp else 46.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alpha(if (blinkEnabled) 0.78f + 0.22f * blinkPulse else 1f)
            )

            if (!isCompact) {
                Spacer(modifier = Modifier.height(if (isMedium) 6.dp else 10.dp))
                Text(
                    text = "$mosqueName • Hentikan aktivitas sejenak & jawab seruan azan",
                    color = palette.textSecondary,
                    fontSize = if (isMedium) 13.sp else 15.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 14.dp))
            Column(
                modifier = Modifier
                    .widthIn(max = if (isCompact) 220.dp else 400.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.surfaceElevated.copy(alpha = 0.92f))
                    .border(
                        width = 1.2.dp,
                        color = palette.goldAccent.copy(alpha = 0.35f + 0.40f * blinkPulse),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = if (isCompact) 10.dp else 16.dp, vertical = if (isCompact) 4.dp else 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.alert_azan_countdown_to_iqamah, formattedRemaining),
                    color = palette.goldAccent,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (isCompact) 10.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(if (isCompact) 3.dp else 8.dp))
                AlertProgressBar(
                    progress = animatedProgress,
                    startColor = palette.goldAccent,
                    endColor = palette.primary,
                    heightDp = if (isCompact) 4 else 6
                )
            }

            if (!isPreview && !isCompact) {
                Spacer(modifier = Modifier.height(if (isMedium) 10.dp else 16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onSkipToIqamah,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.goldAccent,
                            contentColor = palette.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("azan_skip_to_iqamah_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_start_iqamah_now),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                    if (soundEnabled) {
                        MuteAlertOutlinedButton(
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            testTag = "azan_toggle_mute_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IqamahModeContent(
    prayerName: PrayerName,
    remainingSeconds: Int,
    totalSeconds: Int,
    warningSeconds: Int,
    isIqamahReached: Boolean,
    blinkEnabled: Boolean,
    soundEnabled: Boolean,
    isMuted: Boolean,
    isPreview: Boolean,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val safeWarning = warningSeconds.coerceIn(3, 60)
    val isWarning = !isIqamahReached && remainingSeconds in 1..safeWarning
    val shouldBlink = blinkEnabled && (isIqamahReached || isWarning)
    val blinkPulse = rememberAlertBlinkPulse(
        enabled = shouldBlink,
        durationMillis = if (isIqamahReached) 460 else 420,
        label = "iqamah"
    )
    val formatted = formatMmSs(remainingSeconds)
    val rawProgress = (remainingSeconds.toFloat() / totalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 350),
        label = "iqamah_progress"
    )

    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxHeight < 240.dp || maxWidth < 320.dp
        val isMedium = maxHeight < 380.dp && !isCompact

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .padding(horizontal = if (isCompact) 10.dp else 20.dp, vertical = if (isCompact) 4.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (isIqamahReached) {
                val cardScale = if (shouldBlink) 0.98f + 0.045f * blinkPulse else 1f
                Box(
                    modifier = Modifier
                        .scale(cardScale)
                        .clip(RoundedCornerShape(if (isCompact) 14.dp else 26.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    palette.goldAccent.copy(alpha = if (shouldBlink) 0.80f + 0.20f * blinkPulse else 1f),
                                    palette.primary.copy(alpha = if (shouldBlink) 0.74f + 0.26f * blinkPulse else 0.94f)
                                )
                            )
                        )
                        .border(
                            width = if (shouldBlink) (2.5f + 2.5f * blinkPulse).dp else 2.5.dp,
                            color = palette.textPrimary.copy(alpha = if (shouldBlink) 0.35f + 0.65f * blinkPulse else 0.55f),
                            shape = RoundedCornerShape(if (isCompact) 14.dp else 26.dp)
                        )
                        .padding(
                            horizontal = if (isCompact) 18.dp else 36.dp,
                            vertical = if (isCompact) 8.dp else 24.dp
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (!isCompact) {
                            Text(
                                text = "أَقِيمُوا صُفُوفَكُمْ",
                                color = palette.onPrimary.copy(alpha = 0.92f),
                                fontFamily = AmiriArabicFontFamily,
                                fontSize = if (isMedium) 24.sp else 30.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                        Text(
                            text = stringResource(R.string.alert_iqamah_title),
                            color = palette.onPrimary,
                            fontFamily = OrbitronFontFamily,
                            fontSize = if (isCompact) 24.sp else if (isMedium) 44.sp else 58.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = if (isCompact) 3.sp else 5.sp,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 8.dp))
                        Text(
                            text = stringResource(R.string.alert_iqamah_subtitle, prayerName.label),
                            color = palette.onPrimary,
                            fontSize = if (isCompact) 10.sp else if (isMedium) 15.sp else 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        if (!isCompact) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.alert_iqamah_starting_soon),
                                color = palette.onPrimary.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            )
                        }
                    }
                }
                if (!isPreview && !isCompact && soundEnabled) {
                    Spacer(modifier = Modifier.height(14.dp))
                    MuteAlertOutlinedButton(
                        isMuted = isMuted,
                        onToggleMute = onToggleMute,
                        testTag = "iqamah_toggle_mute_button"
                    )
                }
            } else {
                val accentColor = if (isWarning) palette.statusOffline else palette.goldAccent

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (isWarning) {
                                accentColor.copy(alpha = 0.16f + 0.28f * blinkPulse)
                            } else {
                                palette.surfaceElevated.copy(alpha = 0.85f)
                            }
                        )
                        .border(
                            width = if (isWarning) (1.2f + 1.0f * blinkPulse).dp else 1.dp,
                            color = accentColor.copy(alpha = if (isWarning) 0.70f + 0.30f * blinkPulse else 0.45f),
                            shape = CircleShape
                        )
                        .padding(
                            horizontal = if (isCompact) 10.dp else 16.dp,
                            vertical = if (isCompact) 2.dp else 6.dp
                        )
                ) {
                    Icon(
                        imageVector = if (isWarning) Icons.Default.NotificationsActive else Icons.Default.Timer,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(if (isCompact) 13.dp else 22.dp)
                    )
                    Spacer(modifier = Modifier.width(if (isCompact) 4.dp else 8.dp))
                    Text(
                        text = if (isWarning) {
                            stringResource(R.string.alert_iqamah_preparing, prayerName.label)
                        } else {
                            stringResource(R.string.alert_iqamah_heading, prayerName.label)
                        },
                        color = accentColor,
                        fontSize = if (isCompact) 10.sp else if (isMedium) 15.sp else 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (isCompact) 1.sp else 1.8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 14.dp))
                Column(
                    modifier = Modifier
                        .widthIn(min = if (isCompact) 160.dp else 280.dp, max = if (isCompact) 230.dp else 440.dp)
                        .scale(if (shouldBlink) 1.0f + 0.03f * blinkPulse else 1f)
                        .clip(RoundedCornerShape(if (isCompact) 16.dp else 28.dp))
                        .background(
                            if (isWarning) {
                                accentColor.copy(alpha = 0.10f + 0.22f * blinkPulse)
                            } else {
                                palette.surfaceCard
                            }
                        )
                        .border(
                            width = if (isWarning) (2.5f + 1.8f * blinkPulse).dp else 2.5.dp,
                            color = accentColor.copy(alpha = if (shouldBlink) 0.55f + 0.45f * blinkPulse else 1f),
                            shape = RoundedCornerShape(if (isCompact) 16.dp else 28.dp)
                        )
                        .padding(
                            horizontal = if (isCompact) 16.dp else 40.dp,
                            vertical = if (isCompact) 4.dp else if (isMedium) 12.dp else 18.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatted,
                        style = TextStyle(
                            color = if (isWarning && shouldBlink) {
                                accentColor.copy(alpha = 0.68f + 0.32f * blinkPulse)
                            } else {
                                palette.textPrimary
                            },
                            fontFamily = OrbitronFontFamily,
                            fontSize = if (isCompact) 28.sp else if (isMedium) 60.sp else 78.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(if (isCompact) 3.dp else 10.dp))
                    AlertProgressBar(
                        progress = animatedProgress,
                        startColor = accentColor,
                        endColor = palette.goldAccent,
                        heightDp = if (isCompact) 4 else 7
                    )
                }

                if (!isCompact) {
                    Spacer(modifier = Modifier.height(if (isMedium) 10.dp else 16.dp))
                    Text(
                        text = "الدُّعَاءُ لَا يُرَدُّ بَيْنَ الْأَذَانِ وَالْإِقَامَةِ",
                        color = palette.primary,
                        fontFamily = AmiriArabicFontFamily,
                        fontSize = if (isMedium) 20.sp else 24.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Manfaatkan waktu antara azan & iqamah untuk berdoa dan salat sunnah qabliyah.",
                        color = palette.textSecondary,
                        fontSize = if (isMedium) 12.sp else 14.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isPreview && soundEnabled) {
                        Spacer(modifier = Modifier.height(if (isMedium) 8.dp else 12.dp))
                        MuteAlertOutlinedButton(
                            isMuted = isMuted,
                            onToggleMute = onToggleMute,
                            testTag = "iqamah_toggle_mute_button"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberAlertBlinkPulse(
    enabled: Boolean,
    durationMillis: Int,
    label: String
): Float {
    if (!enabled) return 0f
    val value by rememberInfiniteTransition(label = "${label}_blink").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "${label}_blink_pulse"
    )
    return value
}

@Composable
private fun AlertProgressBar(
    progress: Float,
    startColor: Color,
    endColor: Color,
    heightDp: Int
) {
    val palette = LocalMasajidunPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(CircleShape)
            .background(palette.borderSubtle.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(startColor, endColor)))
        )
    }
}

@Composable
private fun MuteAlertOutlinedButton(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
    testTag: String
) {
    val palette = LocalMasajidunPalette.current
    OutlinedButton(
        onClick = onToggleMute,
        border = BorderStroke(1.2.dp, palette.goldAccent.copy(alpha = 0.72f)),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = palette.surfaceElevated.copy(alpha = 0.80f),
            contentColor = palette.textPrimary
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (isMuted) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
            contentDescription = stringResource(
                if (isMuted) R.string.cd_unmute_alert else R.string.cd_mute_alert
            ),
            tint = palette.goldAccent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(
                if (isMuted) R.string.action_unmute_alert else R.string.action_mute_alert
            ),
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp
        )
    }
}

private fun formatMmSs(totalSeconds: Int): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
fun SholatModeContent(
    prayerName: PrayerName,
    hhMm: String,
    remainingSeconds: Int,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val calmPulse by rememberInfiniteTransition(label = "sholat_halo").animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sholat_halo_alpha"
    )
    val formattedRemaining = formatMmSs(remainingSeconds)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("mode_content_sholat"),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxHeight < 200.dp || maxWidth < 320.dp
        val isMedium = maxHeight < 360.dp && !isCompact

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 700.dp)
                .padding(horizontal = if (isCompact) 14.dp else 28.dp, vertical = if (isCompact) 8.dp else 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (isCompact) 42.dp else if (isMedium) 68.dp else 88.dp)
                    .clip(CircleShape)
                    .background(palette.goldAccent.copy(alpha = 0.08f))
                    .border(
                        width = if (isCompact) 1.dp else 1.5.dp,
                        color = palette.goldAccent.copy(alpha = calmPulse),
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.PhoneDisabled,
                    contentDescription = null,
                    tint = palette.goldAccent.copy(alpha = 0.86f),
                    modifier = Modifier.size(if (isCompact) 20.dp else if (isMedium) 32.dp else 40.dp)
                )
            }

            Spacer(modifier = Modifier.height(if (isCompact) 6.dp else if (isMedium) 14.dp else 20.dp))
            Text(
                text = "SHOLAT ${prayerName.label} SEDANG BERLANGSUNG",
                color = SholatInkPrimary,
                fontFamily = OrbitronFontFamily,
                fontSize = if (isCompact) 12.sp else if (isMedium) 22.sp else 30.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = if (isCompact) 1.sp else 2.2.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 12.dp))
            Text(
                text = "أَقِيمُوا الصَّلَاةَ وَخَشِّعُوا فِيهَا",
                color = palette.goldAccent.copy(alpha = 0.88f),
                fontFamily = AmiriArabicFontFamily,
                fontSize = if (isCompact) 15.sp else if (isMedium) 24.sp else 32.sp,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (!isCompact) {
                Spacer(modifier = Modifier.height(if (isMedium) 8.dp else 12.dp))
                Text(
                    text = "Harap tenang, luruskan & rapatkan shaf, serta nonaktifkan atau silent handphone Anda.",
                    color = SholatInkSecondary,
                    fontSize = if (isMedium) 14.sp else 16.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.mode_sholat_calm_note),
                    color = SholatInkMuted,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(if (isCompact) 6.dp else if (isMedium) 14.dp else 22.dp))
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(SholatInkPrimary.copy(alpha = 0.06f))
                    .border(1.dp, SholatInkPrimary.copy(alpha = 0.14f), CircleShape)
                    .padding(
                        horizontal = if (isCompact) 10.dp else 18.dp,
                        vertical = if (isCompact) 3.dp else 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 6.dp else 10.dp)
            ) {
                Text(
                    text = hhMm,
                    color = SholatInkPrimary.copy(alpha = 0.85f),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (isCompact) 10.sp else 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "•",
                    color = palette.goldAccent.copy(alpha = 0.65f),
                    fontSize = if (isCompact) 10.sp else 14.sp
                )
                Text(
                    text = if (isCompact) "Sisa $formattedRemaining" else "Sisa Durasi Mode Sholat: $formattedRemaining",
                    color = SholatInkMuted,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = if (isCompact) 9.sp else 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun JumatModeContent(
    settings: MosqueSettings,
    hhMm: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("mode_content_jumat"),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxHeight < 220.dp || maxWidth < 340.dp
        val isMedium = maxHeight < 400.dp && !isCompact
        val isWide = maxWidth >= 560.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 880.dp)
                .then(if (!isCompact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = if (isCompact) 8.dp else 18.dp, vertical = if (isCompact) 4.dp else 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.18f))
                    .border(1.dp, palette.goldAccent.copy(alpha = 0.55f), CircleShape)
                    .padding(
                        horizontal = if (isCompact) 10.dp else 18.dp,
                        vertical = if (isCompact) 2.dp else 7.dp
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.Mosque,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(if (isCompact) 14.dp else if (isMedium) 22.dp else 26.dp)
                )
                Spacer(modifier = Modifier.width(if (isCompact) 5.dp else 10.dp))
                Text(
                    text = stringResource(R.string.mode_jumat_badge),
                    color = palette.goldAccent,
                    fontFamily = OrbitronFontFamily,
                    fontSize = if (isCompact) 10.sp else if (isMedium) 17.sp else 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (isCompact) 0.8.sp else 1.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isCompact) {
                Spacer(modifier = Modifier.height(if (isMedium) 8.dp else 14.dp))
                Text(
                    text = "إِذَا قُلْتَ لِصَاحِبِكَ يَوْمَ الْجُمُعَةِ أَنْصِتْ وَالْإِمَامُ يَخْطُبُ فَقَدْ لَغَوْتَ",
                    color = palette.textPrimary,
                    fontFamily = AmiriArabicFontFamily,
                    fontSize = if (isMedium) 20.sp else 26.sp,
                    lineHeight = if (isMedium) 32.sp else 40.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.mode_jumat_etiquette),
                    color = palette.primary,
                    fontSize = if (isMedium) 12.sp else 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(if (isCompact) 5.dp else if (isMedium) 12.dp else 18.dp))

            if (isWide || isCompact) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 12.dp)
                ) {
                    JumatOfficerCard(
                        role = "KHATIB",
                        name = settings.jumatKhatib,
                        icon = Icons.Default.RecordVoiceOver,
                        compact = isCompact,
                        horizontal = false,
                        modifier = Modifier.weight(1f)
                    )
                    JumatOfficerCard(
                        role = "IMAM",
                        name = settings.jumatImam,
                        icon = Icons.Default.Person,
                        compact = isCompact,
                        horizontal = false,
                        modifier = Modifier.weight(1f)
                    )
                    JumatOfficerCard(
                        role = "MUADZIN",
                        name = settings.jumatMuadzin,
                        icon = Icons.Default.Campaign,
                        compact = isCompact,
                        horizontal = false,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    JumatOfficerCard(
                        role = "KHATIB",
                        name = settings.jumatKhatib,
                        icon = Icons.Default.RecordVoiceOver,
                        compact = false,
                        horizontal = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    JumatOfficerCard(
                        role = "IMAM",
                        name = settings.jumatImam,
                        icon = Icons.Default.Person,
                        compact = false,
                        horizontal = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    JumatOfficerCard(
                        role = "MUADZIN / BILAL",
                        name = settings.jumatMuadzin,
                        icon = Icons.Default.Campaign,
                        compact = false,
                        horizontal = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(if (isCompact) 10.dp else 16.dp))
                    .background(palette.surfaceElevated.copy(alpha = 0.92f))
                    .border(
                        width = 1.2.dp,
                        color = palette.goldAccent.copy(alpha = 0.50f),
                        shape = RoundedCornerShape(if (isCompact) 10.dp else 16.dp)
                    )
                    .padding(horizontal = if (isCompact) 10.dp else 18.dp, vertical = if (isCompact) 4.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "TEMA KHUTBAH JUMAT",
                        color = palette.goldAccent,
                        fontSize = if (isCompact) 7.sp else 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        maxLines = 1
                    )
                    Text(
                        text = settings.jumatTopic,
                        color = palette.textPrimary,
                        fontSize = if (isCompact) 9.sp else if (isMedium) 15.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = if (isCompact) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = hhMm,
                    style = TextStyle(
                        color = palette.primary,
                        fontFamily = OrbitronFontFamily,
                        fontSize = if (isCompact) 12.sp else if (isMedium) 22.sp else 28.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun JumatOfficerCard(
    role: String,
    name: String,
    icon: ImageVector,
    compact: Boolean,
    horizontal: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val shape = RoundedCornerShape(if (compact) 8.dp else 14.dp)

    if (horizontal) {
        Row(
            modifier = modifier
                .clip(shape)
                .background(palette.surfaceCard.copy(alpha = 0.92f))
                .border(1.dp, palette.borderSubtle, shape)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(palette.goldAccent.copy(alpha = 0.14f))
                    .border(1.dp, palette.goldAccent.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(19.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = role,
                    color = palette.goldAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )
                Text(
                    text = name,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    } else {
        Column(
            modifier = modifier
                .clip(shape)
                .background(palette.surfaceCard.copy(alpha = 0.92f))
                .border(1.dp, palette.borderSubtle, shape)
                .padding(horizontal = if (compact) 6.dp else 14.dp, vertical = if (compact) 4.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (!compact) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.goldAccent.copy(alpha = 0.14f))
                        .border(1.dp, palette.goldAccent.copy(alpha = 0.35f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
            Text(
                text = role,
                color = palette.goldAccent,
                fontSize = if (compact) 7.sp else 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(if (compact) 1.dp else 4.dp))
            Text(
                text = name,
                color = palette.textPrimary,
                fontSize = if (compact) 8.sp else 16.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun PengumumanModeContent(
    announcements: List<AnnouncementEntity>,
    hhMm: String = "",
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val active = announcements.filter { it.isActive }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("mode_content_pengumuman"),
        contentAlignment = Alignment.TopCenter
    ) {
        val isCompact = maxHeight < 180.dp || maxWidth < 340.dp
        val useTwoColumns = !isCompact && maxWidth >= 600.dp && active.size > 1

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 1040.dp)
                .padding(horizontal = if (isCompact) 8.dp else 16.dp, vertical = if (isCompact) 4.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = palette.goldAccent,
                        modifier = Modifier.size(if (isCompact) 14.dp else 26.dp)
                    )
                    Text(
                        text = "INFORMASI & AGENDA MASJID",
                        color = palette.goldAccent,
                        fontFamily = OrbitronFontFamily,
                        fontSize = if (isCompact) 10.sp else 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!isCompact) {
                        Text(
                            text = stringResource(R.string.mode_pengumuman_count, active.size),
                            color = palette.primary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(palette.primary.copy(alpha = 0.16f))
                                .border(0.8.dp, palette.primary.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
                if (hhMm.isNotBlank() && !isCompact) {
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = hhMm,
                        style = TextStyle(
                            color = palette.textPrimary,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(if (isCompact) 4.dp else 12.dp))
            if (active.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.surfaceCard.copy(alpha = 0.80f))
                        .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
                        .padding(if (isCompact) 10.dp else 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = palette.goldAccent.copy(alpha = 0.65f),
                        modifier = Modifier.size(if (isCompact) 20.dp else 40.dp)
                    )
                    Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 10.dp))
                    Text(
                        text = stringResource(R.string.mode_pengumuman_empty_title),
                        color = palette.textPrimary,
                        fontSize = if (isCompact) 10.sp else 17.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (!isCompact) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.mode_pengumuman_empty_subtitle),
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (useTwoColumns) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(active.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            pair.forEach { item ->
                                AnnouncementBulletinCard(
                                    item = item,
                                    compact = false,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(if (isCompact) 4.dp else 10.dp),
                    contentPadding = PaddingValues(bottom = if (isCompact) 4.dp else 12.dp)
                ) {
                    items(if (isCompact) active.take(2) else active, key = { it.id }) { item ->
                        AnnouncementBulletinCard(
                            item = item,
                            compact = isCompact,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnouncementBulletinCard(
    item: AnnouncementEntity,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val shape = RoundedCornerShape(if (compact) 10.dp else 16.dp)

    Column(
        modifier = modifier
            .clip(shape)
            .background(palette.surfaceCard.copy(alpha = 0.92f))
            .border(1.dp, palette.borderSubtle, shape)
            .padding(if (compact) 7.dp else 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.primary.copy(alpha = 0.18f))
                    .padding(horizontal = if (compact) 5.dp else 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = item.category,
                    color = palette.primary,
                    fontSize = if (compact) 7.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
            if (item.scheduleText.isNotBlank()) {
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = item.scheduleText,
                    color = palette.goldAccent,
                    fontSize = if (compact) 7.sp else 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Spacer(modifier = Modifier.height(if (compact) 2.dp else 8.dp))
        Text(
            text = item.title,
            color = palette.textPrimary,
            fontSize = if (compact) 9.sp else 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = if (compact) 1 else 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!compact && item.description.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.description,
                color = palette.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!compact && item.speakerOrOrganizer.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Pemateri / Penyelenggara: ${item.speakerOrOrganizer}",
                color = palette.primary,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun IstirahatModeContent(
    hhMm: String,
    insightTick: Int,
    isFullscreen: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val verses = IslamicContentLibrary.quranVerses
    val verse = verses[insightTick % verses.size]
    val asma = IslamicContentLibrary.asmaulHusna[(insightTick * 3) % IslamicContentLibrary.asmaulHusna.size]

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .testTag("mode_content_istirahat"),
        contentAlignment = Alignment.Center
    ) {
        val isCompact = maxHeight < 200.dp || maxWidth < 340.dp
        val isMedium = maxHeight < 400.dp && !isCompact

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
                .then(if (!isCompact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = if (isCompact) 10.dp else 22.dp, vertical = if (isCompact) 4.dp else 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompact) 5.dp else 8.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(palette.primary.copy(alpha = 0.16f))
                    .border(1.dp, palette.goldAccent.copy(alpha = 0.42f), CircleShape)
                    .padding(
                        horizontal = if (isCompact) 10.dp else 16.dp,
                        vertical = if (isCompact) 2.dp else 5.dp
                    )
            ) {
                Icon(
                    imageVector = Icons.Default.SelfImprovement,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(if (isCompact) 12.dp else 18.dp)
                )
                Text(
                    text = stringResource(R.string.mode_istirahat_badge),
                    color = palette.primary,
                    fontSize = if (isCompact) 8.sp else 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!isCompact) {
                Spacer(modifier = Modifier.height(if (isMedium) 6.dp else 12.dp))
                Text(
                    text = hhMm,
                    style = TextStyle(
                        color = palette.textPrimary,
                        fontFamily = if (isFullscreen) OrbitronFontFamily else JetBrainsMonoFontFamily,
                        fontSize = if (isFullscreen && !isMedium) 46.sp else if (isMedium) 30.sp else 36.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(if (isCompact) 5.dp else if (isMedium) 10.dp else 16.dp))
            MihrabFrameBox(
                highlightGold = true,
                cornerRadius = if (isCompact) 12.dp else 22.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            horizontal = if (isCompact) 12.dp else 26.dp,
                            vertical = if (isCompact) 6.dp else if (isMedium) 14.dp else 24.dp
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = verse.arabic,
                        color = palette.goldAccent,
                        fontFamily = AmiriArabicFontFamily,
                        fontSize = if (isCompact) 14.sp else if (isMedium) 24.sp else 32.sp,
                        lineHeight = if (isCompact) 20.sp else if (isMedium) 38.sp else 50.sp,
                        textAlign = TextAlign.Center,
                        maxLines = if (isCompact) 1 else 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(if (isCompact) 2.dp else 10.dp))
                    Text(
                        text = "\"${verse.translation}\"",
                        color = palette.textPrimary,
                        fontSize = if (isCompact) 8.sp else if (isMedium) 14.sp else 17.sp,
                        lineHeight = if (isCompact) 11.sp else 24.sp,
                        textAlign = TextAlign.Center,
                        maxLines = if (isCompact) 2 else 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!isCompact) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${verse.surahName} : ${verse.ayatNumber}",
                            color = palette.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }

            if (!isCompact) {
                Spacer(modifier = Modifier.height(if (isMedium) 10.dp else 16.dp))
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.surfaceCard.copy(alpha = 0.90f))
                        .border(1.dp, palette.borderSubtle, CircleShape)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "#${asma.number}",
                        color = palette.goldAccent,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = asma.arabic,
                        color = palette.goldAccent,
                        fontFamily = AmiriArabicFontFamily,
                        fontSize = 20.sp
                    )
                    Text(
                        text = "${asma.latin} — ${asma.meaning}",
                        color = palette.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
