package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.LibraryRepository
import com.example.data.model.BookQuote
import com.example.data.model.BookReview
import com.example.data.model.CatalogBook
import com.example.data.model.ListColorKey
import com.example.data.model.QuoteThemeKey
import com.example.data.model.ReadingList
import com.example.data.model.ReadingSession
import com.example.data.model.ReadingStatus
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.data.model.UserProfile
import com.example.data.model.sanitizeBookId
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userPhotoUrl: String?,
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Profil yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val booksState: StateFlow<UiState<List<UserBook>>> = repository.observeUserBooks(currentUserId)
        .map<List<UserBook>, UiState<List<UserBook>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing books", root)
            emit(UiState.Error(root.message ?: "Kitaplık yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val readingListsState: StateFlow<UiState<List<ReadingList>>> = repository.observeReadingLists(currentUserId)
        .map<List<ReadingList>, UiState<List<ReadingList>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing reading lists", root)
            emit(UiState.Error(root.message ?: "Okuma listeleri yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val myReviewsState: StateFlow<UiState<List<BookReview>>> = repository.observeMyReviews(currentUserId)
        .map<List<BookReview>, UiState<List<BookReview>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing my reviews", root)
            emit(UiState.Error(root.message ?: "Yorumlarınız yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val quotesState: StateFlow<UiState<List<BookQuote>>> = repository.observeQuotes(currentUserId)
        .map<List<BookQuote>, UiState<List<BookQuote>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing quotes", root)
            emit(UiState.Error(root.message ?: "Alıntılar yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val sessionsState: StateFlow<UiState<List<ReadingSession>>> = repository.observeReadingSessions(currentUserId)
        .map<List<ReadingSession>, UiState<List<ReadingSession>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing reading sessions", root)
            emit(UiState.Error(root.message ?: "Okuma oturumları yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _activeBookReviewsState = MutableStateFlow<UiState<List<BookReview>>>(UiState.Loading)
    val activeBookReviewsState: StateFlow<UiState<List<BookReview>>> = _activeBookReviewsState.asStateFlow()
    private var reviewsJob: Job? = null
    private var observingBookId: String? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = userDisplayName.ifBlank { "Okur" },
                photoUrl = userPhotoUrl,
            )
        }
    }

    fun observeReviewsForBook(bookId: String) {
        val cleanId = sanitizeBookId(bookId)
        if (observingBookId == cleanId && reviewsJob?.isActive == true) return
        observingBookId = cleanId
        reviewsJob?.cancel()
        _activeBookReviewsState.value = UiState.Loading
        reviewsJob = viewModelScope.launch {
            repository.observeBookReviews(currentUserId, cleanId)
                .map<List<BookReview>, UiState<List<BookReview>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreErrorOrThrow(error)
                    Log.w(TAG, "Error observing book reviews", root)
                    emit(UiState.Error(root.message ?: "Kitap yorumları yüklenemedi."))
                }
                .collect { state ->
                    _activeBookReviewsState.value = state
                }
        }
    }

    fun findUserBook(bookId: String): UserBook? {
        val cleanId = sanitizeBookId(bookId)
        val current = (booksState.value as? UiState.Success)?.data ?: return null
        return current.firstOrNull { it.bookId == cleanId || it.id == cleanId }
    }

    fun setBookStatus(book: CatalogBook, status: ReadingStatus) {
        val existing = findUserBook(book.bookId)
        viewModelScope.launch {
            repository.upsertBookStatus(book, status, existing)
                .onSuccess {
                    _messages.tryEmit("“${book.title.take(28)}” → ${status.labelTr}")
                }
                .onFailure {
                    _messages.tryEmit("Kaydedilirken bir hata oluştu.")
                }
        }
    }

    fun setBookRating(book: CatalogBook, rating: Int) {
        val existing = findUserBook(book.bookId)
        viewModelScope.launch {
            repository.updateBookRating(book, rating, existing)
                .onSuccess {
                    val text = if (rating > 0) "Puanınız kaydedildi: $rating/5" else "Puan kaldırıldı"
                    _messages.tryEmit(text)
                }
                .onFailure {
                    _messages.tryEmit("Puan kaydedilemedi.")
                }
        }
    }

    fun toggleFavorite(book: CatalogBook) {
        val existing = findUserBook(book.bookId)
        val next = !(existing?.favorite ?: false)
        viewModelScope.launch {
            repository.toggleBookFavorite(book, next, existing)
                .onSuccess {
                    _messages.tryEmit(if (next) "Favorilere eklendi" else "Favorilerden çıkarıldı")
                }
                .onFailure {
                    _messages.tryEmit("Favori güncellenemedi.")
                }
        }
    }

    fun updateProgress(bookId: String, currentPage: Int, totalPages: Int?) {
        viewModelScope.launch {
            repository.updateBookProgress(bookId, currentPage, totalPages)
                .onSuccess {
                    _messages.tryEmit("Okuma ilerlemeniz güncellendi.")
                }
                .onFailure {
                    _messages.tryEmit("İlerleme kaydedilemedi.")
                }
        }
    }

    fun saveNotes(bookId: String, notes: String) {
        viewModelScope.launch {
            repository.updateBookNotes(bookId, notes)
                .onSuccess {
                    _messages.tryEmit("Notlarınız kaydedildi.")
                }
                .onFailure {
                    _messages.tryEmit("Notlar kaydedilemedi.")
                }
        }
    }

    fun removeBook(bookId: String) {
        viewModelScope.launch {
            repository.removeBookFromShelf(bookId)
                .onSuccess {
                    _messages.tryEmit("Kitap kitaplığınızdan kaldırıldı.")
                }
                .onFailure {
                    _messages.tryEmit("Kitap kaldırılamadı.")
                }
        }
    }

    fun createList(name: String, description: String, colorKey: ListColorKey) {
        viewModelScope.launch {
            repository.createReadingList(name, description, colorKey)
                .onSuccess {
                    _messages.tryEmit("“${name.trim().take(28)}” listesi oluşturuldu.")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Liste oluşturulamadı.")
                }
        }
    }

    fun updateList(listId: String, name: String, description: String, colorKey: ListColorKey) {
        viewModelScope.launch {
            repository.updateReadingList(listId, name, description, colorKey)
                .onSuccess {
                    _messages.tryEmit("Liste güncellendi.")
                }
                .onFailure {
                    _messages.tryEmit("Liste güncellenemedi.")
                }
        }
    }

    fun toggleBookInList(list: ReadingList, book: CatalogBook) {
        val existing = findUserBook(book.bookId)
        viewModelScope.launch {
            repository.toggleBookInList(list, book, existing)
                .onSuccess { added ->
                    _messages.tryEmit(
                        if (added) "“${list.name}” listesine eklendi."
                        else "“${list.name}” listesinden çıkarıldı."
                    )
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Liste güncellenemedi.")
                }
        }
    }

    fun deleteList(listId: String) {
        viewModelScope.launch {
            repository.deleteReadingList(listId)
                .onSuccess {
                    _messages.tryEmit("Liste silindi.")
                }
                .onFailure {
                    _messages.tryEmit("Liste silinemedi.")
                }
        }
    }

    fun saveReview(book: CatalogBook, rating: Int, comment: String, spoiler: Boolean) {
        val profileName = (profileState.value as? UiState.Success)?.data?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: userDisplayName.ifBlank { "Okur" }
        val photo = (profileState.value as? UiState.Success)?.data?.photoUrl ?: userPhotoUrl

        viewModelScope.launch {
            repository.saveBookReview(
                book = book,
                authorName = profileName,
                authorPhotoUrl = photo,
                rating = rating,
                comment = comment,
                spoiler = spoiler,
            ).onSuccess {
                // Also sync personal star rating on shelf
                val existing = findUserBook(book.bookId)
                repository.updateBookRating(book, rating, existing)
                _messages.tryEmit("Yorumunuz kaydedildi.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Yorum kaydedilemedi.")
            }
        }
    }

    fun deleteReview(reviewId: String) {
        viewModelScope.launch {
            repository.deleteBookReview(reviewId)
                .onSuccess {
                    _messages.tryEmit("Yorumunuz silindi.")
                }
                .onFailure {
                    _messages.tryEmit("Yorum silinemedi.")
                }
        }
    }

    fun updateReadingGoal(goal: Int) {
        viewModelScope.launch {
            repository.updateReadingGoal(goal)
                .onSuccess {
                    _messages.tryEmit("Yıllık okuma hedefiniz $goal kitap olarak güncellendi.")
                }
                .onFailure {
                    _messages.tryEmit("Hedef güncellenemedi.")
                }
        }
    }

    fun updateDisplayName(name: String) {
        viewModelScope.launch {
            repository.updateDisplayName(name)
                .onSuccess {
                    _messages.tryEmit("Adınız güncellendi.")
                }
                .onFailure {
                    _messages.tryEmit("Ad güncellenemedi.")
                }
        }
    }

    fun addQuote(book: CatalogBook, text: String, pageNumber: Int?, themeKey: QuoteThemeKey) {
        viewModelScope.launch {
            repository.saveQuote(book, text, pageNumber, themeKey)
                .onSuccess {
                    _messages.tryEmit("Alıntınız kaydedildi.")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Alıntı kaydedilemedi.")
                }
        }
    }

    fun updateQuoteTheme(quoteId: String, themeKey: QuoteThemeKey) {
        viewModelScope.launch {
            repository.updateQuoteTheme(quoteId, themeKey)
                .onFailure {
                    _messages.tryEmit("Tema güncellenemedi.")
                }
        }
    }

    fun deleteQuote(quoteId: String) {
        viewModelScope.launch {
            repository.deleteQuote(quoteId)
                .onSuccess {
                    _messages.tryEmit("Alıntı silindi.")
                }
                .onFailure {
                    _messages.tryEmit("Alıntı silinemedi.")
                }
        }
    }

    fun logReadingSession(
        book: CatalogBook,
        durationSeconds: Int,
        newCurrentPage: Int?,
        pagesReadOverride: Int?,
    ) {
        val existing = findUserBook(book.bookId)
        val prevPage = existing?.currentPage?.toInt() ?: 0
        val derivedPagesRead = pagesReadOverride
            ?: if (newCurrentPage != null && newCurrentPage > prevPage) newCurrentPage - prevPage else 0

        viewModelScope.launch {
            repository.logReadingSession(
                bookId = book.bookId,
                bookTitle = book.title,
                durationSeconds = durationSeconds,
                pagesRead = derivedPagesRead.coerceIn(0, 2000),
            ).onSuccess {
                if (newCurrentPage != null && newCurrentPage > 0) {
                    if (existing == null) {
                        repository.upsertBookStatus(book, ReadingStatus.READING, null)
                    }
                    val totalPages = existing?.pageCount?.toInt() ?: book.pageCount
                    repository.updateBookProgress(book.bookId, newCurrentPage, totalPages)
                }
                val mins = ((durationSeconds + 30) / 60).coerceAtLeast(1)
                _messages.tryEmit("$mins dk okuma oturumunuz kaydedildi.")
            }.onFailure {
                _messages.tryEmit("Okuma oturumu kaydedilemedi.")
            }
        }
    }

    private fun unwrapFirestoreErrorOrThrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private companion object {
        const val TAG = "LibraryVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
