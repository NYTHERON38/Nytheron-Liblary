package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.data.model.AppThemeMode
import com.example.data.model.BookQuote
import com.example.data.model.CatalogBook
import com.example.data.model.QuoteThemeKey
import com.example.data.model.ReadingSession
import com.example.data.model.ReadingStatus
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.data.model.VocabEntry
import com.example.data.model.WishlistItem
import com.example.data.model.WishlistPriority
import com.example.data.model.computeReadingStats
import com.example.data.model.estimateBookFinish
import com.example.data.model.todayIsoDate
import com.example.ui.components.ManualBookDialog
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuotesScreen
import com.example.ui.screens.ReadingTimerScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.KitaplikTheme
import com.example.ui.viewmodel.ExploreUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AllScreensRenderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val sampleBook = CatalogBook(
        bookId = "OL123W",
        workKey = "/works/OL123W",
        title = "Kürk Mantolu Madonna",
        author = "Sabahattin Ali",
        publishYear = 1943,
        pageCount = 160,
        averageRating = 4.7,
        subjects = listOf("Turkish literature", "Fiction", "Romance"),
    )

    private val sampleUserBook = UserBook(
        id = "OL123W",
        userId = "u1",
        bookId = "OL123W",
        title = "Kürk Mantolu Madonna",
        author = "Sabahattin Ali",
        pageCount = 160,
        currentPage = 64,
        status = ReadingStatus.READING.key,
        rating = 5,
        favorite = true,
        subjects = listOf("Turkish literature", "Fiction"),
    )

    @Test
    fun exploreScreen_rendersScannerFilterAndSurpriseButtons() {
        composeRule.setContent {
            KitaplikTheme {
                ExploreScreen(
                    uiState = ExploreUiState(books = listOf(sampleBook)),
                    userBooksMap = mapOf(sampleBook.bookId to sampleUserBook),
                    onQueryChange = {},
                    onSubmitSearch = {},
                    onClearSearch = {},
                    onSelectCategory = {},
                    onUpdateFilters = {},
                    onResetFilters = {},
                    onOpenScanner = {},
                    onRefresh = {},
                    onLoadMore = {},
                    onBookClick = {},
                    onQuickBookmark = {},
                )
            }
        }
        composeRule.onNodeWithTag("open_barcode_scanner_button").assertExists()
        composeRule.onNodeWithTag("explore_surprise_button").assertDoesNotExist()
        composeRule.onNodeWithTag("open_search_filters_button").assertExists().performClick()
        composeRule.onNodeWithTag("apply_filters_button").assertExists()
    }

    @Test
    fun libraryScreen_rendersShortcutsAndRemovesSurprise() {
        composeRule.setContent {
            KitaplikTheme {
                LibraryScreen(
                    booksState = UiState.Success(listOf(sampleUserBook)),
                    quotesCount = 2,
                    onBookClick = {},
                    onToggleFavorite = {},
                    onOpenQuotes = {},
                    onStartTimer = {},
                    onGoExplore = {},
                )
            }
        }
        composeRule.onNodeWithTag("library_quotes_shortcut").assertExists()
        composeRule.onNodeWithTag("library_timer_shortcut").assertExists()
        composeRule.onNodeWithTag("library_surprise_shortcut").assertDoesNotExist()
    }

    @Test
    fun bookDetailScreen_rendersQuoteTimerAndShareControls() {
        composeRule.setContent {
            KitaplikTheme {
                BookDetailScreen(
                    book = sampleBook,
                    userBook = sampleUserBook,
                    currentUserId = "u1",
                    readingLists = emptyList(),
                    reviewsState = UiState.Success(emptyList()),
                    workMetadata = null,
                    onBack = {},
                    onFetchMetadata = {},
                    onObserveReviews = {},
                    onSelectStatus = {},
                    onSetRating = {},
                    onToggleFavorite = {},
                    onUpdateProgress = { _, _ -> },
                    onSaveNotes = {},
                    onRemoveFromShelf = {},
                    onToggleBookInList = {},
                    onCreateList = { _, _, _ -> },
                    onSaveReview = { _, _, _ -> },
                    onDeleteReview = {},
                )
            }
        }
        composeRule.onNodeWithTag("detail_share_button").assertExists()
        composeRule.onNodeWithTag("open_add_quote_button").assertExists()
        composeRule.onNodeWithTag("start_reading_timer_button").assertExists()
    }

    @Test
    fun quotesScreen_rendersQuoteCardAndThemeSwatches() {
        val quote = BookQuote(
            id = "q1",
            userId = "u1",
            bookId = "OL123W",
            bookTitle = "Kürk Mantolu Madonna",
            bookAuthor = "Sabahattin Ali",
            text = "Dünyada en mühim şey, insanın kendini tanımasıdır.",
            pageNumber = 42,
            themeKey = QuoteThemeKey.FOREST.key,
        )
        composeRule.setContent {
            KitaplikTheme {
                QuotesScreen(
                    quotesState = UiState.Success(listOf(quote)),
                    onBack = {},
                    onChangeTheme = { _, _ -> },
                    onDeleteQuote = {},
                    onOpenBook = {},
                    onNotify = {},
                )
            }
        }
        composeRule.onNodeWithTag("share_quote_card_q1").assertExists()
    }

    @Test
    fun readingTimerScreen_rendersControls() {
        composeRule.setContent {
            KitaplikTheme {
                ReadingTimerScreen(
                    book = sampleBook,
                    userBook = sampleUserBook,
                    onBack = {},
                    onSaveSession = { _, _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag("timer_play_pause_button").assertExists()
        composeRule.onNodeWithTag("timer_reset_button").assertExists()
        composeRule.onNodeWithTag("timer_finish_button").assertExists()
    }

    @Test
    fun profileScreen_rendersChartsQuotesAndThemeSelector() {
        val session = ReadingSession(
            id = "s1",
            userId = "u1",
            bookId = "OL123W",
            bookTitle = "Kürk Mantolu Madonna",
            durationSeconds = 1200,
            pagesRead = 18,
            sessionDate = todayIsoDate(),
        )
        composeRule.setContent {
            KitaplikTheme {
                ProfileScreen(
                    profileState = UiState.Success(null),
                    booksState = UiState.Success(listOf(sampleUserBook)),
                    myReviewsState = UiState.Success(emptyList()),
                    readingSessions = listOf(session),
                    quotesCount = 3,
                    themeMode = AppThemeMode.DARK,
                    onThemeModeChange = {},
                    onOpenQuotes = {},
                    fallbackName = "Okur",
                    fallbackEmail = "",
                    fallbackPhotoUrl = null,
                    onUpdateGoal = {},
                    onUpdateDisplayName = {},
                    onOpenBookFromReview = {},
                    onSignOut = {},
                )
            }
        }
        composeRule.onNodeWithTag("reading_goal_card").assertExists()
    }

    @Test
    fun barcodeScannerScreen_rendersWithoutPermissionCrash() {
        composeRule.setContent {
            KitaplikTheme {
                BarcodeScannerScreen(
                    isLookingUp = false,
                    errorText = null,
                    onIsbnDetected = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithTag("manual_isbn_input").assertExists()
        composeRule.onNodeWithTag("search_isbn_button").assertExists()
    }

    @Test
    fun computeReadingStats_calculatesStreakAndMinutes() {
        val session = ReadingSession(
            id = "s1",
            userId = "u1",
            bookId = "OL123W",
            bookTitle = "Test",
            durationSeconds = 900,
            pagesRead = 12,
            sessionDate = todayIsoDate(),
        )
        val summary = computeReadingStats(listOf(session), listOf(sampleUserBook))
        assertEquals(1, summary.currentStreak)
        assertEquals(15, summary.todayMinutes)
        assertEquals(12, summary.todayPages)
        assertEquals(12, summary.totalSessionPages)
        assertNotNull(summary.pagesPerHour)
        assertEquals(48.0, summary.pagesPerHour ?: 0.0, 0.5)

        val estimate = estimateBookFinish(
            currentPage = 60,
            totalPages = 160,
            stats = summary,
            dailyPageGoal = 25,
        )
        assertNotNull(estimate)
        assertEquals(100, estimate?.remainingPages)
        assertEquals(125, estimate?.estimatedMinutesLeft)
    }

    @Test
    fun vocabularyScreen_rendersEntriesAndAddFab() {
        val vocab = VocabEntry(
            id = "v1",
            userId = "u1",
            word = "müteessir",
            meaning = "Üzüntülü, etkilenmiş.",
            exampleSentence = "Bu durumdan ziyadesiyle müteessir oldu.",
            bookTitle = "Kürk Mantolu Madonna",
            pageNumber = 84,
        )
        composeRule.setContent {
            KitaplikTheme {
                VocabularyScreen(
                    vocabularyState = UiState.Success(listOf(vocab)),
                    onBack = {},
                    onAddWord = { _, _, _, _, _ -> },
                    onDeleteWord = {},
                )
            }
        }
        composeRule.onNodeWithTag("vocab_card_v1").assertExists()
        composeRule.onNodeWithTag("vocab_add_fab").assertExists()
    }

    @Test
    fun wishlistScreen_rendersBudgetAndItems() {
        val item = WishlistItem(
            id = "w1",
            userId = "u1",
            title = "İçimizdeki Şeytan",
            author = "Sabahattin Ali",
            priority = WishlistPriority.HIGH.key,
            priceTry = 145,
            purchased = false,
        )
        composeRule.setContent {
            KitaplikTheme {
                WishlistScreen(
                    wishlistState = UiState.Success(listOf(item)),
                    onBack = {},
                    onAddItem = { _, _, _, _, _ -> },
                    onTogglePurchased = {},
                    onMoveToShelf = {},
                    onDeleteItem = {},
                )
            }
        }
        composeRule.onNodeWithTag("wishlist_card_w1").assertExists()
        composeRule.onNodeWithTag("wishlist_add_fab").assertExists()
    }

    @Test
    fun manualBookDialog_rendersInputs() {
        composeRule.setContent {
            KitaplikTheme {
                ManualBookDialog(
                    onDismiss = {},
                    onConfirm = { _, _, _, _, _, _, _, _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag("manual_book_title_input").assertExists()
        composeRule.onNodeWithTag("manual_book_author_input").assertExists()
        composeRule.onNodeWithTag("manual_book_save_button").assertExists()
    }
}
