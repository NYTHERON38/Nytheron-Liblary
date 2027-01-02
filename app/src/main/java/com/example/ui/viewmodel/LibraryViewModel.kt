package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.LibraryRepository
import com.example.data.model.BannedUser
import com.example.data.model.BookQuote
import com.example.data.model.BookRecommendation
import com.example.data.model.BookReview
import com.example.data.model.CatalogBook
import com.example.data.model.ClubActivity
import com.example.data.model.ClubActivityType
import com.example.data.model.ClubProfile
import com.example.data.model.ListColorKey
import com.example.data.model.PageReadingNote
import com.example.data.model.QuoteThemeKey
import com.example.data.model.ReadingList
import com.example.data.model.ReadingSession
import com.example.data.model.ReadingStatsSummary
import com.example.data.model.ReadingStatus
import com.example.data.model.StreakMilestone
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.data.model.UserProfile
import com.example.data.model.VocabEntry
import com.example.data.model.WishlistItem
import com.example.data.model.WishlistPriority
import com.example.data.model.sanitizeBookId
import com.example.data.remote.CatalogRepository
import com.example.ui.utils.ImportedCsvBook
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
import java.util.Locale

class LibraryViewModel(
    private val repository: LibraryRepository,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userPhotoUrl: String?,
    private val userEmail: String? = null,
    private val catalogRepository: CatalogRepository = CatalogRepository(),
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

    val myBanState: StateFlow<BannedUser?> = repository.observeMyBanStatus(currentUserId)
        .catch { emit(null) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null,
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

    val readingNotesState: StateFlow<UiState<List<PageReadingNote>>> = repository.observeReadingNotes(currentUserId)
        .map<List<PageReadingNote>, UiState<List<PageReadingNote>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing reading notes", root)
            emit(UiState.Error(root.message ?: "Okuma notları yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val vocabularyState: StateFlow<UiState<List<VocabEntry>>> = repository.observeVocabulary(currentUserId)
        .map<List<VocabEntry>, UiState<List<VocabEntry>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing vocabulary", root)
            emit(UiState.Error(root.message ?: "Kelime defteri yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val wishlistState: StateFlow<UiState<List<WishlistItem>>> = repository.observeWishlist(currentUserId)
        .map<List<WishlistItem>, UiState<List<WishlistItem>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing wishlist", root)
            emit(UiState.Error(root.message ?: "Alınacaklar listesi yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val clubProfilesState: StateFlow<UiState<List<ClubProfile>>> = repository.observeClubProfiles(currentUserId)
        .map<List<ClubProfile>, UiState<List<ClubProfile>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing club profiles", root)
            emit(UiState.Error(root.message ?: "Okuma kulübü profilleri yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val clubActivitiesState: StateFlow<UiState<List<ClubActivity>>> = repository.observeClubActivities(currentUserId)
        .map<List<ClubActivity>, UiState<List<ClubActivity>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing club activities", root)
            emit(UiState.Error(root.message ?: "Kulüp akışı yüklenemedi."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val bookRecommendationsState: StateFlow<UiState<List<BookRecommendation>>> = repository.observeBookRecommendations(currentUserId)
        .map<List<BookRecommendation>, UiState<List<BookRecommendation>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing book recommendations", root)
            emit(UiState.Error(root.message ?: "Kitap önerileri yüklenemedi."))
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
                email = userEmail,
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

    private fun currentReaderDisplayName(): String =
        (profileState.value as? UiState.Success)?.data?.displayName?.takeIf { it.isNotBlank() }
            ?: userDisplayName.ifBlank { "Okur" }

    private fun currentReaderPhotoUrl(): String? =
        (profileState.value as? UiState.Success)?.data?.photoUrl ?: userPhotoUrl

    fun setBookStatus(book: CatalogBook, status: ReadingStatus) {
        val existing = findUserBook(book.bookId)
        viewModelScope.launch {
            repository.upsertBookStatus(book, status, existing)
                .onSuccess {
                    _messages.tryEmit("“${book.title.take(28)}” → ${status.labelTr}")
                    if (status == ReadingStatus.READ && existing?.readingStatus != ReadingStatus.READ) {
                        repository.postClubActivity(
                            userName = currentReaderDisplayName(),
                            userPhotoUrl = currentReaderPhotoUrl(),
                            type = ClubActivityType.FINISHED_BOOK,
                            bookId = book.bookId,
                            bookTitle = book.title,
                            bookAuthor = book.author,
                            coverUrl = existing?.coverUrl ?: book.coverUrl,
                            rating = existing?.rating?.toInt()?.takeIf { it > 0 },
                        )
                    } else if (status == ReadingStatus.READING && existing?.readingStatus != ReadingStatus.READING) {
                        repository.postClubActivity(
                            userName = currentReaderDisplayName(),
                            userPhotoUrl = currentReaderPhotoUrl(),
                            type = ClubActivityType.STARTED_BOOK,
                            bookId = book.bookId,
                            bookTitle = book.title,
                            bookAuthor = book.author,
                            coverUrl = existing?.coverUrl ?: book.coverUrl,
                        )
                    }
                }
                .onFailure {
                    _messages.tryEmit("Kaydedilirken bir hata oluştu.")
                }
        }
    }

    fun setBookRating(book: CatalogBook, rating: Int) =
        setBookHalfStarRating(book, rating.coerceIn(0, 5) * 2)

    fun setBookHalfStarRating(book: CatalogBook, halfSteps: Int) {
        val safeHalf = halfSteps.coerceIn(0, 10)
        val existing = findUserBook(book.bookId)
        viewModelScope.launch {
            repository.updateBookHalfStarRating(book, safeHalf, existing)
                .onSuccess {
                    val label = if (safeHalf % 2 == 0) "${safeHalf / 2}" else String.format(java.util.Locale.forLanguageTag("tr-TR"), "%.1f", safeHalf / 2.0)
                    val text = if (safeHalf > 0) "Puanınız kaydedildi: $label/5" else "Puan kaldırıldı"
                    _messages.tryEmit(text)
                    if (safeHalf >= 1) {
                        val legacyRating = ((safeHalf + 1) / 2).coerceIn(1, 5)
                        repository.postClubActivity(
                            userName = currentReaderDisplayName(),
                            userPhotoUrl = currentReaderPhotoUrl(),
                            type = ClubActivityType.RATED_BOOK,
                            bookId = book.bookId,
                            bookTitle = book.title,
                            bookAuthor = book.author,
                            coverUrl = existing?.coverUrl ?: book.coverUrl,
                            rating = legacyRating,
                        )
                    }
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

    fun updateBookCover(book: CatalogBook, newCoverUrl: String) {
        val existing = findUserBook(book.bookId)
        viewModelScope.launch {
            if (existing == null) {
                repository.upsertBookStatus(book.copy(coverUrl = newCoverUrl), ReadingStatus.WANT_TO_READ, null)
            }
            repository.updateBookCover(book.bookId, newCoverUrl)
                .onSuccess {
                    _messages.tryEmit("Kitap kapağı güncellendi.")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Kapak güncellenemedi.")
                }
        }
    }

    fun logDailyCheckIn(
        bookId: String,
        bookTitle: String,
        pagesRead: Int,
        minutesRead: Int,
    ) {
        val existing = if (bookId.isNotBlank() && bookId != "daily_reading") findUserBook(bookId) else null
        viewModelScope.launch {
            repository.logDailyCheckIn(
                bookId = bookId,
                bookTitle = bookTitle,
                pagesRead = pagesRead,
                minutesRead = minutesRead,
                existingBook = existing,
            ).onSuccess {
                val summary = buildString {
                    if (pagesRead > 0) append("$pagesRead sayfa")
                    if (pagesRead > 0 && minutesRead > 0) append(" • ")
                    if (minutesRead > 0) append("$minutesRead dk")
                    append(" okumanız kaydedildi!")
                }
                _messages.tryEmit(summary)
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Günlük okuma kaydedilemedi.")
            }
        }
    }

    fun syncClubProfile(
        stats: ReadingStatsSummary,
        dailyPageGoal: Int,
        dailyMinuteGoal: Int,
        inviteCode: String? = null,
        readerPersona: String? = null,
        topMoods: List<String> = emptyList(),
        recentFinishedTitles: List<String> = emptyList(),
        duelWins: Int = 0,
        bingoCompletedCount: Int = 0,
    ) {
        viewModelScope.launch {
            repository.syncClubProfile(
                displayName = currentReaderDisplayName(),
                photoUrl = currentReaderPhotoUrl(),
                stats = stats,
                dailyPageGoal = dailyPageGoal,
                dailyMinuteGoal = dailyMinuteGoal,
                inviteCode = inviteCode,
                readerPersona = readerPersona,
                topMoods = topMoods,
                recentFinishedTitles = recentFinishedTitles,
                duelWins = duelWins,
                bingoCompletedCount = bingoCompletedCount,
            )
        }
    }

    fun postStreakMilestoneToClub(milestone: StreakMilestone) {
        viewModelScope.launch {
            repository.postClubActivity(
                userName = currentReaderDisplayName(),
                userPhotoUrl = currentReaderPhotoUrl(),
                type = ClubActivityType.MILESTONE_STREAK,
                streakDays = milestone.days,
                note = "${milestone.titleTr} rozetine ulaştı!",
            )
        }
    }

    fun sendBookRecommendation(
        toUserId: String,
        toUserName: String,
        book: CatalogBook,
        message: String,
    ) {
        viewModelScope.launch {
            repository.sendBookRecommendation(
                fromUserName = currentReaderDisplayName(),
                toUserId = toUserId,
                toUserName = toUserName,
                book = book,
                message = message,
            ).onSuccess {
                _messages.tryEmit("“${book.title.take(26)}” öneriniz paylaşıldı!")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Öneri gönderilemedi.")
            }
        }
    }

    fun deleteBookRecommendation(recId: String) {
        viewModelScope.launch {
            repository.deleteBookRecommendation(recId)
                .onSuccess {
                    _messages.tryEmit("Öneri kaldırıldı.")
                }
                .onFailure {
                    _messages.tryEmit("Öneri silinemedi.")
                }
        }
    }

    fun deleteClubActivity(activityId: String) {
        viewModelScope.launch {
            repository.deleteClubActivity(activityId)
                .onSuccess {
                    _messages.tryEmit("Kulüp paylaşımı silindi.")
                }
                .onFailure {
                    _messages.tryEmit("Paylaşım silinemedi.")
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

    fun updateDailyGoals(dailyPageGoal: Int, dailyMinuteGoal: Int) {
        viewModelScope.launch {
            repository.updateDailyGoals(dailyPageGoal, dailyMinuteGoal)
                .onSuccess {
                    _messages.tryEmit("Günlük hedefiniz $dailyPageGoal sayfa / $dailyMinuteGoal dk olarak güncellendi.")
                }
                .onFailure {
                    _messages.tryEmit("Günlük hedefler güncellenemedi.")
                }
        }
    }

    fun addManualBook(
        title: String,
        author: String,
        pageCount: Int?,
        publishYear: Int?,
        isbn: String?,
        seriesName: String?,
        seriesOrder: Int?,
        coverUrl: String?,
        status: ReadingStatus,
        description: String? = null,
        sourceHost: String? = null,
        shareToCommunityCatalog: Boolean = true,
        onCreated: (CatalogBook) -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.addManualBook(
                title = title,
                author = author,
                pageCount = pageCount,
                publishYear = publishYear,
                isbn = isbn,
                seriesName = seriesName,
                seriesOrder = seriesOrder,
                coverUrl = coverUrl,
                status = status,
            ).onSuccess { created ->
                if (shareToCommunityCatalog) {
                    repository.contributeCommunityBook(
                        book = created.copy(description = description),
                        sourceHost = sourceHost,
                    )
                }
                _messages.tryEmit("“${created.title.take(28)}” kitaplığınıza eklendi.")
                onCreated(created)
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Kitap eklenemedi.")
            }
        }
    }

    fun updateBookDatesAndReread(
        bookId: String,
        startedDate: String,
        finishedDate: String,
        rereadCount: Int,
    ) {
        viewModelScope.launch {
            repository.updateBookDatesAndReread(bookId, startedDate, finishedDate, rereadCount)
                .onSuccess {
                    _messages.tryEmit("Tarihler ve yeniden okuma bilgisi kaydedildi.")
                }
                .onFailure {
                    _messages.tryEmit("Tarih bilgisi kaydedilemedi.")
                }
        }
    }

    fun updateBookSeries(bookId: String, seriesName: String, seriesOrder: Int?) {
        viewModelScope.launch {
            repository.updateBookSeries(bookId, seriesName, seriesOrder)
                .onSuccess {
                    _messages.tryEmit(
                        if (seriesName.isBlank()) "Seri bilgisi kaldırıldı."
                        else "Seri bilgisi kaydedildi: ${seriesName.trim()}"
                    )
                }
                .onFailure {
                    _messages.tryEmit("Seri bilgisi kaydedilemedi.")
                }
        }
    }

    fun updateBookSubRatings(
        book: CatalogBook,
        pacingRating: Int,
        plotRating: Int,
        styleRating: Int,
    ) {
        val existing = findUserBook(book.bookId)
        viewModelScope.launch {
            repository.updateBookSubRatings(book, pacingRating, plotRating, styleRating, existing)
                .onSuccess {
                    _messages.tryEmit("Alt puanlarınız kaydedildi.")
                }
                .onFailure {
                    _messages.tryEmit("Alt puanlar kaydedilemedi.")
                }
        }
    }

    fun addReadingNote(book: CatalogBook, text: String, pageNumber: Int?) {
        viewModelScope.launch {
            repository.addReadingNote(book, text, pageNumber)
                .onSuccess {
                    _messages.tryEmit("Sayfa notunuz kaydedildi.")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Not kaydedilemedi.")
                }
        }
    }

    fun deleteReadingNote(noteId: String) {
        viewModelScope.launch {
            repository.deleteReadingNote(noteId)
                .onSuccess {
                    _messages.tryEmit("Not silindi.")
                }
                .onFailure {
                    _messages.tryEmit("Not silinemedi.")
                }
        }
    }

    fun addVocabEntry(
        word: String,
        meaning: String,
        exampleSentence: String?,
        bookId: String?,
        bookTitle: String?,
        pageNumber: Int?,
    ) {
        viewModelScope.launch {
            repository.addVocabEntry(word, meaning, exampleSentence, bookId, bookTitle, pageNumber)
                .onSuccess {
                    _messages.tryEmit("“${word.trim().take(24)}” kelime defterine eklendi.")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Kelime kaydedilemedi.")
                }
        }
    }

    fun deleteVocabEntry(wordId: String) {
        viewModelScope.launch {
            repository.deleteVocabEntry(wordId)
                .onSuccess {
                    _messages.tryEmit("Kelime silindi.")
                }
                .onFailure {
                    _messages.tryEmit("Kelime silinemedi.")
                }
        }
    }

    fun addWishlistItem(
        title: String,
        author: String,
        bookId: String?,
        coverUrl: String?,
        priority: WishlistPriority,
        priceTry: Int?,
        storeNote: String?,
    ) {
        viewModelScope.launch {
            repository.addWishlistItem(title, author, bookId, coverUrl, priority, priceTry, storeNote)
                .onSuccess {
                    _messages.tryEmit("“${title.trim().take(28)}” alınacaklar listesine eklendi.")
                }
                .onFailure {
                    _messages.tryEmit(it.localizedMessage ?: "Alınacaklar listesine eklenemedi.")
                }
        }
    }

    fun toggleWishlistPurchased(item: WishlistItem) {
        val next = !item.purchased
        viewModelScope.launch {
            repository.toggleWishlistPurchased(item.id, next)
                .onSuccess {
                    _messages.tryEmit(if (next) "Alındı olarak işaretlendi." else "Alınacaklara geri alındı.")
                }
                .onFailure {
                    _messages.tryEmit("Güncellenemedi.")
                }
        }
    }

    fun deleteWishlistItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteWishlistItem(itemId)
                .onSuccess {
                    _messages.tryEmit("Alınacaklar listesinden kaldırıldı.")
                }
                .onFailure {
                    _messages.tryEmit("Silinemedi.")
                }
        }
    }

    fun importBooksFromCsv(importedBooks: List<ImportedCsvBook>) {
        if (importedBooks.isEmpty()) {
            _messages.tryEmit("İçe aktarılacak geçerli kitap kaydı bulunamadı.")
            return
        }
        viewModelScope.launch {
            val existing = (booksState.value as? UiState.Success)?.data.orEmpty()
            val existingKeys = existing.map {
                normalizeDedupKey(it.title, it.author)
            }.toMutableSet()
            val existingIsbns = existing.mapNotNull { book ->
                book.isbn?.filter { it.isDigit() }?.takeIf { it.length >= 10 }
            }.toMutableSet()

            var added = 0
            var skipped = 0
            var failed = 0
            var coverLookups = 0

            for (item in importedBooks.take(200)) {
                val key = normalizeDedupKey(item.title, item.author)
                val cleanIsbn = item.isbn?.filter { it.isDigit() }?.takeIf { it.length >= 10 }
                if (key in existingKeys || (cleanIsbn != null && cleanIsbn in existingIsbns)) {
                    skipped++
                    continue
                }
                val resolvedCover = if (item.coverUrl.isNullOrBlank() && coverLookups < 15) {
                    coverLookups++
                    runCatching {
                        catalogRepository.resolveCoverForTitleAuthor(
                            title = item.title,
                            author = item.author,
                            isbn = item.isbn,
                        )
                    }.getOrNull()
                } else {
                    item.coverUrl
                }
                repository.importCsvBook(item, resolvedCover)
                    .onSuccess {
                        added++
                        existingKeys.add(key)
                        if (cleanIsbn != null) existingIsbns.add(cleanIsbn)
                    }
                    .onFailure {
                        failed++
                    }
            }

            val summary = when {
                added > 0 && skipped > 0 -> "$added kitap kitaplığınıza aktarıldı ($skipped zaten mevcuttu)."
                added > 0 -> "$added kitap kitaplığınıza aktarıldı."
                skipped > 0 && failed == 0 -> "Dosyadaki tüm kitaplar ($skipped) kitaplığınızda zaten mevcut."
                else -> "Kitaplar içe aktarılırken bir hata oluştu."
            }
            _messages.tryEmit(summary)
        }
    }

    private fun normalizeDedupKey(title: String, author: String): String {
        val tr = Locale.forLanguageTag("tr-TR")
        val t = title.trim().lowercase(tr).replace(Regex("[^a-zçğıöşü0-9]"), "")
        val a = author.trim().lowercase(tr).replace(Regex("[^a-zçğıöşü0-9]"), "")
        return "$t|$a"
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
