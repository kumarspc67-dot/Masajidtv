package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.FontScalePreset
import com.example.data.model.PrayerName
import com.example.data.model.PrayerTimeSlot
import com.example.ui.theme.KfgqpcUthmanTahaNaskhFontFamily
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily

sealed interface OrderedPrayerItem {
    data class Prayer(val slot: PrayerTimeSlot) : OrderedPrayerItem
    data class Syuruq(val time24: String) : OrderedPrayerItem
}

fun buildOrderedPrayerItems(
    slots: List<PrayerTimeSlot>,
    terbitTime: String?,
    showTerbit: Boolean
): List<OrderedPrayerItem> {
    if (slots.isEmpty()) return emptyList()
    val includeSyuruq = showTerbit && !terbitTime.isNullOrBlank()
    val result = mutableListOf<OrderedPrayerItem>()
    var insertedSyuruq = false
    for (slot in slots) {
        result += OrderedPrayerItem.Prayer(slot)
        if (includeSyuruq && !insertedSyuruq && slot.prayer == PrayerName.SUBUH) {
            result += OrderedPrayerItem.Syuruq(terbitTime!!)
            insertedSyuruq = true
        }
    }
    if (includeSyuruq && !insertedSyuruq) {
        result.add(0, OrderedPrayerItem.Syuruq(terbitTime!!))
    }
    return result
}

private fun OrderedPrayerItem.isHighlightedNext(): Boolean =
    this is OrderedPrayerItem.Prayer && slot.isNext

@Composable
fun PrayerScheduleRow(
    slots: List<PrayerTimeSlot>,
    terbitTime: String?,
    showTerbit: Boolean,
    fontScale: FontScalePreset,
    isOnline: Boolean,
    syncError: String?,
    onRetrySync: () -> Unit,
    compactGrid: Boolean = false,
    blinkNextSlot: Boolean = false,
    miniPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val ordered = buildOrderedPrayerItems(slots, terbitTime, showTerbit)

    if (ordered.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(if (miniPreview) 10.dp else 18.dp))
                .background(palette.surfaceCard.copy(alpha = if (palette.isDark) 0.72f else 0.86f))
                .border(1.dp, palette.statusOffline.copy(alpha = 0.45f), RoundedCornerShape(if (miniPreview) 10.dp else 18.dp))
                .padding(if (miniPreview) 6.dp else 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.CloudOff,
                    contentDescription = null,
                    tint = palette.statusOffline,
                    modifier = Modifier.size(if (miniPreview) 14.dp else 26.dp)
                )
                Spacer(modifier = Modifier.height(if (miniPreview) 2.dp else 6.dp))
                Text(
                    text = syncError ?: if (!isOnline) {
                        "Koneksi internet terputus. Hubungkan internet untuk mengambil jadwal salat terverifikasi (Aladhan API)."
                    } else {
                        "Memuat jadwal salat terverifikasi..."
                    },
                    color = palette.textPrimary,
                    fontSize = if (miniPreview) 7.sp else 13.sp,
                    textAlign = TextAlign.Center,
                    maxLines = if (miniPreview) 1 else 3
                )
                if (!miniPreview) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRetrySync,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.primary,
                            contentColor = palette.onPrimary
                        ),
                        modifier = Modifier.testTag("retry_sync_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sinkronkan Jadwal")
                    }
                }
            }
        }
        return
    }

    val dockShape = RoundedCornerShape(if (miniPreview) 9.dp else 20.dp)
    val dockBg = palette.surfaceCard.copy(alpha = if (palette.isDark) 0.76f else 0.88f)

    if (compactGrid) {
        val topRow = ordered.take(3)
        val bottomRow = ordered.drop(3)
        Column(
            modifier = modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(dockBg)
                .border(1.dp, palette.borderSubtle, dockShape)
                .padding(5.dp)
        ) {
            UnifiedPrayerRowStrip(
                items = topRow,
                fontScale = fontScale,
                blinkNextSlot = blinkNextSlot,
                compact = true,
                miniPreview = false
            )
            if (bottomRow.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .height(0.8.dp)
                        .background(palette.borderSubtle)
                )
                UnifiedPrayerRowStrip(
                    items = bottomRow,
                    fontScale = fontScale,
                    blinkNextSlot = blinkNextSlot,
                    compact = true,
                    miniPreview = false
                )
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(dockBg)
                .border(if (miniPreview) 0.6.dp else 1.dp, palette.borderSubtle, dockShape)
                .padding(if (miniPreview) 3.dp else 6.dp)
        ) {
            UnifiedPrayerRowStrip(
                items = ordered,
                fontScale = fontScale,
                blinkNextSlot = blinkNextSlot,
                compact = false,
                miniPreview = miniPreview
            )
        }
    }
}

@Composable
private fun UnifiedPrayerRowStrip(
    items: List<OrderedPrayerItem>,
    fontScale: FontScalePreset,
    blinkNextSlot: Boolean,
    compact: Boolean,
    miniPreview: Boolean
) {
    val palette = LocalMasajidunPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            when (item) {
                is OrderedPrayerItem.Prayer -> PrayerDockCell(
                    slot = item.slot,
                    fontScale = fontScale,
                    isBlinking = blinkNextSlot && item.slot.isNext,
                    compact = compact,
                    miniPreview = miniPreview,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                is OrderedPrayerItem.Syuruq -> SyuruqDockCell(
                    terbitTime = item.time24,
                    fontScale = fontScale,
                    compact = compact,
                    miniPreview = miniPreview,
                    modifier = Modifier
                        .weight(if (compact) 1f else 0.90f)
                        .fillMaxHeight()
                )
            }
            if (index < items.lastIndex) {
                val neighborNext = item.isHighlightedNext() || items[index + 1].isHighlightedNext()
                if (!neighborNext) {
                    Box(
                        modifier = Modifier
                            .width(0.8.dp)
                            .fillMaxHeight(0.56f)
                            .background(palette.borderSubtle)
                    )
                } else {
                    Spacer(modifier = Modifier.width(if (miniPreview) 2.dp else 4.dp))
                }
            }
        }
    }
}

@Composable
private fun PrayerDockCell(
    slot: PrayerTimeSlot,
    fontScale: FontScalePreset,
    isBlinking: Boolean,
    compact: Boolean,
    miniPreview: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val blinkPulse = if (isBlinking) {
        val value by rememberInfiniteTransition(label = "slot_blink").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(550, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "slot_blink_val"
        )
        value
    } else {
        0f
    }

    val cellShape = RoundedCornerShape(if (miniPreview) 6.dp else 14.dp)
    val scale = if (miniPreview) 1f else fontScale.multiplier.coerceAtMost(1.22f)

    val bgModifier = when {
        slot.isNext && isBlinking -> Modifier.background(
            Brush.verticalGradient(
                listOf(
                    palette.goldAccent.copy(alpha = 0.85f + 0.15f * blinkPulse),
                    palette.alertBanner.copy(alpha = 0.88f)
                )
            )
        )
        slot.isNext -> Modifier.background(
            Brush.verticalGradient(
                listOf(
                    palette.primary,
                    palette.primary.copy(alpha = 0.84f)
                )
            )
        )
        slot.isCurrentActive -> Modifier.background(palette.primary.copy(alpha = 0.14f))
        else -> Modifier
    }

    val nameColor by animateColorAsState(
        targetValue = when {
            slot.isNext -> palette.onPrimary.copy(alpha = 0.90f)
            slot.isCurrentActive -> palette.primary
            else -> palette.textSecondary
        },
        label = "prayer_name_color"
    )
    val timeColor by animateColorAsState(
        targetValue = when {
            slot.isNext -> palette.onPrimary
            else -> palette.textPrimary
        },
        label = "prayer_time_color"
    )

    Column(
        modifier = modifier
            .clip(cellShape)
            .then(bgModifier)
            .padding(
                horizontal = if (miniPreview) 2.dp else 6.dp,
                vertical = when {
                    miniPreview -> 3.dp
                    compact -> 8.dp
                    else -> 11.dp
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Uniform top eyebrow row keeps all prayer times aligned on a single horizontal baseline
        if (!miniPreview) {
            Box(
                modifier = Modifier.height(if (compact) 16.dp else 18.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    slot.isNext -> Text(
                        text = stringResource(
                            if (isBlinking) R.string.prayer_soon_badge else R.string.prayer_next_badge
                        ),
                        color = palette.onPrimary,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.onPrimary.copy(alpha = 0.14f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                    slot.isCurrentActive -> Text(
                        text = stringResource(R.string.prayer_now_badge),
                        color = palette.primary,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                        maxLines = 1
                    )
                    else -> Text(
                        text = slot.prayer.arabicLabel,
                        color = palette.goldAccent.copy(alpha = 0.80f),
                        fontFamily = KfgqpcUthmanTahaNaskhFontFamily,
                        fontSize = if (compact) 13.sp else 15.sp,
                        maxLines = 1
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
        }

        Text(
            text = slot.prayer.label,
            color = nameColor,
            fontFamily = PlusJakartaFontFamily,
            fontSize = when {
                miniPreview -> 5.sp
                compact -> 10.sp
                else -> (11f * scale.coerceAtMost(1.15f)).sp
            },
            fontWeight = FontWeight.Bold,
            letterSpacing = if (miniPreview) 0.3.sp else 1.1.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(if (miniPreview) 0.5.dp else 2.dp))

        Text(
            text = slot.time24,
            style = TextStyle(
                color = timeColor,
                fontFamily = OutfitFontFamily,
                fontSize = when {
                    miniPreview -> 9.sp
                    compact -> (22f * scale).sp
                    else -> (27f * scale).sp
                },
                fontWeight = FontWeight.Bold,
                letterSpacing = if (miniPreview) 0.sp else (-0.4).sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun SyuruqDockCell(
    terbitTime: String,
    fontScale: FontScalePreset,
    compact: Boolean,
    miniPreview: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val scale = if (miniPreview) 1f else fontScale.multiplier.coerceAtMost(1.22f)

    Column(
        modifier = modifier
            .padding(
                horizontal = if (miniPreview) 2.dp else 6.dp,
                vertical = when {
                    miniPreview -> 3.dp
                    compact -> 8.dp
                    else -> 11.dp
                }
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        if (!miniPreview) {
            Box(
                modifier = Modifier.height(if (compact) 16.dp else 18.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.WbTwilight,
                    contentDescription = "Syuruq",
                    tint = palette.goldAccent.copy(alpha = 0.78f),
                    modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
        }

        Text(
            text = "SYURUQ",
            color = palette.textSecondary.copy(alpha = 0.80f),
            fontFamily = PlusJakartaFontFamily,
            fontSize = when {
                miniPreview -> 5.sp
                compact -> 10.sp
                else -> (11f * scale.coerceAtMost(1.15f)).sp
            },
            fontWeight = FontWeight.Bold,
            letterSpacing = if (miniPreview) 0.3.sp else 1.0.sp,
            maxLines = 1
        )

        Spacer(modifier = Modifier.height(if (miniPreview) 0.5.dp else 2.dp))

        Text(
            text = terbitTime,
            style = TextStyle(
                color = palette.textPrimary.copy(alpha = 0.84f),
                fontFamily = OutfitFontFamily,
                fontSize = when {
                    miniPreview -> 9.sp
                    compact -> (22f * scale).sp
                    else -> (26f * scale).sp
                },
                fontWeight = FontWeight.SemiBold,
                letterSpacing = if (miniPreview) 0.sp else (-0.4).sp,
                fontFeatureSettings = "tnum"
            ),
            maxLines = 1
        )
    }
}

@Composable
fun PrayerScheduleVerticalList(
    slots: List<PrayerTimeSlot>,
    terbitTime: String?,
    showTerbit: Boolean,
    blinkNextSlot: Boolean = false,
    miniPreview: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val ordered = buildOrderedPrayerItems(slots, terbitTime, showTerbit)
    if (ordered.isEmpty()) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (miniPreview) 2.dp else 6.dp)
    ) {
        ordered.forEach { item ->
            val isNext = item.isHighlightedNext()
            val isCurrent = item is OrderedPrayerItem.Prayer && item.slot.isCurrentActive
            val rowShape = RoundedCornerShape(if (miniPreview) 5.dp else 12.dp)
            val bgColor = when {
                isNext && blinkNextSlot -> palette.goldAccent
                isNext -> palette.primary
                isCurrent -> palette.primary.copy(alpha = 0.14f)
                else -> Color.Transparent
            }
            val labelColor = when {
                isNext -> palette.onPrimary
                isCurrent -> palette.primary
                else -> palette.textSecondary
            }
            val timeColor = if (isNext) palette.onPrimary else palette.textPrimary

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(rowShape)
                    .background(bgColor)
                    .padding(
                        horizontal = if (miniPreview) 5.dp else 14.dp,
                        vertical = if (miniPreview) 2.dp else 8.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (miniPreview) 3.dp else 8.dp)
                ) {
                    Text(
                        text = when (item) {
                            is OrderedPrayerItem.Prayer -> item.slot.prayer.label
                            is OrderedPrayerItem.Syuruq -> "SYURUQ"
                        },
                        color = labelColor,
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = if (miniPreview) 6.sp else 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (miniPreview) 0.3.sp else 1.0.sp
                    )
                    if (!miniPreview && item is OrderedPrayerItem.Prayer) {
                        Text(
                            text = item.slot.prayer.arabicLabel,
                            color = if (isNext) palette.onPrimary.copy(alpha = 0.78f) else palette.goldAccent.copy(alpha = 0.75f),
                            fontFamily = KfgqpcUthmanTahaNaskhFontFamily,
                            fontSize = 15.sp
                        )
                    }
                }
                Text(
                    text = when (item) {
                        is OrderedPrayerItem.Prayer -> item.slot.time24
                        is OrderedPrayerItem.Syuruq -> item.time24
                    },
                    style = TextStyle(
                        color = timeColor,
                        fontFamily = OutfitFontFamily,
                        fontSize = if (miniPreview) 7.sp else 19.sp,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}
