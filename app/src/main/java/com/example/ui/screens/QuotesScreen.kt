package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.BookQuote
import com.example.data.model.CatalogBook
import com.example.data.model.QuoteThemeKey
import com.example.data.model.UiState
import com.example.ui.components.EmptyShelfState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.theme.LoraFontFamily
import com.example.ui.utils.QuoteShareUtil
import com.example.ui.utils.quotePaletteFor

@Composable
fun QuotesScreen(
    quotesState: UiState<List<BookQuote>>,
    onBack: () -> Unit,
    onChangeTheme: (String, QuoteThemeKey) -> Unit,
    onDeleteQuote: (String) -> Unit,
    onOpenBook: (CatalogBook) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var pendingDelete by remember { mutableStateOf<BookQuote?>(null) }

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
                    text = "Alıntı Defteri",
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Altını çizdiğiniz cümleler ve paylaşılabilir kartlar",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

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
                val quotes = quotesState.data
                if (quotes.isEmpty()) {
                    EmptyShelfState(
                        title = "Henüz alıntı eklemediniz",
                        subtitle = "Herhangi bir kitap detay sayfasından sevdiğiniz cümleleri kaydedip şık görsel kartlar olarak paylaşabilirsiniz.",
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        items(quotes, key = { it.id }) { quote ->
                            QuoteVisualCard(
                                quote = quote,
                                onSelectTheme = { nextTheme -> onChangeTheme(quote.id, nextTheme) },
                                onShareImage = {
                                    runCatching { QuoteShareUtil.shareQuoteAsImage(context, quote) }
                                        .onFailure { onNotify("Kart paylaşılırken bir hata oluştu.") }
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
private fun QuoteVisualCard(
    quote: BookQuote,
    onSelectTheme: (QuoteThemeKey) -> Unit,
    onShareImage: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onBookClick: () -> Unit,
) {
    val palette = quotePaletteFor(quote.theme)
    val bgTop = Color(palette.bgTop)
    val bgBottom = Color(palette.bgBottom)
    val textColor = Color(palette.textColor)
    val accent = Color(palette.accentColor)
    val muted = Color(palette.mutedColor)

    Surface(
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(bgTop, bgBottom)))
                .padding(20.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.FormatQuote,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(30.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = quote.text,
                fontFamily = LoraFontFamily,
                fontStyle = FontStyle.Italic,
                style = MaterialTheme.typography.titleMedium,
                color = textColor,
            )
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

            Spacer(modifier = Modifier.height(16.dp))

            // Theme dots + actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    QuoteThemeKey.entries.forEach { themeOption ->
                        val optPalette = quotePaletteFor(themeOption)
                        val isSelected = quote.theme == themeOption
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(24.dp)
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

@Composable
fun AddQuoteDialog(
    bookTitle: String,
    defaultPage: Int = 0,
    onDismiss: () -> Unit,
    onConfirm: (text: String, page: Int?, theme: QuoteThemeKey) -> Unit,
) {
    var quoteText by remember { mutableStateOf("") }
    var pageText by remember { mutableStateOf(if (defaultPage > 0) defaultPage.toString() else "") }
    var selectedTheme by remember { mutableStateOf(QuoteThemeKey.FOREST) }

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
                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { if (it.length <= 1500) quoteText = it },
                    label = { Text("Alıntı cümlesi") },
                    placeholder = { Text("Kitaptan sevdiğiniz bir cümle yazın...") },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        QuoteThemeKey.entries.forEach { option ->
                            val pal = quotePaletteFor(option)
                            val selected = selectedTheme == option
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(32.dp)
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
}
