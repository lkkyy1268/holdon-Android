package com.example.data.model

import androidx.compose.runtime.Immutable

enum class SourcePlatform(val displayName: String, val shortLabel: String) {
    INSTAGRAM("Instagram", "IG"),
    THREADS("Threads", "Threads"),
    YOUTUBE("YouTube", "YouTube"),
    WEB("網頁連結", "網頁"),
    NOTE("文字靈感", "靈感");

    companion object {
        fun fromRaw(raw: String): SourcePlatform =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: WEB
    }
}

enum class SortOrder(val label: String) {
    NEWEST("最新存入"),
    OLDEST("最舊存入"),
}

enum class StatusFilter(val label: String) {
    ACTIVE("全部"),
    ARCHIVED("已歸檔"),
}

@Immutable
data class SavedCollection(
    val id: String,
    val name: String,
    val emoji: String,
    val colorHex: String,
    val createdAt: Long,
)

@Immutable
data class SavedTag(
    val id: String,
    val name: String,
    val createdAt: Long,
)

@Immutable
data class SavedItem(
    val id: String,
    val url: String,
    val title: String,
    val description: String,
    val imageUrl: String,
    val platform: SourcePlatform,
    val domain: String,
    val collectionId: String,
    val note: String,
    val isRead: Boolean,
    val isArchived: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
    val tags: List<SavedTag> = emptyList(),
    val localImagePaths: List<String> = emptyList(),
    val reminderAt: Long? = null,
    val ocrText: String = "",
    val normalizedUrl: String = "",
)

@Immutable
data class LinkPreview(
    val url: String,
    val title: String,
    val description: String,
    val imageUrl: String,
    val domain: String,
    val platform: SourcePlatform,
    val extractedNote: String = "",
)

@Immutable
data class AuthSession(
    val uid: String? = null,
    val displayName: String? = null,
    val email: String? = null,
    val photoUrl: String? = null,
    val isGuestMode: Boolean = false,
) {
    val isSignedInGoogle: Boolean get() = !uid.isNullOrBlank()
    val hasEnteredApp: Boolean get() = isSignedInGoogle || isGuestMode
}
