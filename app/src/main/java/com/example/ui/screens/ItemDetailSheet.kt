package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.SavedCollection
import com.example.data.model.SavedItem
import com.example.data.model.SavedTag
import com.example.data.reminder.ReminderScheduler
import com.example.ui.components.AttachedPhotosEditor
import com.example.ui.components.PlatformBadge
import com.example.ui.components.accentColor
import com.example.ui.components.formatFullDateTime
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianOutlineSubtle
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnCobaltPrimary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemDetailSheet(
    item: SavedItem,
    collections: List<SavedCollection>,
    allTags: List<SavedTag>,
    isRandomPickHighlight: Boolean = false,
    onSaveNote: (String) -> Unit,
    onMoveToCollection: (String) -> Unit,
    onToggleTag: (String) -> Unit,
    onCreateTagForItem: (String) -> Unit,
    onOpenLink: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit,
    onAddImages: (List<String>) -> Unit,
    onRemoveImage: (String) -> Unit,
    onPreviewImage: (List<String>, Int) -> Unit,
    onShowMessage: (String) -> Unit,
    isOcrRunning: Boolean = false,
    onEdit: () -> Unit = {},
    onOpenReminder: () -> Unit = {},
    onRunOcr: () -> Unit = {},
    onDrawAnother: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteDraft by remember(item.id, item.note) { mutableStateOf(item.note) }
    var newTagInput by remember { mutableStateOf("") }
    val isNoteDirty = noteDraft != item.note
    val itemTagIds = item.tags.map { it.id }.toSet()

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AmberSecondary,
        unfocusedBorderColor = ObsidianOutline,
        focusedContainerColor = ObsidianSurfaceHigh,
        unfocusedContainerColor = ObsidianSurfaceHigh,
        cursorColor = AmberSecondary,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ObsidianSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (isRandomPickHighlight) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = AmberSecondary.copy(alpha = 0.2f),
                            border = BorderStroke(0.5.dp, AmberSecondary.copy(alpha = 0.45f)),
                        ) {
                            Text(
                                text = "🎲 今日隨機回顧",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberSecondary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    } else {
                        PlatformBadge(platform = item.platform)
                    }
                    Text(
                        text = formatFullDateTime(item.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TextButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("detail_edit_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = null,
                            tint = AmberSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "編輯",
                            color = AmberSecondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("detail_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Thumbnail or subtle colored header
            if (item.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = stringResource(R.string.cd_item_thumbnail),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onPreviewImage(listOf(item.imageUrl), 0) },
                )
            } else {
                val accent = item.platform.accentColor()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(ObsidianSurfaceHigh, accent.copy(alpha = 0.14f)),
                            ),
                        )
                        .padding(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PlatformBadge(platform = item.platform)
                        if (item.domain.isNotBlank()) {
                            Text(
                                text = item.domain,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Title & Description
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (item.description.isNotBlank()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (item.url.isNotBlank()) {
                    Text(
                        text = item.url,
                        style = MaterialTheme.typography.bodySmall,
                        color = CobaltPrimary.copy(alpha = 0.9f),
                    )
                }
            }

            // Primary Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (item.url.isNotBlank()) {
                    Button(
                        onClick = onOpenLink,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltPrimary,
                            contentColor = OnCobaltPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("detail_open_link_button"),
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_open_link))
                    }
                }
                OutlinedButton(
                    onClick = onShare,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("detail_share_button"),
                ) {
                    Icon(
                        Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("轉傳朋友")
                }
            }

            // Quick Utility Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                TextButton(
                    onClick = onCopy,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("複製")
                }
                TextButton(
                    onClick = onToggleArchive,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(
                        if (item.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                        contentDescription = null,
                        tint = if (item.isArchived) AmberSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (item.isArchived) "取消歸檔" else "歸檔")
                }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("刪除", color = MaterialTheme.colorScheme.error)
                }
            }

            if (onDrawAnother != null) {
                OutlinedButton(
                    onClick = onDrawAnother,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberSecondary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("random_pick_another_button"),
                ) {
                    Text("🎲 再抽一則收藏")
                }
            }

            HorizontalDivider(color = ObsidianOutlineSubtle)

            // Reminder Action Card
            val reminderAt = item.reminderAt
            Surface(
                onClick = onOpenReminder,
                shape = RoundedCornerShape(16.dp),
                color = if (reminderAt != null) AmberSecondary.copy(alpha = 0.12f) else ObsidianSurfaceHigh,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (reminderAt != null) AmberSecondary.copy(alpha = 0.45f) else ObsidianOutline,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("detail_reminder_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (reminderAt != null) Icons.Rounded.NotificationsActive else Icons.Outlined.NotificationsNone,
                            contentDescription = null,
                            tint = if (reminderAt != null) AmberSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Column {
                            Text(
                                text = "稍後提醒",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (reminderAt != null) {
                                    "預計：${formatFullDateTime(reminderAt)}（${ReminderScheduler.formatBadge(reminderAt)}）"
                                } else {
                                    "設定今晚、週末或自訂時間通知你回顧"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (reminderAt != null) AmberSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Text(
                        text = if (reminderAt != null) "修改" else "設定",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (reminderAt != null) AmberSecondary else CobaltPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // Attached Photos Section (add/remove/zoom)
            AttachedPhotosEditor(
                imagePaths = item.localImagePaths,
                onAddImagePaths = onAddImages,
                onRemoveImagePath = onRemoveImage,
                onPreviewImage = { idx -> onPreviewImage(item.localImagePaths, idx) },
                onShowMessage = onShowMessage,
            )

            // Screenshot OCR Section
            if (item.localImagePaths.isNotEmpty() || item.ocrText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DocumentScanner,
                                    contentDescription = null,
                                    tint = CobaltPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "圖片文字辨識 (OCR)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = CobaltPrimary,
                                )
                            }
                            if (isOcrRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = CobaltPrimary,
                                )
                            }
                        }

                        when {
                            isOcrRunning -> Text(
                                text = "正在辨識圖片中的中文與英文文字…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            item.ocrText.isNotBlank() -> Text(
                                text = item.ocrText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                                modifier = Modifier.testTag("detail_ocr_text"),
                            )
                            else -> Text(
                                text = "尚未辨識到文字，或可點選下方按鈕手動重新辨識。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (item.ocrText.isNotBlank()) {
                                TextButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("HoldOnOCR", item.ocrText))
                                        onShowMessage("已複製辨識出的文字")
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("detail_copy_ocr_button"),
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("複製文字")
                                }
                            }
                            if (item.localImagePaths.isNotEmpty()) {
                                TextButton(
                                    enabled = !isOcrRunning,
                                    onClick = onRunOcr,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("detail_rerun_ocr_button"),
                                ) {
                                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("重新辨識")
                                }
                            }
                        }
                    }
                }
            }

            // Personal Text Note Section (NO rating feature!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "個人筆記與感想",
                    style = MaterialTheme.typography.titleSmall,
                    color = AmberSecondary,
                )
                OutlinedTextField(
                    value = noteDraft,
                    onValueChange = { noteDraft = it },
                    placeholder = { Text("隨時記錄你的感想、重點或備註…") },
                    minLines = 3,
                    maxLines = 8,
                    shape = RoundedCornerShape(16.dp),
                    colors = textFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detail_note_input"),
                )
                if (isNoteDirty) {
                    Button(
                        onClick = { onSaveNote(noteDraft) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberSecondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                        ),
                        modifier = Modifier
                            .align(Alignment.End)
                            .heightIn(min = 48.dp)
                            .testTag("detail_save_note_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_save_note), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Collection Switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "所屬收藏夾",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = item.collectionId.isBlank(),
                        onClick = { onMoveToCollection("") },
                        label = { Text("未分類") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                    collections.forEach { col ->
                        val colColor = parseHexColor(col.colorHex)
                        FilterChip(
                            selected = item.collectionId == col.id,
                            onClick = { onMoveToCollection(col.id) },
                            label = { Text("${col.emoji} ${col.name}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colColor.copy(alpha = 0.22f),
                                selectedLabelColor = colColor,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            // Tags Editor
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "標籤",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    allTags.forEach { tag ->
                        FilterChip(
                            selected = tag.id in itemTagIds,
                            onClick = { onToggleTag(tag.id) },
                            label = { Text("#${tag.name}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AmberSecondary.copy(alpha = 0.22f),
                                selectedLabelColor = AmberSecondary,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = newTagInput,
                        onValueChange = { newTagInput = it },
                        placeholder = { Text("新增並套用標籤…") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newTagInput.isNotBlank()) {
                                    onCreateTagForItem(newTagInput)
                                    newTagInput = ""
                                }
                            },
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            if (newTagInput.isNotBlank()) {
                                onCreateTagForItem(newTagInput)
                                newTagInput = ""
                            }
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("新增")
                    }
                }
            }
        }
    }
}
