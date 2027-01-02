package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CatalogBook
import com.example.data.model.DefaultExploreCategories
import com.example.data.model.ExploreCategory
import com.example.data.model.SearchFilters
import com.example.data.model.SearchLanguageFilter
import com.example.data.model.TurkishPublisher
import com.example.data.remote.CatalogRepository
import com.example.data.remote.WorkMetadata
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ExploreUiState(
    val searchQuery: String = "",
    val selectedCategory: ExploreCategory = DefaultExploreCategories.first(),
    val activePublisher: TurkishPublisher? = null,
    val searchFilters: SearchFilters = SearchFilters(),
    val books: List<CatalogBook> = emptyList(),
    val worldSpotlight: List<CatalogBook> = emptyList(),
    val turkishSpotlight: List<CatalogBook> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isSpotlightLoading: Boolean = false,
    val isLookingUpIsbn: Boolean = false,
    val hasMore: Boolean = false,
    val currentPage: Int = 1,
    val totalFound: Int = 0,
    val errorMessage: String? = null,
    val isSearchMode: Boolean = false,
    val sourcesUsed: List<String> = emptyList(),
    val usedGlobalFallback: Boolean = false,
    val workMetadataCache: Map<String, WorkMetadata> = emptyMap(),
)

class ExploreViewModel(
    private val catalogRepository: CatalogRepository = CatalogRepository(),
    private val communityCatalogSearcher: suspend (String) -> List<CatalogBook> = { emptyList() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var coverModernizeJob: Job? = null

    init {
        loadCategory(DefaultExploreCategories.first())
        loadWorldSpotlight()
        loadTurkishSpotlight()
    }

    private fun loadWorldSpotlight() {
        viewModelScope.launch {
            delay(250L)
            catalogRepository.searchBooks(
                query = "author:\"Jack London\" OR author:\"J. K. Rowling\" OR author:\"Stefan Zweig\" OR author:\"Agatha Christie\" OR author:\"Franz Kafka\" OR author:\"George Orwell\" OR author:\"Leo Tolstoy\" OR author:\"Stephen King\" OR author:\"Victor Hugo\"",
                page = 1,
                limit = 16,
                sortOverride = "readinglog",
                googleQueryOverride = "Harry Potter 1984 Hayvan Çiftliği Satranç Suç ve Ceza Dönüşüm",
            ).onSuccess { result ->
                val initial = result.books.filter { b -> b.coverUrl != null }.ifEmpty { result.books }
                _uiState.update { it.copy(worldSpotlight = initial) }
                if (initial.isNotEmpty()) {
                    val modernized = catalogRepository.enrichBooksWithLatestCovers(
                        books = initial,
                        forceModernizeOldCovers = true,
                        maxBooksToEnrich = 8,
                    )
                    _uiState.update { it.copy(worldSpotlight = modernized) }
                }
            }
        }
    }

    private fun loadTurkishSpotlight() {
        viewModelScope.launch {
            delay(500L)
            _uiState.update { it.copy(isSpotlightLoading = true) }
            catalogRepository.searchBooks(
                query = "subject:\"Turkish fiction\" OR author:\"Orhan Pamuk\" OR author:\"Sabahattin Ali\" OR author:\"Yaşar Kemal\" OR author:\"Ahmet Hamdi Tanpınar\"",
                page = 1,
                limit = 12,
                sortOverride = "readinglog",
                googleQueryOverride = "Kürk Mantolu Madonna Tutunamayanlar İnce Memed Saatleri Ayarlama Enstitüsü Beyaz Kale",
            ).onSuccess { result ->
                val initial = result.books.filter { b -> b.coverUrl != null }.ifEmpty { result.books }
                _uiState.update {
                    it.copy(
                        turkishSpotlight = initial,
                        isSpotlightLoading = false,
                    )
                }
                if (initial.isNotEmpty()) {
                    val modernized = catalogRepository.enrichBooksWithLatestCovers(
                        books = initial,
                        forceModernizeOldCovers = true,
                        maxBooksToEnrich = 8,
                    )
                    _uiState.update { it.copy(turkishSpotlight = modernized) }
                }
            }.onFailure {
                _uiState.update { it.copy(isSpotlightLoading = false) }
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        val currentPub = _uiState.value.activePublisher
        _uiState.update {
            it.copy(
                searchQuery = newQuery,
                isSearchMode = newQuery.isNotBlank() && currentPub == null,
            )
        }
        searchJob?.cancel()
        if (currentPub != null) {
            if (newQuery.isBlank()) {
                loadPublisher(currentPub, subQuery = "")
                return
            }
            if (newQuery.trim().length < 2) return
            searchJob = viewModelScope.launch {
                delay(450L)
                executePublisherSearch(publisher = currentPub, subQuery = newQuery, page = 1, append = false)
            }
            return
        }
        if (newQuery.isBlank()) {
            loadCategory(_uiState.value.selectedCategory)
            return
        }
        if (newQuery.trim().length < 2) return
        searchJob = viewModelScope.launch {
            delay(550L)
            executeSearch(query = newQuery, page = 1, append = false)
        }
    }

    fun submitSearchNow() {
        val currentPub = _uiState.value.activePublisher
        val query = _uiState.value.searchQuery.trim()
        searchJob?.cancel()
        if (currentPub != null) {
            searchJob = viewModelScope.launch {
                executePublisherSearch(publisher = currentPub, subQuery = query, page = 1, append = false)
            }
            return
        }
        if (query.isEmpty()) {
            _uiState.update { it.copy(isSearchMode = false) }
            loadCategory(_uiState.value.selectedCategory)
        } else {
            _uiState.update { it.copy(isSearchMode = true) }
            searchJob = viewModelScope.launch {
                executeSearch(query = query, page = 1, append = false)
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        val currentPub = _uiState.value.activePublisher
        _uiState.update {
            it.copy(
                searchQuery = "",
                isSearchMode = false,
                usedGlobalFallback = false,
            )
        }
        if (currentPub != null) {
            loadPublisher(currentPub, subQuery = "")
        } else {
            loadCategory(_uiState.value.selectedCategory)
        }
    }

    fun selectPublisher(publisher: TurkishPublisher) {
        if (_uiState.value.activePublisher == publisher && _uiState.value.searchQuery.isBlank()) {
            clearPublisher()
            return
        }
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                activePublisher = publisher,
                searchQuery = "",
                isSearchMode = false,
                usedGlobalFallback = false,
            )
        }
        loadPublisher(publisher, subQuery = "")
    }

    fun clearPublisher() {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                activePublisher = null,
                searchQuery = "",
                isSearchMode = false,
                usedGlobalFallback = false,
            )
        }
        loadCategory(_uiState.value.selectedCategory)
    }

    fun selectCategory(category: ExploreCategory) {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                selectedCategory = category,
                activePublisher = null,
                searchQuery = "",
                isSearchMode = false,
                usedGlobalFallback = false,
            )
        }
        loadCategory(category)
    }

    fun toggleLanguageScope() {
        val current = _uiState.value.searchFilters
        val nextLang = if (current.language == SearchLanguageFilter.TURKISH) {
            SearchLanguageFilter.ALL
        } else {
            SearchLanguageFilter.TURKISH
        }
        updateFilters(current.copy(language = nextLang))
    }

    fun switchToGlobalSearch() {
        val current = _uiState.value.searchFilters
        if (current.language == SearchLanguageFilter.ALL) return
        updateFilters(current.copy(language = SearchLanguageFilter.ALL))
    }

    fun refresh() {
        val state = _uiState.value
        val activePub = state.activePublisher
        if (activePub != null) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                executePublisherSearch(publisher = activePub, subQuery = state.searchQuery, page = 1, append = false)
            }
        } else if (state.isSearchMode && state.searchQuery.isNotBlank()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                executeSearch(query = state.searchQuery, page = 1, append = false)
            }
        } else {
            loadCategory(state.selectedCategory)
            if (state.worldSpotlight.isEmpty()) {
                loadWorldSpotlight()
            }
            if (state.turkishSpotlight.isEmpty()) {
                loadTurkishSpotlight()
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoading || state.isLoadingMore || !state.hasMore) return
        val activePub = state.activePublisher
        if (activePub != null) {
            viewModelScope.launch {
                executePublisherSearch(
                    publisher = activePub,
                    subQuery = state.searchQuery,
                    page = state.currentPage + 1,
                    append = true,
                )
            }
            return
        }
        val activeQuery = if (state.isSearchMode) state.searchQuery else state.selectedCategory.query
        val sortOverride = if (state.isSearchMode) null else state.selectedCategory.sort
        val googleOverride = if (state.isSearchMode) null else state.selectedCategory.googleQuery
        if (activeQuery.isBlank()) return
        viewModelScope.launch {
            executeSearch(
                query = activeQuery,
                page = state.currentPage + 1,
                append = true,
                sortOverride = sortOverride,
                googleQueryOverride = googleOverride,
            )
        }
    }

    fun fetchMetadataIfNeeded(bookId: String) {
        if (bookId.startsWith("ab_") ||
            bookId.startsWith("gb_") ||
            bookId.startsWith("wp_") ||
            bookId.startsWith("cm_") ||
            bookId.startsWith("pub_") ||
            bookId.startsWith("manual_") ||
            _uiState.value.workMetadataCache.containsKey(bookId)
        ) return
        viewModelScope.launch {
            catalogRepository.fetchWorkMetadata(bookId)
                .onSuccess { meta ->
                    _uiState.update {
                        it.copy(workMetadataCache = it.workMetadataCache + (bookId to meta))
                    }
                }
        }
    }

    fun updateFilters(newFilters: SearchFilters) {
        _uiState.update { it.copy(searchFilters = newFilters) }
        refresh()
    }

    fun resetFilters() {
        _uiState.update { it.copy(searchFilters = SearchFilters()) }
        refresh()
    }

    fun lookupIsbn(
        isbn: String,
        onFound: (CatalogBook) -> Unit,
        onNotFound: (String) -> Unit,
    ) {
        val cleaned = isbn.filter { it.isDigit() || it == 'X' || it == 'x' }.uppercase()
        if (cleaned.length < 8) {
            onNotFound("Geçerli bir ISBN numarası okunamadı.")
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLookingUpIsbn = true) }
            val communityHit = runCatching { communityCatalogSearcher(cleaned).firstOrNull() }.getOrNull()
            if (communityHit != null) {
                _uiState.update { it.copy(isLookingUpIsbn = false) }
                onFound(communityHit)
                return@launch
            }
            catalogRepository.findBookByIsbn(cleaned)
                .onSuccess { book ->
                    _uiState.update { it.copy(isLookingUpIsbn = false) }
                    if (book != null) {
                        onFound(book)
                    } else {
                        onNotFound("ISBN ($cleaned) için kitap bulunamadı. Linkle veya manuel ekleyebilirsiniz.")
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLookingUpIsbn = false) }
                    onNotFound("İnternet bağlantısı kurulamadı. Tekrar deneyin.")
                }
        }
    }

    private fun loadCategory(category: ExploreCategory) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executeSearch(
                query = category.query,
                page = 1,
                append = false,
                sortOverride = category.sort,
                googleQueryOverride = category.googleQuery,
            )
        }
    }

    private fun loadPublisher(publisher: TurkishPublisher, subQuery: String) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            executePublisherSearch(
                publisher = publisher,
                subQuery = subQuery,
                page = 1,
                append = false,
            )
        }
    }

    private suspend fun executePublisherSearch(
        publisher: TurkishPublisher,
        subQuery: String,
        page: Int,
        append: Boolean,
    ) {
        val activeFilters = _uiState.value.searchFilters
        _uiState.update {
            if (append) it.copy(isLoadingMore = true, errorMessage = null)
            else it.copy(isLoading = true, errorMessage = null, usedGlobalFallback = false)
        }

        catalogRepository.searchPublisherBooks(
            publisher = publisher,
            subQuery = subQuery,
            page = page,
            limit = 24,
            filters = activeFilters,
        ).onSuccess { result ->
            _uiState.update { prev ->
                val merged = if (append) {
                    (prev.books + result.books).distinctBy { it.bookId }
                } else {
                    result.books
                }
                prev.copy(
                    books = merged,
                    totalFound = maxOf(result.totalFound, merged.size),
                    hasMore = result.hasMore,
                    currentPage = page,
                    sourcesUsed = if (append) (prev.sourcesUsed + result.sourcesUsed).distinct() else result.sourcesUsed,
                    usedGlobalFallback = false,
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = null,
                )
            }
            if (!append && result.books.isNotEmpty()) {
                val snapshotIds = result.books.map { it.bookId }
                coverModernizeJob?.cancel()
                coverModernizeJob = viewModelScope.launch {
                    val modernized = catalogRepository.enrichBooksWithLatestCovers(
                        books = result.books,
                        forceModernizeOldCovers = false,
                        maxBooksToEnrich = 12,
                    )
                    _uiState.update { current ->
                        if (current.books.take(snapshotIds.size).map { it.bookId } == snapshotIds) {
                            val byId = modernized.associateBy { it.bookId }
                            current.copy(books = current.books.map { byId[it.bookId] ?: it })
                        } else {
                            current
                        }
                    }
                }
            }
        }.onFailure {
            _uiState.update { prev ->
                prev.copy(
                    isLoading = false,
                    isLoadingMore = false,
                    errorMessage = "${publisher.displayName} kataloğu yüklenemedi. Lütfen tekrar deneyin.",
                )
            }
        }
    }

    private suspend fun executeSearch(
        query: String,
        page: Int,
        append: Boolean,
        sortOverride: String? = null,
        googleQueryOverride: String? = null,
    ) {
        val activeFilters = _uiState.value.searchFilters
        val isSearchMode = _uiState.value.isSearchMode
        _uiState.update {
            if (append) it.copy(isLoadingMore = true, errorMessage = null)
            else it.copy(isLoading = true, errorMessage = null, usedGlobalFallback = false)
        }

        val (catalogResult, communityMatches) = coroutineScope {
            val catalogDeferred = async {
                catalogRepository.searchBooks(
                    query = query,
                    page = page,
                    limit = 20,
                    filters = activeFilters,
                    sortOverride = sortOverride,
                    googleQueryOverride = googleQueryOverride,
                )
            }
            val communityDeferred = if (!append && isSearchMode && query.trim().length >= 2) {
                async { runCatching { communityCatalogSearcher(query.trim()) }.getOrDefault(emptyList()) }
            } else {
                null
            }
            catalogDeferred.await() to (communityDeferred?.await().orEmpty())
        }

        catalogResult
            .onSuccess { result ->
                val combinedBooks = if (!append && communityMatches.isNotEmpty()) {
                    val seenKeys = communityMatches.map {
                        "${it.title.trim().lowercase()}|${it.author.substringBefore(",").trim().lowercase()}"
                    }.toSet()
                    communityMatches + result.books.filterNot {
                        "${it.title.trim().lowercase()}|${it.author.substringBefore(",").trim().lowercase()}" in seenKeys
                    }
                } else {
                    result.books
                }
                val combinedSources = buildList {
                    if (communityMatches.isNotEmpty()) add("Topluluk")
                    addAll(result.sourcesUsed)
                }.distinct()

                _uiState.update { prev ->
                    val merged = if (append) {
                        (prev.books + combinedBooks).distinctBy { it.bookId }
                    } else {
                        combinedBooks
                    }
                    prev.copy(
                        books = merged,
                        totalFound = maxOf(result.totalFound, merged.size),
                        hasMore = result.hasMore,
                        currentPage = page,
                        sourcesUsed = if (append) (prev.sourcesUsed + combinedSources).distinct() else combinedSources,
                        usedGlobalFallback = if (append) prev.usedGlobalFallback else result.usedGlobalFallback,
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = null,
                    )
                }
                if (!append && combinedBooks.isNotEmpty()) {
                    val snapshotIds = combinedBooks.map { it.bookId }
                    coverModernizeJob?.cancel()
                    coverModernizeJob = viewModelScope.launch {
                        val modernized = catalogRepository.enrichBooksWithLatestCovers(
                            books = combinedBooks,
                            forceModernizeOldCovers = true,
                            maxBooksToEnrich = 8,
                        )
                        _uiState.update { current ->
                            if (current.books.take(snapshotIds.size).map { it.bookId } == snapshotIds) {
                                val byId = modernized.associateBy { it.bookId }
                                current.copy(books = current.books.map { byId[it.bookId] ?: it })
                            } else {
                                current
                            }
                        }
                    }
                }
            }
            .onFailure {
                if (!append && communityMatches.isNotEmpty()) {
                    _uiState.update { prev ->
                        prev.copy(
                            books = communityMatches,
                            totalFound = communityMatches.size,
                            hasMore = false,
                            currentPage = 1,
                            sourcesUsed = listOf("Topluluk"),
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = null,
                        )
                    }
                } else {
                    _uiState.update { prev ->
                        prev.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            errorMessage = "İnternet bağlantısı kurulamadı. Lütfen tekrar deneyin.",
                        )
                    }
                }
            }
    }
}
