package com.example.data.backup

import com.example.data.local.CollectionEntity
import com.example.data.local.SavedItemEntity
import com.example.data.local.SavedItemWithTags
import com.example.data.local.TagEntity
import com.example.data.model.SourcePlatform
import com.example.data.util.UrlNormalizer
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class ParsedBackup(
    val collections: List<CollectionEntity>,
    val tags: List<TagEntity>,
    val itemsWithTags: List<Pair<SavedItemEntity, List<String>>>,
) {
    val totalCount: Int get() = itemsWithTags.size
}

object BackupManager {
    private const val SCHEMA_VERSION = 2

    fun serializeToJson(
        collections: List<CollectionEntity>,
        tags: List<TagEntity>,
        items: List<SavedItemWithTags>,
    ): String {
        val root = JSONObject().apply {
            put("app", "HoldOn")
            put("version", SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())

            val colArray = JSONArray()
            for (c in collections) {
                colArray.put(
                    JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("emoji", c.emoji)
                        put("colorHex", c.colorHex)
                        put("createdAt", c.createdAt)
                    },
                )
            }
            put("collections", colArray)

            val tagArray = JSONArray()
            for (t in tags) {
                tagArray.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                        put("createdAt", t.createdAt)
                    },
                )
            }
            put("tags", tagArray)

            val itemArray = JSONArray()
            for (entry in items) {
                val i = entry.item
                val tagIds = JSONArray()
                entry.tags.forEach { tagIds.put(it.id) }
                itemArray.put(
                    JSONObject().apply {
                        put("id", i.id)
                        put("url", i.url)
                        put("title", i.title)
                        put("description", i.description)
                        put("imageUrl", i.imageUrl)
                        put("platform", i.platform)
                        put("domain", i.domain)
                        put("collectionId", i.collectionId)
                        put("note", i.note)
                        put("isRead", i.isRead)
                        put("isArchived", i.isArchived)
                        put("createdAt", i.createdAt)
                        put("updatedAt", i.updatedAt)
                        if (i.reminderAt != null) put("reminderAt", i.reminderAt)
                        put("ocrText", i.ocrText)
                        put("normalizedUrl", i.normalizedUrl)
                        put("tagIds", tagIds)
                    },
                )
            }
            put("items", itemArray)
        }
        return root.toString(2)
    }

    fun parseFromJson(jsonString: String): Result<ParsedBackup> = runCatching {
        val root = JSONObject(jsonString)
        val now = System.currentTimeMillis()

        val collections = mutableListOf<CollectionEntity>()
        root.optJSONArray("collections")?.let { arr ->
            for (idx in 0 until arr.length()) {
                val obj = arr.optJSONObject(idx) ?: continue
                val name = obj.optString("name").trim()
                if (name.isEmpty()) continue
                val rawColor = obj.optString("colorHex", "#7B9AFF")
                val safeColor = if (rawColor.matches(Regex("^#[0-9a-fA-F]{6}$"))) rawColor else "#7B9AFF"
                collections.add(
                    CollectionEntity(
                        id = sanitizeId(obj.optString("id")),
                        name = name.take(60),
                        emoji = obj.optString("emoji", "📁").take(16),
                        colorHex = safeColor,
                        createdAt = obj.optLong("createdAt", now),
                    ),
                )
            }
        }

        val tags = mutableListOf<TagEntity>()
        root.optJSONArray("tags")?.let { arr ->
            for (idx in 0 until arr.length()) {
                val obj = arr.optJSONObject(idx) ?: continue
                val name = obj.optString("name").trim().removePrefix("#").trim()
                if (name.isEmpty()) continue
                tags.add(
                    TagEntity(
                        id = sanitizeId(obj.optString("id")),
                        name = name.take(40),
                        createdAt = obj.optLong("createdAt", now),
                    ),
                )
            }
        }

        val itemsWithTags = mutableListOf<Pair<SavedItemEntity, List<String>>>()
        root.optJSONArray("items")?.let { arr ->
            for (idx in 0 until arr.length()) {
                val obj = arr.optJSONObject(idx) ?: continue
                val rawPlatform = obj.optString("platform", "WEB")
                val platform = SourcePlatform.fromRaw(rawPlatform).name
                val tagIds = mutableListOf<String>()
                obj.optJSONArray("tagIds")?.let { tArr ->
                    for (tIdx in 0 until tArr.length()) {
                        val tid = tArr.optString(tIdx).trim()
                        if (tid.isNotEmpty() && tagIds.size < 20) tagIds.add(tid)
                    }
                }
                val rawUrl = obj.optString("url").take(2048)
                val reminderAt = if (obj.has("reminderAt") && !obj.isNull("reminderAt")) {
                    obj.optLong("reminderAt", 0L).takeIf { it > 0L }
                } else {
                    null
                }
                val normalized = obj.optString("normalizedUrl").takeIf { it.isNotBlank() }
                    ?: UrlNormalizer.normalize(rawUrl)
                val item = SavedItemEntity(
                    id = sanitizeId(obj.optString("id")),
                    url = rawUrl,
                    title = obj.optString("title", "未命名收藏").take(300),
                    description = obj.optString("description").take(2000),
                    imageUrl = obj.optString("imageUrl").take(2048),
                    platform = platform,
                    domain = obj.optString("domain").take(200),
                    collectionId = obj.optString("collectionId").take(128),
                    note = obj.optString("note").take(5000),
                    isRead = obj.optBoolean("isRead", false),
                    isArchived = obj.optBoolean("isArchived", false),
                    createdAt = obj.optLong("createdAt", now),
                    updatedAt = obj.optLong("updatedAt", now),
                    reminderAt = reminderAt,
                    ocrText = obj.optString("ocrText").take(8000),
                    normalizedUrl = normalized.take(2048),
                )
                itemsWithTags.add(item to tagIds)
            }
        }

        ParsedBackup(
            collections = collections,
            tags = tags,
            itemsWithTags = itemsWithTags,
        )
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "")
        return if (cleaned.isNotEmpty()) cleaned.take(128) else UUID.randomUUID().toString()
    }
}
