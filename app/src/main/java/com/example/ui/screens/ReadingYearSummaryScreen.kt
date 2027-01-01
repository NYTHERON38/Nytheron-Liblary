package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CatalogBook
import com.example.data.model.ReadingSession
import com.example.data.model.UserBook
import com.example.data.model.computeAnnualReadingSummary
import com.example.ui.components.BookCoverImage
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold
import com.example.ui.utils.ReadingSummaryCardUtil
import com.example.ui.utils.SummaryCardTheme
import java.util.Calendar
import java.util.Locale

private val MONTHS_SHORT_TR = listOf("Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadingYearSummaryScreen(
    books: List<UserBook>,
    sessions: List<ReadingSession>,
    readerName: String,
    onBack: () -> Unit,
    onOpenBook: (CatalogBook) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedYear by remember { mutableStateOf<Int?>(currentYear) }
    var selectedTheme by remember { mutableStateOf(SummaryCardTheme.PAPER) }

    val summary = remember(books, sessions, selectedYear) {
        computeAnnualReadingSummary(books = books, sessions = sessions, selectedYear = selectedYear)
    }

    val cardBg = Color(android.graphics.Color.parseColor(selectedTheme.bgHex))
    val cardSurface = Color(android.graphics.Color.parseColor(selectedTheme.surfaceHex))
    val cardInk = Color(android.graphics.Color.parseColor(selectedTheme.inkHex))
    val cardMuted = Color(android.graphics.Color.parseColor(selectedTheme.mutedHex))
    val cardAccent = Color(android.graphics.Color.parseColor(selectedTheme.accentHex))
    val cardBorder = Color(android.graphics.Color.parseColor(selectedTheme.borderHex))

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Okuma Özeti Kartı",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("annual_summary_back_button"),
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
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Year selector row
                item(key = "year_pills") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        summary.availableYears.forEach { year ->
                            val isSelected = selectedYear == year
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .clickable { selectedYear = year }
                                    .testTag("summary_year_chip_$year"),
                            ) {
                                Text(
                                    text = "$year",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                )
                            }
                        }
                        val isAllTime = selectedYear == null
                        Surface(
                            shape = RoundedCornerShape(99.dp),
                            color = if (isAllTime) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(
                                1.dp,
                                if (isAllTime) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { selectedYear = null }
                                .testTag("summary_year_chip_all"),
                        ) {
                            Text(
                                text = "Tüm Zamanlar",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isAllTime) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                // Editorial shareable card live preview
                item(key = "editorial_preview_card") {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("annual_summary_preview_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = selectedYear?.let { "$it OKUMA ÖZETİ" } ?: "TÜM ZAMANLAR ÖZETİ",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.4.sp,
                                    ),
                                    color = cardAccent,
                                )
                                Text(
                                    text = readerName.ifBlank { "Okur" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cardMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            HorizontalDivider(thickness = 0.8.dp, color = cardBorder)

                            Column {
                                Text(
                                    text = "${summary.booksReadCount}",
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 64.sp,
                                        lineHeight = 68.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    color = cardInk,
                                )
                                Text(
                                    text = "kitap tamamlandı",
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = cardMuted,
                                )
                            }

                            // 3-stat compact row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val pagesFormatted = String.format(Locale.forLanguageTag("tr-TR"), "%,d", summary.totalPagesRead)
                                val hoursLabel = if (summary.totalMinutesRead >= 60) {
                                    "${summary.totalMinutesRead / 60}s ${summary.totalMinutesRead % 60}d"
                                } else {
                                    "${summary.totalMinutesRead} dk"
                                }
                                val thirdVal = if (summary.averageRating > 0.0) {
                                    String.format(Locale.US, "%.1f ★", summary.averageRating)
                                } else {
                                    "${summary.longestStreakDays} gün"
                                }
                                val thirdLbl = if (summary.averageRating > 0.0) "Ort. Puan" else "En Uzun Seri"

                                SummaryMiniTile(
                                    value = pagesFormatted,
                                    label = "Sayfa",
                                    surface = cardSurface,
                                    border = cardBorder,
                                    ink = cardInk,
                                    muted = cardMuted,
                                    modifier = Modifier.weight(1f),
                                )
                                SummaryMiniTile(
                                    value = hoursLabel,
                                    label = "Süre",
                                    surface = cardSurface,
                                    border = cardBorder,
                                    ink = cardInk,
                                    muted = cardMuted,
                                    modifier = Modifier.weight(1f),
                                )
                                SummaryMiniTile(
                                    value = thirdVal,
                                    label = thirdLbl,
                                    surface = cardSurface,
                                    border = cardBorder,
                                    ink = cardInk,
                                    muted = cardMuted,
                                    modifier = Modifier.weight(1f),
                                )
                            }

                            // Top author & genre
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = cardSurface,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "EN ÇOK OKUNAN YAZAR",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                letterSpacing = 0.8.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = cardAccent,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = summary.topAuthor ?: "Henüz yok",
                                            fontFamily = LoraFontFamily,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = cardInk,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = cardSurface,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "FAVORİ TÜR",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.sp,
                                                letterSpacing = 0.8.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = cardAccent,
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = summary.topGenre ?: "Keşif aşamasında",
                                            fontFamily = LoraFontFamily,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = cardInk,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            // Top Book showcase inside the card
                            val topBook = summary.topBook
                            if (topBook != null) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = cardSurface,
                                    border = BorderStroke(1.dp, cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenBook(topBook.toCatalogBook()) },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        BookCoverImage(
                                            coverUrl = topBook.coverUrl,
                                            title = topBook.title,
                                            modifier = Modifier
                                                .width(50.dp)
                                                .height(74.dp),
                                            cornerRadius = 8.dp,
                                            elevation = 1.dp,
                                            showSmallTitleFallback = false,
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "ÖNE ÇIKAN KİTAP",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 10.sp,
                                                    letterSpacing = 0.8.sp,
                                                    fontWeight = FontWeight.Bold,
                                                ),
                                                color = cardAccent,
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = topBook.title,
                                                fontFamily = LoraFontFamily,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = cardInk,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Text(
                                                    text = topBook.author,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cardMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                if (topBook.rating > 0L) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Star,
                                                        contentDescription = null,
                                                        tint = StarGold,
                                                        modifier = Modifier.size(14.dp),
                                                    )
                                                    Text(
                                                        text = "${topBook.rating}/5",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                                        color = cardInk,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 0.8.dp, color = cardBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "NYTHERON LIBRARY",
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                    ),
                                    color = cardInk,
                                )
                                Text(
                                    text = if (summary.longestStreakDays > 0) "En uzun seri: ${summary.longestStreakDays} gün" else "Kişisel Arşiv",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cardMuted,
                                )
                            }
                        }
                    }
                }

                // Card Theme selector swatches
                item(key = "theme_swatches") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Kart Stili",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        SummaryCardTheme.entries.forEach { theme ->
                            val isSelected = selectedTheme == theme
                            val swatchColor = Color(android.graphics.Color.parseColor(theme.bgHex))
                            val checkColor = Color(android.graphics.Color.parseColor(theme.inkHex))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(99.dp))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(99.dp),
                                    )
                                    .clickable { selectedTheme = theme }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("summary_theme_${theme.key}"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = checkColor,
                                            modifier = Modifier.size(12.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = theme.labelTr,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Monthly bar chart when a specific year is selected
                if (selectedYear != null && summary.monthlyBookCounts.any { it > 0 }) {
                    item(key = "monthly_breakdown") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "$selectedYear Aylık Dağılım",
                                    fontFamily = LoraFontFamily,
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                val maxCount = (summary.monthlyBookCounts.maxOrNull() ?: 1).coerceAtLeast(1)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(92.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.Bottom,
                                ) {
                                    summary.monthlyBookCounts.forEachIndexed { idx, count ->
                                        val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0f, 1f)
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Bottom,
                                        ) {
                                            if (count > 0) {
                                                Text(
                                                    text = "$count",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.65f)
                                                    .height((fraction * 52f).coerceAtLeast(4f).dp)
                                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                                    .background(
                                                        if (count > 0) MaterialTheme.colorScheme.secondary
                                                        else MaterialTheme.colorScheme.surfaceContainerHigh
                                                    ),
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = MONTHS_SHORT_TR[idx].take(1),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Share CTA button
                item(key = "share_button") {
                    Button(
                        onClick = {
                            runCatching {
                                ReadingSummaryCardUtil.shareSummaryCard(
                                    context = context,
                                    summary = summary,
                                    readerName = readerName,
                                    theme = selectedTheme,
                                )
                            }.onFailure {
                                onNotify("Özet kartı paylaşılamadı.")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("share_annual_summary_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Özet Kartını Paylaş",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun SummaryMiniTile(
    value: String,
    label: String,
    surface: Color,
    border: Color,
    ink: Color,
    muted: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = surface,
        border = BorderStroke(1.dp, border),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp)) {
            Text(
                text = value,
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
