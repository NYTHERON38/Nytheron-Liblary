package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.platform.LocalContext
import com.example.data.model.ClubProfile
import com.example.data.model.PageReadingNote
import com.example.data.model.QuoteThemeKey
import com.example.data.model.ReadingStatsSummary
import com.example.data.model.WishlistPriority
import com.example.data.model.estimateBookFinish
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Group
import com.example.data.model.BookCharacterEntry
import com.example.ui.components.BookCharactersNotebookCard
import com.example.ui.components.BookCoverRecoveryRow
import com.example.ui.components.BookMoodTagsCard
import com.example.ui.components.BookPriceQuickCard
import com.example.ui.components.BookQuickExtrasRow
import com.example.ui.components.BookSeriesCard
import com.example.ui.components.CoverPickerDialog
import com.example.ui.components.DatesAndRereadCard
import com.example.ui.components.PageReadingNotesCard
import com.example.ui.components.ReadingSpeedEstimateCard
import com.example.ui.components.RecommendBookDialog
import com.example.ui.components.SubRatingsCard
import com.example.ui.utils.BookCompletionCardUtil
import com.example.ui.utils.QuoteShareUtil
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.ui.graphics.graphicsLayer
import com.example.data.model.BookQuote
import com.example.data.model.BookReview
import com.example.data.model.CatalogBook
import com.example.data.model.ListColorKey
import com.example.data.model.ReadingList
import com.example.data.model.ReadingStatus
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.data.remote.WorkMetadata
import com.example.ui.components.AnimatedEditorialProgressBar
import com.example.ui.components.BookCoverImage
import com.example.ui.components.HalfStarRatingBar
import com.example.ui.components.InteractiveStarPicker
import com.example.ui.components.StarRatingRow
import com.example.ui.components.StatusSegmentedBar
import com.example.ui.components.VoiceDictationIconButton
import com.example.ui.components.listAccentColor
import com.example.ui.components.rememberVoiceDictationLauncher
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold
import com.example.util.BookJournalPdfExporter
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookDetailScreen(
    book: CatalogBook,
    userBook: UserBook?,
    currentUserId: String,
    readingLists: List<ReadingList>,
    reviewsState: UiState<List<BookReview>>,
    workMetadata: WorkMetadata?,
    onBack: () -> Unit,
    onFetchMetadata: () -> Unit,
    onObserveReviews: () -> Unit,
    onSelectStatus: (ReadingStatus) -> Unit,
    onSetRating: (Int) -> Unit,
    onToggleFavorite: () -> Unit,
    onUpdateProgress: (Int, Int?) -> Unit,
    onSaveNotes: (String) -> Unit,
    onRemoveFromShelf: () -> Unit,
    onToggleBookInList: (ReadingList) -> Unit,
    onCreateList: (String, String, ListColorKey) -> Unit,
    onSaveReview: (Int, String, Boolean) -> Unit,
    onDeleteReview: (String) -> Unit,
    onAddQuote: (String, Int?, QuoteThemeKey) -> Unit = { _, _, _ -> },
    onStartTimer: () -> Unit = {},
    allUserBooks: List<UserBook> = emptyList(),
    pageNotes: List<PageReadingNote> = emptyList(),
    readingStats: ReadingStatsSummary? = null,
    dailyPageGoal: Int = 25,
    onAuthorClick: (String) -> Unit = {},
    onOpenBook: (CatalogBook) -> Unit = {},
    onUpdateSubRatings: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onUpdateDatesAndReread: (String, String, Int) -> Unit = { _, _, _ -> },
    onUpdateSeries: (String, Int?) -> Unit = { _, _ -> },
    onAddPageNote: (String, Int?) -> Unit = { _, _ -> },
    onDeletePageNote: (String) -> Unit = {},
    onAddVocab: (word: String, meaning: String, example: String?, page: Int?) -> Unit = { _, _, _, _ -> },
    onAddToWishlist: (priority: WishlistPriority, priceTry: Int?, storeNote: String?) -> Unit = { _, _, _ -> },
    clubMembers: List<ClubProfile> = emptyList(),
    onChangeCover: (String) -> Unit = {},
    onRecommendBook: (toUserId: String, toUserName: String, message: String) -> Unit = { _, _, _ -> },
    onUpdateMoodTags: (List<String>) -> Unit = {},
    onStartBuddyRead: (partnerUid: String, partnerName: String) -> Unit = { _, _ -> },
    isRecoveringCover: Boolean = false,
    onAutoRecoverCover: (() -> Unit)? = null,
    onSaveCustomLocalCover: ((String) -> Unit)? = null,
    onUpdateBookPrice: ((Int) -> Unit)? = null,
    onSaveBookCharacters: ((List<BookCharacterEntry>) -> Unit)? = null,
    onOpenSendBlindPack: (() -> Unit)? = null,
    onSetHalfStarRating: (Int) -> Unit = { onSetRating((it + 1) / 2) },
    bookQuotes: List<BookQuote> = emptyList(),
    isAdmin: Boolean = false,
    onNotify: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    LaunchedEffect(book.bookId) {
        onFetchMetadata()
        onObserveReviews()
    }

    var showListSheet by remember { mutableStateOf(false) }
    var showCreateListDialog by remember { mutableStateOf(false) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showProgressDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var showQuoteDialog by remember { mutableStateOf(false) }
    var showRemoveDialog by remember { mutableStateOf(false) }
    var showVocabDialog by remember { mutableStateOf(false) }
    var showWishlistDialog by remember { mutableStateOf(false) }
    var showCoverPicker by remember { mutableStateOf(false) }
    var showRecommendDialog by remember { mutableStateOf(false) }
    var showBuddyReadDialog by remember { mutableStateOf(false) }
    val effectiveCoverUrl = userBook?.coverUrl?.takeIf { it.isNotBlank() } ?: book.coverUrl ?: book.thumbnailUrl

    val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val myReview = reviews.firstOrNull { it.userId == currentUserId }
    val communityAvg = if (reviews.isNotEmpty()) reviews.map { it.rating.toDouble() }.average() else book.averageRating ?: 0.0
    val displayDescription = workMetadata?.description ?: book.description
    val displaySubjects = (workMetadata?.subjects?.takeIf { it.isNotEmpty() } ?: book.subjects).take(6)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        // Editorial cover hero header
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                MaterialTheme.colorScheme.background,
                            )
                        )
                    ),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                        }
                        Row {
                            val favScale by animateFloatAsState(
                                targetValue = if (userBook?.favorite == true) 1.15f else 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                                label = "detail_fav_scale",
                            )
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.testTag("detail_favorite_button"),
                            ) {
                                Icon(
                                    imageVector = if (userBook?.favorite == true) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorilere ekle",
                                    tint = if (userBook?.favorite == true) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = favScale
                                        scaleY = favScale
                                    },
                                )
                            }
                            IconButton(
                                onClick = {
                                    val shareBody = buildString {
                                        append("${book.title} — ${book.author}")
                                        if (book.publishYear != null) append(" (${book.publishYear})")
                                        if ((userBook?.effectiveHalfSteps ?: 0) > 0) append("\nPuanım: ${userBook?.formattedRating}/5")
                                        if (myReview != null) append("\n“${myReview.comment.take(240)}”")
                                        append("\n\nNytheron Kitaplık")
                                    }
                                    QuoteShareUtil.shareText(context, book.title, shareBody)
                                },
                                modifier = Modifier.testTag("detail_share_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "Kitabı paylaş",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(
                                onClick = { showListSheet = true },
                                modifier = Modifier.testTag("detail_add_to_list_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlaylistAdd,
                                    contentDescription = "Okuma listesine ekle",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            if (userBook != null) {
                                IconButton(
                                    onClick = { showRemoveDialog = true },
                                    modifier = Modifier.testTag("detail_remove_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Kitaplıktan kaldır",
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                    }

                    // Cover + title centered
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BookCoverImage(
                            coverUrl = effectiveCoverUrl,
                            localCoverPath = userBook?.customLocalCoverPath,
                            title = book.title,
                            cornerRadius = 14.dp,
                            elevation = 8.dp,
                            modifier = Modifier
                                .width(156.dp)
                                .height(234.dp),
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = book.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onAuthorClick(book.author) }
                                .testTag("detail_author_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = book.author,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    textAlign = TextAlign.Center,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = "Yazar sayfasını aç",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))

                        // Metadata pills
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (communityAvg > 0.0) {
                                MetaPill {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = StarGold,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = String.format(Locale.US, "%.1f", communityAvg),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }
                            if (book.publishYear != null) {
                                MetaPill {
                                    Text(
                                        text = "${book.publishYear}",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                            val pages = userBook?.pageCount?.toInt()?.takeIf { it > 0 } ?: book.pageCount
                            if (pages != null && pages > 0) {
                                MetaPill {
                                    Text(
                                        text = "$pages sayfa",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                        if (!book.publisher.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            MetaPill {
                                Text(
                                    text = book.publisher,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Shelf status + Rating + Quick actions
        item(key = "shelf_controls") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Raf Durumu",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                StatusSegmentedBar(
                    currentStatus = userBook?.readingStatus,
                    onSelectStatus = onSelectStatus,
                )

                // Reading progress card when book is in Reading status
                if (userBook?.readingStatus == ReadingStatus.READING) {
                    val total = userBook.pageCount?.toInt() ?: book.pageCount ?: 0
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { showProgressDialog = true }
                            .testTag("progress_card"),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Okuma İlerlemesi",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (total > 0) "${userBook.currentPage} / $total sayfa" else "${userBook.currentPage}. sayfa",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (total > 0) {
                                Spacer(modifier = Modifier.height(8.dp))
                                AnimatedEditorialProgressBar(
                                    progress = userBook.progressFraction,
                                    height = 8.dp,
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Güncellemek için dokunun",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Personal half-star rating card (0.5 .. 5.0)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if ((userBook?.effectiveHalfSteps ?: 0) > 0) {
                                "Puanınız: ${userBook?.formattedRating} / 5"
                            } else {
                                "Bu kitaba puan verin (yarım yıldız destekli)"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        HalfStarRatingBar(
                            halfSteps = userBook?.effectiveHalfSteps ?: 0,
                            onSelectHalfSteps = onSetHalfStarRating,
                        )
                    }
                }

                // Quick Custom Collection Shelves assignment chips
                if (readingLists.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Özel Koleksiyon Raflarım",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyRow(
                            modifier = Modifier.testTag("detail_custom_shelves_strip"),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(readingLists, key = { "detail_shelf_${it.id}" }) { list ->
                                val inList = book.bookId in list.bookIds || (userBook?.bookId?.let { it in list.bookIds } == true)
                                val accent = listAccentColor(list.color)
                                FilterChip(
                                    selected = inList,
                                    onClick = { onToggleBookInList(list) },
                                    label = { Text(list.name) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(if (inList) MaterialTheme.colorScheme.onPrimary else accent),
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    modifier = Modifier.testTag("detail_shelf_chip_${list.id}"),
                                )
                            }
                        }
                    }
                }

                // List & Notes buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showListSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_lists_sheet_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.BookmarkAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Listeye Ekle")
                    }
                    OutlinedButton(
                        onClick = {
                            if (userBook == null) onSelectStatus(ReadingStatus.WANT_TO_READ)
                            showNotesDialog = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_notes_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.EditNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Notlarım")
                    }
                }

                // Quote & Reading Timer buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showQuoteDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("open_add_quote_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Alıntı Ekle")
                    }
                    Button(
                        onClick = onStartTimer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("start_reading_timer_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Okuma Başlat")
                    }
                }

                // Cover changer & Recommend to Friend buttons
                if (currentUserId.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showCoverPicker = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_change_cover_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kapağı Değiştir", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { showRecommendDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("detail_recommend_book_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Arkadaşa Öner", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Start Buddy Read with a friend button
                    OutlinedButton(
                        onClick = { showBuddyReadDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("detail_start_buddy_read_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Group,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Arkadaşla Ortak Okuma Başlat")
                    }

                    // Send Blind Book Pack (Kör Kitap Paketi)
                    if (onOpenSendBlindPack != null && clubMembers.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onOpenSendBlindPack,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("detail_send_blind_pack_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Kör Kitap Paketi Gönder")
                        }
                    }

                    // Missing Cover Recovery & Zero-Permission Photo Picker Custom Cover
                    if (userBook != null && onAutoRecoverCover != null && onSaveCustomLocalCover != null) {
                        BookCoverRecoveryRow(
                            isRecovering = isRecoveringCover,
                            onAutoRecoverCover = onAutoRecoverCover,
                            onCustomLocalCoverPicked = onSaveCustomLocalCover,
                        )
                    }
                }

                if (!userBook?.notes.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showNotesDialog = true },
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Kişisel Notunuz",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = userBook?.notes.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }

                // Completion card share + quick vocab & wishlist actions
                BookQuickExtrasRow(
                    showCompletionCardShare = userBook != null,
                    onShareCompletionCard = {
                        BookCompletionCardUtil.shareCompletionCard(
                            context = context,
                            book = book,
                            userBook = userBook,
                            reviewSnippet = myReview?.comment,
                        )
                    },
                    onAddWord = { showVocabDialog = true },
                    onAddToWishlist = { showWishlistDialog = true },
                )

                // Editorial A4 PDF Book Journal Export
                OutlinedButton(
                    onClick = {
                        BookJournalPdfExporter.exportSingleBookJournalPdf(
                            context = context,
                            book = book,
                            userBook = userBook,
                            quotes = bookQuotes,
                            pageNotes = pageNotes,
                        ).onSuccess { pdfFile ->
                            BookJournalPdfExporter.sharePdfFile(
                                context = context,
                                file = pdfFile,
                                subject = "${book.title} — PDF Kitap Günlüğü",
                            )
                        }.onFailure { err ->
                            onNotify(err.localizedMessage ?: "PDF oluşturulamadı.")
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("detail_export_pdf_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("PDF Kitap Günlüğü Oluştur")
                }

                // Reading speed & estimated finish date when reading a book with known pages
                val effectiveTotalPages = userBook?.pageCount?.toInt()?.takeIf { it > 0 } ?: book.pageCount ?: 0
                val finishEstimate = remember(userBook?.currentPage, effectiveTotalPages, readingStats, dailyPageGoal) {
                    if (userBook != null && userBook.readingStatus == ReadingStatus.READING && readingStats != null) {
                        estimateBookFinish(
                            currentPage = userBook.currentPage.toInt(),
                            totalPages = effectiveTotalPages,
                            stats = readingStats,
                            dailyPageGoal = dailyPageGoal,
                        )
                    } else null
                }
                if (finishEstimate != null) {
                    ReadingSpeedEstimateCard(estimate = finishEstimate)
                }

                // Detailed Sub-Ratings (Akıcılık, Kurgu, Anlatım)
                if (currentUserId.isNotBlank()) {
                    SubRatingsCard(
                        pacingRating = (userBook?.pacingRating ?: 0L).toInt(),
                        plotRating = (userBook?.plotRating ?: 0L).toInt(),
                        styleRating = (userBook?.styleRating ?: 0L).toInt(),
                        onSaveSubRatings = onUpdateSubRatings,
                    )
                }

                // Mood Tags for Reader DNA (when book is on shelf)
                if (userBook != null) {
                    BookMoodTagsCard(
                        selectedMoodKeys = userBook.moodTags,
                        onUpdateMoodTags = onUpdateMoodTags,
                    )
                }

                // Dates & Re-read counter + Series tracking (when book is on user's shelf)
                if (userBook != null) {
                    DatesAndRereadCard(
                        userBook = userBook,
                        onSaveDatesAndReread = onUpdateDatesAndReread,
                    )
                    val seriesKey = userBook.seriesName?.trim()?.lowercase().orEmpty()
                    val siblings = remember(allUserBooks, seriesKey, userBook.bookId) {
                        if (seriesKey.isBlank()) emptyList()
                        else allUserBooks
                            .filter {
                                it.bookId != userBook.bookId &&
                                    it.seriesName?.trim()?.lowercase() == seriesKey
                            }
                            .sortedBy { it.seriesOrder ?: 999L }
                    }
                    BookSeriesCard(
                        userBook = userBook,
                        seriesSiblings = siblings,
                        onEditSeries = onUpdateSeries,
                        onOpenSiblingBook = onOpenBook,
                    )
                }

                // Book Price & Character/Universe Notebook
                if (userBook != null && onUpdateBookPrice != null) {
                    BookPriceQuickCard(
                        currentPriceTry = userBook.priceTry,
                        pageCount = userBook.pageCount ?: book.pageCount?.toLong(),
                        onSavePrice = onUpdateBookPrice,
                    )
                }
                if (userBook != null && onSaveBookCharacters != null) {
                    BookCharactersNotebookCard(
                        encodedCharacters = userBook.characterNotes,
                        onSaveCharacters = onSaveBookCharacters,
                    )
                }

                // Page-based dated reading notes
                if (currentUserId.isNotBlank()) {
                    PageReadingNotesCard(
                        notes = pageNotes,
                        defaultPage = userBook?.currentPage?.toInt()?.takeIf { it > 0 },
                        onAddNote = onAddPageNote,
                        onDeleteNote = onDeletePageNote,
                    )
                }
            }
        }

        // About the book & subjects
        if (!displayDescription.isNullOrBlank() || displaySubjects.isNotEmpty()) {
            item(key = "about") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 24.dp),
                ) {
                    Text(
                        text = "Kitap Hakkında",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (!displayDescription.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        var expanded by remember { mutableStateOf(false) }
                        Text(
                            text = displayDescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (expanded) Int.MAX_VALUE else 5,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (displayDescription.length > 260) {
                            TextButton(
                                onClick = { expanded = !expanded },
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Text(if (expanded) "Daha az göster" else "Devamını oku")
                            }
                        }
                    }
                    if (displaySubjects.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            displaySubjects.forEach { subject ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                ) {
                                    Text(
                                        text = subject,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Community Reviews section
        item(key = "reviews_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 28.dp, bottom = 10.dp),
            ) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Okur Yorumları",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = if (reviews.isEmpty()) "Henüz yorum yok" else "${reviews.size} yorum",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { showReviewDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("write_review_button"),
                    ) {
                        Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (myReview != null) "Düzenle" else "Yorum Yaz")
                    }
                }
            }
        }

        when (reviewsState) {
            is UiState.Loading -> {
                item(key = "reviews_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp))
                    }
                }
            }
            is UiState.Error -> {
                item(key = "reviews_error") {
                    Text(
                        text = reviewsState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
            is UiState.Success -> {
                if (reviews.isEmpty()) {
                    item(key = "reviews_empty") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Bu kitap hakkında ilk yorumu siz yazın ve düşüncelerinizi diğer okurlarla paylaşın.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    items(reviews, key = { it.id.ifBlank { "${it.bookId}_${it.userId}" } }) { review ->
                        ReviewCard(
                            review = review,
                            isOwnReview = review.userId == currentUserId,
                            canDelete = review.userId == currentUserId || isAdmin,
                            onEdit = { showReviewDialog = true },
                            onDelete = { onDeleteReview(review.id) },
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }

    if (showVocabDialog) {
        AddVocabDialog(
            initialBookTitle = book.title,
            initialPage = userBook?.currentPage?.takeIf { it > 0L }?.toString().orEmpty(),
            onDismiss = { showVocabDialog = false },
            onConfirm = { word, meaning, example, _, page ->
                onAddVocab(word, meaning, example, page)
                showVocabDialog = false
            },
        )
    }

    if (showWishlistDialog) {
        AddWishlistDialog(
            initialTitle = book.title,
            initialAuthor = book.author,
            onDismiss = { showWishlistDialog = false },
            onConfirm = { _, _, priority, price, note ->
                onAddToWishlist(priority, price, note)
                showWishlistDialog = false
            },
        )
    }

    // Add to reading list bottom sheet
    if (showListSheet) {
        ModalBottomSheet(onDismissRequest = { showListSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Okuma Listesine Ekle",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    TextButton(
                        onClick = { showCreateListDialog = true },
                        modifier = Modifier.testTag("sheet_new_list_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Yeni Liste")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (readingLists.isEmpty()) {
                    Text(
                        text = "Henüz bir okuma listeniz yok. Yukarıdan yeni bir liste oluşturabilirsiniz.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp),
                    )
                } else {
                    readingLists.forEach { list ->
                        val isInList = book.bookId in list.bookIds
                        val accent = listAccentColor(list.color)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isInList) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onToggleBookInList(list) }
                                .testTag("toggle_list_${list.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(list.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${list.bookCount} kitap",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (isInList) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Listede",
                                        tint = accent,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateListDialog) {
        ReadingListEditorDialog(
            title = "Yeni Okuma Listesi",
            initialName = "",
            initialDescription = "",
            initialColor = ListColorKey.FOREST,
            confirmLabel = "Oluştur",
            onDismiss = { showCreateListDialog = false },
            onConfirm = { name, desc, color ->
                onCreateList(name, desc, color)
                showCreateListDialog = false
            },
        )
    }

    if (showReviewDialog) {
        ReviewEditorDialog(
            initialRating = myReview?.rating?.toInt() ?: (userBook?.rating?.toInt()?.takeIf { it > 0 } ?: 5),
            initialComment = myReview?.comment.orEmpty(),
            initialSpoiler = myReview?.spoiler ?: false,
            onDismiss = { showReviewDialog = false },
            onConfirm = { rating, comment, spoiler ->
                onSaveReview(rating, comment, spoiler)
                showReviewDialog = false
            },
        )
    }

    if (showProgressDialog && userBook != null) {
        ProgressEditorDialog(
            initialCurrentPage = userBook.currentPage.toInt(),
            initialTotalPages = userBook.pageCount?.toInt() ?: book.pageCount ?: 0,
            onDismiss = { showProgressDialog = false },
            onConfirm = { cur, tot ->
                onUpdateProgress(cur, tot.takeIf { it > 0 })
                showProgressDialog = false
            },
        )
    }

    if (showNotesDialog) {
        NotesEditorDialog(
            initialNotes = userBook?.notes.orEmpty(),
            onDismiss = { showNotesDialog = false },
            onConfirm = { notes ->
                onSaveNotes(notes)
                showNotesDialog = false
            },
        )
    }

    if (showQuoteDialog) {
        AddQuoteDialog(
            bookTitle = book.title,
            defaultPage = userBook?.currentPage?.toInt() ?: 0,
            onDismiss = { showQuoteDialog = false },
            onConfirm = { text, page, theme ->
                onAddQuote(text, page, theme)
                showQuoteDialog = false
            },
        )
    }

    if (showRemoveDialog) {
        AlertDialog(
            onDismissRequest = { showRemoveDialog = false },
            title = { Text("Kitaplıktan Kaldır") },
            text = { Text("“${book.title}” kitabını raflarınızdan kaldırmak istediğinize emin misiniz?") },
            confirmButton = {
                Button(onClick = {
                    onRemoveFromShelf()
                    showRemoveDialog = false
                }) { Text("Kaldır") }
            },
            dismissButton = {
                TextButton(onClick = { showRemoveDialog = false }) { Text("Vazgeç") }
            },
        )
    }

    if (showCoverPicker) {
        CoverPickerDialog(
            bookTitle = book.title,
            bookAuthor = book.author,
            currentCoverUrl = effectiveCoverUrl,
            onDismiss = { showCoverPicker = false },
            onSelectCover = { newUrl ->
                onChangeCover(newUrl)
                showCoverPicker = false
            },
        )
    }

    if (showRecommendDialog) {
        RecommendBookDialog(
            book = book.copy(coverUrl = effectiveCoverUrl),
            clubMembers = clubMembers,
            currentUserId = currentUserId,
            onDismiss = { showRecommendDialog = false },
            onSend = { toUid, toName, msg ->
                onRecommendBook(toUid, toName, msg)
                showRecommendDialog = false
            },
        )
    }

    if (showBuddyReadDialog) {
        val candidates = remember(clubMembers, currentUserId) {
            clubMembers.filter { it.userId != currentUserId }
        }
        AlertDialog(
            onDismissRequest = { showBuddyReadDialog = false },
            title = { Text("Ortak Okuma Arkadaşı Seç", fontFamily = LoraFontFamily) },
            text = {
                if (candidates.isEmpty()) {
                    Text(
                        text = "Henüz kulüpte başka bir okur görünmüyor. Arkadaşlarını davet koduyla ekledikten sonra ortak okuma başlatabilirsin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "“${book.title}” kitabını birlikte okuyup spoiler korumalı bölüm notları paylaşacağın okuru seç:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        candidates.take(8).forEach { member ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onStartBuddyRead(member.userId, member.displayName)
                                        showBuddyReadDialog = false
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = member.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        )
                                        Text(
                                            text = "${member.currentStreakDays} gün seri • ${member.yearlyBooks} kitap",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Text(
                                        text = "Başlat",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBuddyReadDialog = false }) { Text("Kapat") }
            },
        )
    }
}

@Composable
private fun MetaPill(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

@Composable
private fun ReviewCard(
    review: BookReview,
    isOwnReview: Boolean,
    canDelete: Boolean = isOwnReview,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var revealed by remember(review.id) { mutableStateOf(!review.spoiler) }
    val dateLabel = remember(review.updatedAt) {
        val date = review.updatedAt?.toDate() ?: review.createdAt?.toDate()
        if (date != null) SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("tr-TR")).format(date) else ""
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (!review.authorPhotoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = review.authorPhotoUrl,
                        contentDescription = review.authorName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = review.authorName.take(1).uppercase(),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isOwnReview) "${review.authorName} (Siz)" else review.authorName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        StarRatingRow(rating = review.rating.toDouble(), starSize = 13.dp, showValue = false)
                        if (dateLabel.isNotEmpty()) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = dateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (isOwnReview) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.EditNote, contentDescription = "Yorumu düzenle", modifier = Modifier.size(20.dp))
                    }
                }
                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("review_delete_${review.id}"),
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Yorumu sil",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (review.spoiler && !revealed) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { revealed = true },
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Spoiler içerir — Görmek için dokunun",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            } else {
                Text(
                    text = review.comment,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (review.spoiler) {
                    TextButton(
                        onClick = { revealed = false },
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Spoiler'ı gizle", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewEditorDialog(
    initialRating: Int,
    initialComment: String,
    initialSpoiler: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (Int, String, Boolean) -> Unit,
) {
    var rating by remember { mutableIntStateOf(initialRating.coerceIn(1, 5)) }
    var comment by remember { mutableStateOf(initialComment) }
    var spoiler by remember { mutableStateOf(initialSpoiler) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    val startVoice = rememberVoiceDictationLauncher(
        promptText = "Kitap yorumunuzu söyleyin…",
        onResult = { spoken ->
            voiceError = null
            comment = (if (comment.isBlank()) spoken else "$comment $spoken").take(2000)
        },
        onUnavailable = { voiceError = it },
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Yorum ve Puan", fontFamily = LoraFontFamily)
                VoiceDictationIconButton(
                    onClick = startVoice,
                    contentDescription = "Yorumu sesle yazdır",
                    modifier = Modifier.testTag("review_voice_button"),
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    InteractiveStarPicker(
                        rating = rating,
                        onRatingSelected = { if (it > 0) rating = it },
                    )
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 2000) comment = it },
                    label = { Text("Yorumunuz") },
                    placeholder = { Text("Bu kitap size ne hissettirdi?") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_comment_input"),
                )
                if (!voiceError.isNullOrBlank()) {
                    Text(
                        text = voiceError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { spoiler = !spoiler },
                ) {
                    Checkbox(checked = spoiler, onCheckedChange = { spoiler = it })
                    Text("Spoiler (sonu hakkında bilgi) içerir", style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(rating, comment.trim(), spoiler) },
                enabled = comment.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_save_review_button"),
            ) { Text("Paylaş") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}

@Composable
private fun ProgressEditorDialog(
    initialCurrentPage: Int,
    initialTotalPages: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    var curText by remember { mutableStateOf(initialCurrentPage.toString()) }
    var totalText by remember { mutableStateOf(if (initialTotalPages > 0) initialTotalPages.toString() else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Okuma İlerlemesi", fontFamily = LoraFontFamily) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = curText,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) curText = it },
                    label = { Text("Kaldığınız Sayfa") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = totalText,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) totalText = it },
                    label = { Text("Toplam Sayfa") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cur = curText.toIntOrNull() ?: 0
                    val tot = totalText.toIntOrNull() ?: 0
                    onConfirm(cur, tot)
                },
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}

@Composable
private fun NotesEditorDialog(
    initialNotes: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var notes by remember { mutableStateOf(initialNotes) }
    var voiceError by remember { mutableStateOf<String?>(null) }
    val startVoice = rememberVoiceDictationLauncher(
        promptText = "Kişisel kitap notunuzu söyleyin…",
        onResult = { spoken ->
            voiceError = null
            notes = (if (notes.isBlank()) spoken else "$notes $spoken").take(2000)
        },
        onUnavailable = { voiceError = it },
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Kişisel Notlarım", fontFamily = LoraFontFamily)
                VoiceDictationIconButton(
                    onClick = startVoice,
                    contentDescription = "Notu sesle yazdır",
                    modifier = Modifier.testTag("notes_voice_button"),
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 2000) notes = it },
                    placeholder = { Text("Altını çizdiğiniz cümleler, düşünceleriniz...") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!voiceError.isNullOrBlank()) {
                    Text(
                        text = voiceError.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(notes.trim()) }) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}
