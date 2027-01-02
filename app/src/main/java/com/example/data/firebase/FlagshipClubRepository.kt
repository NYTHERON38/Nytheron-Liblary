package com.example.data.firebase

import com.example.data.model.BlindBookPack
import com.example.data.model.BookCharacterEntry
import com.example.data.model.BookQuote
import com.example.data.model.CatalogBook
import com.example.data.model.ClubBookPoll
import com.example.data.model.ClubDiscussion
import com.example.data.model.ClubDiscussionReply
import com.example.data.model.ClubMarathon
import com.example.data.model.ClubSharedQuote
import com.example.data.model.QuoteThemeKey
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
import java.util.Calendar

/**
 * Modular repository for Nytheron Library's flagship social & customization features:
 * - Admin Club Book Polls
 * - Group Reading Marathons
 * - Blind Date Book Packs
 * - Growing Community Quote Wall (powers endless Quote Widget)
 * - Weekly Admin Discussions & Member Replies
 * - Extended Quote Studio styling, Book Characters, Custom Covers, Price, Weekend Goals, Pinned Trophies & Session Moods.
 */
class FlagshipClubRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUid(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) throw IllegalStateException("Bu işlem için giriş yapmalısınız.")
        return uid
    }

    // --- 1. Admin Club Book Polls ---

    fun observeClubPolls(expectedUid: String): Flow<List<ClubBookPoll>> = flow {
        emitAll(
            db.collection("clubPolls")
                .limit(15)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClubBookPoll::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { logIfActive(expectedUid, it, OperationType.LIST, "clubPolls"); throw it }
        )
    }

    suspend fun createClubPoll(
        title: String,
        monthLabel: String,
        options: List<Pair<String, String>>,
    ): Result<String> = runFirestoreOp(OperationType.CREATE, "clubPolls") {
        val uid = requireUid()
        val cleanOpts = options.filter { it.first.isNotBlank() }.take(4)
        require(cleanOpts.size >= 2) { "En az 2 kitap adayı girmelisiniz." }
        val ref = db.collection("clubPolls").document()
        val payload = mapOf<String, Any>(
            "title" to title.trim().take(160).ifBlank { "Ayın Kitabı Oylaması" },
            "monthLabel" to monthLabel.trim().take(40).ifBlank { "Bu Ay" },
            "optionTitles" to cleanOpts.map { it.first.trim().take(180) },
            "optionAuthors" to cleanOpts.map { it.second.trim().take(140).ifBlank { "Yazar" } },
            "optionBookIds" to cleanOpts.map { sanitizeBookId("poll_${it.first}") },
            "optionCoverUrls" to cleanOpts.map { "" },
            "votes" to emptyMap<String, Long>(),
            "status" to "open",
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        ref.id
    }

    suspend fun voteInClubPoll(pollId: String, optionIndex: Int): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "clubPolls/$pollId") {
            val uid = requireUid()
            db.collection("clubPolls").document(pollId).update(
                mapOf(
                    "votes.$uid" to optionIndex.coerceIn(0, 3).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun closeClubPoll(pollId: String): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "clubPolls/$pollId") {
            requireUid()
            db.collection("clubPolls").document(pollId).update(
                mapOf(
                    "status" to "closed",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- 2. Group Reading Marathons ---

    fun observeClubMarathons(expectedUid: String): Flow<List<ClubMarathon>> = flow {
        emitAll(
            db.collection("clubMarathons")
                .whereEqualTo("visibility", "public")
                .limit(20)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClubMarathon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { logIfActive(expectedUid, it, OperationType.LIST, "clubMarathons"); throw it }
        )
    }

    suspend fun createClubMarathon(
        title: String,
        description: String,
        targetPages: Int,
        durationDays: Int,
        creatorName: String,
    ): Result<String> = runFirestoreOp(OperationType.CREATE, "clubMarathons") {
        val uid = requireUid()
        val cleanTitle = title.trim().take(140)
        require(cleanTitle.isNotEmpty()) { "Maraton başlığı boş olamaz." }
        val ref = db.collection("clubMarathons").document()
        val safeName = creatorName.trim().take(80).ifBlank { "Okur" }
        val payload = mapOf<String, Any>(
            "title" to cleanTitle,
            "description" to description.trim().take(400),
            "targetPages" to targetPages.coerceIn(100, 500000).toLong(),
            "startDateIso" to todayIsoDate(),
            "endDateIso" to offsetIsoDate(durationDays.coerceIn(3, 30)),
            "creatorUid" to uid,
            "creatorName" to safeName,
            "contributions" to mapOf(uid to 0L),
            "participantNames" to mapOf(uid to safeName),
            "status" to "active",
            "visibility" to "public",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        ref.id
    }

    suspend fun updateMyMarathonContribution(
        marathonId: String,
        myPages: Int,
        myName: String,
    ): Result<Unit> = runFirestoreOp(OperationType.UPDATE, "clubMarathons/$marathonId") {
        val uid = requireUid()
        db.collection("clubMarathons").document(marathonId).update(
            mapOf(
                "contributions.$uid" to myPages.coerceIn(0, 50000).toLong(),
                "participantNames.$uid" to myName.trim().take(80).ifBlank { "Okur" },
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    // --- 3. Blind Date Book Packs ---

    fun observeBlindBookPacks(userId: String): Flow<List<BlindBookPack>> = flow {
        emitAll(
            db.collection("blindBookPacks")
                .whereArrayContains("memberUids", userId)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BlindBookPack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { logIfActive(userId, it, OperationType.LIST, "blindBookPacks"); throw it }
        )
    }

    suspend fun sendBlindBookPack(
        fromUserName: String,
        toUserId: String,
        toUserName: String,
        book: CatalogBook,
        clueMoods: List<String>,
        clueHint: String,
    ): Result<String> = runFirestoreOp(OperationType.CREATE, "blindBookPacks") {
        val uid = requireUid()
        require(toUserId.isNotBlank() && toUserId != uid) { "Geçerli bir arkadaş seçin." }
        val cleanHint = clueHint.trim().take(300)
        require(cleanHint.isNotEmpty()) { "Kısa bir ipucu yazmalısınız." }
        val safeMoods = clueMoods.map { it.trim().take(30) }.filter { it.isNotBlank() }.take(4)
            .ifEmpty { listOf("Sürpriz") }
        val safeCover = book.coverUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") }
        val ref = db.collection("blindBookPacks").document()
        val payload = mapOf<String, Any?>(
            "memberUids" to listOf(uid, toUserId),
            "fromUserId" to uid,
            "fromUserName" to fromUserName.trim().take(80).ifBlank { "Okur" },
            "toUserId" to toUserId,
            "toUserName" to toUserName.trim().take(80).ifBlank { "Arkadaş" },
            "clueMoods" to safeMoods,
            "clueHint" to cleanHint,
            "bookId" to sanitizeBookId(book.bookId),
            "bookTitle" to book.title.trim().take(250),
            "bookAuthor" to book.author.trim().take(200),
            "coverUrl" to safeCover,
            "opened" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        ref.set(payload).await()
        ref.id
    }

    suspend fun unwrapBlindBookPack(packId: String): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "blindBookPacks/$packId") {
            requireUid()
            db.collection("blindBookPacks").document(packId).update(
                mapOf(
                    "opened" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    // --- 4. Growing Community Quote Wall ---

    fun observeClubQuotes(expectedUid: String): Flow<List<ClubSharedQuote>> = flow {
        emitAll(
            db.collection("clubQuotes")
                .whereEqualTo("visibility", "public")
                .limit(80)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClubSharedQuote::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { logIfActive(expectedUid, it, OperationType.LIST, "clubQuotes"); throw it }
        )
    }

    suspend fun shareQuoteToClubWall(
        userName: String,
        bookId: String,
        bookTitle: String,
        bookAuthor: String,
        text: String,
        themeKey: String,
        highlightText: String? = null,
        highlightColorKey: String? = null,
        isOfficialCurated: Boolean = false,
    ): Result<String> = runFirestoreOp(OperationType.CREATE, "clubQuotes") {
        val uid = requireUid()
        val cleanText = text.trim().take(1200)
        require(cleanText.length >= 3) { "Alıntı en az 3 karakter olmalıdır." }
        val ref = db.collection("clubQuotes").document()
        val payload = mapOf<String, Any?>(
            "userId" to uid,
            "userName" to userName.trim().take(80).ifBlank { "Okur" },
            "bookId" to sanitizeBookId(bookId.ifBlank { "quote_$bookTitle" }),
            "bookTitle" to bookTitle.trim().take(250).ifBlank { "Kitap" },
            "bookAuthor" to bookAuthor.trim().take(200).ifBlank { "Yazar" },
            "text" to cleanText,
            "themeKey" to QuoteThemeKey.fromKey(themeKey).key,
            "highlightText" to highlightText?.trim()?.take(300)?.takeIf { it.isNotBlank() },
            "highlightColorKey" to highlightColorKey?.trim()?.take(32)?.takeIf { it.isNotBlank() },
            "likedByUids" to emptyList<String>(),
            "isOfficialCurated" to isOfficialCurated,
            "visibility" to "public",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        ref.set(payload).await()
        ref.id
    }

    suspend fun toggleLikeClubQuote(quote: ClubSharedQuote): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "clubQuotes/${quote.id}") {
            val uid = requireUid()
            val updated = if (uid in quote.likedByUids) {
                quote.likedByUids - uid
            } else {
                (quote.likedByUids + uid).distinct().take(500)
            }
            db.collection("clubQuotes").document(quote.id).update(
                mapOf(
                    "likedByUids" to updated,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun deleteClubQuote(quoteId: String): Result<Unit> =
        runFirestoreOp(OperationType.DELETE, "clubQuotes/$quoteId") {
            requireUid()
            db.collection("clubQuotes").document(quoteId).delete().await()
        }

    // --- 5. Weekly Admin Discussions & Member Replies ---

    fun observeClubDiscussions(expectedUid: String): Flow<List<ClubDiscussion>> = flow {
        emitAll(
            db.collection("clubDiscussions")
                .whereEqualTo("visibility", "public")
                .limit(12)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClubDiscussion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { logIfActive(expectedUid, it, OperationType.LIST, "clubDiscussions"); throw it }
        )
    }

    fun observeDiscussionReplies(expectedUid: String, discussionId: String): Flow<List<ClubDiscussionReply>> = flow {
        emitAll(
            db.collection("clubDiscussions").document(discussionId).collection("replies")
                .limit(60)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ClubDiscussionReply::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { logIfActive(expectedUid, it, OperationType.LIST, "clubDiscussions/$discussionId/replies"); throw it }
        )
    }

    suspend fun createClubDiscussion(
        questionTitle: String,
        questionPrompt: String,
        weekLabel: String,
    ): Result<String> = runFirestoreOp(OperationType.CREATE, "clubDiscussions") {
        val uid = requireUid()
        val cleanTitle = questionTitle.trim().take(180)
        require(cleanTitle.isNotEmpty()) { "Tartışma sorusu boş olamaz." }
        val ref = db.collection("clubDiscussions").document()
        val payload = mapOf<String, Any>(
            "questionTitle" to cleanTitle,
            "questionPrompt" to questionPrompt.trim().take(800),
            "weekLabel" to weekLabel.trim().take(40).ifBlank { "Bu Hafta" },
            "createdByUid" to uid,
            "status" to "open",
            "visibility" to "public",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        ref.id
    }

    suspend fun postDiscussionReply(
        discussionId: String,
        userName: String,
        text: String,
    ): Result<String> = runFirestoreOp(OperationType.CREATE, "clubDiscussions/$discussionId/replies") {
        val uid = requireUid()
        val cleanText = text.trim().take(800)
        require(cleanText.isNotEmpty()) { "Yanıt boş olamaz." }
        val ref = db.collection("clubDiscussions").document(discussionId).collection("replies").document()
        val payload = mapOf<String, Any>(
            "userId" to uid,
            "userName" to userName.trim().take(80).ifBlank { "Okur" },
            "text" to cleanText,
            "createdAt" to FieldValue.serverTimestamp(),
        )
        ref.set(payload).await()
        ref.id
    }

    suspend fun deleteClubPoll(pollId: String): Result<Unit> =
        runFirestoreOp(OperationType.DELETE, "clubPolls/$pollId") {
            requireUid()
            db.collection("clubPolls").document(pollId).delete().await()
        }

    suspend fun deleteClubMarathon(marathonId: String): Result<Unit> =
        runFirestoreOp(OperationType.DELETE, "clubMarathons/$marathonId") {
            requireUid()
            db.collection("clubMarathons").document(marathonId).delete().await()
        }

    suspend fun deleteBlindBookPack(packId: String): Result<Unit> =
        runFirestoreOp(OperationType.DELETE, "blindBookPacks/$packId") {
            requireUid()
            db.collection("blindBookPacks").document(packId).delete().await()
        }

    suspend fun deleteClubDiscussion(discussionId: String): Result<Unit> =
        runFirestoreOp(OperationType.DELETE, "clubDiscussions/$discussionId") {
            requireUid()
            db.collection("clubDiscussions").document(discussionId).delete().await()
        }

    suspend fun deleteDiscussionReply(discussionId: String, replyId: String): Result<Unit> =
        runFirestoreOp(OperationType.DELETE, "clubDiscussions/$discussionId/replies/$replyId") {
            requireUid()
            db.collection("clubDiscussions").document(discussionId)
                .collection("replies").document(replyId).delete().await()
        }

    // --- 6. Extended Personal Updates (Quote Studio, Characters, Custom Cover, Price, Weekend Goals, Trophy, Quick Pages) ---

    suspend fun updateQuoteStudio(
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
    ): Result<Unit> = runFirestoreOp(OperationType.UPDATE, "users/quotes/$quoteId") {
        val uid = requireUid()
        val updates = mutableMapOf<String, Any>(
            "text" to text.trim().take(1500),
            "themeKey" to QuoteThemeKey.fromKey(themeKey).key,
            "highlightText" to highlightText.orEmpty().trim().take(500),
            "highlightColorKey" to highlightColorKey.orEmpty().trim().take(32),
            "fontStyleKey" to fontStyleKey.orEmpty().trim().take(32),
            "alignmentKey" to alignmentKey.orEmpty().trim().take(16),
            "personalNote" to personalNote.orEmpty().trim().take(600),
            "tags" to tags.map { it.trim().take(24) }.filter { it.isNotBlank() }.distinct().take(6),
            "isFavorite" to isFavorite,
            "showCover" to showCover,
            "showSignature" to showSignature,
            "customBgPath" to customBgPath.orEmpty().trim().take(500),
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        db.collection("users").document(uid).collection("quotes").document(quoteId)
            .update(updates).await()
    }

    suspend fun toggleQuoteFavorite(quote: BookQuote): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "users/quotes/${quote.id}") {
            val uid = requireUid()
            db.collection("users").document(uid).collection("quotes").document(quote.id)
                .update(
                    mapOf(
                        "isFavorite" to !quote.isFavorite,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }

    suspend fun updateBookCharacters(bookId: String, entries: List<BookCharacterEntry>): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "users/books/$bookId") {
            val uid = requireUid()
            val encoded = entries.map { it.encode() }.filter { it.isNotBlank() }.take(30)
            db.collection("users").document(uid).collection("books").document(sanitizeBookId(bookId))
                .update(
                    mapOf(
                        "characterNotes" to encoded,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }

    suspend fun updateBookCustomCover(bookId: String, localPath: String?, remoteCoverUrl: String? = null, pageCount: Int? = null): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "users/books/$bookId") {
            val uid = requireUid()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (localPath != null) updates["customLocalCoverPath"] = localPath.take(500)
            if (!remoteCoverUrl.isNullOrBlank() && remoteCoverUrl.startsWith("https://")) {
                updates["coverUrl"] = remoteCoverUrl.take(500)
            }
            if (pageCount != null && pageCount in 1..20000) {
                updates["pageCount"] = pageCount.toLong()
            }
            db.collection("users").document(uid).collection("books").document(sanitizeBookId(bookId))
                .update(updates).await()
        }

    suspend fun updateBookPrice(bookId: String, priceTry: Int): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "users/books/$bookId") {
            val uid = requireUid()
            db.collection("users").document(uid).collection("books").document(sanitizeBookId(bookId))
                .update(
                    mapOf(
                        "priceTry" to priceTry.coerceIn(0, 100000).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
        }

    suspend fun updateWeekendGoals(weekendPages: Int, weekendMinutes: Int): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "users/profile") {
            val uid = requireUid()
            db.collection("users").document(uid).update(
                mapOf(
                    "weekendPageGoal" to weekendPages.coerceIn(1, 1000).toLong(),
                    "weekendMinuteGoal" to weekendMinutes.coerceIn(1, 600).toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun pinTrophy(trophyId: String?): Result<Unit> =
        runFirestoreOp(OperationType.UPDATE, "users/profile") {
            val uid = requireUid()
            db.collection("users").document(uid).update(
                mapOf(
                    "pinnedTrophyId" to trophyId.orEmpty().take(64),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }

    suspend fun logReadingSessionWithMood(
        bookId: String,
        bookTitle: String,
        durationSeconds: Int,
        pagesRead: Int,
        sessionMoodKey: String?,
    ): Result<String> = runFirestoreOp(OperationType.CREATE, "users/readingSessions") {
        val uid = requireUid()
        val ref = db.collection("users").document(uid).collection("readingSessions").document()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY).toLong()
        val payload = mapOf<String, Any?>(
            "userId" to uid,
            "bookId" to sanitizeBookId(bookId.ifBlank { "daily_reading" }),
            "bookTitle" to bookTitle.trim().take(250).ifBlank { "Günlük Okuma" },
            "durationSeconds" to durationSeconds.coerceIn(0, 43200).toLong(),
            "pagesRead" to pagesRead.coerceIn(0, 2000).toLong(),
            "sessionDate" to todayIsoDate(),
            "sessionMood" to sessionMoodKey?.trim()?.take(32)?.takeIf { it.isNotBlank() },
            "hourOfDay" to hour,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null }
        ref.set(payload).await()
        ref.id
    }

    private suspend fun <T> runFirestoreOp(
        opType: OperationType,
        path: String,
        block: suspend () -> T,
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, opType, path)
        Result.failure(e)
    }

    private fun logIfActive(expectedUid: String, error: Throwable, op: OperationType, path: String) {
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val ex = fsErr ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(ex, op, path)
        }
    }
}
