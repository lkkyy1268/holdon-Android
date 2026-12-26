package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HoldOnDao {
    // --- Collections ---
    @Query("SELECT * FROM collections ORDER BY createdAt ASC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collections ORDER BY createdAt ASC")
    suspend fun getAllCollectionsOnce(): List<CollectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollection(entity: CollectionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCollections(entities: List<CollectionEntity>)

    @Query("DELETE FROM collections WHERE id = :collectionId")
    suspend fun deleteCollectionById(collectionId: String)

    @Query("UPDATE saved_items SET collectionId = '' WHERE collectionId = :collectionId")
    suspend fun clearCollectionFromItems(collectionId: String)

    // --- Tags ---
    @Query("SELECT * FROM tags ORDER BY createdAt ASC")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY createdAt ASC")
    suspend fun getAllTagsOnce(): List<TagEntity>

    @Query("SELECT * FROM tags WHERE name = :name LIMIT 1")
    suspend fun findTagByName(name: String): TagEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTagIgnore(entity: TagEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTag(entity: TagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTags(entities: List<TagEntity>)

    @Query("UPDATE tags SET name = :newName WHERE id = :tagId")
    suspend fun updateTagName(tagId: String, newName: String)

    @Query("DELETE FROM tags WHERE id = :tagId")
    suspend fun deleteTagById(tagId: String)

    // --- Items & Relations ---
    @Transaction
    @Query("SELECT * FROM saved_items ORDER BY createdAt DESC")
    fun observeItemsWithTags(): Flow<List<SavedItemWithTags>>

    @Transaction
    @Query("SELECT * FROM saved_items ORDER BY createdAt DESC")
    suspend fun getAllItemsWithTagsOnce(): List<SavedItemWithTags>

    @Transaction
    @Query("SELECT * FROM saved_items WHERE id = :itemId LIMIT 1")
    suspend fun getItemWithTagsById(itemId: String): SavedItemWithTags?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: SavedItemEntity)

    @Update
    suspend fun updateItem(item: SavedItemEntity)

    @Query("UPDATE saved_items SET note = :note, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun updateItemNote(itemId: String, note: String, updatedAt: Long)

    @Query("UPDATE saved_items SET isRead = :isRead, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun updateItemRead(itemId: String, isRead: Boolean, updatedAt: Long)

    @Query("UPDATE saved_items SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun updateItemArchived(itemId: String, isArchived: Boolean, updatedAt: Long)

    @Query("UPDATE saved_items SET collectionId = :collectionId, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun updateItemCollection(itemId: String, collectionId: String, updatedAt: Long)

    @Query("UPDATE saved_items SET reminderAt = :reminderAt, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun updateItemReminder(itemId: String, reminderAt: Long?, updatedAt: Long)

    @Query("UPDATE saved_items SET ocrText = :ocrText, updatedAt = :updatedAt WHERE id = :itemId")
    suspend fun updateItemOcrText(itemId: String, ocrText: String, updatedAt: Long)

    @Query("UPDATE saved_items SET normalizedUrl = :normalizedUrl WHERE id = :itemId")
    suspend fun updateItemNormalizedUrl(itemId: String, normalizedUrl: String)

    @Transaction
    @Query("SELECT * FROM saved_items WHERE normalizedUrl = :normalizedUrl AND normalizedUrl != '' ORDER BY createdAt DESC LIMIT 1")
    suspend fun findItemByNormalizedUrl(normalizedUrl: String): SavedItemWithTags?

    @Query("SELECT * FROM saved_items WHERE url != '' AND normalizedUrl = ''")
    suspend fun getItemsMissingNormalizedUrl(): List<SavedItemEntity>

    @Query("DELETE FROM saved_items WHERE id = :itemId")
    suspend fun deleteItemById(itemId: String)

    @Query("UPDATE saved_items SET collectionId = :collectionId, updatedAt = :updatedAt WHERE id IN (:itemIds)")
    suspend fun moveItemsToCollection(itemIds: List<String>, collectionId: String, updatedAt: Long)

    @Query("UPDATE saved_items SET isRead = :isRead, updatedAt = :updatedAt WHERE id IN (:itemIds)")
    suspend fun updateItemsRead(itemIds: List<String>, isRead: Boolean, updatedAt: Long)

    @Query("UPDATE saved_items SET isArchived = :isArchived, updatedAt = :updatedAt WHERE id IN (:itemIds)")
    suspend fun updateItemsArchived(itemIds: List<String>, isArchived: Boolean, updatedAt: Long)

    @Query("SELECT filePath FROM item_images WHERE itemId IN (:itemIds)")
    suspend fun getImagePathsForItems(itemIds: List<String>): List<String>

    @Query("DELETE FROM saved_items WHERE id IN (:itemIds)")
    suspend fun deleteItemsByIds(itemIds: List<String>)

    @Query("DELETE FROM item_tag_cross_ref WHERE itemId IN (:itemIds) AND tagId IN (:tagIds)")
    suspend fun deleteTagRefsForItems(itemIds: List<String>, tagIds: List<String>)

    @Transaction
    suspend fun addTagsToItems(itemIds: List<String>, tagIds: List<String>, updatedAt: Long) {
        if (itemIds.isEmpty() || tagIds.isEmpty()) return
        val refs = buildList {
            for (itemId in itemIds.distinct()) {
                for (tagId in tagIds.distinct()) {
                    add(ItemTagCrossRef(itemId, tagId))
                }
            }
        }
        insertItemTagCrossRefs(refs)
        for (itemId in itemIds.distinct()) {
            val existing = getItemWithTagsById(itemId)?.item ?: continue
            updateItem(existing.copy(updatedAt = updatedAt))
        }
    }

    @Transaction
    suspend fun removeTagsFromItems(itemIds: List<String>, tagIds: List<String>, updatedAt: Long) {
        if (itemIds.isEmpty() || tagIds.isEmpty()) return
        deleteTagRefsForItems(itemIds.distinct(), tagIds.distinct())
        for (itemId in itemIds.distinct()) {
            val existing = getItemWithTagsById(itemId)?.item ?: continue
            updateItem(existing.copy(updatedAt = updatedAt))
        }
    }

    @Query("DELETE FROM item_tag_cross_ref WHERE itemId = :itemId")
    suspend fun clearTagsForItem(itemId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItemTagCrossRefs(refs: List<ItemTagCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItemImages(images: List<ItemImageEntity>)

    @Query("SELECT filePath FROM item_images WHERE itemId = :itemId ORDER BY sortOrder ASC")
    suspend fun getImagePathsForItem(itemId: String): List<String>

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM item_images WHERE itemId = :itemId")
    suspend fun getMaxImageSortOrder(itemId: String): Int

    @Query("DELETE FROM item_images WHERE itemId = :itemId AND filePath = :filePath")
    suspend fun deleteItemImageByPath(itemId: String, filePath: String)

    @Query("DELETE FROM item_images WHERE itemId = :itemId")
    suspend fun clearImagesForItem(itemId: String)

    @Transaction
    suspend fun upsertItemWithTags(
        item: SavedItemEntity,
        tagIds: List<String>,
        imagePaths: List<String> = emptyList(),
    ) {
        upsertItem(item)
        clearTagsForItem(item.id)
        if (tagIds.isNotEmpty()) {
            insertItemTagCrossRefs(tagIds.distinct().map { ItemTagCrossRef(item.id, it) })
        }
        if (imagePaths.isNotEmpty()) {
            clearImagesForItem(item.id)
            val now = System.currentTimeMillis()
            insertItemImages(
                imagePaths.distinct().mapIndexed { index, path ->
                    ItemImageEntity(
                        id = "${item.id}_img_$index",
                        itemId = item.id,
                        filePath = path,
                        sortOrder = index,
                        createdAt = now + index,
                    )
                },
            )
        }
    }

    @Transaction
    suspend fun appendImagesToItem(itemId: String, newPaths: List<String>, updatedAt: Long) {
        if (newPaths.isEmpty()) return
        val startOrder = getMaxImageSortOrder(itemId) + 1
        val now = System.currentTimeMillis()
        insertItemImages(
            newPaths.distinct().mapIndexed { idx, path ->
                ItemImageEntity(
                    id = java.util.UUID.randomUUID().toString(),
                    itemId = itemId,
                    filePath = path,
                    sortOrder = startOrder + idx,
                    createdAt = now + idx,
                )
            },
        )
        val existing = getItemWithTagsById(itemId)?.item ?: return
        updateItem(existing.copy(updatedAt = updatedAt))
    }

    @Transaction
    suspend fun replaceTagsForItem(itemId: String, tagIds: List<String>, updatedAt: Long) {
        clearTagsForItem(itemId)
        if (tagIds.isNotEmpty()) {
            insertItemTagCrossRefs(tagIds.distinct().map { ItemTagCrossRef(itemId, it) })
        }
        val existing = getItemWithTagsById(itemId)?.item ?: return
        updateItem(existing.copy(updatedAt = updatedAt))
    }

    @Transaction
    suspend fun deleteCollectionAndDetachItems(collectionId: String) {
        clearCollectionFromItems(collectionId)
        deleteCollectionById(collectionId)
    }

    @Transaction
    suspend fun importSnapshot(
        collections: List<CollectionEntity>,
        tags: List<TagEntity>,
        itemsWithTags: List<Pair<SavedItemEntity, List<String>>>,
    ) {
        if (collections.isNotEmpty()) {
            upsertCollections(collections)
        }
        if (tags.isNotEmpty()) {
            // Preserve existing tag IDs when names collide to keep unique index safe
            val existingByName = getAllTagsOnce().associateBy { it.name }
            val tagIdRemap = mutableMapOf<String, String>()
            val toInsert = mutableListOf<TagEntity>()
            for (tag in tags) {
                val match = existingByName[tag.name]
                if (match != null) {
                    tagIdRemap[tag.id] = match.id
                } else {
                    toInsert.add(tag)
                }
            }
            if (toInsert.isNotEmpty()) upsertTags(toInsert)

            val allValidTagIds = getAllTagsOnce().map { it.id }.toSet()
            for ((item, rawTagIds) in itemsWithTags) {
                val resolvedTagIds = rawTagIds
                    .map { tagIdRemap[it] ?: it }
                    .filter { it in allValidTagIds }
                    .distinct()
                upsertItemWithTags(item, resolvedTagIds)
            }
        } else {
            val allValidTagIds = getAllTagsOnce().map { it.id }.toSet()
            for ((item, rawTagIds) in itemsWithTags) {
                val resolvedTagIds = rawTagIds.filter { it in allValidTagIds }.distinct()
                upsertItemWithTags(item, resolvedTagIds)
            }
        }
    }

    @Query("SELECT COUNT(*) FROM saved_items")
    suspend fun countItems(): Int

    @Query("SELECT COUNT(*) FROM collections")
    suspend fun countCollections(): Int

    @Query("SELECT COUNT(*) FROM tags")
    suspend fun countTags(): Int
}
