package com.example.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.InetAddress
import java.util.concurrent.TimeUnit

data class ExtractedBookMetadata(
    val title: String,
    val author: String? = null,
    val pageCount: Int? = null,
    val publishYear: Int? = null,
    val isbn: String? = null,
    val coverUrl: String? = null,
    val description: String? = null,
    val sourceHost: String? = null,
)

/**
 * Fetches and parses real book metadata (JSON-LD schema.org/Book + OpenGraph meta tags)
 * from public HTTPS bookstore/book links (e.g., Kitapyurdu, D&R, İdefix, BKM Kitap, 1000Kitap,
 * Goodreads, Open Library). Zero AI, strictly deterministic, and SSRF-hardened.
 */
class BookLinkMetadataFetcher(
    private val httpClient: OkHttpClient = defaultClient(),
) {
    suspend fun fetchFromUrl(rawUrl: String): Result<ExtractedBookMetadata> = withContext(Dispatchers.IO) {
        try {
            val normalizedUrl = normalizeInputUrl(rawUrl)
                ?: return@withContext Result.failure(
                    IllegalArgumentException("Geçerli bir güvenli (https://) kitap bağlantısı girin.")
                )

            if (!isSafePublicHttpsUrl(normalizedUrl)) {
                return@withContext Result.failure(
                    SecurityException("Yalnızca herkese açık ve güvenli https:// kitap bağlantıları desteklenir.")
                )
            }

            val html = fetchHtmlFollowingSafeRedirects(normalizedUrl)
                ?: return@withContext Result.failure(
                    IllegalStateException("Sayfa içeriği okunamadı. Site erişimi engellemiş olabilir; bilgileri elle doldurabilirsiniz.")
                )

            val host = normalizedUrl.toHttpUrlOrNull()?.host?.removePrefix("www.")
            val extracted = parseBookHtml(html = html, sourceHost = host)
                ?: return@withContext Result.failure(
                    IllegalStateException("Bu sayfadan kitap başlığı okunamadı. Farklı bir kitap bağlantısı deneyin veya elle ekleyin.")
                )

            Result.success(extracted)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchHtmlFollowingSafeRedirects(startUrl: String): String? {
        var currentUrl = startUrl
        repeat(MAX_REDIRECTS + 1) {
            if (!isSafePublicHttpsUrl(currentUrl)) return null
            val request = Request.Builder()
                .url(currentUrl)
                .header("User-Agent", BROWSER_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "tr-TR,tr;q=0.9,en;q=0.5")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (response.code in 300..399) {
                    val location = response.header("Location")?.trim().orEmpty()
                    if (location.isBlank()) return null
                    val base = currentUrl.toHttpUrlOrNull() ?: return null
                    val resolved = base.resolve(location)?.toString() ?: return null
                    currentUrl = resolved
                    return@repeat
                }
                if (!response.isSuccessful) return null
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.isNotBlank() &&
                    !contentType.contains("text/html") &&
                    !contentType.contains("application/xhtml")
                ) {
                    return null
                }
                val source = response.body?.source() ?: return null
                source.request(MAX_HTML_BYTES)
                val bytes = source.buffer.clone().readByteArray(minOf(source.buffer.size, MAX_HTML_BYTES))
                return bytes.toString(Charsets.UTF_8)
            }
        }
        return null
    }

    companion object {
        private const val MAX_REDIRECTS = 3
        private const val MAX_HTML_BYTES = 256L * 1024L
        private const val BROWSER_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

        private val JSON_LD_REGEX = Regex(
            pattern = "<script[^>]+type=[\"']application/ld\\+json[\"'][^>]*>([\\s\\S]*?)</script>",
            options = setOf(RegexOption.IGNORE_CASE),
        )
        private val META_TAG_REGEX = Regex(
            pattern = "<meta\\b[^>]*>",
            options = setOf(RegexOption.IGNORE_CASE),
        )
        private val TITLE_TAG_REGEX = Regex(
            pattern = "<title[^>]*>([\\s\\S]*?)</title>",
            options = setOf(RegexOption.IGNORE_CASE),
        )
        private val YEAR_REGEX = Regex("\\b(18\\d{2}|19\\d{2}|20[0-2]\\d)\\b")
        private val ISBN_REGEX = Regex("\\b(97[89][0-9\\-]{10,14}|[0-9]{9}[0-9Xx])\\b")

        private fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()

        internal fun normalizeInputUrl(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.length > 1000) return null
            val candidate = when {
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed
                trimmed.startsWith("http://", ignoreCase = true) -> "https://" + trimmed.substring(7)
                trimmed.contains(".") && !trimmed.contains(" ") -> "https://$trimmed"
                else -> return null
            }
            val parsed = candidate.toHttpUrlOrNull() ?: return null
            if (!parsed.isHttps) return null
            return parsed.toString()
        }

        internal fun isSafePublicHttpsUrl(rawUrl: String): Boolean {
            val parsed = rawUrl.toHttpUrlOrNull() ?: return false
            if (!parsed.isHttps) return false
            val host = parsed.host.lowercase()
            if (host.isBlank() || host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
                return false
            }
            if (isDisallowedIpLiteral(host)) return false
            return try {
                val addresses = InetAddress.getAllByName(host)
                addresses.isNotEmpty() && addresses.all { addr ->
                    !addr.isAnyLocalAddress &&
                        !addr.isLoopbackAddress &&
                        !addr.isLinkLocalAddress &&
                        !addr.isSiteLocalAddress &&
                        !addr.isMulticastAddress &&
                        !isDisallowedIpLiteral(addr.hostAddress.orEmpty())
                }
            } catch (_: Exception) {
                false
            }
        }

        internal fun isDisallowedIpLiteral(host: String): Boolean {
            val clean = host.trim().lowercase().removePrefix("[").removeSuffix("]")
            if (clean == "::1" || clean.startsWith("fe80:") || clean.startsWith("fc") || clean.startsWith("fd")) {
                return true
            }
            val ipv4 = Regex("^(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})$").matchEntire(clean)
            if (ipv4 != null) {
                val a = ipv4.groupValues[1].toIntOrNull() ?: return true
                val b = ipv4.groupValues[2].toIntOrNull() ?: return true
                if (a == 0 || a == 10 || a == 127) return true
                if (a == 169 && b == 254) return true
                if (a == 172 && b in 16..31) return true
                if (a == 192 && b == 168) return true
                if (a == 100 && b in 64..127) return true
            }
            return false
        }

        internal fun parseBookHtml(html: String, sourceHost: String? = null): ExtractedBookMetadata? {
            var title: String? = null
            var author: String? = null
            var pageCount: Int? = null
            var publishYear: Int? = null
            var isbn: String? = null
            var coverUrl: String? = null
            var description: String? = null

            // 1. Parse JSON-LD blocks (highest precision on Kitapyurdu, D&R, İdefix, BKM, Goodreads, Amazon)
            for (match in JSON_LD_REGEX.findAll(html)) {
                val rawJson = match.groupValues[1].trim()
                if (rawJson.isBlank()) continue
                val objects = collectJsonLdBookObjects(rawJson)
                for (obj in objects) {
                    if (title.isNullOrBlank()) {
                        title = obj.optString("name").trim().takeIf { it.isNotBlank() }
                    }
                    if (author.isNullOrBlank()) {
                        author = extractAuthorFromJsonLd(obj)
                    }
                    if (isbn.isNullOrBlank()) {
                        isbn = cleanIsbn(obj.optString("isbn").ifBlank { obj.optString("gtin13") })
                    }
                    if (pageCount == null) {
                        val pagesRaw = obj.optString("numberOfPages").filter { it.isDigit() }
                        pageCount = pagesRaw.toIntOrNull()?.takeIf { it in 10..5000 }
                    }
                    if (publishYear == null) {
                        publishYear = extractYear(obj.optString("datePublished").ifBlank { obj.optString("copyrightYear") })
                    }
                    if (coverUrl.isNullOrBlank()) {
                        coverUrl = extractImageFromJsonLd(obj)?.let { sanitizeImageUrl(it) }
                    }
                    if (description.isNullOrBlank()) {
                        description = decodeHtmlEntities(obj.optString("description")).trim()
                            .takeIf { it.length >= 15 }
                            ?.take(1200)
                    }
                }
            }

            // 2. Parse OpenGraph / Meta tags as fallback or supplement
            val metaMap = parseMetaTags(html)
            if (title.isNullOrBlank()) {
                title = metaMap["og:title"]
                    ?: metaMap["twitter:title"]
                    ?: TITLE_TAG_REGEX.find(html)?.groupValues?.get(1)
            }
            if (author.isNullOrBlank()) {
                author = metaMap["book:author"] ?: metaMap["author"]
            }
            if (isbn.isNullOrBlank()) {
                isbn = cleanIsbn(metaMap["book:isbn"] ?: metaMap["isbn"].orEmpty())
            }
            if (publishYear == null) {
                publishYear = extractYear(metaMap["book:release_date"].orEmpty())
            }
            if (coverUrl.isNullOrBlank()) {
                val candidateImg = metaMap["og:image:secure_url"]
                    ?: metaMap["og:image"]
                    ?: metaMap["twitter:image"]
                if (candidateImg != null) {
                    coverUrl = sanitizeImageUrl(candidateImg)
                }
            }
            if (description.isNullOrBlank()) {
                description = (metaMap["og:description"] ?: metaMap["description"])
                    ?.let { decodeHtmlEntities(it).trim() }
                    ?.takeIf { it.length >= 15 }
                    ?.take(1200)
            }

            val cleanedTitleRaw = decodeHtmlEntities(title.orEmpty()).trim()
            if (cleanedTitleRaw.isBlank()) return null

            val (finalTitle, inferredAuthor) = splitTitleAndStoreSuffix(cleanedTitleRaw)
            val resolvedTitle = finalTitle.take(250)
            if (resolvedTitle.isBlank()) return null

            val resolvedAuthor = decodeHtmlEntities(author ?: inferredAuthor.orEmpty())
                .trim()
                .takeIf { it.isNotBlank() }
                ?.take(200)

            // Fallback ISBN scan inside description if still missing
            if (isbn.isNullOrBlank() && !description.isNullOrBlank()) {
                isbn = ISBN_REGEX.find(description)?.value?.let { cleanIsbn(it) }
            }

            return ExtractedBookMetadata(
                title = resolvedTitle,
                author = resolvedAuthor,
                pageCount = pageCount,
                publishYear = publishYear,
                isbn = isbn,
                coverUrl = coverUrl,
                description = description,
                sourceHost = sourceHost,
            )
        }

        private fun collectJsonLdBookObjects(rawJson: String): List<JSONObject> {
            val found = mutableListOf<JSONObject>()
            fun visit(node: Any?) {
                when (node) {
                    is JSONObject -> {
                        val typeVal = node.opt("@type")?.toString().orEmpty().lowercase()
                        if (typeVal.contains("book") || typeVal.contains("product") || typeVal.contains("creativework")) {
                            found.add(node)
                        }
                        if (node.has("@graph")) visit(node.opt("@graph"))
                        if (node.has("mainEntity")) visit(node.opt("mainEntity"))
                        if (node.has("workExample")) visit(node.opt("workExample"))
                    }
                    is JSONArray -> {
                        for (i in 0 until node.length()) visit(node.opt(i))
                    }
                }
            }
            runCatching {
                val trimmed = rawJson.trim()
                if (trimmed.startsWith("[")) visit(JSONArray(trimmed))
                else visit(JSONObject(trimmed))
            }
            return found
        }

        private fun extractAuthorFromJsonLd(obj: JSONObject): String? {
            val raw = obj.opt("author") ?: obj.opt("brand") ?: return null
            return when (raw) {
                is String -> raw.trim().takeIf { it.isNotBlank() }
                is JSONObject -> raw.optString("name").trim().takeIf { it.isNotBlank() }
                is JSONArray -> {
                    val names = (0 until raw.length()).mapNotNull { idx ->
                        when (val item = raw.opt(idx)) {
                            is String -> item.trim().takeIf { it.isNotBlank() }
                            is JSONObject -> item.optString("name").trim().takeIf { it.isNotBlank() }
                            else -> null
                        }
                    }
                    names.joinToString(", ").takeIf { it.isNotBlank() }
                }
                else -> null
            }
        }

        private fun extractImageFromJsonLd(obj: JSONObject): String? {
            val raw = obj.opt("image") ?: return null
            return when (raw) {
                is String -> raw.trim().takeIf { it.isNotBlank() }
                is JSONObject -> raw.optString("url").trim().takeIf { it.isNotBlank() }
                is JSONArray -> {
                    for (i in 0 until raw.length()) {
                        val candidate = when (val item = raw.opt(i)) {
                            is String -> item.trim()
                            is JSONObject -> item.optString("url").trim()
                            else -> ""
                        }
                        if (candidate.startsWith("http", ignoreCase = true)) return candidate
                    }
                    null
                }
                else -> null
            }
        }

        private fun parseMetaTags(html: String): Map<String, String> {
            val result = LinkedHashMap<String, String>()
            for (match in META_TAG_REGEX.findAll(html)) {
                val tag = match.value
                val key = extractHtmlAttr(tag, "property") ?: extractHtmlAttr(tag, "name") ?: continue
                val content = extractHtmlAttr(tag, "content") ?: continue
                val lowerKey = key.lowercase()
                if (!result.containsKey(lowerKey) && content.isNotBlank()) {
                    result[lowerKey] = content.trim()
                }
            }
            return result
        }

        private fun extractHtmlAttr(tag: String, attr: String): String? {
            val regex = Regex(
                pattern = "\\b$attr\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)')",
                options = setOf(RegexOption.IGNORE_CASE),
            )
            val m = regex.find(tag) ?: return null
            return m.groupValues[1].ifEmpty { m.groupValues[2] }.trim().takeIf { it.isNotEmpty() }
        }

        private fun splitTitleAndStoreSuffix(rawTitle: String): Pair<String, String?> {
            var cleaned = rawTitle
                .replace(Regex("\\s*[|\\-–—]\\s*(Kitapyurdu|D&R|DR|İdefix|Idefix|BKM\\s*Kitap|Bkmkitap|1000Kitap|Amazon\\.com\\.tr|Amazon|Goodreads|Hepsiburada|Trendyol|N11|Kidega|Okuoku|Babil|Vikipedi).*$", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+(Fiyatı|Satın Al|Kitap Fiyatı|Yorumları|Özeti).*$", RegexOption.IGNORE_CASE), "")
                .trim()

            // Common Turkish bookstore pattern: "Kitap Adı - Yazar Adı" or "Yazar Adı - Kitap Adı"
            val parts = cleaned.split(Regex("\\s+[\\-–—]\\s+"))
            if (parts.size == 2) {
                val left = parts[0].trim()
                val right = parts[1].trim()
                if (left.length in 2..120 && right.length in 2..80 && !right.contains("yayınevi", ignoreCase = true)) {
                    return left to right
                }
            }
            return cleaned to null
        }

        private fun sanitizeImageUrl(raw: String): String? {
            val clean = raw.trim().replace("http://", "https://")
            if (!clean.startsWith("https://")) return null
            val lower = clean.lowercase()
            if (lower.endsWith(".svg") || lower.contains("favicon") || lower.contains("logo") || lower.contains("sprite")) {
                return null
            }
            return clean.take(500)
        }

        private fun cleanIsbn(raw: String): String? {
            val digits = raw.filter { it.isDigit() || it == 'X' || it == 'x' }.uppercase()
            return digits.takeIf { it.length == 10 || it.length == 13 }
        }

        private fun extractYear(raw: String): Int? =
            YEAR_REGEX.find(raw)?.groupValues?.get(1)?.toIntOrNull()

        private fun decodeHtmlEntities(input: String): String = input
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
