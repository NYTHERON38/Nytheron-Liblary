package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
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
import com.example.data.model.CatalogBook
import com.example.data.model.ReadingStatus
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.ui.components.BookCoverImage
import com.example.ui.components.EmptyShelfState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.components.StatusBadge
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
    modifier: Modifier = Modifier,
) {
    var selectedFilter by remember { mutableStateOf(ShelfFilter.ALL) }
    var filterQuery by remember { mutableStateOf("") }
    val allShelfBooks = (booksState as? UiState.Success)?.data.orEmpty()
    val filteredBooks by remember(allShelfBooks, selectedFilter, filterQuery) {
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
                val matchesQuery = q.isEmpty() ||
                    book.title.lowercase().contains(q) ||
                    book.author.lowercase().contains(q)
                matchesFilter && matchesQuery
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
                    }
                }

                // Filter chips
                item(key = "filters") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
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
                } else {
                    items(filteredBooks, key = { it.bookId.ifBlank { it.id } }) { userBook ->
                        ShelfBookCard(
                            userBook = userBook,
                            onClick = { onBookClick(userBook.toCatalogBook()) },
                            onToggleFavorite = { onToggleFavorite(userBook.toCatalogBook()) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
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
        shadowElevation = 1.dp,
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
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("shelf_book_${userBook.bookId}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCoverImage(
                coverUrl = userBook.coverUrl,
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
                    if (userBook.rating > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = StarGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${userBook.rating}/5",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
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
                        LinearProgressIndicator(
                            progress = { userBook.progressFraction },
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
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
                )
            }
        }
    }
}
