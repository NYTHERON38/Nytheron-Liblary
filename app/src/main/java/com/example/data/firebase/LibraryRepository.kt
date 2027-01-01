package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.BookReview
import com.example.data.model.CatalogBook
import com.example.data.model.ListColorKey
import com.example.data.model.PageReadingNote
import com.example.data.model.ReadingList
import com.example.data.model.ReadingStatus
import com.example.data.model.UserBook
import com.example.data.model.UserProfile
import com.example.data.model.VocabEntry
import com.example.data.model.WishlistItem
import com.example.data.model.WishlistPriority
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
    ): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val existing = ref.get().await()
            if (!existing.exists()) {
                val safeName = displayName.trim().take(80).ifBlank { "Okur" }
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "photoUrl" to photoUrl?.take(500)?.takeIf { it.isNotBlank() },
                    "readingGoal" to 24L,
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
    ): Result<Unit> {
        var docPath = "users/unknown/books"
        return try {
            val uid = requireUserId()
            val bookId = sanitizeBookId(book.bookId)
            val safeRating = rating.coerceIn(0, 5).toLong()
            val ref = db.collection("users").document(uid).collection("books").document(bookId)
            docPath = ref.path
            if (existingBook != null && existingBook.createdAt != null) {
                ref.update(
                    mapOf(
                        "rating" to safeRating,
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
                    "rating" to safeRating,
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
            val safeDuration = durationSeconds.coerceIn(1, 43200).toLong()
            val safePages = pagesRead.coerceIn(0, 2000).toLong()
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
                "bookTitle" to bookTitle.trim().take(250).ifBlank { "Okuma Oturumu" },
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
