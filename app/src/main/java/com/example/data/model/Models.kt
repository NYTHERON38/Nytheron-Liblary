package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ReadingStatus(val key: String, val labelTr: String, val shortLabelTr: String) {
    WANT_TO_READ("want_to_read", "Okumak İstiyorum", "İstiyorum"),
    READING("reading", "Okuyorum", "Okuyorum"),
    READ("read", "Okudum", "Okudum");

    companion object {
        fun fromKey(raw: String?): ReadingStatus =
            entries.firstOrNull { it.key == raw } ?: WANT_TO_READ
    }
}

enum class ListColorKey(val key: String, val labelTr: String) {
    FOREST("forest", "Kobalt"),
    TERRACOTTA("terracotta", "Mercan"),
    GOLD("gold", "Turkuaz"),
    SLATE("slate", "İndigo"),
    PLUM("plum", "Böğürtlen");

    companion object {
        fun fromKey(raw: String?): ListColorKey =
            entries.firstOrNull { it.key == raw } ?: FOREST
    }
}

/**
 * Pure domain model representing a Turkish book fetched over the internet.
 */
data class CatalogBook(
    val bookId: String,
    val workKey: String,
    val title: String,
    val author: String,
    val coverUrl: String? = null,
    val thumbnailUrl: String? = null,
    val publishYear: Int? = null,
    val pageCount: Int? = null,
    val averageRating: Double? = null,
    val ratingsCount: Int = 0,
    val subjects: List<String> = emptyList(),
    val description: String? = null,
    val isbn: String? = null,
    val sourceLabel: String? = null,
)

/**
 * Firestore document: /users/{userId}
 */
@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val readingGoal: Long = 24L,
    val dailyPageGoal: Long = 25L,
    val dailyMinuteGoal: Long = 20L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Firestore document: /users/{userId}/books/{bookKey}
 * Note: "id" is annotated with @DocumentId and NEVER stored inside document fields.
 */
@Keep
@IgnoreExtraProperties
data class UserBook(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val title: String = "",
    val author: String = "",
    val coverUrl: String? = null,
    val isbn: String? = null,
    val manualEntry: Boolean = false,
    val publishYear: Long? = null,
    val pageCount: Long? = null,
    val status: String = ReadingStatus.WANT_TO_READ.key,
    val currentPage: Long = 0L,
    val rating: Long = 0L,
    val pacingRating: Long = 0L,
    val plotRating: Long = 0L,
    val styleRating: Long = 0L,
    val seriesName: String? = null,
    val seriesOrder: Long? = null,
    val startedDate: String? = null,
    val finishedDate: String? = null,
    val rereadCount: Long = 0L,
    val favorite: Boolean = false,
    val notes: String? = null,
    val subjects: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val readingStatus: ReadingStatus
        get() = ReadingStatus.fromKey(status)

    val progressFraction: Float
        get() {
            val total = pageCount?.toInt() ?: 0
            if (total <= 0) return 0f
            return (currentPage.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        }

    fun toCatalogBook(): CatalogBook = CatalogBook(
        bookId = bookId.ifBlank { id },
        workKey = "/works/${bookId.ifBlank { id }}",
        title = title,
        author = author,
        coverUrl = coverUrl,
        thumbnailUrl = coverUrl,
        publishYear = publishYear?.toInt(),
        pageCount = pageCount?.toInt(),
        subjects = subjects,
        isbn = isbn,
        sourceLabel = if (manualEntry) "Manuel Kayıt" else null,
    )
}

/**
 * Firestore document: /users/{userId}/readingLists/{listId}
 */
@Keep
@IgnoreExtraProperties
data class ReadingList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val description: String? = null,
    val colorKey: String = ListColorKey.FOREST.key,
    val bookIds: List<String> = emptyList(),
    val bookCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val color: ListColorKey
        get() = ListColorKey.fromKey(colorKey)
}

/**
 * Firestore document: /bookReviews/{reviewId}
 * No PII (email, phone, address) is ever stored here.
 */
@Keep
@IgnoreExtraProperties
data class BookReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val bookAuthor: String = "",
    val coverUrl: String? = null,
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val rating: Long = 5L,
    val comment: String = "",
    val spoiler: Boolean = false,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class ExploreCategory(
    val id: String,
    val labelTr: String,
    val query: String,
    val sort: String? = null,
)

val DefaultExploreCategories = listOf(
    ExploreCategory(
        id = "featured",
        labelTr = "Öne Çıkanlar",
        query = "first_publish_year:[1900 TO 2026]",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "world",
        labelTr = "Dünya Yazarları",
        query = "author:\"Jack London\" OR author:\"J. K. Rowling\" OR author:\"Stefan Zweig\" OR author:\"Agatha Christie\" OR author:\"Franz Kafka\" OR author:\"George Orwell\" OR author:\"Leo Tolstoy\" OR author:\"Stephen King\" OR author:\"Victor Hugo\"",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "turkish",
        labelTr = "Türk Edebiyatı",
        query = "subject:\"Turkish fiction\" OR subject:\"Turkish literature\" OR author:\"Orhan Pamuk\" OR author:\"Sabahattin Ali\" OR author:\"Yaşar Kemal\" OR author:\"Ahmet Hamdi Tanpınar\" OR author:\"Oğuz Atay\"",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "bestsellers",
        labelTr = "Popüler",
        query = "first_publish_year:[2010 TO 2026]",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "selfhelp",
        labelTr = "Kişisel Gelişim",
        query = "subject:\"Self-actualization (Psychology)\" OR subject:\"Conduct of life\" OR subject:\"Success\" OR \"Atomik Alışkanlıklar\" OR \"kişisel gelişim\"",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "scifi",
        labelTr = "Bilim Kurgu",
        query = "subject:\"Science fiction\"",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "fantasy",
        labelTr = "Fantastik",
        query = "subject:\"Fantasy\"",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "mystery",
        labelTr = "Polisiye",
        query = "subject:\"Mystery\" OR subject:\"Detective\" OR subject:\"Thriller\"",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "history",
        labelTr = "Tarih",
        query = "subject:\"History\"",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "philosophy",
        labelTr = "Felsefe",
        query = "subject:\"Philosophy\"",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "psychology",
        labelTr = "Psikoloji",
        query = "subject:\"Psychology\"",
        sort = "readinglog",
    ),
    ExploreCategory(
        id = "biography",
        labelTr = "Biyografi",
        query = "subject:\"Biography\"",
        sort = "readinglog",
    ),
)

enum class AppThemeMode(val key: String, val labelTr: String) {
    SYSTEM("system", "Sistem"),
    LIGHT("light", "Gün Işığı"),
    DARK("dark", "Gece Safir");

    companion object {
        fun fromKey(raw: String?): AppThemeMode =
            entries.firstOrNull { it.key == raw } ?: SYSTEM
    }
}

enum class QuoteThemeKey(val key: String, val labelTr: String) {
    FOREST("forest", "Nytheron"),
    NIGHT("night", "Safir"),
    PARCHMENT("parchment", "Buz"),
    TERRACOTTA("terracotta", "Mercan"),
    GOLD("gold", "İndigo");

    companion object {
        fun fromKey(raw: String?): QuoteThemeKey =
            entries.firstOrNull { it.key == raw } ?: FOREST
    }
}

enum class SearchLanguageFilter(val key: String, val labelTr: String, val queryClause: String) {
    TURKISH("tur", "Türkçe", "language:tur"),
}

enum class SearchYearFilter(val key: String, val labelTr: String, val queryClause: String?) {
    ALL("all", "Tüm Yıllar", null),
    RECENT("recent", "2020+", "first_publish_year:[2020 TO 2030]"),
    MODERN("modern", "2000–2019", "first_publish_year:[2000 TO 2019]"),
    CENTURY("century", "1950–1999", "first_publish_year:[1950 TO 1999]"),
    CLASSIC("classic", "1950 Öncesi", "first_publish_year:[1000 TO 1949]"),
}

enum class SearchSortOption(val key: String, val labelTr: String, val apiParam: String?) {
    RELEVANCE("relevance", "Alaka", null),
    NEWEST("new", "En Yeni", "new"),
    RATING("rating", "En Yüksek Puan", "rating"),
}

data class SearchFilters(
    val language: SearchLanguageFilter = SearchLanguageFilter.TURKISH,
    val yearRange: SearchYearFilter = SearchYearFilter.ALL,
    val sort: SearchSortOption = SearchSortOption.RELEVANCE,
) {
    val activeCount: Int
        get() = listOf(
            yearRange != SearchYearFilter.ALL,
            sort != SearchSortOption.RELEVANCE,
        ).count { it }
}

/**
 * Firestore document: /users/{userId}/quotes/{quoteId}
 */
@Keep
@IgnoreExtraProperties
data class BookQuote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val bookAuthor: String = "",
    val text: String = "",
    val pageNumber: Long? = null,
    val themeKey: String = QuoteThemeKey.FOREST.key,
    @ServerTimestamp val createdAt: com.google.firebase.Timestamp? = null,
    @ServerTimestamp val updatedAt: com.google.firebase.Timestamp? = null,
) {
    val theme: QuoteThemeKey
        get() = QuoteThemeKey.fromKey(themeKey)
}

/**
 * Firestore document: /users/{userId}/readingSessions/{sessionId}
 */
@Keep
@IgnoreExtraProperties
data class ReadingSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val durationSeconds: Long = 0L,
    val pagesRead: Long = 0L,
    val sessionDate: String = "",
    @ServerTimestamp val createdAt: com.google.firebase.Timestamp? = null,
    @ServerTimestamp val updatedAt: com.google.firebase.Timestamp? = null,
)

/**
 * Firestore document: /users/{userId}/readingNotes/{noteId}
 */
@Keep
@IgnoreExtraProperties
data class PageReadingNote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val text: String = "",
    val pageNumber: Long? = null,
    val noteDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Firestore document: /users/{userId}/vocabulary/{wordId}
 */
@Keep
@IgnoreExtraProperties
data class VocabEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val word: String = "",
    val meaning: String = "",
    val exampleSentence: String? = null,
    val bookId: String? = null,
    val bookTitle: String? = null,
    val pageNumber: Long? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class WishlistPriority(val key: String, val labelTr: String) {
    HIGH("high", "Yüksek"),
    MEDIUM("medium", "Orta"),
    LOW("low", "Düşük");

    companion object {
        fun fromKey(raw: String?): WishlistPriority =
            entries.firstOrNull { it.key == raw } ?: MEDIUM
    }
}

/**
 * Firestore document: /users/{userId}/wishlist/{itemId}
 */
@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookId: String? = null,
    val title: String = "",
    val author: String = "",
    val coverUrl: String? = null,
    val priority: String = WishlistPriority.MEDIUM.key,
    val priceTry: Long? = null,
    val storeNote: String? = null,
    val purchased: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val priorityLevel: WishlistPriority
        get() = WishlistPriority.fromKey(priority)

    fun toCatalogBook(): CatalogBook {
        val cleanId = bookId?.takeIf { it.isNotBlank() } ?: sanitizeBookId("wish_$id")
        return CatalogBook(
            bookId = cleanId,
            workKey = "/works/$cleanId",
            title = title,
            author = author,
            coverUrl = coverUrl,
            thumbnailUrl = coverUrl,
        )
    }
}

data class DayStat(
    val dateIso: String,
    val dayLabelTr: String,
    val minutes: Int,
    val pages: Int,
)

data class ReadingStatsSummary(
    val currentStreak: Int,
    val longestStreak: Int,
    val totalMinutes: Int,
    val todayMinutes: Int,
    val todayPages: Int = 0,
    val totalSessionPages: Int,
    val pagesPerHour: Double? = null,
    val minutesPerPage: Double? = null,
    val averageDailyPages: Double = 0.0,
    val last7Days: List<DayStat>,
    val topGenres: List<Pair<String, Int>>,
)

data class BookFinishEstimate(
    val remainingPages: Int,
    val estimatedMinutesLeft: Int?,
    val estimatedDaysLeft: Int,
    val estimatedFinishDateTr: String,
    val pagesPerHour: Double?,
)

fun todayIsoDate(): String {
    val sdf = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    return sdf.format(java.util.Date())
}

fun formatIsoDateTr(isoDate: String?): String {
    if (isoDate.isNullOrBlank() || isoDate.length != 10) return "—"
    return runCatching {
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val parsed = parser.parse(isoDate) ?: return isoDate
        val formatter = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale.forLanguageTag("tr-TR"))
        formatter.format(parsed)
    }.getOrDefault(isoDate)
}

fun computeReadingStats(
    sessions: List<ReadingSession>,
    books: List<UserBook>,
): ReadingStatsSummary {
    val isoFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    val dayLabelFormat = java.text.SimpleDateFormat("EEE", java.util.Locale.forLanguageTag("tr-TR"))

    val minutesByDay = mutableMapOf<String, Int>()
    val pagesByDay = mutableMapOf<String, Int>()
    val activeDates = mutableSetOf<String>()
    var totalSeconds = 0L
    var totalPages = 0L
    var speedSeconds = 0L
    var speedPages = 0L

    sessions.forEach { s ->
        if (s.sessionDate.length == 10) {
            activeDates.add(s.sessionDate)
            val mins = ((s.durationSeconds + 30L) / 60L).toInt().coerceAtLeast(if (s.durationSeconds > 0) 1 else 0)
            minutesByDay[s.sessionDate] = (minutesByDay[s.sessionDate] ?: 0) + mins
            pagesByDay[s.sessionDate] = (pagesByDay[s.sessionDate] ?: 0) + s.pagesRead.toInt()
        }
        totalSeconds += s.durationSeconds
        totalPages += s.pagesRead
        if (s.pagesRead > 0L && s.durationSeconds >= 30L) {
            speedSeconds += s.durationSeconds
            speedPages += s.pagesRead
        }
    }

    val cal = java.util.Calendar.getInstance()
    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)

    val todayKey = isoFormat.format(cal.time)
    val todayMinutes = minutesByDay[todayKey] ?: 0
    val todayPages = pagesByDay[todayKey] ?: 0

    // Reading speed from timed sessions that logged pages
    val pagesPerHour = if (speedPages > 0L && speedSeconds > 0L) {
        (speedPages.toDouble() / (speedSeconds.toDouble() / 3600.0)).coerceIn(1.0, 300.0)
    } else null
    val minutesPerPage = if (pagesPerHour != null && pagesPerHour > 0.0) {
        60.0 / pagesPerHour
    } else null
    val activePageDays = pagesByDay.values.count { it > 0 }
    val averageDailyPages = if (activePageDays > 0) {
        totalPages.toDouble() / activePageDays.toDouble()
    } else 0.0

    // Last 7 days oldest -> newest
    val last7 = mutableListOf<DayStat>()
    val sevenCal = cal.clone() as java.util.Calendar
    sevenCal.add(java.util.Calendar.DAY_OF_YEAR, -6)
    repeat(7) {
        val dateStr = isoFormat.format(sevenCal.time)
        val rawLabel = dayLabelFormat.format(sevenCal.time).replace(".", "").take(3)
        val label = rawLabel.replaceFirstChar { it.uppercase(java.util.Locale.forLanguageTag("tr-TR")) }
        last7.add(
            DayStat(
                dateIso = dateStr,
                dayLabelTr = label,
                minutes = minutesByDay[dateStr] ?: 0,
                pages = pagesByDay[dateStr] ?: 0,
            )
        )
        sevenCal.add(java.util.Calendar.DAY_OF_YEAR, 1)
    }

    // Current streak (count consecutive days ending today, or yesterday if nothing logged yet today)
    var currentStreak = 0
    val streakCal = cal.clone() as java.util.Calendar
    if (!activeDates.contains(isoFormat.format(streakCal.time))) {
        streakCal.add(java.util.Calendar.DAY_OF_YEAR, -1)
    }
    while (activeDates.contains(isoFormat.format(streakCal.time))) {
        currentStreak++
        streakCal.add(java.util.Calendar.DAY_OF_YEAR, -1)
    }

    // Longest streak across all activeDates
    var longestStreak = 0
    if (activeDates.isNotEmpty()) {
        val sortedDates = activeDates.sorted()
        var run = 0
        var prevMillis: Long? = null
        sortedDates.forEach { d ->
            val parsed = runCatching { isoFormat.parse(d)?.time }.getOrNull()
            if (parsed != null) {
                val previous = prevMillis
                if (previous != null) {
                    val diffDays = Math.round((parsed - previous) / 86_400_000.0)
                    run = if (diffDays == 1L) run + 1 else 1
                } else {
                    run = 1
                }
                if (run > longestStreak) longestStreak = run
                prevMillis = parsed
            }
        }
    }

    // Top genres from user's library subjects
    val genreCounts = mutableMapOf<String, Int>()
    books.forEach { book ->
        book.subjects.take(4).forEach { raw ->
            val clean = raw.trim()
            if (clean.length in 3..26) {
                genreCounts[clean] = (genreCounts[clean] ?: 0) + 1
            }
        }
    }
    val topGenres = genreCounts.entries
        .sortedByDescending { it.value }
        .take(5)
        .map { it.key to it.value }

    return ReadingStatsSummary(
        currentStreak = currentStreak,
        longestStreak = longestStreak,
        totalMinutes = (totalSeconds / 60L).toInt(),
        todayMinutes = todayMinutes,
        todayPages = todayPages,
        totalSessionPages = totalPages.toInt(),
        pagesPerHour = pagesPerHour,
        minutesPerPage = minutesPerPage,
        averageDailyPages = averageDailyPages,
        last7Days = last7,
        topGenres = topGenres,
    )
}

fun estimateBookFinish(
    currentPage: Int,
    totalPages: Int,
    stats: ReadingStatsSummary,
    dailyPageGoal: Int = 25,
): BookFinishEstimate? {
    if (totalPages <= 0 || currentPage >= totalPages) return null
    val remaining = (totalPages - currentPage).coerceAtLeast(1)
    val estimatedMinutesLeft = stats.pagesPerHour?.takeIf { it > 0.5 }?.let { pph ->
        ((remaining.toDouble() / pph) * 60.0).toInt().coerceAtLeast(1)
    }
    val dailyPace = when {
        stats.averageDailyPages >= 3.0 -> stats.averageDailyPages
        else -> dailyPageGoal.coerceAtLeast(1).toDouble()
    }
    val daysLeft = kotlin.math.ceil(remaining.toDouble() / dailyPace).toInt().coerceIn(1, 3650)
    val finishCal = java.util.Calendar.getInstance().apply {
        add(java.util.Calendar.DAY_OF_YEAR, daysLeft)
    }
    val formatter = java.text.SimpleDateFormat("d MMMM yyyy", java.util.Locale.forLanguageTag("tr-TR"))
    return BookFinishEstimate(
        remainingPages = remaining,
        estimatedMinutesLeft = estimatedMinutesLeft,
        estimatedDaysLeft = daysLeft,
        estimatedFinishDateTr = formatter.format(finishCal.time),
        pagesPerHour = stats.pagesPerHour,
    )
}

fun sanitizeBookId(rawKeyOrId: String): String {
    val trimmed = rawKeyOrId.substringAfterLast("/").trim()
    val cleaned = trimmed.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return cleaned.take(80).ifBlank { "book_${rawKeyOrId.hashCode().toUInt()}" }
}
