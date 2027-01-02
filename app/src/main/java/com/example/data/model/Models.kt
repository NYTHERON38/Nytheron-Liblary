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
    val publisher: String? = null,
)

const val ADMIN_EMAIL: String = "omerfaruktopaloglu38@gmail.com"

fun isAdminEmail(email: String?): Boolean =
    !email.isNullOrBlank() && email.trim().equals(ADMIN_EMAIL, ignoreCase = true)

/**
 * Firestore document: /users/{userId}
 */
@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    val readingGoal: Long = 24L,
    val dailyPageGoal: Long = 25L,
    val dailyMinuteGoal: Long = 20L,
    val weekendPageGoal: Long? = null,
    val weekendMinuteGoal: Long? = null,
    val pinnedTrophyId: String? = null,
    val xpPoints: Long = 0L,
    val rankTitle: String? = null,
    val streakShieldsMonth: String? = null,
    val streakShieldsUsed: Long = 0L,
    val shieldedDates: List<String> = emptyList(),
    val favoriteGenres: List<String> = emptyList(),
    val onboardingCompleted: Boolean = false,
    @ServerTimestamp val lastActiveAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun effectiveTodayPageGoal(): Int =
        if (isTodayWeekend() && (weekendPageGoal ?: 0L) > 0L) weekendPageGoal!!.toInt() else dailyPageGoal.toInt().coerceAtLeast(1)

    fun effectiveTodayMinuteGoal(): Int =
        if (isTodayWeekend() && (weekendMinuteGoal ?: 0L) > 0L) weekendMinuteGoal!!.toInt() else dailyMinuteGoal.toInt().coerceAtLeast(1)
}

/**
 * Aggregated read-only snapshot of a reader's library for the Admin Panel.
 */
data class AdminUserDetailData(
    val profile: UserProfile,
    val books: List<UserBook> = emptyList(),
    val wishlist: List<WishlistItem> = emptyList(),
    val readingLists: List<ReadingList> = emptyList(),
    val quotes: List<BookQuote> = emptyList(),
    val sessions: List<ReadingSession> = emptyList(),
)

/**
 * Firestore document: /bannedUsers/{userId}
 * Managed strictly by the verified admin to suspend disruptive accounts server-side and client-side.
 */
@Keep
@IgnoreExtraProperties
data class BannedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val reason: String = "",
    val bannedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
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
    val ratingHalfSteps: Long = 0L,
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
    val moodTags: List<String> = emptyList(),
    val customLocalCoverPath: String? = null,
    val priceTry: Long? = null,
    val characterNotes: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val readingStatus: ReadingStatus
        get() = ReadingStatus.fromKey(status)

    /** 0..10 where 9 = 4.5 stars, 10 = 5.0 stars; transparently falls back to legacy 1..5 rating. */
    val effectiveHalfSteps: Int
        get() = when {
            ratingHalfSteps > 0L -> ratingHalfSteps.toInt().coerceIn(1, 10)
            rating > 0L -> rating.toInt().coerceIn(1, 5) * 2
            else -> 0
        }

    val effectiveRating: Double
        get() = effectiveHalfSteps / 2.0

    val formattedRating: String
        get() = when {
            effectiveHalfSteps <= 0 -> "—"
            effectiveHalfSteps % 2 == 0 -> "${effectiveHalfSteps / 2}"
            else -> String.format(java.util.Locale.forLanguageTag("tr-TR"), "%.1f", effectiveRating)
        }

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
    val googleQuery: String? = null,
)

val DefaultExploreCategories = listOf(
    ExploreCategory(
        id = "featured",
        labelTr = "Öne Çıkanlar",
        query = "first_publish_year:[1900 TO 2026]",
        sort = "readinglog",
        googleQuery = "Harry Potter 1984 Küçük Prens Kürk Mantolu Madonna Satranç",
    ),
    ExploreCategory(
        id = "world",
        labelTr = "Dünya Yazarları",
        query = "author:\"Jack London\" OR author:\"J. K. Rowling\" OR author:\"Stefan Zweig\" OR author:\"Agatha Christie\" OR author:\"Franz Kafka\" OR author:\"George Orwell\" OR author:\"Leo Tolstoy\" OR author:\"Stephen King\" OR author:\"Victor Hugo\"",
        sort = "readinglog",
        googleQuery = "Stefan Zweig George Orwell Franz Kafka Agatha Christie Jack London",
    ),
    ExploreCategory(
        id = "turkish",
        labelTr = "Türk Edebiyatı",
        query = "subject:\"Turkish fiction\" OR subject:\"Turkish literature\" OR author:\"Orhan Pamuk\" OR author:\"Sabahattin Ali\" OR author:\"Yaşar Kemal\" OR author:\"Ahmet Hamdi Tanpınar\" OR author:\"Oğuz Atay\"",
        sort = "readinglog",
        googleQuery = "Sabahattin Ali Orhan Pamuk Oğuz Atay Yaşar Kemal Zülfü Livaneli",
    ),
    ExploreCategory(
        id = "bestsellers",
        labelTr = "Popüler",
        query = "first_publish_year:[2010 TO 2026]",
        sort = "readinglog",
        googleQuery = "çok satan roman edebiyat yeni baskı",
    ),
    ExploreCategory(
        id = "selfhelp",
        labelTr = "Kişisel Gelişim",
        query = "subject:\"Self-actualization (Psychology)\" OR subject:\"Conduct of life\" OR subject:\"Success\" OR \"Atomik Alışkanlıklar\" OR \"kişisel gelişim\"",
        sort = "readinglog",
        googleQuery = "Atomik Alışkanlıklar kişisel gelişim psikoloji başarı",
    ),
    ExploreCategory(
        id = "scifi",
        labelTr = "Bilim Kurgu",
        query = "subject:\"Science fiction\"",
        sort = "readinglog",
        googleQuery = "Dune Vakıf Cesur Yeni Dünya Fahrenheit 451 bilim kurgu",
    ),
    ExploreCategory(
        id = "fantasy",
        labelTr = "Fantastik",
        query = "subject:\"Fantasy\"",
        sort = "readinglog",
        googleQuery = "Yüzüklerin Efendisi Harry Potter Hobbit Witcher fantastik roman",
    ),
    ExploreCategory(
        id = "mystery",
        labelTr = "Polisiye",
        query = "subject:\"Mystery\" OR subject:\"Detective\" OR subject:\"Thriller\"",
        sort = "readinglog",
        googleQuery = "Agatha Christie Ahmet Ümit Sherlock Holmes polisiye gerilim",
    ),
    ExploreCategory(
        id = "history",
        labelTr = "Tarih",
        query = "subject:\"History\"",
        sort = "readinglog",
        googleQuery = "Sapiens İlber Ortaylı Halil İnalcık tarih",
    ),
    ExploreCategory(
        id = "philosophy",
        labelTr = "Felsefe",
        query = "subject:\"Philosophy\"",
        sort = "readinglog",
        googleQuery = "Sofie'nin Dünyası Nietzsche Platon Seneca felsefe",
    ),
    ExploreCategory(
        id = "psychology",
        labelTr = "Psikoloji",
        query = "subject:\"Psychology\"",
        sort = "readinglog",
        googleQuery = "Doğan Cüceloğlu Irvin Yalom Engin Geçtan psikoloji",
    ),
    ExploreCategory(
        id = "biography",
        labelTr = "Biyografi",
        query = "subject:\"Biography\"",
        sort = "readinglog",
        googleQuery = "biyografi anı hatırat yaşam öyküsü",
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
    FOREST("forest", "Zümrüt Kadife"),
    NIGHT("night", "Gece Kobaltı"),
    PARCHMENT("parchment", "Antik Parşömen"),
    TERRACOTTA("terracotta", "Gün Batımı"),
    GOLD("gold", "Altın Gece"),
    AMOLED("amoled", "AMOLED Siyah"),
    MINIMAL_IVORY("minimal_ivory", "Minimal Beyaz"),
    BLUR_COVER("blur_cover", "Bulanık Kapak");

    companion object {
        fun fromKey(raw: String?): QuoteThemeKey =
            entries.firstOrNull { it.key == raw } ?: NIGHT
    }
}

enum class SearchLanguageFilter(val key: String, val labelTr: String, val queryClause: String?) {
    TURKISH("tur", "Türkçe", "language:tur"),
    ALL("all", "Tüm Dünya", null),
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
            language != SearchLanguageFilter.TURKISH,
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
    val themeKey: String = QuoteThemeKey.NIGHT.key,
    val highlightText: String? = null,
    val highlightColorKey: String? = null,
    val fontStyleKey: String? = null,
    val alignmentKey: String? = null,
    val personalNote: String? = null,
    val tags: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val showCover: Boolean = true,
    val showSignature: Boolean = true,
    val coverUrl: String? = null,
    val customBgPath: String? = null,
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
    val sessionMood: String? = null,
    val hourOfDay: Long? = null,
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
    val todayGoalCompleted: Boolean = false,
    val dailyActivityMap: Map<String, Pair<Int, Int>> = emptyMap(),
    val monthlyPages: Int = 0,
    val monthlyBooks: Int = 0,
    val yearlyBooks: Int = 0,
    val topAuthors: List<Pair<String, Int>> = emptyList(),
    val monthlyPagesBreakdown: List<Int> = List(12) { 0 },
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
    dailyPageGoal: Int = 1,
    dailyMinuteGoal: Int = 1,
    shieldedDates: Set<String> = emptySet(),
): ReadingStatsSummary {
    val isoFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
    val dayLabelFormat = java.text.SimpleDateFormat("EEE", java.util.Locale.forLanguageTag("tr-TR"))

    val minutesByDay = mutableMapOf<String, Int>()
    val pagesByDay = mutableMapOf<String, Int>()
    var totalSeconds = 0L
    var totalPages = 0L
    var speedSeconds = 0L
    var speedPages = 0L

    val cal = java.util.Calendar.getInstance()
    cal.set(java.util.Calendar.HOUR_OF_DAY, 0)
    cal.set(java.util.Calendar.MINUTE, 0)
    cal.set(java.util.Calendar.SECOND, 0)
    cal.set(java.util.Calendar.MILLISECOND, 0)

    val currentYear = cal.get(java.util.Calendar.YEAR)
    val currentMonth = cal.get(java.util.Calendar.MONTH) + 1
    val currentYearMonthPrefix = String.format(java.util.Locale.US, "%04d-%02d", currentYear, currentMonth)
    val currentYearPrefix = String.format(java.util.Locale.US, "%04d-", currentYear)

    val monthlyPagesBreakdown = MutableList(12) { 0 }
    var monthlyPages = 0

    sessions.forEach { s ->
        if (s.sessionDate.length == 10) {
            val mins = ((s.durationSeconds + 30L) / 60L).toInt().coerceAtLeast(if (s.durationSeconds > 0) 1 else 0)
            minutesByDay[s.sessionDate] = (minutesByDay[s.sessionDate] ?: 0) + mins
            pagesByDay[s.sessionDate] = (pagesByDay[s.sessionDate] ?: 0) + s.pagesRead.toInt()
            if (s.sessionDate.startsWith(currentYearMonthPrefix)) {
                monthlyPages += s.pagesRead.toInt()
            }
            if (s.sessionDate.startsWith(currentYearPrefix)) {
                val m = s.sessionDate.substring(5, 7).toIntOrNull()
                if (m != null && m in 1..12) {
                    monthlyPagesBreakdown[m - 1] = monthlyPagesBreakdown[m - 1] + s.pagesRead.toInt()
                }
            }
        }
        totalSeconds += s.durationSeconds
        totalPages += s.pagesRead
        if (s.pagesRead > 0L && s.durationSeconds >= 30L) {
            speedSeconds += s.durationSeconds
            speedPages += s.pagesRead
        }
    }

    val safePageGoal = dailyPageGoal.coerceAtLeast(1)
    val safeMinuteGoal = dailyMinuteGoal.coerceAtLeast(1)
    val allSessionDates = (minutesByDay.keys + pagesByDay.keys).toSet()
    val dailyActivityMap = allSessionDates.associateWith { d ->
        (pagesByDay[d] ?: 0) to (minutesByDay[d] ?: 0)
    }

    // A day qualifies for the streak when the reader reaches their daily page/minute goal OR manually applied a Streak Shield
    val validShields = shieldedDates.filter { it.length == 10 }.toSet()
    val qualifiedDates = allSessionDates.filter { d ->
        val p = pagesByDay[d] ?: 0
        val m = minutesByDay[d] ?: 0
        p >= safePageGoal || m >= safeMinuteGoal
    }.toSet() + validShields

    val todayKey = isoFormat.format(cal.time)
    val todayMinutes = minutesByDay[todayKey] ?: 0
    val todayPages = pagesByDay[todayKey] ?: 0
    val todayGoalCompleted = todayKey in qualifiedDates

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

    // Current streak (consecutive goal-completed days ending today, or yesterday if today not finished yet)
    var currentStreak = 0
    val streakCal = cal.clone() as java.util.Calendar
    if (!qualifiedDates.contains(isoFormat.format(streakCal.time))) {
        streakCal.add(java.util.Calendar.DAY_OF_YEAR, -1)
    }
    while (qualifiedDates.contains(isoFormat.format(streakCal.time))) {
        currentStreak++
        streakCal.add(java.util.Calendar.DAY_OF_YEAR, -1)
    }

    // Longest streak across all qualified dates
    var longestStreak = 0
    if (qualifiedDates.isNotEmpty()) {
        val sortedDates = qualifiedDates.sorted()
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

    // Monthly & yearly completed books + top authors + top genres
    val readBooks = books.filter { it.readingStatus == ReadingStatus.READ }
    val monthlyBooks = readBooks.count { b ->
        val dateStr = b.finishedDate?.takeIf { it.length >= 7 }
            ?: b.updatedAt?.toDate()?.let { isoFormat.format(it) }
        dateStr?.startsWith(currentYearMonthPrefix) == true
    }
    val yearlyBooks = readBooks.count { b ->
        val dateStr = b.finishedDate?.takeIf { it.length >= 4 }
            ?: b.updatedAt?.toDate()?.let { isoFormat.format(it) }
        dateStr?.startsWith(currentYearPrefix) == true
    }
    val topAuthors = readBooks
        .map { it.author.substringBefore(",").trim() }
        .filter { it.isNotBlank() && it != "Bilinmeyen Yazar" }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .take(5)
        .map { it.key to it.value }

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
        todayGoalCompleted = todayGoalCompleted,
        dailyActivityMap = dailyActivityMap,
        monthlyPages = monthlyPages,
        monthlyBooks = monthlyBooks,
        yearlyBooks = yearlyBooks,
        topAuthors = topAuthors,
        monthlyPagesBreakdown = monthlyPagesBreakdown,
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

data class AnnualReadingSummary(
    val selectedYear: Int?, // null = Tüm Zamanlar
    val availableYears: List<Int>,
    val booksReadCount: Int,
    val totalPagesRead: Int,
    val totalMinutesRead: Int,
    val longestStreakDays: Int,
    val averageRating: Double,
    val topAuthor: String?,
    val topAuthorBookCount: Int,
    val topGenre: String?,
    val topBook: UserBook?,
    val longestBook: UserBook?,
    val monthlyBookCounts: List<Int>, // 12 items (Jan..Dec) when selectedYear != null
)

fun computeAnnualReadingSummary(
    books: List<UserBook>,
    sessions: List<ReadingSession>,
    selectedYear: Int?,
): AnnualReadingSummary {
    val cal = java.util.Calendar.getInstance()
    val currentYear = cal.get(java.util.Calendar.YEAR)

    fun extractYear(isoDate: String?): Int? =
        isoDate?.takeIf { it.length >= 4 }?.take(4)?.toIntOrNull()?.takeIf { it in 1990..2100 }

    fun bookCompletionYear(book: UserBook): Int? {
        extractYear(book.finishedDate)?.let { return it }
        val tsDate = book.updatedAt?.toDate() ?: book.createdAt?.toDate()
        if (tsDate != null) {
            val c = java.util.Calendar.getInstance().apply { time = tsDate }
            return c.get(java.util.Calendar.YEAR)
        }
        return null
    }

    val readBooksAll = books.filter { it.readingStatus == ReadingStatus.READ }
    val yearSet = linkedSetOf(currentYear)
    readBooksAll.forEach { book -> bookCompletionYear(book)?.let { yearSet.add(it) } }
    sessions.forEach { s -> extractYear(s.sessionDate)?.let { yearSet.add(it) } }
    val availableYears = yearSet.sortedDescending()

    val filteredReadBooks = if (selectedYear == null) {
        readBooksAll
    } else {
        readBooksAll.filter { book -> bookCompletionYear(book) == selectedYear }
    }

    val filteredSessions = if (selectedYear == null) {
        sessions
    } else {
        sessions.filter { s -> extractYear(s.sessionDate) == selectedYear }
    }

    val pagesFromFinished = filteredReadBooks.sumOf { (it.pageCount ?: 0L).toInt() }
    val pagesFromSessions = filteredSessions.sumOf { it.pagesRead.toInt() }
    val totalPagesRead = maxOf(pagesFromFinished, pagesFromSessions)
    val totalMinutesRead = (filteredSessions.sumOf { it.durationSeconds } / 60L).toInt()

    val scopedStats = computeReadingStats(filteredSessions, filteredReadBooks)
    val ratedBooks = filteredReadBooks.filter { it.effectiveHalfSteps > 0 }
    val avgRating = if (ratedBooks.isNotEmpty()) {
        ratedBooks.map { it.effectiveRating }.average()
    } else 0.0

    val authorCounts = filteredReadBooks
        .map { it.author.substringBefore(",").trim() }
        .filter { it.isNotBlank() && !it.equals("Bilinmeyen Yazar", ignoreCase = true) }
        .groupingBy { it }
        .eachCount()
    val topAuthorEntry = authorCounts.maxByOrNull { it.value }

    val genreCounts = mutableMapOf<String, Int>()
    filteredReadBooks.forEach { b ->
        b.subjects.take(3).forEach { raw ->
            val clean = raw.trim()
            if (clean.length in 2..28) {
                genreCounts[clean] = (genreCounts[clean] ?: 0) + 1
            }
        }
    }
    val topGenre = genreCounts.maxByOrNull { it.value }?.key

    val topBook = filteredReadBooks
        .sortedWith(
            compareByDescending<UserBook> { it.favorite }
                .thenByDescending { it.effectiveHalfSteps }
                .thenByDescending { !it.coverUrl.isNullOrBlank() }
                .thenByDescending { it.pageCount ?: 0L }
        )
        .firstOrNull()

    val longestBook = filteredReadBooks
        .filter { (it.pageCount ?: 0L) > 0L }
        .maxByOrNull { it.pageCount ?: 0L }

    val monthlyCounts = MutableList(12) { 0 }
    if (selectedYear != null) {
        filteredReadBooks.forEach { book ->
            val monthIndex = book.finishedDate
                ?.takeIf { it.length >= 7 }
                ?.substring(5, 7)
                ?.toIntOrNull()
                ?.minus(1)
                ?.takeIf { it in 0..11 }
                ?: book.updatedAt?.toDate()?.let { d ->
                    java.util.Calendar.getInstance().apply { time = d }.get(java.util.Calendar.MONTH)
                }
            if (monthIndex != null && monthIndex in 0..11) {
                monthlyCounts[monthIndex] = monthlyCounts[monthIndex] + 1
            }
        }
    }

    return AnnualReadingSummary(
        selectedYear = selectedYear,
        availableYears = availableYears,
        booksReadCount = filteredReadBooks.size,
        totalPagesRead = totalPagesRead,
        totalMinutesRead = totalMinutesRead,
        longestStreakDays = scopedStats.longestStreak,
        averageRating = avgRating,
        topAuthor = topAuthorEntry?.key,
        topAuthorBookCount = topAuthorEntry?.value ?: 0,
        topGenre = topGenre,
        topBook = topBook,
        longestBook = longestBook,
        monthlyBookCounts = monthlyCounts,
    )
}

fun sanitizeBookId(rawKeyOrId: String): String {
    val trimmed = rawKeyOrId.substringAfterLast("/").trim()
    val cleaned = trimmed.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    return cleaned.take(80).ifBlank { "book_${rawKeyOrId.hashCode().toUInt()}" }
}
