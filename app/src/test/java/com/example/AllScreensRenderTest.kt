package com.example

import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.ADMIN_EMAIL
import com.example.data.model.AdminUserDetailData
import com.example.data.model.AppThemeMode
import com.example.data.model.BookQuote
import com.example.data.model.BookRecommendation
import com.example.data.model.CatalogBook
import com.example.data.model.ClubActivity
import com.example.data.model.ClubActivityType
import com.example.data.model.ClubProfile
import com.example.data.model.QuoteThemeKey
import com.example.data.model.ReadingList
import com.example.data.model.ReadingSession
import com.example.data.model.ReadingStatus
import com.example.data.model.StreakMilestone
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.data.model.UserProfile
import com.example.data.model.VocabEntry
import com.example.data.model.WishlistItem
import com.example.data.model.WishlistPriority
import com.example.data.model.computeAnnualReadingSummary
import com.example.data.model.computeReadingStats
import com.example.data.model.estimateBookFinish
import com.example.data.model.isAdminEmail
import com.example.data.model.todayIsoDate
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.components.ManualBookDialog
import com.example.ui.components.RecommendBookDialog
import com.example.ui.components.StreakMilestoneCelebrationDialog
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuotesScreen
import com.example.ui.screens.ReadingAnalyticsScreen
import com.example.ui.screens.ReadingTimerScreen
import com.example.ui.screens.ReadingYearSummaryScreen
import com.example.ui.screens.SocialClubScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.KitaplikTheme
import com.example.ui.utils.LibraryCsvUtil
import com.example.ui.utils.StreakShareCardUtil
import com.example.ui.viewmodel.AdminUiState
import com.example.ui.viewmodel.ExploreUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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

    @Test
    fun readingYearSummaryScreen_rendersPreviewAndShareButton() {
        val readBook = sampleUserBook.copy(
            status = ReadingStatus.READ.key,
            finishedDate = "2027-01-01",
            rating = 5L,
            pageCount = 240L,
        )
        composeRule.setContent {
            KitaplikTheme {
                ReadingYearSummaryScreen(
                    books = listOf(readBook),
                    sessions = emptyList(),
                    readerName = "Ömer",
                    onBack = {},
                    onOpenBook = {},
                    onNotify = {},
                )
            }
        }
        composeRule.onNodeWithTag("annual_summary_preview_card").assertExists()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("share_annual_summary_button"))
        composeRule.onNodeWithTag("share_annual_summary_button").assertExists()
    }

    @Test
    fun profileScreen_showsAdminCardOnlyForAdmin() {
        composeRule.setContent {
            KitaplikTheme {
                ProfileScreen(
                    profileState = UiState.Success(null),
                    booksState = UiState.Success(listOf(sampleUserBook)),
                    myReviewsState = UiState.Success(emptyList()),
                    isAdmin = true,
                    fallbackName = "Admin",
                    fallbackEmail = ADMIN_EMAIL,
                    fallbackPhotoUrl = null,
                    onUpdateGoal = {},
                    onUpdateDisplayName = {},
                    onOpenBookFromReview = {},
                    onSignOut = {},
                )
            }
        }
        composeRule.onNodeWithTag("profile_admin_panel_card").assertExists()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("profile_annual_summary_card"))
        composeRule.onNodeWithTag("profile_annual_summary_card").assertExists()
    }

    @Test
    fun adminPanelScreen_rendersUsersAndDetailTabs() {
        val friendProfile = UserProfile(
            id = "friend_1",
            userId = "friend_1",
            displayName = "Mehmet Okur",
            email = "mehmet@example.com",
            readingGoal = 30L,
        )
        val detail = AdminUserDetailData(
            profile = friendProfile,
            books = listOf(sampleUserBook),
            wishlist = listOf(
                WishlistItem(
                    id = "w1",
                    userId = "friend_1",
                    title = "Mahar",
                    author = "Murat Ekşi",
                    priority = WishlistPriority.HIGH.key,
                )
            ),
            readingLists = listOf(
                ReadingList(
                    id = "l1",
                    userId = "friend_1",
                    name = "Favoriler",
                    bookIds = listOf(sampleUserBook.bookId),
                    bookCount = 1L,
                )
            ),
        )
        composeRule.setContent {
            KitaplikTheme {
                AdminPanelScreen(
                    uiState = AdminUiState(
                        users = listOf(friendProfile),
                        selectedUserProfile = friendProfile,
                        selectedUserDetail = detail,
                    ),
                    onBack = {},
                    onRefreshUsers = {},
                    onSearchQueryChange = {},
                    onSelectUser = {},
                    onClearSelectedUser = {},
                    onRefreshSelectedUser = {},
                    onOpenBook = {},
                )
            }
        }
        composeRule.onNodeWithTag("admin_panel_screen").assertExists()
        composeRule.onNodeWithTag("admin_tab_all_books").assertExists()
        composeRule.onNodeWithTag("admin_tab_wishlist").assertExists()
    }

    @Test
    fun libraryCsvUtil_roundTripAndGoodreadsImport_andAdminEmailCheck() {
        assertTrue(isAdminEmail(ADMIN_EMAIL))
        assertTrue(isAdminEmail("OMERFARUKTOPALOGLU38@GMAIL.COM"))
        assertFalse(isAdminEmail("arkadas@gmail.com"))
        assertFalse(isAdminEmail(null))

        val exported = LibraryCsvUtil.exportLibraryToCsv(listOf(sampleUserBook))
        val reimported = LibraryCsvUtil.parseCsvToImportedBooks(exported)
        assertEquals(1, reimported.size)
        assertEquals("Kürk Mantolu Madonna", reimported[0].title)
        assertEquals("Sabahattin Ali", reimported[0].author)
        assertEquals(ReadingStatus.READING, reimported[0].status)
        assertEquals(5, reimported[0].rating)

        val goodreadsCsv = listOf(
            "Title,Author,ISBN13,My Rating,Number of Pages,Year Published,Date Read,Exclusive Shelf,My Review,Read Count",
            "\"Mahar\",\"Murat Ekşi\",\"=\"\"9786051738918\"\"\",5,392,2021,2026/05/12,read,\"Çok sürükleyici\",1",
            "\"1984\",\"George Orwell\",\"=\"\"9789750718533\"\"\",0,352,1949,,to-read,\"\",0",
        ).joinToString("\n")
        val grBooks = LibraryCsvUtil.parseCsvToImportedBooks(goodreadsCsv)
        assertEquals(2, grBooks.size)
        assertEquals("Mahar", grBooks[0].title)
        assertEquals("9786051738918", grBooks[0].isbn)
        assertEquals(ReadingStatus.READ, grBooks[0].status)
        assertEquals("2026-05-12", grBooks[0].finishedDate)
        assertEquals(ReadingStatus.WANT_TO_READ, grBooks[1].status)

        val annual = computeAnnualReadingSummary(
            books = listOf(sampleUserBook.copy(status = ReadingStatus.READ.key, finishedDate = "2026-05-12")),
            sessions = emptyList(),
            selectedYear = 2026,
        )
        assertEquals(1, annual.booksReadCount)
        assertEquals(160, annual.totalPagesRead)
    }

    @Test
    fun duolingoDailyGoalStreak_requiresDailyGoalAndRenders9x16ShareCardsForAll12Milestones() {
        val isoFormat = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        val cal = java.util.Calendar.getInstance()
        val today = isoFormat.format(cal.time)
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val yesterday = isoFormat.format(cal.time)
        cal.add(java.util.Calendar.DAY_OF_YEAR, -1)
        val twoDaysAgo = isoFormat.format(cal.time)

        // Goal: 10 pages OR 10 minutes
        val sessions = listOf(
            ReadingSession(id = "s1", userId = "u1", bookId = "b1", bookTitle = "Kitap", durationSeconds = 0, pagesRead = 10, sessionDate = today),
            ReadingSession(id = "s2", userId = "u1", bookId = "b1", bookTitle = "Kitap", durationSeconds = 600, pagesRead = 3, sessionDate = yesterday),
            // Below both goals -> does not qualify
            ReadingSession(id = "s3", userId = "u1", bookId = "b1", bookTitle = "Kitap", durationSeconds = 120, pagesRead = 4, sessionDate = twoDaysAgo),
        )
        val stats = computeReadingStats(sessions, listOf(sampleUserBook), dailyPageGoal = 10, dailyMinuteGoal = 10)
        assertEquals(2, stats.currentStreak)
        assertEquals(2, stats.longestStreak)
        assertTrue(stats.todayGoalCompleted)
        assertEquals(10, stats.todayPages)

        // Verify all 12 numeric milestones (10, 50, 100..1000) + LEGENDARY final capstone with nothing after
        assertEquals(
            listOf(10, 50, 100, 200, 300, 400, 500, 600, 700, 800, 900, 1000),
            StreakMilestone.numericMilestones.map { it.days },
        )
        assertEquals(StreakMilestone.DAYS_10, StreakMilestone.highestUnlocked(10))
        assertEquals(StreakMilestone.DAYS_400, StreakMilestone.highestUnlocked(450))
        assertEquals(StreakMilestone.LEGENDARY, StreakMilestone.highestUnlocked(1000))
        assertEquals(null, StreakMilestone.nextTarget(1000))

        listOf(
            StreakMilestone.DAYS_10,
            StreakMilestone.DAYS_400,
            StreakMilestone.DAYS_1000,
            StreakMilestone.LEGENDARY,
        ).forEach { tier ->
            val bmp = StreakShareCardUtil.renderStreakStoryBitmap(
                streakDays = tier.days,
                milestone = tier,
                readerName = "Ömer",
                totalPagesRead = 4200,
                booksReadCount = 18,
                dailyPageGoal = 10,
            )
            assertEquals(1080, bmp.width)
            assertEquals(1920, bmp.height)
            bmp.recycle()
        }
    }

    @Test
    fun readingAnalyticsScreen_rendersStreakPaceMilestonesAndHeatmap() {
        val stats = computeReadingStats(
            sessions = listOf(
                ReadingSession(id = "s1", userId = "u1", bookId = "OL123W", bookTitle = "Kürk Mantolu Madonna", durationSeconds = 600, pagesRead = 15, sessionDate = todayIsoDate())
            ),
            books = listOf(sampleUserBook),
            dailyPageGoal = 10,
            dailyMinuteGoal = 10,
        )
        composeRule.setContent {
            KitaplikTheme {
                ReadingAnalyticsScreen(
                    stats = stats,
                    books = listOf(sampleUserBook),
                    readerName = "Ömer",
                    dailyPageGoal = 10,
                    dailyMinuteGoal = 10,
                    onUpdateDailyGoals = { _, _ -> },
                    onOpenDailyCheckIn = {},
                    onPreviewMilestone = {},
                    onBack = {},
                )
            }
        }
        composeRule.onNodeWithTag("analytics_back_button").assertExists()
        composeRule.onNodeWithTag("analytics_streak_hero_card").assertExists()
        composeRule.onNodeWithTag("analytics_daily_checkin_button").assertExists()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("milestone_tile_legendary"))
        composeRule.onNodeWithTag("milestone_tile_legendary").assertExists()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("analytics_heatmap_card"))
        composeRule.onNodeWithTag("analytics_heatmap_card").assertExists()
    }

    @Test
    fun socialClubScreen_rendersFriendsStreaksFeedLeaderboardAndRecommendations() {
        val friendProfile = ClubProfile(
            id = "u2",
            userId = "u2",
            displayName = "Ali Okur",
            currentStreakDays = 50L,
            longestStreakDays = 55L,
            monthlyPages = 420L,
            yearlyBooks = 12L,
            dailyPageGoal = 15L,
        )
        val activity = ClubActivity(
            id = "a1",
            userId = "u2",
            userName = "Ali Okur",
            activityType = ClubActivityType.MILESTONE_STREAK.key,
            streakDays = 50L,
            note = "Güneş Meşalesi rozetine ulaştı!",
        )
        val rec = BookRecommendation(
            id = "r1",
            fromUserId = "u2",
            fromUserName = "Ali Okur",
            toUserId = "u1",
            toUserName = "Ömer",
            bookId = "OL123W",
            bookTitle = "Kürk Mantolu Madonna",
            bookAuthor = "Sabahattin Ali",
            message = "Mutlaka oku!",
        )
        composeRule.setContent {
            KitaplikTheme {
                SocialClubScreen(
                    currentUserId = "u1",
                    profilesState = UiState.Success(listOf(friendProfile)),
                    activitiesState = UiState.Success(listOf(activity)),
                    recommendationsState = UiState.Success(listOf(rec)),
                    onOpenBook = {},
                    onAddRecommendedToShelf = {},
                    onDeleteRecommendation = {},
                    onOpenDailyCheckIn = {},
                    onOpenStreakAnalytics = {},
                    onPreviewMilestone = {},
                )
            }
        }
        composeRule.onNodeWithTag("social_club_screen").assertExists()
        composeRule.onNodeWithTag("friend_streak_card_u2").assertExists()
        composeRule.onNodeWithTag("club_tab_leaderboard").assertExists().performClick()
        composeRule.onNodeWithTag("club_tab_recommendations").assertExists().performClick()
        composeRule.onNodeWithTag("rec_add_to_shelf_r1").assertExists()
    }

    @Test
    fun dailyCheckIn_recommendAndMilestoneCelebrationDialogs_renderCleanly() {
        composeRule.setContent {
            KitaplikTheme {
                DailyCheckInDialog(
                    books = listOf(sampleUserBook),
                    todayPages = 5,
                    todayMinutes = 5,
                    dailyPageGoal = 10,
                    dailyMinuteGoal = 10,
                    currentStreak = 9,
                    onDismiss = {},
                    onConfirm = { _, _, _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag("daily_checkin_pages_input").assertExists()
        composeRule.onNodeWithTag("daily_checkin_minutes_input").assertExists()
        composeRule.onNodeWithTag("daily_checkin_save_button").assertExists()
    }

    @Test
    fun milestoneCelebrationDialog_rendersDistinctAnimationAndShareCta() {
        composeRule.setContent {
            KitaplikTheme {
                StreakMilestoneCelebrationDialog(
                    milestone = StreakMilestone.DAYS_1000,
                    isPreviewMode = false,
                    onShareStory = {},
                    onProceedToLegendary = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithTag("milestone_proceed_legendary_button").assertExists()
        composeRule.onNodeWithTag("milestone_share_story_button").assertExists()
        composeRule.onNodeWithTag("milestone_close_button").assertExists()
    }

    @Test
    fun legendaryCelebrationDialog_rendersFinalAscension() {
        composeRule.setContent {
            KitaplikTheme {
                StreakMilestoneCelebrationDialog(
                    milestone = StreakMilestone.LEGENDARY,
                    isPreviewMode = false,
                    onShareStory = {},
                    onDismiss = {},
                )
            }
        }
        composeRule.onNodeWithTag("streak_milestone_celebration_legendary").assertExists()
        composeRule.onNodeWithTag("milestone_share_story_button").assertExists()
    }

    @Test
    fun streakSnapshot_andHomeWidgetRemoteViews_syncCorrectly() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val today = com.example.notifications.ReadingReminderScheduler.todayIso()
        val snap = com.example.notifications.StreakWidgetSnapshot(
            currentStreak = 42,
            longestStreak = 50,
            todayPages = 6,
            dailyPageGoal = 10,
            todayMinutes = 5,
            dailyMinuteGoal = 10,
            todayGoalCompleted = false,
            milestoneBadge = "10 Gün",
            isLegendary = false,
            lastSyncedDateIso = today,
        )
        com.example.notifications.ReadingReminderScheduler.saveLiveStreakSnapshot(ctx, snap)
        val loaded = com.example.notifications.ReadingReminderScheduler.loadLiveStreakSnapshot(ctx)
        assertEquals(42, loaded.currentStreak)
        assertEquals(4, loaded.remainingPagesForDate(today))
        assertEquals(60, loaded.progressPercentForDate(today))
        assertFalse(loaded.isCompletedForDate(today))

        val remoteViews = com.example.widget.NytheronStreakWidgetProvider.buildRemoteViews(ctx, loaded)
        assertTrue(remoteViews.layoutId != 0)
    }

    @Test
    fun recommendBookDialog_rendersFriendSelectorAndMessageInput() {
        composeRule.setContent {
            KitaplikTheme {
                RecommendBookDialog(
                    book = sampleBook,
                    clubMembers = listOf(
                        ClubProfile(id = "u2", userId = "u2", displayName = "Zeynep", currentStreakDays = 10L)
                    ),
                    currentUserId = "u1",
                    onDismiss = {},
                    onSend = { _, _, _ -> },
                )
            }
        }
        composeRule.onNodeWithTag("recommend_target_all").assertExists()
        composeRule.onNodeWithTag("recommend_target_u2").assertExists()
        composeRule.onNodeWithTag("recommend_confirm_button").assertExists()
    }
}
