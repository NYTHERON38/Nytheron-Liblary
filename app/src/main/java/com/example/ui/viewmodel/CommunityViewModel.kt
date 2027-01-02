package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.CommunityRepository
import com.example.data.model.BuddyRead
import com.example.data.model.BuddyReadNote
import com.example.data.model.CatalogBook
import com.example.data.model.ClubProfile
import com.example.data.model.ClubSpotlight
import com.example.data.model.FriendConnection
import com.example.data.model.Friendship
import com.example.data.model.ReadingDuel
import com.example.data.model.ReadingSession
import com.example.data.model.UiState
import com.example.data.model.UserProfile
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

class CommunityViewModel(
    private val repository: CommunityRepository,
    private val currentUserId: String,
    private val fallbackDisplayName: String,
) : ViewModel() {

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val friendshipsState: StateFlow<UiState<List<Friendship>>> = repository.observeFriendships(currentUserId)
        .map<List<Friendship>, UiState<List<Friendship>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing friendships", root)
            emit(UiState.Error(root.message ?: "Arkadaşlık verileri yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val friendsState: StateFlow<UiState<List<FriendConnection>>> = friendshipsState
        .map { state ->
            when (state) {
                is UiState.Loading -> UiState.Loading
                is UiState.Error -> UiState.Error(state.message)
                is UiState.Success -> UiState.Success(
                    state.data.filter { it.isAccepted() }.map { it.toFriendConnection(currentUserId) }
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val buddyReadsState: StateFlow<UiState<List<BuddyRead>>> = repository.observeBuddyReads(currentUserId)
        .map<List<BuddyRead>, UiState<List<BuddyRead>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing buddy reads", root)
            emit(UiState.Error(root.message ?: "Ortak okumalar yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val duelsState: StateFlow<UiState<List<ReadingDuel>>> = repository.observeReadingDuels(currentUserId)
        .map<List<ReadingDuel>, UiState<List<ReadingDuel>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing reading duels", root)
            emit(UiState.Error(root.message ?: "Okuma düelloları yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val spotlightState: StateFlow<UiState<ClubSpotlight?>> = repository.observeClubSpotlight(currentUserId)
        .map<ClubSpotlight?, UiState<ClubSpotlight?>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreErrorOrThrow(error)
            Log.w(TAG, "Error observing club spotlight", root)
            emit(UiState.Error(root.message ?: "Kulüp duyurusu yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    private val _activeBuddyNotesState = MutableStateFlow<UiState<List<BuddyReadNote>>>(UiState.Success(emptyList()))
    val activeBuddyNotesState: StateFlow<UiState<List<BuddyReadNote>>> = _activeBuddyNotesState.asStateFlow()
    private var notesJob: Job? = null
    private var activeBuddyReadId: String? = null

    fun observeBuddyNotes(buddyReadId: String) {
        if (activeBuddyReadId == buddyReadId && notesJob?.isActive == true) return
        activeBuddyReadId = buddyReadId
        notesJob?.cancel()
        _activeBuddyNotesState.value = UiState.Loading
        notesJob = viewModelScope.launch {
            repository.observeBuddyReadNotes(currentUserId, buddyReadId)
                .map<List<BuddyReadNote>, UiState<List<BuddyReadNote>>> { UiState.Success(it) }
                .catch { error ->
                    val root = unwrapFirestoreErrorOrThrow(error)
                    Log.w(TAG, "Error observing buddy read notes", root)
                    emit(UiState.Error(root.message ?: "Bölüm notları yüklenemedi."))
                }
                .collect { _activeBuddyNotesState.value = it }
        }
    }

    fun clearActiveBuddyNotes() {
        notesJob?.cancel()
        activeBuddyReadId = null
        _activeBuddyNotesState.value = UiState.Success(emptyList())
    }

    // --- Manual Streak Shield (5/month) ---

    fun useManualStreakShield(
        missedDateIso: String,
        profile: UserProfile?,
    ) {
        viewModelScope.launch {
            repository.applyManualStreakShield(
                missedDateIso = missedDateIso,
                currentShieldsMonth = profile?.streakShieldsMonth,
                currentShieldsUsed = (profile?.streakShieldsUsed ?: 0L).toInt(),
                existingShieldedDates = profile?.shieldedDates.orEmpty(),
            ).onSuccess {
                _messages.tryEmit("Seri Kalkanı kullanıldı! Okuma serin başarıyla kurtarıldı.")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Seri Kalkanı kullanılamadı.")
            }
        }
    }

    // --- Onboarding ---

    fun completeOnboarding(
        dailyPageGoal: Int,
        dailyMinuteGoal: Int,
        favoriteGenres: List<String>,
    ) {
        viewModelScope.launch {
            repository.saveOnboardingPreferences(
                dailyPageGoal = dailyPageGoal,
                dailyMinuteGoal = dailyMinuteGoal,
                favoriteGenres = favoriteGenres,
            ).onSuccess {
                _messages.tryEmit("Okuma planın kaydedildi! Keyifli okumalar.")
            }.onFailure {
                _messages.tryEmit("Tercihler kaydedilemedi.")
            }
        }
    }

    // --- Mood Tags (Reader DNA) ---

    fun updateBookMoodTags(bookId: String, moodKeys: List<String>) {
        viewModelScope.launch {
            repository.updateBookMoodTags(bookId, moodKeys)
                .onSuccess {
                    _messages.tryEmit("Ruh hali etiketleri güncellendi.")
                }
                .onFailure {
                    _messages.tryEmit("Ruh hali etiketleri kaydedilemedi.")
                }
        }
    }

    // --- Mutual Opt-In Friend Requests & Friends ---

    fun sendFriendRequestByCode(
        rawCode: String,
        myDisplayName: String,
        myInviteCode: String,
        myPhotoUrl: String?,
        cachedClubProfiles: List<ClubProfile>,
    ) {
        val currentFriendships = (friendshipsState.value as? UiState.Success)?.data.orEmpty()
        viewModelScope.launch {
            repository.sendFriendRequestByInviteCode(
                rawCode = rawCode,
                myDisplayName = myDisplayName.ifBlank { fallbackDisplayName },
                myInviteCode = myInviteCode,
                myPhotoUrl = myPhotoUrl,
                cachedClubProfiles = cachedClubProfiles,
                existingFriendships = currentFriendships,
            ).onSuccess { result ->
                val msg = when (result.outcome) {
                    CommunityRepository.FriendRequestOutcome.AUTO_ACCEPTED ->
                        "${result.profile.displayName} ile artık arkadaşsınız!"
                    CommunityRepository.FriendRequestOutcome.SENT ->
                        "${result.profile.displayName} adlı okura arkadaşlık isteği gönderildi."
                }
                _messages.tryEmit(msg)
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Arkadaşlık isteği gönderilemedi.")
            }
        }
    }

    fun acceptFriendRequest(friendship: Friendship) {
        viewModelScope.launch {
            repository.acceptFriendRequest(friendship.id)
                .onSuccess {
                    _messages.tryEmit("${friendship.otherName(currentUserId)} ile artık arkadaşsınız!")
                }
                .onFailure {
                    _messages.tryEmit("Arkadaşlık isteği onaylanamadı.")
                }
        }
    }

    fun declineOrCancelFriendRequest(friendship: Friendship) {
        val isIncoming = friendship.isIncomingFor(currentUserId)
        viewModelScope.launch {
            repository.declineOrRemoveFriendship(friendship.id, isPairId = true)
                .onSuccess {
                    _messages.tryEmit(
                        if (isIncoming) "Arkadaşlık isteği reddedildi."
                        else "Arkadaşlık isteği iptal edildi."
                    )
                }
                .onFailure {
                    _messages.tryEmit("İşlem tamamlanamadı.")
                }
        }
    }

    fun removeFriend(friendUid: String, friendName: String) {
        viewModelScope.launch {
            repository.removeFriend(friendUid)
                .onSuccess {
                    _messages.tryEmit("$friendName arkadaş listenden çıkarıldı.")
                }
                .onFailure {
                    _messages.tryEmit("Arkadaş çıkarılamadı.")
                }
        }
    }

    // --- Buddy Reads ---

    fun startBuddyRead(
        myName: String,
        partnerUid: String,
        partnerName: String,
        book: CatalogBook,
        initialPage: Int,
        onCreated: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            repository.createBuddyRead(
                creatorName = myName.ifBlank { fallbackDisplayName },
                partnerUid = partnerUid,
                partnerName = partnerName,
                book = book,
                initialMyPage = initialPage,
            ).onSuccess { id ->
                _messages.tryEmit("$partnerName ile ortak okuma başlatıldı!")
                onCreated(id)
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Ortak okuma başlatılamadı.")
            }
        }
    }

    fun updateBuddyReadPage(buddyRead: BuddyRead, newPage: Int) {
        viewModelScope.launch {
            repository.updateBuddyReadPage(buddyRead, newPage)
                .onSuccess {
                    _messages.tryEmit("Ortak okuma sayfan $newPage olarak güncellendi.")
                }
                .onFailure {
                    _messages.tryEmit("Sayfa güncellenemedi.")
                }
        }
    }

    fun postBuddyReadNote(
        buddyRead: BuddyRead,
        authorName: String,
        pageNumber: Int,
        text: String,
    ) {
        viewModelScope.launch {
            repository.addBuddyReadNote(
                buddyRead = buddyRead,
                authorName = authorName.ifBlank { fallbackDisplayName },
                pageNumber = pageNumber,
                text = text,
            ).onSuccess {
                _messages.tryEmit("Sayfa $pageNumber notu eklendi (spoiler korumalı).")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Not eklenemedi.")
            }
        }
    }

    fun deleteBuddyRead(buddyReadId: String) {
        viewModelScope.launch {
            repository.deleteBuddyRead(buddyReadId)
                .onSuccess { _messages.tryEmit("Ortak okuma kapatıldı.") }
                .onFailure { _messages.tryEmit("Ortak okuma silinemedi.") }
        }
    }

    fun deleteBuddyReadNote(buddyReadId: String, noteId: String) {
        viewModelScope.launch {
            repository.deleteBuddyReadNote(buddyReadId, noteId)
                .onSuccess { _messages.tryEmit("Bölüm mesajı silindi.") }
                .onFailure { _messages.tryEmit("Mesaj silinemedi.") }
        }
    }

    // --- 7-Day Reading Duels ---

    fun startReadingDuel(
        myName: String,
        opponentUid: String,
        opponentName: String,
    ) {
        viewModelScope.launch {
            repository.createReadingDuel(
                challengerName = myName.ifBlank { fallbackDisplayName },
                opponentUid = opponentUid,
                opponentName = opponentName,
            ).onSuccess {
                _messages.tryEmit("$opponentName adlı okura 7 günlük düello daveti gönderildi!")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Düello daveti gönderilemedi.")
            }
        }
    }

    fun respondToDuel(duelId: String, accept: Boolean) {
        viewModelScope.launch {
            repository.respondToReadingDuel(duelId, accept)
                .onSuccess {
                    _messages.tryEmit(if (accept) "Düello kabul edildi! 7 günlük yarış başladı!" else "Düello daveti reddedildi.")
                }
                .onFailure {
                    _messages.tryEmit("Düello güncellenemedi.")
                }
        }
    }

    fun syncActiveDuelsWithSessions(
        duels: List<ReadingDuel>,
        sessions: List<ReadingSession>,
    ) {
        val active = duels.filter { it.status == "active" }
        if (active.isEmpty()) return
        viewModelScope.launch {
            active.forEach { duel ->
                val pagesInWindow = sessions
                    .filter { s -> s.sessionDate >= duel.startDateIso && s.sessionDate <= duel.endDateIso }
                    .sumOf { it.pagesRead.toInt() }
                if (pagesInWindow != duel.myPages(currentUserId) || com.example.data.model.todayIsoDate() > duel.endDateIso) {
                    repository.syncMyDuelProgress(duel, pagesInWindow)
                }
            }
        }
    }

    // --- Admin Club Spotlight ---

    fun publishClubSpotlight(
        bookId: String?,
        bookTitle: String,
        bookAuthor: String,
        coverUrl: String?,
        announcementTitle: String,
        announcementBody: String,
        clubMonthlyPageGoal: Int,
        monthLabel: String,
    ) {
        viewModelScope.launch {
            repository.saveClubSpotlight(
                bookId = bookId,
                bookTitle = bookTitle,
                bookAuthor = bookAuthor,
                coverUrl = coverUrl,
                announcementTitle = announcementTitle,
                announcementBody = announcementBody,
                clubMonthlyPageGoal = clubMonthlyPageGoal,
                monthLabel = monthLabel,
            ).onSuccess {
                _messages.tryEmit("Ayın Kulüp Kitabı ve Duyuru Panosu yayınlandı!")
            }.onFailure {
                _messages.tryEmit(it.localizedMessage ?: "Kulüp duyurusu yayınlanamadı.")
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
        const val TAG = "CommunityVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
