package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Recommend
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BookRecommendation
import com.example.data.model.CatalogBook
import com.example.data.model.ClubActivity
import com.example.data.model.ClubActivityType
import com.example.data.model.ClubProfile
import com.example.data.model.StreakMilestone
import com.example.data.model.UiState
import com.example.ui.components.BookCoverImage
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold
import java.text.SimpleDateFormat
import java.util.Locale

private enum class ClubSubTab(val labelTr: String, val tag: String) {
    FEED("Akış", "club_tab_feed"),
    LEADERBOARD("Sıralama & Seriler", "club_tab_leaderboard"),
    RECOMMENDATIONS("Öneriler", "club_tab_recommendations"),
}

private enum class LeaderboardSort(val labelTr: String) {
    STREAK("En Uzun Seri"),
    MONTHLY_PAGES("Bu Ay Sayfa"),
    YEARLY_BOOKS("Bu Yıl Kitap"),
}

@Composable
fun SocialClubScreen(
    currentUserId: String,
    profilesState: UiState<List<ClubProfile>>,
    activitiesState: UiState<List<ClubActivity>>,
    recommendationsState: UiState<List<BookRecommendation>>,
    onOpenBook: (CatalogBook) -> Unit,
    onAddRecommendedToShelf: (CatalogBook) -> Unit,
    onDeleteRecommendation: (String) -> Unit,
    onOpenDailyCheckIn: () -> Unit,
    onOpenStreakAnalytics: () -> Unit,
    onPreviewMilestone: (StreakMilestone) -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeSubTab by remember { mutableStateOf(ClubSubTab.FEED) }
    var leaderboardSort by remember { mutableStateOf(LeaderboardSort.STREAK) }

    val profiles = (profilesState as? UiState.Success)?.data.orEmpty()
    val activities = (activitiesState as? UiState.Success)?.data.orEmpty()
    val recommendations = (recommendationsState as? UiState.Success)?.data.orEmpty()

    val sortedLeaderboard = remember(profiles, leaderboardSort) {
        when (leaderboardSort) {
            LeaderboardSort.STREAK -> profiles.sortedWith(
                compareByDescending<ClubProfile> { it.currentStreakDays }
                    .thenByDescending { it.longestStreakDays }
                    .thenByDescending { it.monthlyPages }
            )
            LeaderboardSort.MONTHLY_PAGES -> profiles.sortedWith(
                compareByDescending<ClubProfile> { it.monthlyPages }
                    .thenByDescending { it.currentStreakDays }
            )
            LeaderboardSort.YEARLY_BOOKS -> profiles.sortedWith(
                compareByDescending<ClubProfile> { it.yearlyBooks }
                    .thenByDescending { it.monthlyPages }
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("social_club_screen"),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        // Header
        item(key = "club_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 18.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Okuma Kulübü",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Arkadaşların serileri, sıralama ve kitap önerileri",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onOpenDailyCheckIn,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("club_quick_checkin_button"),
                ) {
                    Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("+ Sayfa", maxLines = 1)
                }
            }
        }

        // Live Friends Streak Strip (Friends' streaks visible immediately!)
        item(key = "friend_streaks_strip") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Arkadaşların Serileri",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Analizim →",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenStreakAnalytics)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("club_open_analytics_link"),
                    )
                }

                if (profiles.isEmpty() && profilesState is UiState.Success) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                    ) {
                        Text(
                            text = "Kulüpte henüz seri kaydı yok. Bugünkü okumanı girerek ilk seriyi sen başlat!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(profiles.take(20), key = { "streak_${it.userId.ifBlank { it.id }}" }) { member ->
                            FriendStreakPillCard(
                                profile = member,
                                isCurrentUser = member.userId == currentUserId,
                                onTapBadge = { milestone -> onPreviewMilestone(milestone) },
                            )
                        }
                    }
                }
            }
        }

        // Sub-tab selector
        item(key = "subtabs") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(ClubSubTab.entries, key = { it.name }) { tab ->
                    val selected = activeSubTab == tab
                    val countSuffix = when (tab) {
                        ClubSubTab.RECOMMENDATIONS -> if (recommendations.isNotEmpty()) " (${recommendations.size})" else ""
                        else -> ""
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { activeSubTab = tab },
                        label = { Text("${tab.labelTr}$countSuffix") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        ),
                        modifier = Modifier.testTag(tab.tag),
                    )
                }
            }
        }

        when (activeSubTab) {
            ClubSubTab.FEED -> {
                when (activitiesState) {
                    is UiState.Loading -> {
                        item(key = "feed_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item(key = "feed_error") {
                            ErrorRetryBanner(
                                message = activitiesState.message,
                                onRetry = {},
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (activities.isEmpty()) {
                            item(key = "feed_empty") {
                                ClubEmptyCard(
                                    icon = Icons.Rounded.Groups,
                                    title = "Kulüp akışı sakin",
                                    subtitle = "Sen veya arkadaşların bir kitabı bitirdiğinde, puanladığında ya da seri kilometre taşına ulaştığında burada canlı olarak görünecek.",
                                )
                            }
                        } else {
                            items(activities, key = { "act_${it.id.ifBlank { it.hashCode().toString() }}" }) { activity ->
                                ClubActivityCard(
                                    activity = activity,
                                    isCurrentUser = activity.userId == currentUserId,
                                    onOpenBook = {
                                        if (!activity.bookId.isNullOrBlank() && !activity.bookTitle.isNullOrBlank()) {
                                            onOpenBook(
                                                CatalogBook(
                                                    bookId = activity.bookId,
                                                    workKey = "/works/${activity.bookId}",
                                                    title = activity.bookTitle,
                                                    author = activity.bookAuthor ?: "Bilinmeyen Yazar",
                                                    coverUrl = activity.coverUrl,
                                                    thumbnailUrl = activity.coverUrl,
                                                )
                                            )
                                        }
                                    },
                                    onOpenMilestone = { milestone -> onPreviewMilestone(milestone) },
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            ClubSubTab.LEADERBOARD -> {
                item(key = "leaderboard_sort") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(LeaderboardSort.entries, key = { it.name }) { sort ->
                            FilterChip(
                                selected = leaderboardSort == sort,
                                onClick = { leaderboardSort = sort },
                                label = { Text(sort.labelTr) },
                                modifier = Modifier.testTag("leaderboard_sort_${sort.name.lowercase()}"),
                            )
                        }
                    }
                }

                when (profilesState) {
                    is UiState.Loading -> {
                        item(key = "lb_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item(key = "lb_error") {
                            ErrorRetryBanner(
                                message = profilesState.message,
                                onRetry = {},
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (sortedLeaderboard.isEmpty()) {
                            item(key = "lb_empty") {
                                ClubEmptyCard(
                                    icon = Icons.Rounded.EmojiEvents,
                                    title = "Sıralama henüz oluşmadı",
                                    subtitle = "Günlük okuma girdikçe arkadaşlarınla seri, aylık sayfa ve yıllık kitap sıralamasında yarışabilirsin.",
                                )
                            }
                        } else {
                            itemsIndexed(
                                sortedLeaderboard,
                                key = { _, p -> "lb_${p.userId.ifBlank { p.id }}" },
                            ) { index, profile ->
                                LeaderboardRowCard(
                                    rank = index + 1,
                                    profile = profile,
                                    sortMode = leaderboardSort,
                                    isCurrentUser = profile.userId == currentUserId,
                                    onTapBadge = { milestone -> onPreviewMilestone(milestone) },
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }
                }
            }

            ClubSubTab.RECOMMENDATIONS -> {
                when (recommendationsState) {
                    is UiState.Loading -> {
                        item(key = "rec_loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                    is UiState.Error -> {
                        item(key = "rec_error") {
                            ErrorRetryBanner(
                                message = recommendationsState.message,
                                onRetry = {},
                                modifier = Modifier.padding(horizontal = 20.dp),
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (recommendations.isEmpty()) {
                            item(key = "rec_empty") {
                                ClubEmptyCard(
                                    icon = Icons.Rounded.Recommend,
                                    title = "Henüz kitap önerisi yok",
                                    subtitle = "Herhangi bir kitabın detay sayfasındaki “Arkadaşa Öner” düğmesiyle arkadaşlarına “Mutlaka Oku” önerisi gönderebilirsin.",
                                )
                            }
                        } else {
                            items(recommendations, key = { "rec_${it.id.ifBlank { it.hashCode().toString() }}" }) { rec ->
                                RecommendationCard(
                                    recommendation = rec,
                                    currentUserId = currentUserId,
                                    onOpenBook = { onOpenBook(rec.toCatalogBook()) },
                                    onAddToShelf = { onAddRecommendedToShelf(rec.toCatalogBook()) },
                                    onDelete = { onDeleteRecommendation(rec.id) },
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FriendStreakPillCard(
    profile: ClubProfile,
    isCurrentUser: Boolean,
    onTapBadge: (StreakMilestone) -> Unit,
) {
    val milestone = remember(profile.currentStreakDays) {
        StreakMilestone.highestUnlocked(profile.currentStreakDays.toInt())
    }
    val accent = milestone?.let { Color(0xFF000000L or (it.primaryHex and 0xFFFFFFL)) }
        ?: MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (isCurrentUser) 1.5.dp else 1.dp,
            color = if (isCurrentUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier
            .width(142.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = milestone != null) {
                if (milestone != null) onTapBadge(milestone)
            }
            .testTag("friend_streak_card_${profile.userId}"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(contentAlignment = Alignment.BottomEnd) {
                ClubAvatar(
                    name = profile.displayName,
                    photoUrl = profile.photoUrl,
                    sizeDp = 46,
                )
                Surface(
                    shape = CircleShape,
                    color = accent,
                    modifier = Modifier.size(20.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
            Text(
                text = if (isCurrentUser) "${profile.displayName} (Sen)" else profile.displayName,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${profile.currentStreakDays} Gün Seri",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
            if (milestone != null) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = milestone.titleTr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            } else {
                Text(
                    text = "Hedef: ${profile.dailyPageGoal} s/gün",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ClubActivityCard(
    activity: ClubActivity,
    isCurrentUser: Boolean,
    onOpenBook: () -> Unit,
    onOpenMilestone: (StreakMilestone) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateLabel = remember(activity.createdAt) {
        val date = activity.createdAt?.toDate()
        if (date != null) SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("tr-TR")).format(date) else "Az önce"
    }
    val milestone = remember(activity.streakDays) {
        activity.streakDays?.toInt()?.let { StreakMilestone.highestUnlocked(it) }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ClubAvatar(name = activity.userName, photoUrl = activity.userPhotoUrl, sizeDp = 38)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isCurrentUser) "${activity.userName} (Sen)" else activity.userName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    )
                    Text(
                        text = "${activity.type.labelTr} • $dateLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (activity.type == ClubActivityType.MILESTONE_STREAK && milestone != null) {
                val primary = Color(0xFF000000L or (milestone.primaryHex and 0xFFFFFFL))
                val bgTop = Color(0xFF000000L or (milestone.bgTopHex and 0xFFFFFFL))
                val bgBottom = Color(0xFF000000L or (milestone.bgBottomHex and 0xFFFFFFL))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenMilestone(milestone) },
                ) {
                    Row(
                        modifier = Modifier
                            .background(Brush.horizontalGradient(listOf(bgTop, bgBottom)))
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = primary,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${activity.streakDays ?: milestone.days} Günlük Seri • ${milestone.titleTr}",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                            Text(
                                text = activity.note ?: milestone.subtitleTr,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 2,
                            )
                        }
                    }
                }
            } else if (!activity.bookTitle.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable(onClick = onOpenBook)
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    BookCoverImage(
                        coverUrl = activity.coverUrl,
                        title = activity.bookTitle,
                        cornerRadius = 8.dp,
                        modifier = Modifier
                            .width(46.dp)
                            .height(68.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activity.bookTitle,
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!activity.bookAuthor.isNullOrBlank()) {
                            Text(
                                text = activity.bookAuthor,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if ((activity.rating ?: 0L) > 0L) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = StarGold,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = "${activity.rating}/5 puan verdi",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    profile: ClubProfile,
    sortMode: LeaderboardSort,
    isCurrentUser: Boolean,
    onTapBadge: (StreakMilestone) -> Unit,
    modifier: Modifier = Modifier,
) {
    val milestone = remember(profile.currentStreakDays) {
        StreakMilestone.highestUnlocked(profile.currentStreakDays.toInt())
    }
    val medalColor = when (rank) {
        1 -> Color(0xFFFFC107)
        2 -> Color(0xFF94A3B8)
        3 -> Color(0xFFD97706)
        else -> MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val primaryMetric = when (sortMode) {
        LeaderboardSort.STREAK -> "${profile.currentStreakDays} gün"
        LeaderboardSort.MONTHLY_PAGES -> "${profile.monthlyPages} sayfa"
        LeaderboardSort.YEARLY_BOOKS -> "${profile.yearlyBooks} kitap"
    }
    val secondarySummary = "Seri: ${profile.currentStreakDays}g • Bu ay: ${profile.monthlyPages}s • Yıl: ${profile.yearlyBooks} kitap"

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isCurrentUser) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (isCurrentUser) 1.5.dp else 1.dp,
            color = if (isCurrentUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = milestone != null) { if (milestone != null) onTapBadge(milestone) },
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = medalColor,
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$rank",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = if (rank <= 3) Color.Black else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            ClubAvatar(name = profile.displayName, photoUrl = profile.photoUrl, sizeDp = 42)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isCurrentUser) "${profile.displayName} (Sen)" else profile.displayName,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = secondarySummary,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (milestone != null) {
                    val accent = Color(0xFF000000L or (milestone.primaryHex and 0xFFFFFFL))
                    Text(
                        text = "Rozet: ${milestone.titleTr}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                        maxLines = 1,
                    )
                }
            }
            Text(
                text = primaryMetric,
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun RecommendationCard(
    recommendation: BookRecommendation,
    currentUserId: String,
    onOpenBook: () -> Unit,
    onAddToShelf: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isMine = recommendation.fromUserId == currentUserId
    val isForMe = recommendation.toUserId == currentUserId
    val targetLabel = when {
        recommendation.toUserId == "all" -> "Tüm Kulübe"
        isForMe -> "Sana özel"
        else -> "${recommendation.toUserName} için"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (isForMe) 1.5.dp else 1.dp,
            color = if (isForMe) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = targetLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = "${recommendation.fromUserName} önerdi",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isMine) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Öneriyi sil",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenBook),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BookCoverImage(
                    coverUrl = recommendation.coverUrl,
                    title = recommendation.bookTitle,
                    cornerRadius = 8.dp,
                    modifier = Modifier
                        .width(52.dp)
                        .height(78.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = recommendation.bookTitle,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = recommendation.bookAuthor,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "“${recommendation.message}”",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            FilledTonalButton(
                onClick = onAddToShelf,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("rec_add_to_shelf_${recommendation.id}"),
            ) {
                Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Okuyacaklarıma Ekle")
            }
        }
    }
}

@Composable
private fun ClubAvatar(
    name: String,
    photoUrl: String?,
    sizeDp: Int,
) {
    if (!photoUrl.isNullOrBlank()) {
        AsyncImage(
            model = photoUrl,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(sizeDp.dp)
                .clip(CircleShape),
        )
    } else {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(sizeDp.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = name.take(1).uppercase().ifBlank { "O" },
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun ClubEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
            )
            Text(
                text = title,
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
