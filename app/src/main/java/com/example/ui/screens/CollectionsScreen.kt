package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SavedCollection
import com.example.data.model.SavedItem
import com.example.ui.HoldOnUiState
import com.example.ui.components.SavedItemCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CollectionPaletteHex
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnCobaltPrimary

private val EmojiChoices = listOf("🎧", "✨", "💡", "🍜", "🎬", "🛍️", "📚", "✈️", "🎮", "💼", "☕", "📌")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CollectionsScreen(
    uiState: HoldOnUiState,
    onOpenCollection: (String?) -> Unit,
    onCreateCollection: (name: String, emoji: String, colorHex: String) -> Unit,
    onUpdateCollection: (SavedCollection) -> Unit = {},
    onDeleteCollection: (String) -> Unit,
    onItemClick: (SavedItem) -> Unit,
    onOpenLink: (SavedItem) -> Unit,
    onCopy: (SavedItem) -> Unit,
    onShare: (SavedItem) -> Unit,
    onToggleArchive: (SavedItem) -> Unit,
    onDeleteItem: (SavedItem) -> Unit,
    onPhotoClick: (List<String>, Int) -> Unit,
    onReminderClick: (SavedItem) -> Unit = {},
    onEditItem: (SavedItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val activeCollection = remember(uiState.activeCollectionDetailId, uiState.collections) {
        uiState.collections.firstOrNull { it.id == uiState.activeCollectionDetailId }
    }

    if (activeCollection != null) {
        BackHandler { onOpenCollection(null) }
        CollectionDetailView(
            collection = activeCollection,
            items = uiState.allItems
                .filter { it.collectionId == activeCollection.id && !it.isArchived }
                .sortedByDescending { it.createdAt },
            onBack = { onOpenCollection(null) },
            onUpdateCollection = onUpdateCollection,
            onDeleteCollection = {
                onDeleteCollection(activeCollection.id)
            },
            onItemClick = onItemClick,
            onOpenLink = onOpenLink,
            onCopy = onCopy,
            onShare = onShare,
            onToggleArchive = onToggleArchive,
            onDeleteItem = onDeleteItem,
            onPhotoClick = onPhotoClick,
            onReminderClick = onReminderClick,
            onEditItem = onEditItem,
            modifier = modifier,
        )
        return
    }

    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        CollectionFormDialog(
            dialogTitle = "建立新收藏夾",
            confirmLabel = "建立",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, emoji, colorHex ->
                onCreateCollection(name, emoji, colorHex)
                showCreateDialog = false
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "collections_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "收藏夾",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "將相關連結與靈感打包成專屬專輯",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { showCreateDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltPrimary,
                            contentColor = OnCobaltPrimary,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("create_collection_button"),
                    ) {
                        Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("新增", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2-column grid rows of collections
            val rows = uiState.collections.chunked(2)
            items(rows) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    pair.forEach { col ->
                        val colItems = uiState.allItems.filter { it.collectionId == col.id && !it.isArchived }
                        CollectionCard(
                            collection = col,
                            itemCount = colItems.size,
                            onClick = { onOpenCollection(col.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            // Uncategorized quick pill
            item(key = "uncategorized_card") {
                val uncategorized = uiState.allItems.filter { it.collectionId.isBlank() && !it.isArchived }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("📥", style = MaterialTheme.typography.titleLarge)
                            Column {
                                Text("未分類暫存", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "尚未指定收藏夾的內容",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ObsidianSurfaceHigh,
                        ) {
                            Text(
                                text = "${uncategorized.size} 則",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionCard(
    collection: SavedCollection,
    itemCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = parseHexColor(collection.colorHex)
    Surface(
        modifier = modifier
            .testTag("collection_card")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianOutline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = collection.emoji,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = collection.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$itemCount 則收藏",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun CollectionDetailView(
    collection: SavedCollection,
    items: List<SavedItem>,
    onBack: () -> Unit,
    onUpdateCollection: (SavedCollection) -> Unit,
    onDeleteCollection: () -> Unit,
    onItemClick: (SavedItem) -> Unit,
    onOpenLink: (SavedItem) -> Unit,
    onCopy: (SavedItem) -> Unit,
    onShare: (SavedItem) -> Unit,
    onToggleArchive: (SavedItem) -> Unit,
    onDeleteItem: (SavedItem) -> Unit,
    onPhotoClick: (List<String>, Int) -> Unit,
    onReminderClick: (SavedItem) -> Unit = {},
    onEditItem: (SavedItem) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var confirmDelete by remember { mutableStateOf(false) }
    var showEditCollection by remember { mutableStateOf(false) }

    if (showEditCollection) {
        CollectionFormDialog(
            dialogTitle = "編輯收藏夾",
            confirmLabel = "儲存",
            initialName = collection.name,
            initialEmoji = collection.emoji,
            initialColorHex = collection.colorHex,
            onDismiss = { showEditCollection = false },
            onConfirm = { name, emoji, colorHex ->
                onUpdateCollection(
                    collection.copy(
                        name = name.trim(),
                        emoji = emoji,
                        colorHex = colorHex,
                    ),
                )
                showEditCollection = false
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = ObsidianSurfaceHigh,
            title = { Text("確定要刪除「${collection.name}」？") },
            text = { Text("收藏夾內的內容不會被刪除，會自動移回「未分類」。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteCollection()
                    },
                ) {
                    Text("刪除", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("取消")
                }
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "col_detail_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("collection_detail_back_button"),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                        Text(collection.emoji, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = collection.name,
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "共 ${items.size} 則收藏",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { showEditCollection = true },
                            modifier = Modifier.testTag("edit_collection_button"),
                        ) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = "編輯收藏夾",
                                tint = AmberSecondary,
                            )
                        }
                        IconButton(
                            onClick = { confirmDelete = true },
                            modifier = Modifier.testTag("delete_collection_button"),
                        ) {
                            Icon(
                                Icons.Outlined.DeleteOutline,
                                contentDescription = "刪除收藏夾",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "empty_col") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, ObsidianOutline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "這個收藏夾還沒有內容，\n新增或點選卡片即可移入這裡。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(28.dp),
                        )
                    }
                }
            } else {
                items(items = items, key = { it.id }) { item ->
                    SavedItemCard(
                        item = item,
                        collection = collection,
                        onCardClick = { onItemClick(item) },
                        onOpenLink = { onOpenLink(item) },
                        onCopy = { onCopy(item) },
                        onShare = { onShare(item) },
                        onToggleArchive = { onToggleArchive(item) },
                        onDelete = { onDeleteItem(item) },
                        onPhotoClick = onPhotoClick,
                        onReminderClick = { onReminderClick(item) },
                        onEditClick = { onEditItem(item) },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CollectionFormDialog(
    dialogTitle: String,
    confirmLabel: String,
    initialName: String = "",
    initialEmoji: String = EmojiChoices.first(),
    initialColorHex: String = CollectionPaletteHex.first(),
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String, colorHex: String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedEmoji by remember { mutableStateOf(initialEmoji) }
    var selectedColor by remember { mutableStateOf(initialColorHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceHigh,
        title = { Text(dialogTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("收藏夾名稱") },
                    placeholder = { Text("例如：必聽歌單、咖啡廳清單") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("collection_form_name_input"),
                )
                Text("選擇圖示", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    EmojiChoices.forEach { emoji ->
                        val active = emoji == selectedEmoji
                        Surface(
                            onClick = { selectedEmoji = emoji },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) CobaltPrimary.copy(alpha = 0.25f) else ObsidianSurface,
                            border = BorderStroke(1.dp, if (active) CobaltPrimary else ObsidianOutline),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(emoji, style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    }
                }
                Text("選擇代表色", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CollectionPaletteHex.forEach { hex ->
                        val c = parseHexColor(hex)
                        val active = hex == selectedColor
                        Surface(
                            onClick = { selectedColor = hex },
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(if (active) 2.dp else 0.dp, if (active) Color.White else Color.Transparent),
                            modifier = Modifier.size(48.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(c),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name.trim(), selectedEmoji, selectedColor) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("confirm_collection_form_button"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
