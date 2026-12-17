package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.BackgroundGradientStyle
import com.example.data.model.DisplayTheme
import com.example.data.model.MosqueSettings
import com.example.ui.components.MasajidunBackdrop
import com.example.ui.theme.INTERIOR_ACCENT_SWATCHES
import com.example.ui.theme.INTERIOR_BG_SWATCHES
import com.example.ui.theme.INTERIOR_ORNAMENT_SWATCHES
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.MOSQUE_INTERIOR_PRESETS
import com.example.ui.theme.MasajidunPalette
import com.example.ui.theme.MosqueInteriorPreset
import com.example.ui.theme.TickerColorSwatch
import com.example.ui.theme.applyInteriorPreset
import com.example.ui.theme.bestReadableOnColor
import com.example.ui.theme.formatColorHex
import com.example.ui.theme.matchingInteriorPresetId
import com.example.ui.theme.normalizeHexOrNull
import com.example.ui.theme.ornamentContrastRatio
import com.example.ui.theme.paletteForTheme
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.resolveMasajidunPaletteFromPreset
import com.example.ui.theme.suggestContrastingOrnamentHex
import com.example.ui.theme.toBackdropStyle
import java.util.Locale
import kotlin.math.roundToInt

private enum class ThemeColorTarget(val labelRes: Int) {
    BG_TOP(R.string.theme_target_bg_top),
    BG_BOTTOM(R.string.theme_target_bg_bottom),
    ORNAMENT(R.string.theme_target_ornament),
    ACCENT(R.string.theme_target_accent)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThemeColorTab(
    settings: MosqueSettings,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit,
    onPickBackground: (Uri) -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val activePresetId = matchingInteriorPresetId(settings)
    var selectedTarget by remember { mutableStateOf(ThemeColorTarget.BG_TOP) }

    val savedHex = settings.hexForThemeTarget(selectedTarget)
    val resolvedColor = palette.colorForThemeTarget(selectedTarget)
    val initialHex = normalizeHexOrNull(savedHex) ?: formatColorHex(resolvedColor)
    var hexInput by remember(selectedTarget, savedHex, settings.theme) { mutableStateOf(initialHex) }
    var hexError by remember(selectedTarget, savedHex, settings.theme) { mutableStateOf(false) }

    val targetLabel = stringResource(selectedTarget.labelRes)
    val msgColorApplied = stringResource(R.string.theme_msg_color_applied, targetLabel)
    val msgContrastFixed = stringResource(R.string.theme_msg_ornament_contrast_fixed)
    val msgPhotoUpdated = stringResource(R.string.theme_msg_photo_updated)
    val msgPhotoRemoved = stringResource(R.string.theme_msg_photo_removed)

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val bgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickBackground(uri)
            onNotify(msgPhotoUpdated)
        }
    }

    fun applyHex(raw: String, target: ThemeColorTarget = selectedTarget) {
        val normalized = normalizeHexOrNull(raw)
        if (raw.isNotBlank() && normalized == null) {
            hexError = true
            return
        }
        val value = normalized ?: ""
        hexError = false
        onSaveSettings { it.withHexForThemeTarget(target, value) }
        if (value.isNotEmpty() && target == selectedTarget) {
            hexInput = value
        }
        onNotify(msgColorApplied)
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Mosque interior presets (2-column visual grid)
        AdminSectionCard(
            title = stringResource(R.string.theme_interior_presets_title),
            description = stringResource(R.string.theme_interior_presets_desc)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MOSQUE_INTERIOR_PRESETS.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val appliedMsg = stringResource(R.string.theme_msg_preset_applied, preset.label)
                            InteriorPresetCard(
                                preset = preset,
                                hostPalette = palette,
                                isSelected = activePresetId == preset.id,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onSaveSettings { applyInteriorPreset(it, preset) }
                                    onNotify(appliedMsg)
                                }
                            )
                        }
                        if (rowPresets.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 2. Manual custom color picker
        AdminSectionCard(
            title = stringResource(R.string.theme_custom_colors_title),
            description = stringResource(R.string.theme_custom_colors_desc)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ThemeColorTarget.entries.forEach { target ->
                    val dotColor = palette.colorForThemeTarget(target)
                    FilterChip(
                        selected = selectedTarget == target,
                        onClick = { selectedTarget = target },
                        label = { Text(stringResource(target.labelRes), fontSize = 12.sp) },
                        leadingIcon = {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(1.dp, palette.borderSubtle, CircleShape)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.primary.copy(alpha = 0.22f),
                            selectedLabelColor = palette.textPrimary
                        ),
                        modifier = Modifier.testTag("theme_target_${target.name.lowercase(Locale.ROOT)}")
                    )
                }

                FilterChip(
                    selected = savedHex.isBlank(),
                    onClick = {
                        onSaveSettings { it.withHexForThemeTarget(selectedTarget, "") }
                        onNotify(msgColorApplied)
                    },
                    label = { Text(stringResource(R.string.ticker_follow_theme), fontSize = 12.sp) },
                    modifier = Modifier.testTag("theme_target_follow_theme")
                )
            }

            val ornamentRatio = ornamentContrastRatio(palette)
            if (ornamentRatio < 1.35) {
                OrnamentContrastBanner(
                    ratio = ornamentRatio,
                    onFix = {
                        val suggested = suggestContrastingOrnamentHex(palette)
                        onSaveSettings { it.copy(customOrnamentHex = suggested) }
                        if (selectedTarget == ThemeColorTarget.ORNAMENT) {
                            hexInput = suggested
                            hexError = false
                        }
                        onNotify(msgContrastFixed)
                    }
                )
            }

            val swatches = when (selectedTarget) {
                ThemeColorTarget.BG_TOP, ThemeColorTarget.BG_BOTTOM -> INTERIOR_BG_SWATCHES
                ThemeColorTarget.ORNAMENT -> INTERIOR_ORNAMENT_SWATCHES
                ThemeColorTarget.ACCENT -> INTERIOR_ACCENT_SWATCHES
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                swatches.forEachIndexed { index, swatch ->
                    InteriorSwatchCircle(
                        swatch = swatch,
                        isSelected = savedHex.equals(swatch.hex, ignoreCase = true),
                        activeBorderColor = palette.goldAccent,
                        subtleBorderColor = palette.borderSubtle,
                        testTag = "theme_swatch_${selectedTarget.name.lowercase(Locale.ROOT)}_$index",
                        onClick = { applyHex(swatch.hex) }
                    )
                }
            }

            val previewHexColor = parseHexColorOrNull(hexInput) ?: resolvedColor
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { updated ->
                        hexInput = updated.take(7)
                        hexError = false
                    },
                    label = { Text(stringResource(R.string.ticker_hex_label)) },
                    supportingText = {
                        Text(
                            text = if (hexError) {
                                stringResource(R.string.ticker_hex_error)
                            } else {
                                stringResource(R.string.theme_hex_helper)
                            },
                            color = if (hexError) palette.statusOffline else palette.textSecondary,
                            fontSize = 11.sp
                        )
                    },
                    isError = hexError,
                    singleLine = true,
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(previewHexColor)
                                .border(1.dp, palette.borderSubtle, CircleShape)
                        )
                    },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { applyHex(hexInput) }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_theme_hex")
                )
                Button(
                    onClick = { applyHex(hexInput) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    ),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .heightIn(min = 52.dp)
                        .testTag("apply_theme_hex_button")
                ) {
                    Text(stringResource(R.string.action_apply), fontWeight = FontWeight.Bold)
                }
            }
        }

        // 3. Base 5 themes
        AdminSectionCard(
            title = stringResource(R.string.theme_base_themes_title),
            description = stringResource(R.string.theme_base_themes_desc)
        ) {
            val hasCustomHex = settings.customBgTopHex.isNotBlank() ||
                settings.customBgBottomHex.isNotBlank() ||
                settings.customOrnamentHex.isNotBlank() ||
                settings.customAccentHex.isNotBlank()

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DisplayTheme.entries.forEach { themeOption ->
                    val themePalette = paletteForTheme(themeOption)
                    val isSelected = settings.theme == themeOption && !hasCustomHex
                    val appliedMsg = stringResource(R.string.theme_msg_base_applied, themeOption.displayName)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(themePalette.backgroundTop)
                            .border(
                                width = if (isSelected) 2.2.dp else 1.dp,
                                color = if (isSelected) themePalette.goldAccent else themePalette.borderSubtle,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable {
                                onSaveSettings {
                                    it.copy(
                                        theme = themeOption,
                                        customBgTopHex = "",
                                        customBgBottomHex = "",
                                        customOrnamentHex = "",
                                        customAccentHex = ""
                                    )
                                }
                                onNotify(appliedMsg)
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("theme_option_${themeOption.name.lowercase(Locale.ROOT)}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(16.dp).clip(CircleShape).background(themePalette.primary))
                                Box(Modifier.size(16.dp).clip(CircleShape).background(themePalette.goldAccent))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = themeOption.displayName,
                                    color = themePalette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = themeOption.description,
                                    color = themePalette.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = stringResource(R.string.cd_theme_selected),
                                tint = themePalette.goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Gradient direction & custom background photo
        AdminSectionCard(
            title = stringResource(R.string.theme_gradient_photo_title),
            description = stringResource(R.string.theme_gradient_photo_desc)
        ) {
            Text(
                text = stringResource(R.string.theme_gradient_label),
                color = palette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                BackgroundGradientStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.backgroundGradientStyle == style,
                        onClick = { onSaveSettings { it.copy(backgroundGradientStyle = style) } },
                        label = { Text(style.label, fontSize = 12.sp) },
                        modifier = Modifier.testTag("gradient_style_${style.name.lowercase(Locale.ROOT)}")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = {
                        bgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("theme_pick_bg_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.AddPhotoAlternate,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (settings.backgroundImageUri.isBlank()) R.string.theme_pick_photo else R.string.theme_change_photo
                        ),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (settings.backgroundImageUri.isNotBlank()) {
                    OutlinedButton(
                        onClick = {
                            onSaveSettings { it.copy(backgroundImageUri = "") }
                            onNotify(msgPhotoRemoved)
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("theme_remove_bg_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = stringResource(R.string.theme_remove_photo),
                            tint = palette.statusOffline,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (settings.backgroundImageUri.isNotBlank()) {
                val dimPct = (settings.backgroundImageDim * 100f).roundToInt().coerceIn(25, 90)
                Text(
                    text = stringResource(R.string.theme_photo_dim_label, dimPct),
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = settings.backgroundImageDim.coerceIn(0.25f, 0.90f),
                    onValueChange = { value ->
                        val snapped = ((value * 20f).roundToInt() / 20f).coerceIn(0.25f, 0.90f)
                        onSaveSettings { it.copy(backgroundImageDim = snapped) }
                    },
                    valueRange = 0.25f..0.90f,
                    modifier = Modifier.testTag("slider_theme_photo_dim")
                )
            }
        }
    }
}

@Composable
private fun InteriorPresetCard(
    preset: MosqueInteriorPreset,
    hostPalette: MasajidunPalette,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPalette = remember(preset) { resolveMasajidunPaletteFromPreset(preset) }
    val previewStyle = remember(preset) { preset.toBackdropStyle(animationEnabled = false) }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .background(hostPalette.surfaceElevated)
            .border(
                width = if (isSelected) 2.2.dp else 1.dp,
                color = if (isSelected) hostPalette.goldAccent else hostPalette.borderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
            .testTag("interior_preset_${preset.id}"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(10.dp))
                .border(1.dp, previewPalette.ornamentColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
        ) {
            MasajidunBackdrop(
                backgroundImageUri = "",
                patternOpacity = (preset.patternOpacity + 0.16f).coerceAtMost(0.75f),
                backdropStyle = previewStyle,
                paletteOverride = previewPalette,
                animate = false
            )
            // Small color signature dots
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(previewPalette.ornamentColor)
                        .border(0.6.dp, previewPalette.textPrimary.copy(alpha = 0.4f), CircleShape)
                )
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(previewPalette.primary)
                        .border(0.6.dp, previewPalette.textPrimary.copy(alpha = 0.4f), CircleShape)
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = stringResource(R.string.cd_theme_selected),
                    tint = previewPalette.goldAccent,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                )
            }
        }
        Column(modifier = Modifier.padding(horizontal = 2.dp)) {
            Text(
                text = preset.label,
                color = hostPalette.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                color = hostPalette.textSecondary,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun InteriorSwatchCircle(
    swatch: TickerColorSwatch,
    isSelected: Boolean,
    activeBorderColor: Color,
    subtleBorderColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val label = "${swatch.name} (${swatch.hex})"
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .clickable(role = Role.RadioButton, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(swatch.color)
                .border(
                    width = if (isSelected) 2.5.dp else 1.dp,
                    color = if (isSelected) activeBorderColor else subtleBorderColor,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = bestReadableOnColor(swatch.color),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun OrnamentContrastBanner(
    ratio: Double,
    onFix: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val ratioText = String.format(Locale.US, "%.1f", ratio)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(palette.statusOffline.copy(alpha = 0.14f))
            .border(1.dp, palette.statusOffline.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = palette.statusOffline,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = stringResource(R.string.theme_low_ornament_contrast, ratioText),
            color = palette.textPrimary,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onFix,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("fix_ornament_contrast_button")
        ) {
            Text(
                text = stringResource(R.string.theme_fix_ornament_contrast),
                color = palette.goldAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun MosqueSettings.hexForThemeTarget(target: ThemeColorTarget): String = when (target) {
    ThemeColorTarget.BG_TOP -> customBgTopHex
    ThemeColorTarget.BG_BOTTOM -> customBgBottomHex
    ThemeColorTarget.ORNAMENT -> customOrnamentHex
    ThemeColorTarget.ACCENT -> customAccentHex
}

private fun MosqueSettings.withHexForThemeTarget(target: ThemeColorTarget, hex: String): MosqueSettings = when (target) {
    ThemeColorTarget.BG_TOP -> copy(customBgTopHex = hex)
    ThemeColorTarget.BG_BOTTOM -> copy(customBgBottomHex = hex)
    ThemeColorTarget.ORNAMENT -> copy(customOrnamentHex = hex)
    ThemeColorTarget.ACCENT -> copy(customAccentHex = hex)
}

private fun MasajidunPalette.colorForThemeTarget(target: ThemeColorTarget): Color = when (target) {
    ThemeColorTarget.BG_TOP -> backgroundTop
    ThemeColorTarget.BG_BOTTOM -> backgroundBottom
    ThemeColorTarget.ORNAMENT -> ornamentColor
    ThemeColorTarget.ACCENT -> primary
}
