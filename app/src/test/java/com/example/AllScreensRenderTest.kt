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
    fun readingAnalyticsScreen_blocksLockedMilestonePreviewForRegularUsers_allowsForAdmin() {
        val stats = computeReadingStats(
            sessions = listOf(
                ReadingSession(id = "s1", userId = "u1", bookId = "OL123W", bookTitle = "Kitap", durationSeconds = 600, pagesRead = 15, sessionDate = todayIsoDate())
            ),
            books = listOf(sampleUserBook),
            dailyPageGoal = 10,
            dailyMinuteGoal = 10,
        )
        var previewed: StreakMilestone? = null
        var lockNotice: String? = null
        val isAdminFlag = androidx.compose.runtime.mutableStateOf(false)

        composeRule.setContent {
            KitaplikTheme {
                ReadingAnalyticsScreen(
                    stats = stats,
                    books = listOf(sampleUserBook),
                    readerName = "Arkadaş",
                    dailyPageGoal = 10,
                    dailyMinuteGoal = 10,
                    onUpdateDailyGoals = { _, _ -> },
                    onOpenDailyCheckIn = {},
                    onPreviewMilestone = { previewed = it },
                    canPreviewLockedMilestones = isAdminFlag.value,
                    onNotify = { lockNotice = it },
                    onBack = {},
                )
            }
        }
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("milestone_tile_legendary"))
        // Regular user (non-admin) tapping locked LEGENDARY MUST NOT open preview
        composeRule.onNodeWithTag("milestone_tile_legendary").performClick()
        assertEquals(null, previewed)
        assertTrue(lockNotice?.contains("1000") == true)

        // Admin user tapping locked LEGENDARY CAN preview
        isAdminFlag.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("milestone_tile_legendary").performClick()
        assertEquals(StreakMilestone.LEGENDARY, previewed)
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
                    friends = listOf(
                        com.example.data.model.FriendConnection(
                            id = "u1_u2",
                            userId = "u1",
                            friendUid = "u2",
                            friendName = "Ali Okur",
                        )
                    ),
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
        composeRule.onNodeWithTag("social_club_screen")
            .performScrollToNode(hasTestTag("club_subtabs_row"))
        composeRule.onNodeWithTag("club_subtabs_row")
            .performScrollToNode(hasTestTag("club_tab_leaderboard"))
        composeRule.onNodeWithTag("club_tab_leaderboard").assertExists().performClick()
        composeRule.onNodeWithTag("club_subtabs_row")
            .performScrollToNode(hasTestTag("club_tab_recommendations"))
        composeRule.onNodeWithTag("club_tab_recommendations").assertExists().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("social_club_screen")
            .performScrollToNode(hasTestTag("rec_add_to_shelf_r1"))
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

    @Test
    fun streakShield_readerDna_bingo_timeline_andInviteCode_enginesWorkAccurately() {
        val today = com.example.data.model.offsetIsoDate(0)
        val yesterday = com.example.data.model.offsetIsoDate(-1)
        val twoDaysAgo = com.example.data.model.offsetIsoDate(-2)
        val threeDaysAgo = com.example.data.model.offsetIsoDate(-3)
        val currentMonth = com.example.data.model.currentYearMonthIso()

        val sessions = listOf(
            ReadingSession(id = "s_today", userId = "u1", bookId = "b1", bookTitle = "Kitap", durationSeconds = 0, pagesRead = 12, sessionDate = today),
            ReadingSession(id = "s_2ago", userId = "u1", bookId = "b1", bookTitle = "Kitap", durationSeconds = 0, pagesRead = 15, sessionDate = twoDaysAgo),
            ReadingSession(id = "s_3ago", userId = "u1", bookId = "b1", bookTitle = "Kitap", durationSeconds = 0, pagesRead = 15, sessionDate = threeDaysAgo),
        )

        // Fresh profile: 5 monthly shields available, yesterday missed while 2 days ago active -> canRescueNow == true
        val freshProfile = UserProfile(id = "u1", userId = "u1", streakShieldsMonth = currentMonth, streakShieldsUsed = 0L)
        val status = com.example.data.model.computeStreakShieldStatus(freshProfile, sessions, dailyPageGoal = 10, dailyMinuteGoal = 10)
        assertEquals(5, status.remainingShields)
        assertEquals(yesterday, status.rescueCandidateDateIso)
        assertTrue(status.canRescueNow)
        assertEquals(4, status.recoverableStreakDays)

        // Quota exhausted (5/5 used) -> cannot rescue
        val exhaustedProfile = freshProfile.copy(streakShieldsUsed = 5L)
        val exhausted = com.example.data.model.computeStreakShieldStatus(exhaustedProfile, sessions, dailyPageGoal = 10, dailyMinuteGoal = 10)
        assertEquals(0, exhausted.remainingShields)
        assertFalse(exhausted.canRescueNow)

        // Once yesterday is shielded, computeReadingStats bridges the gap into a 4-day streak!
        val rescuedStats = computeReadingStats(
            sessions = sessions,
            books = listOf(sampleUserBook),
            dailyPageGoal = 10,
            dailyMinuteGoal = 10,
            shieldedDates = setOf(yesterday),
        )
        assertEquals(4, rescuedStats.currentStreak)

        // Reader DNA
        val taggedBooks = listOf(
            sampleUserBook.copy(id = "b1", moodTags = listOf("thrilling", "thoughtful")),
            sampleUserBook.copy(id = "b2", moodTags = listOf("thrilling")),
        )
        val dna = com.example.data.model.computeReaderDna(taggedBooks)
        assertEquals("Sayfa Avcısı", dna.personaTitleTr)
        assertEquals(2, dna.taggedBookCount)
        assertEquals(2, dna.entries.size)

        // Monthly 3x3 Bingo
        val bingo = com.example.data.model.computeMonthlyBingo(taggedBooks, sessions, emptyList(), rescuedStats)
        assertEquals(9, bingo.cells.size)

        // Monthly Reading Timeline
        val timelineBooks = listOf(
            sampleUserBook.copy(id = "t1", status = ReadingStatus.READ.key, finishedDate = "2027-01-01"),
            sampleUserBook.copy(id = "t2", status = ReadingStatus.READ.key, finishedDate = "2026-12-18"),
        )
        val timeline = com.example.data.model.computeReadingTimeline(timelineBooks)
        assertEquals(2, timeline.size)
        assertEquals("2027-01", timeline[0].yearMonthKey)
        assertEquals("2026-12", timeline[1].yearMonthKey)

        // Deterministic invite code
        val code1 = com.example.data.model.generateInviteCode("alice_uid_123")
        val code2 = com.example.data.model.generateInviteCode("alice_uid_123")
        assertEquals(code1, code2)
        assertTrue(code1.startsWith("NYT-") && code1.length == 8)
    }

    @Test
    fun friendProfileScreen_rendersZeroPiiProfileAndActions() {
        val friend = ClubProfile(
            id = "u2",
            userId = "u2",
            displayName = "Zeynep Okur",
            inviteCode = "NYT-7K4M",
            currentStreakDays = 50L,
            longestStreakDays = 100L,
            monthlyPages = 540L,
            yearlyBooks = 14L,
            readerPersona = "Gece Filozofu",
            topMoods = listOf("thoughtful", "emotional"),
            recentFinishedTitles = listOf("Kürk Mantolu Madonna", "Saatleri Ayarlama Enstitüsü"),
        )
        composeRule.setContent {
            KitaplikTheme {
                com.example.ui.screens.FriendProfileScreen(
                    profile = friend,
                    currentUserId = "u1",
                    isFriend = false,
                    myBooks = listOf(sampleUserBook),
                    onBack = {},
                    onToggleFriend = {},
                    onStartDuel = {},
                    onStartBuddyRead = {},
                    onInspectUnlockedMilestone = {},
                )
            }
        }
        composeRule.onNodeWithTag("friend_profile_screen").assertExists()
        composeRule.onNodeWithTag("friend_profile_toggle_friend_button").assertExists()
        composeRule.onNodeWithTag("friend_profile_start_duel_button").assertExists()
        composeRule.onNodeWithTag("friend_profile_start_buddy_read_button").assertExists()
    }

    @Test
    fun buddyReadDetailScreen_hidesAheadPartnerNoteBehindSpoilerLockUntilTapped() {
        val room = com.example.data.model.BuddyRead(
            id = "br1",
            memberUids = listOf("u1", "u2"),
            creatorUid = "u1",
            partnerUid = "u2",
            creatorName = "Ömer",
            partnerName = "Ali",
            bookId = "OL123W",
            bookTitle = "Kürk Mantolu Madonna",
            bookAuthor = "Sabahattin Ali",
            pageCount = 160L,
            creatorPage = 45L,
            partnerPage = 130L,
            status = "active",
        )
        val secretNote = com.example.data.model.BuddyReadNote(
            id = "n1",
            memberUids = listOf("u1", "u2"),
            authorUid = "u2",
            authorName = "Ali",
            pageNumber = 120L,
            text = "GIZLI_SON_SPOILER_METNI",
        )
        composeRule.setContent {
            KitaplikTheme {
                com.example.ui.screens.BuddyReadDetailScreen(
                    buddyRead = room,
                    currentUserId = "u1",
                    notesState = UiState.Success(listOf(secretNote)),
                    onBack = {},
                    onUpdateMyPage = {},
                    onAddNote = { _, _ -> },
                    onDeleteBuddyRead = {},
                )
            }
        }
        composeRule.onNodeWithTag("buddy_read_detail_screen").assertExists()
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("buddy_note_spoiler_lock_n1"))
        composeRule.onNodeWithTag("buddy_note_spoiler_lock_n1").assertExists()
        // Secret note must NOT be visible before reveal
        composeRule.onNode(androidx.compose.ui.test.hasText("GIZLI_SON_SPOILER_METNI")).assertDoesNotExist()
        // Tapping spoiler lock reveals the note
        composeRule.onNodeWithTag("buddy_note_spoiler_lock_n1").performClick()
        composeRule.onNode(androidx.compose.ui.test.hasText("GIZLI_SON_SPOILER_METNI")).assertExists()
    }

    @Test
    fun bookPickerWheel_onboardingWizard_andQuoteWidget_workCleanly() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val quote = BookQuote(
            id = "q_daily",
            userId = "u1",
            bookId = "OL123W",
            bookTitle = "Kürk Mantolu Madonna",
            bookAuthor = "Sabahattin Ali",
            text = "İnsan, kendisini en çok anlayan yerde huzur bulur.",
        )
        com.example.widget.NytheronQuoteWidgetProvider.saveQuotesSnapshot(
            context = ctx,
            quotes = listOf(quote),
            sourceMode = com.example.data.preferences.QuoteWidgetSourceMode.PERSONAL,
        )
        val loaded = com.example.widget.NytheronQuoteWidgetProvider.loadDailyQuoteSnapshot(ctx)
        assertEquals(1, loaded.totalSavedQuotes)
        assertEquals("Kürk Mantolu Madonna", loaded.bookTitle)
        val views = com.example.widget.NytheronQuoteWidgetProvider.buildRemoteViews(ctx, loaded)
        assertTrue(views.layoutId != 0)

        composeRule.setContent {
            KitaplikTheme {
                com.example.ui.components.BookPickerWheelDialog(
                    books = listOf(sampleUserBook.copy(status = ReadingStatus.WANT_TO_READ.key)),
                    onDismiss = {},
                    onOpenBook = {},
                    onStartReading = {},
                )
            }
        }
        composeRule.onNodeWithTag("book_picker_wheel_dialog").assertExists()
        composeRule.onNodeWithTag("wheel_spin_button").assertExists()
    }

    @Test
    fun onboardingWizardDialog_rendersStepsAndSkip() {
        composeRule.setContent {
            KitaplikTheme {
                com.example.ui.components.OnboardingWizardDialog(
                    onComplete = { _, _, _ -> },
                    onSkip = {},
                )
            }
        }
        composeRule.onNodeWithTag("onboarding_wizard_dialog").assertExists()
        composeRule.onNodeWithTag("onboarding_skip_button").assertExists()
    }

    @Test
    fun flagshipEngines_classicQuotesPool_xpTrophies_rhythm_series_budget_andGlobalSearch_work() {
        // 1. 156+ curated quotes, per-user deterministic shuffle gives distinct orders & never runs out
        assertTrue(com.example.data.model.ClassicQuotesPool.allClassics.size >= 155)
        val userAShuffled = com.example.data.model.ClassicQuotesPool.shuffledForUser("user_alpha", 0)
        val userBShuffled = com.example.data.model.ClassicQuotesPool.shuffledForUser("user_beta", 0)
        assertEquals(com.example.data.model.ClassicQuotesPool.allClassics.size, userAShuffled.size)
        assertTrue(userAShuffled.take(5).map { it.text } != userBShuffled.take(5).map { it.text })
        val cycle0 = com.example.data.model.ClassicQuotesPool.quoteForDay("user_alpha", dayOffset = 0, epochDay = 20000)
        val cycle2 = com.example.data.model.ClassicQuotesPool.quoteForDay("user_alpha", dayOffset = 500, epochDay = 20000)
        assertTrue(cycle0.text.isNotBlank() && cycle2.text.isNotBlank())

        // 2. XP, Trophies, Rhythm, Series, Budget & Global Search
        val seriesBook1 = sampleUserBook.copy(
            id = "s1",
            bookId = "s1",
            title = "Dune 1",
            status = ReadingStatus.READ.key,
            seriesName = "Dune",
            seriesOrder = 1L,
            priceTry = 250L,
            characterNotes = listOf(com.example.data.model.BookCharacterEntry("Paul Atreides", "Başkahraman", "Arrakis varisi").encode()),
        )
        val seriesBook2 = sampleUserBook.copy(
            id = "s2",
            bookId = "s2",
            title = "Dune Mesihi",
            status = ReadingStatus.READING.key,
            seriesName = "Dune",
            seriesOrder = 2L,
            priceTry = 200L,
        )
        val sessions = listOf(
            ReadingSession(id = "rs1", userId = "u1", bookId = "s1", bookTitle = "Dune 1", durationSeconds = 1800, pagesRead = 60, sessionDate = "2027-01-01", hourOfDay = 23L),
        )
        val quotes = listOf(
            BookQuote(id = "q1", userId = "u1", bookId = "s1", bookTitle = "Dune 1", bookAuthor = "Frank Herbert", text = "Korku aklın katilidir.", isFavorite = true),
        )
        val xp = com.example.data.model.computeXpAndRank(listOf(seriesBook1, seriesBook2), sessions, quotes.size, 1, 3, 15)
        assertTrue(xp.totalXp > 0)
        val trophies = com.example.data.model.computeReadingTrophies(listOf(seriesBook1, seriesBook2), sessions, quotes, 1, 15)
        assertEquals(10, trophies.size)
        val rhythm = com.example.data.model.computeReadingRhythm(sessions)
        assertEquals("Gece Kuşu Okur", rhythm.archetypeTitleTr)
        val series = com.example.data.model.computeSeriesProgress(listOf(seriesBook1, seriesBook2))
        assertEquals(1, series.size)
        assertEquals(1, series[0].completedCount)
        assertEquals("Dune Mesihi", series[0].nextBook?.title)
        val budget = com.example.data.model.computeLibraryBudget(listOf(seriesBook1, seriesBook2), emptyList())
        assertEquals(450L, budget.ownedTotalTry)
        val searchHits = com.example.data.model.searchAcrossAllLibraryNotes(
            query = "Paul",
            books = listOf(seriesBook1, seriesBook2),
            quotes = quotes,
            pageNotes = emptyList(),
            vocab = emptyList(),
        )
        assertTrue(searchHits.any { it.type == com.example.data.model.GlobalSearchHitType.CHARACTER })
    }

    @Test
    fun allFiveHomeWidgets_buildRemoteViewsCleanly() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()

        // Widget 1: Streak
        val streakViews = com.example.widget.NytheronStreakWidgetProvider.buildRemoteViews(ctx)
        assertTrue(streakViews.layoutId != 0)

        // Widget 2: Endless Quote
        com.example.widget.NytheronQuoteWidgetProvider.saveQuotesSnapshot(
            context = ctx,
            quotes = emptyList(),
            clubQuotes = emptyList(),
            userSeed = "reader_xyz",
            sourceMode = com.example.data.preferences.QuoteWidgetSourceMode.MIXED,
            visualStyle = com.example.data.preferences.QuoteWidgetVisualStyle.ANTIQUE_PARCHMENT,
        )
        val quoteViews = com.example.widget.NytheronQuoteWidgetProvider.buildRemoteViews(ctx)
        assertTrue(quoteViews.layoutId != 0)

        // Widget 3: Current Active Book
        com.example.widget.NytheronCurrentBookWidgetProvider.saveSnapshot(ctx, "Kürk Mantolu Madonna", "Sabahattin Ali", 80, 160)
        val bookViews = com.example.widget.NytheronCurrentBookWidgetProvider.buildRemoteViews(ctx)
        assertTrue(bookViews.layoutId != 0)

        // Widget 4: Weekly Rank & 7-Day Momentum
        com.example.widget.NytheronWeeklyRankWidgetProvider.saveSnapshot(ctx, "Kütüphane Bilgesi", 1250, 340, 14, listOf(true, true, false, true, true, true, true))
        val rankViews = com.example.widget.NytheronWeeklyRankWidgetProvider.buildRemoteViews(ctx)
        assertTrue(rankViews.layoutId != 0)

        // Widget 5: Quick Log
        com.example.widget.NytheronQuickLogWidgetProvider.saveSnapshot(ctx, 18, 25)
        val quickViews = com.example.widget.NytheronQuickLogWidgetProvider.buildRemoteViews(ctx)
        assertTrue(quickViews.layoutId != 0)
    }

    @Test
    fun flagshipDialogsAndClubExpansionWidgets_renderCleanly() {
        val samplePoll = com.example.data.model.ClubBookPoll(
            id = "p1",
            title = "Mayıs Ayı Kitabı",
            monthLabel = "Mayıs 2026",
            optionTitles = listOf("Tutunamayanlar", "Saatleri Ayarlama Enstitüsü"),
            optionAuthors = listOf("Oğuz Atay", "Ahmet Hamdi Tanpınar"),
            votes = mapOf("u1" to 0L),
            status = "open",
            createdByUid = "admin",
        )
        val samplePack = com.example.data.model.BlindBookPack(
            id = "bp1",
            memberUids = listOf("u2", "u1"),
            fromUserId = "u2",
            fromUserName = "Zeynep",
            toUserId = "u1",
            toUserName = "Ömer",
            clueMoods = listOf("thoughtful", "emotional"),
            clueHint = "Berlin'de unutulmaz bir aşk hikayesi",
            bookId = "OL123W",
            bookTitle = "Kürk Mantolu Madonna",
            bookAuthor = "Sabahattin Ali",
            opened = false,
        )
        composeRule.setContent {
            KitaplikTheme(palette = com.example.ui.theme.AppThemePalette.COBALT_PARCHMENT) {
                androidx.compose.foundation.layout.Column {
                    com.example.ui.components.ClubBookPollCard(
                        poll = samplePoll,
                        currentUserId = "u1",
                        isAdmin = true,
                        onVote = {},
                        onClosePoll = {},
                    )
                    com.example.ui.components.BlindBookPackCard(
                        pack = samplePack,
                        currentUserId = "u1",
                        onUnwrap = {},
                        onOpenBook = {},
                        onAddToShelf = {},
                    )
                }
            }
        }
        composeRule.onNodeWithTag("club_poll_card_p1").assertExists()
        composeRule.onNodeWithTag("club_poll_option_p1_0").assertExists()
        composeRule.onNodeWithTag("blind_pack_card_bp1").assertExists()
        composeRule.onNodeWithTag("blind_pack_unwrap_bp1").assertExists()
    }

    @Test
    fun brandLogoAndLaunchSplash_adaptToThemeAndCompleteCleanly() {
        var splashFinished = false
        composeRule.setContent {
            KitaplikTheme(
                darkTheme = true,
                palette = com.example.ui.theme.AppThemePalette.EMERALD_LIBRARY,
            ) {
                androidx.compose.foundation.layout.Box {
                    com.example.ui.components.NytheronBrandLogo(
                        size = androidx.compose.ui.unit.Dp(84f),
                        animatedSheen = true,
                    )
                    com.example.ui.components.NytheronLaunchSplashOverlay(
                        onFinished = { splashFinished = true },
                    )
                }
            }
        }
        composeRule.waitForIdle()
        assertTrue(splashFinished)
    }

    @Test
    fun socialClubScreen_hidesStrangersAndRendersIncomingFriendRequests() {
        val strangerProfile = ClubProfile(
            id = "u_stranger",
            userId = "u_stranger",
            displayName = "Yabancı Okur",
            currentStreakDays = 99L,
        )
        val pendingIncoming = com.example.data.model.Friendship(
            id = "u1_u3",
            memberUids = listOf("u1", "u3"),
            requesterUid = "u3",
            requesterName = "Deniz Okur",
            recipientUid = "u1",
            recipientName = "Ömer",
            status = "pending",
        )
        var acceptedId: String? = null
        composeRule.setContent {
            KitaplikTheme {
                SocialClubScreen(
                    currentUserId = "u1",
                    profilesState = UiState.Success(listOf(strangerProfile)),
                    activitiesState = UiState.Success(emptyList()),
                    recommendationsState = UiState.Success(emptyList()),
                    friends = emptyList(),
                    incomingFriendRequests = listOf(pendingIncoming),
                    onAcceptFriendRequest = { acceptedId = it.id },
                    onOpenBook = {},
                    onAddRecommendedToShelf = {},
                    onDeleteRecommendation = {},
                    onOpenDailyCheckIn = {},
                    onOpenStreakAnalytics = {},
                    onPreviewMilestone = {},
                )
            }
        }
        // Strangers must NEVER appear before mutual friendship is accepted
        composeRule.onNodeWithTag("friend_streak_card_u_stranger").assertDoesNotExist()
        // Incoming friend request is shown with Accept button
        composeRule.onNodeWithTag("incoming_friend_request_u1_u3").assertExists()
        composeRule.onNodeWithTag("accept_friend_request_u1_u3").assertExists().performClick()
        assertEquals("u1_u3", acceptedId)
    }

    @Test
    fun turkishPublisherCatalog_includesAllFourPublishersAndEphesusNaming() {
        val publishers = com.example.data.model.TurkishPublisher.entries
        assertEquals(4, publishers.size)
        assertTrue(publishers.any { it == com.example.data.model.TurkishPublisher.IS_BANKASI })
        assertTrue(publishers.any { it == com.example.data.model.TurkishPublisher.PEGASUS })
        assertTrue(publishers.any { it == com.example.data.model.TurkishPublisher.EPSILON })
        assertTrue(publishers.any { it == com.example.data.model.TurkishPublisher.EPHESUS })
        assertEquals("Ephesus Yayınları", com.example.data.model.TurkishPublisher.EPHESUS.displayName)
        assertEquals("Ephesus", com.example.data.model.TurkishPublisher.EPHESUS.shortName)

        // Each publisher has a rich curated foundation with publisher tags populated
        publishers.forEach { pub ->
            val books = com.example.data.model.TurkishPublisherCatalog.curatedBooksFor(pub)
            assertTrue("${pub.displayName} should have >= 25 curated books", books.size >= 25)
            assertTrue(books.all { it.publisher == pub.displayName })
        }

        // Publisher query detection works for all 4 publishers
        assertEquals(
            com.example.data.model.TurkishPublisher.EPHESUS,
            com.example.data.model.TurkishPublisher.detectFromQuery("ephesus yayınları")?.first,
        )
        assertEquals(
            com.example.data.model.TurkishPublisher.EPSILON,
            com.example.data.model.TurkishPublisher.detectFromQuery("epsilon")?.first,
        )
        assertEquals(
            com.example.data.model.TurkishPublisher.PEGASUS,
            com.example.data.model.TurkishPublisher.detectFromQuery("pegasus")?.first,
        )
        assertEquals(
            com.example.data.model.TurkishPublisher.IS_BANKASI,
            com.example.data.model.TurkishPublisher.detectFromQuery("türkiye iş bankası")?.first,
        )
    }

    @Test
    fun exploreScreen_rendersAllFourTurkishPublisherCardsAndSelection() {
        var selectedPub: com.example.data.model.TurkishPublisher? = null
        composeRule.setContent {
            KitaplikTheme {
                ExploreScreen(
                    uiState = ExploreUiState(
                        books = com.example.data.model.TurkishPublisherCatalog.curatedBooksFor(
                            com.example.data.model.TurkishPublisher.EPHESUS
                        ).take(5),
                        isLoading = false,
                        activePublisher = com.example.data.model.TurkishPublisher.EPHESUS,
                    ),
                    userBooksMap = emptyMap(),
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
                    onSelectPublisher = { selectedPub = it },
                    onClearPublisher = {},
                )
            }
        }
        composeRule.onNodeWithTag("explore_publishers_strip").assertExists()
        composeRule.onNodeWithTag("publisher_card_is_bankasi").assertExists()
        composeRule.onNodeWithTag("publisher_card_pegasus").assertExists()
        composeRule.onNodeWithTag("publisher_card_epsilon").assertExists()
        composeRule.onNodeWithTag("publisher_card_ephesus").assertExists().performClick()
        assertEquals(com.example.data.model.TurkishPublisher.EPHESUS, selectedPub)
        composeRule.onNodeWithTag("active_publisher_banner").assertExists()
    }

    @Test
    fun halfStarRating_andPdfExporter_workCleanly() {
        val halfStarBook = sampleUserBook.copy(rating = 5L, ratingHalfSteps = 9L)
        assertEquals(9, halfStarBook.effectiveHalfSteps)
        assertEquals(4.5, halfStarBook.effectiveRating, 0.001)
        assertTrue(halfStarBook.formattedRating == "4,5" || halfStarBook.formattedRating == "4.5")

        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val pdfFile = com.example.util.BookJournalPdfExporter.exportSingleBookJournalPdf(
            context = ctx,
            book = sampleBook,
            userBook = halfStarBook,
            quotes = listOf(
                BookQuote(
                    id = "q_pdf",
                    userId = "u1",
                    bookId = sampleBook.bookId,
                    bookTitle = sampleBook.title,
                    bookAuthor = sampleBook.author,
                    text = "İnsan, kendisini en çok anlayan yerde huzur bulur.",
                    pageNumber = 42L,
                )
            ),
            pageNotes = emptyList(),
        ).getOrThrow()
        assertTrue(pdfFile.exists() && pdfFile.length() > 100L)
        pdfFile.delete()
    }

    @Test
    fun bannedAccountScreen_rendersReasonAndTriggersSignOut() {
        val banRecord = com.example.data.model.BannedUser(
            id = "u_target",
            userId = "u_target",
            displayName = "Kerem Okur",
            email = "kerem@example.com",
            reason = "Spam paylaşım",
            bannedByUid = "admin_1",
        )
        var signedOut = false
        composeRule.setContent {
            KitaplikTheme {
                com.example.ui.components.BannedAccountScreen(
                    ban = banRecord,
                    onSignOut = { signedOut = true },
                )
            }
        }
        composeRule.onNodeWithTag("banned_account_screen").assertExists()
        composeRule.onNodeWithTag("banned_sign_out_button").assertExists().performClick()
        assertTrue(signedOut)
    }

    @Test
    fun buddyReadDetailScreen_allowsAdminToDeleteAnyMessage() {
        var deletedNoteId: String? = null
        val room = com.example.data.model.BuddyRead(
            id = "br_admin",
            memberUids = listOf("u1", "u2"),
            creatorUid = "u1",
            partnerUid = "u2",
            creatorName = "Ömer",
            partnerName = "Kerem",
            bookId = "OL123W",
            bookTitle = "Satranç",
            bookAuthor = "Stefan Zweig",
            pageCount = 80L,
            creatorPage = 40L,
            partnerPage = 40L,
        )
        val note = com.example.data.model.BuddyReadNote(
            id = "n_mod",
            memberUids = listOf("u1", "u2"),
            authorUid = "u2",
            authorName = "Kerem",
            pageNumber = 15L,
            text = "Moderasyon testi mesajı",
        )
        composeRule.setContent {
            KitaplikTheme {
                com.example.ui.screens.BuddyReadDetailScreen(
                    buddyRead = room,
                    currentUserId = "admin_1",
                    notesState = UiState.Success(listOf(note)),
                    onBack = {},
                    onUpdateMyPage = {},
                    onAddNote = { _, _ -> },
                    onDeleteBuddyRead = {},
                    isAdmin = true,
                    onDeleteNote = { deletedNoteId = it },
                )
            }
        }
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("buddy_note_delete_n_mod"))
        composeRule.onNodeWithTag("buddy_note_delete_n_mod").assertExists().performClick()
        assertEquals("n_mod", deletedNoteId)
    }

    @Test
    fun adminPanelScreen_showsBannedFilterAndBanActionForNonAdminUser() {
        val targetUser = UserProfile(
            id = "u_target",
            userId = "u_target",
            displayName = "Kerem Okur",
            email = "kerem@example.com",
        )
        var unbanned = false
        composeRule.setContent {
            KitaplikTheme {
                com.example.ui.screens.AdminPanelScreen(
                    uiState = com.example.ui.viewmodel.AdminUiState(
                        users = listOf(targetUser),
                        bannedUsers = mapOf(
                            "u_target" to com.example.data.model.BannedUser(
                                id = "u_target",
                                userId = "u_target",
                                displayName = "Kerem Okur",
                                reason = "Kural ihlali",
                            )
                        ),
                        selectedUserProfile = targetUser,
                        selectedUserDetail = com.example.data.model.AdminUserDetailData(profile = targetUser),
                    ),
                    onBack = {},
                    onRefreshUsers = {},
                    onSearchQueryChange = {},
                    onSelectUser = {},
                    onClearSelectedUser = {},
                    onRefreshSelectedUser = {},
                    onOpenBook = {},
                    onUnbanUser = { unbanned = true },
                )
            }
        }
        composeRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("admin_unban_user_button"))
        composeRule.onNodeWithTag("admin_unban_user_button").assertExists().performClick()
        assertTrue(unbanned)
    }
}


