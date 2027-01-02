package com.example.ui.navigation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.createCredentialManagerSafely
import com.example.auth.signOutUser
import com.example.data.firebase.CommunityRepository
import com.example.data.firebase.FlagshipClubRepository
import com.example.data.firebase.LibraryRepository
import com.example.data.remote.CatalogRepository
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import com.example.data.model.AppThemeMode
import com.example.data.model.CatalogBook
import com.example.data.model.ClubProfile
import com.example.data.model.QuoteThemeKey
import com.example.data.model.ReadingList
import com.example.data.model.ReadingStatus
import com.example.data.model.StreakMilestone
import com.example.data.model.UiState
import com.example.data.model.computeMonthlyBingo
import com.example.data.model.computeReaderDna
import com.example.data.model.computeReadingStats
import com.example.data.model.computeStreakShieldStatus
import com.example.data.model.computeXpAndRank
import com.example.data.model.generateInviteCode
import com.example.data.model.isAdminEmail
import com.example.data.model.isTodayWeekend
import com.example.data.model.sanitizeBookId
import com.example.data.preferences.BookshelfStyle
import com.example.data.preferences.QuoteWidgetSourceMode
import com.example.data.preferences.QuoteWidgetVisualStyle
import com.example.data.preferences.ReminderSettings
import com.example.data.preferences.ThemePreferences
import com.example.notifications.ReadingReminderScheduler
import com.example.ui.components.BannedAccountScreen
import com.example.notifications.StreakWidgetSnapshot
import com.example.widget.NytheronCurrentBookWidgetProvider
import com.example.widget.NytheronQuickLogWidgetProvider
import com.example.widget.NytheronQuoteWidgetProvider
import com.example.widget.NytheronStreakWidgetProvider
import com.example.widget.NytheronWeeklyRankWidgetProvider
import com.example.ui.components.DailyCheckInDialog
import com.example.ui.components.GlobalLibrarySearchDialog
import com.example.ui.components.ManualBookDialog
import com.example.ui.components.OnboardingWizardDialog
import com.example.ui.components.SendBlindPackDialog
import com.example.ui.components.StreakMilestoneCelebrationDialog
import com.example.ui.components.StreakShieldRescueBanner
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.AuthorDetailScreen
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.BuddyReadDetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FriendProfileScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ListsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuotesScreen
import com.example.ui.screens.ReadingAnalyticsScreen
import com.example.ui.screens.ReadingListDetailScreen
import com.example.ui.screens.ReadingTimerScreen
import com.example.ui.screens.ReadingYearSummaryScreen
import com.example.ui.screens.SocialClubScreen
import com.example.ui.screens.VocabularyScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.AppThemePalette
import com.example.ui.utils.LibraryCsvUtil
import com.example.ui.utils.NetworkMonitor
import com.example.ui.utils.StreakShareCardUtil
import kotlinx.coroutines.launch
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.CommunityViewModel
import com.example.ui.viewmodel.ExploreViewModel
import com.example.ui.viewmodel.FlagshipViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private enum class KitaplikTab(
    val labelTr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    EXPLORE("Keşfet", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
    LIBRARY("Kitaplığım", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "nav_library"),
    CLUB("Kulüp", Icons.Rounded.Groups, Icons.Outlined.Groups, "nav_club"),
    LISTS("Listeler", Icons.AutoMirrored.Rounded.FormatListBulleted, Icons.AutoMirrored.Outlined.FormatListBulleted, "nav_lists"),
    PROFILE("Profil", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
}

@Composable
fun KitaplikApp(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    themePalette: AppThemePalette = AppThemePalette.COBALT_PARCHMENT,
    onThemePaletteChange: (AppThemePalette) -> Unit = {},
    pendingShortcutAction: String? = null,
    onConsumeShortcutAction: () -> Unit = {},
) {
    val context = LocalContext.current
    val firebaseAuth = remember(context) {
        try {
            if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
                com.google.firebase.FirebaseApp.initializeApp(context)
            }
            Firebase.auth
        } catch (_: Throwable) {
            null
        }
    }

    var browseCatalogGuest by remember { mutableStateOf(false) }
    var authPromptMessage by remember { mutableStateOf<String?>(null) }

    if (firebaseAuth == null) {
        if (browseCatalogGuest) {
            PublicCatalogHost(
                onRequestSignIn = { msg ->
                    authPromptMessage = msg
                    browseCatalogGuest = false
                },
            )
        } else {
            AuthScreen(
                onAuthSuccess = {},
                statusMessage = authPromptMessage
                    ?: "Oturum servisi bu cihazda başlatılamadı. Kataloğa giriş yapmadan göz atabilirsiniz.",
                onBrowseCatalog = {
                    authPromptMessage = null
                    browseCatalogGuest = true
                },
            )
        }
        return
    }

    var currentUser by remember {
        mutableStateOf<FirebaseUser?>(runCatching { firebaseAuth.currentUser }.getOrNull())
    }

    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = runCatching { auth.currentUser }.getOrNull()
            if (currentUser != null) {
                browseCatalogGuest = false
                authPromptMessage = null
            }
        }
        runCatching { firebaseAuth.addAuthStateListener(listener) }
        onDispose { runCatching { firebaseAuth.removeAuthStateListener(listener) } }
    }

    val user = currentUser
    if (user == null) {
        if (browseCatalogGuest) {
            PublicCatalogHost(
                onRequestSignIn = { msg ->
                    authPromptMessage = msg
                    browseCatalogGuest = false
                },
            )
        } else {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = runCatching { firebaseAuth.currentUser }.getOrNull()
                    browseCatalogGuest = false
                    authPromptMessage = null
                },
                statusMessage = authPromptMessage,
                onBrowseCatalog = {
                    authPromptMessage = null
                    browseCatalogGuest = true
                },
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedKitaplikHost(
                user = user,
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                themePalette = themePalette,
                onThemePaletteChange = onThemePaletteChange,
                pendingShortcutAction = pendingShortcutAction,
                onConsumeShortcutAction = onConsumeShortcutAction,
                onSignedOut = {
                    currentUser = null
                    browseCatalogGuest = false
                },
            )
        }
    }
}

@Composable
private fun PublicCatalogHost(
    onRequestSignIn: (String) -> Unit,
) {
    val context = LocalContext.current
    val isOnline by remember(context) { NetworkMonitor.observeOnlineState(context) }
        .collectAsStateWithLifecycle(initialValue = true)
    val exploreViewModel: ExploreViewModel = viewModel(
        key = "public_explore",
        factory = viewModelFactory {
            initializer { ExploreViewModel() }
        },
    )
    val exploreState by exploreViewModel.uiState.collectAsStateWithLifecycle()
    var selectedBook by remember { mutableStateOf<CatalogBook?>(null) }
    var selectedAuthor by remember { mutableStateOf<String?>(null) }
    var showScanner by remember { mutableStateOf(false) }
    var scannerError by remember { mutableStateOf<String?>(null) }
    val isOverlayOpen = selectedBook != null || selectedAuthor != null || showScanner
    val signInNotice = "Kişisel kitaplığınızı, listelerinizi, alıntılarınızı ve okuma istatistiklerinizi kaydetmek için Google hesabınızla giriş yapın."

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavigationRail && !isOverlayOpen) {
                    Column {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 0.dp,
                        ) {
                            val navColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            KitaplikTab.entries.forEach { tab ->
                                val selected = tab == KitaplikTab.EXPLORE
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        if (tab != KitaplikTab.EXPLORE) {
                                            onRequestSignIn(signInNotice)
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelTr,
                                        )
                                    },
                                    label = { Text(tab.labelTr) },
                                    colors = navColors,
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (useNavigationRail) Modifier.safeDrawingPadding() else Modifier),
            ) {
                if (useNavigationRail && !isOverlayOpen) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                        val railColors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        KitaplikTab.entries.forEach { tab ->
                            val selected = tab == KitaplikTab.EXPLORE
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab != KitaplikTab.EXPLORE) {
                                        onRequestSignIn(signInNotice)
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelTr,
                                    )
                                },
                                label = { Text(tab.labelTr) },
                                colors = railColors,
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (!isOnline) {
                        OfflineStatusBanner()
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        val activeBook = selectedBook
                        val activeAuthor = selectedAuthor
                        when {
                            showScanner -> BarcodeScannerScreen(
                                isLookingUp = exploreState.isLookingUpIsbn,
                                errorText = scannerError,
                                onIsbnDetected = { code ->
                                    scannerError = null
                                    exploreViewModel.lookupIsbn(
                                        isbn = code,
                                        onFound = { foundBook ->
                                            showScanner = false
                                            selectedBook = foundBook
                                        },
                                        onNotFound = { msg -> scannerError = msg },
                                    )
                                },
                                onDismiss = {
                                    showScanner = false
                                    scannerError = null
                                },
                            )

                            activeAuthor != null -> AuthorDetailScreen(
                                authorName = activeAuthor,
                                userBooks = emptyList(),
                                onBack = { selectedAuthor = null },
                                onBookClick = {
                                    selectedAuthor = null
                                    selectedBook = it
                                },
                                onQuickBookmark = { onRequestSignIn(signInNotice) },
                            )

                            activeBook != null -> BookDetailScreen(
                                book = activeBook,
                                userBook = null,
                                currentUserId = "",
                                readingLists = emptyList(),
                                reviewsState = UiState.Success(emptyList()),
                                workMetadata = exploreState.workMetadataCache[activeBook.bookId],
                                onBack = { selectedBook = null },
                                onFetchMetadata = { exploreViewModel.fetchMetadataIfNeeded(activeBook.bookId) },
                                onObserveReviews = {},
                                onSelectStatus = { onRequestSignIn(signInNotice) },
                                onSetRating = { onRequestSignIn(signInNotice) },
                                onToggleFavorite = { onRequestSignIn(signInNotice) },
                                onUpdateProgress = { _, _ -> onRequestSignIn(signInNotice) },
                                onSaveNotes = { onRequestSignIn(signInNotice) },
                                onRemoveFromShelf = { onRequestSignIn(signInNotice) },
                                onToggleBookInList = { onRequestSignIn(signInNotice) },
                                onCreateList = { _, _, _ -> onRequestSignIn(signInNotice) },
                                onSaveReview = { _, _, _ -> onRequestSignIn(signInNotice) },
                                onDeleteReview = { onRequestSignIn(signInNotice) },
                                onAddQuote = { _, _, _ -> onRequestSignIn(signInNotice) },
                                onStartTimer = { onRequestSignIn(signInNotice) },
                                onAuthorClick = { author -> selectedAuthor = author },
                                onAddVocab = { _, _, _, _ -> onRequestSignIn(signInNotice) },
                                onAddToWishlist = { _, _, _ -> onRequestSignIn(signInNotice) },
                            )

                            else -> ExploreScreen(
                                uiState = exploreState,
                                userBooksMap = emptyMap(),
                                onQueryChange = exploreViewModel::onQueryChange,
                                onSubmitSearch = exploreViewModel::submitSearchNow,
                                onClearSearch = exploreViewModel::clearSearch,
                                onSelectCategory = exploreViewModel::selectCategory,
                                onUpdateFilters = exploreViewModel::updateFilters,
                                onResetFilters = exploreViewModel::resetFilters,
                                onOpenScanner = {
                                    scannerError = null
                                    showScanner = true
                                },
                                onRefresh = exploreViewModel::refresh,
                                onLoadMore = exploreViewModel::loadMore,
                                onBookClick = { selectedBook = it },
                                onQuickBookmark = { onRequestSignIn(signInNotice) },
                                onToggleLanguageScope = exploreViewModel::toggleLanguageScope,
                                onSwitchToGlobalSearch = exploreViewModel::switchToGlobalSearch,
                                onOpenManualAdd = { onRequestSignIn(signInNotice) },
                                onSelectPublisher = exploreViewModel::selectPublisher,
                                onClearPublisher = exploreViewModel::clearPublisher,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedKitaplikHost(
    user: FirebaseUser,
    themeMode: AppThemeMode,
    onThemeModeChange: (AppThemeMode) -> Unit,
    themePalette: AppThemePalette = AppThemePalette.COBALT_PARCHMENT,
    onThemePaletteChange: (AppThemePalette) -> Unit = {},
    pendingShortcutAction: String? = null,
    onConsumeShortcutAction: () -> Unit = {},
    onSignedOut: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { createCredentialManagerSafely(context) }
    val snackbarHostState = remember { SnackbarHostState() }
    val databaseId = stringResource(R.string.firestore_database_id)
    val databaseInitResult = remember(databaseId) {
        runCatching {
            FirebaseFirestore.getInstance(databaseId)
        }
    }
    val firestoreDb = databaseInitResult.getOrNull()
    if (firestoreDb == null) {
        AuthScreen(
            onAuthSuccess = {},
            statusMessage = "Veritabanı bağlantısı başlatılamadı. Lütfen tekrar giriş yapın.",
        )
        return
    }

    val exploreViewModel: ExploreViewModel = viewModel(
        key = "explore_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val repo = LibraryRepository(firestoreDb)
                ExploreViewModel(
                    communityCatalogSearcher = { query -> repo.searchCommunityCatalog(query) },
                )
            }
        },
    )

    val libraryViewModel: LibraryViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                LibraryViewModel(
                    repository = LibraryRepository(firestoreDb),
                    currentUserId = user.uid,
                    userDisplayName = user.displayName.orEmpty(),
                    userPhotoUrl = user.photoUrl?.toString(),
                    userEmail = user.email,
                )
            }
        },
    )

    val communityViewModel: CommunityViewModel = viewModel(
        key = "community_${user.uid}",
        factory = viewModelFactory {
            initializer {
                CommunityViewModel(
                    repository = CommunityRepository(firestoreDb),
                    currentUserId = user.uid,
                    fallbackDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Okur",
                )
            }
        },
    )

    val flagshipViewModel: FlagshipViewModel = viewModel(
        key = "flagship_${user.uid}",
        factory = viewModelFactory {
            initializer {
                FlagshipViewModel(
                    repository = FlagshipClubRepository(firestoreDb),
                    catalogRepository = CatalogRepository(),
                    currentUserId = user.uid,
                    fallbackDisplayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Okur",
                )
            }
        },
    )

    val isAdmin = remember(user.email) { isAdminEmail(user.email) }
    val myBanRecord by libraryViewModel.myBanState.collectAsStateWithLifecycle()
    if (myBanRecord != null && !isAdmin) {
        BannedAccountScreen(
            ban = myBanRecord!!,
            onSignOut = {
                signOutUser(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onSignedOut,
                )
            },
        )
        return
    }

    val isOnline by remember(context) { NetworkMonitor.observeOnlineState(context) }
        .collectAsStateWithLifecycle(initialValue = true)
    val exploreState by exploreViewModel.uiState.collectAsStateWithLifecycle()
    val profileState by libraryViewModel.profileState.collectAsStateWithLifecycle()
    val booksState by libraryViewModel.booksState.collectAsStateWithLifecycle()
    val listsState by libraryViewModel.readingListsState.collectAsStateWithLifecycle()
    val myReviewsState by libraryViewModel.myReviewsState.collectAsStateWithLifecycle()
    val quotesState by libraryViewModel.quotesState.collectAsStateWithLifecycle()
    val sessionsState by libraryViewModel.sessionsState.collectAsStateWithLifecycle()
    val readingNotesState by libraryViewModel.readingNotesState.collectAsStateWithLifecycle()
    val vocabularyState by libraryViewModel.vocabularyState.collectAsStateWithLifecycle()
    val wishlistState by libraryViewModel.wishlistState.collectAsStateWithLifecycle()
    val activeBookReviewsState by libraryViewModel.activeBookReviewsState.collectAsStateWithLifecycle()
    val clubProfilesState by libraryViewModel.clubProfilesState.collectAsStateWithLifecycle()
    val clubActivitiesState by libraryViewModel.clubActivitiesState.collectAsStateWithLifecycle()
    val bookRecommendationsState by libraryViewModel.bookRecommendationsState.collectAsStateWithLifecycle()
    val friendshipsState by communityViewModel.friendshipsState.collectAsStateWithLifecycle()
    val friendsState by communityViewModel.friendsState.collectAsStateWithLifecycle()
    val buddyReadsState by communityViewModel.buddyReadsState.collectAsStateWithLifecycle()
    val duelsState by communityViewModel.duelsState.collectAsStateWithLifecycle()
    val spotlightState by communityViewModel.spotlightState.collectAsStateWithLifecycle()
    val activeBuddyNotesState by communityViewModel.activeBuddyNotesState.collectAsStateWithLifecycle()
    val pollsState by flagshipViewModel.pollsState.collectAsStateWithLifecycle()
    val marathonsState by flagshipViewModel.marathonsState.collectAsStateWithLifecycle()
    val blindPacksState by flagshipViewModel.blindPacksState.collectAsStateWithLifecycle()
    val clubQuotesState by flagshipViewModel.clubQuotesState.collectAsStateWithLifecycle()
    val discussionsState by flagshipViewModel.discussionsState.collectAsStateWithLifecycle()
    val activeDiscussionReplies by flagshipViewModel.activeDiscussionReplies.collectAsStateWithLifecycle()
    val isRecoveringCovers by flagshipViewModel.isRecoveringCovers.collectAsStateWithLifecycle()

    val themePrefs = remember(context) { ThemePreferences(context) }
    val reminderSettings by themePrefs.reminderSettings.collectAsStateWithLifecycle(initialValue = ReminderSettings())
    val lastCelebratedMilestone by themePrefs.lastCelebratedMilestone.collectAsStateWithLifecycle(initialValue = 0)
    val onboardingCompletedLocal by themePrefs.onboardingCompletedLocal.collectAsStateWithLifecycle(initialValue = true)
    val isBookshelfView by themePrefs.bookshelfViewMode.collectAsStateWithLifecycle(initialValue = false)
    val bookshelfStyle by themePrefs.bookshelfStyle.collectAsStateWithLifecycle(initialValue = BookshelfStyle.OAK_WOOD)
    val quoteWidgetSourceMode by themePrefs.quoteWidgetSourceMode.collectAsStateWithLifecycle(initialValue = QuoteWidgetSourceMode.MIXED)
    val quoteWidgetVisualStyle by themePrefs.quoteWidgetVisualStyle.collectAsStateWithLifecycle(initialValue = QuoteWidgetVisualStyle.MIDNIGHT_COBALT)

    LaunchedEffect(libraryViewModel) {
        libraryViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(communityViewModel) {
        communityViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }
    LaunchedEffect(flagshipViewModel) {
        flagshipViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val currentProfile = (profileState as? UiState.Success)?.data
    val userBooksList = (booksState as? UiState.Success)?.data.orEmpty()
    val userBooksMap = remember(userBooksList) {
        userBooksList.associateBy { it.bookId.ifBlank { it.id } }
    }
    val readingLists = (listsState as? UiState.Success)?.data.orEmpty()
    val quotesList = (quotesState as? UiState.Success)?.data.orEmpty()
    val quotesCount = quotesList.size
    val vocabList = (vocabularyState as? UiState.Success)?.data.orEmpty()
    val vocabCount = vocabList.size
    val wishlistItems = (wishlistState as? UiState.Success)?.data.orEmpty()
    val wishlistCount = wishlistItems.count { !it.purchased }
    val sessionsList = (sessionsState as? UiState.Success)?.data.orEmpty()
    val allPageNotes = (readingNotesState as? UiState.Success)?.data.orEmpty()
    val clubProfiles = (clubProfilesState as? UiState.Success)?.data.orEmpty()
    val friendshipsList = (friendshipsState as? UiState.Success)?.data.orEmpty()
    val friendsList = (friendsState as? UiState.Success)?.data.orEmpty()
    val incomingFriendRequests = remember(friendshipsList, user.uid) {
        friendshipsList.filter { it.isIncomingFor(user.uid) }
    }
    val outgoingFriendRequests = remember(friendshipsList, user.uid) {
        friendshipsList.filter { it.isOutgoingFor(user.uid) }
    }
    val acceptedFriendUids = remember(friendsList) {
        friendsList.map { it.friendUid }.toSet()
    }
    val friendClubProfiles = remember(clubProfiles, acceptedFriendUids) {
        clubProfiles.filter { it.userId in acceptedFriendUids }
    }
    val buddyReadsList = (buddyReadsState as? UiState.Success)?.data.orEmpty()
    val duelsList = (duelsState as? UiState.Success)?.data.orEmpty()
    val currentSpotlight = (spotlightState as? UiState.Success)?.data
    val pollsList = (pollsState as? UiState.Success)?.data.orEmpty()
    val marathonsList = (marathonsState as? UiState.Success)?.data.orEmpty()
    val blindPacksList = (blindPacksState as? UiState.Success)?.data.orEmpty()
    val clubQuotesList = (clubQuotesState as? UiState.Success)?.data.orEmpty()
    val friendScopedClubQuotes = remember(clubQuotesList, acceptedFriendUids, user.uid) {
        clubQuotesList.filter { it.userId in acceptedFriendUids || it.userId == user.uid || it.isOfficialCurated }
    }
    val discussionsList = (discussionsState as? UiState.Success)?.data.orEmpty()
    val baseDailyPageGoal = (currentProfile?.dailyPageGoal ?: 25L).toInt().coerceIn(1, 1000)
    val baseDailyMinuteGoal = (currentProfile?.dailyMinuteGoal ?: 20L).toInt().coerceIn(1, 600)
    val dailyPageGoal = if (isTodayWeekend() && (currentProfile?.weekendPageGoal ?: 0L) > 0L) {
        currentProfile!!.weekendPageGoal!!.toInt().coerceIn(1, 1000)
    } else {
        baseDailyPageGoal
    }
    val dailyMinuteGoal = if (isTodayWeekend() && (currentProfile?.weekendMinuteGoal ?: 0L) > 0L) {
        currentProfile!!.weekendMinuteGoal!!.toInt().coerceIn(1, 600)
    } else {
        baseDailyMinuteGoal
    }

    val streakShieldStatus = remember(currentProfile, sessionsList, dailyPageGoal, dailyMinuteGoal) {
        computeStreakShieldStatus(
            profile = currentProfile,
            sessions = sessionsList,
            dailyPageGoal = dailyPageGoal,
            dailyMinuteGoal = dailyMinuteGoal,
        )
    }
    val readingStats = remember(sessionsList, userBooksList, dailyPageGoal, dailyMinuteGoal, streakShieldStatus.shieldedDates) {
        computeReadingStats(
            sessions = sessionsList,
            books = userBooksList,
            dailyPageGoal = dailyPageGoal,
            dailyMinuteGoal = dailyMinuteGoal,
            shieldedDates = streakShieldStatus.shieldedDates,
        )
    }
    val readerDna = remember(userBooksList) { computeReaderDna(userBooksList) }
    val monthlyBingo = remember(userBooksList, sessionsList, quotesList, readingStats) {
        computeMonthlyBingo(userBooksList, sessionsList, quotesList, readingStats)
    }
    val myInviteCode = remember(user.uid) { generateInviteCode(user.uid) }
    val myDuelWins = remember(duelsList, user.uid) {
        duelsList.count { it.status == "completed" && it.winnerUid == user.uid }
    }
    val recentFinishedTitles = remember(userBooksList) {
        userBooksList
            .filter { it.readingStatus == ReadingStatus.READ }
            .sortedByDescending { it.finishedDate ?: "" }
            .map { it.title }
            .take(4)
    }
    val readerDisplayName = currentProfile?.displayName
        ?.takeIf { it.isNotBlank() }
        ?: user.displayName?.takeIf { it.isNotBlank() }
        ?: "Okur"

    var celebrationMilestone by remember { mutableStateOf<Pair<StreakMilestone, Boolean>?>(null) }

    // Sync public zero-PII Reading Club profile whenever streak, pages, DNA, duels, or goals update
    LaunchedEffect(
        readerDisplayName,
        readingStats.currentStreak,
        readingStats.longestStreak,
        readingStats.monthlyPages,
        readingStats.monthlyBooks,
        readingStats.yearlyBooks,
        readingStats.totalSessionPages,
        dailyPageGoal,
        dailyMinuteGoal,
        myInviteCode,
        readerDna.personaTitleTr,
        myDuelWins,
        monthlyBingo.completedCellsCount,
        recentFinishedTitles,
        booksState is UiState.Success,
        sessionsState is UiState.Success,
    ) {
        if (booksState is UiState.Success && sessionsState is UiState.Success) {
            libraryViewModel.syncClubProfile(
                stats = readingStats,
                dailyPageGoal = dailyPageGoal,
                dailyMinuteGoal = dailyMinuteGoal,
                inviteCode = myInviteCode,
                readerPersona = readerDna.personaTitleTr,
                topMoods = readerDna.entries.take(4).map { it.mood.key },
                recentFinishedTitles = recentFinishedTitles,
                duelWins = myDuelWins,
                bingoCompletedCount = monthlyBingo.completedCellsCount,
            )
        }
    }

    // Auto-sync active 7-day reading duels whenever sessions or duels change
    LaunchedEffect(duelsList, sessionsList) {
        if (duelsList.isNotEmpty()) {
            communityViewModel.syncActiveDuelsWithSessions(duelsList, sessionsList)
        }
    }

    // Auto-sync active club reading marathons
    LaunchedEffect(marathonsList, sessionsList, readerDisplayName) {
        if (marathonsList.isNotEmpty()) {
            flagshipViewModel.syncActiveMarathons(marathonsList, sessionsList, readerDisplayName)
        }
    }

    // Observe replies for the latest open weekly club discussion
    val latestDiscussionId = remember(discussionsList) {
        discussionsList.firstOrNull { it.status == "open" }?.id ?: discussionsList.firstOrNull()?.id
    }
    LaunchedEffect(latestDiscussionId) {
        if (!latestDiscussionId.isNullOrBlank()) {
            flagshipViewModel.observeDiscussionReplies(latestDiscussionId)
        }
    }

    val xpSummary = remember(
        userBooksList,
        sessionsList,
        quotesCount,
        myDuelWins,
        monthlyBingo.completedCellsCount,
        readingStats.longestStreak,
    ) {
        computeXpAndRank(
            books = userBooksList,
            sessions = sessionsList,
            quotesCount = quotesCount,
            duelWins = myDuelWins,
            bingoCompletedCells = monthlyBingo.completedCellsCount,
            longestStreak = readingStats.longestStreak,
        )
    }

    // Sync endless Quote of the Day Home Screen Widget (Personal + Friends + Official Curated + 156 Shuffled Classics)
    LaunchedEffect(quotesList, friendScopedClubQuotes, user.uid, quoteWidgetSourceMode, quoteWidgetVisualStyle) {
        NytheronQuoteWidgetProvider.saveQuotesSnapshot(
            context = context,
            quotes = quotesList,
            clubQuotes = friendScopedClubQuotes,
            userSeed = user.uid,
            sourceMode = quoteWidgetSourceMode,
            visualStyle = quoteWidgetVisualStyle,
        )
        NytheronQuoteWidgetProvider.updateAllWidgets(context)
    }

    // Sync Current Active Book Widget
    LaunchedEffect(userBooksList) {
        val activeBook = userBooksList.firstOrNull { it.readingStatus == ReadingStatus.READING }
        if (activeBook != null) {
            NytheronCurrentBookWidgetProvider.saveSnapshot(
                context = context,
                title = activeBook.title,
                author = activeBook.author,
                currentPage = activeBook.currentPage.toInt(),
                totalPages = (activeBook.pageCount ?: 0L).toInt(),
            )
        } else {
            NytheronCurrentBookWidgetProvider.saveSnapshot(context, "", "", 0, 0)
        }
        NytheronCurrentBookWidgetProvider.updateAllWidgets(context)
    }

    // Sync Weekly Momentum & XP Rank Widget
    LaunchedEffect(
        xpSummary.rank.titleTr,
        xpSummary.totalXp,
        readingStats.monthlyPages,
        readingStats.yearlyBooks,
        readingStats.dailyActivityMap,
    ) {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val last7Active = (6 downTo 0).map { offset ->
            val dayCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            val iso = isoFmt.format(dayCal.time)
            (readingStats.dailyActivityMap[iso]?.first ?: 0) > 0 || (readingStats.dailyActivityMap[iso]?.second ?: 0) > 0
        }
        NytheronWeeklyRankWidgetProvider.saveSnapshot(
            context = context,
            rankTitle = xpSummary.rank.titleTr,
            totalXp = xpSummary.totalXp,
            monthlyPages = readingStats.monthlyPages,
            yearlyBooks = readingStats.yearlyBooks,
            last7DaysActive = last7Active,
        )
        NytheronWeeklyRankWidgetProvider.updateAllWidgets(context)
    }

    // Persist live streak snapshot & refresh Streak + Quick Log Widgets
    LaunchedEffect(
        readingStats.currentStreak,
        readingStats.longestStreak,
        readingStats.todayPages,
        readingStats.todayMinutes,
        readingStats.todayGoalCompleted,
        dailyPageGoal,
        dailyMinuteGoal,
    ) {
        val badge = StreakMilestone.highestUnlocked(readingStats.currentStreak)?.badgeShortTr.orEmpty()
        ReadingReminderScheduler.saveLiveStreakSnapshot(
            context = context,
            snapshot = StreakWidgetSnapshot(
                currentStreak = readingStats.currentStreak,
                longestStreak = readingStats.longestStreak,
                todayPages = readingStats.todayPages,
                dailyPageGoal = dailyPageGoal,
                todayMinutes = readingStats.todayMinutes,
                dailyMinuteGoal = dailyMinuteGoal,
                todayGoalCompleted = readingStats.todayGoalCompleted,
                milestoneBadge = badge,
                isLegendary = readingStats.currentStreak >= 1000,
                lastSyncedDateIso = ReadingReminderScheduler.todayIso(),
            ),
        )
        NytheronStreakWidgetProvider.updateAllWidgets(context)
        NytheronQuickLogWidgetProvider.saveSnapshot(
            context = context,
            todayPages = readingStats.todayPages,
            dailyGoalPages = dailyPageGoal,
        )
        NytheronQuickLogWidgetProvider.updateAllWidgets(context)
    }

    // Automatically celebrate newly reached milestone (10, 50, 100, 200..1000 days -> LEGENDARY)
    LaunchedEffect(readingStats.currentStreak, lastCelebratedMilestone) {
        val highestNumeric = StreakMilestone.numericMilestones.lastOrNull { readingStats.currentStreak >= it.days }
        if (highestNumeric != null && highestNumeric.days > lastCelebratedMilestone) {
            // At 1000 days, show DAYS_1000 first; closing it seamlessly launches LEGENDARY!
            celebrationMilestone = highestNumeric to false
            themePrefs.setLastCelebratedMilestone(highestNumeric.days)
            libraryViewModel.postStreakMilestoneToClub(
                if (highestNumeric == StreakMilestone.DAYS_1000) StreakMilestone.LEGENDARY else highestNumeric
            )
        }
    }

    var currentTab by remember { mutableStateOf(KitaplikTab.EXPLORE) }
    var selectedBook by remember { mutableStateOf<CatalogBook?>(null) }
    var selectedAuthor by remember { mutableStateOf<String?>(null) }
    var selectedListId by remember { mutableStateOf<String?>(null) }
    var selectedFriendProfile by remember { mutableStateOf<ClubProfile?>(null) }
    var selectedBuddyReadId by remember { mutableStateOf<String?>(null) }
    var showScanner by remember { mutableStateOf(false) }
    var scannerError by remember { mutableStateOf<String?>(null) }
    var showQuotes by remember { mutableStateOf(false) }
    var showVocabulary by remember { mutableStateOf(false) }
    var showWishlist by remember { mutableStateOf(false) }
    var showAnnualSummary by remember { mutableStateOf(false) }
    var showReadingAnalytics by remember { mutableStateOf(false) }
    var showDailyCheckIn by remember { mutableStateOf(false) }
    var showAdminPanel by remember { mutableStateOf(false) }
    var showManualBookDialog by remember { mutableStateOf(false) }
    var manualBookInitialTitle by remember { mutableStateOf("") }
    var timerBook by remember { mutableStateOf<CatalogBook?>(null) }
    var onboardingDismissedThisSession by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var blindPackTargetBook by remember { mutableStateOf<CatalogBook?>(null) }
    var blindPackTargetRecipient by remember { mutableStateOf<ClubProfile?>(null) }

    val selectedList: ReadingList? = selectedListId?.let { id -> readingLists.firstOrNull { it.id == id } }
    val selectedBuddyRead = selectedBuddyReadId?.let { id -> buddyReadsList.firstOrNull { it.id == id } }

    // Handle App Shortcuts & Quick Log Widget deep-links
    LaunchedEffect(pendingShortcutAction, userBooksList) {
        when (pendingShortcutAction) {
            "daily_checkin" -> {
                showDailyCheckIn = true
                onConsumeShortcutAction()
            }
            "timer" -> {
                val active = userBooksList.firstOrNull { it.readingStatus == ReadingStatus.READING }
                    ?: userBooksList.firstOrNull()
                if (active != null) {
                    timerBook = active.toCatalogBook()
                } else {
                    currentTab = KitaplikTab.LIBRARY
                }
                onConsumeShortcutAction()
            }
            "scanner" -> {
                scannerError = null
                showScanner = true
                onConsumeShortcutAction()
            }
            "quotes" -> {
                showQuotes = true
                onConsumeShortcutAction()
            }
        }
    }

    LaunchedEffect(selectedBuddyReadId) {
        val id = selectedBuddyReadId
        if (id != null) {
            communityViewModel.observeBuddyNotes(id)
        } else {
            communityViewModel.clearActiveBuddyNotes()
        }
    }

    val isOverlayOpen = selectedBook != null || selectedAuthor != null || selectedList != null ||
        selectedFriendProfile != null || selectedBuddyRead != null ||
        showScanner || showQuotes || showVocabulary || showWishlist || showAnnualSummary ||
        showReadingAnalytics || (showAdminPanel && isAdmin) || timerBook != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavigationRail && !isOverlayOpen) {
                    Column {
                        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 0.dp,
                        ) {
                            val navColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            KitaplikTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelTr,
                                        )
                                    },
                                    label = { Text(tab.labelTr) },
                                    colors = navColors,
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .then(if (useNavigationRail) Modifier.safeDrawingPadding() else Modifier),
            ) {
                if (useNavigationRail && !isOverlayOpen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
                        val railColors = NavigationRailItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        KitaplikTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelTr,
                                    )
                                },
                                label = { Text(tab.labelTr) },
                                colors = railColors,
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (!isOnline) {
                        OfflineStatusBanner()
                    }
                    if (!isOverlayOpen && currentTab == KitaplikTab.EXPLORE && streakShieldStatus.canRescueNow) {
                        StreakShieldRescueBanner(
                            status = streakShieldStatus,
                            onUseShield = { missedDate ->
                                communityViewModel.useManualStreakShield(missedDate, currentProfile)
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        val activeTimerBook = timerBook
                        val activeSelectedBook = selectedBook
                        val activeAuthor = selectedAuthor
                        val activeFriendProfile = selectedFriendProfile
                        when {
                            activeTimerBook != null -> {
                                ReadingTimerScreen(
                                    book = activeTimerBook,
                                    userBook = userBooksMap[activeTimerBook.bookId],
                                    onBack = { timerBook = null },
                                    onSaveSession = { durationSec, newPage, delta ->
                                        libraryViewModel.logReadingSession(
                                            book = activeTimerBook,
                                            durationSeconds = durationSec,
                                            newCurrentPage = newPage,
                                            pagesReadOverride = delta,
                                        )
                                    },
                                )
                            }

                            showScanner -> {
                                BarcodeScannerScreen(
                                    isLookingUp = exploreState.isLookingUpIsbn,
                                    errorText = scannerError,
                                    onIsbnDetected = { code ->
                                        scannerError = null
                                        exploreViewModel.lookupIsbn(
                                            isbn = code,
                                            onFound = { foundBook ->
                                                showScanner = false
                                                selectedBook = foundBook
                                            },
                                            onNotFound = { msg ->
                                                scannerError = msg
                                            },
                                        )
                                    },
                                    onDismiss = {
                                        showScanner = false
                                        scannerError = null
                                    },
                                )
                            }

                            showQuotes -> {
                                QuotesScreen(
                                    quotesState = quotesState,
                                    onBack = { showQuotes = false },
                                    onChangeTheme = libraryViewModel::updateQuoteTheme,
                                    onDeleteQuote = libraryViewModel::deleteQuote,
                                    onOpenBook = { book ->
                                        showQuotes = false
                                        selectedBook = book
                                    },
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    readerName = readerDisplayName,
                                    userSeed = user.uid,
                                    onToggleFavorite = flagshipViewModel::toggleQuoteFavorite,
                                    onSaveStudio = flagshipViewModel::updateQuoteStudio,
                                    onShareToClub = { q ->
                                        flagshipViewModel.shareQuoteToClub(
                                            myName = readerDisplayName,
                                            bookId = q.bookId,
                                            bookTitle = q.bookTitle,
                                            bookAuthor = q.bookAuthor,
                                            text = q.text,
                                            themeKey = q.themeKey,
                                            highlightText = q.highlightText,
                                            highlightColorKey = q.highlightColorKey,
                                        )
                                    },
                                    onSaveClassicToMine = { classic ->
                                        val book = CatalogBook(
                                            bookId = sanitizeBookId("classic_${classic.bookTitle}_${classic.bookAuthor}"),
                                            workKey = "/works/${sanitizeBookId(classic.bookTitle)}",
                                            title = classic.bookTitle,
                                            author = classic.bookAuthor,
                                        )
                                        libraryViewModel.addQuote(book, classic.text, null, QuoteThemeKey.NIGHT)
                                    },
                                )
                            }

                            showVocabulary -> {
                                VocabularyScreen(
                                    vocabularyState = vocabularyState,
                                    onBack = { showVocabulary = false },
                                    onAddWord = { word, meaning, example, bookTitle, page ->
                                        libraryViewModel.addVocabEntry(
                                            word = word,
                                            meaning = meaning,
                                            exampleSentence = example,
                                            bookId = null,
                                            bookTitle = bookTitle,
                                            pageNumber = page,
                                        )
                                    },
                                    onDeleteWord = libraryViewModel::deleteVocabEntry,
                                )
                            }

                            showWishlist -> {
                                WishlistScreen(
                                    wishlistState = wishlistState,
                                    onBack = { showWishlist = false },
                                    onAddItem = { title, author, priority, priceTry, storeNote ->
                                        libraryViewModel.addWishlistItem(
                                            title = title,
                                            author = author,
                                            bookId = null,
                                            coverUrl = null,
                                            priority = priority,
                                            priceTry = priceTry,
                                            storeNote = storeNote,
                                        )
                                    },
                                    onTogglePurchased = libraryViewModel::toggleWishlistPurchased,
                                    onMoveToShelf = { book ->
                                        libraryViewModel.setBookStatus(book, ReadingStatus.WANT_TO_READ)
                                    },
                                    onDeleteItem = libraryViewModel::deleteWishlistItem,
                                )
                            }

                            showAnnualSummary -> {
                                ReadingYearSummaryScreen(
                                    books = userBooksList,
                                    sessions = sessionsList,
                                    readerName = readerDisplayName,
                                    onBack = { showAnnualSummary = false },
                                    onOpenBook = { book ->
                                        showAnnualSummary = false
                                        selectedBook = book
                                    },
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            }

                            showReadingAnalytics -> {
                                ReadingAnalyticsScreen(
                                    stats = readingStats,
                                    books = userBooksList,
                                    readerName = readerDisplayName,
                                    dailyPageGoal = dailyPageGoal,
                                    dailyMinuteGoal = dailyMinuteGoal,
                                    onUpdateDailyGoals = libraryViewModel::updateDailyGoals,
                                    onOpenDailyCheckIn = { showDailyCheckIn = true },
                                    onPreviewMilestone = { milestone ->
                                        val unlocked = readingStats.currentStreak >= milestone.days ||
                                            readingStats.longestStreak >= milestone.days
                                        if (unlocked || isAdmin) {
                                            celebrationMilestone = milestone to !unlocked
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (milestone.isFinalLegendary) {
                                                        "LEGENDARY son zirve animasyonu 1000 günlük seriyi tamamladığında açılır!"
                                                    } else {
                                                        "Bu özel animasyon ${milestone.days} gün seriye ulaştığında açılır!"
                                                    }
                                                )
                                            }
                                        }
                                    },
                                    canPreviewLockedMilestones = isAdmin,
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    sessions = sessionsList,
                                    quotes = quotesList,
                                    streakShieldStatus = streakShieldStatus,
                                    onUseStreakShield = { missedDate ->
                                        communityViewModel.useManualStreakShield(missedDate, currentProfile)
                                    },
                                    onOpenBook = { book ->
                                        showReadingAnalytics = false
                                        selectedBook = book
                                    },
                                    wishlist = wishlistItems,
                                    weekendPageGoal = currentProfile?.weekendPageGoal?.toInt(),
                                    weekendMinuteGoal = currentProfile?.weekendMinuteGoal?.toInt(),
                                    onUpdateWeekendGoals = flagshipViewModel::updateWeekendGoals,
                                    pinnedTrophyId = currentProfile?.pinnedTrophyId,
                                    onPinTrophy = flagshipViewModel::pinTrophy,
                                    duelWinsCount = myDuelWins,
                                    onBack = { showReadingAnalytics = false },
                                )
                            }

                            selectedBuddyRead != null -> {
                                BuddyReadDetailScreen(
                                    buddyRead = selectedBuddyRead,
                                    currentUserId = user.uid,
                                    notesState = activeBuddyNotesState,
                                    onBack = { selectedBuddyReadId = null },
                                    onUpdateMyPage = { page ->
                                        communityViewModel.updateBuddyReadPage(selectedBuddyRead, page)
                                    },
                                    onAddNote = { page, text ->
                                        communityViewModel.postBuddyReadNote(
                                            buddyRead = selectedBuddyRead,
                                            authorName = readerDisplayName,
                                            pageNumber = page,
                                            text = text,
                                        )
                                    },
                                    onDeleteBuddyRead = {
                                        communityViewModel.deleteBuddyRead(selectedBuddyRead.id)
                                        selectedBuddyReadId = null
                                    },
                                    isAdmin = isAdmin,
                                    onDeleteNote = { noteId ->
                                        communityViewModel.deleteBuddyReadNote(selectedBuddyRead.id, noteId)
                                    },
                                )
                            }

                            activeFriendProfile != null -> {
                                val isAlreadyFriend = friendsList.any { it.friendUid == activeFriendProfile.userId }
                                FriendProfileScreen(
                                    profile = activeFriendProfile,
                                    currentUserId = user.uid,
                                    isFriend = isAlreadyFriend,
                                    myBooks = userBooksList,
                                    onBack = { selectedFriendProfile = null },
                                    onToggleFriend = {
                                        if (isAlreadyFriend) {
                                            communityViewModel.removeFriend(
                                                activeFriendProfile.userId,
                                                activeFriendProfile.displayName,
                                            )
                                            selectedFriendProfile = null
                                        } else {
                                            val code = activeFriendProfile.inviteCode
                                                ?: generateInviteCode(activeFriendProfile.userId)
                                            communityViewModel.sendFriendRequestByCode(
                                                rawCode = code,
                                                myDisplayName = readerDisplayName,
                                                myInviteCode = myInviteCode,
                                                myPhotoUrl = currentProfile?.photoUrl ?: user.photoUrl?.toString(),
                                                cachedClubProfiles = clubProfiles,
                                            )
                                        }
                                    },
                                    onStartDuel = {
                                        communityViewModel.startReadingDuel(
                                            myName = readerDisplayName,
                                            opponentUid = activeFriendProfile.userId,
                                            opponentName = activeFriendProfile.displayName,
                                        )
                                    },
                                    onStartBuddyRead = { book ->
                                        val initialPage = userBooksMap[book.bookId]?.currentPage?.toInt() ?: 0
                                        communityViewModel.startBuddyRead(
                                            myName = readerDisplayName,
                                            partnerUid = activeFriendProfile.userId,
                                            partnerName = activeFriendProfile.displayName,
                                            book = book,
                                            initialPage = initialPage,
                                            onCreated = { newId ->
                                                selectedFriendProfile = null
                                                selectedBuddyReadId = newId
                                            },
                                        )
                                    },
                                    onInspectUnlockedMilestone = { milestone ->
                                        val myUnlocked = readingStats.currentStreak >= milestone.days ||
                                            readingStats.longestStreak >= milestone.days
                                        if (myUnlocked || isAdmin) {
                                            celebrationMilestone = milestone to !myUnlocked
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Bu rozeti ${milestone.days} gün seriye ulaştığında kendi animasyonuyla açabilirsin!"
                                                )
                                            }
                                        }
                                    },
                                    onOpenSendBlindPack = {
                                        val suggested = userBooksList.firstOrNull { it.readingStatus == ReadingStatus.READ }
                                            ?: userBooksList.firstOrNull()
                                        if (suggested != null) {
                                            blindPackTargetRecipient = activeFriendProfile
                                            blindPackTargetBook = suggested.toCatalogBook()
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Kör kitap paketi göndermek için önce kitaplığına bir kitap ekle!")
                                            }
                                        }
                                    },
                                )
                            }

                            activeAuthor != null -> {
                                AuthorDetailScreen(
                                    authorName = activeAuthor,
                                    userBooks = userBooksList,
                                    onBack = { selectedAuthor = null },
                                    onBookClick = { book ->
                                        selectedAuthor = null
                                        selectedBook = book
                                    },
                                    onQuickBookmark = { book ->
                                        val existing = userBooksMap[book.bookId]
                                        if (existing == null) {
                                            libraryViewModel.setBookStatus(book, ReadingStatus.WANT_TO_READ)
                                        } else {
                                            selectedAuthor = null
                                            selectedBook = book
                                        }
                                    },
                                )
                            }

                            activeSelectedBook != null -> {
                                val cleanBookId = sanitizeBookId(activeSelectedBook.bookId)
                                val bookPageNotes = remember(allPageNotes, cleanBookId) {
                                    allPageNotes.filter { it.bookId == cleanBookId }
                                }
                                BookDetailScreen(
                                    book = activeSelectedBook,
                                    userBook = userBooksMap[cleanBookId] ?: userBooksMap[activeSelectedBook.bookId],
                                    currentUserId = user.uid,
                                    readingLists = readingLists,
                                    reviewsState = activeBookReviewsState,
                                    workMetadata = exploreState.workMetadataCache[activeSelectedBook.bookId],
                                    onBack = { selectedBook = null },
                                    onFetchMetadata = { exploreViewModel.fetchMetadataIfNeeded(activeSelectedBook.bookId) },
                                    onObserveReviews = { libraryViewModel.observeReviewsForBook(activeSelectedBook.bookId) },
                                    onSelectStatus = { status -> libraryViewModel.setBookStatus(activeSelectedBook, status) },
                                    onSetRating = { rating -> libraryViewModel.setBookRating(activeSelectedBook, rating) },
                                    onToggleFavorite = { libraryViewModel.toggleFavorite(activeSelectedBook) },
                                    onUpdateProgress = { cur, tot -> libraryViewModel.updateProgress(activeSelectedBook.bookId, cur, tot) },
                                    onSaveNotes = { notes -> libraryViewModel.saveNotes(activeSelectedBook.bookId, notes) },
                                    onRemoveFromShelf = {
                                        libraryViewModel.removeBook(activeSelectedBook.bookId)
                                    },
                                    onToggleBookInList = { list -> libraryViewModel.toggleBookInList(list, activeSelectedBook) },
                                    onCreateList = { name, desc, color -> libraryViewModel.createList(name, desc, color) },
                                    onSaveReview = { rating, comment, spoiler ->
                                        libraryViewModel.saveReview(activeSelectedBook, rating, comment, spoiler)
                                    },
                                    onDeleteReview = { reviewId -> libraryViewModel.deleteReview(reviewId) },
                                    onAddQuote = { text, page, theme ->
                                        libraryViewModel.addQuote(activeSelectedBook, text, page, theme)
                                    },
                                    onStartTimer = { timerBook = activeSelectedBook },
                                    allUserBooks = userBooksList,
                                    pageNotes = bookPageNotes,
                                    readingStats = readingStats,
                                    dailyPageGoal = dailyPageGoal,
                                    onAuthorClick = { author -> selectedAuthor = author },
                                    onOpenBook = { sibling -> selectedBook = sibling },
                                    onUpdateSubRatings = { pacing, plot, style ->
                                        libraryViewModel.updateBookSubRatings(activeSelectedBook, pacing, plot, style)
                                    },
                                    onUpdateDatesAndReread = { start, finish, reread ->
                                        libraryViewModel.updateBookDatesAndReread(activeSelectedBook.bookId, start, finish, reread)
                                    },
                                    onUpdateSeries = { seriesName, seriesOrder ->
                                        libraryViewModel.updateBookSeries(activeSelectedBook.bookId, seriesName, seriesOrder)
                                    },
                                    onAddPageNote = { text, page ->
                                        libraryViewModel.addReadingNote(activeSelectedBook, text, page)
                                    },
                                    onDeletePageNote = libraryViewModel::deleteReadingNote,
                                    onAddVocab = { word, meaning, example, page ->
                                        libraryViewModel.addVocabEntry(
                                            word = word,
                                            meaning = meaning,
                                            exampleSentence = example,
                                            bookId = activeSelectedBook.bookId,
                                            bookTitle = activeSelectedBook.title,
                                            pageNumber = page,
                                        )
                                    },
                                    onAddToWishlist = { priority, priceTry, storeNote ->
                                        libraryViewModel.addWishlistItem(
                                            title = activeSelectedBook.title,
                                            author = activeSelectedBook.author,
                                            bookId = activeSelectedBook.bookId,
                                            coverUrl = activeSelectedBook.coverUrl,
                                            priority = priority,
                                            priceTry = priceTry,
                                            storeNote = storeNote,
                                        )
                                    },
                                    clubMembers = friendClubProfiles,
                                    onChangeCover = { newUrl ->
                                        libraryViewModel.updateBookCover(activeSelectedBook, newUrl)
                                        selectedBook = activeSelectedBook.copy(coverUrl = newUrl, thumbnailUrl = newUrl)
                                    },
                                    onRecommendBook = { toUid, toName, message ->
                                        libraryViewModel.sendBookRecommendation(
                                            toUserId = toUid,
                                            toUserName = toName,
                                            book = activeSelectedBook,
                                            message = message,
                                        )
                                    },
                                    onUpdateMoodTags = { moods ->
                                        communityViewModel.updateBookMoodTags(activeSelectedBook.bookId, moods)
                                    },
                                    onStartBuddyRead = { partnerUid, partnerName ->
                                        val curPage = (userBooksMap[cleanBookId] ?: userBooksMap[activeSelectedBook.bookId])
                                            ?.currentPage?.toInt() ?: 0
                                        communityViewModel.startBuddyRead(
                                            myName = readerDisplayName,
                                            partnerUid = partnerUid,
                                            partnerName = partnerName,
                                            book = activeSelectedBook,
                                            initialPage = curPage,
                                            onCreated = { newId ->
                                                selectedBook = null
                                                selectedBuddyReadId = newId
                                            },
                                        )
                                    },
                                    isRecoveringCover = isRecoveringCovers,
                                    onAutoRecoverCover = {
                                        val ub = userBooksMap[cleanBookId] ?: userBooksMap[activeSelectedBook.bookId]
                                        if (ub != null) {
                                            flagshipViewModel.recoverSingleBookCover(ub)
                                        }
                                    },
                                    onSaveCustomLocalCover = { localPath ->
                                        flagshipViewModel.saveCustomLocalCover(activeSelectedBook.bookId, localPath)
                                    },
                                    onUpdateBookPrice = { price ->
                                        flagshipViewModel.updateBookPrice(activeSelectedBook.bookId, price)
                                    },
                                    onSaveBookCharacters = { entries ->
                                        flagshipViewModel.saveBookCharacters(activeSelectedBook.bookId, entries)
                                    },
                                    onOpenSendBlindPack = {
                                        blindPackTargetRecipient = null
                                        blindPackTargetBook = activeSelectedBook
                                    },
                                    onSetHalfStarRating = { halfSteps ->
                                        libraryViewModel.setBookHalfStarRating(activeSelectedBook, halfSteps)
                                    },
                                    bookQuotes = remember(quotesList, cleanBookId, activeSelectedBook.bookId) {
                                        quotesList.filter { q ->
                                            q.bookId == cleanBookId || q.bookId == activeSelectedBook.bookId
                                        }
                                    },
                                    isAdmin = isAdmin,
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )
                            }

                            showAdminPanel && isAdmin -> {
                                val adminViewModel: AdminViewModel = viewModel(
                                    key = "admin_${user.uid}",
                                    factory = viewModelFactory {
                                        initializer {
                                            AdminViewModel(LibraryRepository(firestoreDb))
                                        }
                                    },
                                )
                                val adminState by adminViewModel.uiState.collectAsStateWithLifecycle()
                                LaunchedEffect(adminViewModel) {
                                    adminViewModel.messages.collect { msg ->
                                        snackbarHostState.showSnackbar(msg)
                                    }
                                }
                                AdminPanelScreen(
                                    uiState = adminState,
                                    onBack = { showAdminPanel = false },
                                    onRefreshUsers = adminViewModel::loadUsers,
                                    onSearchQueryChange = adminViewModel::onSearchQueryChange,
                                    onSelectUser = adminViewModel::selectUser,
                                    onClearSelectedUser = adminViewModel::clearSelectedUser,
                                    onRefreshSelectedUser = adminViewModel::refreshSelectedUser,
                                    onOpenBook = { book ->
                                        selectedBook = book
                                    },
                                    currentSpotlight = currentSpotlight,
                                    onPublishSpotlight = { title, author, coverUrl, annTitle, annBody, goal ->
                                        val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("tr-TR"))
                                            .format(Calendar.getInstance().time)
                                            .replaceFirstChar { it.uppercase(Locale.forLanguageTag("tr-TR")) }
                                        communityViewModel.publishClubSpotlight(
                                            bookId = sanitizeBookId("spotlight_$title"),
                                            bookTitle = title,
                                            bookAuthor = author,
                                            coverUrl = coverUrl,
                                            announcementTitle = annTitle,
                                            announcementBody = annBody,
                                            clubMonthlyPageGoal = goal,
                                            monthLabel = monthLabel,
                                        )
                                    },
                                    onCreatePoll = flagshipViewModel::createPoll,
                                    onCreateDiscussion = flagshipViewModel::createDiscussion,
                                    onPublishOfficialQuote = { text, bookTitle, bookAuthor ->
                                        flagshipViewModel.shareQuoteToClub(
                                            myName = readerDisplayName,
                                            bookId = sanitizeBookId("official_$bookTitle"),
                                            bookTitle = bookTitle,
                                            bookAuthor = bookAuthor,
                                            text = text,
                                            themeKey = QuoteThemeKey.NIGHT.key,
                                            isOfficialCurated = true,
                                        )
                                    },
                                    onBanUser = adminViewModel::banUser,
                                    onUnbanUser = adminViewModel::unbanUser,
                                )
                            }

                            selectedList != null -> {
                                ReadingListDetailScreen(
                                    list = selectedList,
                                    userBooksMap = userBooksMap,
                                    onBack = { selectedListId = null },
                                    onBookClick = { selectedBook = it },
                                    onRemoveFromList = { list, book -> libraryViewModel.toggleBookInList(list, book) },
                                    onGoExplore = {
                                        selectedListId = null
                                        currentTab = KitaplikTab.EXPLORE
                                    },
                                )
                            }

                            else -> AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = {
                                    (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.985f, animationSpec = tween(220)))
                                        .togetherWith(fadeOut(animationSpec = tween(140)))
                                },
                                label = "main_tab_transition",
                            ) { animatedTab ->
                                when (animatedTab) {
                                KitaplikTab.EXPLORE -> ExploreScreen(
                                    uiState = exploreState,
                                    userBooksMap = userBooksMap,
                                    onQueryChange = exploreViewModel::onQueryChange,
                                    onSubmitSearch = exploreViewModel::submitSearchNow,
                                    onClearSearch = exploreViewModel::clearSearch,
                                    onSelectCategory = exploreViewModel::selectCategory,
                                    onUpdateFilters = exploreViewModel::updateFilters,
                                    onResetFilters = exploreViewModel::resetFilters,
                                    onOpenScanner = {
                                        scannerError = null
                                        showScanner = true
                                    },
                                    onRefresh = exploreViewModel::refresh,
                                    onLoadMore = exploreViewModel::loadMore,
                                    onBookClick = { selectedBook = it },
                                    onQuickBookmark = { book ->
                                        val existing = userBooksMap[book.bookId]
                                        if (existing == null) {
                                            libraryViewModel.setBookStatus(book, ReadingStatus.WANT_TO_READ)
                                        } else {
                                            selectedBook = book
                                        }
                                    },
                                    onToggleLanguageScope = exploreViewModel::toggleLanguageScope,
                                    onSwitchToGlobalSearch = exploreViewModel::switchToGlobalSearch,
                                    onOpenManualAdd = { prefill ->
                                        manualBookInitialTitle = prefill
                                        showManualBookDialog = true
                                    },
                                    onSelectPublisher = exploreViewModel::selectPublisher,
                                    onClearPublisher = exploreViewModel::clearPublisher,
                                )

                                KitaplikTab.LIBRARY -> LibraryScreen(
                                    booksState = booksState,
                                    quotesCount = quotesCount,
                                    vocabCount = vocabCount,
                                    wishlistCount = wishlistCount,
                                    onBookClick = { selectedBook = it },
                                    onToggleFavorite = { libraryViewModel.toggleFavorite(it) },
                                    onOpenQuotes = { showQuotes = true },
                                    onOpenVocabulary = { showVocabulary = true },
                                    onOpenWishlist = { showWishlist = true },
                                    onOpenManualAdd = {
                                        manualBookInitialTitle = ""
                                        showManualBookDialog = true
                                    },
                                    onStartTimer = { book -> timerBook = book },
                                    onGoExplore = { currentTab = KitaplikTab.EXPLORE },
                                    readingStats = readingStats,
                                    dailyPageGoal = dailyPageGoal,
                                    dailyMinuteGoal = dailyMinuteGoal,
                                    onOpenDailyCheckIn = { showDailyCheckIn = true },
                                    onOpenAnalytics = { showReadingAnalytics = true },
                                    streakShieldStatus = streakShieldStatus,
                                    onUseStreakShield = { missedDate ->
                                        communityViewModel.useManualStreakShield(missedDate, currentProfile)
                                    },
                                    isBookshelfView = isBookshelfView,
                                    onToggleBookshelfView = { enabled ->
                                        scope.launch { themePrefs.setBookshelfViewMode(enabled) }
                                    },
                                    onStartReadingBook = { book ->
                                        libraryViewModel.setBookStatus(book, ReadingStatus.READING)
                                        selectedBook = book
                                    },
                                    bookshelfStyle = bookshelfStyle,
                                    onChangeBookshelfStyle = { style ->
                                        scope.launch { themePrefs.setBookshelfStyle(style) }
                                    },
                                    isRecoveringCovers = isRecoveringCovers,
                                    onRecoverMissingCovers = {
                                        flagshipViewModel.recoverMissingCoversForBooks(userBooksList)
                                    },
                                    onQuickAddPages = { ub, delta ->
                                        val total = ub.pageCount?.toInt()?.takeIf { it > 0 }
                                        val nextPage = (ub.currentPage.toInt() + delta).let { p ->
                                            if (total != null) p.coerceAtMost(total) else p
                                        }
                                        libraryViewModel.updateProgress(ub.bookId.ifBlank { ub.id }, nextPage, total)
                                        libraryViewModel.logDailyCheckIn(
                                            bookId = ub.bookId.ifBlank { ub.id },
                                            bookTitle = ub.title,
                                            pagesRead = delta,
                                            minutesRead = (delta * 2).coerceIn(5, 90),
                                        )
                                    },
                                    onOpenGlobalSearch = { showGlobalSearch = true },
                                    readingLists = readingLists,
                                    onCreateReadingList = { name, desc, color ->
                                        libraryViewModel.createList(name, desc, color)
                                    },
                                )

                                KitaplikTab.CLUB -> SocialClubScreen(
                                    currentUserId = user.uid,
                                    profilesState = clubProfilesState,
                                    activitiesState = clubActivitiesState,
                                    recommendationsState = bookRecommendationsState,
                                    onOpenBook = { selectedBook = it },
                                    onAddRecommendedToShelf = { book ->
                                        libraryViewModel.setBookStatus(book, ReadingStatus.WANT_TO_READ)
                                    },
                                    onDeleteRecommendation = libraryViewModel::deleteBookRecommendation,
                                    onOpenDailyCheckIn = { showDailyCheckIn = true },
                                    onOpenStreakAnalytics = { showReadingAnalytics = true },
                                    onPreviewMilestone = { milestone ->
                                        val unlocked = readingStats.currentStreak >= milestone.days ||
                                            readingStats.longestStreak >= milestone.days
                                        if (unlocked || isAdmin) {
                                            celebrationMilestone = milestone to !unlocked
                                        } else {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    "Bu rozet ${milestone.days} gün seriye ulaştığında senin için de açılır!"
                                                )
                                            }
                                        }
                                    },
                                    myInviteCode = myInviteCode,
                                    friends = friendsList,
                                    incomingFriendRequests = incomingFriendRequests,
                                    outgoingFriendRequests = outgoingFriendRequests,
                                    buddyReads = buddyReadsList,
                                    duels = duelsList,
                                    spotlight = currentSpotlight,
                                    onAddFriendByCode = { code ->
                                        communityViewModel.sendFriendRequestByCode(
                                            rawCode = code,
                                            myDisplayName = readerDisplayName,
                                            myInviteCode = myInviteCode,
                                            myPhotoUrl = currentProfile?.photoUrl ?: user.photoUrl?.toString(),
                                            cachedClubProfiles = clubProfiles,
                                        )
                                    },
                                    onAcceptFriendRequest = communityViewModel::acceptFriendRequest,
                                    onDeclineOrCancelFriendRequest = communityViewModel::declineOrCancelFriendRequest,
                                    onInviteCodeCopied = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Davet kodun ($myInviteCode) panoya kopyalandı!")
                                        }
                                    },
                                    onOpenFriendProfile = { profile ->
                                        selectedFriendProfile = profile
                                    },
                                    onOpenBuddyRead = { br ->
                                        selectedBuddyReadId = br.id
                                    },
                                    onStartDuel = { rivalUid, rivalName ->
                                        communityViewModel.startReadingDuel(
                                            myName = readerDisplayName,
                                            opponentUid = rivalUid,
                                            opponentName = rivalName,
                                        )
                                    },
                                    onRespondDuel = { duelId, accept ->
                                        communityViewModel.respondToDuel(duelId, accept)
                                    },
                                    isAdmin = isAdmin,
                                    polls = pollsList,
                                    marathons = marathonsList,
                                    blindPacks = blindPacksList,
                                    clubQuotes = clubQuotesList,
                                    discussions = discussionsList,
                                    activeDiscussionReplies = activeDiscussionReplies,
                                    onVoteInPoll = flagshipViewModel::voteInPoll,
                                    onClosePoll = flagshipViewModel::closePoll,
                                    onCreateMarathon = { title, desc, target, days ->
                                        flagshipViewModel.createMarathon(title, desc, target, days, readerDisplayName)
                                    },
                                    onUnwrapBlindPack = flagshipViewModel::unwrapBlindPack,
                                    onToggleLikeClubQuote = flagshipViewModel::toggleLikeClubQuote,
                                    onDeleteClubQuote = flagshipViewModel::deleteClubQuote,
                                    onSaveClubQuoteToMine = { cq ->
                                        val book = CatalogBook(
                                            bookId = cq.bookId.ifBlank { sanitizeBookId("club_${cq.bookTitle}") },
                                            workKey = "/works/${cq.bookId.ifBlank { sanitizeBookId(cq.bookTitle) }}",
                                            title = cq.bookTitle,
                                            author = cq.bookAuthor,
                                        )
                                        libraryViewModel.addQuote(book, cq.text, null, QuoteThemeKey.fromKey(cq.themeKey))
                                    },
                                    onPostDiscussionReply = { discId, text ->
                                        flagshipViewModel.postDiscussionReply(discId, readerDisplayName, text)
                                    },
                                    onDeleteActivity = libraryViewModel::deleteClubActivity,
                                    onDeletePoll = flagshipViewModel::deleteClubPoll,
                                    onDeleteMarathon = flagshipViewModel::deleteClubMarathon,
                                    onDeleteBlindPack = flagshipViewModel::deleteBlindBookPack,
                                    onDeleteDiscussion = flagshipViewModel::deleteClubDiscussion,
                                    onDeleteDiscussionReply = flagshipViewModel::deleteDiscussionReply,
                                )

                                KitaplikTab.LISTS -> ListsScreen(
                                    listsState = listsState,
                                    userBooksMap = userBooksMap,
                                    onCreateList = libraryViewModel::createList,
                                    onUpdateList = libraryViewModel::updateList,
                                    onDeleteList = libraryViewModel::deleteList,
                                    onOpenList = { selectedListId = it.id },
                                )

                                KitaplikTab.PROFILE -> ProfileScreen(
                                    profileState = profileState,
                                    booksState = booksState,
                                    myReviewsState = myReviewsState,
                                    readingSessions = sessionsList,
                                    quotesCount = quotesCount,
                                    vocabCount = vocabCount,
                                    wishlistCount = wishlistCount,
                                    themeMode = themeMode,
                                    onThemeModeChange = onThemeModeChange,
                                    onOpenQuotes = { showQuotes = true },
                                    onOpenVocabulary = { showVocabulary = true },
                                    onOpenWishlist = { showWishlist = true },
                                    onOpenAnnualSummary = { showAnnualSummary = true },
                                    onOpenAnalytics = { showReadingAnalytics = true },
                                    onOpenDailyCheckIn = { showDailyCheckIn = true },
                                    reminderSettings = reminderSettings,
                                    onUpdateReminder = { enabled, hour, minute ->
                                        scope.launch {
                                            themePrefs.setReminderSettings(
                                                enabled = enabled,
                                                hour = hour,
                                                minute = minute,
                                                streakAtRiskEnabled = reminderSettings.streakAtRiskEnabled,
                                            )
                                            if (enabled) {
                                                ReadingReminderScheduler.scheduleDailyReminder(
                                                    context = context,
                                                    hour = hour,
                                                    minute = minute,
                                                    streakAtRiskEnabled = reminderSettings.streakAtRiskEnabled,
                                                )
                                            } else {
                                                ReadingReminderScheduler.cancelDailyReminder(context)
                                            }
                                        }
                                    },
                                    onUpdateStreakAtRisk = { atRiskEnabled ->
                                        scope.launch {
                                            themePrefs.setReminderSettings(
                                                enabled = reminderSettings.enabled,
                                                hour = reminderSettings.hour,
                                                minute = reminderSettings.minute,
                                                streakAtRiskEnabled = atRiskEnabled,
                                            )
                                            if (atRiskEnabled) {
                                                ReadingReminderScheduler.scheduleStreakAtRiskWarning(context)
                                            } else {
                                                ReadingReminderScheduler.cancelStreakAtRiskWarning(context)
                                            }
                                        }
                                    },
                                    onExportLibraryCsv = {
                                        if (userBooksList.isEmpty()) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Dışa aktarılacak kitap henüz yok.")
                                            }
                                        } else {
                                            runCatching {
                                                LibraryCsvUtil.shareLibraryCsv(context, userBooksList)
                                            }.onFailure {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Kitaplık dışa aktarılamadı.")
                                                }
                                            }
                                        }
                                    },
                                    onImportLibraryCsv = libraryViewModel::importBooksFromCsv,
                                    onNotify = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                    isAdmin = isAdmin,
                                    onOpenAdminPanel = { if (isAdmin) showAdminPanel = true },
                                    fallbackName = user.displayName.orEmpty(),
                                    fallbackEmail = user.email.orEmpty(),
                                    fallbackPhotoUrl = user.photoUrl?.toString(),
                                    onUpdateGoal = libraryViewModel::updateReadingGoal,
                                    onUpdateDailyGoals = libraryViewModel::updateDailyGoals,
                                    onUpdateDisplayName = libraryViewModel::updateDisplayName,
                                    onOpenBookFromReview = { selectedBook = it },
                                    onSignOut = {
                                        signOutUser(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onSignOutComplete = onSignedOut,
                                        )
                                    },
                                    streakShieldStatus = streakShieldStatus,
                                    themePalette = themePalette,
                                    onThemePaletteChange = onThemePaletteChange,
                                    quoteWidgetSourceMode = quoteWidgetSourceMode,
                                    quoteWidgetVisualStyle = quoteWidgetVisualStyle,
                                    onChangeQuoteWidgetSourceMode = { mode ->
                                        scope.launch {
                                            themePrefs.setQuoteWidgetSourceMode(mode)
                                            NytheronQuoteWidgetProvider.updateWidgetPreferences(context, mode, quoteWidgetVisualStyle)
                                        }
                                    },
                                    onChangeQuoteWidgetVisualStyle = { style ->
                                        scope.launch {
                                            themePrefs.setQuoteWidgetVisualStyle(style)
                                            NytheronQuoteWidgetProvider.updateWidgetPreferences(context, quoteWidgetSourceMode, style)
                                        }
                                    },
                                )
                            }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showManualBookDialog) {
        ManualBookDialog(
            initialTitle = manualBookInitialTitle,
            onDismiss = {
                showManualBookDialog = false
                manualBookInitialTitle = ""
            },
            onConfirm = { title, author, pages, year, isbn, series, order, cover, status ->
                libraryViewModel.addManualBook(
                    title = title,
                    author = author,
                    pageCount = pages,
                    publishYear = year,
                    isbn = isbn,
                    seriesName = series,
                    seriesOrder = order,
                    coverUrl = cover,
                    status = status,
                )
                showManualBookDialog = false
                manualBookInitialTitle = ""
            },
            onConfirmDetailed = { title, author, pages, year, isbn, series, order, cover, status, desc, host, shareCommunity ->
                libraryViewModel.addManualBook(
                    title = title,
                    author = author,
                    pageCount = pages,
                    publishYear = year,
                    isbn = isbn,
                    seriesName = series,
                    seriesOrder = order,
                    coverUrl = cover,
                    status = status,
                    description = desc,
                    sourceHost = host,
                    shareToCommunityCatalog = shareCommunity,
                )
                showManualBookDialog = false
                manualBookInitialTitle = ""
            },
        )
    }

    if (showDailyCheckIn) {
        DailyCheckInDialog(
            books = userBooksList,
            todayPages = readingStats.todayPages,
            todayMinutes = readingStats.todayMinutes,
            dailyPageGoal = dailyPageGoal,
            dailyMinuteGoal = dailyMinuteGoal,
            currentStreak = readingStats.currentStreak,
            onDismiss = { showDailyCheckIn = false },
            onConfirm = { bookId, bookTitle, pages, minutes ->
                libraryViewModel.logDailyCheckIn(
                    bookId = bookId,
                    bookTitle = bookTitle,
                    pagesRead = pages,
                    minutesRead = minutes,
                )
                showDailyCheckIn = false
            },
            onConfirmWithMood = { bookId, bookTitle, pages, minutes, moodKey ->
                if (!moodKey.isNullOrBlank()) {
                    flagshipViewModel.logQuickSessionWithMood(
                        bookId = bookId ?: "daily_checkin",
                        bookTitle = bookTitle,
                        durationSeconds = (minutes * 60).coerceAtLeast(60),
                        pagesRead = pages,
                        moodKey = moodKey,
                    )
                    if (!bookId.isNullOrBlank() && pages > 0) {
                        val existing = userBooksMap[bookId]
                        if (existing != null) {
                            val total = existing.pageCount?.toInt()?.takeIf { it > 0 }
                            val nextPage = (existing.currentPage.toInt() + pages).let { p ->
                                if (total != null) p.coerceAtMost(total) else p
                            }
                            libraryViewModel.updateProgress(bookId, nextPage, total)
                        }
                    }
                    scope.launch { snackbarHostState.showSnackbar("Bugünkü okuma ($pages syf) ruh halinle kaydedildi!") }
                } else {
                    libraryViewModel.logDailyCheckIn(
                        bookId = bookId,
                        bookTitle = bookTitle,
                        pagesRead = pages,
                        minutesRead = minutes,
                    )
                }
                showDailyCheckIn = false
            },
        )
    }

    if (showGlobalSearch) {
        GlobalLibrarySearchDialog(
            books = userBooksList,
            quotes = quotesList,
            pageNotes = allPageNotes,
            vocab = vocabList,
            onOpenBook = { book ->
                showGlobalSearch = false
                selectedBook = book
            },
            onDismiss = { showGlobalSearch = false },
        )
    }

    val activeBlindBook = blindPackTargetBook
    if (activeBlindBook != null) {
        SendBlindPackDialog(
            book = activeBlindBook,
            members = friendClubProfiles,
            currentUserId = user.uid,
            preselectedRecipient = blindPackTargetRecipient,
            onDismiss = {
                blindPackTargetBook = null
                blindPackTargetRecipient = null
            },
            onSend = { toUid, toName, clueMoods, clueHint ->
                flagshipViewModel.sendBlindPack(
                    myName = readerDisplayName,
                    toUserId = toUid,
                    toUserName = toName,
                    book = activeBlindBook,
                    clueMoods = clueMoods,
                    clueHint = clueHint,
                )
                blindPackTargetBook = null
                blindPackTargetRecipient = null
            },
        )
    }

    val activeCelebration = celebrationMilestone
    if (activeCelebration != null) {
        val (milestone, isPreview) = activeCelebration
        val readCount = userBooksList.count { it.readingStatus == ReadingStatus.READ }
        StreakMilestoneCelebrationDialog(
            milestone = milestone,
            isPreviewMode = isPreview,
            onShareStory = {
                runCatching {
                    StreakShareCardUtil.shareStreakStoryImage(
                        context = context,
                        streakDays = if (isPreview) milestone.days else maxOf(readingStats.currentStreak, milestone.days),
                        milestone = milestone,
                        readerName = readerDisplayName,
                        totalPagesRead = readingStats.totalSessionPages,
                        booksReadCount = readCount,
                        dailyPageGoal = dailyPageGoal,
                    )
                }.onFailure {
                    scope.launch { snackbarHostState.showSnackbar("Seri kartı paylaşılamadı.") }
                }
            },
            onProceedToLegendary = if (milestone == StreakMilestone.DAYS_1000) {
                { celebrationMilestone = StreakMilestone.LEGENDARY to isPreview }
            } else {
                null
            },
            onDismiss = { celebrationMilestone = null },
        )
    }

    // First-Launch 2-Step Onboarding Setup Wizard (never loops once completed or skipped)
    val shouldShowOnboarding = profileState is UiState.Success &&
        booksState is UiState.Success &&
        !onboardingCompletedLocal &&
        !onboardingDismissedThisSession &&
        currentProfile?.onboardingCompleted != true &&
        userBooksList.isEmpty()

    if (shouldShowOnboarding) {
        OnboardingWizardDialog(
            onComplete = { pages, minutes, genres ->
                onboardingDismissedThisSession = true
                scope.launch { themePrefs.setOnboardingCompletedLocal(true) }
                communityViewModel.completeOnboarding(pages, minutes, genres)
            },
            onSkip = {
                onboardingDismissedThisSession = true
                scope.launch { themePrefs.setOnboardingCompletedLocal(true) }
                communityViewModel.completeOnboarding(dailyPageGoal, dailyMinuteGoal, emptyList())
            },
        )
    }
}

@Composable
private fun OfflineStatusBanner() {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_status_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = "İnternet bağlantısı yok",
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "Çevrimdışı • İnternet araması ve bulut eşitleme bağlantı gelince devam eder.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}
