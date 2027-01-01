package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CatalogBook
import com.example.data.model.DefaultExploreCategories
import com.example.data.model.ExploreCategory
import com.example.data.remote.CatalogRepository
import com.example.data.remote.WorkMetadata
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import com.example.data.model.SearchFilters

data class ExploreUiState(
    val searchQuery: String = "",
    val selectedCategory: ExploreCategory = DefaultExploreCategories.first(),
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
    val workMetadataCache: Map<String, WorkMetadata> = emptyMap(),
)

class ExploreViewModel(
    private val catalogRepository: CatalogRepository = CatalogRepository(),
) : ViewModel() {

    private val _uiState = MutableStateFlow(ExploreUiState())
    val uiState: StateFlow<ExploreUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        loadCategory(DefaultExploreCategories.first())
        loadWorldSpotlight()
        loadTurkishSpotlight()
    }

    private fun loadWorldSpotlight() {
        viewModelScope.launch {
            catalogRepository.searchBooks(
                query = "author:\"Jack London\" OR author:\"J. K. Rowling\" OR author:\"Stefan Zweig\" OR author:\"Agatha Christie\" OR author:\"Franz Kafka\" OR author:\"George Orwell\" OR author:\"Leo Tolstoy\" OR author:\"Stephen King\" OR author:\"Victor Hugo\"",
                page = 1,
                limit = 16,
                sortOverride = "readinglog",
            ).onSuccess { result ->
                _uiState.update {
                    it.copy(
                        worldSpotlight = result.books.filter { b -> b.coverUrl != null }.ifEmpty { result.books },
                    )
                }
            }
        }
    }

    private fun loadTurkishSpotlight() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSpotlightLoading = true) }
            catalogRepository.searchBooks(
                query = "subject:\"Turkish fiction\" OR author:\"Orhan Pamuk\" OR author:\"Sabahattin Ali\" OR author:\"Yaşar Kemal\" OR author:\"Ahmet Hamdi Tanpınar\"",
                page = 1,
                limit = 12,
                sortOverride = "readinglog",
            ).onSuccess { result ->
                _uiState.update {
                    it.copy(
                        turkishSpotlight = result.books.filter { b -> b.coverUrl != null }.ifEmpty { result.books },
                        isSpotlightLoading = false,
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isSpotlightLoading = false) }
            }
        }
    }

    fun onQueryChange(newQuery: String) {
        _uiState.update {
            it.copy(
                searchQuery = newQuery,
                isSearchMode = newQuery.isNotBlank(),
            )
        }
        searchJob?.cancel()
        if (newQuery.isBlank()) {
            loadCategory(_uiState.value.selectedCategory)
            return
        }
        searchJob = viewModelScope.launch {
            delay(450L)
            executeSearch(query = newQuery, page = 1, append = false)
        }
    }

    fun submitSearchNow() {
        val query = _uiState.value.searchQuery.trim()
        searchJob?.cancel()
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
        _uiState.update { it.copy(searchQuery = "", isSearchMode = false) }
        loadCategory(_uiState.value.selectedCategory)
    }

    fun selectCategory(category: ExploreCategory) {
        searchJob?.cancel()
        _uiState.update {
            it.copy(
                selectedCategory = category,
                searchQuery = "",
                isSearchMode = false,
            )
        }
        loadCategory(category)
    }

    fun refresh() {
        val state = _uiState.value
        if (state.isSearchMode && state.searchQuery.isNotBlank()) {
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
        val activeQuery = if (state.isSearchMode) state.searchQuery else state.selectedCategory.query
        val sortOverride = if (state.isSearchMode) null else state.selectedCategory.sort
        if (activeQuery.isBlank()) return
        viewModelScope.launch {
            executeSearch(
                query = activeQuery,
                page = state.currentPage + 1,
                append = true,
                sortOverride = sortOverride,
            )
        }
    }

    fun fetchMetadataIfNeeded(bookId: String) {
        if (bookId.startsWith("ab_") || bookId.startsWith("gb_") || _uiState.value.workMetadataCache.containsKey(bookId)) return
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
            catalogRepository.findBookByIsbn(cleaned)
                .onSuccess { book ->
                    _uiState.update { it.copy(isLookingUpIsbn = false) }
                    if (book != null) {
                        onFound(book)
                    } else {
                        onNotFound("ISBN ($cleaned) için kitap bulunamadı.")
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
            )
        }
    }

    private suspend fun executeSearch(
        query: String,
        page: Int,
        append: Boolean,
        sortOverride: String? = null,
    ) {
        val activeFilters = _uiState.value.searchFilters
        _uiState.update {
            if (append) it.copy(isLoadingMore = true, errorMessage = null)
            else it.copy(isLoading = true, errorMessage = null)
        }
        catalogRepository.searchBooks(
            query = query,
            page = page,
            limit = 20,
            filters = activeFilters,
            sortOverride = sortOverride,
        )
            .onSuccess { result ->
                _uiState.update { prev ->
                    val merged = if (append) {
                        (prev.books + result.books).distinctBy { it.bookId }
                    } else {
                        result.books
                    }
                    prev.copy(
                        books = merged,
                        totalFound = result.totalFound,
                        hasMore = result.hasMore,
                        currentPage = page,
                        sourcesUsed = if (append) (prev.sourcesUsed + result.sourcesUsed).distinct() else result.sourcesUsed,
                        isLoading = false,
                        isLoadingMore = false,
                        errorMessage = null,
                    )
                }
            }
            .onFailure {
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
