package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.rounded.BookmarkAdded
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.NytheronBrandCoral
import com.example.ui.theme.NytheronBrandCyan
import com.example.ui.theme.NytheronBrandGradientColors
import com.example.data.model.CatalogBook
import com.example.data.model.DefaultExploreCategories
import com.example.data.model.ExploreCategory
import com.example.data.model.ReadingStatus
import com.example.data.model.UserBook
import com.example.ui.components.BookCoverImage
import com.example.ui.components.EmptyShelfState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold
import com.example.ui.viewmodel.ExploreUiState

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.data.model.SearchFilters
import com.example.data.model.SearchSortOption
import com.example.data.model.SearchYearFilter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExploreScreen(
    uiState: ExploreUiState,
    userBooksMap: Map<String, UserBook>,
    onQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onSelectCategory: (ExploreCategory) -> Unit,
    onUpdateFilters: (SearchFilters) -> Unit,
    onResetFilters: () -> Unit,
    onOpenScanner: () -> Unit,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onBookClick: (CatalogBook) -> Unit,
    onQuickBookmark: (CatalogBook) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var showFilterSheet by remember { mutableStateOf(false) }

    PullToRefreshBox(
        isRefreshing = uiState.isLoading && uiState.books.isNotEmpty(),
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            // Modern brand header matching the N-book logo
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            if (size.width <= 0f || size.height <= 0f) return@drawBehind
                            val cyanRadius = (size.width * 0.65f).coerceAtLeast(1f)
                            val coralRadius = (size.width * 0.55f).coerceAtLeast(1f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(NytheronBrandCyan.copy(alpha = 0.14f), Color.Transparent),
                                    center = Offset(size.width * 0.08f, size.height * 0.15f),
                                    radius = cyanRadius,
                                ),
                                radius = cyanRadius,
                                center = Offset(size.width * 0.08f, size.height * 0.15f),
                            )
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(NytheronBrandCoral.copy(alpha = 0.12f), Color.Transparent),
                                    center = Offset(size.width * 0.92f, size.height * 0.18f),
                                    radius = coralRadius,
                                ),
                                radius = coralRadius,
                                center = Offset(size.width * 0.92f, size.height * 0.18f),
                            )
                        }
                        .padding(horizontal = 20.dp)
                        .padding(top = 18.dp, bottom = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFEFEFE),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier.size(38.dp),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_nytheron_mark),
                                    contentDescription = "Nytheron Library",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(4.dp),
                                )
                            }
                            Column {
                                Text(
                                    text = "Keşfet",
                                    style = MaterialTheme.typography.headlineLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                )
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(Brush.horizontalGradient(NytheronBrandGradientColors)),
                                )
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Türkçe",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Dünya ve Türk yazarlarından yalnızca Türkçe baskılar",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Search Bar + prominent Scanner & Filter buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onQueryChange,
                            placeholder = {
                                Text(
                                    "Kitap, yazar veya ISBN...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Ara",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = onClearSearch,
                                        modifier = Modifier.testTag("clear_search_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Aramayı temizle",
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    keyboard?.hide()
                                    onSubmitSearch()
                                }
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("explore_search_input"),
                        )

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                            modifier = Modifier.size(52.dp),
                        ) {
                            IconButton(
                                onClick = onOpenScanner,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("open_barcode_scanner_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.QrCodeScanner,
                                    contentDescription = "Barkod ile kitap ara",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (uiState.searchFilters.activeCount > 0) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(
                                1.dp,
                                if (uiState.searchFilters.activeCount > 0) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                            modifier = Modifier.size(52.dp),
                        ) {
                            IconButton(
                                onClick = { showFilterSheet = true },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("open_search_filters_button"),
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (uiState.searchFilters.activeCount > 0) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.tertiary,
                                                contentColor = MaterialTheme.colorScheme.onTertiary,
                                            ) {
                                                Text("${uiState.searchFilters.activeCount}")
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = "Arama filtreleri",
                                        tint = if (uiState.searchFilters.activeCount > 0) {
                                            MaterialTheme.colorScheme.onPrimary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Category chips
            item(key = "categories") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(DefaultExploreCategories, key = { it.id }) { category ->
                        val selected = !uiState.isSearchMode && uiState.selectedCategory.id == category.id
                        FilterChip(
                            selected = selected,
                            onClick = {
                                keyboard?.hide()
                                onSelectCategory(category)
                            },
                            label = {
                                Text(
                                    text = category.labelTr,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.testTag("category_chip_${category.id}"),
                        )
                    }
                }
            }

            // World authors (Turkish editions only) spotlight when browsing featured
            if (!uiState.isSearchMode && uiState.selectedCategory.id == "featured" && uiState.worldSpotlight.isNotEmpty()) {
                item(key = "world_spotlight_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 18.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Dünya Yazarlarından Türkçe",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                item(key = "world_spotlight_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(uiState.worldSpotlight, key = { "world_${it.bookId}" }) { book ->
                            SpotlightBookCard(
                                book = book,
                                shelfBook = userBooksMap[book.bookId],
                                onClick = { onBookClick(book) },
                            )
                        }
                    }
                }
            }

            // Turkish Literature horizontal spotlight when browsing featured
            if (!uiState.isSearchMode && uiState.selectedCategory.id == "featured" && uiState.turkishSpotlight.isNotEmpty()) {
                item(key = "spotlight_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 18.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Türk Edebiyatından Seçmeler",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                item(key = "spotlight_row") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(uiState.turkishSpotlight, key = { "spot_${it.bookId}" }) { book ->
                            SpotlightBookCard(
                                book = book,
                                shelfBook = userBooksMap[book.bookId],
                                onClick = { onBookClick(book) },
                            )
                        }
                    }
                }
            }

            // Section Title for main list
            item(key = "results_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 22.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (uiState.isSearchMode) "Arama Sonuçları" else uiState.selectedCategory.labelTr,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (uiState.totalFound > 0 && !uiState.isLoading) {
                        Text(
                            text = "${uiState.totalFound} eser",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Loading state
            if (uiState.isLoading && uiState.books.isEmpty()) {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Kitaplar getiriliyor...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (uiState.errorMessage != null && uiState.books.isEmpty()) {
                item(key = "error") {
                    ErrorRetryBanner(
                        message = uiState.errorMessage,
                        onRetry = onRefresh,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                }
            } else if (uiState.books.isEmpty()) {
                item(key = "empty") {
                    EmptyShelfState(
                        title = "Sonuç bulunamadı",
                        subtitle = "Farklı bir yazar veya kitap adı (ör. Jack London, J.K. Rowling, Sabahattin Ali) ile tekrar deneyin.",
                        actionLabel = if (uiState.isSearchMode) "Aramayı Temizle" else null,
                        onAction = if (uiState.isSearchMode) onClearSearch else null,
                    )
                }
            } else {
                items(uiState.books, key = { it.bookId }) { book ->
                    ExploreBookRowCard(
                        book = book,
                        shelfBook = userBooksMap[book.bookId],
                        onClick = { onBookClick(book) },
                        onQuickBookmark = { onQuickBookmark(book) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                    )
                }

                if (uiState.hasMore) {
                    item(key = "load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 16.dp, horizontal = 20.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (uiState.isLoadingMore) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(28.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            } else {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("load_more_books_button"),
                                ) {
                                    Text("Daha Fazla Kitap Göster")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        var draftYear by remember(uiState.searchFilters) { mutableStateOf(uiState.searchFilters.yearRange) }
        var draftSort by remember(uiState.searchFilters) { mutableStateOf(uiState.searchFilters.sort) }

        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Arama Filtreleri",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    TextButton(
                        onClick = {
                            onResetFilters()
                            showFilterSheet = false
                        },
                        modifier = Modifier.testTag("reset_filters_button"),
                    ) {
                        Text("Sıfırla")
                    }
                }

                Text(
                    text = "Katalog yalnızca Türkçe eserleri ve Türkçe baskıları gösterir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Yayın Yılı", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SearchYearFilter.entries.forEach { option ->
                            FilterChip(
                                selected = draftYear == option,
                                onClick = { draftYear = option },
                                label = { Text(option.labelTr) },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sıralama", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SearchSortOption.entries.forEach { option ->
                            FilterChip(
                                selected = draftSort == option,
                                onClick = { draftSort = option },
                                label = { Text(option.labelTr) },
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onUpdateFilters(
                            SearchFilters(
                                yearRange = draftYear,
                                sort = draftSort,
                            )
                        )
                        showFilterSheet = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("apply_filters_button"),
                ) {
                    Text("Filtreleri Uygula")
                }
            }
        }
    }
}

@Composable
private fun SpotlightBookCard(
    book: CatalogBook,
    shelfBook: UserBook?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(124.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("spotlight_book_${book.bookId}"),
    ) {
        Box {
            BookCoverImage(
                coverUrl = book.thumbnailUrl ?: book.coverUrl,
                title = book.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(2f / 3f),
                cornerRadius = 12.dp,
                elevation = 4.dp,
            )
            if (shelfBook != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdded,
                            contentDescription = "Kitaplıkta",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = book.title,
            fontFamily = LoraFontFamily,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = book.author,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ExploreBookRowCard(
    book: CatalogBook,
    shelfBook: UserBook?,
    onClick: () -> Unit,
    onQuickBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("explore_book_card_${book.bookId}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCoverImage(
                coverUrl = book.thumbnailUrl ?: book.coverUrl,
                title = book.title,
                modifier = Modifier
                    .width(68.dp)
                    .height(102.dp),
                cornerRadius = 10.dp,
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (book.averageRating != null && book.averageRating > 0.0) {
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
                                text = String.format(java.util.Locale.US, "%.1f", book.averageRating),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    if (book.publishYear != null) {
                        Text(
                            text = "${book.publishYear}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (book.pageCount != null && book.pageCount > 0) {
                        Text(
                            text = "${book.pageCount} sf",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!book.sourceLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Text(
                                text = book.sourceLabel.substringBefore(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (shelfBook != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    StatusBadge(status = shelfBook.readingStatus)
                }
            }
            IconButton(
                onClick = onQuickBookmark,
                modifier = Modifier.testTag("quick_bookmark_${book.bookId}"),
            ) {
                Icon(
                    imageVector = if (shelfBook != null) Icons.Rounded.BookmarkAdded else Icons.Outlined.BookmarkAdd,
                    contentDescription = if (shelfBook != null) "Kitaplıkta kayıtlı" else "Okumak istediklerime ekle",
                    tint = if (shelfBook != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
