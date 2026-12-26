package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.SavedItem
import com.example.data.model.SortOrder
import com.example.data.model.StatusFilter
import com.example.ui.HoldOnUiState
import com.example.ui.components.ClipboardDetectBanner
import com.example.ui.components.SavedItemCard
import com.example.ui.components.UNCATEGORIZED_COLLECTION_FILTER
import com.example.ui.components.filterLabel
import com.example.ui.theme.AmberSecondary
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceHigh
import com.example.ui.theme.OnCobaltPrimary

@Composable
fun HomeScreen(
    uiState: HoldOnUiState,
    onSearchQueryChange: (String) -> Unit,
    onSortOrderChange: (SortOrder) -> Unit,
    onStatusFilterChange: (StatusFilter) -> Unit,
    onToggleTagFilter: (String?) -> Unit,
    onOpenAdvancedFilter: () -> Unit = {},
    onClearPlatformFilter: () -> Unit = {},
    onClearCollectionFilter: () -> Unit = {},
    onRemoveTagFilter: (String) -> Unit = {},
    onClearAllAdvancedFilters: () -> Unit = {},
    onRandomPick: () -> Unit,
    onAddClick: () -> Unit,
    onItemClick: (SavedItem) -> Unit,
    onOpenLink: (SavedItem) -> Unit,
    onCopy: (SavedItem) -> Unit,
    onShare: (SavedItem) -> Unit,
    onToggleArchive: (SavedItem) -> Unit,
    onDelete: (SavedItem) -> Unit,
    onPhotoClick: (List<String>, Int) -> Unit,
    onReminderClick: (SavedItem) -> Unit = {},
    onEditItem: (SavedItem) -> Unit = {},
    detectedClipboardUrl: String? = null,
    onAcceptClipboardUrl: () -> Unit = {},
    onDismissClipboardUrl: () -> Unit = {},
    selectionMode: Boolean = false,
    selectedItemIds: Set<String> = emptySet(),
    onEnterSelectionMode: (SavedItem) -> Unit = {},
    onToggleSelectItem: (SavedItem) -> Unit = {},
    onToggleSelectAll: () -> Unit = {},
    onExitSelectionMode: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    if (selectionMode) {
        BackHandler(onBack = onExitSelectionMode)
    }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val collectionMap = remember(uiState.collections) { uiState.collections.associateBy { it.id } }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header: either Multi-Select Batch Bar OR normal Title + Random Pick
            item(key = "header") {
                if (selectionMode) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ObsidianSurfaceHigh,
                        border = BorderStroke(1.dp, CobaltPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("selection_mode_header"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = onExitSelectionMode,
                                    modifier = Modifier.testTag("selection_exit_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "結束多選",
                                    )
                                }
                                Text(
                                    text = "已選 ${selectedItemIds.size} 則",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CobaltPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            IconButton(
                                onClick = onToggleSelectAll,
                                modifier = Modifier.testTag("selection_select_all_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SelectAll,
                                    contentDescription = "全選或取消全選",
                                    tint = CobaltPrimary,
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = "已存 ${uiState.totalActiveCount} 則",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            onClick = onRandomPick,
                            shape = RoundedCornerShape(14.dp),
                            color = AmberSecondary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, AmberSecondary.copy(alpha = 0.38f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("random_pick_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = null,
                                    tint = AmberSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_random_pick),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AmberSecondary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }

            // Clipboard Quick Detection Banner
            if (!selectionMode && !detectedClipboardUrl.isNullOrBlank()) {
                item(key = "clipboard_banner") {
                    ClipboardDetectBanner(
                        detectedUrl = detectedClipboardUrl,
                        onQuickSave = onAcceptClipboardUrl,
                        onDismiss = onDismissClipboardUrl,
                    )
                }
            }

            // Search Bar
            item(key = "search_bar") {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.search_placeholder),
                            maxLines = 1,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.testTag("clear_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CobaltPrimary,
                        unfocusedBorderColor = ObsidianOutline,
                        focusedContainerColor = ObsidianSurface,
                        unfocusedContainerColor = ObsidianSurface,
                        cursorColor = CobaltPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input"),
                )
            }

            // Status Filter Pills + Advanced Filter Button + Sort Switcher
            item(key = "filters_and_sort") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatusFilter.entries.forEach { filter ->
                            val selected = uiState.statusFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onStatusFilterChange(filter) },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CobaltPrimary.copy(alpha = 0.22f),
                                    selectedLabelColor = CobaltPrimary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = ObsidianOutline,
                                    selectedBorderColor = CobaltPrimary.copy(alpha = 0.5f),
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("status_filter_${filter.name.lowercase()}"),
                            )
                        }
                    }

                    // Advanced Multi-Condition Filter Button
                    val advCount = uiState.activeAdvancedFilterCount
                    Surface(
                        onClick = onOpenAdvancedFilter,
                        shape = RoundedCornerShape(12.dp),
                        color = if (advCount > 0) CobaltPrimary.copy(alpha = 0.18f) else ObsidianSurfaceHigh,
                        border = BorderStroke(
                            1.dp,
                            if (advCount > 0) CobaltPrimary.copy(alpha = 0.55f) else ObsidianOutline,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_advanced_filter_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FilterList,
                                contentDescription = "進階篩選",
                                tint = if (advCount > 0) CobaltPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = if (advCount > 0) "篩選 $advCount" else "篩選",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (advCount > 0) CobaltPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }

                    Box {
                        Surface(
                            onClick = { sortMenuExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            color = ObsidianSurfaceHigh,
                            border = BorderStroke(1.dp, ObsidianOutline),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("sort_menu_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = "排序方式",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = uiState.sortOrder.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                            containerColor = ObsidianSurfaceHigh,
                        ) {
                            SortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = { Text(order.label) },
                                    trailingIcon = {
                                        if (order == uiState.sortOrder) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = CobaltPrimary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSortOrderChange(order)
                                        sortMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                }
            }

            // Active Advanced Filter Removable Chips Bar
            if (uiState.activeAdvancedFilterCount > 0) {
                item(key = "active_filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        uiState.filterPlatform?.let { platform ->
                            ActiveFilterChip(
                                label = platform.filterLabel(),
                                onRemove = onClearPlatformFilter,
                                testTag = "active_chip_platform",
                            )
                        }
                        uiState.filterCollectionId?.let { colId ->
                            val label = if (colId == UNCATEGORIZED_COLLECTION_FILTER) {
                                "未分類"
                            } else {
                                collectionMap[colId]?.let { "${it.emoji} ${it.name}" } ?: "指定收藏夾"
                            }
                            ActiveFilterChip(
                                label = label,
                                onRemove = onClearCollectionFilter,
                                testTag = "active_chip_collection",
                            )
                        }
                        uiState.filterTagIds.forEach { tagId ->
                            val tag = uiState.tags.firstOrNull { it.id == tagId }
                            if (tag != null) {
                                ActiveFilterChip(
                                    label = "#${tag.name}",
                                    isSecondary = true,
                                    onRemove = { onRemoveTagFilter(tagId) },
                                    testTag = "active_chip_tag_${tag.name}",
                                )
                            }
                        }
                        if (uiState.activeAdvancedFilterCount >= 2) {
                            Surface(
                                onClick = onClearAllAdvancedFilters,
                                shape = RoundedCornerShape(50),
                                color = ObsidianSurfaceHigh,
                                border = BorderStroke(0.5.dp, ObsidianOutline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("active_chips_clear_all"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                ) {
                                    Text(
                                        text = "全部清除",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Items or Empty State
            if (uiState.filteredItems.isEmpty()) {
                item(key = "empty_state") {
                    EmptyVaultState(
                        isFiltering = uiState.searchQuery.isNotBlank() ||
                            uiState.activeAdvancedFilterCount > 0 ||
                            uiState.statusFilter != StatusFilter.ACTIVE,
                        onAddClick = onAddClick,
                        onClearFilters = {
                            onSearchQueryChange("")
                            onClearAllAdvancedFilters()
                            onStatusFilterChange(StatusFilter.ACTIVE)
                        },
                    )
                }
            } else {
                items(
                    items = uiState.filteredItems,
                    key = { it.id },
                ) { item ->
                    SavedItemCard(
                        item = item,
                        collection = collectionMap[item.collectionId],
                        onCardClick = {
                            if (selectionMode) onToggleSelectItem(item) else onItemClick(item)
                        },
                        onOpenLink = { onOpenLink(item) },
                        onCopy = { onCopy(item) },
                        onShare = { onShare(item) },
                        onToggleArchive = { onToggleArchive(item) },
                        onDelete = { onDelete(item) },
                        onPhotoClick = { paths, idx ->
                            if (selectionMode) onToggleSelectItem(item) else onPhotoClick(paths, idx)
                        },
                        onReminderClick = { onReminderClick(item) },
                        onEditClick = { onEditItem(item) },
                        selectionMode = selectionMode,
                        isSelected = item.id in selectedItemIds,
                        onLongClick = {
                            if (selectionMode) onToggleSelectItem(item) else onEnterSelectionMode(item)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyVaultState(
    isFiltering: Boolean,
    onAddClick: () -> Unit,
    onClearFilters: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_vault)
    } else {
        null
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 220.dp)
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(24.dp)),
        ) {
            AsyncImage(
                model = R.drawable.img_empty_vault,
                contentDescription = stringResource(R.string.cd_empty_vault),
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.Transparent, ObsidianBackground.copy(alpha = 0.55f)),
                        ),
                    ),
            )
        }

        Text(
            text = if (isFiltering) "找不到符合條件的收藏" else stringResource(R.string.empty_items_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Text(
            text = if (isFiltering) "試試看調整搜尋關鍵字或清除篩選條件" else stringResource(R.string.empty_items_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        Spacer(Modifier.height(4.dp))

        if (isFiltering) {
            Button(
                onClick = onClearFilters,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ObsidianSurfaceHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                ),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("清除篩選條件")
            }
        } else {
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CobaltPrimary,
                    contentColor = OnCobaltPrimary,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("empty_add_first_button"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("新增第一則收藏", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ActiveFilterChip(
    label: String,
    onRemove: () -> Unit,
    testTag: String,
    isSecondary: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    val accent = if (isSecondary) cs.secondary else cs.primary
    Surface(
        onClick = onRemove,
        shape = RoundedCornerShape(50),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = accent,
                fontWeight = FontWeight.SemiBold,
            )
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = "取消篩選 $label",
                tint = accent,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}
