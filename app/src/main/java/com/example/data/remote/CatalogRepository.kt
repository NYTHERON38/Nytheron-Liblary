package com.example.data.remote

import com.example.data.model.CatalogBook
import com.example.data.model.SearchFilters
import com.example.data.model.SearchLanguageFilter
import com.example.data.model.SearchYearFilter
import com.example.data.model.TurkishPublisher
import com.example.data.model.TurkishPublisherCatalog
import com.example.data.model.sanitizeBookId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.util.Locale

data class WorkMetadata(
    val description: String? = null,
    val subjects: List<String> = emptyList(),
)

data class CoverCandidate(
    val url: String,
    val label: String,
)

data class SearchPageResult(
    val books: List<CatalogBook>,
    val totalFound: Int,
    val hasMore: Boolean,
    val sourcesUsed: List<String> = emptyList(),
    val usedGlobalFallback: Boolean = false,
)

private data class CachedSearchEntry(
    val timestampMs: Long,
    val result: SearchPageResult,
)

class CatalogRepository(
    private val api: OpenLibraryApi = OpenLibraryApi.create(),
    private val appleBooksApi: AppleBooksApi = AppleBooksApi.create(),
    private val googleBooksApi: GoogleBooksApi = GoogleBooksApi.create(),
    private val wikipediaBookApi: WikipediaBookApi = WikipediaBookApi.create(),
) {
    private val searchCache = LinkedHashMap<String, CachedSearchEntry>(48, 0.75f, true)
    private val coverCache = LinkedHashMap<String, Pair<String, String>>(160, 0.75f, true)
    private val coverLookupSemaphore = Semaphore(permits = 2)

    suspend fun searchBooks(
        query: String,
        page: Int = 1,
        limit: Int = 20,
        filters: SearchFilters = SearchFilters(),
        sortOverride: String? = null,
        googleQueryOverride: String? = null,
    ): Result<SearchPageResult> = withContext(Dispatchers.IO) {
        try {
            val cleanQuery = query.trim()
            if (cleanQuery.isEmpty()) {
                return@withContext Result.success(SearchPageResult(emptyList(), 0, false))
            }

            // Direct ISBN typed into the search bar -> route straight to exact ISBN lookup
            if (page == 1 && isIsbnQuery(cleanQuery)) {
                val isbnLookup = findBookByIsbn(cleanQuery)
                val found = isbnLookup.getOrNull()
                if (found != null) {
                    return@withContext Result.success(
                        SearchPageResult(
                            books = listOf(found),
                            totalFound = 1,
                            hasMore = false,
                            sourcesUsed = listOf("ISBN"),
                        )
                    )
                }
            }

            val cleanGoogleOverride = googleQueryOverride?.trim()?.takeIf { it.isNotEmpty() }
            val cacheKey = "${cleanQuery.lowercase(TR_LOCALE)}|$page|$limit|${filters.language.key}|${filters.yearRange.key}|${filters.sort.key}|$sortOverride|$cleanGoogleOverride"
            val now = System.currentTimeMillis()
            synchronized(searchCache) {
                val cached = searchCache[cacheKey]
                if (cached != null && (now - cached.timestampMs) <= CACHE_TTL_MS) {
                    return@withContext Result.success(cached.result)
                }
            }

            val isPlainUserSearch = !cleanQuery.contains(" OR ") &&
                !cleanQuery.contains("subject:") &&
                !cleanQuery.contains("author:") &&
                !cleanQuery.contains("publisher:") &&
                !cleanQuery.contains("inpublisher:") &&
                !cleanQuery.contains("first_publish_year:")

            // Direct Turkish publisher search (e.g. "Epsilon Yayınevi", "Pegasus", "İş Bankası", "Ephesus")
            if (isPlainUserSearch) {
                val detectedPublisher = TurkishPublisher.detectFromQuery(cleanQuery)
                if (detectedPublisher != null) {
                    return@withContext searchPublisherBooks(
                        publisher = detectedPublisher.first,
                        subQuery = detectedPublisher.second,
                        page = page,
                        limit = limit,
                        filters = filters,
                    )
                }
            }

            val effectiveQuery = if (isPlainUserSearch) sanitizeTurkishSearchQuery(cleanQuery) else cleanQuery
            val includeAllLanguages = filters.language == SearchLanguageFilter.ALL
            val effectiveSort = filters.sort.apiParam ?: sortOverride
            val foldedQuery = foldTurkishToAscii(effectiveQuery)
            val spacedQuery = expandDottedInitials(effectiveQuery)

            val result = if (includeAllLanguages) {
                searchGlobalCatalog(
                    cleanQuery = effectiveQuery,
                    foldedQuery = foldedQuery,
                    spacedQuery = spacedQuery,
                    page = page,
                    limit = limit,
                    filters = filters,
                    effectiveSort = effectiveSort,
                    isPlainUserSearch = isPlainUserSearch,
                    googleQueryOverride = cleanGoogleOverride,
                )
            } else {
                searchTurkishFirstWithFallback(
                    cleanQuery = effectiveQuery,
                    foldedQuery = foldedQuery,
                    spacedQuery = spacedQuery,
                    page = page,
                    limit = limit,
                    filters = filters,
                    effectiveSort = effectiveSort,
                    isPlainUserSearch = isPlainUserSearch,
                    googleQueryOverride = cleanGoogleOverride,
                )
            }

            result.onSuccess { pageResult ->
                if (pageResult.books.isNotEmpty()) {
                    synchronized(searchCache) {
                        searchCache[cacheKey] = CachedSearchEntry(System.currentTimeMillis(), pageResult)
                        while (searchCache.size > MAX_CACHE_ENTRIES) {
                            val oldestKey = searchCache.entries.firstOrNull()?.key ?: break
                            searchCache.remove(oldestKey)
                        }
                    }
                }
            }

            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetches paginated books specifically from a Turkish publisher (Türkiye İş Bankası Kültür Yayınları,
     * Pegasus Yayınları, Epsilon Yayınevi, Ephesus Yayınları) by combining live Google Books (`inpublisher:`),
     * Open Library (`publisher:`), and Apple Books TR queries with the verified curated catalog foundation.
     */
    suspend fun searchPublisherBooks(
        publisher: TurkishPublisher,
        subQuery: String = "",
        page: Int = 1,
        limit: Int = 24,
        filters: SearchFilters = SearchFilters(),
    ): Result<SearchPageResult> = withContext(Dispatchers.IO) {
        try {
            val cleanSub = subQuery.trim()
            val cacheKey = "pub|${publisher.id}|${cleanSub.lowercase(TR_LOCALE)}|$page|$limit|${filters.yearRange.key}|${filters.sort.key}"
            val now = System.currentTimeMillis()
            synchronized(searchCache) {
                val cached = searchCache[cacheKey]
                if (cached != null && (now - cached.timestampMs) <= CACHE_TTL_MS) {
                    return@withContext Result.success(cached.result)
                }
            }

            val curatedMatches = if (page == 1) {
                TurkishPublisherCatalog.searchCurated(cleanSub, publisher)
                    .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
            } else {
                emptyList()
            }

            val (googlePair, olTriple, appleList) = coroutineScope {
                val googleDeferred = async {
                    runCatching {
                        val maxPerCall = limit.coerceIn(1, 30)
                        val primaryPubClause = publisher.googlePublisherQueries.first()
                        val primaryQuery = if (cleanSub.isBlank()) primaryPubClause else "$cleanSub $primaryPubClause"
                        val startIndex = ((page - 1) * maxPerCall).coerceAtLeast(0)
                        var response = googleBooksApi.searchVolumes(
                            query = primaryQuery,
                            langRestrict = "tr",
                            maxResults = maxPerCall,
                            startIndex = startIndex,
                        )
                        // If primary spelling returned empty, automatically try alternate spelling
                        if (response.items.isNullOrEmpty() && publisher.googlePublisherQueries.size > 1) {
                            val altClause = publisher.googlePublisherQueries[1]
                            val altQuery = if (cleanSub.isBlank()) altClause else "$cleanSub $altClause"
                            response = googleBooksApi.searchVolumes(
                                query = altQuery,
                                langRestrict = "tr",
                                maxResults = maxPerCall,
                                startIndex = startIndex,
                            )
                        }
                        val items = response.items.orEmpty()
                        val mapped = items.mapNotNull { item ->
                            val rawPub = item.volumeInfo?.publisher
                            val book = mapGoogleBookIfTurkish(item, allowFallbackNonTurkish = false) ?: return@mapNotNull null
                            if (!matchesYearFilter(book.publishYear, filters.yearRange)) return@mapNotNull null
                            // Ensure publisher tag stays clean & consistent
                            val normalizedPub = if (rawPub.isNullOrBlank() || publisher.matchesPublisherName(rawPub)) {
                                publisher.displayName
                            } else {
                                rawPub.trim()
                            }
                            book.copy(
                                publisher = normalizedPub,
                                sourceLabel = publisher.shortName,
                            )
                        }
                        val exactMatches = mapped.filter { publisher.matchesPublisherName(it.publisher) }
                        val finalGoogle = if (exactMatches.isNotEmpty()) exactMatches else mapped
                        val totalItems = response.totalItems
                        val hasMoreGoogle = items.size >= (maxPerCall / 2) || (startIndex + items.size) < totalItems
                        Triple(finalGoogle, totalItems, hasMoreGoogle)
                    }
                }

                val olDeferred = async {
                    runCatching {
                        val olClauses = buildList {
                            add("(${publisher.openLibraryQuery})")
                            if (cleanSub.isNotBlank()) add("($cleanSub)")
                            filters.yearRange.queryClause?.let { add(it) }
                        }
                        val response = api.searchBooks(
                            query = olClauses.joinToString(" "),
                            page = page,
                            limit = limit,
                            sort = filters.sort.apiParam,
                            lang = "tr",
                        )
                        val mapped = response.docs.mapNotNull { doc ->
                            val book = mapDocToTurkishBook(doc, allowFallbackNonTurkish = false) ?: return@mapNotNull null
                            val matchedPub = doc.publisher?.firstOrNull { publisher.matchesPublisherName(it) }
                                ?: doc.editions?.docs?.firstNotNullOfOrNull { ed ->
                                    ed.publisher?.firstOrNull { publisher.matchesPublisherName(it) }
                                }
                            book.copy(
                                publisher = if (matchedPub != null) publisher.displayName else (book.publisher ?: publisher.displayName),
                                sourceLabel = publisher.shortName,
                            )
                        }
                        Triple(mapped, response.numFound, response.docs.size >= (limit / 2))
                    }
                }

                val appleDeferred = if (page == 1) {
                    async {
                        runCatching {
                            val term = if (cleanSub.isBlank()) publisher.appleSearchTerm else "${publisher.appleSearchTerm} $cleanSub"
                            val response = appleBooksApi.searchBooks(
                                term = term,
                                country = "tr",
                                lang = "tr_tr",
                                limit = 25,
                            )
                            response.results
                                .mapNotNull { mapAppleBookIfTurkish(it) }
                                .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
                                .map { it.copy(publisher = it.publisher ?: publisher.displayName, sourceLabel = publisher.shortName) }
                        }
                    }
                } else null

                Triple(
                    googleDeferred.await(),
                    olDeferred.await(),
                    appleDeferred?.await(),
                )
            }

            val googleBooks = googlePair.getOrNull()?.first.orEmpty()
            val googleTotal = googlePair.getOrNull()?.second ?: 0
            val googleHasMore = googlePair.getOrNull()?.third ?: false
            val olBooks = olTriple.getOrNull()?.first.orEmpty()
            val olTotal = olTriple.getOrNull()?.second ?: 0
            val olHasMore = olTriple.getOrNull()?.third ?: false
            val appleBooks = appleList?.getOrNull().orEmpty()

            val liveMerged = mergeBooks(
                primary = mergeBooks(primary = googleBooks, secondary = olBooks),
                secondary = appleBooks,
            )
            val combined = if (page == 1) {
                mergeBooks(primary = liveMerged, secondary = curatedMatches)
            } else {
                liveMerged
            }

            val sourcesUsed = buildList {
                if (googleBooks.isNotEmpty()) add("Google Books")
                if (olBooks.isNotEmpty()) add("Open Library")
                if (appleBooks.isNotEmpty()) add("Apple Books")
                if (curatedMatches.isNotEmpty()) add(publisher.shortName)
            }

            val pageResult = SearchPageResult(
                books = combined,
                totalFound = maxOf(googleTotal, olTotal, combined.size),
                hasMore = googleHasMore || olHasMore,
                sourcesUsed = sourcesUsed,
                usedGlobalFallback = false,
            )

            if (combined.isNotEmpty()) {
                synchronized(searchCache) {
                    searchCache[cacheKey] = CachedSearchEntry(System.currentTimeMillis(), pageResult)
                    while (searchCache.size > MAX_CACHE_ENTRIES) {
                        val oldestKey = searchCache.entries.firstOrNull()?.key ?: break
                        searchCache.remove(oldestKey)
                    }
                }
            }

            Result.success(pageResult)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val fallbackCurated = if (page == 1) {
                TurkishPublisherCatalog.searchCurated(subQuery.trim(), publisher)
            } else emptyList()
            if (fallbackCurated.isNotEmpty()) {
                Result.success(
                    SearchPageResult(
                        books = fallbackCurated,
                        totalFound = fallbackCurated.size,
                        hasMore = false,
                        sourcesUsed = listOf(publisher.shortName),
                    )
                )
            } else {
                Result.failure(e)
            }
        }
    }

    private suspend fun searchGlobalCatalog(
        cleanQuery: String,
        foldedQuery: String,
        spacedQuery: String,
        page: Int,
        limit: Int,
        filters: SearchFilters,
        effectiveSort: String?,
        isPlainUserSearch: Boolean,
        googleQueryOverride: String?,
    ): Result<SearchPageResult> = coroutineScope {
        val olClauses = buildList {
            if (cleanQuery.startsWith("first_publish_year:")) {
                if (filters.yearRange == SearchYearFilter.ALL) {
                    add(cleanQuery)
                }
            } else {
                add("($cleanQuery)")
            }
            filters.yearRange.queryClause?.let { add(it) }
        }

        val olDeferred = async {
            runCatching {
                var response = api.searchBooks(
                    query = olClauses.joinToString(" "),
                    page = page,
                    limit = limit,
                    sort = effectiveSort,
                    lang = "tr",
                )
                if (response.docs.isEmpty() && page == 1) {
                    val retryCandidate = when {
                        spacedQuery != cleanQuery -> spacedQuery
                        foldedQuery != cleanQuery -> foldedQuery
                        else -> null
                    }
                    if (retryCandidate != null) {
                        val retryClauses = buildList {
                            add("($retryCandidate)")
                            filters.yearRange.queryClause?.let { add(it) }
                        }
                        response = api.searchBooks(
                            query = retryClauses.joinToString(" "),
                            page = page,
                            limit = limit,
                            sort = effectiveSort,
                            lang = "tr",
                        )
                    }
                }
                val turkishFirst = response.docs.mapNotNull { mapDocToTurkishBook(it, allowFallbackNonTurkish = false) }
                val allMapped = response.docs.mapNotNull { mapDocToTurkishBook(it, allowFallbackNonTurkish = true) }
                Triple(
                    mergeBooks(primary = turkishFirst, secondary = allMapped),
                    response.numFound,
                    response.docs.size >= limit,
                )
            }
        }

        val effectiveGoogleQuery = when {
            isPlainUserSearch -> cleanQuery
            googleQueryOverride != null -> googleQueryOverride
            else -> null
        }

        val googleDeferred = if (effectiveGoogleQuery != null) {
            async {
                runCatching {
                    val startIndex = ((page - 1) * limit).coerceAtLeast(0)
                    val response = googleBooksApi.searchVolumes(
                        query = effectiveGoogleQuery,
                        langRestrict = null,
                        maxResults = limit.coerceIn(1, 30),
                        startIndex = startIndex,
                    )
                    val items = response.items.orEmpty()
                    val turkishFirst = items.mapNotNull { mapGoogleBookIfTurkish(it, allowFallbackNonTurkish = false) }
                    val allMapped = items.mapNotNull { mapGoogleBookIfTurkish(it, allowFallbackNonTurkish = true) }
                    val mergedGoogle = mergeBooks(primary = turkishFirst, secondary = allMapped)
                        .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
                    Pair(mergedGoogle, items.size >= limit)
                }
            }
        } else null

        val appleDeferred = if (page == 1 && isPlainUserSearch) {
            async {
                runCatching {
                    val response = appleBooksApi.searchBooks(
                        term = cleanQuery,
                        country = "tr",
                        lang = "tr_tr",
                        limit = limit.coerceIn(1, 25),
                    )
                    val turkishFirst = response.results.mapNotNull { mapAppleBookIfTurkish(it, allowWithoutDiacritics = false) }
                    val allMapped = response.results.mapNotNull { mapAppleBookIfTurkish(it, allowWithoutDiacritics = true) }
                    mergeBooks(primary = turkishFirst, secondary = allMapped)
                        .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
                }
            }
        } else null

        val olResult = olDeferred.await()
        val googleResult = googleDeferred?.await()
        val appleResult = appleDeferred?.await()

        val allFailed = olResult.isFailure &&
            (googleResult == null || googleResult.isFailure) &&
            (appleResult == null || appleResult.isFailure)

        if (allFailed) {
            val cause = olResult.exceptionOrNull()
                ?: googleResult?.exceptionOrNull()
                ?: appleResult?.exceptionOrNull()
            if (cause is CancellationException) throw cause
            return@coroutineScope Result.failure(cause ?: IllegalStateException("Arama başarısız."))
        }

        val olBooks = olResult.getOrNull()?.first.orEmpty()
        val olTotal = olResult.getOrNull()?.second ?: 0
        val olHasMore = olResult.getOrNull()?.third ?: false
        val googleBooks = googleResult?.getOrNull()?.first.orEmpty()
        val googleHasMore = googleResult?.getOrNull()?.second ?: false
        val appleBooks = appleResult?.getOrNull().orEmpty()

        val mergedRaw = if (!isPlainUserSearch && googleBooks.isNotEmpty()) {
            mergeBooks(
                primary = mergeBooks(primary = googleBooks, secondary = olBooks),
                secondary = appleBooks,
            )
        } else {
            mergeBooks(
                primary = mergeBooks(primary = olBooks, secondary = googleBooks),
                secondary = appleBooks,
            )
        }
        val merged = if (!isPlainUserSearch) prioritizeModernCoveredBooks(mergedRaw) else mergedRaw
        val sourcesUsed = buildList {
            if (olBooks.isNotEmpty()) add("Open Library")
            if (googleBooks.isNotEmpty()) add("Google Books")
            if (appleBooks.isNotEmpty()) add("Apple Books")
        }

        Result.success(
            SearchPageResult(
                books = merged,
                totalFound = maxOf(olTotal, merged.size),
                hasMore = ((page * limit) < olTotal && olHasMore) || googleHasMore,
                sourcesUsed = sourcesUsed,
                usedGlobalFallback = false,
            )
        )
    }

    private suspend fun searchTurkishFirstWithFallback(
        cleanQuery: String,
        foldedQuery: String,
        spacedQuery: String,
        page: Int,
        limit: Int,
        filters: SearchFilters,
        effectiveSort: String?,
        isPlainUserSearch: Boolean,
        googleQueryOverride: String?,
    ): Result<SearchPageResult> = coroutineScope {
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

        // 1. Open Library explicitly Turkish-tagged works & translated editions (lang=tr prioritizes Turkish editions)
        val olDeferred = async {
            runCatching {
                var response = api.searchBooks(
                    query = effectiveOlQuery,
                    page = page,
                    limit = limit,
                    sort = effectiveSort,
                    lang = "tr",
                )
                if (response.docs.isEmpty() && page == 1) {
                    val retryCandidate = when {
                        spacedQuery != cleanQuery -> spacedQuery
                        foldedQuery != cleanQuery -> foldedQuery
                        else -> null
                    }
                    if (retryCandidate != null) {
                        val retryClauses = buildList {
                            add("($retryCandidate)")
                            add("language:tur")
                            filters.yearRange.queryClause?.let { add(it) }
                        }
                        response = api.searchBooks(
                            query = retryClauses.joinToString(" "),
                            page = page,
                            limit = limit,
                            sort = effectiveSort,
                            lang = "tr",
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

        // 2. Open Library untagged / undetermined-language books (many modern Turkish authors have language=null/und)
        val olUntaggedDeferred = if (isPlainUserSearch) {
            async {
                runCatching {
                    val untaggedClauses = buildList {
                        add("($cleanQuery)")
                        add("(-language:[* TO *] OR language:und)")
                        filters.yearRange.queryClause?.let { add(it) }
                    }
                    var response = api.searchBooks(
                        query = untaggedClauses.joinToString(" "),
                        page = page,
                        limit = limit,
                        sort = effectiveSort,
                        lang = "tr",
                    )
                    if (response.docs.isEmpty() && page == 1) {
                        val retryCandidates = listOf(spacedQuery, foldedQuery)
                            .distinct()
                            .filter { it != cleanQuery }
                        for (candidate in retryCandidates) {
                            val retryClauses = buildList {
                                add("($candidate)")
                                add("(-language:[* TO *] OR language:und)")
                                filters.yearRange.queryClause?.let { add(it) }
                            }
                            val retryResp = api.searchBooks(
                                query = retryClauses.joinToString(" "),
                                page = page,
                                limit = limit,
                                sort = effectiveSort,
                                lang = "tr",
                            )
                            if (retryResp.docs.isNotEmpty()) {
                                response = retryResp
                                break
                            }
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

        // 3. Google Books TR (for both plain searches AND category/spotlight browse via googleQueryOverride;
        // single batch call delivers modern Turkish publisher covers without rate-limit spam)
        val effectiveGoogleQuery = when {
            isPlainUserSearch -> cleanQuery
            googleQueryOverride != null -> googleQueryOverride
            else -> null
        }
        val googleDeferred = if (effectiveGoogleQuery != null) {
            async {
                runCatching {
                    val startIndex = ((page - 1) * limit).coerceAtLeast(0)
                    val response = googleBooksApi.searchVolumes(
                        query = effectiveGoogleQuery,
                        langRestrict = "tr",
                        maxResults = limit.coerceIn(1, 30),
                        startIndex = startIndex,
                    )
                    var mapped = response.items.orEmpty()
                        .mapNotNull { mapGoogleBookIfTurkish(it) }
                        .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
                    var hasMoreGoogle = (response.items?.size ?: 0) >= limit
                    var rawFallbackItems: List<GoogleBookItem> = response.items.orEmpty()

                    if (mapped.isEmpty() && page == 1 && isPlainUserSearch) {
                        val broadResp = googleBooksApi.searchVolumes(
                            query = effectiveGoogleQuery,
                            langRestrict = null,
                            maxResults = limit.coerceIn(1, 30),
                            startIndex = 0,
                        )
                        rawFallbackItems = broadResp.items.orEmpty()
                        mapped = rawFallbackItems
                            .mapNotNull { mapGoogleBookIfTurkish(it) }
                            .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
                        hasMoreGoogle = false
                    }
                    Triple(mapped, hasMoreGoogle, rawFallbackItems)
                }
            }
        } else null

        // 4. Apple Books Turkey storefront (plain user searches only; keeps raw items for zero-cost global fallback)
        val appleDeferred = if (page == 1 && isPlainUserSearch) {
            async {
                runCatching {
                    val response = appleBooksApi.searchBooks(
                        term = cleanQuery,
                        country = "tr",
                        lang = "tr_tr",
                        limit = limit.coerceIn(1, 25),
                    )
                    val mapped = response.results
                        .mapNotNull { mapAppleBookIfTurkish(it) }
                        .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
                    Pair(mapped, response.results)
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
        val googleRawFallbackItems = googleResult?.getOrNull()?.third.orEmpty()

        val appleBooks = appleResult?.getOrNull()?.first.orEmpty()
        val appleRawItems = appleResult?.getOrNull()?.second.orEmpty()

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

        val mergedOl = mergeBooks(primary = olBooks, secondary = olUntaggedBooks)
        val mergedWithGoogle = if (!isPlainUserSearch && googleBooks.isNotEmpty()) {
            // For browse categories & spotlights, lead with modern Google Books TR editions
            mergeBooks(primary = googleBooks, secondary = mergedOl)
        } else {
            mergeBooks(primary = mergedOl, secondary = googleBooks)
        }
        var merged = mergeBooks(primary = mergedWithGoogle, secondary = appleBooks)
        if (!isPlainUserSearch) {
            merged = prioritizeModernCoveredBooks(merged)
        }

        // 5. Broad Open Library fallback for mis-tagged Turkish books when initial sources returned < 3 books
        var olBroadBooks: List<CatalogBook> = emptyList()
        var olBroadRawDocs: List<OpenLibraryDoc> = emptyList()
        if (page == 1 && isPlainUserSearch && merged.size < 3) {
            val broadResult = runCatching {
                val broadClauses = buildList {
                    add("($cleanQuery)")
                    filters.yearRange.queryClause?.let { add(it) }
                }
                var broadResp = api.searchBooks(
                    query = broadClauses.joinToString(" "),
                    page = 1,
                    limit = limit,
                    sort = effectiveSort,
                    lang = "tr",
                )
                if (broadResp.docs.isEmpty() && foldedQuery != cleanQuery) {
                    val foldedClauses = buildList {
                        add("($foldedQuery)")
                        filters.yearRange.queryClause?.let { add(it) }
                    }
                    broadResp = api.searchBooks(
                        query = foldedClauses.joinToString(" "),
                        page = 1,
                        limit = limit,
                        sort = effectiveSort,
                        lang = "tr",
                    )
                }
                broadResp.docs
            }
            olBroadRawDocs = broadResult.getOrNull().orEmpty()
            olBroadBooks = olBroadRawDocs.mapNotNull { mapDocToTurkishBook(it) }
            if (olBroadBooks.isNotEmpty()) {
                merged = mergeBooks(primary = merged, secondary = olBroadBooks)
            }
        }

        // 6. Automatic Smart Global Fallback: if user explicitly searched for a book/author and
        // 0 Turkish-verified editions matched, surface global catalog matches instead of a dead-end empty screen.
        var usedGlobalFallback = false
        if (page == 1 && isPlainUserSearch && merged.isEmpty()) {
            val globalOl = olBroadRawDocs.mapNotNull {
                mapDocToTurkishBook(it, allowFallbackNonTurkish = true)
            }
            val globalGoogle = googleRawFallbackItems.mapNotNull {
                mapGoogleBookIfTurkish(it, allowFallbackNonTurkish = true)
            }.filter { matchesYearFilter(it.publishYear, filters.yearRange) }
            val globalApple = appleRawItems.mapNotNull {
                mapAppleBookIfTurkish(it, allowWithoutDiacritics = true)
            }.filter { matchesYearFilter(it.publishYear, filters.yearRange) }

            val fallbackMerged = mergeBooks(
                primary = mergeBooks(primary = globalOl, secondary = globalGoogle),
                secondary = globalApple,
            )
            if (fallbackMerged.isNotEmpty()) {
                merged = fallbackMerged
                usedGlobalFallback = true
            }
        }

        // 6b. Deterministic Turkish Wikipedia open catalog lookup when primary catalogs are sparse
        var wikipediaBooks: List<CatalogBook> = emptyList()
        if (page == 1 && isPlainUserSearch && merged.size < 4) {
            wikipediaBooks = runCatching {
                wikipediaBookApi.searchTurkishBooks(query = cleanQuery, limit = 5)
                    .filter { matchesYearFilter(it.publishYear, filters.yearRange) }
            }.getOrDefault(emptyList())
            if (wikipediaBooks.isNotEmpty()) {
                merged = mergeBooks(primary = merged, secondary = wikipediaBooks)
            }
        }

        val sourcesUsed = buildList {
            if (olBooks.isNotEmpty() || olUntaggedBooks.isNotEmpty() || olBroadBooks.isNotEmpty() ||
                (usedGlobalFallback && olBroadRawDocs.isNotEmpty())
            ) {
                add("Open Library")
            }
            if (googleBooks.isNotEmpty() || (usedGlobalFallback && googleRawFallbackItems.isNotEmpty())) {
                add("Google Books")
            }
            if (appleBooks.isNotEmpty() || (usedGlobalFallback && appleRawItems.isNotEmpty())) {
                add("Apple Books")
            }
            if (wikipediaBooks.isNotEmpty()) {
                add("Vikipedi TR")
            }
        }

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
                usedGlobalFallback = usedGlobalFallback,
            )
        )
    }

    internal fun sanitizeTurkishSearchQuery(rawQuery: String): String {
        val trimmed = rawQuery.trim()
        val rawTokens = trimmed.split(Regex("\\s+")).filter { it.isNotBlank() }
        if (rawTokens.size <= 1) return trimmed
        val fillerWords = setOf(
            "kitap", "kitabı", "kitabi", "kiatbı", "kiatbi", "kitabını", "kitabini",
            "roman", "romanı", "romani", "romanını", "romanini",
            "eseri", "yazar", "yazarı", "yazari", "nin", "nın", "nun", "nün",
        )
        val cleanedTokens = rawTokens.mapNotNull { token ->
            val stripped = token
                .replace(Regex("['’](?:nin|nın|nun|nün|in|ın|un|ün|den|dan|ten|tan)$", RegexOption.IGNORE_CASE), "")
                .trim()
            val lower = stripped.lowercase(TR_LOCALE)
            if (lower in fillerWords || stripped.isBlank()) null else stripped
        }
        return cleanedTokens.joinToString(" ").ifBlank { trimmed }
    }

    private fun isIsbnQuery(query: String): Boolean {
        val stripped = query.replace("-", "").replace(" ", "").trim()
        if (stripped.length != 10 && stripped.length != 13) return false
        return if (stripped.length == 13) {
            stripped.all { it.isDigit() }
        } else {
            stripped.dropLast(1).all { it.isDigit() } &&
                (stripped.last().isDigit() || stripped.last().equals('X', ignoreCase = true))
        }
    }

    private fun isbn13ToIsbn10(isbn13: String): String? {
        if (isbn13.length != 13 || !isbn13.startsWith("978") || !isbn13.all { it.isDigit() }) return null
        val core = isbn13.substring(3, 12)
        var sum = 0
        for (i in 0 until 9) {
            sum += (core[i] - '0') * (10 - i)
        }
        val rem = 11 - (sum % 11)
        val check = when (rem) {
            10 -> "X"
            11 -> "0"
            else -> rem.toString()
        }
        return core + check
    }

    suspend fun findBookByIsbn(rawIsbn: String): Result<CatalogBook?> = withContext(Dispatchers.IO) {
        try {
            val cleaned = rawIsbn.filter { it.isDigit() || it == 'X' || it == 'x' }.uppercase()
            if (cleaned.length < 8) {
                return@withContext Result.success(null)
            }
            val isbn10 = isbn13ToIsbn10(cleaned)

            coroutineScope {
                val olDirectDeferred = async {
                    runCatching {
                        val bibkey = "ISBN:$cleaned"
                        val rawJson = api.getBookByIsbnRaw(bibkeys = bibkey).string()
                        parseOpenLibraryIsbnApiJson(rawJson, bibkey, cleaned)
                    }
                }
                val olSearchDeferred = async {
                    runCatching {
                        // Do NOT restrict lang="tr" on exact ISBN search; many Turkish editions omit language tags
                        val response = api.searchBooks(query = "isbn:$cleaned", page = 1, limit = 5, lang = null)
                        val firstHit = response.docs.firstNotNullOfOrNull { doc ->
                            mapDocToTurkishBook(doc, allowFallbackNonTurkish = true)?.copy(isbn = cleaned)
                        }
                        if (firstHit != null) {
                            firstHit
                        } else if (isbn10 != null) {
                            val alt = api.searchBooks(query = "isbn:$isbn10", page = 1, limit = 5, lang = null)
                            alt.docs.firstNotNullOfOrNull { doc ->
                                mapDocToTurkishBook(doc, allowFallbackNonTurkish = true)?.copy(isbn = cleaned)
                            }
                        } else {
                            null
                        }
                    }
                }
                val googleDeferred = async {
                    runCatching {
                        val queries = buildList {
                            add("isbn:$cleaned")
                            if (isbn10 != null) add("isbn:$isbn10")
                            add(cleaned)
                        }
                        var found: CatalogBook? = null
                        for (q in queries) {
                            val response = googleBooksApi.searchVolumes(
                                query = q,
                                langRestrict = null,
                                maxResults = 5,
                            )
                            val candidate = response.items.orEmpty().firstNotNullOfOrNull {
                                mapGoogleBookIfTurkish(it, allowFallbackNonTurkish = true)?.copy(isbn = cleaned)
                            }
                            if (candidate != null) {
                                found = candidate
                                break
                            }
                        }
                        found
                    }
                }
                val appleDeferred = async {
                    runCatching {
                        val trRes = appleBooksApi.searchBooks(
                            term = cleaned,
                            country = "tr",
                            lang = "tr_tr",
                            limit = 5,
                        )
                        trRes.results.firstNotNullOfOrNull {
                            mapAppleBookIfTurkish(it, allowWithoutDiacritics = true)?.copy(isbn = cleaned)
                        } ?: run {
                            val usRes = appleBooksApi.searchBooks(
                                term = cleaned,
                                country = "us",
                                lang = "en_us",
                                limit = 5,
                            )
                            usRes.results.firstNotNullOfOrNull {
                                mapAppleBookIfTurkish(it, allowWithoutDiacritics = true)?.copy(isbn = cleaned)
                            }
                        }
                    }
                }

                val olDirectRes = olDirectDeferred.await()
                val olRes = olSearchDeferred.await()
                val googleRes = googleDeferred.await()
                val appleRes = appleDeferred.await()

                val candidates = listOfNotNull(
                    googleRes.getOrNull(),
                    olDirectRes.getOrNull(),
                    olRes.getOrNull(),
                    appleRes.getOrNull(),
                )
                val merged = candidates.reduceOrNull { acc, next -> mergeSingleBook(acc, next) }
                val best = merged ?: fetchTurkishBookByIsbnFallback(cleaned)

                if (best == null && olDirectRes.isFailure && olRes.isFailure && googleRes.isFailure && appleRes.isFailure) {
                    val cause = googleRes.exceptionOrNull()
                        ?: olDirectRes.exceptionOrNull()
                        ?: olRes.exceptionOrNull()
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

    private fun parseOpenLibraryIsbnApiJson(rawJson: String, bibkey: String, cleanedIsbn: String): CatalogBook? {
        val root = runCatching { org.json.JSONObject(rawJson) }.getOrNull() ?: return null
        val obj = root.optJSONObject(bibkey) ?: return null
        val title = obj.optString("title").trim()
        if (title.isBlank()) return null

        val authorsArr = obj.optJSONArray("authors")
        val authors = buildList {
            if (authorsArr != null) {
                for (i in 0 until authorsArr.length()) {
                    val name = authorsArr.optJSONObject(i)?.optString("name")?.trim()
                    if (!name.isNullOrBlank()) add(name)
                }
            }
        }.joinToString(", ").ifBlank { "Bilinmeyen Yazar" }

        val coverObj = obj.optJSONObject("cover")
        val coverUrl = (
            coverObj?.optString("large")?.takeIf { it.startsWith("https://") }
                ?: coverObj?.optString("medium")?.takeIf { it.startsWith("https://") }
                ?: "https://covers.openlibrary.org/b/isbn/$cleanedIsbn-L.jpg?default=false"
            )
        val pages = obj.optInt("number_of_pages", 0).takeIf { it > 0 }
        val publishYear = Regex("(19|20)\\d{2}").find(obj.optString("publish_date"))?.value?.toIntOrNull()
        val key = obj.optString("key").trim().ifBlank { "/isbn/$cleanedIsbn" }
        val bookId = sanitizeBookId(key.substringAfterLast("/").ifBlank { "isbn_$cleanedIsbn" })

        return CatalogBook(
            bookId = bookId,
            workKey = key,
            title = title,
            author = authors,
            coverUrl = coverUrl,
            thumbnailUrl = coverUrl,
            publishYear = publishYear,
            pageCount = pages,
            isbn = cleanedIsbn,
            sourceLabel = if (isTurkishIsbn(cleanedIsbn)) "Türkçe Baskı" else "Global Katalog",
        )
    }

    /**
     * Fallback lookup for Turkish publisher ISBNs (978975 / 978605 / 978625) that are not indexed
     * in Google Books or OpenLibrary. Queries public bookstore search metadata safely.
     */
    private fun fetchTurkishBookByIsbnFallback(cleanedIsbn: String): CatalogBook? {
        if (!isTurkishIsbn(cleanedIsbn)) return null
        return runCatching {
            val client = okhttp3.OkHttpClient.Builder()
                .connectTimeout(6, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(8, java.util.concurrent.TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
            val req = okhttp3.Request.Builder()
                .url("https://www.kitapyurdu.com/index.php?route=product/search&filter_name=$cleanedIsbn")
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
                )
                .header("Accept-Language", "tr-TR,tr;q=0.9")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val html = resp.body?.string().orEmpty()
                if (html.isBlank()) return@use null

                // Match product card title, author, and image inside Kitapyurdu search result
                val productBlock = Regex(
                    """<div[^>]*class="[^"]*product-cr[^"]*"[\s\S]{0,3500}?</div>\s*</div>""",
                    RegexOption.IGNORE_CASE,
                ).find(html)?.value ?: html.take(30000)

                val titleRaw = Regex(
                    """<div[^>]*class="[^"]*name[^"]*"[^>]*>[\s\S]*?<span[^>]*>([^<]{2,200})</span>""",
                    RegexOption.IGNORE_CASE,
                ).find(productBlock)?.groupValues?.getOrNull(1)
                    ?: Regex(
                        """title="([^"]{2,200})"[^>]*class="[^"]*pr-img-link""",
                        RegexOption.IGNORE_CASE,
                    ).find(productBlock)?.groupValues?.getOrNull(1)
                    ?: return@use null

                val authorRaw = Regex(
                    """<div[^>]*class="[^"]*author[^"]*"[^>]*>[\s\S]*?<span[^>]*>([^<]{2,150})</span>""",
                    RegexOption.IGNORE_CASE,
                ).find(productBlock)?.groupValues?.getOrNull(1) ?: "Bilinmeyen Yazar"

                val imgRaw = Regex(
                    """https://img\.kitapyurdu\.com/v1/getImage/fn:\d+/wh:[^"'\s]+""",
                    RegexOption.IGNORE_CASE,
                ).find(productBlock)?.value

                val cleanTitle = decodeBasicHtmlEntities(titleRaw).trim()
                val cleanAuthor = decodeBasicHtmlEntities(authorRaw).trim().ifBlank { "Bilinmeyen Yazar" }
                if (cleanTitle.isBlank()) return@use null

                CatalogBook(
                    bookId = sanitizeBookId("isbn_$cleanedIsbn"),
                    workKey = "/isbn/$cleanedIsbn",
                    title = cleanTitle,
                    author = cleanAuthor,
                    coverUrl = imgRaw,
                    thumbnailUrl = imgRaw,
                    isbn = cleanedIsbn,
                    sourceLabel = "Türkçe Baskı",
                )
            }
        }.getOrNull()
    }

    private fun decodeBasicHtmlEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")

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
        val scoreA = coverFreshnessScore(a.coverUrl, a.publishYear)
        val scoreB = coverFreshnessScore(b.coverUrl, b.publishYear)
        val preferCoverB = scoreB > scoreA
        val cover = if (preferCoverB) b.coverUrl else a.coverUrl
        val thumb = if (preferCoverB) (b.thumbnailUrl ?: b.coverUrl) else (a.thumbnailUrl ?: a.coverUrl)
        val desc = listOfNotNull(a.description, b.description).maxByOrNull { it.length }
        val mergedLabel = when {
            a.sourceLabel == "Türkçe Baskı" || b.sourceLabel == "Türkçe Baskı" -> "Türkçe Baskı"
            a.sourceLabel == "Türkçe E-Kitap" || b.sourceLabel == "Türkçe E-Kitap" -> "Türkçe E-Kitap"
            else -> a.sourceLabel ?: b.sourceLabel ?: "Global Katalog"
        }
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
            sourceLabel = mergedLabel,
        )
    }

    private fun prioritizeModernCoveredBooks(books: List<CatalogBook>): List<CatalogBook> {
        if (books.size <= 1) return books
        return books.sortedByDescending { book ->
            when {
                book.coverUrl.isNullOrBlank() -> -100
                !isLegacyOpenLibraryCover(book.coverUrl) -> 100 + ((book.publishYear ?: 2015) - 2000).coerceIn(0, 30)
                else -> ((book.publishYear ?: 2000) - 1950).coerceIn(0, 80)
            }
        }
    }

    private fun coverFreshnessScore(url: String?, publishYear: Int?): Int {
        if (url.isNullOrBlank()) return -1
        val lower = url.lowercase(Locale.ROOT)
        val sourceWeight = when {
            lower.contains("mzstatic.com") -> 52
            lower.contains("books.google.") || lower.contains("googleusercontent.com") -> 46
            lower.contains("covers.openlibrary.org") -> 10
            else -> 24
        }
        val yearBonus = ((publishYear ?: 2005) - 1990).coerceIn(0, 40)
        return sourceWeight + yearBonus
    }

    private fun isLegacyOpenLibraryCover(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        return url.contains("covers.openlibrary.org", ignoreCase = true)
    }

    /**
     * Resolves real, latest-edition internet cover artwork for books missing covers
     * (such as deep catalog matches or CSV imports) or carrying archival Open Library scans
     * (such as older Harry Potter / 1984 editions).
     * Rate-limited via [coverLookupSemaphore] to prevent HTTP 429 throttling.
     */
    suspend fun enrichBooksWithLatestCovers(
        books: List<CatalogBook>,
        forceModernizeOldCovers: Boolean = false,
        maxBooksToEnrich: Int = 8,
    ): List<CatalogBook> = withContext(Dispatchers.IO) {
        if (books.isEmpty()) return@withContext books
        val targets = books.take(maxBooksToEnrich)
        val tail = if (books.size > maxBooksToEnrich) books.drop(maxBooksToEnrich) else emptyList()

        val enrichedHead = mutableListOf<CatalogBook>()
        for (chunk in targets.chunked(2)) {
            val resolvedChunk = coroutineScope {
                chunk.map { book ->
                    async {
                        val needsCover = book.coverUrl.isNullOrBlank() ||
                            (forceModernizeOldCovers && isLegacyOpenLibraryCover(book.coverUrl))
                        if (!needsCover) {
                            book
                        } else {
                            val fresh = withTimeoutOrNull(6_000L) {
                                resolveLatestCoverForBook(book)
                            }
                            if (fresh != null) {
                                book.copy(coverUrl = fresh.first, thumbnailUrl = fresh.second)
                            } else {
                                book
                            }
                        }
                    }
                }.awaitAll()
            }
            enrichedHead.addAll(resolvedChunk)
        }
        enrichedHead + tail
    }

    suspend fun resolveCoverForTitleAuthor(
        title: String,
        author: String,
        isbn: String? = null,
    ): String? = withContext(Dispatchers.IO) {
        val probe = CatalogBook(
            bookId = sanitizeBookId("probe_${title.hashCode()}"),
            workKey = "probe",
            title = title,
            author = author,
            isbn = isbn,
        )
        withTimeoutOrNull(5_000L) {
            resolveLatestCoverForBook(probe)?.first
        }
    }

    private suspend fun resolveLatestCoverForBook(book: CatalogBook): Pair<String, String>? {
        val key = normKey(book)
        synchronized(coverCache) {
            coverCache[key]?.let { return it }
        }

        val cleanTitle = book.title
            .substringBefore(" (")
            .substringBefore(" - ")
            .trim()
        val primaryAuthor = book.author
            .substringBefore(",")
            .trim()
            .takeIf { it.isNotBlank() && !it.equals("Bilinmeyen Yazar", ignoreCase = true) }
            .orEmpty()
        val query = listOf(cleanTitle, primaryAuthor).filter { it.isNotBlank() }.joinToString(" ").trim()
        if (query.length < 2) return null

        return coverLookupSemaphore.withPermit {
            synchronized(coverCache) {
                coverCache[key]?.let { return@withPermit it }
            }

            // 1. Google Books Turkish catalog — official recent Turkish editions (Yapı Kredi, Can, İş Bankası, İthaki)
            val googleTrCover = runCatching {
                val resp = googleBooksApi.searchVolumes(
                    query = query,
                    langRestrict = "tr",
                    maxResults = 10,
                    startIndex = 0,
                )
                pickNewestGoogleCover(resp.items.orEmpty(), book.title, book.author)
            }.getOrNull()
            if (googleTrCover != null) {
                cacheCover(key, googleTrCover)
                return@withPermit googleTrCover
            }

            // 2. Google Books Global — latest international edition cover (modern Bloomsbury/Penguin/etc.)
            val googleGlobalCover = runCatching {
                val resp = googleBooksApi.searchVolumes(
                    query = query,
                    langRestrict = null,
                    maxResults = 8,
                    startIndex = 0,
                )
                pickNewestGoogleCover(resp.items.orEmpty(), book.title, book.author)
            }.getOrNull()
            if (googleGlobalCover != null) {
                cacheCover(key, googleGlobalCover)
                return@withPermit googleGlobalCover
            }

            // 2b. Google Books exact ISBN fallback if available
            val isbnClean = book.isbn?.filter { it.isDigit() || it == 'X' || it == 'x' }
            if (!isbnClean.isNullOrBlank() && isbnClean.length >= 10) {
                val googleIsbnCover = runCatching {
                    val resp = googleBooksApi.searchVolumes(
                        query = "isbn:$isbnClean",
                        langRestrict = null,
                        maxResults = 5,
                        startIndex = 0,
                    )
                    resp.items.orEmpty().firstNotNullOfOrNull { item ->
                        val best = GoogleBooksApi.bestCoverUrl(item.volumeInfo?.imageLinks) ?: return@firstNotNullOfOrNull null
                        val thumb = GoogleBooksApi.normalizeCoverUrl(item.volumeInfo?.imageLinks?.smallThumbnail) ?: best
                        best to thumb
                    }
                }.getOrNull()
                if (googleIsbnCover != null) {
                    cacheCover(key, googleIsbnCover)
                    return@withPermit googleIsbnCover
                }
            }

            // 3. Open Library Work Editions — picks the newest 2015–2026 Turkish or international edition cover
            if (book.workKey.startsWith("/works/")) {
                val workId = sanitizeBookId(book.workKey)
                val olNewestEditionCover = runCatching {
                    val raw = api.getWorkEditionsRaw(workId = workId, limit = 50).use { it.string() }
                    pickNewestOpenLibraryEditionCover(raw, currentCoverUrl = book.coverUrl)
                }.getOrNull()
                if (olNewestEditionCover != null) {
                    cacheCover(key, olNewestEditionCover)
                    return@withPermit olNewestEditionCover
                }
            }

            // 4. Apple Books Global (US) & Turkey storefront — crisp high-res artwork fallback
            val appleUsCover = runCatching {
                val resp = appleBooksApi.searchBooks(
                    term = query,
                    country = "us",
                    lang = "en_us",
                    limit = 6,
                )
                pickNewestAppleCover(resp.results, book.title, book.author)
            }.getOrNull()
            if (appleUsCover != null) {
                cacheCover(key, appleUsCover)
                return@withPermit appleUsCover
            }

            val appleTrCover = runCatching {
                val resp = appleBooksApi.searchBooks(
                    term = query,
                    country = "tr",
                    lang = "tr_tr",
                    limit = 6,
                )
                pickNewestAppleCover(resp.results, book.title, book.author)
            }.getOrNull()
            if (appleTrCover != null) {
                cacheCover(key, appleTrCover)
                return@withPermit appleTrCover
            }

            delay(60L)
            null
        }
    }

    private fun pickNewestOpenLibraryEditionCover(
        rawJson: String,
        currentCoverUrl: String?,
    ): Pair<String, String>? {
        val root = runCatching { JSONObject(rawJson) }.getOrNull() ?: return null
        val entries = root.optJSONArray("entries") ?: return null
        var bestCoverId: Long? = null
        var bestScore = Int.MIN_VALUE

        for (i in 0 until entries.length()) {
            val entry = entries.optJSONObject(i) ?: continue
            val covers = entry.optJSONArray("covers") ?: continue
            if (covers.length() == 0) continue
            val coverId = covers.optLong(0, -1L)
            if (coverId <= 0L) continue

            val title = entry.optString("title").trim()
            if (title.isNotEmpty() && isExcludedEditionTitle(title)) continue

            val publishDate = entry.optString("publish_date")
            val year = YEAR_REGEX.find(publishDate)?.value?.toIntOrNull()?.coerceIn(1900, 2030) ?: 1980

            var isTurkish = false
            val langs = entry.optJSONArray("languages")
            if (langs != null) {
                for (j in 0 until langs.length()) {
                    val key = langs.optJSONObject(j)?.optString("key").orEmpty()
                    if (key.endsWith("/tur", ignoreCase = true)) {
                        isTurkish = true
                        break
                    }
                }
            }
            val publishers = entry.optJSONArray("publishers")
            if (!isTurkish && publishers != null) {
                for (j in 0 until publishers.length()) {
                    if (isTurkishPublisher(publishers.optString(j))) {
                        isTurkish = true
                        break
                    }
                }
            }
            if (!isTurkish && hasTurkishDiacritics(title)) {
                isTurkish = true
            }

            // Strongly prefer modern (2015+) Turkish editions over 1950s–1990s archival scans
            val score = (year - 1900) * 3 + (if (isTurkish) 45 else 0) + (if (year >= 2015) 35 else 0)
            if (score > bestScore) {
                bestScore = score
                bestCoverId = coverId
            }
        }

        val chosen = bestCoverId ?: return null
        val large = OpenLibraryApi.coverLargeUrl(chosen) ?: return null
        val medium = OpenLibraryApi.coverMediumUrl(chosen) ?: large
        if (currentCoverUrl != null && currentCoverUrl.contains("/$chosen-")) {
            return null
        }
        return large to medium
    }

    private fun cacheCover(key: String, pair: Pair<String, String>) {
        synchronized(coverCache) {
            coverCache[key] = pair
            while (coverCache.size > 160) {
                val oldestKey = coverCache.entries.firstOrNull()?.key ?: break
                coverCache.remove(oldestKey)
            }
        }
    }

    private fun pickNewestAppleCover(
        items: List<AppleBookItem>,
        targetTitle: String,
        targetAuthor: String,
    ): Pair<String, String>? {
        val best = items
            .mapNotNull { item ->
                val rawArt = item.artworkUrl100 ?: item.artworkUrl60 ?: return@mapNotNull null
                val highRes = AppleBooksApi.highResCoverUrl(rawArt) ?: return@mapNotNull null
                val title = item.trackName?.trim().orEmpty()
                if (title.isEmpty() || isExcludedEditionTitle(title)) return@mapNotNull null
                val matchScore = titleAuthorMatchScore(
                    candidateTitle = title,
                    candidateAuthor = item.artistName.orEmpty(),
                    targetTitle = targetTitle,
                    targetAuthor = targetAuthor,
                )
                if (matchScore < 35) return@mapNotNull null
                val releaseYear = item.releaseDate?.take(4)?.toIntOrNull()?.coerceIn(1990, 2030) ?: 2010
                val recencyBonus = (releaseYear - 1990) * 3
                Triple(highRes, matchScore + recencyBonus, releaseYear)
            }
            .maxByOrNull { it.second }
            ?: return null
        return best.first to best.first
    }

    private fun pickNewestGoogleCover(
        items: List<GoogleBookItem>,
        targetTitle: String,
        targetAuthor: String,
    ): Pair<String, String>? {
        val best = items
            .mapNotNull { item ->
                val info = item.volumeInfo ?: return@mapNotNull null
                val large = GoogleBooksApi.bestCoverUrl(info.imageLinks) ?: return@mapNotNull null
                val thumb = GoogleBooksApi.normalizeCoverUrl(
                    info.imageLinks?.smallThumbnail ?: info.imageLinks?.thumbnail
                ) ?: large
                val title = info.title?.trim().orEmpty()
                if (title.isEmpty() || isExcludedEditionTitle(title)) return@mapNotNull null
                val matchScore = titleAuthorMatchScore(
                    candidateTitle = title,
                    candidateAuthor = info.authors?.joinToString(" ").orEmpty(),
                    targetTitle = targetTitle,
                    targetAuthor = targetAuthor,
                )
                if (matchScore < 35) return@mapNotNull null
                val releaseYear = info.publishedDate?.take(4)?.toIntOrNull()?.coerceIn(1990, 2030) ?: 2005
                val recencyBonus = (releaseYear - 1990) * 3
                val turkishBonus = if (info.language.equals("tr", ignoreCase = true)) 18 else 0
                Triple(large to thumb, matchScore + recencyBonus + turkishBonus, releaseYear)
            }
            .maxByOrNull { it.second }
            ?: return null
        return best.first
    }

    private fun titleAuthorMatchScore(
        candidateTitle: String,
        candidateAuthor: String,
        targetTitle: String,
        targetAuthor: String,
    ): Int {
        val normTargetTitle = normalizeTurkishKey(targetTitle.substringBefore(" ("))
        val normCandTitle = normalizeTurkishKey(candidateTitle.substringBefore(" ("))
        if (normTargetTitle.isEmpty() || normCandTitle.isEmpty()) return 0

        var score = 0
        when {
            normCandTitle == normTargetTitle -> score += 80
            normCandTitle.contains(normTargetTitle) || normTargetTitle.contains(normCandTitle) -> score += 62
            else -> {
                val targetWords = significantWords(targetTitle)
                val candWords = significantWords(candidateTitle)
                if (targetWords.isNotEmpty() && candWords.isNotEmpty()) {
                    val overlap = targetWords.count { it in candWords }
                    val ratio = overlap.toDouble() / targetWords.size.toDouble()
                    if (ratio >= 0.6) score += (ratio * 55).toInt()
                }
            }
        }

        if (score == 0) return 0

        val authorWords = significantWords(targetAuthor.substringBefore(","))
        val candAuthorNorm = normalizeTurkishKey(candidateAuthor)
        if (authorWords.isNotEmpty() && candAuthorNorm.isNotEmpty()) {
            val authorHit = authorWords.any { candAuthorNorm.contains(it) }
            if (authorHit) {
                score += 28
            } else {
                // Penalize wrong author for common book titles
                score -= 35
            }
        }
        return score
    }

    private fun significantWords(text: String): List<String> {
        return text
            .lowercase(TR_LOCALE)
            .split(Regex("[^\\p{L}\\p{N}]+"))
            .map { normalizeTurkishKey(it) }
            .filter { it.length >= 3 && it !in COVER_STOP_WORDS }
            .distinct()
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

            val edHasTurkishIsbn = ed.isbn?.any { isTurkishIsbn(it) } == true
            val edHasTurkishPub = ed.publisher?.any { isTurkishPublisher(it) } == true

            // Catch Turkish editions accidentally tagged with another language (e.g. "eng")
            // when they carry undeniable Turkish ISBN + publisher or Turkish diacritics + Turkish ISBN/publisher.
            if (edHasTurkishIsbn && (edHasTurkishPub || hasTurkishDiacritics(edTitle))) {
                return@filter true
            }
            if (edHasTurkishPub && hasTurkishDiacritics(edTitle)) {
                return@filter true
            }

            val edHasNoLang = edLangs.isEmpty() || edLangs.all { it.equals("und", ignoreCase = true) }
            if (!edHasNoLang) return@filter false

            // Accept untagged editions that carry explicit Turkish ISBN/publisher,
            // or Turkish diacritics on an untagged work (covers Murat Ekşi, Beyza Alkoç, etc.)
            edHasTurkishIsbn ||
                edHasTurkishPub ||
                (workHasNoForeignLang && (workHasTurkishIsbn || workHasTurkishPublisher || hasTurkishDiacritics(edTitle)))
        }

        // Prefer the newest Turkish edition with a cover image and Turkish ISBN prefix
        val bestTurkishEdition = turkishEditions.maxByOrNull { ed ->
            var score = 0
            if (ed.language?.any { it.equals("tur", ignoreCase = true) } == true) score += 6
            if (ed.coverId != null) score += 12
            if (ed.isbn?.any { isTurkishIsbn(it) } == true) score += 5
            if (ed.publisher?.any { isTurkishPublisher(it) } == true) score += 4
            if (hasTurkishDiacritics(ed.title.orEmpty())) score += 4
            if (ed.numberOfPages != null && ed.numberOfPages > 0) score += 2
            val latestEdYear = ed.publishYear?.maxOrNull() ?: 0
            if (latestEdYear >= 2020) score += 14
            else if (latestEdYear >= 2015) score += 9
            else if (latestEdYear >= 2010) score += 5
            score
        }

        val authors = doc.authorName
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.take(3)
            ?.joinToString(", ")
            .orEmpty()
            .ifBlank { "Bilinmeyen Yazar" }

        val workIsTurkishOnly = doc.language?.isNotEmpty() == true &&
            doc.language.any { it.equals("tur", ignoreCase = true) } &&
            doc.language.all { it.equals("tur", ignoreCase = true) || it.equals("und", ignoreCase = true) }
        val workIsTurkish = doc.language?.any { it.equals("tur", ignoreCase = true) } == true
        val docTitleTrimmed = doc.title?.trim().orEmpty()
        val workHasNonTurkishIsbn = doc.isbn?.any { it.filter(Char::isDigit).length in 10..13 && !isTurkishIsbn(it) } == true
        val workIsUntaggedTurkish = workHasNoForeignLang && (
            workHasTurkishIsbn ||
                workHasTurkishPublisher ||
                hasTurkishDiacritics(docTitleTrimmed) ||
                (!workHasNonTurkishIsbn && hasTurkishDiacritics(authors) && !hasEnglishTitleMarkers(docTitleTrimmed))
            )
        val workIsMistaggedTurkish = (workHasTurkishIsbn && workHasTurkishPublisher && !hasEnglishTitleMarkers(docTitleTrimmed)) ||
            (hasTurkishDiacritics(docTitleTrimmed) && (workHasTurkishIsbn || workHasTurkishPublisher))

        val canUseWorkTitle = docTitleTrimmed.isNotEmpty() &&
            !isExcludedEditionTitle(docTitleTrimmed) &&
            (workIsTurkishOnly ||
                (workIsTurkish && hasTurkishDiacritics(docTitleTrimmed)) ||
                workIsUntaggedTurkish ||
                workIsMistaggedTurkish)

        var resolvedAsGlobal = false
        val resolvedTitle = when {
            bestTurkishEdition != null -> bestTurkishEdition.title?.trim().orEmpty()
            canUseWorkTitle -> docTitleTrimmed
            allowFallbackNonTurkish && docTitleTrimmed.isNotEmpty() -> {
                resolvedAsGlobal = true
                docTitleTrimmed
            }
            else -> return null
        }

        if (resolvedTitle.isEmpty()) return null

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
        val resolvedPublisher = bestTurkishEdition?.publisher?.firstOrNull { isTurkishPublisher(it) }
            ?: bestTurkishEdition?.publisher?.firstOrNull()
            ?: doc.publisher?.firstOrNull { isTurkishPublisher(it) }
            ?: doc.publisher?.firstOrNull()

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
            sourceLabel = if (resolvedAsGlobal) "Global Katalog" else "Türkçe Baskı",
            publisher = resolvedPublisher?.trim()?.take(120),
        )
    }

    private fun mapAppleBookIfTurkish(
        item: AppleBookItem,
        allowWithoutDiacritics: Boolean = false,
    ): CatalogBook? {
        val trackId = item.trackId ?: return null
        val title = item.trackName?.trim().orEmpty()
        if (title.isEmpty()) return null
        if (!allowWithoutDiacritics && isExcludedEditionTitle(title)) return null

        val authorRaw = item.artistName?.trim().orEmpty()
        val descRaw = item.description?.let { cleanDescription(it) }?.takeIf { it.isNotBlank() }
        val descLooksEnglish = descRaw != null && isMostlyEnglishText(descRaw)
        val titleLooksEnglish = hasEnglishTitleMarkers(title)
        val looksTurkish = hasTurkishDiacritics(title) ||
            (descRaw != null && hasTurkishDiacritics(descRaw) && !descLooksEnglish) ||
            (hasTurkishDiacritics(authorRaw) && !descLooksEnglish && !titleLooksEnglish) ||
            (descRaw != null && hasTurkishWords(descRaw) && !descLooksEnglish && !titleLooksEnglish)

        if (!allowWithoutDiacritics && !looksTurkish) {
            return null
        }

        val author = authorRaw.ifBlank { "Bilinmeyen Yazar" }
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
            description = if (allowWithoutDiacritics && !looksTurkish) {
                descRaw
            } else {
                descRaw?.takeIf { hasTurkishDiacritics(it) || !isMostlyEnglishText(it) }
            },
            sourceLabel = if (looksTurkish) "Türkçe E-Kitap" else "Global Katalog",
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

        val descRaw = info.description?.let { cleanDescription(it) }?.takeIf { it.isNotBlank() }
        val descIsTurkish = descRaw != null &&
            !isMostlyEnglishText(descRaw) &&
            (hasTurkishDiacritics(descRaw) || hasTurkishWords(descRaw))
        val hasTurkishIsbn = identifiers.any { isTurkishIsbn(it) }
        val hasTurkishPub = info.publisher?.let { isTurkishPublisher(it) } == true

        val langIsTurkish = info.language?.equals("tr", ignoreCase = true) == true
        val langMissing = info.language.isNullOrBlank() || info.language.equals("und", ignoreCase = true)
        val hasTurkishSignal = hasTurkishIsbn ||
            hasTurkishPub ||
            hasTurkishDiacritics(title) ||
            descIsTurkish
        val mistaggedTurkish = (hasTurkishIsbn && (hasTurkishPub || hasTurkishDiacritics(title) || descIsTurkish)) ||
            (hasTurkishPub && (hasTurkishDiacritics(title) || descIsTurkish))
        val isTurkishMatch = langIsTurkish || (langMissing && hasTurkishSignal) || mistaggedTurkish

        if (!allowFallbackNonTurkish && !isTurkishMatch) {
            return null
        }

        val authors = info.authors
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.take(3)
            ?.joinToString(", ")
            .orEmpty()
            .ifBlank { "Bilinmeyen Yazar" }

        val coverUrl = GoogleBooksApi.bestCoverUrl(info.imageLinks)
        val thumbUrl = GoogleBooksApi.normalizeCoverUrl(
            info.imageLinks?.smallThumbnail ?: info.imageLinks?.thumbnail
        ) ?: coverUrl
        val publishYear = info.publishedDate?.take(4)?.toIntOrNull()?.takeIf { it in 1000..2100 }
        val resolvedDesc = if (allowFallbackNonTurkish && !isTurkishMatch) {
            descRaw
        } else {
            descRaw?.takeIf { hasTurkishDiacritics(it) || !isMostlyEnglishText(it) }
        }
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
            description = resolvedDesc,
            isbn = preferredIsbn,
            sourceLabel = if (isTurkishMatch) "Türkçe Baskı" else "Global Katalog",
            publisher = info.publisher?.trim()?.take(120)?.takeIf { it.isNotBlank() },
        )
    }

    suspend fun fetchWorkMetadata(bookId: String): Result<WorkMetadata> = withContext(Dispatchers.IO) {
        try {
            val cleanId = sanitizeBookId(bookId)
            if (cleanId.startsWith("ab_") || cleanId.startsWith("gb_") || cleanId.startsWith("ai_")) {
                return@withContext Result.success(WorkMetadata())
            }
            val bodyString = api.getWorkDetailsRaw(cleanId).use { it.string() }
            val json = JSONObject(bodyString)

            val rawDesc = json.opt("description")
            val rawDescValue: String? = when (rawDesc) {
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

    private fun foldTurkishToAscii(text: String): String {
        val sb = StringBuilder(text.length)
        for (ch in text) {
            sb.append(
                when (ch) {
                    'ç' -> 'c'
                    'Ç' -> 'C'
                    'ğ' -> 'g'
                    'Ğ' -> 'G'
                    'ı' -> 'i'
                    'İ' -> 'I'
                    'ö' -> 'o'
                    'Ö' -> 'O'
                    'ş' -> 's'
                    'Ş' -> 'S'
                    'ü' -> 'u'
                    'Ü' -> 'U'
                    else -> ch
                }
            )
        }
        return sb.toString()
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

    private fun hasEnglishTitleMarkers(title: String): Boolean {
        if (hasTurkishDiacritics(title)) return false
        val lower = " ${title.lowercase(Locale.ROOT)} "
        return lower.startsWith(" the ") ||
            lower.contains(" of the ") ||
            lower.contains(" and the ") ||
            lower.contains(" in the ") ||
            lower.contains(" to the ") ||
            isMostlyEnglishText(title)
    }

    private fun hasTurkishWords(text: String): Boolean {
        val lower = " ${text.lowercase(TR_LOCALE)} "
        val trHints = listOf(
            " bir ", " ve ", " ile ", " bu ", " ama ", " olan ", " kadar ",
            " roman", " kitap", " hikaye", " yazar", " hayat", " yeni ", " ilk ",
        )
        return trHints.count { lower.contains(it) } >= 2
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

    suspend fun findAlternativeCovers(title: String, author: String): List<CoverCandidate> = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        val cleanAuthor = author.substringBefore(",").trim().takeIf { it != "Bilinmeyen Yazar" }.orEmpty()
        val query = listOf(cleanTitle, cleanAuthor).filter { it.isNotBlank() }.joinToString(" ")
        if (query.isBlank()) return@withContext emptyList()

        coroutineScope {
            val appleDeferred = async {
                runCatching {
                    appleBooksApi.searchBooks(term = query, country = "tr", lang = "tr_tr", limit = 10).results
                        .mapNotNull { item ->
                            val raw = item.artworkUrl100?.trim() ?: return@mapNotNull null
                            val hiRes = raw
                                .replace("100x100bb", "600x600bb")
                                .replace("http://", "https://")
                            val year = item.releaseDate?.take(4)?.toIntOrNull()
                            CoverCandidate(
                                url = hiRes,
                                label = year?.let { "Apple • $it" } ?: "Apple Books",
                            )
                        }
                }.getOrDefault(emptyList())
            }
            val googleDeferred = async {
                runCatching {
                    googleBooksApi.searchVolumes(query = query, langRestrict = "tr", maxResults = 12, startIndex = 0)
                        .items.orEmpty()
                        .mapNotNull { item ->
                            val info = item.volumeInfo ?: return@mapNotNull null
                            val img = (info.imageLinks?.thumbnail ?: info.imageLinks?.smallThumbnail)
                                ?.replace("http://", "https://")
                                ?.replace("&edge=curl", "")
                                ?: return@mapNotNull null
                            val year = info.publishedDate?.take(4)?.toIntOrNull()
                            CoverCandidate(
                                url = img,
                                label = year?.let { "Google • $it" } ?: "Google Books",
                            )
                        }
                }.getOrDefault(emptyList())
            }
            val olDeferred = async {
                runCatching {
                    api.searchBooks(query = query, page = 1, limit = 8, sort = null, lang = "tr").docs
                        .mapNotNull { doc ->
                            val coverId = doc.coverId ?: return@mapNotNull null
                            val url = "https://covers.openlibrary.org/b/id/$coverId-L.jpg?default=false"
                            CoverCandidate(
                                url = url,
                                label = doc.firstPublishYear?.let { "OL • $it" } ?: "Open Library",
                            )
                        }
                }.getOrDefault(emptyList())
            }

            (appleDeferred.await() + googleDeferred.await() + olDeferred.await())
                .filter { it.url.startsWith("https://") }
                .distinctBy { it.url }
                .take(15)
        }
    }

    private companion object {
        const val CACHE_TTL_MS = 5 * 60 * 1000L
        const val MAX_CACHE_ENTRIES = 40
        val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")
        val TURKISH_CHARS = setOf('ç', 'ğ', 'ı', 'İ', 'ö', 'ş', 'ü', 'Ç', 'Ğ', 'Ö', 'Ş', 'Ü')
        val TURKISH_PUBLISHER_HINTS = listOf(
            "yayin", "yayn", "kitap", "kitabevi", "basim", "nesriyat", "kultur", "matbaa",
            "epsilon", "indigo", "ndigo", "yapi kredi", "is bankasi", "iletisim", "letiim",
            "dogan", "doan", "ithaki", "pegasus", "everest", "kronik", "metis", "remzi",
            "destek", "nemesis", "kirmizi kedi", "marti", "ephesus", "koridor", "artemis",
            "yabanci", "eksik parca", "ayrinti", "tudem", "kara karga", "turkiye", "istanbul",
            "ankara", "can yay", "can sanat", "sel yay", "alfa bas", "alfa yay", "parodi",
            "olympia", "olimpos", "dokuz yay", "ren kitap", "muptela", "portakal", "arkadya",
            "timas", "kapi yay", "april yay", "inkilap", "altin kitap", "panama yay",
            "lopus", "profil", "otuken", "ketebe", "albaraka", "buyulu fener", "monokl",
            "domingo", "athica", "komik seyler", "gerekli seyler", "yediveren", "yeditepe",
            "yakamoz", "turkuvaz", "hayykitap", "kolektif", "kuraldisi", "say yay",
            "siren yay", "notos", "dedalus", "kafka kitap", "pena yay", "agapi",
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

        private val YEAR_REGEX = Regex("\\b(19|20)\\d{2}\\b")
        private val COVER_STOP_WORDS = setOf(
            "the", "and", "for", "with", "from", "cilt", "baski", "kitap", "roman", "serisi",
        )
    }
}
