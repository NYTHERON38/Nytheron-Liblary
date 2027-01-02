package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.EmojiEvents
import com.example.data.model.BookQuote
import com.example.data.model.CatalogBook
import com.example.data.model.DailyPacePreset
import com.example.data.model.ReadingSession
import com.example.data.model.ReadingStatsSummary
import com.example.data.model.ReadingStatus
import com.example.data.model.StreakMilestone
import com.example.data.model.StreakShieldStatus
import com.example.data.model.UserBook
import com.example.data.model.WishlistItem
import com.example.data.model.computeLibraryBudget
import com.example.data.model.computeMonthlyBingo
import com.example.data.model.computeReaderDna
import com.example.data.model.computeReadingRhythm
import com.example.data.model.computeReadingTimeline
import com.example.data.model.computeReadingTrophies
import com.example.data.model.computeXpAndRank
import com.example.data.model.formatIsoDateTr
import com.example.ui.components.BookTournamentDialog
import com.example.ui.components.FinishDateSimulatorDialog
import com.example.ui.components.LibraryBudgetCard
import com.example.ui.components.MonthlyBingoCard
import com.example.ui.components.ReaderDnaCard
import com.example.ui.components.ReadingRhythmCard
import com.example.ui.components.ReadingTimelineSection
import com.example.ui.components.StreakShieldRescueBanner
import com.example.ui.components.XpAndTrophyShowcaseCard
import com.example.ui.theme.LoraFontFamily
import com.example.ui.utils.QuoteShareUtil
import com.example.ui.utils.StreakShareCardUtil
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReadingAnalyticsScreen(
    stats: ReadingStatsSummary,
    books: List<UserBook>,
    readerName: String,
    dailyPageGoal: Int,
    dailyMinuteGoal: Int,
    onUpdateDailyGoals: (pages: Int, minutes: Int) -> Unit,
    onOpenDailyCheckIn: () -> Unit,
    onPreviewMilestone: (StreakMilestone) -> Unit,
    canPreviewLockedMilestones: Boolean = false,
    onNotify: (String) -> Unit = {},
    sessions: List<ReadingSession> = emptyList(),
    quotes: List<BookQuote> = emptyList(),
    streakShieldStatus: StreakShieldStatus? = null,
    onUseStreakShield: (String) -> Unit = {},
    onOpenBook: (CatalogBook) -> Unit = {},
    wishlist: List<WishlistItem> = emptyList(),
    weekendPageGoal: Int? = null,
    weekendMinuteGoal: Int? = null,
    onUpdateWeekendGoals: ((Int, Int) -> Unit)? = null,
    pinnedTrophyId: String? = null,
    onPinTrophy: (String?) -> Unit = {},
    duelWinsCount: Int = 0,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val readBooksCount = remember(books) { books.count { it.readingStatus == ReadingStatus.READ } }
    val nextMilestone = remember(stats.currentStreak) { StreakMilestone.nextTarget(stats.currentStreak) }
    val highestMilestone = remember(stats.currentStreak) { StreakMilestone.highestUnlocked(stats.currentStreak) }
    val monthlyBingo = remember(books, sessions, quotes, stats) {
        computeMonthlyBingo(books, sessions, quotes, stats)
    }
    val readerDna = remember(books) { computeReaderDna(books) }
    val readingTimeline = remember(books) { computeReadingTimeline(books) }
    val xpSummary = remember(books, sessions, quotes.size, duelWinsCount, monthlyBingo.completedCellsCount, stats.longestStreak) {
        computeXpAndRank(books, sessions, quotes.size, duelWinsCount, monthlyBingo.completedCellsCount, stats.longestStreak)
    }
    val trophies = remember(books, sessions, quotes, duelWinsCount, stats.longestStreak) {
        computeReadingTrophies(books, sessions, quotes, duelWinsCount, stats.longestStreak)
    }
    val rhythm = remember(sessions) { computeReadingRhythm(sessions) }
    val budget = remember(books, wishlist) { computeLibraryBudget(books, wishlist) }

    var draftPageGoal by remember(dailyPageGoal) { mutableStateOf(dailyPageGoal.toString()) }
    var draftMinuteGoal by remember(dailyMinuteGoal) { mutableStateOf(dailyMinuteGoal.toString()) }
    var draftWeekendPages by remember(weekendPageGoal) { mutableStateOf((weekendPageGoal ?: (dailyPageGoal + 15)).toString()) }
    var draftWeekendMinutes by remember(weekendMinuteGoal) { mutableStateOf((weekendMinuteGoal ?: (dailyMinuteGoal + 15)).toString()) }
    var selectedHeatmapDay by remember { mutableStateOf<Triple<String, Int, Int>?>(null) }
    var showTournamentDialog by remember { mutableStateOf(false) }
    var showSimulatorDialog by remember { mutableStateOf(false) }

    // Build 26-week (182-day) GitHub-style calendar heatmap grid ending today
    val heatmapWeeks = remember(stats.dailyActivityMap) {
        val isoFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val totalDays = 26 * 7
        cal.add(Calendar.DAY_OF_YEAR, -(totalDays - 1))
        val days = (0 until totalDays).map {
            val iso = isoFormat.format(cal.time)
            val pair = stats.dailyActivityMap[iso] ?: (0 to 0)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            Triple(iso, pair.first, pair.second)
        }
        days.chunked(7)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Seri & Okuma Analizi",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("analytics_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Geri",
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (streakShieldStatus?.canRescueNow == true) {
                item(key = "analytics_shield_rescue") {
                    StreakShieldRescueBanner(
                        status = streakShieldStatus,
                        onUseShield = onUseStreakShield,
                    )
                }
            }

            // 1. Duolingo-style Streak Hero & Today Check-in Card
            item(key = "streak_hero") {
                val accentColor = highestMilestone?.let { Color(0xFF000000L or (it.primaryHex and 0xFFFFFFL)) }
                    ?: MaterialTheme.colorScheme.primary
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_streak_hero_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = accentColor.copy(alpha = 0.16f),
                                    modifier = Modifier.size(56.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = "Okuma serisi",
                                            tint = accentColor,
                                            modifier = Modifier.size(30.dp),
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "${stats.currentStreak} Gün Seri",
                                        fontFamily = LoraFontFamily,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = if (stats.todayGoalCompleted) {
                                            "Bugünkü hedef tamamlandı • En uzun: ${stats.longestStreak} gün"
                                        } else {
                                            "Bugün: ${stats.todayPages}/$dailyPageGoal sayfa • ${stats.todayMinutes}/$dailyMinuteGoal dk"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (stats.todayGoalCompleted) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Günlük hedef tamamlandı",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }

                        // Today progress bar
                        val pageRatio = (stats.todayPages.toFloat() / dailyPageGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val minRatio = (stats.todayMinutes.toFloat() / dailyMinuteGoal.coerceAtLeast(1)).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { maxOf(pageRatio, minRatio) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(99.dp)),
                        )

                        if (nextMilestone != null) {
                            val remaining = (nextMilestone.days - stats.currentStreak).coerceAtLeast(1)
                            Text(
                                text = "Sıradaki özel animasyon: ${nextMilestone.titleTr} (${nextMilestone.days} gün) — $remaining gün kaldı",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        } else {
                            Text(
                                text = "EFSANEVİ ZİRVE • LEGENDARY — 1000 günü aştın, bundan sonrası yok!",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFD97706),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = onOpenDailyCheckIn,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.25f)
                                    .height(48.dp)
                                    .testTag("analytics_daily_checkin_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Sayfa / Dk Gir", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        StreakShareCardUtil.shareStreakStoryImage(
                                            context = context,
                                            streakDays = stats.currentStreak.coerceAtLeast(1),
                                            milestone = highestMilestone,
                                            readerName = readerName,
                                            totalPagesRead = stats.totalSessionPages,
                                            booksReadCount = readBooksCount,
                                            dailyPageGoal = dailyPageGoal,
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("analytics_share_streak_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Paylaş 9:16", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // 2. Duolingo-style Pace & Daily Goal Settings
            item(key = "pace_settings") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_pace_settings_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Günlük Seri Hedefi",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Günlük süre veya sayfa hedefini seç; her gün bu hedefe ulaştığında serin +1 gün ilerler.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            DailyPacePreset.entries.forEach { preset ->
                                val selected = dailyMinuteGoal == preset.minutes && dailyPageGoal == preset.pages
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            draftPageGoal = preset.pages.toString()
                                            draftMinuteGoal = preset.minutes.toString()
                                            onUpdateDailyGoals(preset.pages, preset.minutes)
                                        }
                                        .testTag("pace_preset_${preset.minutes}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = "${preset.minutes} dk",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = preset.labelTr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = draftPageGoal,
                                onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) draftPageGoal = it },
                                label = { Text("Günlük sayfa") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = draftMinuteGoal,
                                onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) draftMinuteGoal = it },
                                label = { Text("Günlük dk") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f),
                            )
                            FilledTonalButton(
                                onClick = {
                                    val p = draftPageGoal.toIntOrNull()?.coerceIn(1, 1000) ?: dailyPageGoal
                                    val m = draftMinuteGoal.toIntOrNull()?.coerceIn(1, 600) ?: dailyMinuteGoal
                                    onUpdateDailyGoals(p, m)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("save_custom_daily_goals_button"),
                            ) {
                                Text("Kaydet")
                            }
                        }

                        if (onUpdateWeekendGoals != null) {
                            Text(
                                text = "Esnek Hafta Sonu Hedefi (Cmt & Paz)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedTextField(
                                    value = draftWeekendPages,
                                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) draftWeekendPages = it },
                                    label = { Text("H.Sonu syf") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = draftWeekendMinutes,
                                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) draftWeekendMinutes = it },
                                    label = { Text("H.Sonu dk") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                FilledTonalButton(
                                    onClick = {
                                        val wp = draftWeekendPages.toIntOrNull()?.coerceIn(1, 1000) ?: dailyPageGoal
                                        val wm = draftWeekendMinutes.toIntOrNull()?.coerceIn(1, 600) ?: dailyMinuteGoal
                                        onUpdateWeekendGoals(wp, wm)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp),
                                ) {
                                    Text("Uygula")
                                }
                            }
                        }
                    }
                }
            }

            // 2b. Monthly Story Share + Book Tournament & Finish Date Simulator Quick Tools
            item(key = "flagship_quick_tools") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { showTournamentDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_book_tournament_button"),
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kitap Turnuvası", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        FilledTonalButton(
                            onClick = { showSimulatorDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_finish_simulator_button"),
                        ) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bitirme Simülatörü", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val monthTitle = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(Calendar.getInstance().time)
                            val monthPrefix = SimpleDateFormat("yyyy-MM", Locale.US).format(Calendar.getInstance().time)
                            val thisMonthBooks = books.filter {
                                it.readingStatus == ReadingStatus.READ &&
                                    (it.finishedDate?.startsWith(monthPrefix) == true ||
                                        it.updatedAt?.toDate()?.let { d -> SimpleDateFormat("yyyy-MM", Locale.US).format(d) == monthPrefix } == true)
                            }.ifEmpty { books.filter { it.readingStatus == ReadingStatus.READ }.take(7) }
                            runCatching {
                                QuoteShareUtil.shareMonthlyReadsStory(
                                    context = context,
                                    monthTitle = monthTitle,
                                    booksFinished = thisMonthBooks,
                                    monthlyPages = stats.monthlyPages,
                                    currentStreak = stats.currentStreak,
                                    readerName = readerName,
                                )
                            }.onFailure { onNotify("Aylık özet kartı oluşturulamadı.") }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("share_monthly_reads_story_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("“Bu Ay Okuduklarım” 9:16 Hikaye Kartı Paylaş")
                    }
                }
            }

            // 2c. XP Rank & 10-Trophy Showcase
            item(key = "xp_trophies") {
                XpAndTrophyShowcaseCard(
                    xpSummary = xpSummary,
                    trophies = trophies,
                    pinnedTrophyId = pinnedTrophyId,
                    onPinTrophy = onPinTrophy,
                )
            }

            // 3. 12 Milestone Badges & Unique Animation Gallery (10..1000 Days)
            item(key = "milestone_gallery") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_milestone_gallery"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Özel Seri Animasyonları (10 – 1000 Gün)",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        Text(
                            text = if (canPreviewLockedMilestones) {
                                "Yönetici önizlemesi açık: Kilitli rozetleri ve LEGENDARY animasyonunu test etmek için dokunabilirsin."
                            } else {
                                "Her özel günün kendine özgü gizli animasyonu ve TikTok/Instagram paylaşım kartı vardır. Serini büyüterek kilitleri aç!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            StreakMilestone.numericMilestones.forEach { tier ->
                                val unlocked = stats.currentStreak >= tier.days || stats.longestStreak >= tier.days
                                val canOpen = unlocked || canPreviewLockedMilestones
                                val tierColor = Color(0xFF000000L or (tier.primaryHex and 0xFFFFFFL))
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (unlocked) {
                                        tierColor.copy(alpha = 0.16f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerLow
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (unlocked) tierColor else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            if (canOpen) {
                                                onPreviewMilestone(tier)
                                            } else {
                                                onNotify("Bu özel animasyon ${tier.days} gün seriye ulaştığında açılır!")
                                            }
                                        }
                                        .testTag("milestone_tile_${tier.days}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (unlocked) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = if (unlocked) tierColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = tier.badgeShortTr,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }

                        // Final Capstone Showcase: LEGENDARY (unlocked after 1000 days, nothing after)
                        val legendaryUnlocked = stats.currentStreak >= 1000 || stats.longestStreak >= 1000
                        val canOpenLegendary = legendaryUnlocked || canPreviewLockedMilestones
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF14082E),
                            border = BorderStroke(
                                1.5.dp,
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFFFFD700),
                                        Color(0xFF22D3EE),
                                        Color(0xFFA855F7),
                                        Color(0xFFF43F5E),
                                    )
                                ),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (canOpenLegendary) {
                                        onPreviewMilestone(StreakMilestone.LEGENDARY)
                                    } else {
                                        onNotify("LEGENDARY son zirve animasyonu 1000 günlük seriyi tamamladığında açılır!")
                                    }
                                }
                                .testTag("milestone_tile_legendary"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFFFD700).copy(alpha = 0.22f),
                                        modifier = Modifier.size(44.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.WorkspacePremium,
                                                contentDescription = "Legendary son zirve",
                                                tint = Color(0xFFFFD700),
                                                modifier = Modifier.size(24.dp),
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "LEGENDARY • SON ZİRVE",
                                            fontFamily = LoraFontFamily,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color(0xFFFFFBEB),
                                        )
                                        Text(
                                            text = when {
                                                legendaryUnlocked -> "Açıldı! 1000+ gün — Bundan sonrası yok"
                                                canPreviewLockedMilestones -> "Yönetici Önizlemesi • 1000 gün sonrası açılır"
                                                else -> "1000 gün seriyi tamamladığında açılır • Gizli son zirve"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFF22D3EE),
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = if (canOpenLegendary) Icons.Rounded.PlayArrow else Icons.Rounded.Lock,
                                    contentDescription = if (canOpenLegendary) "Legendary animasyonunu oynat" else "Kilitli",
                                    tint = if (canOpenLegendary) Color(0xFFFFD700) else Color(0xFF94A3B8),
                                    modifier = Modifier.size(24.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 4. GitHub-style Reading Heatmap Calendar (Last 6 Months / 26 Weeks)
            item(key = "heatmap") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_heatmap_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "Okuma Isı Haritası (Son 6 Ay)",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }

                        val primaryColor = MaterialTheme.colorScheme.primary
                        val emptyColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            heatmapWeeks.forEach { week ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    week.forEach { dayTuple ->
                                        val (_, pages, mins) = dayTuple
                                        val intensityColor = when {
                                            pages >= dailyPageGoal * 2 || mins >= dailyMinuteGoal * 2 -> primaryColor
                                            pages >= dailyPageGoal || mins >= dailyMinuteGoal -> primaryColor.copy(alpha = 0.72f)
                                            pages > 0 || mins > 0 -> primaryColor.copy(alpha = 0.34f)
                                            else -> emptyColor
                                        }
                                        val isPicked = selectedHeatmapDay?.first == dayTuple.first
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(intensityColor)
                                                .clickable { selectedHeatmapDay = dayTuple }
                                                .then(
                                                    if (isPicked) Modifier.background(MaterialTheme.colorScheme.secondary) else Modifier
                                                ),
                                        )
                                    }
                                }
                            }
                        }

                        val picked = selectedHeatmapDay
                        Text(
                            text = if (picked != null) {
                                "${formatIsoDateTr(picked.first)}: ${picked.second} sayfa • ${picked.third} dk okuma"
                            } else {
                                "Detay görmek için takvimdeki herhangi bir güne dokun."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // 5. Monthly Pages Bar Chart + Top Authors & Speed
            item(key = "monthly_and_authors") {
                val monthLabels = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")
                val maxMonthPages = (stats.monthlyPagesBreakdown.maxOrNull() ?: 1).coerceAtLeast(1)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "Aylık Okuma Sayfaları",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            stats.monthlyPagesBreakdown.forEachIndexed { idx, pages ->
                                val barFraction = (pages.toFloat() / maxMonthPages.toFloat()).coerceIn(0.05f, 1f)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.75f)
                                            .height((74f * barFraction).dp)
                                            .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                            .background(
                                                if (pages > 0) {
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            MaterialTheme.colorScheme.primary,
                                                            MaterialTheme.colorScheme.secondary,
                                                        )
                                                    )
                                                } else {
                                                    Brush.verticalGradient(
                                                        listOf(
                                                            MaterialTheme.colorScheme.surfaceContainerHigh,
                                                            MaterialTheme.colorScheme.surfaceContainerHigh,
                                                        )
                                                    )
                                                }
                                            ),
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = monthLabels[idx],
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        if (stats.topAuthors.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "En Çok Okunan Yazarlar",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            stats.topAuthors.forEach { (author, count) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = author,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "$count kitap",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Monthly 3x3 Reading Bingo
            item(key = "monthly_bingo") {
                MonthlyBingoCard(board = monthlyBingo)
            }

            // 7. Reader DNA Breakdown
            item(key = "reader_dna") {
                ReaderDnaCard(dna = readerDna)
            }

            // 7b. Reading Rhythm Map (Early Bird vs Night Owl) & Library Budget
            item(key = "reading_rhythm") {
                ReadingRhythmCard(rhythm = rhythm)
            }
            item(key = "library_budget") {
                LibraryBudgetCard(budget = budget)
            }

            // 8. Chronological Month-by-Month Finished Books Timeline
            item(key = "reading_timeline") {
                ReadingTimelineSection(
                    groups = readingTimeline,
                    onBookClick = onOpenBook,
                )
            }
        }
    }

    if (showTournamentDialog) {
        BookTournamentDialog(
            books = books,
            onDismiss = { showTournamentDialog = false },
            onOpenBook = onOpenBook,
        )
    }

    if (showSimulatorDialog) {
        FinishDateSimulatorDialog(
            pagesPerHour = stats.pagesPerHour,
            onDismiss = { showSimulatorDialog = false },
        )
    }
}
