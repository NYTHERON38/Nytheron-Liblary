package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.material3.FilterChip
import com.example.data.model.CatalogBook
import com.example.data.model.ReadingStatus
import com.example.data.model.SearchFilters
import com.example.data.model.SearchLanguageFilter
import com.example.data.model.UserBook
import com.example.data.remote.CatalogRepository
import com.example.ui.components.BookCoverImage
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.LoraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthorDetailScreen(
    authorName: String,
    userBooks: List<UserBook>,
    onBack: () -> Unit,
    onBookClick: (CatalogBook) -> Unit,
    onQuickBookmark: (CatalogBook) -> Unit,
    modifier: Modifier = Modifier,
    catalogRepository: CatalogRepository = remember { CatalogRepository() },
) {
    BackHandler(onBack = onBack)

    var onlineBooks by remember(authorName) { mutableStateOf<List<CatalogBook>>(emptyList()) }
    var isLoading by remember(authorName) { mutableStateOf(true) }
    var errorMessage by remember(authorName) { mutableStateOf<String?>(null) }
    var reloadNonce by remember(authorName) { mutableIntStateOf(0) }
    var includeGlobal by remember(authorName) { mutableStateOf(false) }

    val cleanAuthor = remember(authorName) { authorName.trim() }
    val userBooksMap = remember(userBooks) { userBooks.associateBy { it.bookId.ifBlank { it.id } } }
    val shelfByAuthor = remember(userBooks, cleanAuthor) {
        val needle = cleanAuthor.lowercase()
        userBooks.filter { book ->
            book.author.lowercase().contains(needle) || needle.contains(book.author.lowercase())
        }
    }
    val readByAuthorCount = remember(shelfByAuthor) {
        shelfByAuthor.count { it.readingStatus == ReadingStatus.READ }
    }

    LaunchedEffect(cleanAuthor, reloadNonce, includeGlobal) {
        if (cleanAuthor.isBlank()) {
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        errorMessage = null
        val filters = SearchFilters(
            language = if (includeGlobal) SearchLanguageFilter.ALL else SearchLanguageFilter.TURKISH,
        )
        catalogRepository.searchBooks(query = cleanAuthor, page = 1, filters = filters)
            .onSuccess { result ->
                onlineBooks = result.books
                isLoading = false
            }
            .onFailure {
                errorMessage = "Yazarın kitapları internetten yüklenemedi. Bağlantınızı kontrol edip tekrar deneyin."
                isLoading = false
            }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Yazar Sayfası",
                        fontFamily = LoraFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("author_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri",
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { reloadNonce++ },
                        modifier = Modifier.testTag("author_refresh_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Yenile",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            item(key = "author_hero") {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cleanAuthor.ifBlank { "Bilinmeyen Yazar" },
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = buildString {
                                    append("Kitaplığınızda ${shelfByAuthor.size} kitap")
                                    if (readByAuthorCount > 0) append(" • $readByAuthorCount okundu")
                                    if (!isLoading && onlineBooks.isNotEmpty()) {
                                        append(" • İnternette ${onlineBooks.size} Türkçe eser")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            if (shelfByAuthor.isNotEmpty()) {
                item(key = "shelf_section_header") {
                    Text(
                        text = "Kitaplığınızdaki Eserleri",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier
                            .padding(horizontal = 20.dp)
                            .padding(top = 14.dp, bottom = 8.dp),
                    )
                }
                items(shelfByAuthor, key = { "shelf_${it.bookId.ifBlank { it.id }}" }) { userBook ->
                    AuthorBookRow(
                        book = userBook.toCatalogBook(),
                        userBook = userBook,
                        onClick = { onBookClick(userBook.toCatalogBook()) },
                        onQuickBookmark = { onBookClick(userBook.toCatalogBook()) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                    )
                }
            }

            item(key = "online_section_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 18.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (includeGlobal) "Tüm Katalog Eserleri" else "İnternetteki Eserleri",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = includeGlobal,
                        onClick = { includeGlobal = !includeGlobal },
                        label = { Text(if (includeGlobal) "Tüm Dünya" else "Türkçe") },
                        modifier = Modifier.testTag("author_scope_toggle"),
                    )
                }
            }

            when {
                isLoading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                errorMessage != null -> {
                    item(key = "error") {
                        ErrorRetryBanner(
                            message = errorMessage ?: "Bağlantı hatası",
                            onRetry = { reloadNonce++ },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        )
                    }
                }

                onlineBooks.isEmpty() -> {
                    item(key = "empty_online") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp),
                        ) {
                            Text(
                                text = "Bu yazar için çevrim içi Türkçe katalogda başka eser bulunamadı.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                    }
                }

                else -> {
                    items(onlineBooks, key = { "online_${it.bookId}" }) { book ->
                        AuthorBookRow(
                            book = book,
                            userBook = userBooksMap[book.bookId],
                            onClick = { onBookClick(book) },
                            onQuickBookmark = { onQuickBookmark(book) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthorBookRow(
    book: CatalogBook,
    userBook: UserBook?,
    onClick: () -> Unit,
    onQuickBookmark: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("author_book_${book.bookId}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCoverImage(
                coverUrl = book.coverUrl,
                title = book.title,
                modifier = Modifier
                    .width(56.dp)
                    .height(84.dp),
                cornerRadius = 8.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = book.title,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val meta = buildList {
                    book.publishYear?.takeIf { it > 0 }?.let { add(it.toString()) }
                    book.pageCount?.takeIf { it > 0 }?.let { add("$it sayfa") }
                }.joinToString(" • ")
                if (meta.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (userBook != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    StatusBadge(status = userBook.readingStatus)
                }
            }
            IconButton(
                onClick = onQuickBookmark,
                modifier = Modifier.testTag("author_bookmark_${book.bookId}"),
            ) {
                Icon(
                    imageVector = if (userBook != null) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (userBook != null) "Kitaplığınızda" else "Kitaplığa ekle",
                    tint = if (userBook != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
