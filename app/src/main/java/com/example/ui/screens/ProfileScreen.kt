package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.BookReview
import com.example.data.model.CatalogBook
import com.example.data.model.ReadingStatus
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.data.model.UserProfile
import com.example.ui.components.StarRatingRow
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold
import java.util.Locale

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.data.model.AppThemeMode
import com.example.data.model.MONTHLY_STREAK_SHIELD_QUOTA
import com.example.data.model.ReaderDnaSummary
import com.example.data.model.ReadingSession
import com.example.data.model.StreakShieldStatus
import com.example.data.model.computeReaderDna
import com.example.data.model.computeReadingStats
import com.example.data.model.computeReadingTrophies
import com.example.data.model.computeXpAndRank
import com.example.data.model.formatIsoDateTr
import com.example.data.preferences.QuoteWidgetSourceMode
import com.example.data.preferences.QuoteWidgetVisualStyle
import com.example.data.preferences.ReminderSettings
import com.example.notifications.ReadingReminderScheduler
import com.example.ui.components.ReaderDnaCard
import com.example.ui.components.ReadingStreakAndChartsSection
import com.example.ui.components.ThemePaletteSelectorCard
import com.example.ui.components.WidgetGalleryExpansionCard
import com.example.ui.theme.AppThemePalette
import com.example.ui.utils.ImportedCsvBook
import com.example.ui.utils.LibraryCsvUtil
import com.example.widget.NytheronQuoteWidgetProvider
import com.example.widget.NytheronStreakWidgetProvider

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    booksState: UiState<List<UserBook>>,
    myReviewsState: UiState<List<BookReview>>,
    readingSessions: List<ReadingSession> = emptyList(),
    quotesCount: Int = 0,
    vocabCount: Int = 0,
    wishlistCount: Int = 0,
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    onOpenQuotes: () -> Unit = {},
    onOpenVocabulary: () -> Unit = {},
    onOpenWishlist: () -> Unit = {},
    onOpenAnnualSummary: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onOpenDailyCheckIn: () -> Unit = {},
    reminderSettings: ReminderSettings = ReminderSettings(),
    onUpdateReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit = { _, _, _ -> },
    onUpdateStreakAtRisk: (enabled: Boolean) -> Unit = {},
    onExportLibraryCsv: () -> Unit = {},
    onImportLibraryCsv: (List<ImportedCsvBook>) -> Unit = {},
    onNotify: (String) -> Unit = {},
    isAdmin: Boolean = false,
    onOpenAdminPanel: () -> Unit = {},
    fallbackName: String,
    fallbackEmail: String,
    fallbackPhotoUrl: String?,
    onUpdateGoal: (Int) -> Unit,
    onUpdateDailyGoals: (Int, Int) -> Unit = { _, _ -> },
    onUpdateDisplayName: (String) -> Unit,
    onOpenBookFromReview: (CatalogBook) -> Unit,
    onSignOut: () -> Unit,
    streakShieldStatus: StreakShieldStatus? = null,
    themePalette: AppThemePalette = AppThemePalette.COBALT_PARCHMENT,
    onThemePaletteChange: (AppThemePalette) -> Unit = {},
    quoteWidgetSourceMode: QuoteWidgetSourceMode = QuoteWidgetSourceMode.MIXED,
    quoteWidgetVisualStyle: QuoteWidgetVisualStyle = QuoteWidgetVisualStyle.MIDNIGHT_COBALT,
    onChangeQuoteWidgetSourceMode: (QuoteWidgetSourceMode) -> Unit = {},
    onChangeQuoteWidgetVisualStyle: (QuoteWidgetVisualStyle) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showGoalDialog by remember { mutableStateOf(false) }
    var showDailyGoalDialog by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onUpdateReminder(true, reminderSettings.hour, reminderSettings.minute)
            onNotify("Günlük okuma hatırlatıcısı ${reminderSettings.formattedTime} için ayarlandı.")
        } else {
            onUpdateReminder(false, reminderSettings.hour, reminderSettings.minute)
            onNotify("Bildirim izni verilmedi. Hatırlatıcı için cihaz ayarlarından izin verebilirsiniz.")
        }
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val rawText = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            }.orEmpty()
            val parsed = LibraryCsvUtil.parseCsvToImportedBooks(rawText)
            if (parsed.isEmpty()) {
                onNotify("CSV dosyasında geçerli kitap satırı bulunamadı.")
            } else {
                onImportLibraryCsv(parsed)
            }
        }.onFailure {
            onNotify("CSV dosyası okunamadı. Lütfen geçerli bir dosya seçin.")
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackName.ifBlank { "Okur" }
    val photoUrl = profile?.photoUrl?.takeIf { it.isNotBlank() } ?: fallbackPhotoUrl
    val annualGoal = (profile?.readingGoal ?: 24L).toInt().coerceIn(1, 500)
    val dailyPageGoal = (profile?.dailyPageGoal ?: 25L).toInt().coerceIn(1, 1000)
    val dailyMinuteGoal = (profile?.dailyMinuteGoal ?: 20L).toInt().coerceIn(1, 600)

    val books = (booksState as? UiState.Success)?.data.orEmpty()
    val readBooks = books.filter { it.readingStatus == ReadingStatus.READ }
    val readPages = readBooks.sumOf { (it.pageCount ?: 0L) } +
        books.filter { it.readingStatus == ReadingStatus.READING }.sumOf { it.currentPage }
    val ratedBooks = books.filter { it.rating > 0L }
    val avgRating = if (ratedBooks.isNotEmpty()) ratedBooks.map { it.rating.toDouble() }.average() else 0.0
    val myReviews = (myReviewsState as? UiState.Success)?.data.orEmpty()
    val statsSummary = remember(readingSessions, books, dailyPageGoal, dailyMinuteGoal, streakShieldStatus) {
        computeReadingStats(
            sessions = readingSessions,
            books = books,
            dailyPageGoal = dailyPageGoal,
            dailyMinuteGoal = dailyMinuteGoal,
            shieldedDates = streakShieldStatus?.shieldedDates.orEmpty(),
        )
    }
    val readerDna: ReaderDnaSummary = remember(books) { computeReaderDna(books) }

    val goalFraction by animateFloatAsState(
        targetValue = (readBooks.size.toFloat() / annualGoal.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "goalProgress",
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 36.dp),
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 18.dp, bottom = 14.dp),
            ) {
                Text(
                    text = "Profil",
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }

        // Profile identity card
        item(key = "identity") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape),
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(64.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = displayName.take(1).uppercase(),
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName,
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (fallbackEmail.isNotBlank()) {
                            Text(
                                text = fallbackEmail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        val xpInfo = remember(books, readingSessions, quotesCount, statsSummary.longestStreak) {
                            computeXpAndRank(books, readingSessions, quotesCount, 0, 0, statsSummary.longestStreak)
                        }
                        val pinnedTrophy = remember(profile?.pinnedTrophyId, books, readingSessions, statsSummary.longestStreak) {
                            val pid = profile?.pinnedTrophyId
                            if (pid.isNullOrBlank()) null
                            else computeReadingTrophies(books, readingSessions, emptyList(), 0, statsSummary.longestStreak)
                                .firstOrNull { it.id == pid }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = Color(xpInfo.rank.badgeColorHex).copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = "${xpInfo.rank.titleTr} • ${xpInfo.totalXp} XP",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(xpInfo.rank.badgeColorHex),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            if (pinnedTrophy != null) {
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = Color(pinnedTrophy.accentHex).copy(alpha = 0.16f),
                                ) {
                                    Text(
                                        text = "★ ${pinnedTrophy.titleTr}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color(pinnedTrophy.accentHex),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                    IconButton(onClick = { showNameDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Adı düzenle",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Verified Admin Panel Entry (rendered strictly for the verified app admin)
        if (isAdmin) {
            item(key = "admin_panel_shortcut") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.inverseSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 14.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenAdminPanel)
                        .testTag("profile_admin_panel_card"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.14f),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.inverseOnSurface,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Yönetici Paneli",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.inverseOnSurface,
                            )
                            Text(
                                text = "Kayıtlı kullanıcılar, kitaplıkları ve istek listeleri",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.inverseOnSurface.copy(alpha = 0.78f),
                            )
                        }
                    }
                }
            }
        }

        // Annual reading goal ring card
        item(key = "goal_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showGoalDialog = true }
                    .testTag("reading_goal_card"),
            ) {
                Row(
                    modifier = Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val primaryColor = MaterialTheme.colorScheme.primary
                    val trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.14f)
                    Box(
                        modifier = Modifier.size(92.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val stroke = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke,
                            )
                            drawArc(
                                color = primaryColor,
                                startAngle = -90f,
                                sweepAngle = 360f * goalFraction,
                                useCenter = false,
                                style = stroke,
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${readBooks.size}",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "/ $annualGoal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Okuma Hedefi",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val remaining = (annualGoal - readBooks.size).coerceAtLeast(0)
                        Text(
                            text = if (remaining == 0) "Yıllık hedef tamamlandı." else "Hedefinize $remaining kitap kaldı.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Düzenlemek için dokunun",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Stats row
        item(key = "stats") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ProfileStatCard(
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    value = "$readPages",
                    label = "Sayfa",
                    modifier = Modifier.weight(1f),
                )
                ProfileStatCard(
                    icon = Icons.Rounded.Star,
                    value = if (avgRating > 0.0) String.format(Locale.US, "%.1f", avgRating) else "-",
                    label = "Ort. Puan",
                    modifier = Modifier.weight(1f),
                )
                ProfileStatCard(
                    icon = Icons.Rounded.RateReview,
                    value = "${myReviews.size}",
                    label = "Yorum",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Annual Reading Summary Shareable Card Shortcut
        item(key = "annual_summary_shortcut") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenAnnualSummary)
                    .testTag("profile_annual_summary_card"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoStories,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Okuma Özeti Kartı",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Yıllık okuma istatistiklerinizi kart olarak oluşturup paylaşın",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Streak Hub, 12 Milestone Animations & Reading Heatmap Shortcut
        item(key = "analytics_shortcut") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenAnalytics)
                    .testTag("profile_analytics_card"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Seri, Isı Haritası & LEGENDARY Animasyonlar",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${statsSummary.currentStreak} gün seri • 10–1000 gün + LEGENDARY, takvim ve 9:16 paylaşım",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onOpenDailyCheckIn,
                        modifier = Modifier.testTag("profile_quick_checkin_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = "Bugünkü okumanı gir",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // Daily page & minute goal + reading speed card
        item(key = "daily_goals_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showDailyGoalDialog = true }
                    .testTag("daily_goals_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Günlük Okuma Hedefi",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Düzenle",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    // Daily pages progress
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Bugünkü Sayfa",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${statsSummary.todayPages} / $dailyPageGoal sayfa",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (statsSummary.todayPages.toFloat() / dailyPageGoal.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    }
                    // Daily minutes progress
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Bugünkü Süre",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${statsSummary.todayMinutes} / $dailyMinuteGoal dk",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (statsSummary.todayMinutes.toFloat() / dailyMinuteGoal.toFloat()).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(99.dp)),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        )
                    }
                    val pph = statsSummary.pagesPerHour
                    val mpp = statsSummary.minutesPerPage
                    if (pph != null && mpp != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Ortalama hız: ${String.format(Locale.US, "%.0f", pph)} sayfa/saat (${String.format(Locale.US, "%.1f", mpp)} dk/sayfa)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }

        // Streak & charts
        item(key = "streak_and_charts") {
            ReadingStreakAndChartsSection(
                stats = statsSummary,
                books = books,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 18.dp),
            )
        }

        // Reader DNA Persona Card + Monthly Shield Quota Info
        item(key = "profile_reader_dna") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ReaderDnaCard(dna = readerDna)
                if (streakShieldStatus != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Aylık Seri Kalkanı: ${streakShieldStatus.remainingShields}/$MONTHLY_STREAK_SHIELD_QUOTA kaldı (Her ay 5 kalkan yenilenir)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }

        // Quotes Notebook Card
        item(key = "quotes_shortcut") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenQuotes)
                    .testTag("profile_quotes_card"),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.FormatQuote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Alıntı Defterim",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (quotesCount > 0) "$quotesCount kayıtlı alıntı kartı" else "Sevdiğiniz cümleleri kaydedip paylaşın",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Vocabulary & Wishlist shortcut cards
        item(key = "vocab_and_wishlist_shortcuts") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenVocabulary)
                        .testTag("profile_vocab_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "Kelime Defteri",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (vocabCount > 0) "$vocabCount kelime" else "Yeni kelimeler",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenWishlist)
                        .testTag("profile_wishlist_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingBag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = "Alınacaklar",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (wishlistCount > 0) "$wishlistCount kitap" else "Bütçe ve öncelik",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Library CSV Export & Import Card (zero storage permissions)
        item(key = "library_csv_transfer") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Kitaplık Yedekleme & Aktarım",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Kitaplığınızı CSV olarak dışa aktarın veya Nytheron / Goodreads CSV dosyanızdan içe aktarın.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onExportLibraryCsv,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("export_library_csv_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Dışa Aktar",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = {
                                csvImportLauncher.launch(
                                    arrayOf(
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "application/csv",
                                        "text/plain",
                                        "*/*",
                                    )
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("import_library_csv_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "İçe Aktar",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Theme Mode Selector
        item(key = "theme_selector") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Okuma Teması",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = themeMode == mode
                            val icon = when (mode) {
                                AppThemeMode.SYSTEM -> Icons.Rounded.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                                AppThemeMode.DARK -> Icons.Rounded.DarkMode
                            }
                            val label = when (mode) {
                                AppThemeMode.SYSTEM -> "Sistem"
                                AppThemeMode.LIGHT -> "Açık"
                                AppThemeMode.DARK -> "Gece"
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onThemeModeChange(mode) }
                                    .testTag("theme_mode_${mode.key}"),
                            ) {
                                Column(
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Daily Reading Reminder Card (Play-compliant local notification via AlarmManager.setInexactRepeating)
        item(key = "daily_reminder_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp)
                    .testTag("profile_reminder_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column {
                                Text(
                                    text = "Günlük Okuma Hatırlatıcısı",
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Text(
                                    text = if (reminderSettings.enabled) {
                                        "Her gün saat ${reminderSettings.formattedTime} civarı hatırlatılır"
                                    } else {
                                        "Serini bozmamak için günlük nazik bildirim aç"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Switch(
                            checked = reminderSettings.enabled,
                            onCheckedChange = { enable ->
                                if (!enable) {
                                    onUpdateReminder(false, reminderSettings.hour, reminderSettings.minute)
                                    onNotify("Günlük okuma hatırlatıcısı kapatıldı.")
                                } else {
                                    val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        ) != PackageManager.PERMISSION_GRANTED
                                    if (needsPerm) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdateReminder(true, reminderSettings.hour, reminderSettings.minute)
                                        onNotify("Hatırlatıcı her gün ${reminderSettings.formattedTime} için ayarlandı.")
                                    }
                                }
                            },
                            modifier = Modifier.testTag("reminder_enable_switch"),
                        )
                    }

                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val presets = listOf(9 to 0, 13 to 0, 20 to 0, 21 to 0, 22 to 30)
                        items(presets, key = { "${it.first}:${it.second}" }) { (h, m) ->
                            val selected = reminderSettings.hour == h && reminderSettings.minute == m
                            val label = String.format(Locale.US, "%02d:%02d", h, m)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateReminder(reminderSettings.enabled, h, m)
                                    if (reminderSettings.enabled) {
                                        onNotify("Hatırlatma saati $label olarak güncellendi.")
                                    }
                                },
                                label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                            )
                        }
                    }

                    // Streak-at-Risk Evening Safeguard Switch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = "Seri Bozulma Uyarısı (22:15)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Günlük sayfa hedefini girmezsen gece yarısından önce uyarı gönderir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = reminderSettings.streakAtRiskEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                        ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        ) != PackageManager.PERMISSION_GRANTED
                                    if (needsPerm) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        onUpdateStreakAtRisk(true)
                                        onNotify("Akşam seri bozulma uyarısı açıldı (22:15).")
                                    }
                                } else {
                                    onUpdateStreakAtRisk(false)
                                    onNotify("Seri bozulma uyarısı kapatıldı.")
                                }
                            },
                            modifier = Modifier.testTag("reminder_at_risk_switch"),
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val needsPerm = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) != PackageManager.PERMISSION_GRANTED
                            if (needsPerm) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                val sent = ReadingReminderScheduler.sendTestStreakAlert(context)
                                onNotify(
                                    if (sent) {
                                        "Test bildirimi gönderildi!"
                                    } else {
                                        "Bildirim gönderilemedi; cihaz bildirim izinlerini kontrol edin."
                                    }
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reminder_test_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Test Seri Uyarısı Gönder", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Minimalist Modern Home Screen Widget Card
        item(key = "home_widget_card") {
            val todayPct = ((statsSummary.todayPages.toFloat() / dailyPageGoal.coerceAtLeast(1).toFloat())
                .coerceIn(0f, 1f) * 100f).toInt()
            val isLegendary = statsSummary.currentStreak >= 1000
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp)
                    .testTag("profile_widget_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ana Ekran Widget'ı",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Sade ve modern tasarımla serini telefon ana ekranından tek bakışta takip et.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    // Live Minimalist Widget Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1C1C1F))
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "NYTHERON",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color(0xFF94A3B8),
                                )
                                Surface(
                                    shape = RoundedCornerShape(99.dp),
                                    color = Color(0xFF26385C),
                                ) {
                                    Text(
                                        text = when {
                                            isLegendary -> "LEGENDARY"
                                            statsSummary.todayGoalCompleted -> "Tamamlandı"
                                            statsSummary.currentStreak > 0 -> "Seri Riskte"
                                            else -> "Hazır"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = when {
                                            isLegendary -> Color(0xFFFFD700)
                                            statsSummary.todayGoalCompleted -> Color(0xFF34D399)
                                            else -> Color(0xFFFB923C)
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Text(
                                text = if (isLegendary) {
                                    "LEGENDARY • ${statsSummary.currentStreak} Gün"
                                } else {
                                    "${statsSummary.currentStreak} Gün Seri"
                                },
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFF8FAFC),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Bugün: ${statsSummary.todayPages} / $dailyPageGoal sayfa",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFCBD5E1),
                                )
                                Text(
                                    text = "$todayPct%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFFB923C),
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (todayPct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(99.dp)),
                                color = Color(0xFFFB923C),
                                trackColor = Color(0xFF253352),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            NytheronStreakWidgetProvider.updateAllWidgets(context)
                            val requested = NytheronStreakWidgetProvider.requestPinWidget(context)
                            onNotify(
                                if (requested) {
                                    "Ana ekrana widget ekleme penceresi açıldı."
                                } else {
                                    "Ana ekrana basılı tut > Widget'lar > Nytheron Library yolunu izleyerek ekleyebilirsiniz."
                                }
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_add_widget_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Seri Widget'ını Ana Ekrana Ekle", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 5-Palette Color Theme Selector
        item(key = "theme_palette_selector") {
            ThemePaletteSelectorCard(
                selectedPalette = themePalette,
                onSelectPalette = onThemePaletteChange,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp),
            )
        }

        // Expanded 5-Widget Gallery & Endless Quote Widget Preferences
        item(key = "widget_gallery_expansion") {
            WidgetGalleryExpansionCard(
                quoteSourceMode = quoteWidgetSourceMode,
                quoteVisualStyle = quoteWidgetVisualStyle,
                onChangeQuoteSourceMode = onChangeQuoteWidgetSourceMode,
                onChangeQuoteVisualStyle = onChangeQuoteWidgetVisualStyle,
                onNotify = onNotify,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp),
            )
        }

        // Second Home Screen Widget: Quote of the Day
        item(key = "quote_widget_card") {
            val quotePreview = remember(quotesCount, quoteWidgetSourceMode, quoteWidgetVisualStyle) {
                NytheronQuoteWidgetProvider.loadDailyQuoteSnapshot(context)
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp)
                    .testTag("profile_quote_widget_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FormatQuote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Günün Alıntısı Widget'ı",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Kaydettiğin kitap alıntılarını her gün ana ekranında yenileyerek gösterir.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1C1C1F))
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "GÜNÜN ALINTISI",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF94A3B8),
                            )
                            Text(
                                text = "“${quotePreview.text}”",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFF8FAFC),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${quotePreview.bookTitle} — ${quotePreview.bookAuthor}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFA5B4FC),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            NytheronQuoteWidgetProvider.updateAllWidgets(context)
                            val requested = NytheronQuoteWidgetProvider.requestPinWidget(context)
                            onNotify(
                                if (requested) {
                                    "Günün Alıntısı widget'ı ekleme penceresi açıldı."
                                } else {
                                    "Ana ekrana basılı tut > Widget'lar > Nytheron Library > Günün Alıntısı yolunu izleyebilirsiniz."
                                }
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_add_quote_widget_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Alıntı Widget'ını Ana Ekrana Ekle", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Reading Session History
        if (readingSessions.isNotEmpty()) {
            item(key = "session_history_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 24.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Okuma Oturumu Geçmişi",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
            items(readingSessions.take(10), key = { "sess_${it.id}" }) { session ->
                val mins = ((session.durationSeconds + 30L) / 60L).coerceAtLeast(1L)
                val speedText = if (session.pagesRead > 0L && session.durationSeconds >= 30L) {
                    val pph = session.pagesRead.toDouble() / (session.durationSeconds.toDouble() / 3600.0)
                    " • ${String.format(Locale.US, "%.0f", pph)} s/sa"
                } else ""
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.bookTitle,
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = formatIsoDateTr(session.sessionDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = buildString {
                                append("$mins dk")
                                if (session.pagesRead > 0L) append(" • ${session.pagesRead} sayfa")
                                append(speedText)
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }

        // My Reviews history
        item(key = "my_reviews_header") {
            Text(
                text = "Yorumlarım",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(horizontal = 20.dp)
                    .padding(top = 24.dp, bottom = 10.dp),
            )
        }

        if (myReviews.isEmpty()) {
            item(key = "no_reviews") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Text(
                        text = "Henüz bir kitap yorumu paylaşmadınız.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(myReviews, key = { it.id }) { review ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 5.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            onOpenBookFromReview(
                                CatalogBook(
                                    bookId = review.bookId,
                                    workKey = "/works/${review.bookId}",
                                    title = review.bookTitle,
                                    author = review.bookAuthor,
                                    coverUrl = review.coverUrl,
                                )
                            )
                        },
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = review.bookTitle,
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StarRatingRow(rating = review.rating.toDouble(), starSize = 13.dp, showValue = false)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = review.comment,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        // Sign out button
        item(key = "sign_out") {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 28.dp)
                    .height(52.dp)
                    .testTag("sign_out_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Çıkış Yap", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    if (showGoalDialog) {
        var goalText by remember { mutableStateOf(annualGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            title = { Text("Yıllık Okuma Hedefi", fontFamily = LoraFontFamily) },
            text = {
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) goalText = it },
                    label = { Text("Kitap sayısı (1–500)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val value = (goalText.toIntOrNull() ?: 24).coerceIn(1, 500)
                    onUpdateGoal(value)
                    showGoalDialog = false
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showGoalDialog = false }) { Text("Vazgeç") }
            },
        )
    }

    if (showDailyGoalDialog) {
        var pageGoalText by remember { mutableStateOf(dailyPageGoal.toString()) }
        var minGoalText by remember { mutableStateOf(dailyMinuteGoal.toString()) }
        AlertDialog(
            onDismissRequest = { showDailyGoalDialog = false },
            title = { Text("Günlük Okuma Hedefleri", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pageGoalText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) pageGoalText = it },
                        label = { Text("Günlük sayfa hedefi (1–1000)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = minGoalText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) minGoalText = it },
                        label = { Text("Günlük dakika hedefi (1–600)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val p = (pageGoalText.toIntOrNull() ?: 25).coerceIn(1, 1000)
                    val m = (minGoalText.toIntOrNull() ?: 20).coerceIn(1, 600)
                    onUpdateDailyGoals(p, m)
                    showDailyGoalDialog = false
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showDailyGoalDialog = false }) { Text("Vazgeç") }
            },
        )
    }

    if (showNameDialog) {
        var nameText by remember { mutableStateOf(displayName) }
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            title = { Text("Görünen Ad", fontFamily = LoraFontFamily) },
            text = {
                OutlinedTextField(
                    value = nameText,
                    onValueChange = { if (it.length <= 80) nameText = it },
                    label = { Text("Adınız") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateDisplayName(nameText.trim())
                        showNameDialog = false
                    },
                    enabled = nameText.trim().isNotEmpty(),
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
private fun ProfileStatCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (label.contains("Puan")) StarGold else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
