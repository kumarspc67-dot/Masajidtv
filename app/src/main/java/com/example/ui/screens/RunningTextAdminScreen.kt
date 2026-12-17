package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AnnouncementEntity
import com.example.data.local.RunningTextEntity
import com.example.data.model.MosqueSettings
import com.example.ui.components.RunningTextMarqueeBar
import com.example.ui.theme.ContrastRating
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.RUNNING_TEXT_QUICK_TEMPLATES
import com.example.ui.theme.bestReadableOnColor
import com.example.ui.theme.calculateContrastRatio
import com.example.ui.theme.contrastRatingFor
import com.example.ui.theme.resolveRunningTextColors
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RunningTextAdminScreen(
    settings: MosqueSettings,
    runningTexts: List<RunningTextEntity>,
    announcements: List<AnnouncementEntity>,
    onBack: () -> Unit,
    onOpenTvPreview: () -> Unit,
    onSaveSettings: ((MosqueSettings) -> MosqueSettings) -> Unit,
    onResetStyle: () -> Unit,
    onAddRunningText: (String) -> Unit,
    onEditRunningText: (RunningTextEntity, String) -> Unit,
    onMoveRunningText: (Int, Boolean) -> Unit,
    onToggleRunningText: (RunningTextEntity) -> Unit,
    onSetAllRunningTextsEnabled: (Boolean) -> Unit,
    onDeleteRunningText: (Int) -> Unit,
    onAddAnnouncement: (String, String, String, String, String) -> Unit,
    onUpdateAnnouncement: (AnnouncementEntity) -> Unit,
    onToggleAnnouncement: (AnnouncementEntity) -> Unit,
    onDeleteAnnouncement: (Int) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    val scrollState = rememberScrollState()

    val activeCount = runningTexts.count { it.isEnabled }
    val resolvedColors = resolveRunningTextColors(settings, palette)
    val contrastRatio = calculateContrastRatio(resolvedColors.text, resolvedColors.backgroundStart)
    val contrastRating = contrastRatingFor(contrastRatio)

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
                            text = stringResource(R.string.ticker_admin_title),
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.ticker_admin_subtitle),
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenTvPreview,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ticker_open_tv_preview")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PinnedTickerPreviewHeader(
                settings = settings,
                runningTexts = runningTexts,
                activeCount = activeCount,
                contrastRatio = contrastRatio,
                contrastRating = contrastRating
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
                        stringResource(R.string.ticker_tab_texts) to "ticker_tab_texts",
                        stringResource(R.string.ticker_tab_colors) to "ticker_tab_colors",
                        stringResource(R.string.ticker_tab_announcements) to "ticker_tab_announcements"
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
                        .widthIn(max = 860.dp)
                        .verticalScroll(scrollState)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (selectedTab) {
                        0 -> RunningTextItemsTab(
                            runningTexts = runningTexts,
                            activeCount = activeCount,
                            onAddRunningText = onAddRunningText,
                            onEditRunningText = onEditRunningText,
                            onMoveRunningText = onMoveRunningText,
                            onToggleRunningText = onToggleRunningText,
                            onSetAllRunningTextsEnabled = onSetAllRunningTextsEnabled,
                            onDeleteRunningText = onDeleteRunningText,
                            onNotify = ::notify
                        )

                        1 -> RunningTextColorAndStyleTab(
                            settings = settings,
                            onSaveSettings = onSaveSettings,
                            onResetStyle = onResetStyle,
                            onNotify = ::notify
                        )

                        else -> RunningTextAnnouncementsTab(
                            announcements = announcements,
                            onAddAnnouncement = onAddAnnouncement,
                            onUpdateAnnouncement = onUpdateAnnouncement,
                            onToggleAnnouncement = onToggleAnnouncement,
                            onDeleteAnnouncement = onDeleteAnnouncement,
                            onAddRunningText = onAddRunningText,
                            onNotify = ::notify
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PinnedTickerPreviewHeader(
    settings: MosqueSettings,
    runningTexts: List<RunningTextEntity>,
    activeCount: Int,
    contrastRatio: Double,
    contrastRating: ContrastRating
) {
    val palette = LocalMasajidunPalette.current
    val ratingColor = when (contrastRating) {
        ContrastRating.HIGH -> palette.statusOnline
        ContrastRating.MEDIUM -> palette.goldAccent
        ContrastRating.LOW -> palette.statusOffline
    }
    val ratioText = String.format(Locale.US, "%.1f", contrastRatio)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.backgroundBottom),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 860.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.ticker_preview_heading),
                    color = palette.goldAccent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.9.sp,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                StatusPill(
                    text = stringResource(R.string.ticker_active_count, activeCount, runningTexts.size),
                    backgroundColor = palette.surfaceElevated,
                    textColor = palette.textPrimary
                )
                StatusPill(
                    text = "${contrastRating.label} • $ratioText:1",
                    backgroundColor = ratingColor,
                    textColor = bestReadableOnColor(ratingColor)
                )
                if (!settings.runningTextEnabled) {
                    StatusPill(
                        text = stringResource(R.string.ticker_preview_hidden),
                        backgroundColor = palette.statusOffline.copy(alpha = 0.2f),
                        textColor = palette.statusOffline
                    )
                }
            }

            RunningTextMarqueeBar(
                items = runningTexts,
                settings = settings,
                modifier = Modifier
                    .alpha(if (settings.runningTextEnabled) 1f else 0.45f)
                    .testTag("ticker_admin_live_preview")
            )
        }
    }
}

@Composable
internal fun StatusPill(
    text: String,
    backgroundColor: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color
) {
    Text(
        text = text,
        color = textColor,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RunningTextItemsTab(
    runningTexts: List<RunningTextEntity>,
    activeCount: Int,
    onAddRunningText: (String) -> Unit,
    onEditRunningText: (RunningTextEntity, String) -> Unit,
    onMoveRunningText: (Int, Boolean) -> Unit,
    onToggleRunningText: (RunningTextEntity) -> Unit,
    onSetAllRunningTextsEnabled: (Boolean) -> Unit,
    onDeleteRunningText: (Int) -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var newTicker by remember { mutableStateOf("") }
    var editingItem by remember { mutableStateOf<RunningTextEntity?>(null) }
    var editBuffer by remember { mutableStateOf("") }
    var deletingItem by remember { mutableStateOf<RunningTextEntity?>(null) }

    val msgAdded = stringResource(R.string.ticker_msg_added)
    val msgUpdated = stringResource(R.string.ticker_msg_updated)
    val msgDeleted = stringResource(R.string.ticker_msg_deleted)
    val msgAllEnabled = stringResource(R.string.ticker_msg_all_enabled)
    val msgAllPaused = stringResource(R.string.ticker_msg_all_paused)

    AdminSectionCard(
        title = stringResource(R.string.ticker_add_card_title),
        description = stringResource(R.string.ticker_add_card_desc)
    ) {
        OutlinedTextField(
            value = newTicker,
            onValueChange = { newTicker = it },
            placeholder = { Text(stringResource(R.string.ticker_add_placeholder), fontSize = 13.sp) },
            minLines = 2,
            maxLines = 3,
            trailingIcon = {
                if (newTicker.isNotEmpty()) {
                    IconButton(onClick = { newTicker = "" }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = stringResource(R.string.cd_clear_text)
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_new_running_text")
        )

        Text(
            text = stringResource(R.string.ticker_quick_templates_label),
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            RUNNING_TEXT_QUICK_TEMPLATES.forEachIndexed { index, template ->
                AssistChip(
                    onClick = { newTicker = template.content },
                    label = { Text(template.chipLabel, fontSize = 12.sp) },
                    modifier = Modifier.testTag("ticker_template_$index")
                )
            }
        }

        Button(
            onClick = {
                val trimmed = newTicker.trim()
                if (trimmed.isNotEmpty()) {
                    onAddRunningText(trimmed)
                    newTicker = ""
                    onNotify(msgAdded)
                }
            },
            enabled = newTicker.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = palette.primary,
                contentColor = palette.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("add_running_text_button")
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.ticker_add_button), fontWeight = FontWeight.Bold)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(palette.surfaceCard)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.ticker_list_title, activeCount, runningTexts.size),
                color = palette.goldAccent,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (runningTexts.isNotEmpty()) {
                val allEnabled = activeCount == runningTexts.size
                TextButton(
                    onClick = {
                        onSetAllRunningTextsEnabled(!allEnabled)
                        onNotify(if (allEnabled) msgAllPaused else msgAllEnabled)
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("ticker_toggle_all_button")
                ) {
                    Text(
                        text = stringResource(
                            if (allEnabled) R.string.ticker_pause_all else R.string.ticker_enable_all
                        ),
                        color = palette.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        if (runningTexts.isEmpty()) {
            EmptyPanelState(
                title = stringResource(R.string.ticker_empty_title),
                subtitle = stringResource(R.string.ticker_empty_subtitle)
            )
        } else {
            runningTexts.forEachIndexed { index, item ->
                RunningTextItemRow(
                    index = index,
                    totalCount = runningTexts.size,
                    item = item,
                    onMoveUp = { onMoveRunningText(index, true) },
                    onMoveDown = { onMoveRunningText(index, false) },
                    onEdit = {
                        editingItem = item
                        editBuffer = item.content
                    },
                    onDelete = { deletingItem = item },
                    onToggle = { onToggleRunningText(item) }
                )
            }
        }
    }

    val currentEdit = editingItem
    if (currentEdit != null) {
        AlertDialog(
            onDismissRequest = { editingItem = null },
            title = { Text(stringResource(R.string.ticker_edit_dialog_title)) },
            text = {
                OutlinedTextField(
                    value = editBuffer,
                    onValueChange = { editBuffer = it },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_edit_running_text")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = editBuffer.trim()
                        if (trimmed.isNotEmpty()) {
                            onEditRunningText(currentEdit, trimmed)
                            editingItem = null
                            onNotify(msgUpdated)
                        }
                    },
                    enabled = editBuffer.isNotBlank()
                ) { Text(stringResource(R.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editingItem = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    val currentDelete = deletingItem
    if (currentDelete != null) {
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            title = { Text(stringResource(R.string.ticker_delete_dialog_title)) },
            text = { Text(stringResource(R.string.ticker_delete_dialog_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRunningText(currentDelete.id)
                        deletingItem = null
                        onNotify(msgDeleted)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.statusOffline,
                        contentColor = bestReadableOnColor(palette.statusOffline)
                    )
                ) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deletingItem = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun RunningTextItemRow(
    index: Int,
    totalCount: Int,
    item: RunningTextEntity,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceElevated)
            .border(
                width = 1.dp,
                color = if (item.isEnabled) palette.borderSubtle else palette.borderSubtle.copy(alpha = 0.35f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                text = "#${index + 1}",
                backgroundColor = if (item.isEnabled) palette.primary.copy(alpha = 0.2f) else palette.surfaceCard,
                textColor = if (item.isEnabled) palette.goldAccent else palette.textSecondary
            )
            Text(
                text = item.content,
                color = if (item.isEnabled) palette.textPrimary else palette.textSecondary,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onMoveUp,
                    enabled = index > 0,
                    modifier = Modifier.testTag("ticker_move_up_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = stringResource(R.string.cd_move_up),
                        tint = if (index > 0) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = onMoveDown,
                    enabled = index < totalCount - 1,
                    modifier = Modifier.testTag("ticker_move_down_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.cd_move_down),
                        tint = if (index < totalCount - 1) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f)
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("ticker_edit_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_edit_item),
                        tint = palette.goldAccent
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("ticker_delete_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = palette.statusOffline
                    )
                }
            }
            Switch(
                checked = item.isEnabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary
                ),
                modifier = Modifier.testTag("ticker_switch_$index")
            )
        }
    }
}

@Composable
internal fun EmptyPanelState(
    title: String,
    subtitle: String
) {
    val palette = LocalMasajidunPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceElevated)
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Campaign,
            contentDescription = null,
            tint = palette.goldAccent.copy(alpha = 0.75f),
            modifier = Modifier.size(34.dp)
        )
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            color = palette.textSecondary,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}
