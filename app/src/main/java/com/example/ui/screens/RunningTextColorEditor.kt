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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import com.example.data.model.MosqueSettings
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.MasajidunPalette
import com.example.ui.theme.RUNNING_TEXT_BADGE_PRESETS
import com.example.ui.theme.RUNNING_TEXT_COLOR_PRESETS
import com.example.ui.theme.RUNNING_TEXT_SEPARATORS
import com.example.ui.theme.RunningTextResolvedColors
import com.example.ui.theme.TICKER_ACCENT_SWATCHES
import com.example.ui.theme.TICKER_BG_SWATCHES
import com.example.ui.theme.TICKER_TEXT_SWATCHES
import com.example.ui.theme.TickerColorPreset
import com.example.ui.theme.TickerColorSwatch
import com.example.ui.theme.bestReadableOnColor
import com.example.ui.theme.calculateContrastRatio
import com.example.ui.theme.formatColorHex
import com.example.ui.theme.matchingPresetId
import com.example.ui.theme.normalizeHexOrNull
import com.example.ui.theme.parseHexColorOrNull
import com.example.ui.theme.resolveRunningTextColors
import com.example.ui.theme.suggestContrastingTextHex
import java.util.Locale
import kotlin.math.roundToInt

internal enum class TickerColorTarget(val labelRes: Int) {
    BACKGROUND(R.string.ticker_target_bg),
    TEXT(R.string.ticker_target_text),
    BADGE(R.string.ticker_target_badge),
    BORDER(R.string.ticker_target_border)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RunningTextColorAndStyleTab(
    settings: MosqueSettings,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit,
    onResetStyle: () -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val resolved = resolveRunningTextColors(settings, palette)
    val activePresetId = matchingPresetId(settings)
    val contrastRatio = calculateContrastRatio(resolved.text, resolved.backgroundStart)

    var selectedTarget by remember { mutableStateOf(TickerColorTarget.BACKGROUND) }
    var badgeResetVersion by remember { mutableIntStateOf(0) }

    val savedHexForTarget = settings.hexForTarget(selectedTarget)
    val resolvedColorForTarget = resolved.colorForTarget(selectedTarget)
    val initialHex = normalizeHexOrNull(savedHexForTarget) ?: formatColorHex(resolvedColorForTarget)

    var hexInput by remember(selectedTarget, savedHexForTarget, settings.theme) { mutableStateOf(initialHex) }
    var hexError by remember(selectedTarget, savedHexForTarget, settings.theme) { mutableStateOf(false) }

    val targetLabel = stringResource(selectedTarget.labelRes)
    val msgColorApplied = stringResource(R.string.ticker_msg_color_applied, targetLabel)
    val msgContrastFixed = stringResource(R.string.ticker_msg_contrast_fixed)
    val msgStyleReset = stringResource(R.string.ticker_msg_style_reset)

    fun applyHexToTarget(raw: String, target: TickerColorTarget = selectedTarget, notify: Boolean = true) {
        val normalized = normalizeHexOrNull(raw)
        if (raw.isNotBlank() && normalized == null) {
            hexError = true
            return
        }
        val hexValue = normalized ?: ""
        hexError = false
        onSaveSettings { it.withHexForTarget(target, hexValue) }
        if (hexValue.isNotEmpty() && target == selectedTarget) {
            hexInput = hexValue
        }
        if (notify) {
            onNotify(msgColorApplied)
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AdminSectionCard(title = stringResource(R.string.ticker_visibility_title)) {
            AdminSwitchRow(
                title = stringResource(R.string.ticker_visibility_switch_title),
                subtitle = stringResource(R.string.ticker_visibility_switch_subtitle),
                checked = settings.runningTextEnabled,
                testTag = "toggle_running_text_enabled",
                onCheckedChange = { enabled ->
                    onSaveSettings { it.copy(runningTextEnabled = enabled) }
                }
            )
        }

        AdminSectionCard(
            title = stringResource(R.string.ticker_presets_title),
            description = stringResource(R.string.ticker_presets_desc)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                RUNNING_TEXT_COLOR_PRESETS.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val presetMsg = stringResource(R.string.ticker_msg_preset_applied, preset.label)
                            TickerPresetCard(
                                preset = preset,
                                palette = palette,
                                isSelected = activePresetId == preset.id,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    onSaveSettings {
                                        it.copy(
                                            runningTextBgHex = preset.bgHex,
                                            runningTextColorHex = preset.textHex,
                                            runningTextBadgeHex = preset.badgeHex,
                                            runningTextBorderHex = preset.borderHex
                                        )
                                    }
                                    onNotify(presetMsg)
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

        AdminSectionCard(
            title = stringResource(R.string.ticker_custom_color_title),
            description = stringResource(R.string.ticker_custom_color_desc)
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TickerColorTarget.entries.forEach { target ->
                    val dotColor = resolved.colorForTarget(target)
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
                        modifier = Modifier.testTag("ticker_target_${target.name.lowercase(Locale.ROOT)}")
                    )
                }

                FilterChip(
                    selected = savedHexForTarget.isBlank(),
                    onClick = {
                        onSaveSettings { it.withHexForTarget(selectedTarget, "") }
                        onNotify(msgColorApplied)
                    },
                    label = { Text(stringResource(R.string.ticker_follow_theme), fontSize = 12.sp) },
                    modifier = Modifier.testTag("ticker_target_follow_theme")
                )
            }

            if (contrastRatio < 4.5) {
                LowContrastWarningBanner(
                    contrastRatio = contrastRatio,
                    onFixContrast = {
                        val suggested = suggestContrastingTextHex(resolved.backgroundStart)
                        onSaveSettings { it.copy(runningTextColorHex = suggested) }
                        if (selectedTarget == TickerColorTarget.TEXT) {
                            hexInput = suggested
                            hexError = false
                        }
                        onNotify(msgContrastFixed)
                    }
                )
            }

            val swatches = when (selectedTarget) {
                TickerColorTarget.BACKGROUND -> TICKER_BG_SWATCHES
                TickerColorTarget.TEXT -> TICKER_TEXT_SWATCHES
                TickerColorTarget.BADGE, TickerColorTarget.BORDER -> TICKER_ACCENT_SWATCHES
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                swatches.forEachIndexed { index, swatch ->
                    val isSelected = savedHexForTarget.equals(swatch.hex, ignoreCase = true)
                    TickerSwatchCircle(
                        swatch = swatch,
                        isSelected = isSelected,
                        borderColor = palette.goldAccent,
                        subtleBorderColor = palette.borderSubtle,
                        testTag = "ticker_swatch_${selectedTarget.name.lowercase(Locale.ROOT)}_$index",
                        onClick = { applyHexToTarget(swatch.hex) }
                    )
                }
            }

            val previewHexColor = parseHexColorOrNull(hexInput) ?: resolvedColorForTarget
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
                                stringResource(R.string.ticker_hex_helper)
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
                    keyboardActions = KeyboardActions(
                        onDone = { applyHexToTarget(hexInput) }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_ticker_hex")
                )
                Button(
                    onClick = { applyHexToTarget(hexInput) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.primary,
                        contentColor = palette.onPrimary
                    ),
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .heightIn(min = 52.dp)
                        .testTag("apply_ticker_hex_button")
                ) {
                    Text(stringResource(R.string.action_apply), fontWeight = FontWeight.Bold)
                }
            }
        }

        TickerReadabilitySection(
            settings = settings,
            badgeResetVersion = badgeResetVersion,
            onSaveSettings = onSaveSettings
        )

        OutlinedButton(
            onClick = {
                onResetStyle()
                badgeResetVersion++
                onNotify(msgStyleReset)
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("reset_running_text_style_button")
        ) {
            Icon(
                imageVector = Icons.Default.RestartAlt,
                contentDescription = null,
                tint = palette.goldAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.ticker_reset_style_button),
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TickerReadabilitySection(
    settings: MosqueSettings,
    badgeResetVersion: Int,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var badgeDraft by remember(badgeResetVersion) {
        mutableStateOf(
            if (badgeResetVersion == 0) settings.runningTextBadgeLabel else MosqueSettings().runningTextBadgeLabel
        )
    }
    val clampedFontSp = settings.runningTextFontSizeSp.coerceIn(12, 28)
    val clampedSpeed = settings.runningTextSpeed.coerceIn(0.4f, 2.2f)
    val speedFormatted = String.format(Locale.US, "%.1f", clampedSpeed)

    AdminSectionCard(title = stringResource(R.string.ticker_style_section_title)) {
        OutlinedTextField(
            value = badgeDraft,
            onValueChange = { updated ->
                val limited = updated.take(18)
                badgeDraft = limited
                onSaveSettings { it.copy(runningTextBadgeLabel = limited) }
            },
            label = { Text(stringResource(R.string.ticker_badge_label_field)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_ticker_badge_label")
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RUNNING_TEXT_BADGE_PRESETS.forEachIndexed { index, presetLabel ->
                FilterChip(
                    selected = badgeDraft.trim().equals(presetLabel, ignoreCase = true),
                    onClick = {
                        badgeDraft = presetLabel
                        onSaveSettings { it.copy(runningTextBadgeLabel = presetLabel) }
                    },
                    label = { Text(presetLabel, fontSize = 11.sp) },
                    modifier = Modifier.testTag("ticker_badge_preset_$index")
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.ticker_separator_label),
            color = palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RUNNING_TEXT_SEPARATORS.forEachIndexed { index, symbol ->
                FilterChip(
                    selected = settings.runningTextSeparator == symbol,
                    onClick = { onSaveSettings { it.copy(runningTextSeparator = symbol) } },
                    label = { Text(symbol, fontSize = 15.sp, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("ticker_sep_$index")
                )
            }
        }

        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = stringResource(R.string.ticker_font_size_label, clampedFontSp),
            color = palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Slider(
            value = clampedFontSp.toFloat(),
            onValueChange = { raw ->
                val rounded = raw.roundToInt().coerceIn(12, 28)
                if (rounded != settings.runningTextFontSizeSp) {
                    onSaveSettings { it.copy(runningTextFontSizeSp = rounded) }
                }
            },
            valueRange = 12f..28f,
            steps = 15,
            modifier = Modifier.testTag("slider_ticker_font_size")
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Kecil" to 13, "Sedang" to 15, "Besar" to 19, "TV" to 23).forEach { (label, sizeSp) ->
                FilterChip(
                    selected = clampedFontSp == sizeSp,
                    onClick = { onSaveSettings { it.copy(runningTextFontSizeSp = sizeSp) } },
                    label = { Text("$label $sizeSp", fontSize = 11.sp) },
                    modifier = Modifier.testTag("ticker_font_preset_$sizeSp")
                )
            }
        }

        AdminSwitchRow(
            title = stringResource(R.string.ticker_bold_title),
            subtitle = stringResource(R.string.ticker_bold_subtitle),
            checked = settings.runningTextBold,
            testTag = "toggle_running_text_bold",
            onCheckedChange = { bold -> onSaveSettings { it.copy(runningTextBold = bold) } }
        )

        Text(
            text = stringResource(R.string.ticker_speed_label, speedFormatted),
            color = palette.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold
        )
        Slider(
            value = clampedSpeed,
            onValueChange = { raw ->
                val stepped = ((raw * 10f).roundToInt() / 10f).coerceIn(0.4f, 2.2f)
                if (stepped != settings.runningTextSpeed) {
                    onSaveSettings { it.copy(runningTextSpeed = stepped) }
                }
            },
            valueRange = 0.4f..2.2f,
            modifier = Modifier.testTag("slider_ticker_speed")
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("Lambat" to 0.7f, "Normal" to 1.0f, "Cepat" to 1.5f).forEach { (label, speed) ->
                FilterChip(
                    selected = kotlin.math.abs(clampedSpeed - speed) < 0.05f,
                    onClick = { onSaveSettings { it.copy(runningTextSpeed = speed) } },
                    label = { Text("$label ${String.format(Locale.US, "%.1f", speed)}x", fontSize = 11.sp) },
                    modifier = Modifier.testTag("ticker_speed_preset_${(speed * 10).roundToInt()}")
                )
            }
        }
    }
}

@Composable
private fun TickerPresetCard(
    preset: TickerColorPreset,
    palette: MasajidunPalette,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewColors = remember(preset, palette) {
        resolveRunningTextColors(
            settings = MosqueSettings(
                runningTextBgHex = preset.bgHex,
                runningTextColorHex = preset.textHex,
                runningTextBadgeHex = preset.badgeHex,
                runningTextBorderHex = preset.borderHex
            ),
            palette = palette
        )
    }

    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceElevated)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) palette.goldAccent else palette.borderSubtle,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(10.dp)
            .testTag("ticker_preset_${preset.id}"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            previewColors.backgroundStart,
                            previewColors.backgroundCenter,
                            previewColors.backgroundStart
                        )
                    )
                )
                .border(1.dp, previewColors.border, RoundedCornerShape(8.dp))
                .padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.ticker_sample_info),
                color = previewColors.onBadge,
                fontSize = 8.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(listOf(previewColors.badgeStart, previewColors.badgeEnd))
                    )
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.ticker_sample_text),
                color = previewColors.text,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.label,
                    color = palette.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subtitle,
                    color = palette.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = palette.goldAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun TickerSwatchCircle(
    swatch: TickerColorSwatch,
    isSelected: Boolean,
    borderColor: Color,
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
                    color = if (isSelected) borderColor else subtleBorderColor,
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
private fun LowContrastWarningBanner(
    contrastRatio: Double,
    onFixContrast: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val ratioText = String.format(Locale.US, "%.1f", contrastRatio)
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
            text = stringResource(R.string.ticker_low_contrast_warning, ratioText),
            color = palette.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        TextButton(
            onClick = onFixContrast,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("fix_ticker_contrast_button")
        ) {
            Text(
                text = stringResource(R.string.ticker_fix_contrast),
                color = palette.goldAccent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun MosqueSettings.hexForTarget(target: TickerColorTarget): String = when (target) {
    TickerColorTarget.BACKGROUND -> runningTextBgHex
    TickerColorTarget.TEXT -> runningTextColorHex
    TickerColorTarget.BADGE -> runningTextBadgeHex
    TickerColorTarget.BORDER -> runningTextBorderHex
}

private fun MosqueSettings.withHexForTarget(target: TickerColorTarget, hex: String): MosqueSettings = when (target) {
    TickerColorTarget.BACKGROUND -> copy(runningTextBgHex = hex)
    TickerColorTarget.TEXT -> copy(runningTextColorHex = hex)
    TickerColorTarget.BADGE -> copy(runningTextBadgeHex = hex)
    TickerColorTarget.BORDER -> copy(runningTextBorderHex = hex)
}

private fun RunningTextResolvedColors.colorForTarget(target: TickerColorTarget): Color = when (target) {
    TickerColorTarget.BACKGROUND -> backgroundStart
    TickerColorTarget.TEXT -> text
    TickerColorTarget.BADGE -> badgeStart
    TickerColorTarget.BORDER -> border
}
