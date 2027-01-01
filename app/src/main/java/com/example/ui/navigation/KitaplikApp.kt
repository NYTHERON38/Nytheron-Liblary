package com.example.ui.navigation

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
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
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
import com.example.data.firebase.LibraryRepository
import com.example.data.model.CatalogBook
import com.example.data.model.ReadingList
import com.example.data.model.ReadingStatus
import com.example.data.model.UiState
import com.example.data.model.AppThemeMode
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.BookDetailScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.ListsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuotesScreen
import com.example.ui.screens.ReadingListDetailScreen
import com.example.ui.screens.ReadingTimerScreen
import kotlinx.coroutines.launch
import com.example.ui.viewmodel.ExploreViewModel
import com.example.ui.viewmodel.LibraryViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class KitaplikTab(
    val labelTr: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
) {
    EXPLORE("Keşfet", Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_explore"),
    LIBRARY("Kitaplığım", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "nav_library"),
    LISTS("Listeler", Icons.AutoMirrored.Rounded.FormatListBulleted, Icons.AutoMirrored.Outlined.FormatListBulleted, "nav_lists"),
    PROFILE("Profil", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"),
}

@Composable
fun KitaplikApp(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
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
    val exploreViewModel: ExploreViewModel = viewModel(
        key = "public_explore",
        factory = viewModelFactory {
            initializer { ExploreViewModel() }
        },
    )
    val exploreState by exploreViewModel.uiState.collectAsStateWithLifecycle()
    var selectedBook by remember { mutableStateOf<CatalogBook?>(null) }
    var showScanner by remember { mutableStateOf(false) }
    var scannerError by remember { mutableStateOf<String?>(null) }
    val isOverlayOpen = selectedBook != null || showScanner
    val signInNotice = "Kişisel kitaplığınızı, listelerinizi, alıntılarınızı ve okuma istatistiklerinizi kaydetmek için Google hesabınızla giriş yapın."

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavigationRail && !isOverlayOpen) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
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
                                modifier = Modifier.testTag(tab.testTag),
                            )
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
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val activeBook = selectedBook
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
                        )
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
            initializer { ExploreViewModel() }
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
                )
            }
        },
    )

    val exploreState by exploreViewModel.uiState.collectAsStateWithLifecycle()
    val profileState by libraryViewModel.profileState.collectAsStateWithLifecycle()
    val booksState by libraryViewModel.booksState.collectAsStateWithLifecycle()
    val listsState by libraryViewModel.readingListsState.collectAsStateWithLifecycle()
    val myReviewsState by libraryViewModel.myReviewsState.collectAsStateWithLifecycle()
    val quotesState by libraryViewModel.quotesState.collectAsStateWithLifecycle()
    val sessionsState by libraryViewModel.sessionsState.collectAsStateWithLifecycle()
    val activeBookReviewsState by libraryViewModel.activeBookReviewsState.collectAsStateWithLifecycle()

    LaunchedEffect(libraryViewModel) {
        libraryViewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val userBooksList = (booksState as? UiState.Success)?.data.orEmpty()
    val userBooksMap = remember(userBooksList) {
        userBooksList.associateBy { it.bookId.ifBlank { it.id } }
    }
    val readingLists = (listsState as? UiState.Success)?.data.orEmpty()
    val quotesCount = (quotesState as? UiState.Success)?.data?.size ?: 0
    val sessionsList = (sessionsState as? UiState.Success)?.data.orEmpty()

    var currentTab by remember { mutableStateOf(KitaplikTab.EXPLORE) }
    var selectedBook by remember { mutableStateOf<CatalogBook?>(null) }
    var selectedListId by remember { mutableStateOf<String?>(null) }
    var showScanner by remember { mutableStateOf(false) }
    var scannerError by remember { mutableStateOf<String?>(null) }
    var showQuotes by remember { mutableStateOf(false) }
    var timerBook by remember { mutableStateOf<CatalogBook?>(null) }
    val selectedList: ReadingList? = selectedListId?.let { id -> readingLists.firstOrNull { it.id == id } }
    val isOverlayOpen = selectedBook != null || selectedList != null || showScanner || showQuotes || timerBook != null

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavigationRail && !isOverlayOpen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ) {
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
                                modifier = Modifier.testTag(tab.testTag),
                            )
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
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val activeTimerBook = timerBook
                    val activeSelectedBook = selectedBook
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
                            )
                        }

                        activeSelectedBook != null -> {
                            BookDetailScreen(
                                book = activeSelectedBook,
                                userBook = userBooksMap[activeSelectedBook.bookId],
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

                        else -> when (currentTab) {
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
                            )

                            KitaplikTab.LIBRARY -> LibraryScreen(
                                booksState = booksState,
                                quotesCount = quotesCount,
                                onBookClick = { selectedBook = it },
                                onToggleFavorite = { libraryViewModel.toggleFavorite(it) },
                                onOpenQuotes = { showQuotes = true },
                                onStartTimer = { book -> timerBook = book },
                                onGoExplore = { currentTab = KitaplikTab.EXPLORE },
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
                                themeMode = themeMode,
                                onThemeModeChange = onThemeModeChange,
                                onOpenQuotes = { showQuotes = true },
                                fallbackName = user.displayName.orEmpty(),
                                fallbackEmail = user.email.orEmpty(),
                                fallbackPhotoUrl = user.photoUrl?.toString(),
                                onUpdateGoal = libraryViewModel::updateReadingGoal,
                                onUpdateDisplayName = libraryViewModel::updateDisplayName,
                                onOpenBookFromReview = { selectedBook = it },
                                onSignOut = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = onSignedOut,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
