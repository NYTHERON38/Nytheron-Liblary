package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

const val MONTHLY_STREAK_SHIELD_QUOTA = 5

/**
 * Curated book mood tags powering Reader DNA analysis & profile personas.
 */
enum class BookMoodTag(
    val key: String,
    val labelTr: String,
    val personaTitleTr: String,
    val colorHex: Long,
) {
    THRILLING("thrilling", "Sürükleyici", "Sayfa Avcısı", 0xFFEF4444),
    EMOTIONAL("emotional", "Duygusal", "Duygu Koleksiyoneri", 0xFFEC4899),
    DARK("dark", "Karanlık", "Gölge Kaşifi", 0xFF6366F1),
    THOUGHTFUL("thoughtful", "Düşündürücü", "Gece Filozofu", 0xFF0EA5E9),
    PEACEFUL("peaceful", "Huzurlu", "Sakin Liman Okuru", 0xFF10B981),
    SUSPENSE("suspense", "Gerilim", "Gerilim Dedektifi", 0xFFF97316),
    INSPIRING("inspiring", "İlham Verici", "Ufuk Gezgini", 0xFFEAB308),
    HUMOROUS("humorous", "Mizahi", "Neşeli Hikayeci", 0xFF14B8A6);

    companion object {
        fun fromKey(raw: String?): BookMoodTag? = entries.firstOrNull { it.key == raw }
    }
}

data class ReaderDnaEntry(
    val mood: BookMoodTag,
    val count: Int,
    val fraction: Float,
)

data class ReaderDnaSummary(
    val personaTitleTr: String,
    val personaSubtitleTr: String,
    val entries: List<ReaderDnaEntry>,
    val taggedBookCount: Int,
)

fun computeReaderDna(books: List<UserBook>): ReaderDnaSummary {
    val counts = mutableMapOf<BookMoodTag, Int>()
    var taggedBooks = 0
    books.forEach { book ->
        val validMoods = book.moodTags.mapNotNull { BookMoodTag.fromKey(it) }.distinct()
        if (validMoods.isNotEmpty()) {
            taggedBooks++
            validMoods.forEach { mood ->
                counts[mood] = (counts[mood] ?: 0) + 1
            }
        }
    }
    if (counts.isEmpty()) {
        return ReaderDnaSummary(
            personaTitleTr = "Keşif Aşamasında Okur",
            personaSubtitleTr = "Kitaplarına ruh hali etiketi ekledikçe Okur DNA'n burada şekillenir.",
            entries = emptyList(),
            taggedBookCount = 0,
        )
    }
    val total = counts.values.sum().coerceAtLeast(1)
    val sorted = counts.entries
        .sortedByDescending { it.value }
        .map { (mood, count) ->
            ReaderDnaEntry(
                mood = mood,
                count = count,
                fraction = (count.toFloat() / total.toFloat()).coerceIn(0f, 1f),
            )
        }
    val primary = sorted.first().mood
    val secondary = sorted.getOrNull(1)?.mood
    val subtitle = if (secondary != null) {
        "${primary.labelTr} ve ${secondary.labelTr} kitaplarla beslenen bir okuma ruhu."
    } else {
        "${primary.labelTr} atmosferli eserlerin tutkulu takipçisi."
    }
    return ReaderDnaSummary(
        personaTitleTr = primary.personaTitleTr,
        personaSubtitleTr = subtitle,
        entries = sorted,
        taggedBookCount = taggedBooks,
    )
}

/**
 * Manual Monthly Streak Shield status (5 shields/month, manually activated by the user when opening the app).
 */
data class StreakShieldStatus(
    val currentMonthKey: String,
    val remainingShields: Int,
    val usedShieldsThisMonth: Int,
    val rescueCandidateDateIso: String?,
    val recoverableStreakDays: Int,
    val shieldedDates: Set<String>,
) {
    val canRescueNow: Boolean
        get() = rescueCandidateDateIso != null && remainingShields > 0 && recoverableStreakDays > 0
}

fun currentYearMonthIso(): String {
    val cal = Calendar.getInstance()
    return String.format(
        Locale.US,
        "%04d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
    )
}

fun computeStreakShieldStatus(
    profile: UserProfile?,
    sessions: List<ReadingSession>,
    dailyPageGoal: Int,
    dailyMinuteGoal: Int,
): StreakShieldStatus {
    val monthKey = currentYearMonthIso()
    val used = if (profile?.streakShieldsMonth == monthKey) {
        profile.streakShieldsUsed.toInt().coerceIn(0, MONTHLY_STREAK_SHIELD_QUOTA)
    } else {
        0
    }
    val remaining = (MONTHLY_STREAK_SHIELD_QUOTA - used).coerceIn(0, MONTHLY_STREAK_SHIELD_QUOTA)
    val shielded = profile?.shieldedDates?.filter { it.length == 10 }?.toSet().orEmpty()

    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val pagesByDay = mutableMapOf<String, Int>()
    val minutesByDay = mutableMapOf<String, Int>()
    sessions.forEach { s ->
        if (s.sessionDate.length == 10) {
            pagesByDay[s.sessionDate] = (pagesByDay[s.sessionDate] ?: 0) + s.pagesRead.toInt()
            val mins = ((s.durationSeconds + 30L) / 60L).toInt().coerceAtLeast(if (s.durationSeconds > 0) 1 else 0)
            minutesByDay[s.sessionDate] = (minutesByDay[s.sessionDate] ?: 0) + mins
        }
    }
    val safePageGoal = dailyPageGoal.coerceAtLeast(1)
    val safeMinuteGoal = dailyMinuteGoal.coerceAtLeast(1)
    val qualifiedWithoutNewShield = (pagesByDay.keys + minutesByDay.keys).filter { d ->
        (pagesByDay[d] ?: 0) >= safePageGoal || (minutesByDay[d] ?: 0) >= safeMinuteGoal
    }.toSet() + shielded

    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val yesterdayIso = isoFormat.format(cal.time)
    cal.add(Calendar.DAY_OF_YEAR, -1)
    val twoDaysAgoIso = isoFormat.format(cal.time)

    // Yesterday was missed, AND the day before yesterday was part of an active streak!
    var rescueDate: String? = null
    var recoverableDays = 0
    if (yesterdayIso !in qualifiedWithoutNewShield && twoDaysAgoIso in qualifiedWithoutNewShield) {
        rescueDate = yesterdayIso
        // Count how long the streak becomes if yesterday is shielded
        var count = 1 // yesterday itself once shielded
        val checkCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -2)
        }
        while (isoFormat.format(checkCal.time) in qualifiedWithoutNewShield) {
            count++
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        // Plus today if already qualified today
        val todayIso = todayIsoDate()
        if (todayIso in qualifiedWithoutNewShield) {
            count++
        }
        recoverableDays = count
    }

    return StreakShieldStatus(
        currentMonthKey = monthKey,
        remainingShields = remaining,
        usedShieldsThisMonth = used,
        rescueCandidateDateIso = rescueDate,
        recoverableStreakDays = recoverableDays,
        shieldedDates = shielded,
    )
}

/**
 * Monthly 3x3 Reading Bingo computed dynamically from real reading activity.
 */
data class MonthlyBingoCell(
    val id: String,
    val titleTr: String,
    val progressLabelTr: String,
    val completed: Boolean,
)

data class MonthlyBingoBoard(
    val monthLabelTr: String,
    val cells: List<MonthlyBingoCell>,
    val completedCellsCount: Int,
    val completedLinesCount: Int,
    val unlockedTitleTr: String?,
)

fun computeMonthlyBingo(
    books: List<UserBook>,
    sessions: List<ReadingSession>,
    quotes: List<BookQuote>,
    stats: ReadingStatsSummary,
): MonthlyBingoBoard {
    val cal = Calendar.getInstance()
    val monthPrefix = currentYearMonthIso()
    val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("tr-TR"))
        .format(cal.time)
        .replaceFirstChar { it.uppercase(Locale.forLanguageTag("tr-TR")) }

    val monthSessions = sessions.filter { it.sessionDate.startsWith(monthPrefix) }
    val monthPages = monthSessions.sumOf { it.pagesRead.toInt() }
    val monthMinutes = (monthSessions.sumOf { it.durationSeconds } / 60L).toInt()
    val activeDaysThisMonth = monthSessions.map { it.sessionDate }.distinct().size

    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val monthFinishedBooks = books.filter { b ->
        b.readingStatus == ReadingStatus.READ && (
            b.finishedDate?.startsWith(monthPrefix) == true ||
                b.updatedAt?.toDate()?.let { isoFormat.format(it).startsWith(monthPrefix) } == true
            )
    }
    val distinctAuthorsThisMonth = monthFinishedBooks
        .map { it.author.substringBefore(",").trim().lowercase(Locale.forLanguageTag("tr-TR")) }
        .filter { it.isNotBlank() }
        .distinct()
        .size
    val weekendPages = monthSessions.filter { s ->
        runCatching {
            val d = isoFormat.parse(s.sessionDate) ?: return@filter false
            val c = Calendar.getInstance().apply { time = d }
            val dow = c.get(Calendar.DAY_OF_WEEK)
            dow == Calendar.SATURDAY || dow == Calendar.SUNDAY
        }.getOrDefault(false)
    }.sumOf { it.pagesRead.toInt() }
    val monthQuotes = quotes.count { q ->
        q.createdAt?.toDate()?.let { isoFormat.format(it).startsWith(monthPrefix) } == true
    }
    val ratedBooksCount = books.count { it.rating >= 1L }
    val moodTaggedCount = books.count { it.moodTags.isNotEmpty() }

    val cells = listOf(
        MonthlyBingoCell("pages_300", "300 Sayfa Oku", "${monthPages.coerceAtMost(300)}/300", monthPages >= 300),
        MonthlyBingoCell("streak_7", "7 Günlük Seri", "${stats.currentStreak.coerceAtMost(7)}/7 gün", stats.currentStreak >= 7 || stats.longestStreak >= 7),
        MonthlyBingoCell("finish_2", "2 Kitap Bitir", "${monthFinishedBooks.size.coerceAtMost(2)}/2", monthFinishedBooks.size >= 2),
        MonthlyBingoCell("weekend_80", "Hafta Sonu 80 Syf", "${weekendPages.coerceAtMost(80)}/80", weekendPages >= 80),
        MonthlyBingoCell("days_10", "10 Farklı Gün Oku", "${activeDaysThisMonth.coerceAtMost(10)}/10 gün", activeDaysThisMonth >= 10),
        MonthlyBingoCell("authors_2", "2 Farklı Yazar", "${distinctAuthorsThisMonth.coerceAtMost(2)}/2", distinctAuthorsThisMonth >= 2),
        MonthlyBingoCell("quotes_3", "3 Alıntı Kaydet", "${monthQuotes.coerceAtMost(3)}/3", monthQuotes >= 3),
        MonthlyBingoCell("focus_120", "120 dk Odaklanma", "${monthMinutes.coerceAtMost(120)}/120 dk", monthMinutes >= 120),
        MonthlyBingoCell("dna_3", "3 Kitaba Ruh Hali", "${moodTaggedCount.coerceAtMost(3)}/3", moodTaggedCount >= 3 || ratedBooksCount >= 5),
    )

    val lines = listOf(
        listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
        listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
        listOf(0, 4, 8), listOf(2, 4, 6),
    )
    val completedLines = lines.count { triple -> triple.all { cells[it].completed } }
    val completedCells = cells.count { it.completed }
    val title = when {
        completedCells == 9 -> "Ayın Tam Bingo Ustası"
        completedLines >= 2 -> "Çift Bingo Şampiyonu"
        completedLines >= 1 -> "Bingo Avcısı"
        else -> null
    }
    return MonthlyBingoBoard(
        monthLabelTr = monthLabel,
        cells = cells,
        completedCellsCount = completedCells,
        completedLinesCount = completedLines,
        unlockedTitleTr = title,
    )
}

/**
 * Chronological Month-by-Month Finished Books Timeline.
 */
data class MonthlyTimelineGroup(
    val yearMonthKey: String,
    val monthLabelTr: String,
    val books: List<UserBook>,
)

fun computeReadingTimeline(books: List<UserBook>): List<MonthlyTimelineGroup> {
    val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val monthParser = SimpleDateFormat("yyyy-MM", Locale.US)
    val monthFormatter = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("tr-TR"))

    val readBooks = books.filter { it.readingStatus == ReadingStatus.READ }
    val grouped = readBooks.groupBy { book ->
        val dateStr = book.finishedDate?.takeIf { it.length >= 7 }
            ?: book.updatedAt?.toDate()?.let { isoFormat.format(it) }
            ?: book.createdAt?.toDate()?.let { isoFormat.format(it) }
            ?: todayIsoDate()
        dateStr.take(7)
    }

    return grouped.entries
        .sortedByDescending { it.key }
        .map { (ym, list) ->
            val label = runCatching {
                val parsed = monthParser.parse(ym)
                if (parsed != null) {
                    monthFormatter.format(parsed).replaceFirstChar { it.uppercase(Locale.forLanguageTag("tr-TR")) }
                } else ym
            }.getOrDefault(ym)
            MonthlyTimelineGroup(
                yearMonthKey = ym,
                monthLabelTr = label,
                books = list.sortedByDescending { it.finishedDate ?: "" },
            )
        }
}

/**
 * Deterministic short invite code like "NYT-7K4M" derived from user UID.
 */
fun generateInviteCode(uid: String): String {
    val alphabet = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    var hash = 2166136261uL
    uid.forEach { ch ->
        hash = hash xor ch.code.toULong()
        hash *= 16777619uL
    }
    val sb = StringBuilder("NYT-")
    var value = hash
    repeat(4) {
        val idx = (value % alphabet.length.toULong()).toInt()
        sb.append(alphabet[idx])
        value /= alphabet.length.toULong()
        if (value == 0uL) value = hash shr ((it + 1) * 7)
    }
    return sb.toString()
}

fun offsetIsoDate(daysOffset: Int): String {
    val cal = Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, daysOffset)
    }
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
}

/**
 * Firestore document: /users/{userId}/friends/{friendUid}
 */
@Keep
@IgnoreExtraProperties
data class FriendConnection(
    @DocumentId val id: String = "",
    val userId: String = "",
    val friendUid: String = "",
    val friendName: String = "",
    val friendCode: String? = null,
    val friendPhotoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

fun friendshipPairId(uidA: String, uidB: String): String {
    val sorted = listOf(uidA.trim(), uidB.trim()).sorted()
    return "${sorted[0]}_${sorted[1]}"
}

/**
 * Mutual opt-in friendship & friend request document.
 * Firestore document: /friendships/{pairId}
 */
@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val requesterUid: String = "",
    val requesterName: String = "",
    val requesterCode: String? = null,
    val requesterPhotoUrl: String? = null,
    val recipientUid: String = "",
    val recipientName: String = "",
    val recipientCode: String? = null,
    val recipientPhotoUrl: String? = null,
    val status: String = "pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isAccepted(): Boolean = status == "accepted"
    fun isPending(): Boolean = status == "pending"
    fun isIncomingFor(myUid: String): Boolean = status == "pending" && recipientUid == myUid
    fun isOutgoingFor(myUid: String): Boolean = status == "pending" && requesterUid == myUid

    fun otherUid(myUid: String): String =
        if (requesterUid == myUid) recipientUid else requesterUid

    fun otherName(myUid: String): String =
        if (requesterUid == myUid) recipientName else requesterName

    fun otherCode(myUid: String): String? =
        if (requesterUid == myUid) recipientCode else requesterCode

    fun otherPhotoUrl(myUid: String): String? =
        if (requesterUid == myUid) recipientPhotoUrl else requesterPhotoUrl

    fun toFriendConnection(myUid: String): FriendConnection = FriendConnection(
        id = id,
        userId = myUid,
        friendUid = otherUid(myUid),
        friendName = otherName(myUid),
        friendCode = otherCode(myUid),
        friendPhotoUrl = otherPhotoUrl(myUid),
        createdAt = updatedAt ?: createdAt,
    )
}

/**
 * Firestore document: /buddyReads/{buddyReadId}
 */
@Keep
@IgnoreExtraProperties
data class BuddyRead(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val creatorUid: String = "",
    val partnerUid: String = "",
    val creatorName: String = "",
    val partnerName: String = "",
    val bookId: String = "",
    val bookTitle: String = "",
    val bookAuthor: String = "",
    val coverUrl: String? = null,
    val pageCount: Long? = null,
    val creatorPage: Long = 0L,
    val partnerPage: Long = 0L,
    val status: String = "active",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun myPage(myUid: String): Int = if (myUid == creatorUid) creatorPage.toInt() else partnerPage.toInt()
    fun partnerDisplayName(myUid: String): String = if (myUid == creatorUid) partnerName else creatorName
    fun partnerCurrentPage(myUid: String): Int = if (myUid == creatorUid) partnerPage.toInt() else creatorPage.toInt()
}

/**
 * Firestore document: /buddyReads/{buddyReadId}/notes/{noteId}
 */
@Keep
@IgnoreExtraProperties
data class BuddyReadNote(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val authorUid: String = "",
    val authorName: String = "",
    val pageNumber: Long = 0L,
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

/**
 * Firestore document: /readingDuels/{duelId}
 */
@Keep
@IgnoreExtraProperties
data class ReadingDuel(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val challengerUid: String = "",
    val challengerName: String = "",
    val opponentUid: String = "",
    val opponentName: String = "",
    val startDateIso: String = "",
    val endDateIso: String = "",
    val challengerPages: Long = 0L,
    val opponentPages: Long = 0L,
    val status: String = "pending",
    val winnerUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun myPages(myUid: String): Int = if (myUid == challengerUid) challengerPages.toInt() else opponentPages.toInt()
    fun rivalPages(myUid: String): Int = if (myUid == challengerUid) opponentPages.toInt() else challengerPages.toInt()
    fun rivalName(myUid: String): String = if (myUid == challengerUid) opponentName else challengerName
    fun isIncomingPending(myUid: String): Boolean = status == "pending" && opponentUid == myUid
}

/**
 * Firestore document: /clubSpotlight/current (Admin-managed Book of the Month & Announcements)
 */
@Keep
@IgnoreExtraProperties
data class ClubSpotlight(
    @DocumentId val id: String = "",
    val bookId: String? = null,
    val bookTitle: String = "",
    val bookAuthor: String = "",
    val coverUrl: String? = null,
    val announcementTitle: String = "",
    val announcementBody: String = "",
    val clubMonthlyPageGoal: Long = 10000L,
    val monthLabel: String? = null,
    val updatedByUid: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun toCatalogBook(): CatalogBook {
        val cleanId = bookId?.takeIf { it.isNotBlank() } ?: sanitizeBookId("spotlight_$bookTitle")
        return CatalogBook(
            bookId = cleanId,
            workKey = "/works/$cleanId",
            title = bookTitle,
            author = bookAuthor,
            coverUrl = coverUrl,
            thumbnailUrl = coverUrl,
        )
    }
}
