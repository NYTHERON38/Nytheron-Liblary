package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.BookQuote
import com.example.data.model.CatalogBook
import com.example.data.model.LibraryBudgetSummary
import com.example.data.model.PageReadingNote
import com.example.data.model.ReadingRhythmSummary
import com.example.data.model.ReadingStatus
import com.example.data.model.ReadingTrophy
import com.example.data.model.UserBook
import com.example.data.model.VocabEntry
import com.example.data.model.XpProgressSummary
import com.example.data.model.searchAcrossAllLibraryNotes
import com.example.data.preferences.QuoteWidgetSourceMode
import com.example.data.preferences.QuoteWidgetVisualStyle
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.LoraFontFamily
import com.example.widget.NytheronCurrentBookWidgetProvider
import com.example.widget.NytheronQuickLogWidgetProvider
import com.example.widget.NytheronQuoteWidgetProvider
import com.example.widget.NytheronWeeklyRankWidgetProvider
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil

// =========================================================================
// 1. XP Rank & 10-Trophy Showcase Card
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun XpAndTrophyShowcaseCard(
    xpSummary: XpProgressSummary,
    trophies: List<ReadingTrophy>,
    pinnedTrophyId: String?,
    onPinTrophy: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rankColor = Color(xpSummary.rank.badgeColorHex)
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("xp_trophy_showcase_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = rankColor.copy(alpha = 0.16f),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = rankColor,
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Seviye ${xpSummary.rank.level} • ${xpSummary.rank.titleTr}",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (xpSummary.nextRank != null) {
                                "${xpSummary.totalXp} XP • ${xpSummary.nextRank.titleTr} için ${xpSummary.xpNeededForNext} XP"
                            } else {
                                "${xpSummary.totalXp} XP • Zirve Rütbeye Ulaşıldı!"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { xpSummary.progressToNext },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = rankColor,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )

            val unlockedCount = trophies.count { it.unlocked }
            Text(
                text = "Özel Kupa Vitrini ($unlockedCount / ${trophies.size})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = "Kazandığın bir kupaya dokunarak profil vitrinine sabitleyebilirsin.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                trophies.forEach { trophy ->
                    val isPinned = pinnedTrophyId == trophy.id
                    val accent = Color(trophy.accentHex)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isPinned -> accent.copy(alpha = 0.22f)
                            trophy.unlocked -> accent.copy(alpha = 0.12f)
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isPinned) 1.8.dp else 1.dp,
                            color = if (trophy.unlocked) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = trophy.unlocked) {
                                onPinTrophy(if (isPinned) null else trophy.id)
                            }
                            .testTag("trophy_item_${trophy.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = if (trophy.unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = trophy.titleTr,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (trophy.unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = trophy.progressText,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (trophy.unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. Reading Rhythm Map Card (Morning / Afternoon / Evening / Night)
// =========================================================================

@Composable
fun ReadingRhythmCard(
    rhythm: ReadingRhythmSummary,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("reading_rhythm_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Okuma Ritim Haritası • ${rhythm.archetypeTitleTr}",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = rhythm.archetypeSubtitleTr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            rhythm.buckets.forEach { bucket ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${bucket.labelTr} (${bucket.hoursLabel})",
                            style = MaterialTheme.typography.labelMedium,
                        )
                        Text(
                            text = "${bucket.pages} syf • %${(bucket.fraction * 100).toInt()}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { bucket.fraction.coerceIn(0.02f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(99.dp)),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Hafta içi: ${rhythm.weekdayPages} syf • Hafta sonu: ${rhythm.weekendPages} syf",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "En iyi gün: ${rhythm.bestDayOfWeekTr}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}

// =========================================================================
// 3. Library Budget Summary Card
// =========================================================================

@Composable
fun LibraryBudgetCard(
    budget: LibraryBudgetSummary,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("library_budget_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Payments, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = "Kitaplık Bütçesi & Değer",
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BudgetMetricTile("Kütüphane", "${budget.ownedTotalTry} ₺", Modifier.weight(1f))
                BudgetMetricTile("Alınacaklar", "${budget.wishlistRemainingTry} ₺", Modifier.weight(1f))
                val cpp = budget.averageCostPerPageTry?.let { String.format(Locale.US, "%.2f ₺", it) } ?: "—"
                BudgetMetricTile("Sayfa Başı", cpp, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BudgetMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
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

// =========================================================================
// 4. 5-Palette Theme Selector Card
// =========================================================================

@Composable
fun ThemePaletteSelectorCard(
    selectedPalette: AppThemePalette,
    onSelectPalette: (AppThemePalette) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("theme_palette_selector_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Column {
                    Text(
                        text = "Renk Paleti (5 Tema)",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "Varsayılan: Gece Kobaltı & Parşömen",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AppThemePalette.entries.forEach { pal ->
                    val selected = pal == selectedPalette
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .width(122.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectPalette(pal) }
                            .testTag("palette_swatch_${pal.key}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(pal.previewPrimaryHex))
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(pal.previewAccentHex))
                                        .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                                )
                            }
                            Text(
                                text = pal.labelTr,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = pal.subtitleTr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. 5-Widget Gallery & Quote Widget Customization Card
// =========================================================================

@Composable
fun WidgetGalleryExpansionCard(
    quoteSourceMode: QuoteWidgetSourceMode,
    quoteVisualStyle: QuoteWidgetVisualStyle,
    onChangeQuoteSourceMode: (QuoteWidgetSourceMode) -> Unit,
    onChangeQuoteVisualStyle: (QuoteWidgetVisualStyle) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("widget_gallery_expansion_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = "Widget Galerisi & Alıntı Ayarı",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "5 farklı widget arasından istediğini ana ekranına ekle",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text("Alıntı Widget Kaynağı (Bitmeyen Havuz)", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuoteWidgetSourceMode.entries.forEach { mode ->
                    FilterChip(
                        selected = quoteSourceMode == mode,
                        onClick = {
                            onChangeQuoteSourceMode(mode)
                            NytheronQuoteWidgetProvider.updateWidgetPreferences(context, mode, quoteVisualStyle)
                            onNotify("Alıntı widget kaynağı: ${mode.labelTr}")
                        },
                        label = { Text(mode.labelTr) },
                    )
                }
            }

            Text("Alıntı Widget Görünümü", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuoteWidgetVisualStyle.entries.forEach { style ->
                    FilterChip(
                        selected = quoteVisualStyle == style,
                        onClick = {
                            onChangeQuoteVisualStyle(style)
                            NytheronQuoteWidgetProvider.updateWidgetPreferences(context, quoteSourceMode, style)
                            onNotify("Alıntı widget teması: ${style.labelTr}")
                        },
                        label = { Text(style.labelTr) },
                    )
                }
            }

            // Pin buttons for the 3 additional flagship widgets
            WidgetPinRow(
                title = "Şu An Okuduğum Kitap",
                subtitle = "Aktif kitabın sayfası ve ilerleme çubuğu",
                onPin = {
                    NytheronCurrentBookWidgetProvider.updateAllWidgets(context)
                    val ok = NytheronCurrentBookWidgetProvider.requestPinWidget(context)
                    onNotify(if (ok) "Şu An Okuduğum widget penceresi açıldı." else "Ana ekrana basılı tutup Widget'lar > Nytheron Library'den ekleyebilirsin.")
                },
            )
            WidgetPinRow(
                title = "Okur Rütbesi & 7 Günlük Özet",
                subtitle = "XP rütben, aylık sayfan ve haftalık okuma noktaların",
                onPin = {
                    NytheronWeeklyRankWidgetProvider.updateAllWidgets(context)
                    val ok = NytheronWeeklyRankWidgetProvider.requestPinWidget(context)
                    onNotify(if (ok) "Rütbe & Hafta widget penceresi açıldı." else "Ana ekrana basılı tutup Widget'lar > Nytheron Library'den ekleyebilirsin.")
                },
            )
            WidgetPinRow(
                title = "Hızlı +Sayfa Gir (Kompakt)",
                subtitle = "Tek dokunuşla günlük sayfa giriş penceresini açar",
                onPin = {
                    NytheronQuickLogWidgetProvider.updateAllWidgets(context)
                    val ok = NytheronQuickLogWidgetProvider.requestPinWidget(context)
                    onNotify(if (ok) "Hızlı +Sayfa Gir widget penceresi açıldı." else "Ana ekrana basılı tutup Widget'lar > Nytheron Library'den ekleyebilirsin.")
                },
            )
        }
    }
}

@Composable
private fun WidgetPinRow(title: String, subtitle: String, onPin: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalButton(
                onClick = onPin,
                modifier = Modifier.height(48.dp),
            ) {
                Text("Ekle")
            }
        }
    }
}

// =========================================================================
// 6. Book Tournament Dialog ("En İyi Kitaplarım Turnuvası")
// =========================================================================

@Composable
fun BookTournamentDialog(
    books: List<UserBook>,
    onDismiss: () -> Unit,
    onOpenBook: (CatalogBook) -> Unit,
) {
    val candidates = remember(books) {
        val finished = books.filter { it.readingStatus == ReadingStatus.READ }
        (if (finished.size >= 2) finished else books).shuffled().take(16)
    }

    var currentRound by remember(candidates) { mutableStateOf(candidates) }
    val nextRoundWinners = remember(candidates) { mutableStateListOf<UserBook>() }
    val eliminated = remember(candidates) { mutableStateListOf<UserBook>() }
    var pairIndex by remember(candidates) { mutableStateOf(0) }
    var champion by remember(candidates) { mutableStateOf<UserBook?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag("book_tournament_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Kitap Turnuvası", fontFamily = LoraFontFamily, style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }

                if (candidates.size < 2) {
                    Text(
                        text = "Turnuva başlatmak için kitaplığında en az 2 kitap olmalı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Tamam") }
                } else if (champion != null) {
                    val champ = champion!!
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "ŞAMPİYON KİTABIN",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                            BookCoverImage(
                                coverUrl = champ.coverUrl,
                                localCoverPath = champ.customLocalCoverPath,
                                title = champ.title,
                                modifier = Modifier.width(104.dp).height(152.dp),
                            )
                            Text(
                                text = champ.title,
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = champ.author,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Button(onClick = {
                                onDismiss()
                                onOpenBook(champ.toCatalogBook())
                            }) {
                                Text("Kitabı İncele")
                            }
                        }
                    }

                    val runnerUps = eliminated.reversed().take(3)
                    if (runnerUps.isNotEmpty()) {
                        Text("Turnuva Podyumu", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        runnerUps.forEachIndexed { idx, b ->
                            Text(
                                text = "${idx + 2}. ${b.title} — ${b.author}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Kapat") }
                } else {
                    val left = currentRound.getOrNull(pairIndex)
                    val right = currentRound.getOrNull(pairIndex + 1)

                    fun advanceWithWinner(winner: UserBook, loser: UserBook?) {
                        nextRoundWinners.add(winner)
                        if (loser != null) eliminated.add(loser)
                        val nextIdx = pairIndex + 2
                        if (nextIdx >= currentRound.size) {
                            if (nextRoundWinners.size == 1) {
                                champion = nextRoundWinners.first()
                            } else {
                                currentRound = nextRoundWinners.toList()
                                nextRoundWinners.clear()
                                pairIndex = 0
                            }
                        } else if (nextIdx == currentRound.lastIndex) {
                            // Odd book gets automatic bye to next round
                            nextRoundWinners.add(currentRound[nextIdx])
                            currentRound = nextRoundWinners.toList()
                            nextRoundWinners.clear()
                            pairIndex = 0
                        } else {
                            pairIndex = nextIdx
                        }
                    }

                    if (left != null && right != null) {
                        Text(
                            text = "Hangisi senin için daha unutulmaz? (${currentRound.size} kitap kaldı)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            TournamentBookChoiceCard(
                                book = left,
                                onSelect = { advanceWithWinner(left, right) },
                                modifier = Modifier.weight(1f).testTag("tournament_left_choice"),
                            )
                            TournamentBookChoiceCard(
                                book = right,
                                onSelect = { advanceWithWinner(right, left) },
                                modifier = Modifier.weight(1f).testTag("tournament_right_choice"),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TournamentBookChoiceCard(
    book: UserBook,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BookCoverImage(
                coverUrl = book.coverUrl,
                localCoverPath = book.customLocalCoverPath,
                title = book.title,
                modifier = Modifier.width(86.dp).height(128.dp),
            )
            Text(
                text = book.title,
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = book.author,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// =========================================================================
// 7. Global Library Note Search Dialog ("Hangi Kitaptaydı?")
// =========================================================================

@Composable
fun GlobalLibrarySearchDialog(
    books: List<UserBook>,
    quotes: List<BookQuote>,
    pageNotes: List<PageReadingNote>,
    vocab: List<VocabEntry>,
    onDismiss: () -> Unit,
    onOpenBook: (CatalogBook) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val hits = remember(query, books, quotes, pageNotes, vocab) {
        searchAcrossAllLibraryNotes(query, books, quotes, pageNotes, vocab)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .testTag("global_library_search_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.ManageSearch, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Hangi Kitaptaydı?", fontFamily = LoraFontFamily, style = MaterialTheme.typography.titleLarge)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Alıntı, not, karakter veya kelime ara...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("global_search_input"),
                )
                if (query.trim().length < 2) {
                    Text(
                        text = "Tüm alıntılarında, sayfa notlarında, karakter defterlerinde ve kelime defterinde anında arama yap.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else if (hits.isEmpty()) {
                    Text(
                        text = "“$query” ile eşleşen bir kayıt bulunamadı.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(hits, key = { it.id }) { hit ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        val foundBook = books.firstOrNull {
                                            it.bookId == hit.bookId || it.id == hit.bookId || it.title == hit.bookTitle
                                        }
                                        if (foundBook != null) {
                                            onDismiss()
                                            onOpenBook(foundBook.toCatalogBook())
                                        }
                                    },
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = hit.type.labelTr.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                        if (hit.pageNumber != null && hit.pageNumber > 0) {
                                            Text(
                                                text = "s. ${hit.pageNumber}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                    Text(
                                        text = hit.title,
                                        fontFamily = LoraFontFamily,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                    Text(
                                        text = hit.snippet,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 8. Finish Date Simulator Dialog ("Kitap Bitirme Simülatörü")
// =========================================================================

@Composable
fun FinishDateSimulatorDialog(
    pagesPerHour: Double?,
    onDismiss: () -> Unit,
) {
    val speedPph = (pagesPerHour ?: 28.0).coerceIn(5.0, 150.0)
    var totalPages by remember { mutableFloatStateOf(360f) }
    var dailyMinutes by remember { mutableFloatStateOf(30f) }

    val pagesPerDay = ((dailyMinutes.toDouble() / 60.0) * speedPph).coerceAtLeast(1.0)
    val daysNeeded = ceil(totalPages.toDouble() / pagesPerDay).toInt().coerceIn(1, 3650)
    val finishDateStr = remember(daysNeeded) {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysNeeded) }
        SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("tr-TR")).format(cal.time)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Calculate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kitap Bitirme Simülatörü", fontFamily = LoraFontFamily)
            }
        },
        text = {
            Column(
                modifier = Modifier.testTag("finish_simulator_dialog"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Okuma hızın: saatte ~${speedPph.toInt()} sayfa",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Column {
                    Text("Kitap Uzunluğu: ${totalPages.toInt()} sayfa", style = MaterialTheme.typography.bodyMedium)
                    Slider(value = totalPages, onValueChange = { totalPages = it }, valueRange = 80f..1400f)
                }
                Column {
                    Text("Günlük Ayıracağın Süre: ${dailyMinutes.toInt()} dk", style = MaterialTheme.typography.bodyMedium)
                    Slider(value = dailyMinutes, onValueChange = { dailyMinutes = it }, valueRange = 10f..180f)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "$daysNeeded günde biter",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Tahmini bitiş: $finishDateStr (~${pagesPerDay.toInt()} syf/gün)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Harika!") }
        },
    )
}
