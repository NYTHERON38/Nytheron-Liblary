package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.AdminUserDetailData
import com.example.data.model.BookQuote
import com.example.data.model.BookRecommendation
import com.example.data.model.BookReview
import com.example.data.model.CatalogBook
import com.example.data.model.ClubActivity
import com.example.data.model.ClubActivityType
import com.example.data.model.ClubProfile
import com.example.data.model.ListColorKey
import com.example.data.model.PageReadingNote
import com.example.data.model.ReadingList
import com.example.data.model.ReadingSession
import com.example.data.model.ReadingStatsSummary
import com.example.data.model.ReadingStatus
import com.example.data.model.UserBook
import com.example.data.model.UserProfile
import com.example.data.model.VocabEntry
import com.example.data.model.WishlistItem
import com.example.data.model.WishlistPriority
import com.example.data.model.isAdminEmail
import com.example.data.model.sanitizeBookId
import com.example.data.model.todayIsoDate
import com.example.ui.utils.ImportedCsvBook
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LibraryRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Bu işlem için Google hesabınızla giriş yapmalısınız.")
        }
        return uid
    }

    // --- User Profile ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.GET, path)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        photoUrl: String?,
        email: String? = null,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val safeEmail = email?.trim()?.take(150)?.takeIf { it.isNotBlank() }
            val safePhoto = photoUrl?.trim()?.take(500)?.takeIf { it.isNotBlank() }
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().take(80).ifBlank { "Okur" }
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "readingGoal" to 24L,
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "lastActiveAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (safeEmail != null && existing.getString("email").isNullOrBlank()) {
                    updates["email"] = safeEmail
                }
                if (safePhoto != null && existing.getString("photoUrl").isNullOrBlank()) {
                    updates["photoUrl"] = safePhoto
                }
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReadingGoal(goal: Int): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val bounded = goal.coerceIn(1, 500).toLong()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "readingGoal" to bounded,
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

    suspend fun updateDailyGoals(
        dailyPageGoal: Int,
        dailyMinuteGoal: Int,
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val safePages = dailyPageGoal.coerceIn(1, 1000).toLong()
            val safeMinutes = dailyMinuteGoal.coerceIn(1, 600).toLong()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "dailyPageGoal" to safePages,
                    "dailyMinuteGoal" to safeMinutes,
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

    suspend fun updateDisplayName(name: String): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val clean = name.trim().take(80)
            require(clean.isNotEmpty()) { "İsim boş olamaz." }
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "displayName" to clean,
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

    // --- User Books Shelf ---

    fun observeUserBooks(userId: String): Flow<List<UserBook>> = flow {
        val path = "users/$userId/books"
        emitAll(
            db.collection("users").document(userId).collection("books")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserBook::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun upsertBookStatus(
        book: CatalogBook,
        status: ReadingStatus,
        existingBook: UserBook? = null,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val bookId = sanitizeBookId(book.bookId)
            val ref = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = ref.path

            val today = todayIsoDate()
            if (existingBook != null && existingBook.createdAt != null) {
                val targetPage = when (status) {
                    ReadingStatus.READ -> (existingBook.pageCount ?: book.pageCount?.toLong() ?: existingBook.currentPage)
                    ReadingStatus.WANT_TO_READ -> 0L
                    ReadingStatus.READING -> existingBook.currentPage
                }.coerceIn(0L, 20000L)
                val updates = mutableMapOf<String, Any>(
                    "status" to status.key,
                    "currentPage" to targetPage,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (status == ReadingStatus.READING && existingBook.startedDate.isNullOrBlank()) {
                    updates["startedDate"] = today
                }
                if (status == ReadingStatus.READ && existingBook.finishedDate.isNullOrBlank()) {
                    updates["finishedDate"] = today
                    if (existingBook.startedDate.isNullOrBlank()) {
                        updates["startedDate"] = today
                    }
                }
                ref.update(updates).await()
            } else {
                val safePageCount = book.pageCount?.coerceIn(0, 20000)?.toLong()
                val initialPage = if (status == ReadingStatus.READ) (safePageCount ?: 0L) else 0L
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "bookId" to bookId,
                    "title" to book.title.trim().take(250).ifBlank { "İsimsiz Kitap" },
                    "author" to book.author.trim().take(200).ifBlank { "Bilinmeyen Yazar" },
                    "coverUrl" to book.coverUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "isbn" to book.isbn?.trim()?.take(32)?.takeIf { it.isNotBlank() },
                    "publishYear" to book.publishYear?.takeIf { it in 0..2100 }?.toLong(),
                    "pageCount" to safePageCount,
                    "status" to status.key,
                    "currentPage" to initialPage,
                    "rating" to 0L,
                    "startedDate" to if (status == ReadingStatus.READING || status == ReadingStatus.READ) today else null,
                    "finishedDate" to if (status == ReadingStatus.READ) today else null,
                    "rereadCount" to 0L,
                    "favorite" to false,
                    "subjects" to book.subjects.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addManualBook(
        title: String,
        author: String,
        pageCount: Int?,
        publishYear: Int?,
        isbn: String?,
        seriesName: String?,
        seriesOrder: Int?,
        coverUrl: String?,
        status: ReadingStatus,
    ): Result<CatalogBook> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(250)
            val cleanAuthor = author.trim().take(200)
            require(cleanTitle.isNotEmpty()) { "Kitap adı boş olamaz." }
            require(cleanAuthor.isNotEmpty()) { "Yazar adı boş olamaz." }

            val bookId = sanitizeBookId("manual_${System.currentTimeMillis()}")
            val ref = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = ref.path
            val safePages = pageCount?.takeIf { it in 1..20000 }?.toLong()
            val safeYear = publishYear?.takeIf { it in 1000..2100 }?.toLong()
            val cleanIsbn = isbn?.trim()?.take(32)?.takeIf { it.isNotBlank() }
            val cleanSeries = seriesName?.trim()?.take(120)?.takeIf { it.isNotBlank() }
            val safeSeriesOrder = if (cleanSeries != null) seriesOrder?.takeIf { it in 1..200 }?.toLong() else null
            val cleanCover = coverUrl?.trim()?.take(500)?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            val today = todayIsoDate()
            val initialPage = if (status == ReadingStatus.READ) (safePages ?: 0L) else 0L

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "bookId" to bookId,
                "title" to cleanTitle,
                "author" to cleanAuthor,
                "coverUrl" to cleanCover,
                "isbn" to cleanIsbn,
                "manualEntry" to true,
                "publishYear" to safeYear,
                "pageCount" to safePages,
                "status" to status.key,
                "currentPage" to initialPage,
                "rating" to 0L,
                "seriesName" to cleanSeries,
                "seriesOrder" to safeSeriesOrder,
                "startedDate" to if (status == ReadingStatus.READING || status == ReadingStatus.READ) today else null,
                "finishedDate" to if (status == ReadingStatus.READ) today else null,
                "rereadCount" to 0L,
                "favorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()

            Result.success(
                CatalogBook(
                    bookId = bookId,
                    workKey = "/works/$bookId",
                    title = cleanTitle,
                    author = cleanAuthor,
                    coverUrl = cleanCover,
                    thumbnailUrl = cleanCover,
                    publishYear = safeYear?.toInt(),
                    pageCount = safePages?.toInt(),
                    isbn = cleanIsbn,
                    sourceLabel = "Manuel Kayıt",
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBookDatesAndReread(
        bookId: String,
        startedDate: String,
        finishedDate: String,
        rereadCount: Int,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeBookId(bookId)
            val dateRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
            val safeStart = startedDate.trim().let { if (it.isEmpty() || dateRegex.matches(it)) it else "" }
            val safeFinish = finishedDate.trim().let { if (it.isEmpty() || dateRegex.matches(it)) it else "" }
            val safeReread = rereadCount.coerceIn(0, 99).toLong()
            val ref = db.collection("users").document(uid).collection("books").document(cleanId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "startedDate" to safeStart,
                    "finishedDate" to safeFinish,
                    "rereadCount" to safeReread,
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

    suspend fun updateBookSeries(
        bookId: String,
        seriesName: String,
        seriesOrder: Int?,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeBookId(bookId)
            val cleanName = seriesName.trim().take(120)
            val safeOrder = if (cleanName.isBlank()) 0L else (seriesOrder ?: 0).coerceIn(0, 200).toLong()
            val ref = db.collection("users").document(uid).collection("books").document(cleanId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "seriesName" to cleanName,
                    "seriesOrder" to safeOrder,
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

    suspend fun updateBookSubRatings(
        book: CatalogBook,
        pacingRating: Int,
        plotRating: Int,
        styleRating: Int,
        existingBook: UserBook?,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val bookId = sanitizeBookId(book.bookId)
            val safePacing = pacingRating.coerceIn(0, 5).toLong()
            val safePlot = plotRating.coerceIn(0, 5).toLong()
            val safeStyle = styleRating.coerceIn(0, 5).toLong()
            val ref = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = ref.path
            if (existingBook != null && existingBook.createdAt != null) {
                ref.update(
                    mapOf(
                        "pacingRating" to safePacing,
                        "plotRating" to safePlot,
                        "styleRating" to safeStyle,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val safePageCount = book.pageCount?.coerceIn(0, 20000)?.toLong()
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "bookId" to bookId,
                    "title" to book.title.trim().take(250).ifBlank { "İsimsiz Kitap" },
                    "author" to book.author.trim().take(200).ifBlank { "Bilinmeyen Yazar" },
                    "coverUrl" to book.coverUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "publishYear" to book.publishYear?.takeIf { it in 0..2100 }?.toLong(),
                    "pageCount" to safePageCount,
                    "status" to ReadingStatus.READ.key,
                    "currentPage" to (safePageCount ?: 0L),
                    "rating" to 0L,
                    "pacingRating" to safePacing,
                    "plotRating" to safePlot,
                    "styleRating" to safeStyle,
                    "favorite" to false,
                    "subjects" to book.subjects.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBookRating(
        book: CatalogBook,
        rating: Int,
        existingBook: UserBook?,
    ): Result<Unit> = updateBookHalfStarRating(
        book = book,
        halfSteps = rating.coerceIn(0, 5) * 2,
        existingBook = existingBook,
    )

    suspend fun updateBookHalfStarRating(
        book: CatalogBook,
        halfSteps: Int,
        existingBook: UserBook?,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val bookId = sanitizeBookId(book.bookId)
            val safeHalfSteps = halfSteps.coerceIn(0, 10)
            val safeLegacyRating = if (safeHalfSteps <= 0) 0L else ((safeHalfSteps + 1) / 2).coerceIn(1, 5).toLong()
            val ref = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = ref.path
            if (existingBook != null && existingBook.createdAt != null) {
                ref.update(
                    mapOf(
                        "rating" to safeLegacyRating,
                        "ratingHalfSteps" to safeHalfSteps.toLong(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val safePageCount = book.pageCount?.coerceIn(0, 20000)?.toLong()
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "bookId" to bookId,
                    "title" to book.title.trim().take(250).ifBlank { "İsimsiz Kitap" },
                    "author" to book.author.trim().take(200).ifBlank { "Bilinmeyen Yazar" },
                    "coverUrl" to book.coverUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "publishYear" to book.publishYear?.takeIf { it in 0..2100 }?.toLong(),
                    "pageCount" to safePageCount,
                    "status" to ReadingStatus.READ.key,
                    "currentPage" to (safePageCount ?: 0L),
                    "rating" to safeLegacyRating,
                    "ratingHalfSteps" to safeHalfSteps.toLong(),
                    "favorite" to false,
                    "subjects" to book.subjects.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleBookFavorite(
        book: CatalogBook,
        favorite: Boolean,
        existingBook: UserBook?,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val bookId = sanitizeBookId(book.bookId)
            val ref = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = ref.path
            if (existingBook != null && existingBook.createdAt != null) {
                ref.update(
                    mapOf(
                        "favorite" to favorite,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "bookId" to bookId,
                    "title" to book.title.trim().take(250).ifBlank { "İsimsiz Kitap" },
                    "author" to book.author.trim().take(200).ifBlank { "Bilinmeyen Yazar" },
                    "coverUrl" to book.coverUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "publishYear" to book.publishYear?.takeIf { it in 0..2100 }?.toLong(),
                    "pageCount" to book.pageCount?.coerceIn(0, 20000)?.toLong(),
                    "status" to ReadingStatus.WANT_TO_READ.key,
                    "currentPage" to 0L,
                    "rating" to 0L,
                    "favorite" to favorite,
                    "subjects" to book.subjects.take(10),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBookProgress(
        bookId: String,
        currentPage: Int,
        totalPages: Int?,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeBookId(bookId)
            val safePage = currentPage.coerceIn(0, 20000).toLong()
            val ref = db.collection("users").document(uid).collection("books").document(cleanId)
            docPath = ref.path
            val updates = mutableMapOf<String, Any>(
                "currentPage" to safePage,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (totalPages != null && totalPages in 1..20000) {
                updates["pageCount"] = totalPages.toLong()
                if (safePage >= totalPages.toLong()) {
                    updates["status"] = ReadingStatus.READ.key
                }
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBookNotes(
        bookId: String,
        notes: String,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeBookId(bookId)
            val safeNotes = notes.trim().take(2000)
            val ref = db.collection("users").document(uid).collection("books").document(cleanId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "notes" to safeNotes,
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

    suspend fun updateBookCover(
        bookId: String,
        newCoverUrl: String,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeBookId(bookId)
            val cleanUrl = newCoverUrl.trim().take(500)
            require(cleanUrl.startsWith("https://")) { "Kapak bağlantısı https:// ile başlamalıdır." }
            val ref = db.collection("users").document(uid).collection("books").document(cleanId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "coverUrl" to cleanUrl,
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

    suspend fun removeBookFromShelf(bookId: String): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val cleanId = sanitizeBookId(bookId)
            val ref = db.collection("users").document(uid).collection("books").document(cleanId)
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

    // --- Custom Reading Lists ---

    fun observeReadingLists(userId: String): Flow<List<ReadingList>> = flow {
        val path = "users/$userId/readingLists"
        emitAll(
            db.collection("users").document(userId).collection("readingLists")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ReadingList::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun createReadingList(
        name: String,
        description: String,
        colorKey: ListColorKey,
    ): Result<String> {
        var docPath = "users/unknown/readingLists"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Liste adı boş olamaz." }
            val cleanDesc = description.trim().take(400).takeIf { it.isNotEmpty() }
            val ref = db.collection("users").document(uid).collection("readingLists").document()
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "name" to cleanName,
                "description" to cleanDesc,
                "colorKey" to colorKey.key,
                "bookIds" to emptyList<String>(),
                "bookCount" to 0L,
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

    suspend fun updateReadingList(
        listId: String,
        name: String,
        description: String,
        colorKey: ListColorKey,
    ): Result<Unit> {
        var docPath = "users/unknown/readingLists/$listId"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Liste adı boş olamaz." }
            val ref = db.collection("users").document(uid).collection("readingLists").document(listId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(400),
                    "colorKey" to colorKey.key,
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

    suspend fun toggleBookInList(
        list: ReadingList,
        book: CatalogBook,
        existingBookOnShelf: UserBook?,
    ): Result<Boolean> {
        var docPath = "users/unknown/readingLists/${list.id}"
        return try {
            val uid = requireUserId()
            val cleanBookId = sanitizeBookId(book.bookId)
            val isAlreadyInList = cleanBookId in list.bookIds
            val updatedIds = if (isAlreadyInList) {
                list.bookIds.filter { it != cleanBookId }
            } else {
                require(list.bookIds.size < 100) { "Bir listede en fazla 100 kitap olabilir." }
                list.bookIds + cleanBookId
            }

            if (!isAlreadyInList && existingBookOnShelf == null) {
                // Ensure the book is also tracked on the user's shelf so cover/title render cleanly inside the list
                upsertBookStatus(book, ReadingStatus.WANT_TO_READ, null).getOrThrow()
            }

            val ref = db.collection("users").document(uid).collection("readingLists").document(list.id)
            docPath = ref.path
            ref.update(
                mapOf(
                    "bookIds" to updatedIds,
                    "bookCount" to updatedIds.size.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(!isAlreadyInList)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReadingList(listId: String): Result<Unit> {
        var docPath = "users/unknown/readingLists/$listId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("readingLists").document(listId)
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

    // --- Community Book Reviews ---

    fun observeBookReviews(userId: String, bookId: String): Flow<List<BookReview>> = flow {
        val cleanBookId = sanitizeBookId(bookId)
        val path = "bookReviews?bookId=$cleanBookId"
        emitAll(
            db.collection("bookReviews")
                .whereEqualTo("bookId", cleanBookId)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeMyReviews(userId: String): Flow<List<BookReview>> = flow {
        val path = "bookReviews?userId=$userId"
        emitAll(
            db.collection("bookReviews")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookReview::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveBookReview(
        book: CatalogBook,
        authorName: String,
        authorPhotoUrl: String?,
        rating: Int,
        comment: String,
        spoiler: Boolean,
    ): Result<Unit> {
        var docPath = "bookReviews"
        return try {
            val uid = requireUserId()
            val cleanBookId = sanitizeBookId(book.bookId)
            val reviewId = "${cleanBookId}_${uid}".take(128)
            val safeComment = comment.trim().take(2000)
            require(safeComment.isNotEmpty()) { "Yorum metni boş olamaz." }
            val safeRating = rating.coerceIn(1, 5).toLong()
            val safeAuthorName = authorName.trim().take(80).ifBlank { "Okur" }

            val ref = db.collection("bookReviews").document(reviewId)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "rating" to safeRating,
                        "comment" to safeComment,
                        "spoiler" to spoiler,
                        "authorName" to safeAuthorName,
                        "authorPhotoUrl" to (authorPhotoUrl?.take(500) ?: ""),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "bookId" to cleanBookId,
                    "bookTitle" to book.title.trim().take(250).ifBlank { "İsimsiz Kitap" },
                    "bookAuthor" to book.author.trim().take(200).ifBlank { "Bilinmeyen Yazar" },
                    "coverUrl" to book.coverUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "authorName" to safeAuthorName,
                    "authorPhotoUrl" to authorPhotoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "rating" to safeRating,
                    "comment" to safeComment,
                    "spoiler" to spoiler,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBookReview(reviewId: String): Result<Unit> {
        var docPath = "bookReviews/$reviewId"
        return try {
            requireUserId()
            val ref = db.collection("bookReviews").document(reviewId)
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

    // --- Saved Book Quotes ---

    fun observeQuotes(userId: String): Flow<List<com.example.data.model.BookQuote>> = flow {
        val path = "users/$userId/quotes"
        emitAll(
            db.collection("users").document(userId).collection("quotes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        com.example.data.model.BookQuote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun saveQuote(
        book: CatalogBook,
        text: String,
        pageNumber: Int?,
        themeKey: com.example.data.model.QuoteThemeKey,
    ): Result<String> {
        var docPath = "users/unknown/quotes"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(1500)
            require(cleanText.isNotEmpty()) { "Alıntı metni boş olamaz." }
            val cleanBookId = sanitizeBookId(book.bookId)
            val ref = db.collection("users").document(uid).collection("quotes").document()
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "bookId" to cleanBookId,
                "bookTitle" to book.title.trim().take(250).ifBlank { "İsimsiz Kitap" },
                "bookAuthor" to book.author.trim().take(200).ifBlank { "Bilinmeyen Yazar" },
                "text" to cleanText,
                "pageNumber" to pageNumber?.takeIf { it in 0..20000 }?.toLong(),
                "themeKey" to themeKey.key,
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

    suspend fun updateQuoteTheme(
        quoteId: String,
        themeKey: com.example.data.model.QuoteThemeKey,
    ): Result<Unit> {
        var docPath = "users/unknown/quotes/$quoteId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("quotes").document(quoteId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "themeKey" to themeKey.key,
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

    suspend fun deleteQuote(quoteId: String): Result<Unit> {
        var docPath = "users/unknown/quotes/$quoteId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("quotes").document(quoteId)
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

    // --- Reading Sessions (for Streaks & Charts) ---

    fun observeReadingSessions(userId: String): Flow<List<com.example.data.model.ReadingSession>> = flow {
        val path = "users/$userId/readingSessions"
        emitAll(
            db.collection("users").document(userId).collection("readingSessions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        com.example.data.model.ReadingSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun logReadingSession(
        bookId: String,
        bookTitle: String,
        durationSeconds: Int,
        pagesRead: Int,
        sessionDate: String = com.example.data.model.todayIsoDate(),
    ): Result<String> {
        var docPath = "users/unknown/readingSessions"
        return try {
            val uid = requireUserId()
            val cleanBookId = sanitizeBookId(bookId)
            val safePages = pagesRead.coerceIn(0, 2000).toLong()
            val safeDuration = if (safePages >= 1L) {
                durationSeconds.coerceIn(0, 43200).toLong()
            } else {
                durationSeconds.coerceIn(1, 43200).toLong()
            }
            val safeDate = if (Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(sessionDate)) {
                sessionDate
            } else {
                com.example.data.model.todayIsoDate()
            }
            val ref = db.collection("users").document(uid).collection("readingSessions").document()
            docPath = ref.path
            val payload = mapOf<String, Any>(
                "userId" to uid,
                "bookId" to cleanBookId,
                "bookTitle" to bookTitle.trim().take(250).ifBlank { "Günlük Okuma" },
                "durationSeconds" to safeDuration,
                "pagesRead" to safePages,
                "sessionDate" to safeDate,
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

    suspend fun logDailyCheckIn(
        bookId: String,
        bookTitle: String,
        pagesRead: Int,
        minutesRead: Int,
        existingBook: UserBook? = null,
    ): Result<String> {
        val safePages = pagesRead.coerceIn(0, 2000)
        val safeMinutes = minutesRead.coerceIn(0, 600)
        require(safePages > 0 || safeMinutes > 0) { "En az sayfa veya dakika girmelisiniz." }
        val result = logReadingSession(
            bookId = bookId.ifBlank { "daily_reading" },
            bookTitle = bookTitle.ifBlank { "Günlük Okuma" },
            durationSeconds = safeMinutes * 60,
            pagesRead = safePages,
            sessionDate = todayIsoDate(),
        )
        if (result.isSuccess && existingBook != null && safePages > 0) {
            val total = existingBook.pageCount?.toInt()?.takeIf { it > 0 }
            val nextPage = (existingBook.currentPage.toInt() + safePages).let { candidate ->
                if (total != null) candidate.coerceAtMost(total) else candidate
            }
            runCatching {
                updateBookProgress(existingBook.bookId.ifBlank { existingBook.id }, nextPage, total)
            }
        }
        return result
    }

    // --- Page-Based Reading Notes ---

    fun observeReadingNotes(userId: String): Flow<List<PageReadingNote>> = flow {
        val path = "users/$userId/readingNotes"
        emitAll(
            db.collection("users").document(userId).collection("readingNotes")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PageReadingNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<PageReadingNote> { it.pageNumber ?: -1L }
                            .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addReadingNote(
        book: CatalogBook,
        text: String,
        pageNumber: Int?,
        noteDate: String = todayIsoDate(),
    ): Result<String> {
        var docPath = "users/unknown/readingNotes"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(2000)
            require(cleanText.isNotEmpty()) { "Not metni boş olamaz." }
            val cleanBookId = sanitizeBookId(book.bookId)
            val safeDate = if (Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$").matches(noteDate)) noteDate else todayIsoDate()
            val ref = db.collection("users").document(uid).collection("readingNotes").document()
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "bookId" to cleanBookId,
                "bookTitle" to book.title.trim().take(250).ifBlank { "İsimsiz Kitap" },
                "text" to cleanText,
                "pageNumber" to pageNumber?.takeIf { it in 0..20000 }?.toLong(),
                "noteDate" to safeDate,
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

    suspend fun deleteReadingNote(noteId: String): Result<Unit> {
        var docPath = "users/unknown/readingNotes/$noteId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("readingNotes").document(noteId)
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

    // --- Personal Vocabulary Notebook ---

    fun observeVocabulary(userId: String): Flow<List<VocabEntry>> = flow {
        val path = "users/$userId/vocabulary"
        emitAll(
            db.collection("users").document(userId).collection("vocabulary")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VocabEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addVocabEntry(
        word: String,
        meaning: String,
        exampleSentence: String?,
        bookId: String?,
        bookTitle: String?,
        pageNumber: Int?,
    ): Result<String> {
        var docPath = "users/unknown/vocabulary"
        return try {
            val uid = requireUserId()
            val cleanWord = word.trim().take(100)
            val cleanMeaning = meaning.trim().take(600)
            require(cleanWord.isNotEmpty()) { "Kelime boş olamaz." }
            require(cleanMeaning.isNotEmpty()) { "Anlam alanı boş olamaz." }
            val ref = db.collection("users").document(uid).collection("vocabulary").document()
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "word" to cleanWord,
                "meaning" to cleanMeaning,
                "exampleSentence" to exampleSentence?.trim()?.take(600)?.takeIf { it.isNotBlank() },
                "bookId" to bookId?.takeIf { it.isNotBlank() }?.let { sanitizeBookId(it) },
                "bookTitle" to bookTitle?.trim()?.take(250)?.takeIf { it.isNotBlank() },
                "pageNumber" to pageNumber?.takeIf { it in 0..20000 }?.toLong(),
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

    suspend fun deleteVocabEntry(wordId: String): Result<Unit> {
        var docPath = "users/unknown/vocabulary/$wordId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("vocabulary").document(wordId)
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

    // --- Purchase Wishlist (Priority & Budget) ---

    fun observeWishlist(userId: String): Flow<List<WishlistItem>> = flow {
        val path = "users/$userId/wishlist"
        emitAll(
            db.collection("users").document(userId).collection("wishlist")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WishlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<WishlistItem> { it.purchased }
                            .thenBy {
                                when (it.priorityLevel) {
                                    WishlistPriority.HIGH -> 0
                                    WishlistPriority.MEDIUM -> 1
                                    WishlistPriority.LOW -> 2
                                }
                            }
                            .thenByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun addWishlistItem(
        title: String,
        author: String,
        bookId: String?,
        coverUrl: String?,
        priority: WishlistPriority,
        priceTry: Int?,
        storeNote: String?,
    ): Result<String> {
        var docPath = "users/unknown/wishlist"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(250)
            val cleanAuthor = author.trim().take(200).ifBlank { "Bilinmeyen Yazar" }
            require(cleanTitle.isNotEmpty()) { "Kitap adı boş olamaz." }
            val ref = db.collection("users").document(uid).collection("wishlist").document()
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "bookId" to bookId?.takeIf { it.isNotBlank() }?.let { sanitizeBookId(it) },
                "title" to cleanTitle,
                "author" to cleanAuthor,
                "coverUrl" to coverUrl?.trim()?.take(500)?.takeIf { it.isNotBlank() },
                "priority" to priority.key,
                "priceTry" to priceTry?.takeIf { it in 0..100000 }?.toLong(),
                "storeNote" to storeNote?.trim()?.take(300)?.takeIf { it.isNotBlank() },
                "purchased" to false,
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

    suspend fun toggleWishlistPurchased(itemId: String, purchased: Boolean): Result<Unit> {
        var docPath = "users/unknown/wishlist/$itemId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("wishlist").document(itemId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "purchased" to purchased,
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

    suspend fun deleteWishlistItem(itemId: String): Result<Unit> {
        var docPath = "users/unknown/wishlist/$itemId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("wishlist").document(itemId)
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

    // --- CSV Bulk Import ---

    suspend fun importCsvBook(
        item: ImportedCsvBook,
        resolvedCoverUrl: String? = null,
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val cleanTitle = item.title.trim().take(250)
            val cleanAuthor = item.author.trim().take(200).ifBlank { "Bilinmeyen Yazar" }
            require(cleanTitle.isNotEmpty()) { "Kitap adı boş olamaz." }

            val dateRegex = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")
            val stableHash = (cleanTitle.lowercase() + "|" + cleanAuthor.lowercase()).hashCode().toUInt().toString(16)
            val bookId = sanitizeBookId("imp_${stableHash}_${System.nanoTime().toString().takeLast(5)}")
            val ref = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = ref.path

            val cleanCover = (resolvedCoverUrl ?: item.coverUrl)
                ?.trim()
                ?.take(500)
                ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            val cleanIsbn = item.isbn?.trim()?.take(32)?.takeIf { it.isNotBlank() }
            val safePages = item.pageCount?.takeIf { it in 0..20000 }?.toLong()
            val safeCurrent = item.currentPage.coerceIn(0, 20000).toLong()
            val safeYear = item.publishYear?.takeIf { it in 0..2100 }?.toLong()
            val safeRating = item.rating.coerceIn(0, 5).toLong()
            val safeReread = item.rereadCount.coerceIn(0, 99).toLong()
            val safeSeries = item.seriesName?.trim()?.take(120)?.takeIf { it.isNotBlank() }
            val safeOrder = if (safeSeries != null) item.seriesOrder?.takeIf { it in 0..200 }?.toLong() else null
            val safeStarted = item.startedDate?.trim()?.takeIf { it.isEmpty() || dateRegex.matches(it) }
            val safeFinished = item.finishedDate?.trim()?.takeIf { it.isEmpty() || dateRegex.matches(it) }
            val safeNotes = item.notes?.trim()?.take(2000)?.takeIf { it.isNotBlank() }

            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "bookId" to bookId,
                "title" to cleanTitle,
                "author" to cleanAuthor,
                "coverUrl" to cleanCover,
                "isbn" to cleanIsbn,
                "manualEntry" to true,
                "publishYear" to safeYear,
                "pageCount" to safePages,
                "status" to item.status.key,
                "currentPage" to safeCurrent,
                "rating" to safeRating,
                "seriesName" to safeSeries,
                "seriesOrder" to safeOrder,
                "startedDate" to safeStarted,
                "finishedDate" to safeFinished,
                "rereadCount" to safeReread,
                "favorite" to item.favorite,
                "notes" to safeNotes,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Admin Read-Only Monitoring (strictly enforced by Firestore security rules) ---

    suspend fun fetchAllUsersForAdmin(): Result<List<UserProfile>> {
        val path = "users"
        return try {
            requireUserId()
            val email = auth.currentUser?.email
            if (!isAdminEmail(email)) {
                return Result.failure(SecurityException("Yönetici yetkisi gerekli."))
            }
            val snap = db.collection("users").get().await()
            val profiles = snap.toObjects(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).sortedByDescending {
                it.lastActiveAt?.toDate()?.time
                    ?: it.updatedAt?.toDate()?.time
                    ?: it.createdAt?.toDate()?.time
                    ?: 0L
            }
            Result.success(profiles)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchUserDetailForAdmin(profile: UserProfile): Result<AdminUserDetailData> {
        val targetUid = profile.userId.ifBlank { profile.id }
        val path = "users/$targetUid"
        return try {
            requireUserId()
            val email = auth.currentUser?.email
            if (!isAdminEmail(email)) {
                return Result.failure(SecurityException("Yönetici yetkisi gerekli."))
            }
            require(targetUid.isNotBlank()) { "Geçersiz kullanıcı kimliği." }
            val userDoc = db.collection("users").document(targetUid)
            coroutineScope {
                val booksDeferred = async {
                    userDoc.collection("books").get().await().toObjects(
                        UserBook::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                val wishlistDeferred = async {
                    userDoc.collection("wishlist").get().await().toObjects(
                        WishlistItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                val listsDeferred = async {
                    userDoc.collection("readingLists").get().await().toObjects(
                        ReadingList::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                val quotesDeferred = async {
                    userDoc.collection("quotes").get().await().toObjects(
                        BookQuote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                val sessionsDeferred = async {
                    userDoc.collection("readingSessions").get().await().toObjects(
                        ReadingSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                Result.success(
                    AdminUserDetailData(
                        profile = profile,
                        books = booksDeferred.await(),
                        wishlist = wishlistDeferred.await(),
                        readingLists = listsDeferred.await(),
                        quotes = quotesDeferred.await(),
                        sessions = sessionsDeferred.await(),
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun contributeCommunityBook(
        book: CatalogBook,
        sourceHost: String? = null,
    ): Result<Unit> {
        val cleanTitle = book.title.trim().take(250)
        val cleanAuthor = book.author.trim().take(200)
        if (cleanTitle.isEmpty() || cleanAuthor.isEmpty()) return Result.success(Unit)
        val rawId = "cm_${cleanTitle}_${cleanAuthor}".lowercase(java.util.Locale.ROOT)
        val docId = sanitizeBookId(rawId).take(120)
        val path = "communityCatalog/$docId"
        return try {
            val uid = requireUserId()
            val cleanCover = book.coverUrl?.trim()?.takeIf { it.startsWith("https://") && it.length <= 500 }
            val cleanIsbn = book.isbn?.trim()?.takeIf { it.isNotBlank() }?.take(32)
            val cleanDesc = book.description?.trim()?.takeIf { it.isNotBlank() }?.take(2000)
            val cleanHost = sourceHost?.trim()?.takeIf { it.isNotBlank() }?.take(120)
            val cleanPages = book.pageCount?.takeIf { it in 1..50000 }
            val cleanYear = book.publishYear?.takeIf { it in 1000..2100 }

            val ref = db.collection("communityCatalog").document(docId)
            val existing = runCatching { ref.get().await() }.getOrNull()
            if (existing != null && existing.exists()) {
                // Only update if current user is creator or admin
                val creatorUid = existing.getString("addedByUserId")
                val isCreatorOrAdmin = creatorUid == uid || isAdminEmail(auth.currentUser?.email)
                if (!isCreatorOrAdmin) return Result.success(Unit)
                val updates = buildMap<String, Any?> {
                    put("title", cleanTitle)
                    put("author", cleanAuthor)
                    if (cleanCover != null) put("coverUrl", cleanCover)
                    if (cleanPages != null) put("pageCount", cleanPages)
                    if (cleanYear != null) put("publishYear", cleanYear)
                    if (cleanIsbn != null) put("isbn", cleanIsbn)
                    if (cleanDesc != null) put("description", cleanDesc)
                    if (cleanHost != null) put("sourceHost", cleanHost)
                    put("updatedAt", FieldValue.serverTimestamp())
                }.filterValues { it != null }
                ref.update(updates).await()
            } else {
                val payload = mapOf(
                    "bookId" to docId,
                    "title" to cleanTitle,
                    "author" to cleanAuthor,
                    "coverUrl" to cleanCover,
                    "pageCount" to cleanPages,
                    "publishYear" to cleanYear,
                    "isbn" to cleanIsbn,
                    "description" to cleanDesc,
                    "sourceHost" to cleanHost,
                    "addedByUserId" to uid,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun searchCommunityCatalog(query: String, limit: Int = 10): List<CatalogBook> {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) return emptyList()
        if (auth.currentUser == null) return emptyList()
        return try {
            val snap = db.collection("communityCatalog")
                .whereEqualTo("visibility", "public")
                .limit(200)
                .get()
                .await()
            val tokens = normalizeCommunityTokens(cleanQuery)
            if (tokens.isEmpty()) return emptyList()
            val cleanedIsbnQuery = cleanQuery.filter { it.isDigit() || it == 'X' || it == 'x' }.uppercase()
            snap.documents.mapNotNull { doc ->
                val title = doc.getString("title")?.trim().orEmpty()
                val author = doc.getString("author")?.trim().orEmpty()
                if (title.isBlank() || author.isBlank()) return@mapNotNull null
                val isbn = doc.getString("isbn")?.trim()
                val haystack = normalizeCommunityText("$title $author ${isbn.orEmpty()}")
                val isbnExact = cleanedIsbnQuery.length >= 10 &&
                    isbn?.filter { it.isDigit() || it == 'X' || it == 'x' }?.equals(cleanedIsbnQuery, ignoreCase = true) == true
                val tokenMatch = tokens.all { t -> haystack.contains(t) }
                if (!isbnExact && !tokenMatch) return@mapNotNull null
                val bookId = doc.getString("bookId")?.takeIf { it.isNotBlank() } ?: doc.id
                val coverUrl = doc.getString("coverUrl")?.takeIf { it.startsWith("https://") }
                val sanitizedId = sanitizeBookId(bookId)
                CatalogBook(
                    bookId = sanitizedId,
                    workKey = "cm:$sanitizedId",
                    title = title,
                    author = author,
                    coverUrl = coverUrl,
                    thumbnailUrl = coverUrl,
                    publishYear = doc.getLong("publishYear")?.toInt(),
                    pageCount = doc.getLong("pageCount")?.toInt(),
                    subjects = listOf("Topluluk Kataloğu"),
                    description = doc.getString("description"),
                    isbn = isbn,
                    sourceLabel = "Topluluk",
                )
            }.take(limit)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun normalizeCommunityTokens(text: String): List<String> {
        val stopWords = setOf("kitap", "kitabi", "kiatbi", "roman", "romani", "nin", "nun", "ve", "ile")
        return normalizeCommunityText(text)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 2 && it !in stopWords }
            .distinct()
    }

    private fun normalizeCommunityText(text: String): String = text
        .lowercase(java.util.Locale.forLanguageTag("tr-TR"))
        .replace('ı', 'i')
        .replace('ğ', 'g')
        .replace('ü', 'u')
        .replace('ş', 's')
        .replace('ö', 'o')
        .replace('ç', 'c')

    // --- Reading Club: Zero-PII Friend Streaks, Activity Feed, Leaderboard & Recommendations ---

    fun observeClubProfiles(expectedUid: String): Flow<List<ClubProfile>> = flow {
        val path = "clubProfiles"
        emitAll(
            db.collection("clubProfiles")
                .whereEqualTo("visibility", "public")
                .limit(80)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClubProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<ClubProfile> { it.currentStreakDays }
                            .thenByDescending { it.monthlyPages }
                            .thenByDescending { it.yearlyBooks }
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(expectedUid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun syncClubProfile(
        displayName: String,
        photoUrl: String?,
        stats: ReadingStatsSummary,
        dailyPageGoal: Int,
        dailyMinuteGoal: Int,
        inviteCode: String? = null,
        readerPersona: String? = null,
        topMoods: List<String> = emptyList(),
        recentFinishedTitles: List<String> = emptyList(),
        duelWins: Int = 0,
        bingoCompletedCount: Int = 0,
    ): Result<Unit> {
        var docPath = "clubProfiles/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("clubProfiles").document(uid)
            docPath = ref.path
            val safeName = displayName.trim().take(100).ifBlank { "Okur" }
            val safePhoto = photoUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") }
            val safeInvite = inviteCode?.trim()?.uppercase()?.take(16)?.takeIf { it.isNotBlank() }
                ?: com.example.data.model.generateInviteCode(uid)
            val safePersona = readerPersona?.trim()?.take(80)?.takeIf { it.isNotBlank() }
            val safeMoods = topMoods.map { it.trim().take(24) }.filter { it.isNotBlank() }.distinct().take(3)
            val safeRecent = recentFinishedTitles.map { it.trim().take(120) }.filter { it.isNotBlank() }.take(5)
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "displayName" to safeName,
                "photoUrl" to safePhoto,
                "inviteCode" to safeInvite,
                "currentStreakDays" to stats.currentStreak.coerceIn(0, 10000).toLong(),
                "longestStreakDays" to stats.longestStreak.coerceIn(0, 10000).toLong(),
                "monthlyPages" to stats.monthlyPages.coerceIn(0, 500000).toLong(),
                "monthlyBooks" to stats.monthlyBooks.coerceIn(0, 5000).toLong(),
                "yearlyBooks" to stats.yearlyBooks.coerceIn(0, 10000).toLong(),
                "totalPagesRead" to stats.totalSessionPages.coerceIn(0, 5000000).toLong(),
                "dailyPageGoal" to dailyPageGoal.coerceIn(1, 1000).toLong(),
                "dailyMinuteGoal" to dailyMinuteGoal.coerceIn(1, 600).toLong(),
                "readerPersona" to safePersona,
                "topMoods" to safeMoods,
                "recentFinishedTitles" to safeRecent,
                "duelWins" to duelWins.coerceIn(0, 10000).toLong(),
                "bingoCompletedCount" to bingoCompletedCount.coerceIn(0, 1000).toLong(),
                "visibility" to "public",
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

    fun observeClubActivities(expectedUid: String): Flow<List<ClubActivity>> = flow {
        val path = "clubActivities"
        emitAll(
            db.collection("clubActivities")
                .whereEqualTo("visibility", "public")
                .limit(80)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ClubActivity::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(expectedUid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun postClubActivity(
        userName: String,
        userPhotoUrl: String?,
        type: ClubActivityType,
        bookId: String? = null,
        bookTitle: String? = null,
        bookAuthor: String? = null,
        coverUrl: String? = null,
        rating: Int? = null,
        streakDays: Int? = null,
        note: String? = null,
    ): Result<String> {
        var docPath = "clubActivities"
        return try {
            val uid = requireUserId()
            val ref = db.collection("clubActivities").document()
            docPath = ref.path
            val safeName = userName.trim().take(100).ifBlank { "Okur" }
            val safePhoto = userPhotoUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") }
            val safeCover = coverUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") }
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "userName" to safeName,
                "userPhotoUrl" to safePhoto,
                "activityType" to type.key,
                "bookId" to bookId?.takeIf { it.isNotBlank() }?.let { sanitizeBookId(it) },
                "bookTitle" to bookTitle?.trim()?.take(250)?.takeIf { it.isNotBlank() },
                "bookAuthor" to bookAuthor?.trim()?.take(200)?.takeIf { it.isNotBlank() },
                "coverUrl" to safeCover,
                "rating" to rating?.takeIf { it in 0..5 }?.toLong(),
                "streakDays" to streakDays?.takeIf { it in 1..10000 }?.toLong(),
                "note" to note?.trim()?.take(400)?.takeIf { it.isNotBlank() },
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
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

    fun observeBookRecommendations(expectedUid: String): Flow<List<BookRecommendation>> = flow {
        val path = "bookRecommendations"
        emitAll(
            db.collection("bookRecommendations")
                .whereEqualTo("visibility", "public")
                .limit(80)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        BookRecommendation::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfActive(expectedUid, error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    suspend fun sendBookRecommendation(
        fromUserName: String,
        toUserId: String,
        toUserName: String,
        book: CatalogBook,
        message: String,
    ): Result<String> {
        var docPath = "bookRecommendations"
        return try {
            val uid = requireUserId()
            val cleanMessage = message.trim().take(400)
            require(cleanMessage.isNotEmpty()) { "Öneri notu boş olamaz." }
            val ref = db.collection("bookRecommendations").document()
            docPath = ref.path
            val safeFromName = fromUserName.trim().take(100).ifBlank { "Okur" }
            val safeToId = toUserId.trim().take(128).ifBlank { "all" }
            val safeToName = toUserName.trim().take(100).ifBlank { "Tüm Kulüp" }
            val safeCover = book.coverUrl?.trim()?.take(500)?.takeIf { it.startsWith("https://") }
            val payload = mapOf<String, Any?>(
                "fromUserId" to uid,
                "fromUserName" to safeFromName,
                "toUserId" to safeToId,
                "toUserName" to safeToName,
                "bookId" to sanitizeBookId(book.bookId),
                "bookTitle" to book.title.trim().take(250).ifBlank { "İsimsiz Kitap" },
                "bookAuthor" to book.author.trim().take(200).ifBlank { "Bilinmeyen Yazar" },
                "coverUrl" to safeCover,
                "message" to cleanMessage,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteBookRecommendation(recId: String): Result<Unit> {
        var docPath = "bookRecommendations/$recId"
        return try {
            requireUserId()
            val ref = db.collection("bookRecommendations").document(recId)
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

    suspend fun deleteClubActivity(activityId: String): Result<Unit> {
        var docPath = "clubActivities/$activityId"
        return try {
            requireUserId()
            val ref = db.collection("clubActivities").document(activityId)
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

    // --- Admin User Moderation & Ban Enforcement (/bannedUsers/{userId}) ---

    fun observeMyBanStatus(userId: String): Flow<com.example.data.model.BannedUser?> = flow {
        val path = "bannedUsers/$userId"
        emitAll(
            db.collection("bannedUsers").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            com.example.data.model.BannedUser::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logStreamErrorIfActive(userId, error, OperationType.GET, path)
                    emit(null)
                }
        )
    }

    suspend fun fetchBannedUsersForAdmin(): Result<List<com.example.data.model.BannedUser>> {
        val docPath = "bannedUsers"
        return try {
            requireUserId()
            val snap = db.collection("bannedUsers")
                .limit(200)
                .get()
                .await()
            val banned = snap.toObjects(
                com.example.data.model.BannedUser::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            Result.success(banned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, docPath)
            Result.failure(e)
        }
    }

    suspend fun banUserAsAdmin(
        targetUid: String,
        displayName: String,
        email: String?,
        reason: String,
    ): Result<Unit> {
        var docPath = "bannedUsers/$targetUid"
        return try {
            val adminUid = requireUserId()
            require(targetUid.isNotBlank() && targetUid != adminUid) {
                "Kendi yönetici hesabınızı banlayamazsınız."
            }
            val cleanReason = reason.trim().take(500).ifBlank { "Topluluk kuralları ihlali" }
            val ref = db.collection("bannedUsers").document(targetUid)
            docPath = ref.path
            val payload = mapOf<String, Any?>(
                "userId" to targetUid,
                "displayName" to displayName.trim().take(100).ifBlank { "Okur" },
                "email" to email?.trim()?.take(150)?.takeIf { it.isNotBlank() },
                "reason" to cleanReason,
                "bannedByUid" to adminUid,
                "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun unbanUserAsAdmin(targetUid: String): Result<Unit> {
        var docPath = "bannedUsers/$targetUid"
        return try {
            requireUserId()
            val ref = db.collection("bannedUsers").document(targetUid)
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
