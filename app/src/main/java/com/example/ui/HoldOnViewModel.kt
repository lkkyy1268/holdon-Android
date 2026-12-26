package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.HoldOnRepository
import com.example.data.backup.BackupManager
import com.example.data.cloud.CloudBackupRepository
import com.example.data.local.LocalImageStorage
import com.example.data.local.SessionPreferences
import com.example.data.local.SyncMetadata
import com.example.data.model.LinkPreview
import com.example.data.model.SavedCollection
import com.example.data.model.SavedItem
import com.example.data.model.SavedTag
import com.example.data.model.SortOrder
import com.example.data.model.SourcePlatform
import com.example.data.model.StatusFilter
import com.example.data.network.LinkPreviewFetcher
import com.example.data.ocr.TextRecognizerEngine
import com.example.data.reminder.ReminderScheduler
import com.example.data.util.UrlNormalizer
import com.example.ui.appearance.AppIconManager
import com.example.ui.appearance.AppIconOption
import com.example.ui.components.UNCATEGORIZED_COLLECTION_FILTER
import com.example.ui.theme.CustomPaletteConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QuickSaveDraft(
    val rawInput: String = "",
    val url: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val domain: String = "",
    val platform: SourcePlatform = SourcePlatform.NOTE,
    val selectedCollectionId: String = "",
    val selectedTagIds: Set<String> = emptySet(),
    val note: String = "",
    val isFetchingPreview: Boolean = false,
    val isFromShareIntent: Boolean = false,
    val isSaving: Boolean = false,
    val localImagePaths: List<String> = emptyList(),
    val reminderAt: Long? = null,
)

data class EditItemDraft(
    val itemId: String = "",
    val url: String = "",
    val title: String = "",
    val description: String = "",
    val imageUrl: String = "",
    val domain: String = "",
    val platform: SourcePlatform = SourcePlatform.NOTE,
    val collectionId: String = "",
    val selectedTagIds: Set<String> = emptySet(),
    val note: String = "",
    val ocrText: String = "",
    val localImagePaths: List<String> = emptyList(),
    val originalImagePaths: List<String> = emptyList(),
    val originalSnapshotHash: Int = 0,
    val isFetchingPreview: Boolean = false,
    val isSaving: Boolean = false,
) {
    fun currentContentHash(): Int = listOf(
        url, title, description, imageUrl, collectionId, selectedTagIds.sorted(), note, ocrText, localImagePaths,
    ).hashCode()

    val isDirty: Boolean
        get() = originalSnapshotHash != 0 && currentContentHash() != originalSnapshotHash
}

data class HoldOnUiState(
    val allItems: List<SavedItem> = emptyList(),
    val filteredItems: List<SavedItem> = emptyList(),
    val collections: List<SavedCollection> = emptyList(),
    val tags: List<SavedTag> = emptyList(),
    val searchQuery: String = "",
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val statusFilter: StatusFilter = StatusFilter.ACTIVE,
    val selectedTagId: String? = null,
    val filterPlatform: SourcePlatform? = null,
    val filterCollectionId: String? = null,
    val filterTagIds: Set<String> = emptySet(),
    val activeCollectionDetailId: String? = null,
    val totalActiveCount: Int = 0,
    val archivedCount: Int = 0,
    val syncMetadata: SyncMetadata = SyncMetadata(),
    val isCloudBusy: Boolean = false,
) {
    val activeAdvancedFilterCount: Int
        get() = (if (filterPlatform != null) 1 else 0) +
            (if (filterCollectionId != null) 1 else 0) +
            filterTagIds.size
}

private data class FilterCriteria(
    val searchQuery: String,
    val sortOrder: SortOrder,
    val statusFilter: StatusFilter,
    val filterPlatform: SourcePlatform?,
    val filterCollectionId: String?,
    val filterTagIds: Set<String>,
    val activeCollectionDetailId: String?,
)

class HoldOnViewModel(
    private val repository: HoldOnRepository,
    private val sessionPreferences: SessionPreferences,
    private val cloudBackupRepository: CloudBackupRepository,
    private val textRecognizerEngine: TextRecognizerEngine,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val sortOrder = MutableStateFlow(SortOrder.NEWEST)
    private val statusFilter = MutableStateFlow(StatusFilter.ACTIVE)
    private val filterPlatform = MutableStateFlow<SourcePlatform?>(null)
    private val filterCollectionId = MutableStateFlow<String?>(null)
    private val filterTagIds = MutableStateFlow<Set<String>>(emptySet())
    private val activeCollectionDetailId = MutableStateFlow<String?>(null)
    private val isCloudBusy = MutableStateFlow(false)

    private val _quickSaveVisible = MutableStateFlow(false)
    val quickSaveVisible: StateFlow<Boolean> = _quickSaveVisible.asStateFlow()

    private val _quickSaveDraft = MutableStateFlow(QuickSaveDraft())
    val quickSaveDraft: StateFlow<QuickSaveDraft> = _quickSaveDraft.asStateFlow()

    private val _selectedDetailItemId = MutableStateFlow<String?>(null)
    val selectedDetailItemId: StateFlow<String?> = _selectedDetailItemId.asStateFlow()

    private val _randomPickItemId = MutableStateFlow<String?>(null)
    val randomPickItemId: StateFlow<String?> = _randomPickItemId.asStateFlow()

    private val _duplicateWarningItem = MutableStateFlow<SavedItem?>(null)
    val duplicateWarningItem: StateFlow<SavedItem?> = _duplicateWarningItem.asStateFlow()

    private val _reminderTargetItemId = MutableStateFlow<String?>(null)
    val reminderTargetItemId: StateFlow<String?> = _reminderTargetItemId.asStateFlow()

    private val _ocrInProgressItemIds = MutableStateFlow<Set<String>>(emptySet())
    val ocrInProgressItemIds: StateFlow<Set<String>> = _ocrInProgressItemIds.asStateFlow()

    private val _isSelectionMode = MutableStateFlow(false)
    val isSelectionMode: StateFlow<Boolean> = _isSelectionMode.asStateFlow()

    private val _selectedItemIds = MutableStateFlow<Set<String>>(emptySet())
    val selectedItemIds: StateFlow<Set<String>> = _selectedItemIds.asStateFlow()

    private val _detectedClipboardUrl = MutableStateFlow<String?>(null)
    val detectedClipboardUrl: StateFlow<String?> = _detectedClipboardUrl.asStateFlow()

    private val _editItemDraft = MutableStateFlow<EditItemDraft?>(null)
    val editItemDraft: StateFlow<EditItemDraft?> = _editItemDraft.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val isGuestMode: StateFlow<Boolean> = sessionPreferences.guestModeFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = false,
        )

    val selectedAppIcon: StateFlow<AppIconOption> = sessionPreferences.selectedIconIdFlow
        .map { AppIconOption.fromId(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AppIconOption.DEFAULT,
        )

    val customPalette: StateFlow<CustomPaletteConfig> = sessionPreferences.customPaletteFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CustomPaletteConfig.DEFAULT,
        )

    private var previewJob: Job? = null
    private var editPreviewJob: Job? = null

    private val advancedFiltersFlow = combine(
        filterPlatform,
        filterCollectionId,
        filterTagIds,
    ) { platform, colId, tagIds ->
        Triple(platform, colId, tagIds)
    }

    private val filterCriteriaFlow = combine(
        searchQuery,
        sortOrder,
        statusFilter,
        advancedFiltersFlow,
        activeCollectionDetailId,
    ) { query, sort, status, adv, colDetailId ->
        FilterCriteria(
            searchQuery = query,
            sortOrder = sort,
            statusFilter = status,
            filterPlatform = adv.first,
            filterCollectionId = adv.second,
            filterTagIds = adv.third,
            activeCollectionDetailId = colDetailId,
        )
    }

    val uiState: StateFlow<HoldOnUiState> = combine(
        repository.items,
        repository.collections,
        repository.tags,
        filterCriteriaFlow,
        sessionPreferences.syncMetadataFlow,
        isCloudBusy,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val items = values[0] as List<SavedItem>
        @Suppress("UNCHECKED_CAST")
        val collections = values[1] as List<SavedCollection>
        @Suppress("UNCHECKED_CAST")
        val tags = values[2] as List<SavedTag>
        val criteria = values[3] as FilterCriteria
        val syncMeta = values[4] as SyncMetadata
        val cloudBusy = values[5] as Boolean

        val filtered = applyFiltersAndSort(items, criteria, collections)
        val activeCount = items.count { !it.isArchived }
        val archivedCount = items.count { it.isArchived }

        HoldOnUiState(
            allItems = items,
            filteredItems = filtered,
            collections = collections,
            tags = tags,
            searchQuery = criteria.searchQuery,
            sortOrder = criteria.sortOrder,
            statusFilter = criteria.statusFilter,
            selectedTagId = criteria.filterTagIds.firstOrNull(),
            filterPlatform = criteria.filterPlatform,
            filterCollectionId = criteria.filterCollectionId,
            filterTagIds = criteria.filterTagIds,
            activeCollectionDetailId = criteria.activeCollectionDetailId,
            totalActiveCount = activeCount,
            archivedCount = archivedCount,
            syncMetadata = syncMeta,
            isCloudBusy = cloudBusy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = HoldOnUiState(),
    )

    init {
        viewModelScope.launch {
            repository.ensureDefaultSeeds()
            repository.backfillNormalizedUrls()
        }
    }

    private fun applyFiltersAndSort(
        items: List<SavedItem>,
        criteria: FilterCriteria,
        collections: List<SavedCollection>,
    ): List<SavedItem> {
        val collectionNames = collections.associate { it.id to it.name }
        val q = criteria.searchQuery.trim().lowercase()

        val filtered = items.filter { item ->
            val matchesStatus = when (criteria.statusFilter) {
                StatusFilter.ACTIVE -> !item.isArchived
                StatusFilter.ARCHIVED -> item.isArchived
            }
            if (!matchesStatus) return@filter false

            if (criteria.filterPlatform != null && item.platform != criteria.filterPlatform) {
                return@filter false
            }

            if (criteria.filterCollectionId != null) {
                val matchesCol = if (criteria.filterCollectionId == UNCATEGORIZED_COLLECTION_FILTER) {
                    item.collectionId.isBlank()
                } else {
                    item.collectionId == criteria.filterCollectionId
                }
                if (!matchesCol) return@filter false
            }

            // Multi-select tag AND intersection logic
            if (criteria.filterTagIds.isNotEmpty()) {
                val itemTagIds = item.tags.map { it.id }.toSet()
                if (!itemTagIds.containsAll(criteria.filterTagIds)) {
                    return@filter false
                }
            }

            if (q.isNotEmpty()) {
                val colName = collectionNames[item.collectionId].orEmpty()
                val matchesText = item.title.lowercase().contains(q) ||
                    item.description.lowercase().contains(q) ||
                    item.url.lowercase().contains(q) ||
                    item.domain.lowercase().contains(q) ||
                    item.note.lowercase().contains(q) ||
                    item.ocrText.lowercase().contains(q) ||
                    colName.lowercase().contains(q) ||
                    item.tags.any { it.name.lowercase().contains(q) }
                if (!matchesText) return@filter false
            }
            true
        }

        return when (criteria.sortOrder) {
            SortOrder.NEWEST -> filtered.sortedByDescending { it.createdAt }
            SortOrder.OLDEST -> filtered.sortedBy { it.createdAt }
        }
    }

    fun setGuestMode(enabled: Boolean) {
        viewModelScope.launch {
            sessionPreferences.setGuestMode(enabled)
        }
    }

    fun updateSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun updateSortOrder(order: SortOrder) {
        sortOrder.value = order
    }

    fun updateStatusFilter(filter: StatusFilter) {
        statusFilter.value = filter
    }

    fun toggleTagFilter(tagId: String?) {
        if (tagId == null) {
            filterTagIds.value = emptySet()
            return
        }
        val current = filterTagIds.value
        filterTagIds.value = if (tagId in current) current - tagId else current + tagId
    }

    fun applyAdvancedFilters(
        platform: SourcePlatform?,
        collectionId: String?,
        tagIds: Set<String>,
    ) {
        filterPlatform.value = platform
        filterCollectionId.value = collectionId
        filterTagIds.value = tagIds
    }

    fun clearAdvancedFilters() {
        filterPlatform.value = null
        filterCollectionId.value = null
        filterTagIds.value = emptySet()
    }

    fun clearPlatformFilter() {
        filterPlatform.value = null
    }

    fun clearCollectionFilter() {
        filterCollectionId.value = null
    }

    fun removeTagFilter(tagId: String) {
        filterTagIds.value = filterTagIds.value - tagId
    }

    fun previewAdvancedFilterCount(
        platform: SourcePlatform?,
        collectionId: String?,
        tagIds: Set<String>,
    ): Int {
        val state = uiState.value
        val previewCriteria = FilterCriteria(
            searchQuery = state.searchQuery,
            sortOrder = state.sortOrder,
            statusFilter = state.statusFilter,
            filterPlatform = platform,
            filterCollectionId = collectionId,
            filterTagIds = tagIds,
            activeCollectionDetailId = state.activeCollectionDetailId,
        )
        return applyFiltersAndSort(state.allItems, previewCriteria, state.collections).size
    }

    fun openCollectionDetail(collectionId: String?) {
        activeCollectionDetailId.value = collectionId
    }

    fun openItemDetail(itemId: String) {
        _selectedDetailItemId.value = itemId
    }

    fun closeItemDetail() {
        _selectedDetailItemId.value = null
    }

    fun drawRandomItem() {
        val pool = uiState.value.allItems.filter { !it.isArchived }
        if (pool.isEmpty()) {
            emitMessage("目前沒有可抽取的收藏，先存一則吧！")
            return
        }
        val picked = pool.random()
        _randomPickItemId.value = picked.id
    }

    fun dismissRandomPick() {
        _randomPickItemId.value = null
    }

    fun openManualQuickSave() {
        previewJob?.cancel()
        _quickSaveDraft.value = QuickSaveDraft(
            selectedCollectionId = uiState.value.activeCollectionDetailId.orEmpty(),
        )
        _quickSaveVisible.value = true
    }

    fun openShareQuickSave(sharedText: String) {
        val cleaned = sharedText.trim()
        if (cleaned.isEmpty()) return
        previewJob?.cancel()
        val detectedUrl = LinkPreviewFetcher.extractFirstUrl(cleaned).orEmpty()
        val detectedPlatform = LinkPreviewFetcher.detectPlatform(detectedUrl.ifBlank { null })
        val remainder = LinkPreviewFetcher.extractNoteRemainder(cleaned, detectedUrl.ifBlank { null })
        _quickSaveDraft.value = QuickSaveDraft(
            rawInput = cleaned,
            url = detectedUrl,
            domain = if (detectedUrl.isNotBlank()) LinkPreviewFetcher.extractHost(detectedUrl) else "",
            platform = detectedPlatform,
            title = if (detectedUrl.isBlank()) cleaned.lineSequence().firstOrNull()?.take(60).orEmpty() else "",
            description = if (detectedUrl.isBlank()) cleaned.take(500) else "",
            note = remainder,
            selectedCollectionId = "",
            isFromShareIntent = true,
            isFetchingPreview = detectedUrl.isNotBlank(),
        )
        _quickSaveVisible.value = true
        if (detectedUrl.isNotBlank()) {
            fetchPreviewForCurrentInput(cleaned, debounceMs = 0L)
            checkDuplicateForIncomingUrl(detectedUrl)
        }
    }

    private fun checkDuplicateForIncomingUrl(rawUrl: String) {
        val norm = UrlNormalizer.normalize(rawUrl)
        if (norm.isEmpty()) return
        viewModelScope.launch {
            val existing = repository.findDuplicateByUrl(rawUrl)
            if (existing != null) {
                _duplicateWarningItem.value = existing
            }
        }
    }

    fun openImageShareQuickSave(sharedImagePaths: List<String>, sharedText: String? = null) {
        if (sharedImagePaths.isEmpty()) return
        previewJob?.cancel()
        val cleaned = sharedText?.trim().orEmpty()
        val detectedUrl = if (cleaned.isNotBlank()) LinkPreviewFetcher.extractFirstUrl(cleaned).orEmpty() else ""
        val detectedPlatform = if (detectedUrl.isNotBlank()) {
            LinkPreviewFetcher.detectPlatform(detectedUrl)
        } else {
            SourcePlatform.NOTE
        }
        val remainder = if (cleaned.isNotBlank()) {
            LinkPreviewFetcher.extractNoteRemainder(cleaned, detectedUrl.ifBlank { null })
        } else {
            ""
        }
        val defaultTitle = when {
            detectedUrl.isNotBlank() -> ""
            cleaned.isNotBlank() -> cleaned.lineSequence().firstOrNull()?.take(60).orEmpty()
            sharedImagePaths.size == 1 -> "圖片收藏"
            else -> "圖片收藏（${sharedImagePaths.size} 張）"
        }
        _quickSaveDraft.value = QuickSaveDraft(
            rawInput = cleaned,
            url = detectedUrl,
            domain = if (detectedUrl.isNotBlank()) LinkPreviewFetcher.extractHost(detectedUrl) else "",
            platform = detectedPlatform,
            title = defaultTitle,
            description = if (detectedUrl.isBlank()) cleaned.take(500) else "",
            note = remainder,
            selectedCollectionId = "",
            isFromShareIntent = true,
            isFetchingPreview = detectedUrl.isNotBlank(),
            localImagePaths = sharedImagePaths,
        )
        _quickSaveVisible.value = true
        if (detectedUrl.isNotBlank()) {
            fetchPreviewForCurrentInput(cleaned, debounceMs = 0L)
        }
    }

    fun addQuickSaveImages(paths: List<String>) {
        if (paths.isEmpty()) return
        val current = _quickSaveDraft.value
        _quickSaveDraft.value = current.copy(
            localImagePaths = (current.localImagePaths + paths).distinct(),
        )
    }

    fun removeQuickSaveImage(context: Context, path: String) {
        val current = _quickSaveDraft.value
        if (path in current.localImagePaths) {
            _quickSaveDraft.value = current.copy(
                localImagePaths = current.localImagePaths.filterNot { it == path },
            )
            LocalImageStorage.deleteInternalFiles(context, listOf(path))
        }
    }

    fun dismissQuickSave(context: Context) {
        previewJob?.cancel()
        val draftPaths = _quickSaveDraft.value.localImagePaths
        if (draftPaths.isNotEmpty()) {
            LocalImageStorage.deleteInternalFiles(context, draftPaths)
        }
        _quickSaveDraft.value = QuickSaveDraft()
        _quickSaveVisible.value = false
    }

    fun updateQuickSaveRawInput(input: String) {
        val current = _quickSaveDraft.value
        val url = LinkPreviewFetcher.extractFirstUrl(input).orEmpty()
        val platform = LinkPreviewFetcher.detectPlatform(url.ifBlank { null })
        _quickSaveDraft.value = current.copy(
            rawInput = input,
            url = url,
            domain = if (url.isNotBlank()) LinkPreviewFetcher.extractHost(url) else "",
            platform = platform,
        )
        if (url.isNotBlank()) {
            fetchPreviewForCurrentInput(input, debounceMs = 550L)
        } else {
            previewJob?.cancel()
            val firstLine = input.trim().lineSequence().firstOrNull { it.isNotBlank() }?.take(60).orEmpty()
            _quickSaveDraft.value = _quickSaveDraft.value.copy(
                title = firstLine,
                description = input.trim().take(500),
                imageUrl = "",
                isFetchingPreview = false,
            )
        }
    }

    fun refreshQuickSavePreview() {
        val raw = _quickSaveDraft.value.rawInput
        if (raw.isBlank()) return
        fetchPreviewForCurrentInput(raw, debounceMs = 0L)
    }

    private fun fetchPreviewForCurrentInput(rawInput: String, debounceMs: Long) {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            if (debounceMs > 0L) delay(debounceMs)
            _quickSaveDraft.value = _quickSaveDraft.value.copy(isFetchingPreview = true)
            val preview: LinkPreview = LinkPreviewFetcher.fetchPreview(rawInput)
            val latest = _quickSaveDraft.value
            _quickSaveDraft.value = latest.copy(
                url = preview.url,
                title = if (latest.title.isBlank() || latest.isFromShareIntent || preview.url.isNotBlank()) {
                    preview.title
                } else {
                    latest.title
                },
                description = preview.description,
                imageUrl = preview.imageUrl,
                domain = preview.domain,
                platform = preview.platform,
                note = if (latest.note.isBlank() && preview.extractedNote.isNotBlank()) {
                    preview.extractedNote
                } else {
                    latest.note
                },
                isFetchingPreview = false,
            )
        }
    }

    fun updateQuickSaveTitle(title: String) {
        _quickSaveDraft.value = _quickSaveDraft.value.copy(title = title)
    }

    fun updateQuickSaveNote(note: String) {
        _quickSaveDraft.value = _quickSaveDraft.value.copy(note = note)
    }

    fun updateQuickSaveReminder(triggerAtMs: Long?) {
        _quickSaveDraft.value = _quickSaveDraft.value.copy(reminderAt = triggerAtMs)
    }

    fun selectQuickSaveCollection(collectionId: String) {
        _quickSaveDraft.value = _quickSaveDraft.value.copy(selectedCollectionId = collectionId)
    }

    fun toggleQuickSaveTag(tagId: String) {
        val current = _quickSaveDraft.value.selectedTagIds
        val updated = if (tagId in current) current - tagId else current + tagId
        _quickSaveDraft.value = _quickSaveDraft.value.copy(selectedTagIds = updated)
    }

    fun addTagAndSelectInQuickSave(rawName: String) {
        viewModelScope.launch {
            val tag = repository.createOrGetTag(rawName) ?: return@launch
            val current = _quickSaveDraft.value.selectedTagIds
            _quickSaveDraft.value = _quickSaveDraft.value.copy(selectedTagIds = current + tag.id)
        }
    }

    fun commitQuickSave(context: Context, forceSaveDuplicate: Boolean = false) {
        val draft = _quickSaveDraft.value
        val hasContent = draft.rawInput.isNotBlank() ||
            draft.url.isNotBlank() ||
            draft.title.isNotBlank() ||
            draft.localImagePaths.isNotEmpty()
        if (!hasContent) {
            emitMessage("請先貼上網址、輸入文字或附加照片")
            return
        }
        viewModelScope.launch {
            val finalUrl = draft.url.ifBlank { LinkPreviewFetcher.extractFirstUrl(draft.rawInput).orEmpty() }
            if (!forceSaveDuplicate && finalUrl.isNotBlank()) {
                val existing = repository.findDuplicateByUrl(finalUrl)
                if (existing != null) {
                    _duplicateWarningItem.value = existing
                    return@launch
                }
            }
            _quickSaveDraft.value = _quickSaveDraft.value.copy(isSaving = true)
            try {
                val finalTitle = draft.title.trim().ifBlank {
                    when {
                        finalUrl.isNotBlank() -> draft.domain.ifBlank { finalUrl.take(60) }
                        draft.rawInput.isNotBlank() -> draft.rawInput.trim().lineSequence().firstOrNull()?.take(60) ?: "靈感筆記"
                        draft.localImagePaths.size == 1 -> "圖片收藏"
                        draft.localImagePaths.size > 1 -> "圖片收藏（${draft.localImagePaths.size} 張）"
                        else -> "靈感筆記"
                    }
                }
                val finalDesc = draft.description.ifBlank {
                    if (finalUrl.isBlank()) draft.rawInput.trim().take(500) else ""
                }
                val attachedPhotos = draft.localImagePaths
                val reminderAt = draft.reminderAt
                val savedId = repository.saveNewItem(
                    url = finalUrl,
                    title = finalTitle,
                    description = finalDesc,
                    imageUrl = draft.imageUrl,
                    platform = if (finalUrl.isBlank()) SourcePlatform.NOTE else draft.platform,
                    domain = draft.domain,
                    collectionId = draft.selectedCollectionId,
                    note = draft.note,
                    tagIds = draft.selectedTagIds.toList(),
                    localImagePaths = attachedPhotos,
                    reminderAt = reminderAt,
                )
                if (reminderAt != null) {
                    ReminderScheduler.schedule(context, savedId, reminderAt)
                }
                val normalized = UrlNormalizer.normalize(finalUrl)
                if (normalized.isNotEmpty()) {
                    sessionPreferences.setLastSavedClipboardUrl(normalized)
                    if (_detectedClipboardUrl.value?.let { UrlNormalizer.normalize(it) } == normalized) {
                        _detectedClipboardUrl.value = null
                    }
                }
                _duplicateWarningItem.value = null
                _quickSaveDraft.value = QuickSaveDraft()
                _quickSaveVisible.value = false
                emitMessage(
                    if (reminderAt != null) {
                        "已存入並設定提醒：${ReminderScheduler.formatBadge(reminderAt)}"
                    } else {
                        "已存入「先放這」"
                    },
                )
                if (attachedPhotos.isNotEmpty()) {
                    runOcrForItem(savedId, attachedPhotos, notifyUser = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("儲存失敗：${e.localizedMessage ?: "未知錯誤"}")
                _quickSaveDraft.value = _quickSaveDraft.value.copy(isSaving = false)
            }
        }
    }

    fun viewExistingDuplicate(context: Context) {
        val existing = _duplicateWarningItem.value ?: return
        _duplicateWarningItem.value = null
        dismissQuickSave(context)
        _selectedDetailItemId.value = existing.id
    }

    fun confirmSaveDuplicate(context: Context) {
        _duplicateWarningItem.value = null
        commitQuickSave(context, forceSaveDuplicate = true)
    }

    fun cancelDuplicatePrompt(context: Context) {
        val fromShare = _quickSaveDraft.value.isFromShareIntent
        _duplicateWarningItem.value = null
        if (fromShare) {
            dismissQuickSave(context)
        }
    }

    fun updateItemNote(itemId: String, note: String) {
        viewModelScope.launch {
            repository.updateNote(itemId, note)
            emitMessage("筆記已儲存")
        }
    }

    // --- Full Item Editing ---
    fun openEditItem(item: SavedItem) {
        editPreviewJob?.cancel()
        val initial = EditItemDraft(
            itemId = item.id,
            url = item.url,
            title = item.title,
            description = item.description,
            imageUrl = item.imageUrl,
            domain = item.domain,
            platform = item.platform,
            collectionId = item.collectionId,
            selectedTagIds = item.tags.map { it.id }.toSet(),
            note = item.note,
            ocrText = item.ocrText,
            localImagePaths = item.localImagePaths,
            originalImagePaths = item.localImagePaths,
        )
        _editItemDraft.value = initial.copy(originalSnapshotHash = initial.currentContentHash())
    }

    fun dismissEditItem(context: Context) {
        editPreviewJob?.cancel()
        val draft = _editItemDraft.value
        if (draft != null) {
            // Only delete newly added files that were never saved; preserve existing DB images
            val unsavedNewPaths = draft.localImagePaths.filterNot { it in draft.originalImagePaths }
            if (unsavedNewPaths.isNotEmpty()) {
                LocalImageStorage.deleteInternalFiles(context, unsavedNewPaths)
            }
        }
        _editItemDraft.value = null
    }

    fun updateEditTitle(title: String) {
        _editItemDraft.value = _editItemDraft.value?.copy(title = title)
    }

    fun updateEditUrl(url: String) {
        val current = _editItemDraft.value ?: return
        val extracted = LinkPreviewFetcher.extractFirstUrl(url).orEmpty()
        val platform = if (extracted.isNotBlank()) LinkPreviewFetcher.detectPlatform(extracted) else SourcePlatform.NOTE
        val domain = if (extracted.isNotBlank()) LinkPreviewFetcher.extractHost(extracted) else ""
        _editItemDraft.value = current.copy(
            url = url,
            platform = platform,
            domain = domain,
        )
    }

    fun refreshEditPreview() {
        val current = _editItemDraft.value ?: return
        val rawUrl = current.url.trim()
        val extracted = LinkPreviewFetcher.extractFirstUrl(rawUrl)
        if (extracted.isNullOrBlank()) {
            emitMessage("請先輸入有效的 http/https 網址")
            return
        }
        editPreviewJob?.cancel()
        editPreviewJob = viewModelScope.launch {
            _editItemDraft.value = _editItemDraft.value?.copy(isFetchingPreview = true)
            try {
                val preview = LinkPreviewFetcher.fetchPreview(extracted)
                val latest = _editItemDraft.value ?: return@launch
                _editItemDraft.value = latest.copy(
                    url = preview.url,
                    title = preview.title.ifBlank { latest.title },
                    description = preview.description.ifBlank { latest.description },
                    imageUrl = preview.imageUrl.ifBlank { latest.imageUrl },
                    domain = preview.domain,
                    platform = preview.platform,
                    isFetchingPreview = false,
                )
                emitMessage("已更新網址預覽資訊")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _editItemDraft.value = _editItemDraft.value?.copy(isFetchingPreview = false)
                emitMessage("無法抓取網頁預覽，請確認網址或網路狀態")
            }
        }
    }

    fun updateEditDescription(description: String) {
        _editItemDraft.value = _editItemDraft.value?.copy(description = description)
    }

    fun updateEditNote(note: String) {
        _editItemDraft.value = _editItemDraft.value?.copy(note = note)
    }

    fun updateEditOcrText(ocrText: String) {
        _editItemDraft.value = _editItemDraft.value?.copy(ocrText = ocrText)
    }

    fun selectEditCollection(collectionId: String) {
        _editItemDraft.value = _editItemDraft.value?.copy(collectionId = collectionId)
    }

    fun toggleEditTag(tagId: String) {
        val current = _editItemDraft.value ?: return
        val updated = if (tagId in current.selectedTagIds) current.selectedTagIds - tagId else current.selectedTagIds + tagId
        _editItemDraft.value = current.copy(selectedTagIds = updated)
    }

    fun addTagAndSelectInEdit(rawName: String) {
        viewModelScope.launch {
            val tag = repository.createOrGetTag(rawName) ?: return@launch
            val current = _editItemDraft.value ?: return@launch
            _editItemDraft.value = current.copy(selectedTagIds = current.selectedTagIds + tag.id)
        }
    }

    fun addEditImages(paths: List<String>) {
        if (paths.isEmpty()) return
        val current = _editItemDraft.value ?: return
        _editItemDraft.value = current.copy(
            localImagePaths = (current.localImagePaths + paths).distinct(),
        )
    }

    fun removeEditImage(context: Context, path: String) {
        val current = _editItemDraft.value ?: return
        if (path !in current.localImagePaths) return
        _editItemDraft.value = current.copy(
            localImagePaths = current.localImagePaths.filterNot { it == path },
        )
        // Only delete immediately if it wasn't an already-persisted image
        if (path !in current.originalImagePaths) {
            LocalImageStorage.deleteInternalFiles(context, listOf(path))
        }
    }

    fun commitEditItem(context: Context) {
        val draft = _editItemDraft.value ?: return
        val cleanUrl = draft.url.trim()
        val hasContent = cleanUrl.isNotBlank() ||
            draft.title.isNotBlank() ||
            draft.description.isNotBlank() ||
            draft.note.isNotBlank() ||
            draft.localImagePaths.isNotEmpty()
        if (!hasContent) {
            emitMessage("請至少保留標題、網址、文字或照片其中一項")
            return
        }
        viewModelScope.launch {
            _editItemDraft.value = _editItemDraft.value?.copy(isSaving = true)
            try {
                val extractedUrl = LinkPreviewFetcher.extractFirstUrl(cleanUrl).orEmpty().ifBlank { cleanUrl }
                val platform = if (extractedUrl.isNotBlank()) LinkPreviewFetcher.detectPlatform(extractedUrl) else SourcePlatform.NOTE
                val domain = if (extractedUrl.isNotBlank()) LinkPreviewFetcher.extractHost(extractedUrl) else ""
                val addedPhotos = draft.localImagePaths.filterNot { it in draft.originalImagePaths }
                val ocrWasModified = draft.ocrText.trim() != uiState.value.allItems
                    .firstOrNull { it.id == draft.itemId }?.ocrText?.trim().orEmpty()

                val updated = repository.updateItemDetails(
                    context = context,
                    itemId = draft.itemId,
                    url = extractedUrl,
                    title = draft.title,
                    description = draft.description,
                    imageUrl = if (extractedUrl.isBlank()) "" else draft.imageUrl,
                    platform = platform,
                    domain = domain,
                    collectionId = draft.collectionId,
                    note = draft.note,
                    ocrText = draft.ocrText,
                    tagIds = draft.selectedTagIds.toList(),
                    keptAndNewImagePaths = draft.localImagePaths,
                )
                _editItemDraft.value = null
                if (updated) {
                    emitMessage("已儲存修改")
                    if (addedPhotos.isNotEmpty() && !ocrWasModified && draft.ocrText.isBlank()) {
                        runOcrForItem(draft.itemId, draft.localImagePaths, notifyUser = false)
                    }
                } else {
                    emitMessage("找不到這則收藏，可能已被刪除")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emitMessage("儲存修改失敗：${e.localizedMessage ?: "未知錯誤"}")
                _editItemDraft.value = _editItemDraft.value?.copy(isSaving = false)
            }
        }
    }

    fun toggleItemArchived(item: SavedItem) {
        viewModelScope.launch {
            repository.toggleArchived(item.id, item.isArchived)
            emitMessage(if (item.isArchived) "已取消歸檔" else "已歸檔")
        }
    }

    fun moveItemToCollection(itemId: String, collectionId: String) {
        viewModelScope.launch {
            repository.moveToCollection(itemId, collectionId)
        }
    }

    fun toggleItemTag(item: SavedItem, tagId: String) {
        viewModelScope.launch {
            val currentIds = item.tags.map { it.id }.toSet()
            val updated = if (tagId in currentIds) currentIds - tagId else currentIds + tagId
            repository.updateItemTags(item.id, updated.toList())
        }
    }

    fun createTagForItem(item: SavedItem, rawName: String) {
        viewModelScope.launch {
            val tag = repository.createOrGetTag(rawName) ?: return@launch
            val updated = (item.tags.map { it.id } + tag.id).distinct()
            repository.updateItemTags(item.id, updated)
        }
    }

    fun addImagesToItem(itemId: String, paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            repository.addImagesToItem(itemId, paths)
            emitMessage("已附加 ${paths.size} 張照片，正在背景辨識文字")
            val updated = uiState.value.allItems.firstOrNull { it.id == itemId }
            val allPaths = (updated?.localImagePaths.orEmpty() + paths).distinct()
            runOcrForItem(itemId, allPaths, notifyUser = false)
        }
    }

    fun removeImageFromItem(context: Context, itemId: String, path: String) {
        viewModelScope.launch {
            repository.removeImageFromItem(context, itemId, path)
            emitMessage("已移除照片")
        }
    }

    fun runOcrForItem(itemId: String, imagePaths: List<String>, notifyUser: Boolean = true) {
        if (imagePaths.isEmpty()) {
            if (notifyUser) emitMessage("這則收藏沒有附加照片可辨識")
            return
        }
        viewModelScope.launch {
            _ocrInProgressItemIds.value = _ocrInProgressItemIds.value + itemId
            try {
                val result = textRecognizerEngine.recognizeText(imagePaths)
                result.onSuccess { text ->
                    repository.updateOcrText(itemId, text)
                    if (notifyUser) {
                        emitMessage(
                            if (text.isBlank()) "圖片中未偵測到明顯文字" else "文字辨識完成，已加入搜尋索引",
                        )
                    }
                }.onFailure {
                    if (notifyUser) emitMessage("文字辨識暫時失敗，請稍後再試")
                }
            } finally {
                _ocrInProgressItemIds.value = _ocrInProgressItemIds.value - itemId
            }
        }
    }

    // --- Item Reminders ---
    fun openReminderPicker(itemId: String) {
        _reminderTargetItemId.value = itemId
    }

    fun closeReminderPicker() {
        _reminderTargetItemId.value = null
    }

    fun setItemReminder(context: Context, itemId: String, triggerAtMs: Long) {
        viewModelScope.launch {
            repository.updateReminder(itemId, triggerAtMs)
            ReminderScheduler.schedule(context, itemId, triggerAtMs)
            _reminderTargetItemId.value = null
            emitMessage("已設定提醒：${ReminderScheduler.formatBadge(triggerAtMs)}")
        }
    }

    fun clearItemReminder(context: Context, itemId: String) {
        viewModelScope.launch {
            repository.updateReminder(itemId, null)
            ReminderScheduler.cancel(context, itemId)
            _reminderTargetItemId.value = null
            emitMessage("已取消提醒")
        }
    }

    // --- Batch Multi-Select Organization ---
    fun enterSelectionMode(initialItemId: String) {
        _isSelectionMode.value = true
        _selectedItemIds.value = setOf(initialItemId)
    }

    fun toggleItemSelection(itemId: String) {
        val current = _selectedItemIds.value
        val updated = if (itemId in current) current - itemId else current + itemId
        _selectedItemIds.value = updated
        if (updated.isEmpty()) {
            _isSelectionMode.value = false
        }
    }

    fun toggleSelectAllFiltered() {
        val filteredIds = uiState.value.filteredItems.map { it.id }.toSet()
        _selectedItemIds.value = if (_selectedItemIds.value.size == filteredIds.size && filteredIds.isNotEmpty()) {
            emptySet()
        } else {
            filteredIds
        }
    }

    fun exitSelectionMode() {
        _isSelectionMode.value = false
        _selectedItemIds.value = emptySet()
    }

    fun batchMoveToCollection(collectionId: String) {
        val ids = _selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.batchMoveToCollection(ids, collectionId)
            exitSelectionMode()
            emitMessage("已移動 ${ids.size} 則收藏")
        }
    }

    fun batchArchive(isArchived: Boolean = true) {
        val ids = _selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.batchSetArchived(ids, isArchived)
            exitSelectionMode()
            emitMessage("已${if (isArchived) "歸檔" else "取消歸檔"} ${ids.size} 則收藏")
        }
    }

    fun batchAddTags(tagIds: List<String>) {
        val ids = _selectedItemIds.value.toList()
        if (ids.isEmpty() || tagIds.isEmpty()) return
        viewModelScope.launch {
            repository.batchAddTags(ids, tagIds)
            exitSelectionMode()
            emitMessage("已為 ${ids.size} 則收藏加上標籤")
        }
    }

    fun batchRemoveTags(tagIds: List<String>) {
        val ids = _selectedItemIds.value.toList()
        if (ids.isEmpty() || tagIds.isEmpty()) return
        viewModelScope.launch {
            repository.batchRemoveTags(ids, tagIds)
            exitSelectionMode()
            emitMessage("已從 ${ids.size} 則收藏移除標籤")
        }
    }

    fun batchDeleteItems(context: Context) {
        val ids = _selectedItemIds.value.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            ids.forEach { ReminderScheduler.cancel(context, it) }
            if (_selectedDetailItemId.value in ids) _selectedDetailItemId.value = null
            if (_randomPickItemId.value in ids) _randomPickItemId.value = null
            repository.batchDeleteItems(context, ids)
            exitSelectionMode()
            emitMessage("已刪除 ${ids.size} 則收藏")
        }
    }

    // --- Clipboard Quick Detection ---
    fun onClipboardCandidateDetected(rawClipboardText: String?) {
        val url = rawClipboardText?.let { LinkPreviewFetcher.extractFirstUrl(it) } ?: run {
            _detectedClipboardUrl.value = null
            return
        }
        val norm = UrlNormalizer.normalize(url)
        if (norm.isEmpty()) return
        viewModelScope.launch {
            val lastDismissed = sessionPreferences.lastDismissedClipboardUrlFlow.first()
            val lastSaved = sessionPreferences.lastSavedClipboardUrlFlow.first()
            if (norm == lastDismissed || norm == lastSaved) {
                return@launch
            }
            _detectedClipboardUrl.value = url
        }
    }

    fun acceptClipboardUrl() {
        val url = _detectedClipboardUrl.value ?: return
        _detectedClipboardUrl.value = null
        openShareQuickSave(url)
    }

    fun dismissClipboardUrl() {
        val url = _detectedClipboardUrl.value ?: return
        _detectedClipboardUrl.value = null
        val norm = UrlNormalizer.normalize(url)
        if (norm.isNotEmpty()) {
            viewModelScope.launch {
                sessionPreferences.setLastDismissedClipboardUrl(norm)
            }
        }
    }

    fun deleteItem(context: Context, itemId: String) {
        viewModelScope.launch {
            ReminderScheduler.cancel(context, itemId)
            if (_selectedDetailItemId.value == itemId) _selectedDetailItemId.value = null
            if (_randomPickItemId.value == itemId) _randomPickItemId.value = null
            repository.deleteItem(context, itemId)
            emitMessage("已刪除收藏")
        }
    }

    fun createCollection(name: String, emoji: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createCollection(name, emoji, colorHex)
            emitMessage("已建立收藏夾「${name.trim()}」")
        }
    }

    fun updateCollection(collection: SavedCollection) {
        if (collection.name.isBlank()) return
        viewModelScope.launch {
            repository.updateCollection(collection)
            emitMessage("已更新收藏夾")
        }
    }

    fun deleteCollection(collectionId: String) {
        viewModelScope.launch {
            if (activeCollectionDetailId.value == collectionId) {
                activeCollectionDetailId.value = null
            }
            repository.deleteCollection(collectionId)
            if (filterCollectionId.value == collectionId) {
                filterCollectionId.value = null
            }
            emitMessage("已刪除收藏夾（內含收藏已移至未分類）")
        }
    }

    fun createTag(rawName: String) {
        viewModelScope.launch {
            val tag = repository.createOrGetTag(rawName)
            if (tag != null) emitMessage("已新增標籤 #${tag.name}")
        }
    }

    fun renameTag(tagId: String, rawNewName: String) {
        viewModelScope.launch {
            repository.renameTag(tagId, rawNewName)
                .onSuccess { newName -> emitMessage("已將標籤更名為 #$newName") }
                .onFailure { err -> emitMessage(err.message ?: "標籤更名失敗") }
        }
    }

    fun deleteTag(tagId: String) {
        viewModelScope.launch {
            filterTagIds.value = filterTagIds.value - tagId
            repository.deleteTag(tagId)
            emitMessage("已刪除標籤")
        }
    }

    suspend fun buildExportJson(): String = repository.exportJsonSnapshot()

    fun importBackupJson(jsonString: String) {
        viewModelScope.launch {
            val parsed = BackupManager.parseFromJson(jsonString)
            parsed.onSuccess { backup ->
                repository.importParsedBackup(backup)
                emitMessage("匯入完成：${backup.totalCount} 則收藏、${backup.collections.size} 個收藏夾")
            }.onFailure { err ->
                emitMessage("匯入失敗：檔案格式不正確（${err.localizedMessage ?: "JSON 解析錯誤"}）")
            }
        }
    }

    fun backupToCloud() {
        if (isCloudBusy.value) return
        viewModelScope.launch {
            isCloudBusy.value = true
            try {
                val (cols, tags, items) = repository.getLocalEntitiesSnapshot()
                val result = cloudBackupRepository.uploadSnapshot(cols, tags, items)
                result.onSuccess { summary ->
                    sessionPreferences.recordCloudSync(summary.syncedAt, summary.itemCount)
                    emitMessage("雲端備份完成：${summary.itemCount} 則收藏已同步")
                }.onFailure { err ->
                    emitMessage("雲端備份失敗：${err.localizedMessage ?: "請確認網路與登入狀態"}")
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                isCloudBusy.value = false
            }
        }
    }

    fun restoreFromCloud() {
        if (isCloudBusy.value) return
        viewModelScope.launch {
            isCloudBusy.value = true
            try {
                val result = cloudBackupRepository.downloadSnapshot()
                result.onSuccess { backup ->
                    repository.importParsedBackup(backup)
                    sessionPreferences.recordCloudSync(System.currentTimeMillis(), backup.totalCount)
                    emitMessage("已從雲端還原：${backup.totalCount} 則收藏")
                }.onFailure { err ->
                    emitMessage("雲端還原失敗：${err.localizedMessage ?: "請確認網路與登入狀態"}")
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                isCloudBusy.value = false
            }
        }
    }

    fun selectAppIcon(context: Context, option: AppIconOption) {
        if (selectedAppIcon.value == option) {
            emitMessage("目前已使用「${option.titleZh}」圖標")
            return
        }
        viewModelScope.launch {
            val result = AppIconManager.applyIcon(context.applicationContext, option)
            result.onSuccess {
                sessionPreferences.setSelectedIconId(option.id)
                emitMessage("已切換為「${option.titleZh}」— 系統桌面可能需要幾秒更新，不會影響既有登入與資料")
            }.onFailure { err ->
                emitMessage("切換圖標失敗：${err.localizedMessage ?: "系統拒絕更新"}")
            }
        }
    }

    fun updateCustomPalette(palette: CustomPaletteConfig) {
        viewModelScope.launch {
            sessionPreferences.setCustomPalette(palette)
        }
    }

    fun resetCustomPalette() {
        viewModelScope.launch {
            sessionPreferences.setCustomPalette(CustomPaletteConfig.DEFAULT)
            emitMessage("已重設為預設夜空藍配色")
        }
    }

    fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }
}
