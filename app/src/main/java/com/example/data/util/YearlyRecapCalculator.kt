package com.example.data.util

import com.example.data.model.SavedItem
import com.example.data.model.SourcePlatform
import java.util.Calendar
import kotlin.math.roundToInt

data class RecapRankEntry(
    val label: String,
    val count: Int,
    val fraction: Float,
)

data class YearlyRecapStats(
    val year: Int,
    val totalCount: Int,
    val photoCount: Int,
    val textOrLinkCount: Int,
    val topSources: List<RecapRankEntry>,
    val topTags: List<RecapRankEntry>,
    val organizedCount: Int,
    val uncategorizedCount: Int,
    val archivedCount: Int,
    val organizedRatePercent: Int,
    val usedCollectionCount: Int,
    val personaEmoji: String,
    val personaTitle: String,
    val personaSubtitle: String,
) {
    fun buildShareText(): String = buildString {
        append("✨ 我的 $year「先放這 HoldOn」年度回顧\n")
        append("今年總共先放了 $totalCount 則靈感")
        if (photoCount > 0) {
            append("（含 $photoCount 則照片收藏）")
        }
        append("\n")
        if (topSources.isNotEmpty()) {
            append("🏆 最常來源：")
            append(topSources.joinToString(" · ") { "${it.label} ${it.count}則" })
            append("\n")
        }
        if (topTags.isNotEmpty()) {
            append("🏷️ 最常用標籤：")
            append(topTags.joinToString(" ") { "#${it.label}" })
            append("\n")
        }
        append("🗂️ 已整理歸檔：$organizedCount 則（整理率 $organizedRatePercent%）\n")
        append("🎖️ 年度稱號：$personaEmoji $personaTitle")
    }
}

object YearlyRecapCalculator {
    fun compute(
        allItems: List<SavedItem>,
        targetYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    ): YearlyRecapStats {
        val cal = Calendar.getInstance()
        val yearItems = allItems.filter { item ->
            cal.timeInMillis = item.createdAt
            cal.get(Calendar.YEAR) == targetYear
        }
        val total = yearItems.size
        if (total == 0) {
            return YearlyRecapStats(
                year = targetYear,
                totalCount = 0,
                photoCount = 0,
                textOrLinkCount = 0,
                topSources = emptyList(),
                topTags = emptyList(),
                organizedCount = 0,
                uncategorizedCount = 0,
                archivedCount = 0,
                organizedRatePercent = 0,
                usedCollectionCount = 0,
                personaEmoji = "🌱",
                personaTitle = "初芽收藏家",
                personaSubtitle = "今年才剛開始，快先放進你的第一則靈感吧！",
            )
        }

        val photoItems = yearItems.count { it.localImagePaths.isNotEmpty() }
        val textOrLink = (total - photoItems).coerceAtLeast(0)

        // Classify sources accurately, separating pure album photos from text notes
        val sourceCounts = mutableMapOf<String, Int>()
        for (item in yearItems) {
            val label = when {
                item.platform == SourcePlatform.THREADS -> "Threads"
                item.platform == SourcePlatform.INSTAGRAM -> "Instagram"
                item.platform == SourcePlatform.YOUTUBE -> "YouTube"
                item.platform == SourcePlatform.WEB -> "一般網頁"
                item.localImagePaths.isNotEmpty() -> "相簿照片"
                else -> "手動筆記"
            }
            sourceCounts[label] = (sourceCounts[label] ?: 0) + 1
        }
        val topSources = sourceCounts.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { (label, count) ->
                RecapRankEntry(
                    label = label,
                    count = count,
                    fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f),
                )
            }

        val tagCounts = mutableMapOf<String, Int>()
        for (item in yearItems) {
            for (tag in item.tags) {
                tagCounts[tag.name] = (tagCounts[tag.name] ?: 0) + 1
            }
        }
        val topTagMax = tagCounts.values.maxOrNull()?.coerceAtLeast(1) ?: 1
        val topTags = tagCounts.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { (name, count) ->
                RecapRankEntry(
                    label = name,
                    count = count,
                    fraction = (count.toFloat() / topTagMax.toFloat()).coerceIn(0f, 1f),
                )
            }

        val archivedCount = yearItems.count { it.isArchived }
        val organizedCount = yearItems.count { it.collectionId.isNotBlank() || it.isArchived }
        val uncategorizedCount = (total - organizedCount).coerceAtLeast(0)
        val organizedPercent = ((organizedCount * 100f) / total.toFloat()).roundToInt().coerceIn(0, 100)
        val distinctCollections = yearItems.map { it.collectionId }.filter { it.isNotBlank() }.toSet().size

        val (emoji, title, subtitle) = when {
            organizedPercent >= 75 && organizedCount >= 5 -> Triple(
                "🗂️",
                "整理收納大師",
                "你不只是先放著，更把絕大多數靈感都歸檔分類完畢，太有條理了！",
            )
            photoItems.toFloat() / total.toFloat() >= 0.45f -> Triple(
                "📸",
                "影像記錄家",
                "用截圖與照片留住生活片刻，你的視覺靈感庫超豐富。",
            )
            distinctCollections >= 3 && tagCounts.size >= 4 -> Triple(
                "🗂️",
                "主題收藏大師",
                "收藏夾與標籤整理得井井有條，想找什麼都能一秒命中。",
            )
            total >= 20 -> Triple(
                "⚡",
                "靈感捕手",
                "任何好文章、音樂與點子都逃不過你的雷達，繼續保持好奇心！",
            )
            else -> Triple(
                "✨",
                "品味拾光者",
                "精選每一個值得再看一眼的瞬間，重質不重量的生活收藏家。",
            )
        }

        return YearlyRecapStats(
            year = targetYear,
            totalCount = total,
            photoCount = photoItems,
            textOrLinkCount = textOrLink,
            topSources = topSources,
            topTags = topTags,
            organizedCount = organizedCount,
            uncategorizedCount = uncategorizedCount,
            archivedCount = archivedCount,
            organizedRatePercent = organizedPercent,
            usedCollectionCount = distinctCollections,
            personaEmoji = emoji,
            personaTitle = title,
            personaSubtitle = subtitle,
        )
    }
}
