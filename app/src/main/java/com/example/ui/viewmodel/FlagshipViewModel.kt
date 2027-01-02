package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.FlagshipClubRepository
import com.example.data.model.BlindBookPack
import com.example.data.model.BookCharacterEntry
import com.example.data.model.BookQuote
import com.example.data.model.CatalogBook
import com.example.data.model.ClubBookPoll
import com.example.data.model.ClubDiscussion
import com.example.data.model.ClubDiscussionReply
import com.example.data.model.ClubMarathon
import com.example.data.model.ClubSharedQuote
import com.example.data.model.ReadingSession
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.data.remote.CatalogRepository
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

class FlagshipViewModel(
    private val repository: FlagshipClubRepository,
    private val catalogRepository: CatalogRepository,
    private val currentUserId: String,
    private val fallbackDisplayName: String,
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 12)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isRecoveringCovers = MutableStateFlow(false)
    val isRecoveringCovers: StateFlow<Boolean> = _isRecoveringCovers.asStateFlow()

    val pollsState: StateFlow<UiState<List<ClubBookPoll>>> = repository.observeClubPolls(currentUserId)
        .map<List<ClubBookPoll>, UiState<List<ClubBookPoll>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapOrThrow(it).message ?: "Anketler yüklenemedi.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val marathonsState: StateFlow<UiState<List<ClubMarathon>>> = repository.observeClubMarathons(currentUserId)
        .map<List<ClubMarathon>, UiState<List<ClubMarathon>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapOrThrow(it).message ?: "Maratonlar yüklenemedi.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val blindPacksState: StateFlow<UiState<List<BlindBookPack>>> = repository.observeBlindBookPacks(currentUserId)
        .map<List<BlindBookPack>, UiState<List<BlindBookPack>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapOrThrow(it).message ?: "Kör kitap paketleri yüklenemedi.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val clubQuotesState: StateFlow<UiState<List<ClubSharedQuote>>> = repository.observeClubQuotes(currentUserId)
        .map<List<ClubSharedQuote>, UiState<List<ClubSharedQuote>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapOrThrow(it).message ?: "Alıntı duvarı yüklenemedi.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val discussionsState: StateFlow<UiState<List<ClubDiscussion>>> = repository.observeClubDiscussions(currentUserId)
        .map<List<ClubDiscussion>, UiState<List<ClubDiscussion>>> { UiState.Success(it) }
        .catch { emit(UiState.Error(unwrapOrThrow(it).message ?: "Tartışmalar yüklenemedi.")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _activeDiscussionReplies = MutableStateFlow<List<ClubDiscussionReply>>(emptyList())
    val activeDiscussionReplies: StateFlow<List<ClubDiscussionReply>> = _activeDiscussionReplies.asStateFlow()
    private var repliesJob: Job? = null
    private var observedDiscussionId: String? = null

    fun observeDiscussionReplies(discussionId: String) {
        if (observedDiscussionId == discussionId && repliesJob?.isActive == true) return
        observedDiscussionId = discussionId
        repliesJob?.cancel()
        repliesJob = viewModelScope.launch {
            repository.observeDiscussionReplies(currentUserId, discussionId)
                .catch { Log.w(TAG, "Discussion replies error", unwrapOrThrow(it)) }
                .collect { _activeDiscussionReplies.value = it }
        }
    }

    // --- Club Actions ---

    fun createPoll(title: String, monthLabel: String, options: List<Pair<String, String>>) {
        viewModelScope.launch {
            repository.createClubPoll(title, monthLabel, options)
                .onSuccess { _messages.tryEmit("Kulüp kitap oylaması başlatıldı!") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Anket oluşturulamadı.") }
        }
    }

    fun voteInPoll(pollId: String, optionIndex: Int) {
        viewModelScope.launch {
            repository.voteInClubPoll(pollId, optionIndex)
                .onSuccess { _messages.tryEmit("Oyun kaydedildi!") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Oy verilemedi.") }
        }
    }

    fun closePoll(pollId: String) {
        viewModelScope.launch {
            repository.closeClubPoll(pollId)
                .onSuccess { _messages.tryEmit("Oylama kapatıldı.") }
                .onFailure { _messages.tryEmit("Oylama kapatılamadı.") }
        }
    }

    fun createMarathon(title: String, description: String, targetPages: Int, durationDays: Int, myName: String) {
        viewModelScope.launch {
            repository.createClubMarathon(title, description, targetPages, durationDays, myName.ifBlank { fallbackDisplayName })
                .onSuccess { _messages.tryEmit("Ortak okuma maratonu başlatıldı!") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Maraton oluşturulamadı.") }
        }
    }

    fun syncActiveMarathons(marathons: List<ClubMarathon>, sessions: List<ReadingSession>, myName: String) {
        val active = marathons.filter { it.status == "active" }
        if (active.isEmpty()) return
        viewModelScope.launch {
            active.forEach { m ->
                val myPages = sessions
                    .filter { it.sessionDate >= m.startDateIso && it.sessionDate <= m.endDateIso }
                    .sumOf { it.pagesRead.toInt() }
                val currentStored = (m.contributions[currentUserId] ?: -1L).toInt()
                if (myPages > 0 && myPages != currentStored) {
                    repository.updateMyMarathonContribution(m.id, myPages, myName.ifBlank { fallbackDisplayName })
                }
            }
        }
    }

    fun sendBlindPack(
        myName: String,
        toUserId: String,
        toUserName: String,
        book: CatalogBook,
        clueMoods: List<String>,
        clueHint: String,
    ) {
        viewModelScope.launch {
            repository.sendBlindBookPack(
                fromUserName = myName.ifBlank { fallbackDisplayName },
                toUserId = toUserId,
                toUserName = toUserName,
                book = book,
                clueMoods = clueMoods,
                clueHint = clueHint,
            ).onSuccess {
                _messages.tryEmit("$toUserName adlı okura sürpriz Kör Kitap Paketi gönderildi!")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Kör kitap paketi gönderilemedi.")
            }
        }
    }

    fun unwrapBlindPack(packId: String) {
        viewModelScope.launch {
            repository.unwrapBlindBookPack(packId)
                .onSuccess { _messages.tryEmit("Sürpriz kitap paketi açıldı!") }
                .onFailure { _messages.tryEmit("Paket açılamadı.") }
        }
    }

    fun shareQuoteToClub(
        myName: String,
        bookId: String,
        bookTitle: String,
        bookAuthor: String,
        text: String,
        themeKey: String,
        highlightText: String? = null,
        highlightColorKey: String? = null,
        isOfficialCurated: Boolean = false,
    ) {
        viewModelScope.launch {
            repository.shareQuoteToClubWall(
                userName = myName.ifBlank { fallbackDisplayName },
                bookId = bookId,
                bookTitle = bookTitle,
                bookAuthor = bookAuthor,
                text = text,
                themeKey = themeKey,
                highlightText = highlightText,
                highlightColorKey = highlightColorKey,
                isOfficialCurated = isOfficialCurated,
            ).onSuccess {
                _messages.tryEmit("Alıntı Kulüp Duvarı'na ve ortak widget havuzuna eklendi!")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Alıntı paylaşılamadı.")
            }
        }
    }

    fun toggleLikeClubQuote(quote: ClubSharedQuote) {
        viewModelScope.launch {
            repository.toggleLikeClubQuote(quote)
        }
    }

    fun deleteClubQuote(quoteId: String) {
        viewModelScope.launch {
            repository.deleteClubQuote(quoteId)
                .onSuccess { _messages.tryEmit("Alıntı kulüp duvarından kaldırıldı.") }
        }
    }

    fun createDiscussion(questionTitle: String, questionPrompt: String, weekLabel: String) {
        viewModelScope.launch {
            repository.createClubDiscussion(questionTitle, questionPrompt, weekLabel)
                .onSuccess { _messages.tryEmit("Haftanın tartışma sorusu yayınlandı!") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Tartışma oluşturulamadı.") }
        }
    }

    fun postDiscussionReply(discussionId: String, myName: String, text: String) {
        viewModelScope.launch {
            repository.postDiscussionReply(discussionId, myName.ifBlank { fallbackDisplayName }, text)
                .onSuccess { _messages.tryEmit("Yorumun eklendi!") }
                .onFailure { _messages.tryEmit(it.localizedMessage ?: "Yorum gönderilemedi.") }
        }
    }

    fun deleteClubPoll(pollId: String) {
        viewModelScope.launch {
            repository.deleteClubPoll(pollId)
                .onSuccess { _messages.tryEmit("Oylama kulüpten silindi.") }
                .onFailure { _messages.tryEmit("Oylama silinemedi.") }
        }
    }

    fun deleteClubMarathon(marathonId: String) {
        viewModelScope.launch {
            repository.deleteClubMarathon(marathonId)
                .onSuccess { _messages.tryEmit("Okuma maratonu silindi.") }
                .onFailure { _messages.tryEmit("Maraton silinemedi.") }
        }
    }

    fun deleteBlindBookPack(packId: String) {
        viewModelScope.launch {
            repository.deleteBlindBookPack(packId)
                .onSuccess { _messages.tryEmit("Kör kitap paketi silindi.") }
                .onFailure { _messages.tryEmit("Paket silinemedi.") }
        }
    }

    fun deleteClubDiscussion(discussionId: String) {
        viewModelScope.launch {
            repository.deleteClubDiscussion(discussionId)
                .onSuccess { _messages.tryEmit("Tartışma sorusu silindi.") }
                .onFailure { _messages.tryEmit("Tartışma silinemedi.") }
        }
    }

    fun deleteDiscussionReply(discussionId: String, replyId: String) {
        viewModelScope.launch {
            repository.deleteDiscussionReply(discussionId, replyId)
                .onSuccess { _messages.tryEmit("Tartışma yanıtı silindi.") }
                .onFailure { _messages.tryEmit("Yanıt silinemedi.") }
        }
    }

    // --- Personal Studio, Book Characters, Missing Cover Recovery, Goals & Trophies ---

    fun updateQuoteStudio(
        quoteId: String,
        text: String,
        themeKey: String,
        highlightText: String?,
        highlightColorKey: String?,
        fontStyleKey: String?,
        alignmentKey: String?,
        personalNote: String?,
        tags: List<String>,
        isFavorite: Boolean,
        showCover: Boolean,
        showSignature: Boolean,
        customBgPath: String?,
    ) {
        viewModelScope.launch {
            repository.updateQuoteStudio(
                quoteId = quoteId,
                text = text,
                themeKey = themeKey,
                highlightText = highlightText,
                highlightColorKey = highlightColorKey,
                fontStyleKey = fontStyleKey,
                alignmentKey = alignmentKey,
                personalNote = personalNote,
                tags = tags,
                isFavorite = isFavorite,
                showCover = showCover,
                showSignature = showSignature,
                customBgPath = customBgPath,
            ).onSuccess {
                _messages.tryEmit("Alıntı tasarımı kaydedildi!")
            }.onFailure {
                _messages.tryEmit("Alıntı güncellenemedi.")
            }
        }
    }

    fun toggleQuoteFavorite(quote: BookQuote) {
        viewModelScope.launch {
            repository.toggleQuoteFavorite(quote)
        }
    }

    fun saveBookCharacters(bookId: String, entries: List<BookCharacterEntry>) {
        viewModelScope.launch {
            repository.updateBookCharacters(bookId, entries)
                .onSuccess { _messages.tryEmit("Karakter defteri kaydedildi.") }
                .onFailure { _messages.tryEmit("Karakterler kaydedilemedi.") }
        }
    }

    fun saveCustomLocalCover(bookId: String, localPath: String) {
        viewModelScope.launch {
            repository.updateBookCustomCover(bookId = bookId, localPath = localPath)
                .onSuccess { _messages.tryEmit("Özel kitap kapağı kaydedildi!") }
                .onFailure { _messages.tryEmit("Kapak kaydedilemedi.") }
        }
    }

    fun updateBookPrice(bookId: String, priceTry: Int) {
        viewModelScope.launch {
            repository.updateBookPrice(bookId, priceTry)
                .onSuccess { _messages.tryEmit("Kitap fiyatı güncellendi.") }
        }
    }

    fun updateWeekendGoals(weekendPages: Int, weekendMinutes: Int) {
        viewModelScope.launch {
            repository.updateWeekendGoals(weekendPages, weekendMinutes)
                .onSuccess { _messages.tryEmit("Hafta sonu okuma hedeflerin kaydedildi!") }
                .onFailure { _messages.tryEmit("Hedef güncellenemedi.") }
        }
    }

    fun pinTrophy(trophyId: String?) {
        viewModelScope.launch {
            repository.pinTrophy(trophyId)
                .onSuccess {
                    _messages.tryEmit(if (trophyId.isNullOrBlank()) "Vitrin kupası kaldırıldı." else "Kupa profil vitrinine sabitlendi!")
                }
        }
    }

    fun logQuickSessionWithMood(
        bookId: String,
        bookTitle: String,
        durationSeconds: Int,
        pagesRead: Int,
        moodKey: String?,
    ) {
        viewModelScope.launch {
            repository.logReadingSessionWithMood(bookId, bookTitle, durationSeconds, pagesRead, moodKey)
        }
    }

    /**
     * Multi-provider missing book cover & page count recovery engine.
     * Retries Google Books, Open Library, Apple Books, and Wikipedia for any book lacking cover or pages!
     */
    fun recoverMissingCoversForBooks(books: List<UserBook>) {
        if (_isRecoveringCovers.value) return
        val targets = books.filter {
            (it.coverUrl.isNullOrBlank() && it.customLocalCoverPath.isNullOrBlank()) || (it.pageCount ?: 0L) <= 0L
        }.take(20)
        if (targets.isEmpty()) {
            _messages.tryEmit("Tüm kitaplarının kapağı ve sayfa bilgisi zaten eksiksiz!")
            return
        }
        viewModelScope.launch {
            _isRecoveringCovers.value = true
            var recoveredCount = 0
            try {
                targets.forEach { book ->
                    val isbnMatch = if (!book.isbn.isNullOrBlank()) {
                        runCatching { catalogRepository.findBookByIsbn(book.isbn).getOrNull() }.getOrNull()
                    } else null
                    val foundCover = isbnMatch?.coverUrl?.takeIf { it.isNotBlank() } ?: runCatching {
                        val candidates = catalogRepository.findAlternativeCovers(
                            title = book.title,
                            author = book.author,
                        )
                        candidates.firstOrNull()?.url
                    }.getOrNull()
                    val foundMatch = isbnMatch ?: if (foundCover == null || (book.pageCount ?: 0L) <= 0L) {
                        runCatching {
                            val searchRes = catalogRepository.searchBooks(
                                query = "${book.title} ${book.author}".trim(),
                                limit = 5,
                            ).getOrNull()
                            searchRes?.books?.firstOrNull { !it.coverUrl.isNullOrBlank() || (it.pageCount ?: 0) > 0 }
                        }.getOrNull()
                    } else null

                    val bestCover = foundCover ?: foundMatch?.coverUrl
                    val bestPages = book.pageCount?.takeIf { it > 0L }?.toInt() ?: foundMatch?.pageCount
                    if (!bestCover.isNullOrBlank() || (bestPages != null && bestPages > 0 && (book.pageCount ?: 0L) <= 0L)) {
                        repository.updateBookCustomCover(
                            bookId = book.bookId.ifBlank { book.id },
                            localPath = null,
                            remoteCoverUrl = bestCover,
                            pageCount = bestPages,
                        ).onSuccess { recoveredCount++ }
                    }
                }
                _messages.tryEmit(
                    if (recoveredCount > 0) "$recoveredCount eksik kitap kapağı/bilgisi başarıyla kurtarıldı!"
                    else "Eksik kapaklar arandı; bulunamayanlar için kitap detayından galeriden kapak seçebilirsin."
                )
            } finally {
                _isRecoveringCovers.value = false
            }
        }
    }

    fun recoverSingleBookCover(book: UserBook) {
        recoverMissingCoversForBooks(listOf(book))
    }

    private fun unwrapOrThrow(error: Throwable): Throwable {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        return fsErr ?: error
    }

    private companion object {
        const val TAG = "FlagshipVM"
    }
}
