package com.example.data.network

import com.example.data.model.LinkPreview
import com.example.data.model.SourcePlatform
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URI
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

object LinkPreviewFetcher {
    private val urlPattern: Pattern = Pattern.compile(
        "(https?://[\\w\\-._~:/?#\\[\\]@!$&'()*+,;=%]+)",
        Pattern.CASE_INSENSITIVE,
    )

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    fun extractFirstUrl(rawText: String): String? {
        val matcher = urlPattern.matcher(rawText)
        return if (matcher.find()) {
            matcher.group(1)?.trimEnd('.', ',', ';', ')', ']', '！', '。', '，')
        } else {
            null
        }
    }

    fun extractNoteRemainder(rawText: String, url: String?): String {
        if (url.isNullOrBlank()) return ""
        return rawText.replace(url, "").trim().trim('-', '—', '|', '\n', ' ')
    }

    fun detectPlatform(url: String?): SourcePlatform {
        if (url.isNullOrBlank()) return SourcePlatform.NOTE
        val host = extractHost(url).lowercase()
        return when {
            host.contains("instagram.com") || host.contains("instagr.am") -> SourcePlatform.INSTAGRAM
            host.contains("threads.net") || host.contains("threads.com") -> SourcePlatform.THREADS
            host.contains("youtube.com") || host.contains("youtu.be") -> SourcePlatform.YOUTUBE
            else -> SourcePlatform.WEB
        }
    }

    fun extractHost(url: String): String {
        return runCatching {
            URI(url).host?.removePrefix("www.") ?: ""
        }.getOrDefault("")
    }

    private fun extractYouTubeVideoId(url: String): String? {
        val patterns = listOf(
            "youtu\\.be/([a-zA-Z0-9_-]{11})",
            "[?&]v=([a-zA-Z0-9_-]{11})",
            "/shorts/([a-zA-Z0-9_-]{11})",
            "/embed/([a-zA-Z0-9_-]{11})",
            "/live/([a-zA-Z0-9_-]{11})",
        )
        for (p in patterns) {
            val matcher = Pattern.compile(p).matcher(url)
            if (matcher.find()) return matcher.group(1)
        }
        return null
    }

    suspend fun fetchPreview(rawInput: String): LinkPreview = withContext(Dispatchers.IO) {
        val trimmed = rawInput.trim()
        val url = extractFirstUrl(trimmed)
        if (url == null) {
            val firstLine = trimmed.lineSequence().firstOrNull { it.isNotBlank() }?.take(60) ?: "靈感筆記"
            return@withContext LinkPreview(
                url = "",
                title = firstLine,
                description = trimmed.take(500),
                imageUrl = "",
                domain = "",
                platform = SourcePlatform.NOTE,
                extractedNote = "",
            )
        }

        val platform = detectPlatform(url)
        val domain = extractHost(url)
        val remainder = extractNoteRemainder(trimmed, url)
        val ytFallbackThumb = if (platform == SourcePlatform.YOUTUBE) {
            extractYouTubeVideoId(url)?.let { "https://img.youtube.com/vi/$it/hqdefault.jpg" }.orEmpty()
        } else {
            ""
        }

        var ogTitle = ""
        var ogDesc = ""
        var ogImage = ""

        runCatching {
            val request = Request.Builder()
                .url(url)
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
                )
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "zh-TW,zh;q=0.9,en-US;q=0.8,en;q=0.7")
                .build()

            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use
                val body = response.body ?: return@use
                val source = body.source()
                source.request(131_072L) // cap read to ~128KB for head/meta tags
                val html = source.buffer.clone().readString(Charsets.UTF_8)

                ogTitle = extractMetaContent(html, "property", "og:title")
                    .ifBlank { extractMetaContent(html, "name", "twitter:title") }
                    .ifBlank { extractTitleTag(html) }

                ogDesc = extractMetaContent(html, "property", "og:description")
                    .ifBlank { extractMetaContent(html, "name", "twitter:description") }
                    .ifBlank { extractMetaContent(html, "name", "description") }

                ogImage = extractMetaContent(html, "property", "og:image")
                    .ifBlank { extractMetaContent(html, "name", "twitter:image") }
                    .let { resolveAbsoluteUrl(url, it) }
            }
        }

        val fallbackTitle = when {
            ogTitle.isNotBlank() -> ogTitle
            remainder.isNotBlank() -> remainder.take(80)
            domain.isNotBlank() -> "${platform.displayName} · $domain"
            else -> url.take(80)
        }

        LinkPreview(
            url = url,
            title = decodeHtmlEntities(fallbackTitle).take(280),
            description = decodeHtmlEntities(ogDesc).take(1200),
            imageUrl = ogImage.ifBlank { ytFallbackThumb }.take(2000),
            domain = domain.take(180),
            platform = platform,
            extractedNote = remainder,
        )
    }

    private fun extractMetaContent(html: String, attrName: String, attrValue: String): String {
        val p1 = Pattern.compile(
            "<meta[^>]+$attrName\\s*=\\s*[\"']${Pattern.quote(attrValue)}[\"'][^>]+content\\s*=\\s*[\"']([^\"']*)[\"'][^>]*>",
            Pattern.CASE_INSENSITIVE,
        )
        val m1 = p1.matcher(html)
        if (m1.find()) return m1.group(1)?.trim().orEmpty()

        val p2 = Pattern.compile(
            "<meta[^>]+content\\s*=\\s*[\"']([^\"']*)[\"'][^>]+$attrName\\s*=\\s*[\"']${Pattern.quote(attrValue)}[\"'][^>]*>",
            Pattern.CASE_INSENSITIVE,
        )
        val m2 = p2.matcher(html)
        if (m2.find()) return m2.group(1)?.trim().orEmpty()
        return ""
    }

    private fun extractTitleTag(html: String): String {
        val pattern = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE or Pattern.DOTALL)
        val matcher = pattern.matcher(html)
        return if (matcher.find()) {
            matcher.group(1)?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
        } else {
            ""
        }
    }

    private fun resolveAbsoluteUrl(baseUrl: String, candidate: String): String {
        if (candidate.isBlank()) return ""
        val decoded = decodeHtmlEntities(candidate)
        if (decoded.startsWith("http://") || decoded.startsWith("https://")) return decoded
        if (decoded.startsWith("//")) return "https:$decoded"
        return runCatching {
            URI(baseUrl).resolve(decoded).toString()
        }.getOrDefault("")
    }

    private fun decodeHtmlEntities(text: String): String {
        var result = text
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&nbsp;", " ")
        val numericPattern = Pattern.compile("&#(x?[0-9a-fA-F]+);")
        val matcher = numericPattern.matcher(result)
        val buffer = StringBuffer()
        while (matcher.find()) {
            val raw = matcher.group(1) ?: continue
            val codePoint = runCatching {
                if (raw.startsWith("x", ignoreCase = true)) raw.substring(1).toInt(16)
                else raw.toInt(10)
            }.getOrNull()
            val replacement = codePoint?.let { runCatching { String(Character.toChars(it)) }.getOrNull() }
                ?: matcher.group(0)
            matcher.appendReplacement(buffer, java.util.regex.Matcher.quoteReplacement(replacement))
        }
        matcher.appendTail(buffer)
        return buffer.toString().trim()
    }
}
