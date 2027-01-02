package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.data.model.BookQuote
import com.example.data.model.CatalogBook
import com.example.data.model.ClassicQuotesPool
import com.example.data.model.CuratedClassicQuote
import com.example.data.model.QuoteAlignment
import com.example.data.model.QuoteFontStyle
import com.example.data.model.QuoteHighlightColor
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.QuoteThemeKey
import com.example.data.model.UiState
import com.example.ui.components.EmptyShelfState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.components.QuoteStudioDialog
import com.example.ui.components.VoiceDictationIconButton
import com.example.ui.components.rememberVoiceDictationLauncher
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.utils.QuoteShareUtil
import com.example.ui.utils.quotePaletteFor
import com.example.util.BookJournalPdfExporter
import java.io.File

private enum class QuotesFilterTab(val labelTr: String) {
    ALL("Alıntılarım"),
    FAVORITES("Favoriler"),
    CLASSICS("156 Klasik"),
}

@Composable
fun QuotesScreen(
    quotesState: UiState<List<BookQuote>>,
    onBack: () -> Unit,
    onChangeTheme: (String, QuoteThemeKey) -> Unit,
    onDeleteQuote: (String) -> Unit,
    onOpenBook: (CatalogBook) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
    readerName: String = "",
    userSeed: String = "nytheron",
    onToggleFavorite: ((BookQuote) -> Unit)? = null,
    onSaveStudio: ((
        quoteId: String,
        text: String,
        themeKey: String,
        highlightText: String?,
        highlightColorKey: String?,
        fontStyleKey: String?,
        alignmentKey: String?,
        personalNote: String?,
        tags: List<String>,
        isFavorite: Boolean,
        showCover: Boolean,
        showSignature: Boolean,
        customBgPath: String?,
    ) -> Unit)? = null,
    onShareToClub: ((BookQuote) -> Unit)? = null,
    onSaveClassicToMine: ((CuratedClassicQuote) -> Unit)? = null,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<BookQuote?>(null) }
    var editingStudioQuote by remember { mutableStateOf<BookQuote?>(null) }
    var selectedTab by remember { mutableStateOf(QuotesFilterTab.ALL) }
    var selectedTag by remember { mutableStateOf<String?>(null) }

    val shuffledClassics = remember(userSeed) {
        ClassicQuotesPool.shuffledForUser(userSeed, 0)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("quotes_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Alıntı Stüdyosu",
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Özelleştirilebilir kartlar, fosforlu vurgu ve 156 klasik seçki",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = {
                    val savedQuotes = (quotesState as? UiState.Success)?.data.orEmpty()
                    val exportList = if (selectedTab == QuotesFilterTab.FAVORITES) {
                        savedQuotes.filter { it.isFavorite }
                    } else {
                        savedQuotes
                    }
                    if (exportList.isEmpty()) {
                        onNotify("PDF oluşturmak için önce en az bir alıntı kaydetmelisin.")
                    } else {
                        BookJournalPdfExporter.exportQuotesAnthologyPdf(
                            context = context,
                            quotes = exportList,
                            anthologyTitle = if (selectedTab == QuotesFilterTab.FAVORITES) "Favori Alıntılarım" else "Alıntı Defterim",
                        ).onSuccess { pdfFile ->
                            runCatching {
                                BookJournalPdfExporter.sharePdfFile(context, pdfFile, "Nytheron Alıntı Defterim")
                            }.onFailure {
                                onNotify("PDF paylaşılırken bir sorun oluştu.")
                            }
                        }.onFailure {
                            onNotify("PDF oluşturulamadı.")
                        }
                    }
                },
                modifier = Modifier.testTag("quotes_export_pdf_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureAsPdf,
                    contentDescription = "Alıntıları PDF olarak dışa aktar",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Mode tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QuotesFilterTab.entries.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = {
                        selectedTab = tab
                        selectedTag = null
                    },
                    label = { Text(tab.labelTr) },
                    modifier = Modifier.testTag("quotes_tab_${tab.name.lowercase()}"),
                )
            }
        }

        if (selectedTab == QuotesFilterTab.CLASSICS) {
            val classicTags = remember(shuffledClassics) {
                shuffledClassics.map { it.tag }.distinct().take(12)
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedTag == null,
                    onClick = { selectedTag = null },
                    label = { Text("Tümü (${shuffledClassics.size})") },
                )
                classicTags.forEach { tag ->
                    FilterChip(
                        selected = selectedTag == tag,
                        onClick = { selectedTag = if (selectedTag == tag) null else tag },
                        label = { Text("#$tag") },
                    )
                }
            }
            val visibleClassics = remember(shuffledClassics, selectedTag) {
                if (selectedTag == null) shuffledClassics else shuffledClassics.filter { it.tag == selectedTag }
            }
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(visibleClassics, key = { it.id }) { classic ->
                    ClassicQuoteCard(
                        classic = classic,
                        onSave = { onSaveClassicToMine?.invoke(classic) },
                        onShareImage = {
                            val asQuote = BookQuote(
                                id = classic.id,
                                bookId = classic.id,
                                bookTitle = classic.bookTitle,
                                bookAuthor = classic.bookAuthor,
                                text = classic.text,
                                themeKey = QuoteThemeKey.NIGHT.key,
                                showSignature = true,
                            )
                            runCatching {
                                QuoteShareUtil.shareQuoteAsImage(context, asQuote, readerSignature = readerName)
                            }.onFailure { onNotify("Kart paylaşılamadı.") }
                        },
                        onCopy = {
                            QuoteShareUtil.copyText(
                                context,
                                "Klasik Alıntı",
                                "“${classic.text}” — ${classic.bookTitle}, ${classic.bookAuthor}",
                            )
                            onNotify("Klasik alıntı kopyalandı.")
                        },
                    )
                }
            }
        } else {
            when (quotesState) {
                is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                }

                is UiState.Error -> {
                    ErrorRetryBanner(
                        message = quotesState.message,
                        onRetry = {},
                        modifier = Modifier.padding(20.dp),
                    )
                }

                is UiState.Success -> {
                    val allQuotes = quotesState.data
                    val allTags = remember(allQuotes) {
                        allQuotes.flatMap { it.tags }.distinct().take(12)
                    }
                    if (allTags.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            FilterChip(
                                selected = selectedTag == null,
                                onClick = { selectedTag = null },
                                label = { Text("Tümü") },
                            )
                            allTags.forEach { tag ->
                                FilterChip(
                                    selected = selectedTag == tag,
                                    onClick = { selectedTag = if (selectedTag == tag) null else tag },
                                    label = { Text("#$tag") },
                                )
                            }
                        }
                    }

                    val filtered = remember(allQuotes, selectedTab, selectedTag) {
                        allQuotes.filter { q ->
                            val matchesFav = selectedTab != QuotesFilterTab.FAVORITES || q.isFavorite
                            val matchesTag = selectedTag == null || q.tags.contains(selectedTag)
                            matchesFav && matchesTag
                        }
                    }

                    if (filtered.isEmpty()) {
                        EmptyShelfState(
                            title = if (selectedTab == QuotesFilterTab.FAVORITES) "Henüz favori alıntın yok" else "Henüz alıntı eklemedin",
                            subtitle = "Kitap detayından alıntı ekleyebilir veya '156 Klasik' sekmesinden beğendiğin sözleri defterine kaydedebilirsin.",
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(filtered, key = { it.id }) { quote ->
                                QuoteVisualCard(
                                    quote = quote,
                                    onSelectTheme = { nextTheme -> onChangeTheme(quote.id, nextTheme) },
                                    onOpenStudio = { editingStudioQuote = quote },
                                    onToggleFavorite = { onToggleFavorite?.invoke(quote) },
                                    onShareToClub = onShareToClub?.let { cb -> { cb(quote) } },
                                    onShareImage = {
                                        runCatching {
                                            QuoteShareUtil.shareQuoteAsImage(
                                                context = context,
                                                quote = quote,
                                                readerSignature = readerName,
                                            )
                                        }.onFailure { onNotify("Kart paylaşılırken bir hata oluştu.") }
                                    },
                                    onCopy = {
                                        val copyBody = "“${quote.text}” — ${quote.bookTitle}, ${quote.bookAuthor}"
                                        QuoteShareUtil.copyText(context, "Kitap Alıntısı", copyBody)
                                        onNotify("Alıntı panoya kopyalandı.")
                                    },
                                    onDelete = { pendingDelete = quote },
                                    onBookClick = {
                                        onOpenBook(
                                            CatalogBook(
                                                bookId = quote.bookId,
                                                workKey = "/works/${quote.bookId}",
                                                title = quote.bookTitle,
                                                author = quote.bookAuthor,
                                            )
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

    editingStudioQuote?.let { targetQuote ->
        QuoteStudioDialog(
            quote = targetQuote,
            readerName = readerName,
            onDismiss = { editingStudioQuote = null },
            onSaveStudio = { text, themeKey, hlText, hlColor, fontKey, alignKey, note, tags, isFav, showCov, showSig, bgPath ->
                if (onSaveStudio != null) {
                    onSaveStudio(
                        targetQuote.id, text, themeKey, hlText, hlColor,
                        fontKey, alignKey, note, tags, isFav, showCov, showSig, bgPath,
                    )
                } else {
                    onChangeTheme(targetQuote.id, QuoteThemeKey.fromKey(themeKey))
                }
            },
            onShareToClub = onShareToClub,
            onNotify = onNotify,
        )
    }

    pendingDelete?.let { quote ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Alıntıyı Sil", fontFamily = LoraFontFamily) },
            text = { Text("Bu alıntıyı defterinizden kaldırmak istediğinize emin misiniz?") },
            confirmButton = {
                Button(onClick = {
                    onDeleteQuote(quote.id)
                    pendingDelete = null
                }) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
private fun ClassicQuoteCard(
    classic: CuratedClassicQuote,
    onSave: () -> Unit,
    onShareImage: () -> Unit,
    onCopy: () -> Unit,
) {
    val palette = quotePaletteFor(QuoteThemeKey.NIGHT)
    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 3.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(palette.bgTop), Color(palette.bgBottom))))
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatQuote,
                    contentDescription = null,
                    tint = Color(palette.accentColor),
                    modifier = Modifier.size(28.dp),
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color(palette.accentColor).copy(alpha = 0.18f),
                ) {
                    Text(
                        text = "#${classic.tag}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(palette.accentColor),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = classic.text,
                fontFamily = LoraFontFamily,
                fontStyle = FontStyle.Italic,
                style = MaterialTheme.typography.titleMedium,
                color = Color(palette.textColor),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = classic.bookTitle,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.SemiBold,
                style = MaterialTheme.typography.titleSmall,
                color = Color(palette.textColor),
            )
            Text(
                text = classic.bookAuthor,
                style = MaterialTheme.typography.bodySmall,
                color = Color(palette.mutedColor),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onSave) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = "Alıntılarıma kaydet",
                        tint = Color(palette.accentColor),
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = "Kopyala",
                        tint = Color(palette.textColor).copy(alpha = 0.85f),
                    )
                }
                IconButton(onClick = onShareImage) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = "Kart olarak paylaş",
                        tint = Color(palette.accentColor),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuoteVisualCard(
    quote: BookQuote,
    onSelectTheme: (QuoteThemeKey) -> Unit,
    onOpenStudio: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShareToClub: (() -> Unit)?,
    onShareImage: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onBookClick: () -> Unit,
) {
    val palette = quotePaletteFor(quote.theme)
    val hasCustomBg = !quote.customBgPath.isNullOrBlank() && File(quote.customBgPath).exists()
    val textColor = if (hasCustomBg) Color(0xFFFAF6EE) else Color(palette.textColor)
    val accent = if (hasCustomBg) Color(0xFFE5B869) else Color(palette.accentColor)
    val muted = if (hasCustomBg) Color(0xFFD5DCE8) else Color(palette.mutedColor)

    val fontStyle = QuoteFontStyle.fromKey(quote.fontStyleKey)
    val fontFamily = when (fontStyle) {
        QuoteFontStyle.SERIF_LORA, QuoteFontStyle.ITALIC_CLASSIC -> LoraFontFamily
        QuoteFontStyle.SANS_MODERN -> PlusJakartaSansFontFamily
        QuoteFontStyle.TYPEWRITER_MONO -> FontFamily.Monospace
    }
    val isCentered = QuoteAlignment.fromKey(quote.alignmentKey) == QuoteAlignment.CENTER
    val highlightColor = QuoteHighlightColor.fromKey(quote.highlightColorKey)
    val highlightPhrase = quote.highlightText?.trim().orEmpty()

    val annotatedText = remember(quote.text, highlightPhrase, highlightColor) {
        buildAnnotatedString {
            if (highlightColor != QuoteHighlightColor.NONE && highlightPhrase.length >= 2) {
                val idx = quote.text.indexOf(highlightPhrase, ignoreCase = true)
                if (idx >= 0) {
                    append(quote.text.substring(0, idx))
                    withStyle(SpanStyle(background = Color(highlightColor.hex))) {
                        append(quote.text.substring(idx, (idx + highlightPhrase.length).coerceAtMost(quote.text.length)))
                    }
                    append(quote.text.substring((idx + highlightPhrase.length).coerceAtMost(quote.text.length)))
                } else {
                    append(quote.text)
                }
            } else {
                append(quote.text)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(Color(palette.bgTop), Color(palette.bgBottom)))),
        ) {
            if (hasCustomBg) {
                Image(
                    painter = rememberAsyncImagePainter(File(quote.customBgPath!!)),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(modifier = Modifier.matchParentSize().background(Color(0xA608101E)))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = if (isCentered) Alignment.CenterHorizontally else Alignment.Start,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatQuote,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(30.dp),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier.testTag("favorite_quote_${quote.id}"),
                        ) {
                            Icon(
                                imageVector = if (quote.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favori",
                                tint = if (quote.isFavorite) Color(0xFFFF6B81) else muted,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        IconButton(
                            onClick = onOpenStudio,
                            modifier = Modifier.testTag("open_quote_studio_${quote.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "Alıntı Stüdyosunda Özelleştir",
                                tint = accent,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = annotatedText,
                    fontFamily = fontFamily,
                    fontStyle = if (fontStyle == QuoteFontStyle.ITALIC_CLASSIC || fontStyle == QuoteFontStyle.SERIF_LORA) FontStyle.Italic else FontStyle.Normal,
                    textAlign = if (isCentered) TextAlign.Center else TextAlign.Start,
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                )
                if (!quote.personalNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Not: ${quote.personalNote}",
                        style = MaterialTheme.typography.bodySmall,
                        fontStyle = FontStyle.Italic,
                        color = muted,
                    )
                }
                if (quote.tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quote.tags.take(4).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = accent.copy(alpha = 0.16f),
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(2.5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(accent),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onBookClick),
                    horizontalAlignment = if (isCentered) Alignment.CenterHorizontally else Alignment.Start,
                ) {
                    Text(
                        text = quote.bookTitle,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = textColor,
                    )
                    Text(
                        text = buildString {
                            append(quote.bookAuthor)
                            if (quote.pageNumber != null && quote.pageNumber > 0L) {
                                append(" • s. ${quote.pageNumber}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = muted,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Theme swatches + action icons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        QuoteThemeKey.entries.forEach { themeOption ->
                            val optPalette = quotePaletteFor(themeOption)
                            val isSelected = quote.theme == themeOption
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(optPalette.bgBottom))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) accent else Color.White.copy(alpha = 0.45f),
                                        shape = CircleShape,
                                    )
                                    .clickable { onSelectTheme(themeOption) },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onShareToClub != null) {
                            IconButton(onClick = onShareToClub) {
                                Icon(
                                    imageVector = Icons.Rounded.Public,
                                    contentDescription = "Kulüp duvarında paylaş",
                                    tint = textColor.copy(alpha = 0.9f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        IconButton(onClick = onCopy) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Alıntıyı kopyala",
                                tint = textColor.copy(alpha = 0.9f),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        IconButton(
                            onClick = onShareImage,
                            modifier = Modifier.testTag("share_quote_card_${quote.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "Görsel kart olarak paylaş",
                                tint = accent,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Alıntıyı sil",
                                tint = muted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddQuoteDialog(
    bookTitle: String,
    defaultPage: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (text: String, page: Int?, theme: QuoteThemeKey) -> Unit,
) {
    var quoteText by remember { mutableStateOf("") }
    var pageText by remember { mutableStateOf(if (defaultPage > 0) defaultPage.toString() else "") }
    var selectedTheme by remember { mutableStateOf(QuoteThemeKey.NIGHT) }
    var showOcrScanner by remember { mutableStateOf(false) }
    var voiceFeedback by remember { mutableStateOf<String?>(null) }

    val launchVoiceDictation = rememberVoiceDictationLauncher(
        promptText = "Kitap alıntısını söyleyin…",
        onResult = { spoken ->
            voiceFeedback = null
            quoteText = if (quoteText.isBlank()) spoken else "${quoteText.trimEnd()} $spoken".take(1500)
        },
        onUnavailable = { msg -> voiceFeedback = msg },
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Alıntı Ekle", fontFamily = LoraFontFamily) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = bookTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )

                // Quick capture tools: OCR Book Page Scan + Voice Dictation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilledTonalButton(
                        onClick = { showOcrScanner = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_quote_ocr_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DocumentScanner,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sayfadan Tara", maxLines = 1)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        VoiceDictationIconButton(
                            onClick = launchVoiceDictation,
                            contentDescription = "Alıntıyı sesle yazdır",
                            modifier = Modifier.testTag("add_quote_voice_button"),
                        )
                    }
                }

                if (!voiceFeedback.isNullOrBlank()) {
                    Text(
                        text = voiceFeedback.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { if (it.length <= 1500) quoteText = it },
                    label = { Text("Alıntı cümlesi") },
                    placeholder = { Text("Yazın, sayfadan tarayın veya sesle söyleyin...") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quote_text_input"),
                )
                OutlinedTextField(
                    value = pageText,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) pageText = it },
                    label = { Text("Sayfa numarası (isteğe bağlı)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Kart Teması",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        QuoteThemeKey.entries.forEach { option ->
                            val pal = quotePaletteFor(option)
                            val selected = selectedTheme == option
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(pal.bgBottom))
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedTheme = option },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(quoteText.trim(), pageText.toIntOrNull(), selectedTheme)
                },
                enabled = quoteText.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_save_quote_button"),
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )

    if (showOcrScanner) {
        Dialog(
            onDismissRequest = { showOcrScanner = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            QuoteOcrScannerDialog(
                onQuoteExtracted = { extracted ->
                    quoteText = if (quoteText.isBlank()) extracted.take(1500)
                    else "${quoteText.trimEnd()}\n$extracted".take(1500)
                    showOcrScanner = false
                },
                onClose = { showOcrScanner = false },
            )
        }
    }
}
