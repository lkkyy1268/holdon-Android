package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.SavedCollection
import com.example.data.model.SavedTag
import com.example.data.reminder.ReminderScheduler
import com.example.ui.QuickSaveDraft
import com.example.ui.components.AttachedPhotosEditor
import com.example.ui.components.PlatformBadge
import com.example.ui.components.formatFullDateTime
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnCobaltPrimary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickSaveSheet(
    draft: QuickSaveDraft,
    collections: List<SavedCollection>,
    tags: List<SavedTag>,
    onRawInputChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onRefreshPreview: () -> Unit,
    onSelectCollection: (String) -> Unit,
    onToggleTag: (String) -> Unit,
    onAddTag: (String) -> Unit,
    onAddImages: (List<String>) -> Unit,
    onRemoveImage: (String) -> Unit,
    onPreviewImage: (List<String>, Int) -> Unit,
    onOpenReminder: () -> Unit = {},
    onShowMessage: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newTagText by remember { mutableStateOf("") }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CobaltPrimary,
        unfocusedBorderColor = ObsidianOutline,
        focusedContainerColor = ObsidianSurfaceHigh,
        unfocusedContainerColor = ObsidianSurfaceHigh,
        cursorColor = CobaltPrimary,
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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (draft.isFromShareIntent) AmberSecondary.copy(alpha = 0.16f) else CobaltPrimary.copy(alpha = 0.16f),
                    ) {
                        Icon(
                            imageVector = if (draft.isFromShareIntent) Icons.Rounded.Share else Icons.Rounded.BookmarkAdd,
                            contentDescription = null,
                            tint = if (draft.isFromShareIntent) AmberSecondary else CobaltPrimary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = if (draft.isFromShareIntent) "快速存檔（系統分享）" else "新增收藏",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "可貼上網址、輸入文字，或只附加照片與備註",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("quick_save_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Raw URL / Text Input
            OutlinedTextField(
                value = draft.rawInput,
                onValueChange = onRawInputChange,
                label = { Text("網址或純文字靈感") },
                placeholder = { Text("貼上 IG / Threads / YouTube / 網頁連結或文字…") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (draft.url.isNotBlank()) {
                            IconButton(
                                onClick = onRefreshPreview,
                                modifier = Modifier.testTag("quick_save_refresh_preview_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = "重新抓取網頁預覽",
                                    tint = CobaltPrimary,
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = cm.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                    if (clip.isNotBlank()) onRawInputChange(clip)
                                },
                                modifier = Modifier.testTag("quick_save_paste_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = "貼上剪貼簿內容",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_save_input"),
            )

            // Live Open Graph Preview Card
            if (draft.url.isNotBlank() || draft.isFetchingPreview) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (draft.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = draft.imageUrl,
                                contentDescription = stringResource(R.string.cd_item_thumbnail),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PlatformBadge(platform = draft.platform)
                            Column(modifier = Modifier.weight(1f)) {
                                if (draft.isFetchingPreview) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp,
                                            color = CobaltPrimary,
                                        )
                                        Text(
                                            text = "正在解析網頁標題與縮圖…",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = draft.title.ifBlank { draft.domain.ifBlank { "連結預覽" } },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (draft.domain.isNotBlank()) {
                                        Text(
                                            text = draft.domain,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Editable Title
            OutlinedTextField(
                value = draft.title,
                onValueChange = onTitleChange,
                label = { Text("標題（可自訂）") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_save_title_input"),
            )

            // Attached Photos (Photo Picker + Camera)
            AttachedPhotosEditor(
                imagePaths = draft.localImagePaths,
                onAddImagePaths = onAddImages,
                onRemoveImagePath = onRemoveImage,
                onPreviewImage = { idx -> onPreviewImage(draft.localImagePaths, idx) },
                onShowMessage = onShowMessage,
            )

            // Collection Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "放入收藏夾",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = draft.selectedCollectionId.isBlank(),
                        onClick = { onSelectCollection("") },
                        label = { Text("未分類") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CobaltPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = CobaltPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("collection_chip_none"),
                    )
                    collections.forEach { col ->
                        val colColor = parseHexColor(col.colorHex)
                        FilterChip(
                            selected = draft.selectedCollectionId == col.id,
                            onClick = { onSelectCollection(col.id) },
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

            // Multi-select Tags + inline create
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "標籤（可複選）",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tags.forEach { tag ->
                        val selected = tag.id in draft.selectedTagIds
                        FilterChip(
                            selected = selected,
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
                        value = newTagText,
                        onValueChange = { newTagText = it },
                        placeholder = { Text("新增標籤（不需輸入 #）") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                if (newTagText.isNotBlank()) {
                                    onAddTag(newTagText)
                                    newTagText = ""
                                }
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_save_new_tag_input"),
                    )
                    TextButton(
                        onClick = {
                            if (newTagText.isNotBlank()) {
                                onAddTag(newTagText)
                                newTagText = ""
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quick_save_add_tag_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("加入")
                    }
                }
            }

            // Personal Note
            OutlinedTextField(
                value = draft.note,
                onValueChange = onNoteChange,
                label = { Text("個人備註 / 靈感筆記") },
                placeholder = { Text("記錄為什麼想存這則、重點或之後要做的事…") },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_save_note_input"),
            )

            // Reminder Selector Card (set or modify directly when saving!)
            val reminderAt = draft.reminderAt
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
                    .testTag("quick_save_reminder_button"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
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
                                    "可選填今晚、週末或自訂時間通知回顧"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (reminderAt != null) AmberSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Text(
                        text = if (reminderAt != null) "修改" else "設定",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (reminderAt != null) AmberSecondary else CobaltPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Primary Save Button
            Button(
                onClick = onSave,
                enabled = !draft.isSaving,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CobaltPrimary,
                    contentColor = OnCobaltPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("quick_save_submit_button"),
            ) {
                if (draft.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = OnCobaltPrimary,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.action_quick_save),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
