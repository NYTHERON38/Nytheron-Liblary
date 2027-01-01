package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AdminUserDetailData
import com.example.data.model.BookQuote
import com.example.data.model.CatalogBook
import com.example.data.model.ReadingList
import com.example.data.model.ReadingStatus
import com.example.data.model.UserBook
import com.example.data.model.UserProfile
import com.example.data.model.WishlistItem
import com.example.ui.components.BookCoverImage
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold
import com.example.ui.viewmodel.AdminUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminDetailTab(val labelTr: String) {
    ALL_BOOKS("Tüm Kitaplar"),
    WANT_TO_READ("İstedikleri"),
    READING("Okudukları (Devam)"),
    READ("Bitirdikleri"),
    FAVORITES("Favoriler"),
    WISHLIST("Alınacaklar"),
    LISTS("Listeler"),
    QUOTES("Alıntılar"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
    uiState: AdminUiState,
    onBack: () -> Unit,
    onRefreshUsers: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectUser: (UserProfile) -> Unit,
    onClearSelectedUser: () -> Unit,
    onRefreshSelectedUser: () -> Unit,
    onOpenBook: (CatalogBook) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedProfile = uiState.selectedUserProfile

    BackHandler {
        if (selectedProfile != null) {
            onClearSelectedUser()
        } else {
            onBack()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("admin_panel_screen"),
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = selectedProfile?.displayName?.ifBlank { "Kullanıcı" } ?: "Yönetici Paneli",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (selectedProfile != null) {
                            selectedProfile.email?.takeIf { it.isNotBlank() } ?: "Okur Detayı"
                        } else {
                            "${uiState.users.size} kayıtlı kullanıcı"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = {
                        if (selectedProfile != null) onClearSelectedUser() else onBack()
                    },
                    modifier = Modifier.testTag("admin_back_button"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Geri",
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        if (selectedProfile != null) onRefreshSelectedUser() else onRefreshUsers()
                    },
                    modifier = Modifier.testTag("admin_refresh_button"),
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

        if (selectedProfile != null) {
            AdminUserDetailContent(
                profile = selectedProfile,
                detail = uiState.selectedUserDetail,
                isLoading = uiState.isLoadingDetail,
                error = uiState.detailError,
                onRetry = onRefreshSelectedUser,
                onOpenBook = onOpenBook,
            )
        } else {
            AdminUserListContent(
                uiState = uiState,
                onSearchQueryChange = onSearchQueryChange,
                onSelectUser = onSelectUser,
                onRetry = onRefreshUsers,
            )
        }
    }
}

@Composable
private fun AdminUserListContent(
    uiState: AdminUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectUser: (UserProfile) -> Unit,
    onRetry: () -> Unit,
) {
    val filteredUsers = remember(uiState.users, uiState.searchQuery) {
        val q = uiState.searchQuery.trim().lowercase(Locale.forLanguageTag("tr-TR"))
        if (q.isEmpty()) {
            uiState.users
        } else {
            uiState.users.filter { user ->
                user.displayName.lowercase(Locale.forLanguageTag("tr-TR")).contains(q) ||
                    user.email.orEmpty().lowercase(Locale.ROOT).contains(q)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Admin overview banner
        item(key = "admin_banner") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AdminPanelSettings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Uygulama Yöneticisi",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Arkadaşlarınızın eklediği, istediği ve kaydettiği kitapları buradan salt okunur olarak inceleyebilirsiniz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                }
            }
        }

        // Search filter
        item(key = "admin_search") {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("İsim veya e-posta ile kullanıcı ara…") },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Clear, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_user_search_input"),
            )
        }

        when {
            uiState.isLoadingUsers && uiState.users.isEmpty() -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator()
                            Text(
                                text = "Kullanıcılar yükleniyor…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            uiState.usersError != null && uiState.users.isEmpty() -> {
                item(key = "error") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = uiState.usersError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            OutlinedButton(onClick = onRetry) {
                                Text("Tekrar Dene")
                            }
                        }
                    }
                }
            }

            filteredUsers.isEmpty() -> {
                item(key = "empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (uiState.searchQuery.isNotBlank()) {
                                "Aramanızla eşleşen kullanıcı bulunamadı."
                            } else {
                                "Henüz kayıtlı kullanıcı bulunmuyor."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
            }

            else -> {
                items(
                    items = filteredUsers,
                    key = { it.userId.ifBlank { it.id } },
                ) { user ->
                    AdminUserRowCard(
                        profile = user,
                        onClick = { onSelectUser(user) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminUserRowCard(
    profile: UserProfile,
    onClick: () -> Unit,
) {
    val uid = profile.userId.ifBlank { profile.id }
    val name = profile.displayName.ifBlank { "Okur" }
    val lastActive = formatAdminTimestamp(profile.lastActiveAt?.toDate() ?: profile.updatedAt?.toDate())

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("admin_user_card_$uid"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!profile.photoUrl.isNullOrBlank()) {
                AsyncImage(
                    model = profile.photoUrl,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape),
                )
            } else {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = name.take(1).uppercase(),
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!profile.email.isNullOrBlank()) {
                    Text(
                        text = profile.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("Hedef: ${profile.readingGoal} kitap/yıl")
                        if (lastActive.isNotBlank()) append(" • Son aktivite: $lastActive")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "İncele",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AdminUserDetailContent(
    profile: UserProfile,
    detail: AdminUserDetailData?,
    isLoading: Boolean,
    error: String?,
    onRetry: () -> Unit,
    onOpenBook: (CatalogBook) -> Unit,
) {
    var selectedTab by remember(profile.userId) { mutableStateOf(AdminDetailTab.ALL_BOOKS) }

    when {
        isLoading && detail == null -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Kullanıcı kitaplığı yükleniyor…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        error != null && detail == null -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        OutlinedButton(onClick = onRetry) {
                            Text("Tekrar Dene")
                        }
                    }
                }
            }
        }

        detail != null -> {
            val allBooks = detail.books
            val wantBooks = remember(allBooks) { allBooks.filter { it.readingStatus == ReadingStatus.WANT_TO_READ } }
            val readingBooks = remember(allBooks) { allBooks.filter { it.readingStatus == ReadingStatus.READING } }
            val readBooks = remember(allBooks) { allBooks.filter { it.readingStatus == ReadingStatus.READ } }
            val favoriteBooks = remember(allBooks) { allBooks.filter { it.favorite } }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Profile metadata summary
                item(key = "user_meta") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(top = 8.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = profile.displayName.ifBlank { "Okur" },
                                        fontFamily = LoraFontFamily,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    val joined = formatAdminTimestamp(profile.createdAt?.toDate())
                                    val active = formatAdminTimestamp(profile.lastActiveAt?.toDate() ?: profile.updatedAt?.toDate())
                                    Text(
                                        text = buildString {
                                            if (!profile.email.isNullOrBlank()) append("${profile.email}\n")
                                            append("Yıllık hedef: ${profile.readingGoal} kitap • Günlük: ${profile.dailyPageGoal} s / ${profile.dailyMinuteGoal} dk")
                                            if (joined.isNotBlank()) append("\nKayıt: $joined")
                                            if (active.isNotBlank()) append(" • Son görülme: $active")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                AdminMiniMetric(
                                    value = "${allBooks.size}",
                                    label = "Kayıtlı",
                                    modifier = Modifier.weight(1f),
                                )
                                AdminMiniMetric(
                                    value = "${readBooks.size}",
                                    label = "Okudu",
                                    modifier = Modifier.weight(1f),
                                )
                                AdminMiniMetric(
                                    value = "${wantBooks.size}",
                                    label = "İstiyor",
                                    modifier = Modifier.weight(1f),
                                )
                                AdminMiniMetric(
                                    value = "${detail.wishlist.size}",
                                    label = "Alınacak",
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // Category tabs
                item(key = "detail_tabs") {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(AdminDetailTab.entries) { tab ->
                            val count = when (tab) {
                                AdminDetailTab.ALL_BOOKS -> allBooks.size
                                AdminDetailTab.WANT_TO_READ -> wantBooks.size
                                AdminDetailTab.READING -> readingBooks.size
                                AdminDetailTab.READ -> readBooks.size
                                AdminDetailTab.FAVORITES -> favoriteBooks.size
                                AdminDetailTab.WISHLIST -> detail.wishlist.size
                                AdminDetailTab.LISTS -> detail.readingLists.size
                                AdminDetailTab.QUOTES -> detail.quotes.size
                            }
                            FilterChip(
                                selected = selectedTab == tab,
                                onClick = { selectedTab = tab },
                                label = { Text("${tab.labelTr} ($count)") },
                                modifier = Modifier.testTag("admin_tab_${tab.name.lowercase(Locale.ROOT)}"),
                            )
                        }
                    }
                }

                // Tab contents
                when (selectedTab) {
                    AdminDetailTab.ALL_BOOKS,
                    AdminDetailTab.WANT_TO_READ,
                    AdminDetailTab.READING,
                    AdminDetailTab.READ,
                    AdminDetailTab.FAVORITES -> {
                        val listToShow = when (selectedTab) {
                            AdminDetailTab.ALL_BOOKS -> allBooks
                            AdminDetailTab.WANT_TO_READ -> wantBooks
                            AdminDetailTab.READING -> readingBooks
                            AdminDetailTab.READ -> readBooks
                            AdminDetailTab.FAVORITES -> favoriteBooks
                            else -> emptyList()
                        }
                        if (listToShow.isEmpty()) {
                            item(key = "empty_books") {
                                AdminEmptyBox("Bu bölümde henüz kayıtlı kitap yok.")
                            }
                        } else {
                            items(listToShow, key = { "b_${it.bookId}_${it.id}" }) { book ->
                                AdminUserBookCard(
                                    book = book,
                                    onClick = { onOpenBook(book.toCatalogBook()) },
                                )
                            }
                        }
                    }

                    AdminDetailTab.WISHLIST -> {
                        if (detail.wishlist.isEmpty()) {
                            item(key = "empty_wish") {
                                AdminEmptyBox("Kullanıcının alınacaklar listesi boş.")
                            }
                        } else {
                            items(detail.wishlist, key = { "w_${it.id}" }) { item ->
                                AdminWishlistCard(item = item)
                            }
                        }
                    }

                    AdminDetailTab.LISTS -> {
                        if (detail.readingLists.isEmpty()) {
                            item(key = "empty_lists") {
                                AdminEmptyBox("Kullanıcının özel okuma listesi yok.")
                            }
                        } else {
                            val bookMap = allBooks.associateBy { it.bookId.ifBlank { it.id } }
                            items(detail.readingLists, key = { "l_${it.id}" }) { list ->
                                AdminReadingListCard(list = list, bookMap = bookMap)
                            }
                        }
                    }

                    AdminDetailTab.QUOTES -> {
                        if (detail.quotes.isEmpty()) {
                            item(key = "empty_quotes") {
                                AdminEmptyBox("Kullanıcının kaydettiği alıntı yok.")
                            }
                        } else {
                            items(detail.quotes, key = { "q_${it.id}" }) { quote ->
                                AdminQuoteCard(quote = quote)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminMiniMetric(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun AdminUserBookCard(
    book: UserBook,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BookCoverImage(
                coverUrl = book.coverUrl,
                title = book.title,
                cornerRadius = 8.dp,
                modifier = Modifier
                    .width(54.dp)
                    .height(80.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = book.title,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (book.favorite) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favori",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                Text(
                    text = book.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            text = book.readingStatus.labelTr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        )
                    }
                    if (book.rating > 0L) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = StarGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "${book.rating}/5",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val total = book.pageCount ?: 0L
                    if (total > 0L && book.currentPage > 0L) {
                        Text(
                            text = "${book.currentPage}/$total s.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (!book.notes.isNullOrBlank()) {
                    Text(
                        text = "Not: ${book.notes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminWishlistCard(item: WishlistItem) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.ShoppingBag,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = item.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = buildString {
                        append("Öncelik: ${item.priorityLevel.labelTr}")
                        if (item.priceTry != null && item.priceTry > 0L) append(" • ${item.priceTry} TL")
                        if (item.purchased) append(" • Alındı")
                        if (!item.storeNote.isNullOrBlank()) append("\n${item.storeNote}")
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun AdminReadingListCard(
    list: ReadingList,
    bookMap: Map<String, UserBook>,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Bookmarks,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = list.name,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${list.bookCount} kitap",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (!list.description.isNullOrBlank()) {
                Text(
                    text = list.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val titles = list.bookIds.mapNotNull { bookMap[it]?.title }.take(6)
            if (titles.isNotEmpty()) {
                Text(
                    text = titles.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun AdminQuoteCard(quote: BookQuote) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatQuote,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "${quote.bookTitle} — ${quote.bookAuthor}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = "“${quote.text}”",
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun AdminEmptyBox(message: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(18.dp),
        )
    }
}

private fun formatAdminTimestamp(date: Date?): String {
    if (date == null) return ""
    return runCatching {
        SimpleDateFormat("d MMM yyyy HH:mm", Locale.forLanguageTag("tr-TR")).format(date)
    }.getOrDefault("")
}
