package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// =========================================================================
// 1. Quote Studio Customization Enums
// =========================================================================

enum class QuoteHighlightColor(val key: String, val labelTr: String, val hex: Long) {
    NONE("none", "Vurgu Yok", 0x00000000),
    SUN_YELLOW("sun_yellow", "Güneş Sarısı", 0x99FDE047),
    PASTEL_ROSE("pastel_rose", "Pastel Pembe", 0x99FDA4AF),
    MINT_LEAF("mint_leaf", "Mint Yeşili", 0x996EE7B7),
    ICE_BLUE("ice_blue", "Buz Mavisi", 0x9993C5FD),
    WARM_GOLD("warm_gold", "Antik Altın", 0x99F59E0B);

    companion object {
        fun fromKey(raw: String?): QuoteHighlightColor =
            entries.firstOrNull { it.key == raw } ?: NONE
    }
}

enum class QuoteFontStyle(val key: String, val labelTr: String) {
    SERIF_LORA("serif_lora", "Klasik Kitap"),
    SANS_MODERN("sans_modern", "Modern Sade"),
    TYPEWRITER_MONO("typewriter_mono", "Daktilo"),
    ITALIC_CLASSIC("italic_classic", "İtalik Zarif");

    companion object {
        fun fromKey(raw: String?): QuoteFontStyle =
            entries.firstOrNull { it.key == raw } ?: SERIF_LORA
    }
}

enum class QuoteAlignment(val key: String, val labelTr: String) {
    START("start", "Sola Yaslı"),
    CENTER("center", "Ortalanmış");

    companion object {
        fun fromKey(raw: String?): QuoteAlignment =
            entries.firstOrNull { it.key == raw } ?: START
    }
}

enum class QuoteExportAspect(val key: String, val labelTr: String, val widthPx: Int, val heightPx: Int) {
    STORY_9_16("story_9_16", "9:16 Hikaye", 1080, 1920),
    SQUARE_1_1("square_1_1", "1:1 Kare", 1080, 1080),
    WALLPAPER("wallpaper", "Duvar Kağıdı", 1080, 2340);

    companion object {
        fun fromKey(raw: String?): QuoteExportAspect =
            entries.firstOrNull { it.key == raw } ?: STORY_9_16
    }
}

// =========================================================================
// 2. Reading Session Mood & Book Character Notebook
// =========================================================================

enum class SessionMood(val key: String, val labelTr: String, val colorHex: Long) {
    FLUENT("fluent", "Akıcı", 0xFF1D6F63),
    THRILLING("thrilling", "Sürükleyici", 0xFFEA580C),
    MELANCHOLIC("melancholic", "Hüzünlü", 0xFF6366F1),
    THOUGHTFUL("thoughtful", "Düşündürücü", 0xFF1B3168),
    RELAXING("relaxing", "Dinlendirici", 0xFFC68B2C);

    companion object {
        fun fromKey(raw: String?): SessionMood? =
            entries.firstOrNull { it.key == raw }
    }
}

data class BookCharacterEntry(
    val name: String,
    val role: String,
    val note: String,
) {
    fun encode(): String {
        val cleanName = name.replace("|", " ").trim().take(60)
        val cleanRole = role.replace("|", " ").trim().take(50)
        val cleanNote = note.replace("|", " ").trim().take(240)
        return "$cleanName|$cleanRole|$cleanNote"
    }

    companion object {
        fun decode(raw: String): BookCharacterEntry {
            val parts = raw.split("|", limit = 3)
            return BookCharacterEntry(
                name = parts.getOrNull(0).orEmpty().trim(),
                role = parts.getOrNull(1).orEmpty().trim(),
                note = parts.getOrNull(2).orEmpty().trim(),
            )
        }
    }
}

// =========================================================================
// 3. XP & Reader Rank System
// =========================================================================

enum class ReaderRank(
    val level: Int,
    val titleTr: String,
    val minXp: Int,
    val badgeColorHex: Long,
) {
    APPRENTICE(1, "Çırak Okur", 0, 0xFF64748B),
    TRAVELER(2, "Kitap Gezgini", 300, 0xFF1D6F63),
    CHRONICLER(3, "Sayfa Kaşifi", 900, 0xFF2563EB),
    SAGE(4, "Edebiyat Bilgesi", 2200, 0xFF7C3AED),
    MASTER(5, "Nytheron Üstadı", 4800, 0xFFC68B2C),
    LEGEND(6, "Efsanevi Kronikçi", 10000, 0xFFE11D48);

    companion object {
        fun forXp(xp: Int): ReaderRank =
            entries.lastOrNull { xp >= it.minXp } ?: APPRENTICE
    }
}

data class XpProgressSummary(
    val totalXp: Int,
    val rank: ReaderRank,
    val nextRank: ReaderRank?,
    val progressToNext: Float,
    val xpNeededForNext: Int,
)

fun computeXpAndRank(
    books: List<UserBook>,
    sessions: List<ReadingSession>,
    quotesCount: Int,
    duelWins: Int,
    bingoCompletedCells: Int,
    longestStreak: Int,
): XpProgressSummary {
    val finishedBooks = books.count { it.readingStatus == ReadingStatus.READ }
    val sessionPages = sessions.sumOf { it.pagesRead.toInt().coerceAtLeast(0) }
    val xp = (sessionPages / 2) +
        (finishedBooks * 120) +
        (quotesCount * 15) +
        (duelWins * 150) +
        (bingoCompletedCells * 35) +
        (longestStreak * 12)
    val current = ReaderRank.forXp(xp)
    val next = ReaderRank.entries.firstOrNull { it.minXp > current.minXp }
    val progress = if (next == null) {
        1f
    } else {
        val span = (next.minXp - current.minXp).coerceAtLeast(1)
        ((xp - current.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
    val needed = if (next == null) 0 else (next.minXp - xp).coerceAtLeast(0)
    return XpProgressSummary(
        totalXp = xp,
        rank = current,
        nextRank = next,
        progressToNext = progress,
        xpNeededForNext = needed,
    )
}

// =========================================================================
// 4. Special Trophies & Showcase Engine (10 Curated Trophies)
// =========================================================================

data class ReadingTrophy(
    val id: String,
    val titleTr: String,
    val descriptionTr: String,
    val unlocked: Boolean,
    val progressText: String,
    val accentHex: Long,
)

fun computeReadingTrophies(
    books: List<UserBook>,
    sessions: List<ReadingSession>,
    quotes: List<BookQuote>,
    duelWins: Int,
    longestStreak: Int,
): List<ReadingTrophy> {
    val readBooks = books.filter { it.readingStatus == ReadingStatus.READ }
    val brickBook = readBooks.any { (it.pageCount ?: 0L) >= 600L }
    val distinctAuthors = readBooks.map { it.author.trim().lowercase(Locale.forLanguageTag("tr-TR")) }
        .filter { it.isNotBlank() }.distinct().size
    val totalPages = sessions.sumOf { it.pagesRead.toInt() } +
        readBooks.sumOf { (it.pageCount ?: 0L).toInt() }
    val nightSessions = sessions.count { (it.hourOfDay ?: -1) in 22..23 || (it.hourOfDay ?: -1) in 0..4 }
    val morningSessions = sessions.count { (it.hourOfDay ?: -1) in 5..10 }
    val seriesCompleted = computeSeriesProgress(books).count { it.completedCount >= 2 && it.completedCount == it.books.size }

    return listOf(
        ReadingTrophy("brick_conqueror", "Tuğla Kitap Fatihi", "600+ sayfalık bir kitabı bitir", brickBook, if (brickBook) "Tamamlandı" else "0/1 (600+ syf)", 0xFFC68B2C),
        ReadingTrophy("first_duel_win", "İlk Düello Zaferi", "7 günlük okuma düellosunda kazan", duelWins >= 1, "${duelWins.coerceAtMost(1)}/1 zafer", 0xFFDC2626),
        ReadingTrophy("five_authors", "5 Farklı Yazar", "5 farklı yazardan kitap bitir", distinctAuthors >= 5, "${distinctAuthors.coerceAtMost(5)}/5 yazar", 0xFF1D6F63),
        ReadingTrophy("quote_collector", "Alıntı Koleksiyoneri", "10 kitap alıntısı kaydet", quotes.size >= 10, "${quotes.size.coerceAtMost(10)}/10 alıntı", 0xFF7C3AED),
        ReadingTrophy("thousand_pages", "1000 Sayfa Kulübü", "Toplam 1.000 sayfa oku", totalPages >= 1000, "${totalPages.coerceAtMost(1000)}/1000 syf", 0xFF1B3168),
        ReadingTrophy("midnight_reader", "Gece Yarısı Okuru", "22:00–05:00 arası 3 seans tamamla", nightSessions >= 3, "${nightSessions.coerceAtMost(3)}/3 gece", 0xFF312E81),
        ReadingTrophy("morning_sun", "Sabah Güneşi", "05:00–10:00 arası 3 seans tamamla", morningSessions >= 3, "${morningSessions.coerceAtMost(3)}/3 sabah", 0xFFF59E0B),
        ReadingTrophy("streak_guardian", "Seri Muhafızı", "14 günlük okuma serisine ulaş", longestStreak >= 14, "${longestStreak.coerceAtMost(14)}/14 gün", 0xFFEA580C),
        ReadingTrophy("series_hunter", "Seri Avcısı", "En az 2 kitaplık bir seriyi tamamla", seriesCompleted >= 1, "${seriesCompleted.coerceAtMost(1)}/1 seri", 0xFF0EA5E9),
        ReadingTrophy("library_architect", "Kütüphane Mimarı", "Kitaplığında 15 kitap biriktir", books.size >= 15, "${books.size.coerceAtMost(15)}/15 kitap", 0xFF10B981),
    )
}

// =========================================================================
// 5. Reading Rhythm Map (Early Bird vs Night Owl)
// =========================================================================

data class ReadingRhythmBucket(
    val key: String,
    val labelTr: String,
    val hoursLabel: String,
    val pages: Int,
    val fraction: Float,
)

data class ReadingRhythmSummary(
    val archetypeTitleTr: String,
    val archetypeSubtitleTr: String,
    val buckets: List<ReadingRhythmBucket>,
    val weekdayPages: Int,
    val weekendPages: Int,
    val bestDayOfWeekTr: String,
)

fun computeReadingRhythm(sessions: List<ReadingSession>): ReadingRhythmSummary {
    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    var morning = 0
    var afternoon = 0
    var evening = 0
    var night = 0
    var weekday = 0
    var weekend = 0
    val dayCounts = IntArray(7)

    sessions.forEach { s ->
        val pages = s.pagesRead.toInt().coerceAtLeast(1)
        val hour = s.hourOfDay?.toInt() ?: s.createdAt?.toDate()?.let { d ->
            Calendar.getInstance().apply { time = d }.get(Calendar.HOUR_OF_DAY)
        } ?: 20
        when (hour) {
            in 5..11 -> morning += pages
            in 12..17 -> afternoon += pages
            in 18..21 -> evening += pages
            else -> night += pages
        }
        runCatching {
            val d = isoFormat.parse(s.sessionDate)
            if (d != null) {
                val cal = Calendar.getInstance().apply { time = d }
                val dow = cal.get(Calendar.DAY_OF_WEEK)
                dayCounts[dow - 1] += pages
                if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) weekend += pages else weekday += pages
            }
        }
    }

    val total = (morning + afternoon + evening + night).coerceAtLeast(1)
    val buckets = listOf(
        ReadingRhythmBucket("morning", "Sabah", "05–12", morning, morning.toFloat() / total),
        ReadingRhythmBucket("afternoon", "Öğle", "12–18", afternoon, afternoon.toFloat() / total),
        ReadingRhythmBucket("evening", "Akşam", "18–22", evening, evening.toFloat() / total),
        ReadingRhythmBucket("night", "Gece", "22–05", night, night.toFloat() / total),
    )

    val dayLabels = listOf("Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi")
    val bestIdx = dayCounts.indices.maxByOrNull { dayCounts[it] } ?: 0
    val bestDay = if (dayCounts[bestIdx] > 0) dayLabels[bestIdx] else "—"

    val (title, subtitle) = when {
        sessions.isEmpty() -> "Ritim Keşfediliyor" to "Okuma seansı kaydettikçe en verimli saatlerin burada görünür."
        weekend > weekday && weekend >= 30 -> "Hafta Sonu Maratoncusu" to "En uzun ve derin okuma seanslarını hafta sonu yapıyorsun."
        night >= maxOf(morning, afternoon, evening) -> "Gece Kuşu Okur" to "Gece sessizliğinde sayfa çevirmeyi en çok sevenlerdensin."
        morning >= maxOf(afternoon, evening, night) -> "Sabah Okuru" to "Güne zihin tazeliği ve kitaplarla başlamayı seviyorsun."
        evening >= maxOf(morning, afternoon, night) -> "Akşam Okuru" to "Günün yorgunluğunu akşam okuma ritüeliyle atıyorsun."
        else -> "Gündüz Gezgini" to "Gün ortasında bulduğun her boşlukta kitaplarına dönüyorsun."
    }

    return ReadingRhythmSummary(
        archetypeTitleTr = title,
        archetypeSubtitleTr = subtitle,
        buckets = buckets,
        weekdayPages = weekday,
        weekendPages = weekend,
        bestDayOfWeekTr = bestDay,
    )
}

// =========================================================================
// 6. Series Progress, Budget Summary & Global Search
// =========================================================================

data class BookSeriesGroup(
    val seriesName: String,
    val books: List<UserBook>,
    val completedCount: Int,
    val nextBook: UserBook?,
) {
    val progressFraction: Float
        get() = if (books.isEmpty()) 0f else completedCount.toFloat() / books.size.toFloat()
}

fun computeSeriesProgress(books: List<UserBook>): List<BookSeriesGroup> {
    return books
        .filter { !it.seriesName.isNullOrBlank() }
        .groupBy { it.seriesName!!.trim() }
        .map { (name, items) ->
            val sorted = items.sortedWith(compareBy<UserBook> { it.seriesOrder ?: Long.MAX_VALUE }.thenBy { it.title })
            val done = sorted.count { it.readingStatus == ReadingStatus.READ }
            val next = sorted.firstOrNull { it.readingStatus != ReadingStatus.READ }
            BookSeriesGroup(
                seriesName = name,
                books = sorted,
                completedCount = done,
                nextBook = next,
            )
        }
        .sortedByDescending { it.books.size }
}

data class LibraryBudgetSummary(
    val ownedPricedBooksCount: Int,
    val ownedTotalTry: Long,
    val wishlistRemainingTry: Long,
    val wishlistPurchasedTry: Long,
    val averageCostPerPageTry: Double?,
)

fun computeLibraryBudget(
    books: List<UserBook>,
    wishlist: List<WishlistItem>,
): LibraryBudgetSummary {
    val pricedBooks = books.filter { (it.priceTry ?: 0L) > 0L }
    val ownedTotal = pricedBooks.sumOf { it.priceTry ?: 0L }
    val totalPagesOfPriced = pricedBooks.sumOf { (it.pageCount ?: 0L).coerceAtLeast(0L) }
    val wishlistRemaining = wishlist.filter { !it.purchased }.sumOf { it.priceTry ?: 0L }
    val wishlistPurchased = wishlist.filter { it.purchased }.sumOf { it.priceTry ?: 0L }
    val combinedOwned = ownedTotal + wishlistPurchased
    val costPerPage = if (ownedTotal > 0L && totalPagesOfPriced > 0L) {
        ownedTotal.toDouble() / totalPagesOfPriced.toDouble()
    } else null
    return LibraryBudgetSummary(
        ownedPricedBooksCount = pricedBooks.size,
        ownedTotalTry = combinedOwned,
        wishlistRemainingTry = wishlistRemaining,
        wishlistPurchasedTry = wishlistPurchased,
        averageCostPerPageTry = costPerPage,
    )
}

enum class GlobalSearchHitType(val labelTr: String) {
    QUOTE("Alıntı"),
    PAGE_NOTE("Sayfa Notu"),
    BOOK_NOTE("Kitap Notu"),
    CHARACTER("Karakter"),
    VOCAB("Kelime Defteri"),
}

data class GlobalSearchHit(
    val id: String,
    val type: GlobalSearchHitType,
    val title: String,
    val snippet: String,
    val bookId: String?,
    val bookTitle: String?,
    val pageNumber: Int?,
)

fun searchAcrossAllLibraryNotes(
    query: String,
    books: List<UserBook>,
    quotes: List<BookQuote>,
    pageNotes: List<PageReadingNote>,
    vocab: List<VocabEntry>,
): List<GlobalSearchHit> {
    val q = query.trim().lowercase(Locale.forLanguageTag("tr-TR"))
    if (q.length < 2) return emptyList()
    val hits = mutableListOf<GlobalSearchHit>()

    quotes.forEach { quote ->
        if (quote.text.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
            quote.bookTitle.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
            quote.personalNote.orEmpty().lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
            quote.tags.any { it.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) }
        ) {
            hits += GlobalSearchHit(
                id = "q_${quote.id}",
                type = GlobalSearchHitType.QUOTE,
                title = quote.bookTitle,
                snippet = "“${quote.text}”",
                bookId = quote.bookId,
                bookTitle = quote.bookTitle,
                pageNumber = quote.pageNumber?.toInt(),
            )
        }
    }

    pageNotes.forEach { note ->
        if (note.text.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
            note.bookTitle.lowercase(Locale.forLanguageTag("tr-TR")).contains(q)
        ) {
            hits += GlobalSearchHit(
                id = "pn_${note.id}",
                type = GlobalSearchHitType.PAGE_NOTE,
                title = note.bookTitle,
                snippet = note.text,
                bookId = note.bookId,
                bookTitle = note.bookTitle,
                pageNumber = note.pageNumber?.toInt(),
            )
        }
    }

    books.forEach { book ->
        val noteText = book.notes.orEmpty()
        if (noteText.isNotBlank() && noteText.lowercase(Locale.forLanguageTag("tr-TR")).contains(q)) {
            hits += GlobalSearchHit(
                id = "bn_${book.id}",
                type = GlobalSearchHitType.BOOK_NOTE,
                title = book.title,
                snippet = noteText,
                bookId = book.bookId.ifBlank { book.id },
                bookTitle = book.title,
                pageNumber = null,
            )
        }
        book.characterNotes.forEachIndexed { idx, raw ->
            val entry = BookCharacterEntry.decode(raw)
            if (entry.name.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                entry.role.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                entry.note.lowercase(Locale.forLanguageTag("tr-TR")).contains(q)
            ) {
                hits += GlobalSearchHit(
                    id = "ch_${book.id}_$idx",
                    type = GlobalSearchHitType.CHARACTER,
                    title = "${entry.name} (${book.title})",
                    snippet = listOf(entry.role, entry.note).filter { it.isNotBlank() }.joinToString(" — "),
                    bookId = book.bookId.ifBlank { book.id },
                    bookTitle = book.title,
                    pageNumber = null,
                )
            }
        }
    }

    vocab.forEach { entry ->
        if (entry.word.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
            entry.meaning.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
            entry.exampleSentence.orEmpty().lowercase(Locale.forLanguageTag("tr-TR")).contains(q)
        ) {
            hits += GlobalSearchHit(
                id = "v_${entry.id}",
                type = GlobalSearchHitType.VOCAB,
                title = entry.word,
                snippet = entry.meaning,
                bookId = entry.bookId,
                bookTitle = entry.bookTitle,
                pageNumber = entry.pageNumber?.toInt(),
            )
        }
    }

    return hits.take(60)
}

fun isTodayWeekend(): Boolean {
    val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
}

// =========================================================================
// 7. New Social Club Firestore Models (Polls, Marathons, Blind Packs,
//    Community Quote Wall, Weekly Admin Discussions)
// =========================================================================

@Keep
@IgnoreExtraProperties
data class ClubBookPoll(
    @DocumentId val id: String = "",
    val title: String = "",
    val monthLabel: String = "",
    val optionTitles: List<String> = emptyList(),
    val optionAuthors: List<String> = emptyList(),
    val optionBookIds: List<String> = emptyList(),
    val optionCoverUrls: List<String> = emptyList(),
    val votes: Map<String, Long> = emptyMap(),
    val status: String = "open",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun voteCountFor(index: Int): Int = votes.values.count { it.toInt() == index }
    fun totalVotes(): Int = votes.size
    fun myVoteIndex(uid: String): Int? = votes[uid]?.toInt()
}

@Keep
@IgnoreExtraProperties
data class ClubMarathon(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val targetPages: Long = 2500L,
    val startDateIso: String = "",
    val endDateIso: String = "",
    val creatorUid: String = "",
    val creatorName: String = "",
    val contributions: Map<String, Long> = emptyMap(),
    val participantNames: Map<String, String> = emptyMap(),
    val status: String = "active",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun totalContributedPages(): Long = contributions.values.sum()
    fun progressFraction(): Float =
        if (targetPages <= 0L) 0f else (totalContributedPages().toFloat() / targetPages.toFloat()).coerceIn(0f, 1f)
}

@Keep
@IgnoreExtraProperties
data class BlindBookPack(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val fromUserId: String = "",
    val fromUserName: String = "",
    val toUserId: String = "",
    val toUserName: String = "",
    val clueMoods: List<String> = emptyList(),
    val clueHint: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val bookAuthor: String = "",
    val coverUrl: String? = null,
    val opened: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCatalogBook(): CatalogBook = CatalogBook(
        bookId = bookId.ifBlank { sanitizeBookId("blind_$bookTitle") },
        workKey = "/works/${bookId.ifBlank { sanitizeBookId("blind_$bookTitle") }}",
        title = bookTitle,
        author = bookAuthor,
        coverUrl = coverUrl,
        thumbnailUrl = coverUrl,
    )
}

@Keep
@IgnoreExtraProperties
data class ClubSharedQuote(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val bookAuthor: String = "",
    val text: String = "",
    val themeKey: String = QuoteThemeKey.FOREST.key,
    val highlightText: String? = null,
    val highlightColorKey: String? = null,
    val likedByUids: List<String> = emptyList(),
    val isOfficialCurated: Boolean = false,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ClubDiscussion(
    @DocumentId val id: String = "",
    val questionTitle: String = "",
    val questionPrompt: String = "",
    val weekLabel: String = "",
    val createdByUid: String = "",
    val status: String = "open",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ClubDiscussionReply(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)
