package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.SavedCollection
import com.example.data.model.SavedItem
import com.example.data.model.SourcePlatform
import com.example.data.reminder.ReminderScheduler
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.PlatformInstagram
import com.example.ui.theme.PlatformNote
import com.example.ui.theme.PlatformThreads
import com.example.ui.theme.PlatformWeb
import com.example.ui.theme.PlatformYouTube
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun SourcePlatform.accentColor(): Color = when (this) {
    SourcePlatform.INSTAGRAM -> PlatformInstagram
    SourcePlatform.THREADS -> PlatformThreads
    SourcePlatform.YOUTUBE -> PlatformYouTube
    SourcePlatform.WEB -> PlatformWeb
    SourcePlatform.NOTE -> PlatformNote
}

fun SourcePlatform.icon(): ImageVector = when (this) {
    SourcePlatform.INSTAGRAM -> Icons.Rounded.PhotoCamera
    SourcePlatform.THREADS -> Icons.Rounded.AlternateEmail
    SourcePlatform.YOUTUBE -> Icons.Rounded.PlayArrow
    SourcePlatform.WEB -> Icons.Rounded.Language
    SourcePlatform.NOTE -> Icons.Rounded.Lightbulb
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFF7B9AFF)): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
}

fun formatTimestamp(epochMs: Long): String {
    if (epochMs <= 0L) return "尚未同步"
    val now = System.currentTimeMillis()
    val diff = now - epochMs
    return when {
        diff < 60_000L -> "剛剛"
        diff < 3_600_000L -> "${diff / 60_000L} 分鐘前"
        diff < 86_400_000L -> "${diff / 3_600_000L} 小時前"
        diff < 7 * 86_400_000L -> "${diff / 86_400_000L} 天前"
        else -> SimpleDateFormat("yyyy/MM/dd", Locale.getDefault()).format(Date(epochMs))
    }
}

fun formatFullDateTime(epochMs: Long): String {
    if (epochMs <= 0L) return "尚未同步"
    return SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(epochMs))
}

fun openExternalLink(context: Context, url: String, onError: (String) -> Unit) {
    if (url.isBlank()) {
        onError("這則靈感沒有附帶連結")
        return
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onError("無法開啟此連結")
    }
}

fun copyItemContent(context: Context, item: SavedItem, onCopied: (String) -> Unit) {
    val text = buildString {
        append(item.title)
        if (item.url.isNotBlank()) {
            append("\n")
            append(item.url)
        }
        if (item.note.isNotBlank()) {
            append("\n備註：")
            append(item.note)
        }
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("HoldOn", text))
    onCopied("已複製內容到剪貼簿")
}

fun shareItemToFriends(context: Context, item: SavedItem) {
    val shareText = buildString {
        append(item.title)
        if (item.url.isNotBlank()) {
            append("\n")
            append(item.url)
        }
        if (item.note.isNotBlank()) {
            append("\n\n")
            append(item.note)
        }
    }
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, item.title)
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    val chooser = Intent.createChooser(sendIntent, "轉傳分享「${item.title}」")
    context.startActivity(chooser)
}

@Composable
fun PlatformBadge(
    platform: SourcePlatform,
    modifier: Modifier = Modifier,
) {
    val accent = platform.accentColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = platform.icon(),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = platform.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SavedItemCard(
    item: SavedItem,
    collection: SavedCollection?,
    onCardClick: () -> Unit,
    onOpenLink: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit,
    onPhotoClick: (List<String>, Int) -> Unit = { _, _ -> },
    onReminderClick: () -> Unit = {},
    onEditClick: () -> Unit = {},
    selectionMode: Boolean = false,
    isSelected: Boolean = false,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val accent = item.platform.accentColor()
    val hasLocalPhotos = item.localImagePaths.isNotEmpty()
    val hasMedia = hasLocalPhotos || item.imageUrl.isNotBlank()
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("saved_item_card")
                .combinedClickable(
                    onClick = onCardClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    },
                ),
            shape = RoundedCornerShape(20.dp),
            color = if (isSelected) CobaltPrimary.copy(alpha = 0.08f) else ObsidianSurface,
            border = BorderStroke(
                width = if (isSelected) 2.dp else 1.dp,
                color = when {
                    isSelected -> CobaltPrimary
                    !item.isArchived -> ObsidianOutline
                    else -> ObsidianOutlineSubtle
                },
            ),
            tonalElevation = 1.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
            // Attached Local Photos or Open Graph Thumbnail
            when {
                item.localImagePaths.size == 1 -> {
                    val photoPath = item.localImagePaths.first()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .background(ObsidianSurfaceHigh)
                            .testTag("card_single_photo")
                            .clickable { onPhotoClick(item.localImagePaths, 0) },
                    ) {
                        AsyncImage(
                            model = File(photoPath),
                            contentDescription = "附加照片",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }

                item.localImagePaths.size >= 2 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ObsidianSurfaceHigh,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription = null,
                                        tint = CobaltPrimary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "${item.localImagePaths.size} 張",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        LazyRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_multi_photo_row"),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            itemsIndexed(
                                items = item.localImagePaths,
                                key = { idx, p -> "$p-$idx" },
                            ) { index, path ->
                                Box(
                                    modifier = Modifier
                                        .width(204.dp)
                                        .height(148.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(ObsidianSurfaceHigh)
                                        .clickable { onPhotoClick(item.localImagePaths, index) },
                                ) {
                                    AsyncImage(
                                        model = File(path),
                                        contentDescription = "附加照片 ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            }
                        }
                    }
                }

                item.imageUrl.isNotBlank() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(ObsidianSurfaceHigh, accent.copy(alpha = 0.16f)),
                                ),
                            )
                            .clickable { onPhotoClick(listOf(item.imageUrl), 0) },
                    ) {
                        AsyncImage(
                            model = item.imageUrl,
                            contentDescription = "連結預覽縮圖",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (item.domain.isNotBlank()) {
                    Text(
                        text = item.domain,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Title
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Description / Note snippet
                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Personal Note callout
                if (item.note.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberSecondary.copy(alpha = 0.08f),
                        border = BorderStroke(0.5.dp, AmberSecondary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = AmberSecondary,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(16.dp),
                            )
                            Text(
                                text = item.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Collection & Tags metadata row
                if (collection != null || item.tags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        if (collection != null) {
                            val colColor = parseHexColor(collection.colorHex)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = colColor.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(text = collection.emoji, style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = collection.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colColor,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        item.tags.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ObsidianSurfaceHigh,
                            ) {
                                Text(
                                    text = "#${tag.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }

                // Timestamp + OCR indicator + Reminder badge/trigger row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = formatTimestamp(item.createdAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        )
                        if (item.ocrText.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CobaltPrimary.copy(alpha = 0.14f),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DocumentScanner,
                                        contentDescription = "已辨識圖片文字",
                                        tint = CobaltPrimary,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = "OCR",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CobaltPrimary,
                                    )
                                }
                            }
                        }
                    }

                    if (!selectionMode) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val reminderAt = item.reminderAt
                            if (reminderAt != null) {
                                val overdue = reminderAt <= System.currentTimeMillis()
                                val badgeColor = if (overdue) MaterialTheme.colorScheme.error else AmberSecondary
                                Surface(
                                    onClick = onReminderClick,
                                    shape = RoundedCornerShape(50),
                                    color = badgeColor.copy(alpha = 0.16f),
                                    border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .testTag("card_reminder_badge")
                                        .padding(vertical = 2.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.NotificationsActive,
                                            contentDescription = "修改提醒",
                                            tint = badgeColor,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = ReminderScheduler.formatBadge(reminderAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = badgeColor,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            } else {
                                IconButton(
                                    onClick = onReminderClick,
                                    modifier = Modifier.testTag("card_set_reminder_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.NotificationsNone,
                                        contentDescription = "設定提醒",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            IconButton(
                                onClick = onEditClick,
                                modifier = Modifier.testTag("card_edit_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "編輯收藏",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (!selectionMode) {
                HorizontalDivider(color = ObsidianOutlineSubtle, thickness = 0.5.dp)

                // Quick Action Bar (every IconButton keeps full 48.dp touch target!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (item.url.isNotBlank()) {
                            IconButton(
                                onClick = onOpenLink,
                                modifier = Modifier.testTag("card_open_link_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "開啟原連結",
                                    tint = CobaltPrimary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                        }
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.testTag("card_copy_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "複製內容",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier.testTag("card_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = "轉傳分享給朋友",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleArchive,
                            modifier = Modifier.testTag("card_archive_button"),
                        ) {
                            Icon(
                                imageVector = if (item.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                contentDescription = if (item.isArchived) "取消歸檔" else "歸檔",
                                tint = if (item.isArchived) AmberSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("card_delete_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "刪除",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
        }

        // Multi-select checkbox badge
        if (selectionMode) {
            Surface(
                shape = CircleShape,
                color = if (isSelected) CobaltPrimary else ObsidianSurfaceHigh.copy(alpha = 0.92f),
                border = BorderStroke(1.5.dp, if (isSelected) CobaltPrimary else ObsidianOutline),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .size(26.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "已選取",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
