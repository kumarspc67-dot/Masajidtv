package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ClockStyle
import com.example.data.model.FontScalePreset
import com.example.data.model.LayoutPreset
import com.example.data.model.MosqueSettings
import com.example.ui.components.MasajidunBackdrop
import com.example.ui.components.MihrabFrameBox
import com.example.ui.theme.ChakraPetchFontFamily
import com.example.ui.theme.CinzelDisplayFontFamily
import com.example.ui.theme.KfgqpcUthmanTahaNaskhFontFamily
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.activeThemeDisplayLabel
import com.example.ui.viewmodel.MasajidunUiState
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsScreen(
    state: MasajidunUiState,
    onBack: () -> Unit,
    onOpenTvPreview: () -> Unit,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit,
    onPickBackground: (Uri) -> Unit,
    onResetThemeStyle: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val settings = state.settings
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var selectedTab by remember { mutableIntStateOf(0) }
    var showResetDialog by remember { mutableStateOf(false) }

    val msgReset = stringResource(R.string.theme_msg_reset)

    LaunchedEffect(selectedTab) {
        scrollState.scrollTo(0)
    }

    fun notify(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        containerColor = palette.backgroundTop,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.backgroundBottom,
                    titleContentColor = palette.textPrimary,
                    navigationIconContentColor = palette.goldAccent
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.theme_admin_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.theme_admin_subtitle),
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showResetDialog = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("theme_topbar_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = stringResource(R.string.cd_theme_reset),
                            tint = palette.textSecondary
                        )
                    }
                    IconButton(
                        onClick = onOpenTvPreview,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("theme_open_tv_preview")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tv,
                            contentDescription = stringResource(R.string.cd_open_tv_preview),
                            tint = palette.goldAccent
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val previewHeight = if (maxHeight < 520.dp) 108.dp else 142.dp

            Column(modifier = Modifier.fillMaxSize()) {
                PinnedThemePreviewHeader(
                    settings = settings,
                    clockText = state.formattedClockHhMm,
                    previewHeight = previewHeight,
                    onOpenTvPreview = onOpenTvPreview
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.backgroundBottom),
                    contentAlignment = Alignment.Center
                ) {
                    TabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = palette.backgroundBottom,
                        contentColor = palette.goldAccent,
                        indicator = { tabPositions ->
                            if (selectedTab in tabPositions.indices) {
                                TabRowDefaults.SecondaryIndicator(
                                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                                    color = palette.goldAccent
                                )
                            }
                        },
                        divider = { HorizontalDivider(color = palette.borderSubtle) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 860.dp)
                    ) {
                        val tabs = listOf(
                            stringResource(R.string.theme_tab_colors) to "theme_tab_colors",
                            stringResource(R.string.theme_tab_ornaments) to "theme_tab_ornaments",
                            stringResource(R.string.theme_tab_display) to "theme_tab_display"
                        )
                        tabs.forEachIndexed { index, (label, tag) ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                selectedContentColor = palette.goldAccent,
                                unselectedContentColor = palette.textSecondary,
                                text = {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 780.dp)
                            .verticalScroll(scrollState)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (selectedTab) {
                            0 -> ThemeColorTab(
                                settings = settings,
                                onSaveSettings = onSaveSettings,
                                onPickBackground = onPickBackground,
                                onNotify = ::notify
                            )
                            1 -> ThemeOrnamentTab(
                                settings = settings,
                                onSaveSettings = onSaveSettings
                            )
                            else -> ThemeDisplayTab(
                                settings = settings,
                                onSaveSettings = onSaveSettings
                            )
                        }

                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("theme_reset_style_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.RestartAlt,
                                contentDescription = null,
                                tint = palette.goldAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.theme_reset_button),
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.theme_reset_dialog_title)) },
            text = { Text(stringResource(R.string.theme_reset_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onResetThemeStyle()
                        showResetDialog = false
                        notify(msgReset)
                    },
                    modifier = Modifier.testTag("confirm_theme_reset_button")
                ) {
                    Text(stringResource(R.string.theme_reset_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun PinnedThemePreviewHeader(
    settings: MosqueSettings,
    clockText: String,
    previewHeight: Dp,
    onOpenTvPreview: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val clockFamily = when (settings.clockStyle) {
        ClockStyle.DIGITAL_LED -> ChakraPetchFontFamily
        ClockStyle.MODERN_FUTURISTIC -> OutfitFontFamily
        ClockStyle.CLASSIC_ELEGANT -> CinzelDisplayFontFamily
    }
    val activeLabel = activeThemeDisplayLabel(settings)
    val displayClock = clockText.ifBlank { "12:04" }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.backgroundBottom)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 780.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${stringResource(R.string.theme_preview_heading)} • $activeLabel",
                    color = palette.goldAccent,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = settings.ornamentStyle.label,
                    color = palette.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(previewHeight)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.5.dp, palette.ornamentColor.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .clickable(
                        onClickLabel = stringResource(R.string.cd_open_tv_preview),
                        onClick = onOpenTvPreview
                    )
                    .testTag("theme_live_preview_card")
            ) {
                MasajidunBackdrop(
                    backgroundImageUri = settings.backgroundImageUri,
                    patternOpacity = settings.patternOpacity
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = settings.mosqueName,
                                color = palette.textPrimary,
                                fontFamily = OutfitFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = stringResource(R.string.theme_preview_tap_hint),
                                color = palette.textSecondary,
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = displayClock,
                                    color = palette.textPrimary,
                                    fontFamily = clockFamily,
                                    fontSize = if (previewHeight < 120.dp) 24.sp else 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = if (settings.clockStyle == ClockStyle.MODERN_FUTURISTIC) (-0.8).sp else 0.6.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "ASHAR  ·  -01:24:10",
                                    color = palette.goldAccent,
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            MihrabFrameBox(
                                highlightGold = false,
                                cornerRadius = 10.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                            ) {
                                Text(
                                    text = "وَأَقِيمُوا الصَّلَاةَ",
                                    color = palette.goldAccent,
                                    fontFamily = KfgqpcUthmanTahaNaskhFontFamily,
                                    fontSize = if (previewHeight < 120.dp) 13.sp else 16.sp,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.surfaceCard.copy(alpha = if (palette.isDark) 0.78f else 0.88f))
                                .border(0.6.dp, palette.borderSubtle, RoundedCornerShape(8.dp))
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf("SUBUH", "DZUHUR", "ASHAR", "MAGHRIB", "ISYA").forEachIndexed { idx, name ->
                                val highlighted = idx == 2
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            if (highlighted) palette.primary else palette.surfaceCard.copy(alpha = 0f)
                                        )
                                        .padding(vertical = 3.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = name,
                                        color = if (highlighted) palette.onPrimary else palette.textSecondary,
                                        fontFamily = PlusJakartaFontFamily,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ThemeDisplayTab(
    settings: MosqueSettings,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        AdminSectionCard(title = stringResource(R.string.theme_clock_style_title)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ClockStyle.entries.forEach { style ->
                    FilterChip(
                        selected = settings.clockStyle == style,
                        onClick = { onSaveSettings { it.copy(clockStyle = style) } },
                        label = { Text(style.label) },
                        modifier = Modifier.testTag("clock_style_${style.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }

        AdminSectionCard(title = stringResource(R.string.theme_font_scale_title)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FontScalePreset.entries.forEach { preset ->
                    FilterChip(
                        selected = settings.fontScale == preset,
                        onClick = { onSaveSettings { it.copy(fontScale = preset) } },
                        label = { Text(preset.label) },
                        modifier = Modifier.testTag("font_scale_${preset.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }

        AdminSectionCard(title = stringResource(R.string.theme_layout_preset_title)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LayoutPreset.entries.forEach { layout ->
                    FilterChip(
                        selected = settings.layoutPreset == layout,
                        onClick = { onSaveSettings { it.copy(layoutPreset = layout) } },
                        label = { Text(layout.label) },
                        modifier = Modifier.testTag("layout_preset_${layout.name.lowercase(Locale.ROOT)}")
                    )
                }
            }
        }
    }
}
