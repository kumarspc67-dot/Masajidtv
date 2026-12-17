package com.example.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.RunningTextEntity
import com.example.data.model.MosqueSettings
import com.example.ui.theme.LocalMasajidunPalette
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.resolveRunningTextColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RunningTextMarqueeBar(
    items: List<RunningTextEntity>,
    settings: MosqueSettings,
    modifier: Modifier = Modifier,
    showEditHint: Boolean = false,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalMasajidunPalette.current
    val resolved = resolveRunningTextColors(settings, palette)
    val separator = settings.runningTextSeparator.ifBlank { "✦" }
    val badgeLabel = settings.runningTextBadgeLabel.trim().ifBlank { "INFO" }
    val enabledTexts = items.filter { it.isEnabled && it.content.isNotBlank() }
    val combinedText = if (enabledTexts.isNotEmpty()) {
        enabledTexts.joinToString("     $separator     ") { it.content } + "     $separator     "
    } else {
        "Selamat datang di Masjid — Luruskan dan rapatkan shaf sebelum salat dimulai     $separator     "
    }

    val velocityDpPerSec = (if (compact) 22f else 48f * settings.runningTextSpeed.coerceIn(0.4f, 2.2f)).dp
    val fontSizeSp = if (compact) 6.sp else settings.runningTextFontSizeSp.coerceIn(12, 26).sp
    val editLabel = stringResource(R.string.action_edit_running_text)
    val barShape = RoundedCornerShape(if (compact) 6.dp else 14.dp)

    val interactiveModifier = if (onClick != null && !compact) {
        Modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .clickable(onClickLabel = editLabel, onClick = onClick)
    } else {
        Modifier.heightIn(min = if (compact) 15.dp else 36.dp)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(barShape)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        resolved.backgroundStart.copy(alpha = if (resolved.isCustom) 1f else 0.84f),
                        resolved.backgroundCenter.copy(alpha = if (resolved.isCustom) 1f else 0.88f),
                        resolved.backgroundStart.copy(alpha = if (resolved.isCustom) 1f else 0.84f)
                    )
                )
            )
            .border(
                width = if (compact) 0.5.dp else 1.dp,
                color = if (resolved.isCustom) resolved.border else palette.borderSubtle,
                shape = barShape
            )
            .then(interactiveModifier)
            .padding(
                horizontal = if (compact) 4.dp else 10.dp,
                vertical = if (compact) 2.dp else 6.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(if (compact) 4.dp else 8.dp))
                .background(
                    Brush.horizontalGradient(listOf(resolved.badgeStart, resolved.badgeEnd))
                )
                .padding(
                    horizontal = if (compact) 4.dp else 9.dp,
                    vertical = if (compact) 1.dp else 3.dp
                )
        ) {
            if (!compact) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = resolved.onBadge,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
            }
            Text(
                text = badgeLabel.uppercase(),
                color = resolved.onBadge,
                fontFamily = PlusJakartaFontFamily,
                fontSize = if (compact) 5.sp else 9.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(if (compact) 5.dp else 10.dp))
        Text(
            text = combinedText,
            color = resolved.text,
            fontFamily = PlusJakartaFontFamily,
            fontSize = fontSizeSp,
            fontWeight = if (settings.runningTextBold) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .basicMarquee(
                    iterations = Int.MAX_VALUE,
                    velocity = velocityDpPerSec
                )
        )
        if (showEditHint && !compact && onClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = editLabel,
                tint = resolved.text.copy(alpha = 0.65f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
