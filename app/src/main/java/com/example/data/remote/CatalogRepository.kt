package com.example.data.remote

import com.example.data.model.CatalogBook
import com.example.data.model.SearchFilters
import com.example.data.model.SearchYearFilter
import com.example.data.model.sanitizeBookId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.util.Locale

data class WorkMetadata(
    val description: String? = null,
    val subjects: List<String> = emptyList(),
)

data class SearchPageResult(
    val books: List<CatalogBook>,
    val totalFound: Int,
    val hasMore: Boolean,
    val sourcesUsed: List<String> = emptyList(),
)

class CatalogRepository(
    private val api: OpenLibraryApi = OpenLibraryApi.create(),
    private val appleBooksApi: AppleBooksApi = AppleBooksApi.create(),
    private val googleBooksApi: GoogleBooksApi = GoogleBooksApi.create(),
) {
    suspend fun searchBooks(
        query: String,
        page: Int = 1,
        limit: Int = 20,
        filters: SearchFilters = SearchFilters(),
        sortOverride: String? = null,
    ): Result<SearchPageResult> = withContext(Dispatchers.IO) {
        try {
            val cleanQuery = query.trim()
            if (cleanQuery.isEmpty()) {
                return@withContext Result.success(SearchPageResult(emptyList(), 0, false))
            }

            val clauses = buildList {
                if (cleanQuery.startsWith("first_publish_year:")) {
                    if (filters.yearRange == SearchYearFilter.ALL) {
                        add(cleanQuery)
                    }
                } else {
                    add("($cleanQuery)")
                }
                add("language:tur")
                filters.yearRange.queryClause?.let { add(it) }
            }
            val effectiveOlQuery = clauses.joinToString(" ")
            val effectiveSort = filters.sort.apiParam ?: sortOverride

            val isPlainUserSearch = !cleanQuery.contains(" OR ") &&
                !cleanQuery.contains("subject:") &&
                !cleanQuery.contains("author:") &&
                !cleanQuery.contains("first_publish_year:")

            coroutineScope {
                // 1. Open Library explicitly Turkish-tagged works & translated editions (world + Turkish authors)
                val olDeferred = async {
                    runCatching {
                        var response = api.searchBooks(
                            query = effectiveOlQuery,
                            page = page,
                            limit = limit,
                            sort = effectiveSort,
                        )
                        if (response.docs.isEmpty() && page == 1) {
                            val spaced = expandDottedInitials(cleanQuery)
                            if (spaced != cleanQuery) {
                                val retryClauses = buildList {
                                    add("($spaced)")
                                    add("language:tur")
                                    filters.yearRange.queryClause?.let { add(it) }
                                }
                                response = api.searchBooks(
                                    query = retryClauses.joinToString(" "),
                                    page = page,
                                    limit = limit,
                                    sort = effectiveSort,
                                )
                            }
                        }
                        Triple(
                            response.docs.mapNotNull { mapDocToTurkishBook(it) },
                            response.numFound,
                            response.docs.size >= limit,
                        )
                    }
                }

                // 2. Open Library untagged books (many modern Turkish authors like Murat Ekşi, Beyza Alkoç
                // have language=null in Open Library, but carry Turkish ISBNs / Turkish publishers)
                val olUntaggedDeferred = if (isPlainUserSearch) {
                    async {
                        runCatching {
                            val untaggedClauses = buildList {
                                add("($cleanQuery)")
                                add("-language:[* TO *]")
                                filters.yearRange.queryClause?.let { add(it) }
                            }
                            var response = api.searchBooks(
                                query = untaggedClauses.joinToString(" "),
                                page = page,
                                limit = limit,
                                sort = effectiveSort,
                            )
                            if (response.docs.isEmpty() && page == 1) {
                                val spaced = expandDottedInitials(cleanQuery)
                                if (spaced != cleanQuery) {
                                    val retryClauses = buildList {
                                        add("($spaced)")
                                        add("-language:[* TO *]")
                                        filters.yearRange.queryClause?.let { add(it) }
                                    }
                                    response = api.searchBooks(
                                        query = retryClauses.joinToString(" "),
                                        page = page,
                                        limit = limit,
                                        sort = effectiveSort,
                                    )
                                }
                            }
                            Triple(
                                response.docs.mapNotNull { mapDocToTurkishBook(it) },
                                response.numFound,
                                response.docs.size >= limit,
                            )
                        }
                    }
                } else null

                // 3. Google Books (Turkish-restricted, best-effort; broadens contemporary Turkish author coverage)
                val googleDeferred = if (isPlainUserSearch) {
                    async {
                        runCatching {
                            val startIndex = ((page - 1) * limit).coerceAtLeast(0)
                            val response = googleBooksApi.searchVolumes(
                                query = cleanQuery,
                                langRestrict = "tr",
                                maxResults = limit.coerceIn(1, 40),
                                startIndex = startIndex,
                            )
                            val mapped = response.items.orEmpty()
                                .mapNotNull { mapGoogleBookIfTurkish(it) }
                                .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
                            Pair(mapped, (response.items?.size ?: 0) >= limit)
                        }
                    }
                } else null

                // 4. Apple Books Turkey storefront (plain user searches only)
                val appleDeferred = if (page == 1 && isPlainUserSearch) {
                    async {
                        runCatching {
                            val response = appleBooksApi.searchBooks(
                                term = cleanQuery,
                                country = "tr",
                                lang = "tr_tr",
                                limit = limit,
                            )
                            response.results
                                .mapNotNull { mapAppleBookIfTurkish(it) }
                                .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
                        }
                    }
                } else null

                val olResult = olDeferred.await()
                val olUntaggedResult = olUntaggedDeferred?.await()
                val googleResult = googleDeferred?.await()
                val appleResult = appleDeferred?.await()

                val olBooks = olResult.getOrNull()?.first.orEmpty()
                val olTotal = olResult.getOrNull()?.second ?: 0
                val olHasMore = olResult.getOrNull()?.third ?: false

                val olUntaggedBooks = olUntaggedResult?.getOrNull()?.first.orEmpty()
                val olUntaggedTotal = olUntaggedResult?.getOrNull()?.second ?: 0
                val olUntaggedHasMore = olUntaggedResult?.getOrNull()?.third ?: false

                val googleBooks = googleResult?.getOrNull()?.first.orEmpty()
                val googleHasMore = googleResult?.getOrNull()?.second ?: false

                val appleBooks = appleResult?.getOrNull().orEmpty()

                val allAttemptedFailed = olResult.isFailure &&
                    (olUntaggedResult == null || olUntaggedResult.isFailure) &&
                    (googleResult == null || googleResult.isFailure) &&
                    (appleResult == null || appleResult.isFailure)

                if (allAttemptedFailed) {
                    val cause = olResult.exceptionOrNull()
                        ?: olUntaggedResult?.exceptionOrNull()
                        ?: googleResult?.exceptionOrNull()
                        ?: appleResult?.exceptionOrNull()
                    if (cause is CancellationException) throw cause
                    return@coroutineScope Result.failure(cause ?: IllegalStateException("Arama başarısız."))
                }

                val sourcesUsed = buildList {
                    if (olBooks.isNotEmpty() || olUntaggedBooks.isNotEmpty()) add("Open Library")
                    if (googleBooks.isNotEmpty()) add("Google Books")
                    if (appleBooks.isNotEmpty()) add("Apple Books")
                }

                val mergedOl = mergeBooks(primary = olBooks, secondary = olUntaggedBooks)
                val mergedWithGoogle = mergeBooks(primary = mergedOl, secondary = googleBooks)
                val merged = mergeBooks(primary = mergedWithGoogle, secondary = appleBooks)

                val totalFound = maxOf(olTotal + olUntaggedTotal, merged.size)
                val hasMore = ((page * limit) < olTotal && olHasMore) ||
                    ((page * limit) < olUntaggedTotal && olUntaggedHasMore) ||
                    googleHasMore

                Result.success(
                    SearchPageResult(
                        books = merged,
                        totalFound = totalFound,
                        hasMore = hasMore,
                        sourcesUsed = sourcesUsed,
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun findBookByIsbn(rawIsbn: String): Result<CatalogBook?> = withContext(Dispatchers.IO) {
        try {
            val cleaned = rawIsbn.filter { it.isDigit() || it == 'X' || it == 'x' }.uppercase()
            if (cleaned.length < 8) {
                return@withContext Result.success(null)
            }
            coroutineScope {
                val olDeferred = async {
                    runCatching {
                        val response = api.searchBooks(query = "isbn:$cleaned", page = 1, limit = 5)
                        response.docs.firstNotNullOfOrNull { doc ->
                            mapDocToTurkishBook(doc, allowFallbackNonTurkish = true)?.copy(isbn = cleaned)
                        }
                    }
                }
                val googleDeferred = async {
                    runCatching {
                        val response = googleBooksApi.searchVolumes(
                            query = "isbn:$cleaned",
                            langRestrict = null,
                            maxResults = 5,
                        )
                        response.items.orEmpty().firstNotNullOfOrNull {
                            mapGoogleBookIfTurkish(it, allowFallbackNonTurkish = true)?.copy(isbn = cleaned)
                        }
                    }
                }
                val appleDeferred = async {
                    runCatching {
                        val response = appleBooksApi.searchBooks(
                            term = cleaned,
                            country = "tr",
                            lang = "tr_tr",
                            limit = 5,
                        )
                        response.results.firstNotNullOfOrNull {
                            mapAppleBookIfTurkish(it, allowWithoutDiacritics = true)?.copy(isbn = cleaned)
                        }
                    }
                }

                val olRes = olDeferred.await()
                val googleRes = googleDeferred.await()
                val appleRes = appleDeferred.await()

                val candidates = listOfNotNull(
                    olRes.getOrNull(),
                    googleRes.getOrNull(),
                    appleRes.getOrNull(),
                )
                val best = candidates.reduceOrNull { acc, next -> mergeSingleBook(acc, next) }

                if (best == null && olRes.isFailure && googleRes.isFailure && appleRes.isFailure) {
                    val cause = olRes.exceptionOrNull()
                        ?: googleRes.exceptionOrNull()
                        ?: appleRes.exceptionOrNull()
                    if (cause is CancellationException) throw cause
                    return@coroutineScope Result.failure(cause ?: IllegalStateException("ISBN araması başarısız."))
                }

                Result.success(best)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mergeBooks(
        primary: List<CatalogBook>,
        secondary: List<CatalogBook>,
    ): List<CatalogBook> {
        val byNormKey = LinkedHashMap<String, CatalogBook>()
        primary.forEach { book ->
            val key = normKey(book)
            val existing = byNormKey[key]
            byNormKey[key] = if (existing == null) book else mergeSingleBook(existing, book)
        }
        secondary.forEach { book ->
            val key = normKey(book)
            val existing = byNormKey[key]
            byNormKey[key] = if (existing == null) book else mergeSingleBook(existing, book)
        }
        return byNormKey.values.distinctBy { it.bookId }
    }

    private fun mergeSingleBook(a: CatalogBook, b: CatalogBook): CatalogBook {
        val preferCoverA = !a.coverUrl.isNullOrBlank()
        val cover = if (preferCoverA) a.coverUrl else b.coverUrl
        val thumb = if (preferCoverA) (a.thumbnailUrl ?: a.coverUrl) else (b.thumbnailUrl ?: b.coverUrl)
        val desc = listOfNotNull(a.description, b.description).maxByOrNull { it.length }
        return a.copy(
            coverUrl = cover,
            thumbnailUrl = thumb,
            publishYear = a.publishYear ?: b.publishYear,
            pageCount = a.pageCount ?: b.pageCount,
            averageRating = a.averageRating ?: b.averageRating,
            ratingsCount = maxOf(a.ratingsCount, b.ratingsCount),
            subjects = (a.subjects + b.subjects).distinct().take(6),
            description = desc,
            isbn = a.isbn ?: b.isbn,
            sourceLabel = "Türkçe Baskı",
        )
    }

    private fun normKey(book: CatalogBook): String {
        val t = normalizeTurkishKey(book.title).take(36)
        val a = normalizeTurkishKey(book.author.substringBefore(",")).take(20)
        return "$t|$a"
    }

    private fun normalizeTurkishKey(text: String): String {
        return text
            .lowercase(TR_LOCALE)
            .replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')
            .replace(Regex("[^a-z0-9]"), "")
    }

    private fun matchesYearFilter(year: Int?, filter: SearchYearFilter): Boolean {
        if (filter == SearchYearFilter.ALL) return true
        if (year == null) return false
        return when (filter) {
            SearchYearFilter.RECENT -> year >= 2020
            SearchYearFilter.MODERN -> year in 2000..2019
            SearchYearFilter.CENTURY -> year in 1950..1999
            SearchYearFilter.CLASSIC -> year in 1000..1949
            SearchYearFilter.ALL -> true
        }
    }

    private fun mapDocToTurkishBook(
        doc: OpenLibraryDoc,
        allowFallbackNonTurkish: Boolean = false,
    ): CatalogBook? {
        val rawKey = doc.key.trim()
        if (rawKey.isEmpty()) return null

        val editionDocs = doc.editions?.docs.orEmpty()
        val workHasNoForeignLang = doc.language.isNullOrEmpty() ||
            doc.language.all { it.equals("tur", ignoreCase = true) || it.equals("und", ignoreCase = true) }
        val workHasTurkishIsbn = doc.isbn?.any { isTurkishIsbn(it) } == true
        val workHasTurkishPublisher = doc.publisher?.any { isTurkishPublisher(it) } == true

        val turkishEditions = editionDocs.filter { ed ->
            val edTitle = ed.title?.trim().orEmpty()
            if (edTitle.isEmpty() || isExcludedEditionTitle(edTitle)) return@filter false

            val edLangs = ed.language.orEmpty()
            val edIsTaggedTurkish = edLangs.any { it.equals("tur", ignoreCase = true) }
            if (edIsTaggedTurkish) return@filter true

            val edHasNoLang = edLangs.isEmpty() || edLangs.all { it.equals("und", ignoreCase = true) }
            if (!edHasNoLang) return@filter false

            val edHasTurkishIsbn = ed.isbn?.any { isTurkishIsbn(it) } == true
            val edHasTurkishPub = ed.publisher?.any { isTurkishPublisher(it) } == true

            // Accept untagged editions that carry explicit Turkish ISBN/publisher,
            // or Turkish diacritics on an untagged work (covers Murat Ekşi, Beyza Alkoç, etc.)
            edHasTurkishIsbn ||
                edHasTurkishPub ||
                (workHasNoForeignLang && (workHasTurkishIsbn || workHasTurkishPublisher || hasTurkishDiacritics(edTitle)))
        }

        // Prefer Turkish edition with a cover image and Turkish ISBN prefix
        val bestTurkishEdition = turkishEditions.maxByOrNull { ed ->
            var score = 0
            if (ed.language?.any { it.equals("tur", ignoreCase = true) } == true) score += 6
            if (ed.coverId != null) score += 10
            if (ed.isbn?.any { isTurkishIsbn(it) } == true) score += 5
            if (ed.publisher?.any { isTurkishPublisher(it) } == true) score += 4
            if (hasTurkishDiacritics(ed.title.orEmpty())) score += 4
            if (ed.numberOfPages != null && ed.numberOfPages > 0) score += 2
            score
        }

        val workIsTurkishOnly = doc.language?.isNotEmpty() == true &&
            doc.language.all { it.equals("tur", ignoreCase = true) }
        val workIsTurkish = doc.language?.any { it.equals("tur", ignoreCase = true) } == true
        val workIsUntaggedTurkish = workHasNoForeignLang &&
            (workHasTurkishIsbn || workHasTurkishPublisher || hasTurkishDiacritics(doc.title.orEmpty()))

        val resolvedTitle = when {
            bestTurkishEdition != null -> bestTurkishEdition.title?.trim().orEmpty()
            editionDocs.isEmpty() &&
                !doc.title.isNullOrBlank() &&
                !isExcludedEditionTitle(doc.title) &&
                (workIsTurkishOnly || (workIsTurkish && hasTurkishDiacritics(doc.title)) || workIsUntaggedTurkish) ->
                doc.title.trim()
            allowFallbackNonTurkish && !doc.title.isNullOrBlank() -> doc.title.trim()
            else -> return null
        }

        if (resolvedTitle.isEmpty()) return null

        val authors = doc.authorName
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.take(3)
            ?.joinToString(", ")
            .orEmpty()
            .ifBlank { "Bilinmeyen Yazar" }

        val coverId = bestTurkishEdition?.coverId ?: doc.coverId
        val preferredIsbn = bestTurkishEdition?.isbn?.firstOrNull { isTurkishIsbn(it) }
            ?: bestTurkishEdition?.isbn?.firstOrNull { it.length in 10..13 }
            ?: doc.isbn?.firstOrNull { isTurkishIsbn(it) }
            ?: doc.isbn?.firstOrNull { it.length in 10..13 }

        val coverLarge = OpenLibraryApi.coverLargeUrl(coverId)
            ?: preferredIsbn?.let { "https://covers.openlibrary.org/b/isbn/$it-L.jpg?default=false" }
        val coverMedium = OpenLibraryApi.coverMediumUrl(coverId)
            ?: preferredIsbn?.let { "https://covers.openlibrary.org/b/isbn/$it-M.jpg?default=false" }

        val publishYear = bestTurkishEdition?.publishYear?.minOrNull()?.takeIf { it in 1000..2100 }
            ?: doc.firstPublishYear?.takeIf { it in 1000..2100 }
        val pageCount = bestTurkishEdition?.numberOfPages?.takeIf { it in 1..20000 }
            ?: doc.numberOfPagesMedian?.takeIf { it in 1..20000 }

        val turkishSubjects = translateAndFilterSubjects(doc.subject.orEmpty())
        val bookId = sanitizeBookId(rawKey)

        return CatalogBook(
            bookId = bookId,
            workKey = rawKey,
            title = resolvedTitle.take(250),
            author = authors.take(200),
            coverUrl = coverLarge,
            thumbnailUrl = coverMedium,
            publishYear = publishYear,
            pageCount = pageCount,
            averageRating = doc.ratingsAverage?.takeIf { it in 0.1..5.0 },
            ratingsCount = doc.ratingsCount ?: 0,
            subjects = turkishSubjects,
            isbn = preferredIsbn,
            sourceLabel = "Türkçe Baskı",
        )
    }

    private fun mapAppleBookIfTurkish(
        item: AppleBookItem,
        allowWithoutDiacritics: Boolean = false,
    ): CatalogBook? {
        val trackId = item.trackId ?: return null
        val title = item.trackName?.trim().orEmpty()
        if (title.isEmpty() || isExcludedEditionTitle(title)) return null

        val descRaw = item.description?.let { cleanDescription(it) }?.takeIf { it.isNotBlank() }
        val looksTurkish = hasTurkishDiacritics(title) ||
            (descRaw != null && hasTurkishDiacritics(descRaw) && !isMostlyEnglishText(descRaw))

        if (!allowWithoutDiacritics && !looksTurkish) {
            return null
        }

        val author = item.artistName?.trim().orEmpty().ifBlank { "Bilinmeyen Yazar" }
        val highRes = AppleBooksApi.highResCoverUrl(item.artworkUrl100 ?: item.artworkUrl60)
        val year = item.releaseDate?.take(4)?.toIntOrNull()?.takeIf { it in 1000..2100 }
        val turkishSubjects = translateAndFilterSubjects(item.genres.orEmpty())

        return CatalogBook(
            bookId = sanitizeBookId("ab_$trackId"),
            workKey = "apple:$trackId",
            title = title.take(250),
            author = author.take(200),
            coverUrl = highRes,
            thumbnailUrl = highRes,
            publishYear = year,
            averageRating = item.averageUserRating?.takeIf { it in 0.1..5.0 },
            ratingsCount = item.userRatingCount ?: 0,
            subjects = turkishSubjects,
            description = descRaw?.takeIf { hasTurkishDiacritics(it) || !isMostlyEnglishText(it) },
            sourceLabel = "Türkçe E-Kitap",
        )
    }

    private fun mapGoogleBookIfTurkish(
        item: GoogleBookItem,
        allowFallbackNonTurkish: Boolean = false,
    ): CatalogBook? {
        val rawId = item.id.trim()
        val info = item.volumeInfo ?: return null
        val title = info.title?.trim().orEmpty()
        if (rawId.isEmpty() || title.isEmpty()) return null
        if (!allowFallbackNonTurkish && isExcludedEditionTitle(title)) return null

        val identifiers = info.industryIdentifiers.orEmpty().mapNotNull { it.identifier?.trim() }
        val preferredIsbn = identifiers.firstOrNull { isTurkishIsbn(it) }
            ?: info.industryIdentifiers.orEmpty()
                .firstOrNull { it.type.equals("ISBN_13", ignoreCase = true) }?.identifier
            ?: identifiers.firstOrNull { it.length in 10..13 }

        val langIsTurkish = info.language?.equals("tr", ignoreCase = true) == true
        val langMissing = info.language.isNullOrBlank()
        val hasTurkishSignal = identifiers.any { isTurkishIsbn(it) } ||
            info.publisher?.let { isTurkishPublisher(it) } == true ||
            hasTurkishDiacritics(title)

        if (!allowFallbackNonTurkish && !(langIsTurkish || (langMissing && hasTurkishSignal))) {
            return null
        }

        val authors = info.authors
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.take(3)
            ?.joinToString(", ")
            .orEmpty()
            .ifBlank { "Bilinmeyen Yazar" }

        val coverUrl = GoogleBooksApi.normalizeCoverUrl(
            info.imageLinks?.thumbnail ?: info.imageLinks?.smallThumbnail
        )
        val thumbUrl = GoogleBooksApi.normalizeCoverUrl(
            info.imageLinks?.smallThumbnail ?: info.imageLinks?.thumbnail
        )
        val publishYear = info.publishedDate?.take(4)?.toIntOrNull()?.takeIf { it in 1000..2100 }
        val descRaw = info.description?.let { cleanDescription(it) }?.takeIf { it.isNotBlank() }
        val turkishDesc = descRaw?.takeIf { hasTurkishDiacritics(it) || !isMostlyEnglishText(it) }
        val turkishSubjects = translateAndFilterSubjects(info.categories.orEmpty())

        return CatalogBook(
            bookId = sanitizeBookId("gb_$rawId"),
            workKey = "google:$rawId",
            title = title.take(250),
            author = authors.take(200),
            coverUrl = coverUrl,
            thumbnailUrl = thumbUrl,
            publishYear = publishYear,
            pageCount = info.pageCount?.takeIf { it in 1..20000 },
            averageRating = info.averageRating?.takeIf { it in 0.1..5.0 },
            ratingsCount = info.ratingsCount ?: 0,
            subjects = turkishSubjects,
            description = turkishDesc,
            isbn = preferredIsbn,
            sourceLabel = "Türkçe Baskı",
        )
    }

    suspend fun fetchWorkMetadata(bookId: String): Result<WorkMetadata> = withContext(Dispatchers.IO) {
        try {
            val cleanId = sanitizeBookId(bookId)
            if (cleanId.startsWith("ab_") || cleanId.startsWith("gb_")) {
                return@withContext Result.success(WorkMetadata())
            }
            val bodyString = api.getWorkDetailsRaw(cleanId).use { it.string() }
            val json = JSONObject(bodyString)

            val rawDescValue: String? = when (val rawDesc = json.opt("description")) {
                is String -> rawDesc.trim().takeIf { it.isNotEmpty() }
                is JSONObject -> rawDesc.optString("value").trim().takeIf { it.isNotEmpty() }
                else -> null
            }
            // Keep only Turkish descriptions (omit English-only blurbs)
            val description = rawDescValue
                ?.let { cleanDescription(it) }
                ?.takeIf { hasTurkishDiacritics(it) || !isMostlyEnglishText(it) }

            val subjectsArray = json.optJSONArray("subjects")
            val rawSubjects = buildList {
                if (subjectsArray != null) {
                    for (i in 0 until minOf(subjectsArray.length(), 14)) {
                        val s = subjectsArray.optString(i).trim()
                        if (s.isNotEmpty() && s.length <= 45) add(s)
                    }
                }
            }

            Result.success(
                WorkMetadata(
                    description = description,
                    subjects = translateAndFilterSubjects(rawSubjects),
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun isTurkishIsbn(isbn: String): Boolean {
        val d = isbn.filter { it.isDigit() }
        return d.startsWith("978975") || d.startsWith("978605") || d.startsWith("978625") ||
            d.startsWith("9789944") || d.startsWith("975") || d.startsWith("605") || d.startsWith("625")
    }

    private fun isTurkishPublisher(publisher: String): Boolean {
        val normalized = publisher
            .lowercase(TR_LOCALE)
            .replace('ı', 'i')
            .replace('ğ', 'g')
            .replace('ü', 'u')
            .replace('ş', 's')
            .replace('ö', 'o')
            .replace('ç', 'c')
        return TURKISH_PUBLISHER_HINTS.any { normalized.contains(it) }
    }

    private fun expandDottedInitials(query: String): String {
        return query.replace(Regex("([A-Za-z])\\.([A-Za-z])"), "$1. $2")
    }

    private fun isExcludedEditionTitle(title: String): Boolean {
        val lower = title.lowercase(TR_LOCALE)
        return lower.contains(". english") ||
            lower.contains("bilingue") ||
            lower.contains("bilingual") ||
            lower.contains("turc – anglais") ||
            lower.contains("turc - anglais") ||
            lower.contains("turkish – english") ||
            lower.contains("turkish - english") ||
            lower.contains("english – turkish") ||
            lower.contains("english - turkish") ||
            lower.contains("to learn turkish") ||
            lower.contains("line-by-line") ||
            lower.contains("turkish edition") ||
            (!hasTurkishDiacritics(title) && isMostlyEnglishText(title))
    }

    private fun hasTurkishDiacritics(text: String): Boolean {
        return text.any { it in TURKISH_CHARS }
    }

    private fun isMostlyEnglishText(text: String): Boolean {
        val lower = " ${text.lowercase(Locale.ROOT)} "
        val englishHints = listOf(" the ", " and ", " with ", " from ", " that ", " this ", " which ", " about ", " into ", " between ")
        return englishHints.count { lower.contains(it) } >= 2
    }

    private fun translateAndFilterSubjects(rawSubjects: List<String>): List<String> {
        val mapped = mutableListOf<String>()
        rawSubjects.forEach { raw ->
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.equals("Books", ignoreCase = true)) return@forEach
            val lower = trimmed.lowercase(Locale.ROOT)
            val translated = SUBJECT_MAP_TR[lower]
            when {
                translated != null -> mapped.add(translated)
                hasTurkishDiacritics(trimmed) && trimmed.length <= 28 -> mapped.add(trimmed)
            }
        }
        return mapped.distinct().take(6)
    }

    private fun cleanDescription(raw: String): String {
        return raw
            .replace(Regex("(?i)<br\\s*/?>"), "\n")
            .replace(Regex("\\[([^\\]]+)\\]\\([^)]+\\)"), "$1")
            .replace(Regex("<[^>]+>"), "")
            .replace("&nbsp;", " ")
            .replace("&#xa0;", " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace(Regex("\\r\\n"), "\n")
            .replace(Regex("\n{3,}"), "\n\n")
            .trim()
    }

    private companion object {
        val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")
        val TURKISH_CHARS = setOf('ç', 'ğ', 'ı', 'İ', 'ö', 'ş', 'ü', 'Ç', 'Ğ', 'Ö', 'Ş', 'Ü')
        val TURKISH_PUBLISHER_HINTS = listOf(
            "yayin", "yayn", "kitap", "kitabevi", "basim", "nesriyat", "kultur", "matbaa",
            "epsilon", "indigo", "ndigo", "yapi kredi", "is bankasi", "iletisim", "letiim",
            "dogan", "doan", "ithaki", "pegasus", "everest", "kronik", "metis", "remzi",
            "destek", "nemesis", "kirmizi kedi", "marti", "ephesus", "koridor", "artemis",
            "yabanci", "eksik parca", "ayrinti", "tudem", "kara karga", "turkiye", "istanbul",
            "ankara", "can yay", "sel yay", "alfa bas", "alfa yay", "parodi", "olympia",
        )
        val SUBJECT_MAP_TR = mapOf(
            "fiction" to "Roman",
            "novel" to "Roman",
            "novels" to "Roman",
            "turkish fiction" to "Türk Edebiyatı",
            "turkish literature" to "Türk Edebiyatı",
            "literature" to "Edebiyat",
            "classics" to "Klasikler",
            "classic literature" to "Klasikler",
            "science fiction" to "Bilim Kurgu",
            "sci-fi" to "Bilim Kurgu",
            "fantasy" to "Fantastik",
            "fantasy fiction" to "Fantastik",
            "mystery" to "Polisiye",
            "detective" to "Polisiye",
            "detective and mystery stories" to "Polisiye",
            "thriller" to "Gerilim",
            "thrillers" to "Gerilim",
            "suspense" to "Gerilim",
            "horror" to "Korku",
            "romance" to "Romantik",
            "history" to "Tarih",
            "world history" to "Dünya Tarihi",
            "historical fiction" to "Tarihi Roman",
            "philosophy" to "Felsefe",
            "psychology" to "Psikoloji",
            "biography" to "Biyografi",
            "autobiography" to "Otobiyografi",
            "self-help" to "Kişisel Gelişim",
            "self-actualization (psychology)" to "Kişisel Gelişim",
            "conduct of life" to "Kişisel Gelişim",
            "success" to "Kişisel Gelişim",
            "personal development" to "Kişisel Gelişim",
            "poetry" to "Şiir",
            "drama" to "Tiyatro",
            "essays" to "Deneme",
            "short stories" to "Öykü",
            "young adult" to "Gençlik",
            "children's literature" to "Çocuk",
            "nonfiction" to "Kurgu Dışı",
            "business" to "İş Dünyası",
            "economics" to "Ekonomi",
            "science" to "Bilim",
            "art" to "Sanat",
            "travel" to "Gezi",
            "politics" to "Siyaset",
            "sociology" to "Sosyoloji",
            "religion" to "Din & İnanç",
            "memoir" to "Anı",
            "humor" to "Mizah",
        )
    }
}
