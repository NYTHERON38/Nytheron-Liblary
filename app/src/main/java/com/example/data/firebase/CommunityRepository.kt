package com.example.data.firebase

import com.example.data.model.BuddyRead
import com.example.data.model.BuddyReadNote
import com.example.data.model.CatalogBook
import com.example.data.model.ClubProfile
import com.example.data.model.ClubSpotlight
import com.example.data.model.FriendConnection
import com.example.data.model.Friendship
import com.example.data.model.MONTHLY_STREAK_SHIELD_QUOTA
import com.example.data.model.ReadingDuel
import com.example.data.model.currentYearMonthIso
import com.example.data.model.friendshipPairId
import com.example.data.model.offsetIsoDate
import com.example.data.model.sanitizeBookId
import com.example.data.model.todayIsoDate
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Dedicated modular repository for Nytheron Library's 14-feature community,
 * streak shield, buddy read, 7-day duel, friend code, mood tag, and admin spotlight operations.
 * Uses the exact same named FirebaseFirestore database instance as LibraryRepository.
 */
class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Bu işlem için Google hesabınızla giriş yapmalısınız.")
        }
        return uid
    }

    // --- 1. Manual Monthly Streak Shield (5/month) & Onboarding ---

    suspend fun applyManualStreakShield(
        missedDateIso: String,
        currentShieldsMonth: String?,
        currentShieldsUsed: Int,
        existingShieldedDates: List<String>,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val monthKey = currentYearMonthIso()
            val usedThisMonth = if (currentShieldsMonth == monthKey) currentShieldsUsed.coerceIn(0, MONTHLY_STREAK_SHIELD_QUOTA) else 0
            require(usedThisMonth < MONTHLY_STREAK_SHIELD_QUOTA) {
                "Bu ayki 5 Seri Kalkanı hakkınızı tamamladınız."
            }
            require(Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(missedDateIso)) {
                "Geçersiz tarih formatı."
            }
            val updatedDates = (existingShieldedDates + missedDateIso).distinct().sorted().takeLast(60)
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "streakShieldsMonth" to monthKey,
                    "streakShieldsUsed" to (usedThisMonth + 1).toLong(),
                    "shieldedDates" to updatedDates,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveOnboardingPreferences(
        dailyPageGoal: Int,
        dailyMinuteGoal: Int,
        favoriteGenres: List<String>,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "dailyPageGoal" to dailyPageGoal.coerceIn(1, 1000).toLong(),
                    "dailyMinuteGoal" to dailyMinuteGoal.coerceIn(1, 600).toLong(),
                    "favoriteGenres" to favoriteGenres.map { it.trim().take(32) }.filter { it.isNotBlank() }.distinct().take(12),
                    "onboardingCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- 2. Book Mood Tags (Reader DNA) ---

    suspend fun updateBookMoodTags(bookId: String, moodKeys: List<String>): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeBookId(bookId)
            val safeTags = moodKeys.map { it.trim().take(24) }.filter { it.isNotBlank() }.distinct().take(5)
            val ref = db.collection("users").document(uid).collection("books").document(cleanId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "moodTags" to safeTags,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- 3. Mutual Opt-In Friendships & Friend Requests (/friendships/{pairId}) ---

    fun observeFriendships(userId: String): Flow<List<Friendship>> = flow {
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("memberUids", userId)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Friendship::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeFriends(userId: String): Flow<List<FriendConnection>> =
        observeFriendships(userId).map { list ->
            list.filter { it.isAccepted() }.map { it.toFriendConnection(userId) }
        }

    enum class FriendRequestOutcome { SENT, AUTO_ACCEPTED }

    data class FriendRequestResult(
        val profile: ClubProfile,
        val outcome: FriendRequestOutcome,
    )

    suspend fun sendFriendRequestByInviteCode(
        rawCode: String,
        myDisplayName: String,
        myInviteCode: String,
        myPhotoUrl: String?,
        cachedClubProfiles: List<ClubProfile>,
        existingFriendships: List<Friendship>,
    ): Result<FriendRequestResult> {
        var docPath = "friendships"
        return try {
            val uid = requireUserId()
            val normalized = rawCode.trim().uppercase().let { code ->
                if (code.startsWith("NYT-")) code else "NYT-$code"
            }
            require(normalized.length in 5..16) { "Geçerli bir davet kodu girin (örn. NYT-7K4M)." }

            val matched = cachedClubProfiles.firstOrNull {
                it.inviteCode.equals(normalized, ignoreCase = true)
            } ?: run {
                val snap = db.collection("clubProfiles")
                    .whereEqualTo("visibility", "public")
                    .limit(100)
                    .get()
                    .await()
                snap.toObjects(ClubProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull { it.inviteCode.equals(normalized, ignoreCase = true) }
            }

            require(matched != null) { "Bu davet koduna ait bir okur bulunamadı." }
            val targetUid = matched.userId.ifBlank { matched.id }
            require(targetUid != uid) { "Kendi davet kodunuzu ekleyemezsiniz." }

            val pairId = friendshipPairId(uid, targetUid)
            val ref = db.collection("friendships").document(pairId)
            docPath = ref.path

            val existing = existingFriendships.firstOrNull { it.id == pairId }
            if (existing != null) {
                if (existing.isAccepted()) {
                    throw IllegalStateException("${matched.displayName} zaten arkadaş listenizde.")
                }
                if (existing.isOutgoingFor(uid)) {
                    throw IllegalStateException("${matched.displayName} için gönderilmiş bekleyen bir isteğiniz zaten var.")
                }
                if (existing.isIncomingFor(uid)) {
                    // Mutual intent: target already invited us -> accept right away!
                    ref.update(
                        mapOf(
                            "status" to "accepted",
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    return Result.success(FriendRequestResult(matched, FriendRequestOutcome.AUTO_ACCEPTED))
                }
            }

            val safeMyPhoto = myPhotoUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") }
            val safeTargetPhoto = matched.photoUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") }
            val payload = mapOf<String, Any?>(
                "memberUids" to listOf(uid, targetUid).sorted(),
                "requesterUid" to uid,
                "requesterName" to myDisplayName.trim().take(100).ifBlank { "Okur" },
                "requesterCode" to myInviteCode.trim().take(16).ifBlank { null },
                "requesterPhotoUrl" to safeMyPhoto,
                "recipientUid" to targetUid,
                "recipientName" to matched.displayName.trim().take(100).ifBlank { "Okur" },
                "recipientCode" to normalized.take(16),
                "recipientPhotoUrl" to safeTargetPhoto,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(FriendRequestResult(matched, FriendRequestOutcome.SENT))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(pairId: String): Result<Unit> {
        var docPath = "friendships/$pairId"
        return try {
            requireUserId()
            val ref = db.collection("friendships").document(pairId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to "accepted",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun declineOrRemoveFriendship(friendUidOrPairId: String, isPairId: Boolean = false): Result<Unit> {
        var docPath = "friendships/$friendUidOrPairId"
        return try {
            val uid = requireUserId()
            val pairId = if (isPairId) friendUidOrPairId else friendshipPairId(uid, friendUidOrPairId)
            val ref = db.collection("friendships").document(pairId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFriend(friendUid: String): Result<Unit> =
        declineOrRemoveFriendship(friendUid, isPairId = false)

    // --- 4. Buddy Reads & Spoiler-Protected Notes ---

    fun observeBuddyReads(userId: String): Flow<List<BuddyRead>> = flow {
        val path = "buddyReads"
        emitAll(
            db.collection("buddyReads")
                .whereArrayContains("memberUids", userId)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BuddyRead::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeBuddyReadNotes(
        userId: String,
        buddyReadId: String,
        isAdmin: Boolean = false,
    ): Flow<List<BuddyReadNote>> = flow {
        val path = "buddyReads/$buddyReadId/notes"
        val baseQuery = db.collection("buddyReads").document(buddyReadId).collection("notes")
        val query = if (isAdmin) {
            baseQuery.limit(100)
        } else {
            baseQuery.whereArrayContains("memberUids", userId).limit(100)
        }
        emitAll(
            query
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BuddyReadNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedBy { it.pageNumber }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createBuddyRead(
        creatorName: String,
        partnerUid: String,
        partnerName: String,
        book: CatalogBook,
        initialMyPage: Int,
    ): Result<String> {
        var docPath = "buddyReads"
        return try {
            val uid = requireUserId()
            require(partnerUid.isNotBlank() && partnerUid != uid) { "Geçerli bir okuma arkadaşı seçin." }
            val ref = db.collection("buddyReads").document()
            docPath = ref.path
            val safeCover = book.coverUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") }
            val payload = mapOf<String, Any?>(
                "memberUids" to listOf(uid, partnerUid),
                "creatorUid" to uid,
                "partnerUid" to partnerUid,
                "creatorName" to creatorName.trim().take(100).ifBlank { "Okur" },
                "partnerName" to partnerName.trim().take(100).ifBlank { "Arkadaş" },
                "bookId" to sanitizeBookId(book.bookId),
                "bookTitle" to book.title.trim().take(250).ifBlank { "İsimsiz Kitap" },
                "bookAuthor" to book.author.trim().take(200).ifBlank { "Bilinmeyen Yazar" },
                "coverUrl" to safeCover,
                "pageCount" to book.pageCount?.takeIf { it in 1..20000 }?.toLong(),
                "creatorPage" to initialMyPage.coerceIn(0, 20000).toLong(),
                "partnerPage" to 0L,
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBuddyReadPage(
        buddyRead: BuddyRead,
        newPage: Int,
    ): Result<Unit> {
        var docPath = "buddyReads/${buddyRead.id}"
        return try {
            val uid = requireUserId()
            val safePage = newPage.coerceIn(0, 20000).toLong()
            val fieldName = if (uid == buddyRead.creatorUid) "creatorPage" else "partnerPage"
            val total = buddyRead.pageCount ?: 0L
            val otherPage = if (uid == buddyRead.creatorUid) buddyRead.partnerPage else buddyRead.creatorPage
            val nextStatus = if (total > 0L && safePage >= total && otherPage >= total) "completed" else "active"
            val ref = db.collection("buddyReads").document(buddyRead.id)
            docPath = ref.path
            ref.update(
                mapOf(
                    fieldName to safePage,
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addBuddyReadNote(
        buddyRead: BuddyRead,
        authorName: String,
        pageNumber: Int,
        text: String,
    ): Result<String> {
        var docPath = "buddyReads/${buddyRead.id}/notes"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1000)
            require(cleanText.isNotEmpty()) { "Not metni boş olamaz." }
            val ref = db.collection("buddyReads").document(buddyRead.id).collection("notes").document()
            docPath = ref.path
            val payload = mapOf<String, Any>(
                "memberUids" to buddyRead.memberUids,
                "authorUid" to uid,
                "authorName" to authorName.trim().take(100).ifBlank { "Okur" },
                "pageNumber" to pageNumber.coerceIn(0, 20000).toLong(),
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBuddyReadNote(buddyReadId: String, noteId: String): Result<Unit> {
        var docPath = "buddyReads/$buddyReadId/notes/$noteId"
        return try {
            requireUserId()
            val ref = db.collection("buddyReads").document(buddyReadId).collection("notes").document(noteId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBuddyRead(buddyReadId: String): Result<Unit> {
        var docPath = "buddyReads/$buddyReadId"
        return try {
            requireUserId()
            val ref = db.collection("buddyReads").document(buddyReadId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- 5. 7-Day 1v1 Reading Duels ---

    fun observeReadingDuels(userId: String): Flow<List<ReadingDuel>> = flow {
        val path = "readingDuels"
        emitAll(
            db.collection("readingDuels")
                .whereArrayContains("memberUids", userId)
                .limit(40)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ReadingDuel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createReadingDuel(
        challengerName: String,
        opponentUid: String,
        opponentName: String,
    ): Result<String> {
        var docPath = "readingDuels"
        return try {
            val uid = requireUserId()
            require(opponentUid.isNotBlank() && opponentUid != uid) { "Kendinize düello gönderemezsiniz." }
            val ref = db.collection("readingDuels").document()
            docPath = ref.path
            val startIso = todayIsoDate()
            val endIso = offsetIsoDate(7)
            val payload = mapOf<String, Any>(
                "memberUids" to listOf(uid, opponentUid),
                "challengerUid" to uid,
                "challengerName" to challengerName.trim().take(100).ifBlank { "Okur" },
                "opponentUid" to opponentUid,
                "opponentName" to opponentName.trim().take(100).ifBlank { "Arkadaş" },
                "startDateIso" to startIso,
                "endDateIso" to endIso,
                "challengerPages" to 0L,
                "opponentPages" to 0L,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun respondToReadingDuel(duelId: String, accept: Boolean): Result<Unit> {
        var docPath = "readingDuels/$duelId"
        return try {
            requireUserId()
            val ref = db.collection("readingDuels").document(duelId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to if (accept) "active" else "declined",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMyDuelProgress(
        duel: ReadingDuel,
        pagesInWindow: Int,
    ): Result<Unit> {
        var docPath = "readingDuels/${duel.id}"
        return try {
            val uid = requireUserId()
            val fieldName = if (uid == duel.challengerUid) "challengerPages" else "opponentPages"
            val safePages = pagesInWindow.coerceIn(0, 50000).toLong()
            val todayIso = todayIsoDate()
            val isExpired = duel.status == "active" && todayIso > duel.endDateIso
            val updates = mutableMapOf<String, Any>(
                fieldName to safePages,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isExpired) {
                val cPages = if (uid == duel.challengerUid) safePages else duel.challengerPages
                val oPages = if (uid == duel.opponentUid) safePages else duel.opponentPages
                updates["status"] = "completed"
                updates["winnerUid"] = when {
                    cPages > oPages -> duel.challengerUid
                    oPages > cPages -> duel.opponentUid
                    else -> ""
                }
            }
            val ref = db.collection("readingDuels").document(duel.id)
            docPath = ref.path
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- 6. Admin-Managed Club Spotlight (Book of the Month & Announcements) ---

    fun observeClubSpotlight(expectedUid: String): Flow<ClubSpotlight?> = flow {
        val path = "clubSpotlight/current"
        emitAll(
            db.collection("clubSpotlight").document("current")
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ClubSpotlight::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(expectedUid, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun saveClubSpotlight(
        bookId: String?,
        bookTitle: String,
        bookAuthor: String,
        coverUrl: String?,
        announcementTitle: String,
        announcementBody: String,
        clubMonthlyPageGoal: Int,
        monthLabel: String,
    ): Result<Unit> {
        var docPath = "clubSpotlight/current"
        return try {
            val uid = requireUserId()
            val cleanTitle = bookTitle.trim().take(250)
            val cleanAuthor = bookAuthor.trim().take(200)
            val cleanAnnTitle = announcementTitle.trim().take(140)
            val cleanAnnBody = announcementBody.trim().take(1000)
            require(cleanTitle.isNotEmpty() && cleanAuthor.isNotEmpty()) { "Ayın kitabı adı ve yazarı boş olamaz." }
            require(cleanAnnTitle.isNotEmpty() && cleanAnnBody.isNotEmpty()) { "Duyuru başlığı ve metni boş olamaz." }
            val safeCover = coverUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") }
            val ref = db.collection("clubSpotlight").document("current")
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "bookId" to bookId?.trim()?.take(128)?.takeIf { it.isNotBlank() }?.let { sanitizeBookId(it) },
                "bookTitle" to cleanTitle,
                "bookAuthor" to cleanAuthor,
                "coverUrl" to safeCover,
                "announcementTitle" to cleanAnnTitle,
                "announcementBody" to cleanAnnBody,
                "clubMonthlyPageGoal" to clubMonthlyPageGoal.coerceIn(100, 5000000).toLong(),
                "monthLabel" to monthLabel.trim().take(40).takeIf { it.isNotBlank() },
                "updatedByUid" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(
        expectedUid: String,
        error: Throwable,
        opType: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, opType, path)
        }
    }
}
