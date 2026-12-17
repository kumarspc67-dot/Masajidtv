package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.IslamicOrnamentStyle
import com.example.data.model.MosqueSettings
import com.example.data.model.OrnamentFrameStyle
import com.example.data.model.OrnamentScalePreset
import com.example.ui.components.MasajidunBackdrop
import com.example.ui.components.MihrabFrameBox
import com.example.ui.theme.BackdropStyle
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.toBackdropStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThemeOrnamentTab(
    settings: MosqueSettings,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val baseStyle = remember(settings) { settings.toBackdropStyle() }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. 6 Islamic backdrop ornament motifs
        AdminSectionCard(
            title = stringResource(R.string.theme_ornament_style_title),
            description = stringResource(R.string.theme_ornament_style_desc)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                IslamicOrnamentStyle.entries.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { style ->
                            val isSelected = settings.ornamentStyle == style
                            OrnamentStyleCard(
                                style = style,
                                baseBackdropStyle = baseStyle,
                                isSelected = isSelected,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onSaveSettings { current ->
                                        val bumpedOpacity = if (current.patternOpacity < 0.12f) 0.30f else current.patternOpacity
                                        current.copy(
                                            ornamentStyle = style,
                                            patternOpacity = bumpedOpacity
                                        )
                                    }
                                }
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 2. 4 Centerpiece frame ornament styles
        AdminSectionCard(
            title = stringResource(R.string.theme_frame_style_title),
            description = stringResource(R.string.theme_frame_style_desc)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OrnamentFrameStyle.entries.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { frameStyle ->
                            FrameStyleCard(
                                frameStyle = frameStyle,
                                isSelected = settings.ornamentFrameStyle == frameStyle,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onSaveSettings { it.copy(ornamentFrameStyle = frameStyle) }
                                }
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 3. Scale, opacity, texture, glow, animation
        AdminSectionCard(title = stringResource(R.string.theme_ornament_detail_title)) {
            Text(
                text = stringResource(R.string.theme_ornament_scale_label),
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OrnamentScalePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.ornamentScale == preset,
                        onClick = { onSaveSettings { it.copy(ornamentScale = preset) } },
                        label = { Text(preset.label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("ornament_scale_${preset.name.lowercase(Locale.ROOT)}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            val opacityPct = (settings.patternOpacity.coerceIn(0f, 0.80f) * 100f).roundToInt()
            Text(
                text = stringResource(R.string.theme_ornament_opacity_label, opacityPct),
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Slider(
                value = settings.patternOpacity.coerceIn(0f, 0.80f),
                onValueChange = { raw ->
                    val stepped = ((raw * 20f).roundToInt() / 20f).coerceIn(0f, 0.80f)
                    if (stepped != settings.patternOpacity) {
                        onSaveSettings { it.copy(patternOpacity = stepped) }
                    }
                },
                valueRange = 0f..0.80f,
                modifier = Modifier.testTag("slider_ornament_opacity")
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val quickOpacities = listOf(
                    R.string.theme_opacity_off to 0.0f,
                    R.string.theme_opacity_soft to 0.15f,
                    R.string.theme_opacity_balanced to 0.30f,
                    R.string.theme_opacity_bold to 0.50f
                )
                quickOpacities.forEach { (labelRes, value) ->
                    FilterChip(
                        selected = abs(settings.patternOpacity - value) < 0.03f,
                        onClick = { onSaveSettings { it.copy(patternOpacity = value) } },
                        label = { Text(stringResource(labelRes), fontSize = 11.sp) },
                        modifier = Modifier.testTag("ornament_opacity_${(value * 100).roundToInt()}")
                    )
                }
            }

            AdminSwitchRow(
                title = stringResource(R.string.theme_texture_switch_title),
                subtitle = stringResource(
                    if (settings.backgroundImageUri.isBlank()) {
                        R.string.theme_texture_switch_subtitle
                    } else {
                        R.string.theme_photo_active_note
                    }
                ),
                checked = settings.showBackdropTexture && settings.backgroundImageUri.isBlank(),
                testTag = "toggle_backdrop_texture",
                onCheckedChange = { enabled ->
                    onSaveSettings { it.copy(showBackdropTexture = enabled) }
                }
            )
            AdminSwitchRow(
                title = stringResource(R.string.theme_glow_switch_title),
                subtitle = stringResource(R.string.theme_glow_switch_subtitle),
                checked = settings.ambientGlowEnabled,
                testTag = "toggle_ambient_glow",
                onCheckedChange = { enabled ->
                    onSaveSettings { it.copy(ambientGlowEnabled = enabled) }
                }
            )
            AdminSwitchRow(
                title = stringResource(R.string.theme_animation_switch_title),
                subtitle = stringResource(R.string.theme_animation_switch_subtitle),
                checked = settings.ornamentAnimationEnabled,
                testTag = "toggle_ornament_animation",
                onCheckedChange = { enabled ->
                    onSaveSettings { it.copy(ornamentAnimationEnabled = enabled) }
                }
            )
        }
    }
}

@Composable
private fun OrnamentStyleCard(
    style: IslamicOrnamentStyle,
    baseBackdropStyle: BackdropStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current
    val previewStyle = remember(style, baseBackdropStyle) {
        baseBackdropStyle.copy(
            ornamentStyle = style,
            showTexture = false,
            animationEnabled = false
        )
    }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceElevated)
            .border(
                width = if (isSelected) 2.2.dp else 1.dp,
                color = if (isSelected) palette.goldAccent else palette.borderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
            .testTag("ornament_style_${style.name.lowercase(Locale.ROOT)}"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, palette.ornamentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
        ) {
            MasajidunBackdrop(
                backgroundImageUri = "",
                patternOpacity = 0.62f,
                backdropStyle = previewStyle,
                animate = false
            )
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = stringResource(R.string.cd_theme_selected),
                    tint = palette.goldAccent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = style.label,
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = style.subtitle,
                color = palette.textSecondary,
                fontSize = 11.sp,
                maxLines = 2,
                lineHeight = 14.sp,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FrameStyleCard(
    frameStyle: OrnamentFrameStyle,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMasajidunPalette.current

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceElevated)
            .border(
                width = if (isSelected) 2.2.dp else 1.dp,
                color = if (isSelected) palette.goldAccent else palette.borderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
            .testTag("frame_style_${frameStyle.name.lowercase(Locale.ROOT)}"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.backgroundTop)
                .padding(7.dp)
        ) {
            MihrabFrameBox(
                highlightGold = isSelected,
                frameStyle = frameStyle,
                cornerRadius = 10.dp,
                modifier = Modifier.matchParentSize()
            ) {
                Text(
                    text = "04:42",
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = stringResource(R.string.cd_theme_selected),
                    tint = palette.goldAccent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(16.dp)
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = frameStyle.label,
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = frameStyle.subtitle,
                color = palette.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
