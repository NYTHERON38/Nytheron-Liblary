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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.ui.graphics.graphicsLayer
import com.example.data.model.BookMoodTag
import com.example.data.model.CatalogBook
import com.example.data.model.ListColorKey
import com.example.data.model.MONTHLY_STREAK_SHIELD_QUOTA
import com.example.data.model.ReadingList
import com.example.data.model.ReadingStatsSummary
import com.example.data.model.ReadingStatus
import com.example.data.model.StreakMilestone
import com.example.data.model.StreakShieldStatus
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.data.model.computeSeriesProgress
import com.example.data.preferences.BookshelfStyle
import com.example.ui.components.AnimatedEditorialProgressBar
import com.example.ui.components.BookCoverImage
import com.example.ui.components.BookPickerWheelDialog
import com.example.ui.components.EditorialCardEntrance
import com.example.ui.components.EmptyShelfState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.components.HalfStarBadgePill
import com.example.ui.components.StatusBadge
import com.example.ui.components.StreakShieldRescueBanner
import com.example.ui.components.VisualBookshelfRow
import com.example.ui.components.editorialPressScale
import com.example.ui.components.listAccentColor
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold

private enum class ShelfFilter(val labelTr: String) {
    ALL("Tümü"),
    READING("Okuyorum"),
    WANT_TO_READ("Okumak İstiyorum"),
    READ("Okudum"),
    FAVORITES("Favoriler"),
}

@Composable
fun LibraryScreen(
    booksState: UiState<List<UserBook>>,
    quotesCount: Int,
    onBookClick: (CatalogBook) -> Unit,
    onToggleFavorite: (CatalogBook) -> Unit,
    onOpenQuotes: () -> Unit,
    onStartTimer: (CatalogBook) -> Unit,
    onGoExplore: () -> Unit,
    vocabCount: Int = 0,
    wishlistCount: Int = 0,
    onOpenVocabulary: () -> Unit = {},
    onOpenWishlist: () -> Unit = {},
    onOpenManualAdd: () -> Unit = {},
    readingStats: ReadingStatsSummary? = null,
    dailyPageGoal: Int = 25,
    dailyMinuteGoal: Int = 20,
    onOpenDailyCheckIn: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    streakShieldStatus: StreakShieldStatus? = null,
    onUseStreakShield: (String) -> Unit = {},
    isBookshelfView: Boolean = false,
    onToggleBookshelfView: (Boolean) -> Unit = {},
    onStartReadingBook: (CatalogBook) -> Unit = {},
    bookshelfStyle: BookshelfStyle = BookshelfStyle.OAK_WOOD,
    onChangeBookshelfStyle: (BookshelfStyle) -> Unit = {},
    isRecoveringCovers: Boolean = false,
    onRecoverMissingCovers: () -> Unit = {},
    onQuickAddPages: ((UserBook, Int) -> Unit)? = null,
    onOpenGlobalSearch: () -> Unit = {},
    readingLists: List<ReadingList> = emptyList(),
    onCreateReadingList: ((String, String, ListColorKey) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(ShelfFilter.ALL) }
    var selectedCustomListId by remember { mutableStateOf<String?>(null) }
    var selectedMoodKey by remember { mutableStateOf<String?>(null) }
    var filterQuery by remember { mutableStateOf("") }
    var showBookWheelDialog by remember { mutableStateOf(false) }
    var showCreateShelfDialog by remember { mutableStateOf(false) }
    val allShelfBooks = (booksState as? UiState.Success)?.data.orEmpty()
    val seriesGroups = remember(allShelfBooks) { computeSeriesProgress(allShelfBooks) }
    val activeCustomList = remember(readingLists, selectedCustomListId) {
        selectedCustomListId?.let { id -> readingLists.firstOrNull { it.id == id } }
    }
    val filteredBooks by remember(allShelfBooks, selectedFilter, filterQuery, activeCustomList, selectedMoodKey) {
        derivedStateOf {
            val q = filterQuery.trim().lowercase()
            allShelfBooks.filter { book ->
                val matchesFilter = when (selectedFilter) {
                    ShelfFilter.ALL -> true
                    ShelfFilter.READING -> book.readingStatus == ReadingStatus.READING
                    ShelfFilter.WANT_TO_READ -> book.readingStatus == ReadingStatus.WANT_TO_READ
                    ShelfFilter.READ -> book.readingStatus == ReadingStatus.READ
                    ShelfFilter.FAVORITES -> book.favorite
                }
                val matchesCustomShelf = activeCustomList == null ||
                    book.bookId in activeCustomList.bookIds ||
                    book.id in activeCustomList.bookIds
                val matchesMood = selectedMoodKey == null || selectedMoodKey in book.moodTags
                val matchesQuery = q.isEmpty() ||
                    book.title.lowercase().contains(q) ||
                    book.author.lowercase().contains(q)
                matchesFilter && matchesCustomShelf && matchesMood && matchesQuery
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 18.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Kitaplığım",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Raflarınız, serileriniz ve okuma ilerlemeniz",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = onOpenManualAdd,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("library_manual_add_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Manuel Ekle", maxLines = 1)
                }
            }
        }

        // Manual Streak Shield Rescue Banner (shown if yesterday was missed & shields remain)
        if (streakShieldStatus?.canRescueNow == true) {
            item(key = "streak_shield_rescue") {
                StreakShieldRescueBanner(
                    status = streakShieldStatus,
                    onUseShield = onUseStreakShield,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 10.dp),
                )
            }
        }

        // Duolingo-style daily streak check-in banner
        if (readingStats != null) {
            item(key = "daily_streak_banner") {
                val safePageGoal = dailyPageGoal.coerceAtLeast(1)
                val safeMinGoal = dailyMinuteGoal.coerceAtLeast(1)
                val progress = maxOf(
                    (readingStats.todayPages.toFloat() / safePageGoal.toFloat()).coerceIn(0f, 1f),
                    (readingStats.todayMinutes.toFloat() / safeMinGoal.toFloat()).coerceIn(0f, 1f),
                )
                val nextTarget = StreakMilestone.nextTarget(readingStats.currentStreak)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (readingStats.todayGoalCompleted) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLowest
                    },
                    border = BorderStroke(
                        1.dp,
                        if (readingStats.todayGoalCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 10.dp)
                        .testTag("library_daily_streak_banner"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = if (readingStats.todayGoalCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = if (readingStats.todayGoalCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(26.dp),
                                )
                                Column {
                                    Text(
                                        text = "${readingStats.currentStreak} Günlük Seri",
                                        fontFamily = LoraFontFamily,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (readingStats.todayGoalCompleted) {
                                            "Bugünkü hedef tamamlandı • ${readingStats.todayPages} sayfa"
                                        } else {
                                            "Bugün: ${readingStats.todayPages}/$safePageGoal sayfa • ${readingStats.todayMinutes}/$safeMinGoal dk"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (nextTarget != null) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            text = "Hedef: ${nextTarget.days}g",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                if (streakShieldStatus != null) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Shield,
                                                contentDescription = "Aylık Seri Kalkanı",
                                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                                modifier = Modifier.size(12.dp),
                                            )
                                            Text(
                                                text = "${streakShieldStatus.remainingShields}/$MONTHLY_STREAK_SHIELD_QUOTA",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedEditorialProgressBar(
                            progress = progress,
                            height = 7.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = onOpenDailyCheckIn,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("library_daily_checkin_button"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Sayfa / Dk Gir", maxLines = 1)
                            }
                            FilledTonalButton(
                                onClick = onOpenAnalytics,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("library_analytics_button"),
                            ) {
                                Icon(Icons.Rounded.BarChart, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Seri & Analiz", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        when (booksState) {
            is UiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            is UiState.Error -> {
                item(key = "error") {
                    ErrorRetryBanner(
                        message = booksState.message,
                        onRetry = {},
                        modifier = Modifier.padding(20.dp),
                    )
                }
            }

            is UiState.Success -> {
                val allBooks = booksState.data
                val readCount = allBooks.count { it.readingStatus == ReadingStatus.READ }
                val readingCount = allBooks.count { it.readingStatus == ReadingStatus.READING }
                val wantCount = allBooks.count { it.readingStatus == ReadingStatus.WANT_TO_READ }

                // Compact editorial stats strip
                item(key = "stats") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ShelfStatTile(
                            count = readingCount,
                            label = "Okuyorum",
                            accent = MaterialTheme.colorScheme.tertiaryContainer,
                            onAccent = MaterialTheme.colorScheme.onTertiaryContainer,
                            onClick = { selectedFilter = ShelfFilter.READING },
                            modifier = Modifier.weight(1f),
                        )
                        ShelfStatTile(
                            count = wantCount,
                            label = "İstiyorum",
                            accent = MaterialTheme.colorScheme.secondaryContainer,
                            onAccent = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = { selectedFilter = ShelfFilter.WANT_TO_READ },
                            modifier = Modifier.weight(1f),
                        )
                        ShelfStatTile(
                            count = readCount,
                            label = "Okudum",
                            accent = MaterialTheme.colorScheme.primaryContainer,
                            onAccent = MaterialTheme.colorScheme.onPrimaryContainer,
                            onClick = { selectedFilter = ShelfFilter.READ },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                // Quick shortcuts: Quotes and Timer
                item(key = "quick_shortcuts") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "sc_quotes") {
                            QuickShortcutPill(
                                icon = Icons.Rounded.FormatQuote,
                                label = if (quotesCount > 0) "Alıntılar ($quotesCount)" else "Alıntı Defteri",
                                onClick = onOpenQuotes,
                                testTag = "library_quotes_shortcut",
                            )
                        }
                        val readingCandidate = allBooks.firstOrNull { it.readingStatus == ReadingStatus.READING }
                            ?: allBooks.firstOrNull()
                        if (readingCandidate != null) {
                            item(key = "sc_timer") {
                                QuickShortcutPill(
                                    icon = Icons.Rounded.Timer,
                                    label = "Okuma Başlat",
                                    onClick = { onStartTimer(readingCandidate.toCatalogBook()) },
                                    testTag = "library_timer_shortcut",
                                )
                            }
                        }
                        item(key = "sc_global_search") {
                            QuickShortcutPill(
                                icon = Icons.Rounded.ManageSearch,
                                label = "Hangi Kitaptaydı?",
                                onClick = onOpenGlobalSearch,
                                testTag = "library_global_search_shortcut",
                            )
                        }
                        val missingCoverCount = allBooks.count {
                            (it.coverUrl.isNullOrBlank() && it.customLocalCoverPath.isNullOrBlank()) || (it.pageCount ?: 0L) <= 0L
                        }
                        if (missingCoverCount > 0) {
                            item(key = "sc_recover_covers") {
                                QuickShortcutPill(
                                    icon = Icons.Rounded.AutoFixHigh,
                                    label = if (isRecoveringCovers) "Kapaklar Taranıyor..." else "Eksik Kapak Bul ($missingCoverCount)",
                                    onClick = onRecoverMissingCovers,
                                    testTag = "library_recover_covers_shortcut",
                                )
                            }
                        }
                        item(key = "sc_vocab") {
                            QuickShortcutPill(
                                icon = Icons.Rounded.Translate,
                                label = if (vocabCount > 0) "Kelimeler ($vocabCount)" else "Kelime Defteri",
                                onClick = onOpenVocabulary,
                                testTag = "library_vocab_shortcut",
                            )
                        }
                        item(key = "sc_wishlist") {
                            QuickShortcutPill(
                                icon = Icons.Rounded.ShoppingBag,
                                label = if (wishlistCount > 0) "Alınacaklar ($wishlistCount)" else "Alınacaklar",
                                onClick = onOpenWishlist,
                                testTag = "library_wishlist_shortcut",
                            )
                        }
                        item(key = "sc_wheel") {
                            QuickShortcutPill(
                                icon = Icons.Rounded.Casino,
                                label = "Ne Okusam?",
                                onClick = { showBookWheelDialog = true },
                                testTag = "library_wheel_shortcut",
                            )
                        }
                    }
                }

                // Series Progress Strip (when user tracks at least 1 series)
                if (seriesGroups.isNotEmpty()) {
                    item(key = "series_progress_strip") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp, bottom = 4.dp),
                        ) {
                            Text(
                                text = "Seri İlerlemen",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                            )
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(seriesGroups, key = { it.seriesName }) { group ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .width(210.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                (group.nextBook ?: group.books.firstOrNull())?.let {
                                                    onBookClick(it.toCatalogBook())
                                                }
                                            },
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.AutoStories,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = group.seriesName,
                                                    fontFamily = LoraFontFamily,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            AnimatedEditorialProgressBar(
                                                progress = group.progressFraction,
                                                height = 6.dp,
                                            )
                                            Text(
                                                text = if (group.nextBook != null) {
                                                    "${group.completedCount}/${group.books.size} tamam • Sıradaki: ${group.nextBook.title}"
                                                } else {
                                                    "${group.completedCount}/${group.books.size} Seri Tamamlandı!"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Filter chips + List / Visual Bookshelf view toggle
                item(key = "filters") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        LazyRow(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(start = 20.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(ShelfFilter.entries, key = { it.name }) { filter ->
                                val selected = selectedFilter == filter
                                FilterChip(
                                    selected = selected,
                                    onClick = { selectedFilter = filter },
                                    label = { Text(filter.labelTr) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                    ),
                                    modifier = Modifier.testTag("shelf_filter_${filter.name.lowercase()}"),
                                )
                            }
                        }
                        IconButton(
                            onClick = { onToggleBookshelfView(!isBookshelfView) },
                            modifier = Modifier.testTag("library_view_mode_toggle"),
                        ) {
                            Icon(
                                imageVector = if (isBookshelfView) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                contentDescription = if (isBookshelfView) "Liste görünümüne geç" else "Görsel raf görünümüne geç",
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                // Custom Collection Shelves quick filter strip (Özel Koleksiyon Rafları)
                if (readingLists.isNotEmpty() || onCreateReadingList != null) {
                    item(key = "custom_shelves_strip") {
                        LazyRow(
                            modifier = Modifier.testTag("custom_shelves_strip"),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item(key = "custom_shelf_all") {
                                FilterChip(
                                    selected = selectedCustomListId == null,
                                    onClick = { selectedCustomListId = null },
                                    label = { Text("Tüm Raflar") },
                                    modifier = Modifier.testTag("custom_shelf_all"),
                                )
                            }
                            items(readingLists, key = { "cs_${it.id}" }) { list ->
                                val selected = selectedCustomListId == list.id
                                val accent = listAccentColor(list.color)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedCustomListId = if (selected) null else list.id
                                    },
                                    label = { Text("${list.name} (${list.bookCount})") },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(if (selected) MaterialTheme.colorScheme.onSecondaryContainer else accent),
                                        )
                                    },
                                    modifier = Modifier.testTag("custom_shelf_${list.id}"),
                                )
                            }
                            if (onCreateReadingList != null) {
                                item(key = "custom_shelf_new") {
                                    FilterChip(
                                        selected = false,
                                        onClick = { showCreateShelfDialog = true },
                                        label = { Text("+ Yeni Raf") },
                                        modifier = Modifier.testTag("library_new_custom_shelf_chip"),
                                    )
                                }
                            }
                        }
                    }
                }

                // Mood Tag filter strip (Ruh Haline Göre Filtrele)
                if (allBooks.isNotEmpty()) {
                    item(key = "mood_filter_strip") {
                        LazyRow(
                            modifier = Modifier.testTag("mood_filter_strip"),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(BookMoodTag.entries, key = { "mood_${it.key}" }) { mood ->
                                val selected = selectedMoodKey == mood.key
                                val count = allBooks.count { mood.key in it.moodTags }
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedMoodKey = if (selected) null else mood.key
                                    },
                                    label = {
                                        Text(
                                            if (count > 0) "${mood.labelTr} ($count)" else mood.labelTr,
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    ),
                                    modifier = Modifier.testTag("mood_filter_${mood.key}"),
                                )
                            }
                        }
                    }
                }

                if (allBooks.size >= 4) {
                    item(key = "search") {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            placeholder = { Text("Kitaplığınızda ara...") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (filterQuery.isNotEmpty()) {
                                    IconButton(onClick = { filterQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 10.dp),
                        )
                    }
                }

                if (filteredBooks.isEmpty()) {
                    item(key = "empty") {
                        EmptyShelfState(
                            title = if (allBooks.isEmpty()) "Kitaplığınız henüz boş" else "Bu rafta kitap yok",
                            subtitle = if (allBooks.isEmpty()) {
                                "Keşfet sekmesinden internet üzerindeki milyonlarca kitabı arayıp raflarınıza ekleyebilirsiniz."
                            } else {
                                "Farklı bir raf filtresi seçin veya yeni kitaplar keşfedin."
                            },
                            actionLabel = "Kitap Keşfet",
                            onAction = onGoExplore,
                        )
                    }
                } else if (isBookshelfView) {
                    item(key = "bookshelf_style_picker") {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(BookshelfStyle.entries, key = { it.key }) { style ->
                                FilterChip(
                                    selected = bookshelfStyle == style,
                                    onClick = { onChangeBookshelfStyle(style) },
                                    label = { Text(style.labelTr) },
                                    modifier = Modifier.testTag("bookshelf_style_${style.key}"),
                                )
                            }
                        }
                    }
                    val shelfRows = filteredBooks.chunked(3)
                    items(shelfRows.indices.toList(), key = { idx -> "shelf_row_$idx" }) { idx ->
                        VisualBookshelfRow(
                            rowBooks = shelfRows[idx],
                            onBookClick = onBookClick,
                            bookshelfStyle = bookshelfStyle,
                        )
                    }
                } else {
                    itemsIndexed(filteredBooks, key = { _, it -> it.bookId.ifBlank { it.id } }) { index, userBook ->
                        EditorialCardEntrance(index = index) {
                            ShelfBookCard(
                                userBook = userBook,
                                onClick = { onBookClick(userBook.toCatalogBook()) },
                                onToggleFavorite = { onToggleFavorite(userBook.toCatalogBook()) },
                                onQuickAddPages = onQuickAddPages?.let { cb -> { delta -> cb(userBook, delta) } },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBookWheelDialog) {
        BookPickerWheelDialog(
            books = allShelfBooks,
            onDismiss = { showBookWheelDialog = false },
            onOpenBook = onBookClick,
            onStartReading = onStartReadingBook,
        )
    }

    if (showCreateShelfDialog && onCreateReadingList != null) {
        ReadingListEditorDialog(
            title = "Yeni Özel Koleksiyon Rafı",
            initialName = "",
            initialDescription = "",
            initialColor = ListColorKey.TERRACOTTA,
            confirmLabel = "Oluştur",
            onDismiss = { showCreateShelfDialog = false },
            onConfirm = { name, desc, color ->
                onCreateReadingList(name, desc, color)
                showCreateShelfDialog = false
            },
        )
    }
}

@Composable
private fun QuickShortcutPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun ShelfStatTile(
    count: Int,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    onAccent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = accent,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "$count",
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.headlineMedium,
                color = onAccent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = onAccent.copy(alpha = 0.85f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ShelfBookCard(
    userBook: UserBook,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
    onQuickAddPages: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val cardInteraction = remember { MutableInteractionSource() }
    val favScale by animateFloatAsState(
        targetValue = if (userBook.favorite) 1.16f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "shelf_fav_scale",
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .editorialPressScale(cardInteraction)
            .clip(RoundedCornerShape(14.dp))
            .clickable(interactionSource = cardInteraction, indication = androidx.compose.material3.ripple(), onClick = onClick)
            .testTag("shelf_book_${userBook.bookId}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCoverImage(
                coverUrl = userBook.coverUrl,
                localCoverPath = userBook.customLocalCoverPath,
                title = userBook.title,
                modifier = Modifier
                    .width(64.dp)
                    .height(96.dp),
                cornerRadius = 10.dp,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = userBook.title,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = userBook.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusBadge(status = userBook.readingStatus)
                    if (userBook.effectiveHalfSteps > 0) {
                        HalfStarBadgePill(formattedRating = userBook.formattedRating)
                    }
                    if (userBook.rereadCount > 0L) {
                        Text(
                            text = "${userBook.rereadCount + 1}. okuma",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                if (!userBook.seriesName.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    val ord = userBook.seriesOrder?.takeIf { it > 0L }?.let { " #$it" }.orEmpty()
                    Text(
                        text = "Seri: ${userBook.seriesName}$ord",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (userBook.readingStatus == ReadingStatus.READING && (userBook.pageCount ?: 0L) > 0L) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AnimatedEditorialProgressBar(
                            progress = userBook.progressFraction,
                            height = 6.dp,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${userBook.currentPage}/${userBook.pageCount}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.testTag("favorite_toggle_${userBook.bookId}"),
            ) {
                Icon(
                    imageVector = if (userBook.favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = if (userBook.favorite) "Favorilerden çıkar" else "Favorilere ekle",
                    tint = if (userBook.favorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer {
                        scaleX = favScale
                        scaleY = favScale
                    },
                )
            }
        }
        if (userBook.readingStatus == ReadingStatus.READING && onQuickAddPages != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(5, 10, 25).forEach { delta ->
                    FilledTonalButton(
                        onClick = { onQuickAddPages(delta) },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("quick_add_${delta}_${userBook.bookId}"),
                    ) {
                        Text("+$delta syf", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
        }
    }
}
