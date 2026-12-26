package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SavedCollection
import com.example.data.model.SavedTag
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnCobaltPrimary

@Composable
fun BatchBottomActionBar(
    selectedCount: Int,
    onMoveCollection: () -> Unit,
    onArchive: () -> Unit,
    onManageTags: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val enabled = selectedCount > 0
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("batch_action_bar"),
        color = ObsidianSurfaceHigh,
        border = BorderStroke(1.dp, ObsidianOutline),
        shadowElevation = 8.dp,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BatchBarButton(
                icon = Icons.Outlined.DriveFileMove,
                label = "移動",
                enabled = enabled,
                onClick = onMoveCollection,
                testTag = "batch_move_button",
            )
            BatchBarButton(
                icon = Icons.Outlined.Archive,
                label = "歸檔",
                enabled = enabled,
                onClick = onArchive,
                testTag = "batch_archive_button",
            )
            BatchBarButton(
                icon = Icons.Outlined.Label,
                label = "標籤",
                enabled = enabled,
                onClick = onManageTags,
                testTag = "batch_tags_button",
            )
            BatchBarButton(
                icon = Icons.Outlined.DeleteOutline,
                label = "刪除",
                enabled = enabled,
                isDestructive = true,
                onClick = onDelete,
                testTag = "batch_delete_button",
            )
        }
    }
}

@Composable
private fun BatchBarButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    isDestructive: Boolean = false,
    testTag: String,
    onClick: () -> Unit,
) {
    val tint = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
        isDestructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = androidx.compose.ui.graphics.Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .heightIn(min = 52.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

@Composable
fun BatchMoveCollectionDialog(
    selectedCount: Int,
    collections: List<SavedCollection>,
    onSelectCollection: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceHigh,
        title = { Text("移動 $selectedCount 則收藏至…") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { onSelectCollection("") },
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurface,
                    border = BorderStroke(1.dp, ObsidianOutline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("📥")
                        Text("未分類", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                collections.forEach { col ->
                    val colColor = parseHexColor(col.colorHex)
                    Surface(
                        onClick = { onSelectCollection(col.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianSurface,
                        border = BorderStroke(1.dp, colColor.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(col.emoji)
                            Text(col.name, style = MaterialTheme.typography.bodyMedium, color = colColor)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchTagsDialog(
    selectedCount: Int,
    allTags: List<SavedTag>,
    onAddTags: (List<String>) -> Unit,
    onRemoveTags: (List<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var pickedTagIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceHigh,
        title = { Text("批次管理標籤（$selectedCount 則）") },
        text = {
            if (allTags.isEmpty()) {
                Text("目前還沒有建立任何標籤，可於新增或編輯收藏時建立標籤。")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "勾選標籤後，選擇要「加上」或「移除」：",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        allTags.forEach { tag ->
                            val selected = tag.id in pickedTagIds
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    pickedTagIds = if (selected) pickedTagIds - tag.id else pickedTagIds + tag.id
                                },
                                label = { Text("#${tag.name}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AmberSecondary.copy(alpha = 0.22f),
                                    selectedLabelColor = AmberSecondary,
                                ),
                                modifier = Modifier.heightIn(min = 48.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    enabled = pickedTagIds.isNotEmpty(),
                    onClick = { onRemoveTags(pickedTagIds.toList()) },
                ) {
                    Text("移除標籤", color = MaterialTheme.colorScheme.error)
                }
                Button(
                    enabled = pickedTagIds.isNotEmpty(),
                    onClick = { onAddTags(pickedTagIds.toList()) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltPrimary,
                        contentColor = OnCobaltPrimary,
                    ),
                ) {
                    Text("加上標籤", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}

@Composable
fun BatchDeleteConfirmDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurfaceHigh,
        title = { Text("確定要刪除 $selectedCount 則收藏？") },
        text = { Text("此操作無法復原，收藏所附加的內部圖片檔案也會一併清除。") },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier.testTag("batch_delete_confirm_button"),
            ) {
                Text("確認刪除", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("取消") }
        },
    )
}
