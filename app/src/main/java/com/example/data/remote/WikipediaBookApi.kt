package com.example.data.remote

import com.example.data.model.CatalogBook
import com.example.data.model.sanitizeBookId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Deterministic, zero-AI Turkish Wikipedia open catalog lookup (`tr.wikipedia.org/w/api.php`).
 * Strictly filters results to genuine book/novel/literature pages so non-book articles are never returned.
 */
interface WikipediaBookApi {
    suspend fun searchTurkishBooks(query: String, limit: Int = 6): List<CatalogBook>

    companion object {
        fun create(): WikipediaBookApi = OkHttpWikipediaBookApi()
    }
}

private class OkHttpWikipediaBookApi(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(7, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .build(),
) : WikipediaBookApi {

    override suspend fun searchTurkishBooks(query: String, limit: Int): List<CatalogBook> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()

        // Search Turkish Wikipedia prioritizing literary/book articles
        val url = "https://tr.wikipedia.org/w/api.php".toHttpUrl().newBuilder()
            .addQueryParameter("action", "query")
            .addQueryParameter("format", "json")
            .addQueryParameter("generator", "search")
            .addQueryParameter("gsrsearch", "$clean kitap OR roman")
            .addQueryParameter("gsrlimit", limit.coerceIn(1, 10).toString())
            .addQueryParameter("prop", "extracts|pageimages|categories")
            .addQueryParameter("exintro", "1")
            .addQueryParameter("explaintext", "1")
            .addQueryParameter("exsentences", "4")
            .addQueryParameter("piprop", "thumbnail")
            .addQueryParameter("pithumbsize", "500")
            .addQueryParameter("cllimit", "25")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "NytheronLibrary/1.0 (Android; Turkish Book Tracker)")
            .get()
            .build()

        val rawJson = runCatching {
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                resp.body?.string()
            }
        }.getOrNull() ?: return@withContext emptyList()

        parseWikipediaBooksJson(rawJson)
    }

    companion object {
        private val TR_LOCALE = Locale.forLanguageTag("tr-TR")
        private val YEAR_REGEX = Regex("\\b(18\\d{2}|19\\d{2}|20[0-2]\\d)\\b")
        private val AUTHOR_SENTENCE_REGEX = Regex(
            pattern = "([A-ZÇĞİÖŞÜ][a-zçğıöşü]+(?:\\s+[A-ZÇĞİÖŞÜ][a-zçğıöşü\\.]+){1,3})(?:'(?:ın|in|un|ün|nın|nin|nun|nün)|\\s+tarafından)",
        )
        private val BOOK_CATEGORY_CUES = listOf(
            "roman", "kitap", "öykü", "şiir", "deneme", "edebiyat", "eserler", "biyografi", "çocuk kitap",
        )
        private val BOOK_EXTRACT_CUES = listOf(
            "romanıdır", "romanı", "kitabıdır", "kitabı", "öykü kitabı", "şiir kitabı", "eseridir",
            "yayımlanan", "yayımlanmış", "kaleme aldığı", "yazdığı",
        )

        internal fun parseWikipediaBooksJson(rawJson: String): List<CatalogBook> {
            val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return emptyList()
            val pages = root.optJSONObject("query")?.optJSONObject("pages") ?: return emptyList()

            val results = mutableListOf<CatalogBook>()
            val keys = pages.keys()
            while (keys.hasNext()) {
                val pageObj = pages.optJSONObject(keys.next()) ?: continue
                val pageId = pageObj.optLong("pageid", 0L)
                val rawTitle = pageObj.optString("title").trim()
                val extract = pageObj.optString("extract").trim()
                if (pageId <= 0L || rawTitle.isBlank() || extract.length < 30) continue

                val categories = buildList {
                    val catsArr = pageObj.optJSONArray("categories")
                    if (catsArr != null) {
                        for (i in 0 until catsArr.length()) {
                            catsArr.optJSONObject(i)?.optString("title")?.lowercase(TR_LOCALE)?.let { add(it) }
                        }
                    }
                }

                val isBookByCategory = categories.any { cat ->
                    BOOK_CATEGORY_CUES.any { cue -> cat.contains(cue) }
                } && !categories.any { cat ->
                    cat.contains("doğumlular") || cat.contains("ölenler") || cat.contains("yaşayan insanlar")
                }

                val lowerExtract = extract.lowercase(TR_LOCALE)
                val isBookByExtract = BOOK_EXTRACT_CUES.any { cue -> lowerExtract.contains(cue) } &&
                    !lowerExtract.contains("türk yazar") &&
                    !lowerExtract.contains("türk romancı") &&
                    !lowerExtract.contains("film")

                if (!isBookByCategory && !isBookByExtract) continue

                val cleanTitle = rawTitle
                    .replace(Regex("\\s*\\((roman|kitap|öykü|eser)\\)\\s*$", RegexOption.IGNORE_CASE), "")
                    .trim()
                if (cleanTitle.isBlank()) continue

                val inferredAuthor = AUTHOR_SENTENCE_REGEX.find(extract)?.groupValues?.get(1)?.trim()
                    ?: "Bilinmeyen Yazar"
                val year = YEAR_REGEX.find(extract)?.groupValues?.get(1)?.toIntOrNull()
                val thumbUrl = pageObj.optJSONObject("thumbnail")
                    ?.optString("source")
                    ?.trim()
                    ?.takeIf { it.startsWith("https://") && !it.lowercase().endsWith(".svg") }

                val wpId = sanitizeBookId("wp_$pageId")
                results.add(
                    CatalogBook(
                        bookId = wpId,
                        workKey = "wp:$wpId",
                        title = cleanTitle.take(250),
                        author = inferredAuthor.take(200),
                        coverUrl = thumbUrl,
                        thumbnailUrl = thumbUrl,
                        publishYear = year,
                        pageCount = null,
                        subjects = listOf("Türkçe Katalog"),
                        description = extract.take(1200),
                        isbn = null,
                        sourceLabel = "Vikipedi TR",
                    )
                )
            }
            return results
        }
    }
}
