package com.example.data

import android.content.Context
import com.example.data.backup.BackupManager
import com.example.data.backup.ParsedBackup
import com.example.data.local.CollectionEntity
import com.example.data.local.HoldOnDao
import com.example.data.local.LocalImageStorage
import com.example.data.local.SavedItemEntity
import com.example.data.local.SavedItemWithTags
import com.example.data.local.TagEntity
import com.example.data.model.SavedCollection
import com.example.data.model.SavedItem
import com.example.data.model.SavedTag
import com.example.data.model.SourcePlatform
import com.example.data.util.UrlNormalizer
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class HoldOnRepository(private val dao: HoldOnDao) {
    val collections: Flow<List<SavedCollection>> = dao.observeCollections().map { list ->
        list.map { it.toDomain() }
    }

    val tags: Flow<List<SavedTag>> = dao.observeTags().map { list ->
        list.map { it.toDomain() }
    }

    val items: Flow<List<SavedItem>> = dao.observeItemsWithTags().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun ensureDefaultSeeds() {
        val now = System.currentTimeMillis()
        if (dao.countTags() == 0) {
            val defaultTags = listOf("想聽的歌", "想買", "好笑", "待看")
            dao.upsertTags(
                defaultTags.mapIndexed { idx, name ->
                    TagEntity(
                        id = "tag_default_$idx",
                        name = name,
                        createdAt = now + idx,
                    )
                },
            )
        }
        if (dao.countCollections() == 0) {
            val defaults = listOf(
                Triple("必聽歌單", "🎧", "#7B9AFF"),
                Triple("口袋名單", "✨", "#F5B942"),
                Triple("靈感庫", "💡", "#4ADE80"),
            )
            dao.upsertCollections(
                defaults.mapIndexed { idx, (name, emoji, color) ->
                    CollectionEntity(
                        id = "col_default_$idx",
                        name = name,
                        emoji = emoji,
                        colorHex = color,
                        createdAt = now + idx,
                    )
                },
            )
        }
    }

    suspend fun saveNewItem(
        url: String,
        title: String,
        description: String,
        imageUrl: String,
        platform: SourcePlatform,
        domain: String,
        collectionId: String,
        note: String,
        tagIds: List<String>,
        localImagePaths: List<String> = emptyList(),
        reminderAt: Long? = null,
    ): String {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val fallbackTitle = when {
            title.trim().isNotEmpty() -> title.trim()
            url.isNotBlank() -> url.trim()
            localImagePaths.isNotEmpty() -> if (localImagePaths.size == 1) "圖片收藏" else "圖片收藏（${localImagePaths.size} 張）"
            else -> "靈感筆記"
        }
        val normalized = UrlNormalizer.normalize(url)
        val entity = SavedItemEntity(
            id = id,
            url = url.trim().take(2048),
            title = fallbackTitle.take(300),
            description = description.trim().take(2000),
            imageUrl = imageUrl.trim().take(2048),
            platform = platform.name,
            domain = domain.trim().take(200),
            collectionId = collectionId.trim(),
            note = note.trim().take(5000),
            isRead = false,
            isArchived = false,
            createdAt = now,
            updatedAt = now,
            reminderAt = reminderAt,
            ocrText = "",
            normalizedUrl = normalized.take(2048),
        )
        dao.upsertItemWithTags(entity, tagIds, localImagePaths)
        return id
    }

    suspend fun backfillNormalizedUrls() {
        val missing = dao.getItemsMissingNormalizedUrl()
        for (item in missing) {
            val normalized = UrlNormalizer.normalize(item.url)
            if (normalized.isNotEmpty()) {
                dao.updateItemNormalizedUrl(item.id, normalized.take(2048))
            }
        }
    }

    suspend fun findDuplicateByUrl(rawUrl: String): SavedItem? {
        val normalized = UrlNormalizer.normalize(rawUrl)
        if (normalized.isEmpty()) return null
        return dao.findItemByNormalizedUrl(normalized)?.toDomain()
    }

    suspend fun updateNote(itemId: String, note: String) {
        dao.updateItemNote(itemId, note.take(5000), System.currentTimeMillis())
    }

    suspend fun toggleRead(itemId: String, currentlyRead: Boolean) {
        dao.updateItemRead(itemId, !currentlyRead, System.currentTimeMillis())
    }

    suspend fun toggleArchived(itemId: String, currentlyArchived: Boolean) {
        dao.updateItemArchived(itemId, !currentlyArchived, System.currentTimeMillis())
    }

    suspend fun moveToCollection(itemId: String, collectionId: String) {
        dao.updateItemCollection(itemId, collectionId, System.currentTimeMillis())
    }

    suspend fun updateItemTags(itemId: String, tagIds: List<String>) {
        dao.replaceTagsForItem(itemId, tagIds, System.currentTimeMillis())
    }

    suspend fun addImagesToItem(itemId: String, newPaths: List<String>) {
        dao.appendImagesToItem(itemId, newPaths, System.currentTimeMillis())
    }

    suspend fun removeImageFromItem(context: Context, itemId: String, filePath: String) {
        dao.deleteItemImageByPath(itemId, filePath)
        LocalImageStorage.deleteInternalFiles(context, listOf(filePath))
    }

    suspend fun updateReminder(itemId: String, reminderAt: Long?) {
        dao.updateItemReminder(itemId, reminderAt, System.currentTimeMillis())
    }

    suspend fun updateOcrText(itemId: String, ocrText: String) {
        dao.updateItemOcrText(itemId, ocrText.trim().take(8000), System.currentTimeMillis())
    }

    suspend fun updateItemDetails(
        context: Context,
        itemId: String,
        url: String,
        title: String,
        description: String,
        imageUrl: String,
        platform: SourcePlatform,
        domain: String,
        collectionId: String,
        note: String,
        ocrText: String,
        tagIds: List<String>,
        keptAndNewImagePaths: List<String>,
    ): Boolean {
        val existingWithTags = dao.getItemWithTagsById(itemId) ?: return false
        val existing = existingWithTags.item
        val existingPaths = dao.getImagePathsForItem(itemId)
        val finalPaths = keptAndNewImagePaths.distinct()
        val removedPaths = existingPaths.filterNot { it in finalPaths }
        val cleanUrl = url.trim().take(2048)
        val normalized = UrlNormalizer.normalize(cleanUrl).take(2048)
        val now = System.currentTimeMillis()
        val fallbackTitle = when {
            title.trim().isNotEmpty() -> title.trim()
            cleanUrl.isNotEmpty() -> domain.ifBlank { cleanUrl.take(60) }
            finalPaths.isNotEmpty() -> if (finalPaths.size == 1) "圖片收藏" else "圖片收藏（${finalPaths.size} 張）"
            else -> "靈感筆記"
        }

        val updatedEntity = existing.copy(
            url = cleanUrl,
            title = fallbackTitle.take(300),
            description = description.trim().take(2000),
            imageUrl = imageUrl.trim().take(2048),
            platform = if (cleanUrl.isBlank()) SourcePlatform.NOTE.name else platform.name,
            domain = if (cleanUrl.isBlank()) "" else domain.trim().take(200),
            collectionId = collectionId.trim(),
            note = note.trim().take(5000),
            ocrText = ocrText.trim().take(8000),
            normalizedUrl = normalized,
            updatedAt = now,
        )

        dao.updateItem(updatedEntity)
        dao.replaceTagsForItem(itemId, tagIds.distinct(), now)
        if (finalPaths != existingPaths) {
            dao.clearImagesForItem(itemId)
            if (finalPaths.isNotEmpty()) {
                dao.appendImagesToItem(itemId, finalPaths, now)
            }
        }
        if (removedPaths.isNotEmpty()) {
            LocalImageStorage.deleteInternalFiles(context, removedPaths)
        }
        return true
    }

    suspend fun deleteItem(context: Context, itemId: String) {
        val attachedPaths = dao.getImagePathsForItem(itemId)
        dao.deleteItemById(itemId)
        LocalImageStorage.deleteInternalFiles(context, attachedPaths)
    }

    suspend fun batchMoveToCollection(itemIds: List<String>, collectionId: String) {
        if (itemIds.isEmpty()) return
        dao.moveItemsToCollection(itemIds, collectionId, System.currentTimeMillis())
    }

    suspend fun batchSetRead(itemIds: List<String>, isRead: Boolean) {
        if (itemIds.isEmpty()) return
        dao.updateItemsRead(itemIds, isRead, System.currentTimeMillis())
    }

    suspend fun batchSetArchived(itemIds: List<String>, isArchived: Boolean) {
        if (itemIds.isEmpty()) return
        dao.updateItemsArchived(itemIds, isArchived, System.currentTimeMillis())
    }

    suspend fun batchAddTags(itemIds: List<String>, tagIds: List<String>) {
        if (itemIds.isEmpty() || tagIds.isEmpty()) return
        dao.addTagsToItems(itemIds, tagIds, System.currentTimeMillis())
    }

    suspend fun batchRemoveTags(itemIds: List<String>, tagIds: List<String>) {
        if (itemIds.isEmpty() || tagIds.isEmpty()) return
        dao.removeTagsFromItems(itemIds, tagIds, System.currentTimeMillis())
    }

    suspend fun batchDeleteItems(context: Context, itemIds: List<String>) {
        if (itemIds.isEmpty()) return
        val attachedPaths = dao.getImagePathsForItems(itemIds)
        dao.deleteItemsByIds(itemIds)
        LocalImageStorage.deleteInternalFiles(context, attachedPaths)
    }

    suspend fun createCollection(name: String, emoji: String, colorHex: String): SavedCollection {
        val cleanName = name.trim().take(60)
        val safeEmoji = emoji.trim().ifEmpty { "📁" }.take(16)
        val entity = CollectionEntity(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            emoji = safeEmoji,
            colorHex = if (colorHex.matches(Regex("^#[0-9a-fA-F]{6}$"))) colorHex else "#7B9AFF",
            createdAt = System.currentTimeMillis(),
        )
        dao.upsertCollection(entity)
        return entity.toDomain()
    }

    suspend fun updateCollection(collection: SavedCollection) {
        dao.upsertCollection(
            CollectionEntity(
                id = collection.id,
                name = collection.name.trim().take(60),
                emoji = collection.emoji.trim().ifEmpty { "📁" }.take(16),
                colorHex = if (collection.colorHex.matches(Regex("^#[0-9a-fA-F]{6}$"))) collection.colorHex else "#7B9AFF",
                createdAt = collection.createdAt,
            ),
        )
    }

    suspend fun deleteCollection(collectionId: String) {
        dao.deleteCollectionAndDetachItems(collectionId)
    }

    suspend fun createOrGetTag(rawName: String): SavedTag? {
        val clean = rawName.trim().removePrefix("#").trim().take(40)
        if (clean.isEmpty()) return null
        val existing = dao.findTagByName(clean)
        if (existing != null) return existing.toDomain()
        val entity = TagEntity(
            id = UUID.randomUUID().toString(),
            name = clean,
            createdAt = System.currentTimeMillis(),
        )
        dao.insertTagIgnore(entity)
        return (dao.findTagByName(clean) ?: entity).toDomain()
    }

    suspend fun renameTag(tagId: String, rawNewName: String): Result<String> {
        val clean = rawNewName.trim().removePrefix("#").trim().take(40)
        if (clean.isEmpty()) {
            return Result.failure(IllegalArgumentException("標籤名稱不能為空"))
        }
        val collision = dao.findTagByName(clean)
        if (collision != null && collision.id != tagId) {
            return Result.failure(IllegalStateException("已存在同名標籤 #$clean"))
        }
        dao.updateTagName(tagId, clean)
        return Result.success(clean)
    }

    suspend fun deleteTag(tagId: String) {
        dao.deleteTagById(tagId)
    }

    suspend fun exportJsonSnapshot(): String {
        val cols = dao.getAllCollectionsOnce()
        val tgs = dao.getAllTagsOnce()
        val itms = dao.getAllItemsWithTagsOnce()
        return BackupManager.serializeToJson(cols, tgs, itms)
    }

    suspend fun getLocalEntitiesSnapshot(): Triple<List<CollectionEntity>, List<TagEntity>, List<SavedItemWithTags>> {
        return Triple(
            dao.getAllCollectionsOnce(),
            dao.getAllTagsOnce(),
            dao.getAllItemsWithTagsOnce(),
        )
    }

    suspend fun importParsedBackup(backup: ParsedBackup) {
        dao.importSnapshot(
            collections = backup.collections,
            tags = backup.tags,
            itemsWithTags = backup.itemsWithTags,
        )
    }

    private fun CollectionEntity.toDomain() = SavedCollection(
        id = id,
        name = name,
        emoji = emoji,
        colorHex = colorHex,
        createdAt = createdAt,
    )

    private fun TagEntity.toDomain() = SavedTag(
        id = id,
        name = name,
        createdAt = createdAt,
    )

    private fun SavedItemWithTags.toDomain() = SavedItem(
        id = item.id,
        url = item.url,
        title = item.title,
        description = item.description,
        imageUrl = item.imageUrl,
        platform = SourcePlatform.fromRaw(item.platform),
        domain = item.domain,
        collectionId = item.collectionId,
        note = item.note,
        isRead = item.isRead,
        isArchived = item.isArchived,
        createdAt = item.createdAt,
        updatedAt = item.updatedAt,
        tags = tags.map { it.toDomain() },
        localImagePaths = images.sortedBy { it.sortOrder }.map { it.filePath },
        reminderAt = item.reminderAt,
        ocrText = item.ocrText,
        normalizedUrl = item.normalizedUrl,
    )
}
