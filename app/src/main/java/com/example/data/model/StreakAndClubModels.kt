package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * 12 milestone streak days (10, 50, 100, 200, ..., 1000) plus the ultimate LEGENDARY final tier
 * unlocked right after completing the 1000-day milestone (nothing comes after LEGENDARY).
 */
enum class StreakMilestone(
    val days: Int,
    val titleTr: String,
    val subtitleTr: String,
    val badgeShortTr: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val accentHex: Long,
    val bgTopHex: Long,
    val bgBottomHex: Long,
    val isFinalLegendary: Boolean = false,
) {
    DAYS_10(
        days = 10,
        titleTr = "Kıvılcım Serisi",
        subtitleTr = "Alışkanlığın ilk ateşi yakıldı — 10 gün kesintisiz okuma!",
        badgeShortTr = "10 Gün",
        primaryHex = 0xFFFF7A18,
        secondaryHex = 0xFFFFB347,
        accentHex = 0xFFFFE082,
        bgTopHex = 0xFF23110B,
        bgBottomHex = 0xFF0E0908,
    ),
    DAYS_50(
        days = 50,
        titleTr = "Güneş Meşalesi",
        subtitleTr = "50 gün boyunca her gün sayfalar çevrildi — durdurulamaz ritim!",
        badgeShortTr = "50 Gün",
        primaryHex = 0xFFF59E0B,
        secondaryHex = 0xFFFBBF24,
        accentHex = 0xFFFEF08A,
        bgTopHex = 0xFF241A08,
        bgBottomHex = 0xFF0D0B07,
    ),
    DAYS_100(
        days = 100,
        titleTr = "Zümrüt Yüzüncü Gün",
        subtitleTr = "Üç haneli efsane başladı — 100 gün saf okuma disiplini!",
        badgeShortTr = "100 Gün",
        primaryHex = 0xFF10B981,
        secondaryHex = 0xFF34D399,
        accentHex = 0xFFA7F3D0,
        bgTopHex = 0xFF07221B,
        bgBottomHex = 0xFF060F0D,
    ),
    DAYS_200(
        days = 200,
        titleTr = "Safir Takımyıldız",
        subtitleTr = "200 gece boyunca yıldızlar gibi parlayan okuma serisi!",
        badgeShortTr = "200 Gün",
        primaryHex = 0xFF3B82F6,
        secondaryHex = 0xFF60A5FA,
        accentHex = 0xFFBFDBFE,
        bgTopHex = 0xFF0A1931,
        bgBottomHex = 0xFF060B16,
    ),
    DAYS_300(
        days = 300,
        titleTr = "Yakut Alev Girdabı",
        subtitleTr = "300 günlük sarsılmaz irade — kitaplarla büyüyen bir yıl!",
        badgeShortTr = "300 Gün",
        primaryHex = 0xFFEF4444,
        secondaryHex = 0xFFF43F5E,
        accentHex = 0xFFFDA4AF,
        bgTopHex = 0xFF2B0A12,
        bgBottomHex = 0xFF110609,
    ),
    DAYS_400(
        days = 400,
        titleTr = "Ametist Prizma",
        subtitleTr = "Bir yılı geride bıraktın — 400 gün kristal berraklığında okuma!",
        badgeShortTr = "400 Gün",
        primaryHex = 0xFF9333EA,
        secondaryHex = 0xFFC084FC,
        accentHex = 0xFFF0ABFC,
        bgTopHex = 0xFF1F0B30,
        bgBottomHex = 0xFF0B0613,
    ),
    DAYS_500(
        days = 500,
        titleTr = "Altın Anka • Yarı Bin",
        subtitleTr = "500 gün! Kitaplıklar dolusu bilgi ve kusursuz bir alışkanlık!",
        badgeShortTr = "500 Gün",
        primaryHex = 0xFFEAB308,
        secondaryHex = 0xFFF97316,
        accentHex = 0xFFFEF9C3,
        bgTopHex = 0xFF291B05,
        bgBottomHex = 0xFF110A04,
    ),
    DAYS_600(
        days = 600,
        titleTr = "Kuzey Işıkları",
        subtitleTr = "600 gün aralıksız okuma — nadir görülen bir okur efsanesi!",
        badgeShortTr = "600 Gün",
        primaryHex = 0xFF06B6D4,
        secondaryHex = 0xFF2DD4BF,
        accentHex = 0xFF99F6E4,
        bgTopHex = 0xFF062129,
        bgBottomHex = 0xFF050D12,
    ),
    DAYS_700(
        days = 700,
        titleTr = "Kozmik Süpernova",
        subtitleTr = "700 gün! Neredeyse iki yıl boyunca tek bir gün bile kopmadı!",
        badgeShortTr = "700 Gün",
        primaryHex = 0xFFEC4899,
        secondaryHex = 0xFF8B5CF6,
        accentHex = 0xFFF9A8D4,
        bgTopHex = 0xFF250923,
        bgBottomHex = 0xFF0C0612,
    ),
    DAYS_800(
        days = 800,
        titleTr = "Obsidiyen & Altın Taç",
        subtitleTr = "800 gün krallık seviyesi disiplin — gerçek bir kitap ustası!",
        badgeShortTr = "800 Gün",
        primaryHex = 0xFFD97706,
        secondaryHex = 0xFFFDE68A,
        accentHex = 0xFFFFFFFF,
        bgTopHex = 0xFF1C1917,
        bgBottomHex = 0xFF09090B,
    ),
    DAYS_900(
        days = 900,
        titleTr = "Gümüş Meteor Yağmuru",
        subtitleTr = "900 gün! Efsanevi 1000. güne yalnızca son bir adım kaldı!",
        badgeShortTr = "900 Gün",
        primaryHex = 0xFF38BDF8,
        secondaryHex = 0xFFE2E8F0,
        accentHex = 0xFFBAE6FD,
        bgTopHex = 0xFF0C1A2A,
        bgBottomHex = 0xFF060B12,
    ),
    DAYS_1000(
        days = 1000,
        titleTr = "Efsanevi Binlik • 1000 Gün",
        subtitleTr = "1000 GÜN KESİNTİSİZ OKUMA! Şimdi son ve en büyük unvan açılıyor!",
        badgeShortTr = "1000 Gün",
        primaryHex = 0xFFFFD700,
        secondaryHex = 0xFF38BDF8,
        accentHex = 0xFFF472B6,
        bgTopHex = 0xFF1B1033,
        bgBottomHex = 0xFF080710,
    ),
    LEGENDARY(
        days = 1000,
        titleTr = "LEGENDARY • Efsanevi Son Zirve",
        subtitleTr = "1000 günü aştın — bundan sonrası yok! Tüm zamanların ölümsüz okuru oldun!",
        badgeShortTr = "LEGENDARY",
        primaryHex = 0xFFFFD700,
        secondaryHex = 0xFF22D3EE,
        accentHex = 0xFFF43F5E,
        bgTopHex = 0xFF160932,
        bgBottomHex = 0xFF05040D,
        isFinalLegendary = true,
    );

    companion object {
        val numericMilestones: List<StreakMilestone>
            get() = entries.filter { !it.isFinalLegendary }

        fun exactForDays(days: Int): StreakMilestone? =
            numericMilestones.firstOrNull { it.days == days }

        fun highestUnlocked(days: Int): StreakMilestone? =
            if (days >= 1000) LEGENDARY else numericMilestones.lastOrNull { days >= it.days }

        fun nextTarget(days: Int): StreakMilestone? =
            numericMilestones.firstOrNull { it.days > days }

        fun unlockedList(days: Int): List<StreakMilestone> =
            entries.filter { days >= it.days }
    }
}

enum class DailyPacePreset(
    val labelTr: String,
    val minutes: Int,
    val pages: Int,
    val descriptionTr: String,
) {
    CASUAL("Rahat", 5, 5, "Günde 5 dk veya 5 sayfa"),
    REGULAR("Düzenli", 10, 10, "Günde 10 dk veya 10 sayfa"),
    SERIOUS("Ciddi", 15, 20, "Günde 15 dk veya 20 sayfa"),
    INTENSE("Yoğun", 30, 40, "Günde 30 dk veya 40 sayfa"),
}

enum class ClubActivityType(val key: String, val labelTr: String) {
    FINISHED_BOOK("finished_book", "Kitap Bitirdi"),
    MILESTONE_STREAK("milestone_streak", "Seri Kilometre Taşı"),
    STARTED_BOOK("started_book", "Okumaya Başladı"),
    RATED_BOOK("rated_book", "Kitap Puanladı");

    companion object {
        fun fromKey(raw: String?): ClubActivityType =
            entries.firstOrNull { it.key == raw } ?: FINISHED_BOOK
    }
}

/**
 * Firestore document: /clubProfiles/{userId}
 * Zero-PII public reader profile for the Friends Club feed, Streak visibility, and Leaderboard.
 */
@Keep
@IgnoreExtraProperties
data class ClubProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    val inviteCode: String? = null,
    val currentStreakDays: Long = 0L,
    val longestStreakDays: Long = 0L,
    val monthlyPages: Long = 0L,
    val monthlyBooks: Long = 0L,
    val yearlyBooks: Long = 0L,
    val totalPagesRead: Long = 0L,
    val dailyPageGoal: Long = 10L,
    val dailyMinuteGoal: Long = 10L,
    val readerPersona: String? = null,
    val topMoods: List<String> = emptyList(),
    val recentFinishedTitles: List<String> = emptyList(),
    val duelWins: Long = 0L,
    val bingoCompletedCount: Long = 0L,
    val xpPoints: Long = 0L,
    val rankTitle: String? = null,
    val pinnedTrophyId: String? = null,
    val visibility: String = "public",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * Firestore document: /clubActivities/{activityId}
 * Shared friend activity feed item (finished books, ratings, streak milestones). Zero PII.
 */
@Keep
@IgnoreExtraProperties
data class ClubActivity(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userPhotoUrl: String? = null,
    val activityType: String = ClubActivityType.FINISHED_BOOK.key,
    val bookId: String? = null,
    val bookTitle: String? = null,
    val bookAuthor: String? = null,
    val coverUrl: String? = null,
    val rating: Long? = null,
    val streakDays: Long? = null,
    val note: String? = null,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val type: ClubActivityType
        get() = ClubActivityType.fromKey(activityType)
}

/**
 * Firestore document: /bookRecommendations/{recId}
 * Friend-to-friend or club-wide "Mutlaka Oku" book recommendation. Zero PII.
 */
@Keep
@IgnoreExtraProperties
data class BookRecommendation(
    @DocumentId val id: String = "",
    val fromUserId: String = "",
    val fromUserName: String = "",
    val toUserId: String = "all",
    val toUserName: String = "Tüm Kulüp",
    val bookId: String = "",
    val bookTitle: String = "",
    val bookAuthor: String = "",
    val coverUrl: String? = null,
    val message: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    fun toCatalogBook(): CatalogBook = CatalogBook(
        bookId = bookId.ifBlank { sanitizeBookId("rec_$id") },
        workKey = "/works/${bookId.ifBlank { id }}",
        title = bookTitle,
        author = bookAuthor,
        coverUrl = coverUrl,
        thumbnailUrl = coverUrl,
    )
}
