package com.example.data.cloud

import android.content.Context
import com.example.R
import com.example.data.backup.ParsedBackup
import com.example.data.local.CollectionEntity
import com.example.data.local.SavedItemEntity
import com.example.data.local.SavedItemWithTags
import com.example.data.local.TagEntity
import com.example.data.model.SourcePlatform
import com.example.data.util.UrlNormalizer
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class CloudBackupSummary(
    val itemCount: Int,
    val collectionCount: Int,
    val tagCount: Int,
    val syncedAt: Long = System.currentTimeMillis(),
)

class CloudBackupRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("請先使用 Google 帳號登入後再執行雲端同步。")
        }
        return uid
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        return if (cleaned.isNotEmpty()) cleaned.take(128) else UUID.randomUUID().toString()
    }

    private fun sanitizeColorHex(raw: String): String {
        return if (raw.matches(Regex("^#[0-9a-fA-F]{6}$"))) raw else "#7B9AFF"
    }

    suspend fun uploadSnapshot(
        collections: List<CollectionEntity>,
        tags: List<TagEntity>,
        items: List<SavedItemWithTags>,
    ): Result<CloudBackupSummary> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)

            // 1. Sync collections (preserve createdAt on update)
            val colRef = userDoc.collection("collections")
            currentPath = colRef.path
            val existingColIds = colRef.get().await().documents.map { it.id }.toSet()
            for (c in collections) {
                val docId = sanitizeDocId(c.id)
                val doc = colRef.document(docId)
                currentPath = doc.path
                val safeName = c.name.trim().ifEmpty { "未命名收藏夾" }.take(60)
                val safeEmoji = c.emoji.take(16)
                val safeColor = sanitizeColorHex(c.colorHex)
                if (docId in existingColIds) {
                    doc.update(
                        mapOf(
                            "name" to safeName,
                            "emoji" to safeEmoji,
                            "colorHex" to safeColor,
                            "clientCreatedAt" to c.createdAt,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                } else {
                    doc.set(
                        mapOf(
                            "userId" to uid,
                            "name" to safeName,
                            "emoji" to safeEmoji,
                            "colorHex" to safeColor,
                            "clientCreatedAt" to c.createdAt,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }

            // 2. Sync tags
            val tagRef = userDoc.collection("tags")
            currentPath = tagRef.path
            val existingTagIds = tagRef.get().await().documents.map { it.id }.toSet()
            for (t in tags) {
                val docId = sanitizeDocId(t.id)
                val doc = tagRef.document(docId)
                currentPath = doc.path
                val safeName = t.name.trim().removePrefix("#").ifEmpty { "標籤" }.take(40)
                if (docId in existingTagIds) {
                    doc.update(
                        mapOf(
                            "name" to safeName,
                            "clientCreatedAt" to t.createdAt,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                } else {
                    doc.set(
                        mapOf(
                            "userId" to uid,
                            "name" to safeName,
                            "clientCreatedAt" to t.createdAt,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }

            // 3. Sync saved items
            val itemRef = userDoc.collection("items")
            currentPath = itemRef.path
            val existingItemIds = itemRef.get().await().documents.map { it.id }.toSet()
            for (entry in items) {
                val i = entry.item
                val docId = sanitizeDocId(i.id)
                val doc = itemRef.document(docId)
                currentPath = doc.path
                val safePlatform = SourcePlatform.fromRaw(i.platform).name
                val safeTagIds = entry.tags.map { sanitizeDocId(it.id) }.distinct().take(20)
                val mutableFields = mutableMapOf<String, Any>(
                    "url" to i.url.take(2048),
                    "title" to i.title.take(300),
                    "description" to i.description.take(2000),
                    "imageUrl" to i.imageUrl.take(2048),
                    "platform" to safePlatform,
                    "domain" to i.domain.take(200),
                    "collectionId" to (if (i.collectionId.isBlank()) "" else sanitizeDocId(i.collectionId)),
                    "note" to i.note.take(5000),
                    "tagIds" to safeTagIds,
                    "read" to i.isRead,
                    "archived" to i.isArchived,
                    "clientCreatedAt" to i.createdAt,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (docId in existingItemIds) {
                    doc.update(mutableFields).await()
                } else {
                    mutableFields["userId"] = uid
                    mutableFields["createdAt"] = FieldValue.serverTimestamp()
                    doc.set(mutableFields).await()
                }
            }

            Result.success(
                CloudBackupSummary(
                    itemCount = items.size,
                    collectionCount = collections.size,
                    tagCount = tags.size,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    suspend fun downloadSnapshot(): Result<ParsedBackup> {
        var currentPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val now = System.currentTimeMillis()
            val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

            currentPath = "users/$uid/collections"
            val colDocs = userDoc.collection("collections").get().await().documents
            val collections = colDocs.mapNotNull { doc ->
                val data = doc.getData(est) ?: return@mapNotNull null
                val name = (data["name"] as? String)?.trim().orEmpty()
                if (name.isEmpty()) return@mapNotNull null
                CollectionEntity(
                    id = sanitizeDocId(doc.id),
                    name = name.take(60),
                    emoji = (data["emoji"] as? String)?.take(16) ?: "📁",
                    colorHex = sanitizeColorHex((data["colorHex"] as? String) ?: "#7B9AFF"),
                    createdAt = (data["clientCreatedAt"] as? Number)?.toLong() ?: now,
                )
            }

            currentPath = "users/$uid/tags"
            val tagDocs = userDoc.collection("tags").get().await().documents
            val tags = tagDocs.mapNotNull { doc ->
                val data = doc.getData(est) ?: return@mapNotNull null
                val name = (data["name"] as? String)?.trim()?.removePrefix("#").orEmpty()
                if (name.isEmpty()) return@mapNotNull null
                TagEntity(
                    id = sanitizeDocId(doc.id),
                    name = name.take(40),
                    createdAt = (data["clientCreatedAt"] as? Number)?.toLong() ?: now,
                )
            }

            currentPath = "users/$uid/items"
            val itemDocs = userDoc.collection("items").get().await().documents
            val itemsWithTags = itemDocs.mapNotNull { doc ->
                val data = doc.getData(est) ?: return@mapNotNull null
                val platform = SourcePlatform.fromRaw((data["platform"] as? String) ?: "WEB").name
                val rawTagList = (data["tagIds"] as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?.map { sanitizeDocId(it) }
                    ?.take(20)
                    .orEmpty()
                val updatedAtTs = doc.getTimestamp("updatedAt", est)?.toDate()?.time ?: now
                val createdAtMs = (data["clientCreatedAt"] as? Number)?.toLong() ?: now
                val downloadedUrl = ((data["url"] as? String) ?: "").take(2048)
                val item = SavedItemEntity(
                    id = sanitizeDocId(doc.id),
                    url = downloadedUrl,
                    title = ((data["title"] as? String) ?: "未命名收藏").take(300),
                    description = ((data["description"] as? String) ?: "").take(2000),
                    imageUrl = ((data["imageUrl"] as? String) ?: "").take(2048),
                    platform = platform,
                    domain = ((data["domain"] as? String) ?: "").take(200),
                    collectionId = ((data["collectionId"] as? String) ?: "").take(128),
                    note = ((data["note"] as? String) ?: "").take(5000),
                    isRead = (data["read"] as? Boolean) ?: false,
                    isArchived = (data["archived"] as? Boolean) ?: false,
                    createdAt = createdAtMs,
                    updatedAt = updatedAtTs,
                    normalizedUrl = UrlNormalizer.normalize(downloadedUrl),
                )
                item to rawTagList
            }

            Result.success(
                ParsedBackup(
                    collections = collections,
                    tags = tags,
                    itemsWithTags = itemsWithTags,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, currentPath)
            Result.failure(e)
        }
    }
}
