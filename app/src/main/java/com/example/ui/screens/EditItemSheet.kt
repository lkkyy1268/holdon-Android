package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.EditItemDraft
import com.example.ui.components.AttachedPhotosEditor
import com.example.ui.components.PlatformBadge
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnCobaltPrimary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditItemSheet(
    draft: EditItemDraft,
    collections: List<SavedCollection>,
    tags: List<SavedTag>,
    onTitleChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onRefreshPreview: () -> Unit,
    onDescriptionChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onOcrTextChange: (String) -> Unit,
    onSelectCollection: (String) -> Unit,
    onToggleTag: (String) -> Unit,
    onAddTag: (String) -> Unit,
    onAddImages: (List<String>) -> Unit,
    onRemoveImage: (String) -> Unit,
    onPreviewImage: (List<String>, Int) -> Unit,
    onShowMessage: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newTagText by remember { mutableStateOf("") }
    var showDiscardConfirm by remember { mutableStateOf(false) }

    val requestClose = {
        if (draft.isDirty && !draft.isSaving) {
            showDiscardConfirm = true
        } else if (!draft.isSaving) {
            onDismiss()
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            containerColor = ObsidianSurfaceHigh,
            title = { Text("要放棄未儲存的修改嗎？") },
            text = { Text("目前對這則收藏所做的修改尚未儲存，關閉後將不會保留。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardConfirm = false
                        onDismiss()
                    },
                    modifier = Modifier.testTag("edit_confirm_discard_button"),
                ) {
                    Text("放棄修改", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardConfirm = false }) {
                    Text("繼續編輯")
                }
            },
        )
    }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CobaltPrimary,
        unfocusedBorderColor = ObsidianOutline,
        focusedContainerColor = ObsidianSurfaceHigh,
        unfocusedContainerColor = ObsidianSurfaceHigh,
        cursorColor = CobaltPrimary,
    )

    val noteFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = AmberSecondary,
        unfocusedBorderColor = ObsidianOutline,
        focusedContainerColor = ObsidianSurfaceHigh,
        unfocusedContainerColor = ObsidianSurfaceHigh,
        cursorColor = AmberSecondary,
    )

    ModalBottomSheet(
        onDismissRequest = requestClose,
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
                        color = AmberSecondary.copy(alpha = 0.16f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = AmberSecondary,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = "編輯收藏",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "可修改標題、網址、內文、筆記、照片與分類",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = requestClose,
                    modifier = Modifier.testTag("edit_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.cd_close),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Link preview card when URL or preview image exists
            if (draft.url.isNotBlank() || draft.imageUrl.isNotBlank() || draft.isFetchingPreview) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (draft.imageUrl.isNotBlank() && draft.url.isNotBlank()) {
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
                            if (draft.isFetchingPreview) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(14.dp),
                                    strokeWidth = 2.dp,
                                    color = CobaltPrimary,
                                )
                                Text(
                                    text = "正在更新網頁標題與縮圖…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else if (draft.domain.isNotBlank()) {
                                Text(
                                    text = draft.domain,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Title
            OutlinedTextField(
                value = draft.title,
                onValueChange = onTitleChange,
                label = { Text("標題") },
                placeholder = { Text("輸入收藏標題…") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_title_input"),
            )

            // URL with Refresh Preview
            OutlinedTextField(
                value = draft.url,
                onValueChange = onUrlChange,
                label = { Text("網址（選填）") },
                placeholder = { Text("留空即為純文字靈感或圖片收藏") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                trailingIcon = {
                    if (draft.url.isNotBlank()) {
                        IconButton(
                            onClick = onRefreshPreview,
                            enabled = !draft.isFetchingPreview,
                            modifier = Modifier.testTag("edit_refresh_preview_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "重新抓取網頁預覽",
                                tint = CobaltPrimary,
                            )
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_url_input"),
            )

            // Description
            OutlinedTextField(
                value = draft.description,
                onValueChange = onDescriptionChange,
                label = { Text("摘要 / 內文") },
                placeholder = { Text("可修改網頁摘要或純文字內容…") },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(16.dp),
                colors = textFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_description_input"),
            )

            // Personal Note
            OutlinedTextField(
                value = draft.note,
                onValueChange = onNoteChange,
                label = { Text("個人筆記與感想") },
                placeholder = { Text("隨時記錄你的感想、重點或備註…") },
                minLines = 2,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                colors = noteFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_note_input"),
            )

            // Attached Photos
            AttachedPhotosEditor(
                imagePaths = draft.localImagePaths,
                onAddImagePaths = onAddImages,
                onRemoveImagePath = onRemoveImage,
                onPreviewImage = { idx -> onPreviewImage(draft.localImagePaths, idx) },
                onShowMessage = onShowMessage,
            )

            // OCR Text (editable when photos or OCR text exist)
            if (draft.localImagePaths.isNotEmpty() || draft.ocrText.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            tint = CobaltPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "圖片辨識文字 (OCR)",
                            style = MaterialTheme.typography.labelLarge,
                            color = CobaltPrimary,
                        )
                    }
                    OutlinedTextField(
                        value = draft.ocrText,
                        onValueChange = onOcrTextChange,
                        placeholder = { Text("可手動修正辨識文字以提升搜尋準確度…") },
                        minLines = 2,
                        maxLines = 6,
                        shape = RoundedCornerShape(16.dp),
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_ocr_input"),
                    )
                }
            }

            // Collection Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "所屬收藏夾",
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
                        selected = draft.collectionId.isBlank(),
                        onClick = { onSelectCollection("") },
                        label = { Text("未分類") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CobaltPrimary.copy(alpha = 0.2f),
                            selectedLabelColor = CobaltPrimary,
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                    collections.forEach { col ->
                        val colColor = parseHexColor(col.colorHex)
                        FilterChip(
                            selected = draft.collectionId == col.id,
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

            // Multi-select Tags + Inline Add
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
                        FilterChip(
                            selected = tag.id in draft.selectedTagIds,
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
                            .testTag("edit_new_tag_input"),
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
                            .testTag("edit_add_tag_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("加入")
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Footer Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = requestClose,
                    enabled = !draft.isSaving,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("edit_cancel_button"),
                ) {
                    Text("取消")
                }
                Button(
                    onClick = onSave,
                    enabled = !draft.isSaving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltPrimary,
                        contentColor = OnCobaltPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("edit_save_button"),
                ) {
                    if (draft.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = OnCobaltPrimary,
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("儲存修改", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
