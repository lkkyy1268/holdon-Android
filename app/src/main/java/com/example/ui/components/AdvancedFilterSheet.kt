package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.SavedCollection
import com.example.data.model.SavedTag
import com.example.data.model.SourcePlatform

const val UNCATEGORIZED_COLLECTION_FILTER = "__uncategorized__"

fun SourcePlatform.filterLabel(): String = when (this) {
    SourcePlatform.INSTAGRAM -> "Instagram"
    SourcePlatform.THREADS -> "Threads"
    SourcePlatform.YOUTUBE -> "YouTube"
    SourcePlatform.WEB -> "一般網頁"
    SourcePlatform.NOTE -> "純筆記／照片"
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvancedFilterSheet(
    currentPlatform: SourcePlatform?,
    currentCollectionId: String?,
    currentTagIds: Set<String>,
    collections: List<SavedCollection>,
    tags: List<SavedTag>,
    computePreviewCount: (SourcePlatform?, String?, Set<String>) -> Int,
    onApply: (SourcePlatform?, String?, Set<String>) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var draftPlatform by remember(currentPlatform) { mutableStateOf(currentPlatform) }
    var draftCollectionId by remember(currentCollectionId) { mutableStateOf(currentCollectionId) }
    var draftTagIds by remember(currentTagIds) { mutableStateOf(currentTagIds) }

    val matchingCount = computePreviewCount(draftPlatform, draftCollectionId, draftTagIds)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = cs.surface,
        contentColor = cs.onSurface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FilterList,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = "多條件進階篩選",
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "可與關鍵字搜尋、狀態及排序同時生效",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("filter_sheet_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "關閉篩選",
                        tint = cs.onSurfaceVariant,
                    )
                }
            }

            // 1. Source Platform (Single select, optional)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "來源平台（單選）",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SourcePlatform.entries.forEach { platform ->
                        val selected = draftPlatform == platform
                        FilterChip(
                            selected = selected,
                            onClick = { draftPlatform = if (selected) null else platform },
                            label = { Text(platform.filterLabel()) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primary.copy(alpha = 0.22f),
                                selectedLabelColor = cs.primary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = cs.outline,
                                selectedBorderColor = cs.primary.copy(alpha = 0.55f),
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("filter_platform_${platform.name.lowercase()}"),
                        )
                    }
                }
            }

            HorizontalDivider(color = cs.outlineVariant)

            // 2. Collection (Single select, includes fixed "未分類")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "依收藏夾（單選）",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val uncatSelected = draftCollectionId == UNCATEGORIZED_COLLECTION_FILTER
                    FilterChip(
                        selected = uncatSelected,
                        onClick = {
                            draftCollectionId = if (uncatSelected) null else UNCATEGORIZED_COLLECTION_FILTER
                        },
                        label = { Text("📥 未分類") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cs.primary.copy(alpha = 0.22f),
                            selectedLabelColor = cs.primary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = uncatSelected,
                            borderColor = cs.outline,
                            selectedBorderColor = cs.primary.copy(alpha = 0.55f),
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_collection_uncategorized"),
                    )
                    collections.forEach { col ->
                        val selected = draftCollectionId == col.id
                        FilterChip(
                            selected = selected,
                            onClick = { draftCollectionId = if (selected) null else col.id },
                            label = { Text("${col.emoji} ${col.name}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = cs.primary.copy(alpha = 0.22f),
                                selectedLabelColor = cs.primary,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = cs.outline,
                                selectedBorderColor = cs.primary.copy(alpha = 0.55f),
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = cs.outlineVariant)

            // 3. Tags (Multi-select AND intersection)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "依標籤組合（複選 · 需同時符合所有已選標籤）",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.onSurface,
                )
                if (tags.isEmpty()) {
                    Text(
                        text = "尚未建立任何標籤",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tags.forEach { tag ->
                            val selected = tag.id in draftTagIds
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    draftTagIds = if (selected) {
                                        draftTagIds - tag.id
                                    } else {
                                        draftTagIds + tag.id
                                    }
                                },
                                label = { Text("#${tag.name}") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = cs.secondary.copy(alpha = 0.22f),
                                    selectedLabelColor = cs.secondary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = cs.outline,
                                    selectedBorderColor = cs.secondary.copy(alpha = 0.55f),
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("filter_tag_${tag.name}"),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            // Footer: Clear All + Apply with live matching count
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        draftPlatform = null
                        draftCollectionId = null
                        draftTagIds = emptySet()
                        onClearAll()
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, cs.outline),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("filter_clear_all_button"),
                ) {
                    Text("清除全部")
                }
                Button(
                    onClick = { onApply(draftPlatform, draftCollectionId, draftTagIds) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cs.primary,
                        contentColor = cs.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(52.dp)
                        .testTag("filter_apply_button"),
                ) {
                    Text(
                        text = "套用篩選（符合 $matchingCount 筆）",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
