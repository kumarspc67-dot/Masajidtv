package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.DisplayMode
import com.example.data.model.DisplayTheme
import com.example.data.model.LayoutPreset
import com.example.data.model.MosqueSettings
import com.example.ui.components.displayModeIcon
import com.example.ui.components.displayModeShortLabelRes
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.TvBezelOuter
import com.example.ui.viewmodel.MasajidunUiState
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TvPreviewScreen(
    state: MasajidunUiState,
    onBack: () -> Unit,
    onSelectMode: (DisplayMode?) -> Unit,
    onToggleSimulation: () -> Unit,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit,
    onRetrySync: () -> Unit,
    onLaunchFullscreenDashboard: () -> Unit
) {
    val palette = LocalMasajidunPalette.current

    AdminScaffold(
        title = "Preview Tampilan TV (16:9)",
        subtitle = "Simulasi layar TV LED masjid & uji 7 mode secara real-time",
        onBack = onBack
    ) {
        // 16:9 TV Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black)
                .border(4.dp, TvBezelOuter, RoundedCornerShape(14.dp))
                .padding(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
            ) {
                MasajidunDisplayCanvas(
                    state = state,
                    onRetrySync = onRetrySync,
                    isPreview = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        AdminSectionCard("Uji Mode Jam Digital (7 Mode)") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = state.manualModeOverride == null && !state.isSimulationRunning,
                    onClick = { onSelectMode(null) },
                    label = { Text("Otomatis") }
                )
                FilterChip(
                    selected = state.isSimulationRunning,
                    onClick = onToggleSimulation,
                    leadingIcon = {
                        Icon(
                            imageVector = if (state.isSimulationRunning) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                    },
                    label = { Text(if (state.isSimulationRunning) "Stop Simulasi" else "Simulasi Otomatis") },
                    modifier = Modifier.testTag("preview_toggle_simulation")
                )
                DisplayMode.entries.forEach { mode ->
                    FilterChip(
                        selected = !state.isSimulationRunning && state.effectiveMode == mode,
                        onClick = { onSelectMode(mode) },
                        leadingIcon = {
                            Icon(
                                imageVector = displayModeIcon(mode),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(stringResource(displayModeShortLabelRes(mode))) },
                        modifier = Modifier.testTag("preview_mode_${mode.name.lowercase()}")
                    )
                }
            }
        }

        AdminSectionCard(stringResource(R.string.theme_layout_preset_title)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LayoutPreset.entries.forEach { layout ->
                    FilterChip(
                        selected = state.settings.layoutPreset == layout,
                        onClick = { onSaveSettings { it.copy(layoutPreset = layout) } },
                        label = { Text(layout.label) },
                        modifier = Modifier.testTag("preview_layout_${layout.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }

        AdminSectionCard("Ganti Tema Cepat") {
            val hasCustomHex = state.settings.customBgTopHex.isNotBlank() ||
                state.settings.customBgBottomHex.isNotBlank() ||
                state.settings.customOrnamentHex.isNotBlank() ||
                state.settings.customAccentHex.isNotBlank()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DisplayTheme.entries.forEach { theme ->
                    FilterChip(
                        selected = !hasCustomHex && state.settings.theme == theme,
                        onClick = {
                            onSaveSettings {
                                it.copy(
                                    theme = theme,
                                    customBgTopHex = "",
                                    customBgBottomHex = "",
                                    customOrnamentHex = "",
                                    customAccentHex = ""
                                )
                            }
                        },
                        label = { Text(theme.displayName) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Button(
            onClick = onLaunchFullscreenDashboard,
            colors = ButtonDefaults.buttonColors(containerColor = palette.primary, contentColor = palette.onPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("launch_tv_fullscreen_button")
        ) {
            Icon(Icons.Default.Fullscreen, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(
                    R.string.mode_launch_selected_fullscreen,
                    stringResource(displayModeShortLabelRes(state.effectiveMode))
                ),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}
