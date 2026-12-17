package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.AnnouncementEntity
import com.example.ui.theme.LocalMasajidunPalette

private val ANNOUNCEMENT_CATEGORIES = listOf("PENGUMUMAN", "KAJIAN", "INFAQ", "KEGIATAN")

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RunningTextAnnouncementsTab(
    announcements: List<AnnouncementEntity>,
    onAddAnnouncement: (String, String, String, String, String) -> Unit,
    onUpdateAnnouncement: (AnnouncementEntity) -> Unit,
    onToggleAnnouncement: (AnnouncementEntity) -> Unit,
    onDeleteAnnouncement: (Int) -> Unit,
    onAddRunningText: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val palette = LocalMasajidunPalette.current
    var editingAnn by remember { mutableStateOf<AnnouncementEntity?>(null) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ANNOUNCEMENT_CATEGORIES.first()) }
    var speaker by remember { mutableStateOf("") }
    var schedule by remember { mutableStateOf("") }
    var alsoAddToTicker by remember { mutableStateOf(false) }

    val msgAdded = stringResource(R.string.ticker_msg_ann_added)
    val msgAddedBoth = stringResource(R.string.ticker_msg_ann_added_both)
    val msgUpdated = stringResource(R.string.ticker_msg_ann_updated)
    val msgDeleted = stringResource(R.string.ticker_msg_ann_deleted)
    val msgSent = stringResource(R.string.ticker_msg_ann_sent)

    fun resetForm() {
        editingAnn = null
        title = ""
        description = ""
        category = ANNOUNCEMENT_CATEGORIES.first()
        speaker = ""
        schedule = ""
        alsoAddToTicker = false
    }

    AdminSectionCard(
        title = stringResource(
            if (editingAnn == null) R.string.ticker_ann_form_add_title else R.string.ticker_ann_form_edit_title
        )
    ) {
        Text(
            text = stringResource(R.string.ticker_ann_category_label),
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ANNOUNCEMENT_CATEGORIES.forEach { cat ->
                FilterChip(
                    selected = category == cat,
                    onClick = { category = cat },
                    label = { Text(cat, fontSize = 11.sp) },
                    modifier = Modifier.testTag("ann_category_${cat.lowercase()}")
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text(stringResource(R.string.ticker_ann_title_label)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_ann_title")
        )
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(stringResource(R.string.ticker_ann_desc_label)) },
            minLines = 2,
            maxLines = 3,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_ann_desc")
        )
        OutlinedTextField(
            value = speaker,
            onValueChange = { speaker = it },
            label = { Text(stringResource(R.string.ticker_ann_speaker_label)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_ann_speaker")
        )
        OutlinedTextField(
            value = schedule,
            onValueChange = { schedule = it },
            label = { Text(stringResource(R.string.ticker_ann_schedule_label)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_ann_schedule")
        )

        if (editingAnn == null) {
            AdminSwitchRow(
                title = stringResource(R.string.ticker_ann_also_ticker_title),
                subtitle = stringResource(R.string.ticker_ann_also_ticker_subtitle),
                checked = alsoAddToTicker,
                testTag = "toggle_ann_also_ticker",
                onCheckedChange = { alsoAddToTicker = it }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (editingAnn != null) {
                OutlinedButton(
                    onClick = { resetForm() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cancel_edit_ann_button")
                ) {
                    Text(stringResource(R.string.action_cancel), color = palette.textPrimary)
                }
            }
            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    if (trimmedTitle.isEmpty()) return@Button
                    val existing = editingAnn
                    if (existing == null) {
                        onAddAnnouncement(trimmedTitle, description, category, speaker, schedule)
                        if (alsoAddToTicker) {
                            onAddRunningText(formatAnnouncementForTicker(category, trimmedTitle, speaker, schedule))
                            onNotify(msgAddedBoth)
                        } else {
                            onNotify(msgAdded)
                        }
                    } else {
                        onUpdateAnnouncement(
                            existing.copy(
                                title = trimmedTitle,
                                description = description.trim(),
                                category = category,
                                speakerOrOrganizer = speaker.trim(),
                                scheduleText = schedule.trim()
                            )
                        )
                        onNotify(msgUpdated)
                    }
                    resetForm()
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.primary,
                    contentColor = palette.onPrimary
                ),
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = 48.dp)
                    .testTag("save_ann_button")
            ) {
                if (editingAnn == null) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = stringResource(
                        if (editingAnn == null) R.string.ticker_ann_save_new else R.string.ticker_ann_save_edit
                    ),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    AdminSectionCard(title = stringResource(R.string.ticker_ann_list_title, announcements.size)) {
        if (announcements.isEmpty()) {
            EmptyPanelState(
                title = stringResource(R.string.ticker_ann_empty_title),
                subtitle = stringResource(R.string.ticker_ann_empty_subtitle)
            )
        } else {
            announcements.forEachIndexed { index, ann ->
                AnnouncementAdminRow(
                    index = index,
                    ann = ann,
                    onSendToTicker = {
                        onAddRunningText(
                            formatAnnouncementForTicker(
                                category = ann.category,
                                title = ann.title,
                                speaker = ann.speakerOrOrganizer,
                                schedule = ann.scheduleText
                            )
                        )
                        onNotify(msgSent)
                    },
                    onEdit = {
                        editingAnn = ann
                        title = ann.title
                        description = ann.description
                        category = ann.category
                        speaker = ann.speakerOrOrganizer
                        schedule = ann.scheduleText
                        alsoAddToTicker = false
                    },
                    onToggle = { onToggleAnnouncement(ann) },
                    onDelete = {
                        onDeleteAnnouncement(ann.id)
                        if (editingAnn?.id == ann.id) resetForm()
                        onNotify(msgDeleted)
                    }
                )
            }
        }
    }
}

@Composable
private fun AnnouncementAdminRow(
    index: Int,
    ann: AnnouncementEntity,
    onSendToTicker: () -> Unit,
    onEdit: () -> Unit,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val palette = LocalMasajidunPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceElevated)
            .border(1.dp, palette.borderSubtle, RoundedCornerShape(14.dp))
            .padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusPill(
                text = ann.category,
                backgroundColor = palette.primary.copy(alpha = 0.2f),
                textColor = palette.goldAccent
            )
            if (ann.scheduleText.isNotBlank()) {
                Text(
                    text = ann.scheduleText,
                    color = palette.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
        Text(
            text = ann.title,
            color = if (ann.isActive) palette.textPrimary else palette.textSecondary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        if (ann.description.isNotBlank()) {
            Text(
                text = ann.description,
                color = palette.textSecondary,
                fontSize = 12.sp
            )
        }
        if (ann.speakerOrOrganizer.isNotBlank()) {
            Text(
                text = ann.speakerOrOrganizer,
                color = palette.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onSendToTicker,
                    modifier = Modifier.testTag("ann_send_ticker_$index")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = stringResource(R.string.cd_send_to_ticker),
                        tint = palette.primary
                    )
                }
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("ann_edit_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_edit_item),
                        tint = palette.goldAccent
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("ann_delete_$index")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        tint = palette.statusOffline
                    )
                }
            }
            Switch(
                checked = ann.isActive,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onPrimary,
                    checkedTrackColor = palette.primary
                ),
                modifier = Modifier.testTag("ann_switch_$index")
            )
        }
    }
}

private fun formatAnnouncementForTicker(
    category: String,
    title: String,
    speaker: String,
    schedule: String
): String {
    val parts = buildList {
        add("[${category.uppercase()}] ${title.trim()}")
        if (speaker.isNotBlank()) add(speaker.trim())
        if (schedule.isNotBlank()) add(schedule.trim())
    }
    return parts.joinToString(" — ")
}
