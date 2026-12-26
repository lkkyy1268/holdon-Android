package com.example.data.util

import java.net.URI
import java.net.URLDecoder
import java.util.Locale

object UrlNormalizer {
    private val trackingParams = setOf(
        "fbclid",
        "gclid",
        "igshid",
        "igsh",
        "si",
        "ref",
        "ref_src",
        "ref_url",
        "spm",
        "feature",
        "share_id",
        "s",
        "t",
        "mc_cid",
        "mc_eid",
        "mkt_tok",
        "_hsenc",
        "_hsmi",
        "yclid",
    )

    fun isHttpUrl(raw: String): Boolean {
        val trimmed = raw.trim().lowercase(Locale.ROOT)
        return trimmed.startsWith("http://") || trimmed.startsWith("https://")
    }

    fun normalize(rawUrl: String?): String {
        val candidate = rawUrl?.trim().orEmpty()
        if (candidate.isEmpty() || !isHttpUrl(candidate)) return ""
        return runCatching {
            val uri = URI(candidate)
            val scheme = (uri.scheme ?: return@runCatching "").lowercase(Locale.ROOT)
            if (scheme != "http" && scheme != "https") return@runCatching ""
            val rawHost = (uri.host ?: return@runCatching "").lowercase(Locale.ROOT)
            val host = rawHost
                .removePrefix("www.")
                .let { if (it == "m.youtube.com") "youtube.com" else it }
                .let { if (it == "mobile.twitter.com") "twitter.com" else it }

            val port = uri.port
            val portPart = when {
                port == -1 -> ""
                scheme == "http" && port == 80 -> ""
                scheme == "https" && port == 443 -> ""
                else -> ":$port"
            }

            // Normalize YouTube youtu.be short links into canonical watch URLs
            if (host == "youtu.be") {
                val videoId = uri.rawPath?.trim('/').orEmpty()
                if (videoId.isNotEmpty() && !videoId.contains('/')) {
                    return@runCatching "https://youtube.com/watch?v=$videoId"
                }
            }

            val path = (uri.rawPath ?: "").let { p ->
                val collapsed = p.replace(Regex("/{2,}"), "/")
                if (collapsed.length > 1) collapsed.trimEnd('/') else collapsed.ifEmpty { "" }
            }

            val filteredQuery = uri.rawQuery
                ?.split('&')
                ?.mapNotNull { pair ->
                    if (pair.isBlank()) return@mapNotNull null
                    val idx = pair.indexOf('=')
                    val rawKey = if (idx >= 0) pair.substring(0, idx) else pair
                    val decodedKey = runCatching {
                        URLDecoder.decode(rawKey, "UTF-8").lowercase(Locale.ROOT)
                    }.getOrDefault(rawKey.lowercase(Locale.ROOT))
                    if (decodedKey.startsWith("utm_") || decodedKey in trackingParams) {
                        null
                    } else {
                        pair
                    }
                }
                ?.sorted()
                ?.joinToString("&")
                .orEmpty()

            buildString {
                append("https://")
                append(host)
                append(portPart)
                append(path)
                if (filteredQuery.isNotEmpty()) {
                    append('?')
                    append(filteredQuery)
                }
            }
        }.getOrElse {
            candidate
                .substringBefore('#')
                .trimEnd('/')
                .lowercase(Locale.ROOT)
        }
    }
}
