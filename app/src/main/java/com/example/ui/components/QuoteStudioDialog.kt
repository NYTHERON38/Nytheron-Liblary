package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.rememberAsyncImagePainter
import com.example.data.model.BookQuote
import com.example.data.model.QuoteAlignment
import com.example.data.model.QuoteExportAspect
import com.example.data.model.QuoteFontStyle
import com.example.data.model.QuoteHighlightColor
import com.example.data.model.QuoteThemeKey
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.utils.LocalImageStorageUtil
import com.example.ui.utils.QuoteShareUtil
import com.example.ui.utils.quotePaletteFor
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun QuoteStudioDialog(
    quote: BookQuote,
    readerName: String,
    onDismiss: () -> Unit,
    onSaveStudio: (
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
    ) -> Unit,
    onShareToClub: ((BookQuote) -> Unit)? = null,
    onNotify: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var quoteText by remember(quote.id) { mutableStateOf(quote.text) }
    var selectedTheme by remember(quote.id) { mutableStateOf(quote.theme) }
    var highlightText by remember(quote.id) { mutableStateOf(quote.highlightText.orEmpty()) }
    var highlightColor by remember(quote.id) { mutableStateOf(QuoteHighlightColor.fromKey(quote.highlightColorKey)) }
    var fontStyle by remember(quote.id) { mutableStateOf(QuoteFontStyle.fromKey(quote.fontStyleKey)) }
    var alignment by remember(quote.id) { mutableStateOf(QuoteAlignment.fromKey(quote.alignmentKey)) }
    var personalNote by remember(quote.id) { mutableStateOf(quote.personalNote.orEmpty()) }
    var tagsRaw by remember(quote.id) { mutableStateOf(quote.tags.joinToString(", ")) }
    var isFavorite by remember(quote.id) { mutableStateOf(quote.isFavorite) }
    var showCover by remember(quote.id) { mutableStateOf(quote.showCover) }
    var showSignature by remember(quote.id) { mutableStateOf(quote.showSignature) }
    var customBgPath by remember(quote.id) { mutableStateOf(quote.customBgPath) }
    var selectedAspect by remember { mutableStateOf(QuoteExportAspect.STORY_9_16) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val savedPath = LocalImageStorageUtil.copyPickedImageToAppStorage(
                    context = context,
                    uri = uri,
                    prefix = "quote_bg",
                )
                if (savedPath != null) {
                    customBgPath = savedPath
                    onNotify("Galeri arka planı eklendi.")
                } else {
                    onNotify("Fotoğraf yüklenemedi.")
                }
            }
        }
    }

    val previewQuote = remember(
        quote, quoteText, selectedTheme, highlightText, highlightColor,
        fontStyle, alignment, personalNote, tagsRaw, isFavorite, showCover, showSignature, customBgPath,
    ) {
        quote.copy(
            text = quoteText.trim().ifBlank { quote.text },
            themeKey = selectedTheme.key,
            highlightText = highlightText.trim().takeIf { it.isNotBlank() },
            highlightColorKey = highlightColor.key,
            fontStyleKey = fontStyle.key,
            alignmentKey = alignment.key,
            personalNote = personalNote.trim().takeIf { it.isNotBlank() },
            tags = tagsRaw.split(",").map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.take(6),
            isFavorite = isFavorite,
            showCover = showCover,
            showSignature = showSignature,
            customBgPath = customBgPath,
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 18.dp)
                .testTag("quote_studio_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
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
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Alıntı Stüdyosu",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { isFavorite = !isFavorite },
                            modifier = Modifier.testTag("studio_favorite_toggle"),
                        ) {
                            Icon(
                                imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favori alıntı",
                                tint = if (isFavorite) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                        }
                    }
                }

                // Live Preview Card
                StudioLivePreviewCard(
                    quote = previewQuote,
                    readerName = readerName,
                )

                // 8 Themes + Custom Gallery Background
                Text("Tema & Arka Plan", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    QuoteThemeKey.entries.forEach { option ->
                        val pal = quotePaletteFor(option)
                        val isSelected = selectedTheme == option && customBgPath.isNullOrBlank()
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedTheme = option
                                    customBgPath = null
                                }
                                .padding(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(Color(pal.bgTop), Color(pal.bgBottom))))
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape,
                                    ),
                            )
                            Text(
                                text = option.labelTr.substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_pick_photo_button"),
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (customBgPath.isNullOrBlank()) "Galeriden Arka Plan" else "Fotoğrafı Değiştir")
                    }
                    if (!customBgPath.isNullOrBlank()) {
                        OutlinedButton(onClick = { customBgPath = null }) {
                            Text("Kaldır")
                        }
                    }
                }

                // Font Style & Alignment
                Text("Yazı Tipi & Hizalama", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuoteFontStyle.entries.forEach { fs ->
                        FilterChip(
                            selected = fontStyle == fs,
                            onClick = { fontStyle = fs },
                            label = { Text(fs.labelTr) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuoteAlignment.entries.forEach { al ->
                        FilterChip(
                            selected = alignment == al,
                            onClick = { alignment = al },
                            label = { Text(al.labelTr) },
                        )
                    }
                }

                // Quote text edit & Fosforlu Kalem Highlighter
                OutlinedTextField(
                    value = quoteText,
                    onValueChange = { if (it.length <= 1500) quoteText = it },
                    label = { Text("Alıntı Metni") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )

                Text("Fosforlu Kalem Vurgusu", style = MaterialTheme.typography.labelLarge)
                OutlinedTextField(
                    value = highlightText,
                    onValueChange = { if (it.length <= 160) highlightText = it },
                    label = { Text("Vurgulanacak kelime veya ifade") },
                    placeholder = { Text("Alıntı içinden öne çıkacak kısa kısım...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_highlight_input"),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuoteHighlightColor.entries.forEach { hc ->
                        FilterChip(
                            selected = highlightColor == hc,
                            onClick = { highlightColor = hc },
                            label = { Text(hc.labelTr) },
                        )
                    }
                }

                // Personal Note & Tags
                OutlinedTextField(
                    value = personalNote,
                    onValueChange = { if (it.length <= 300) personalNote = it },
                    label = { Text("Kişisel Yorumun (isteğe bağlı)") },
                    placeholder = { Text("Bu cümle sana ne hissettirdi?") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tagsRaw,
                    onValueChange = { if (it.length <= 120) tagsRaw = it },
                    label = { Text("Etiketler (virgülle ayır)") },
                    placeholder = { Text("felsefe, ilham, favori") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Okur İmzasını Göster", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = showSignature, onCheckedChange = { showSignature = it })
                }

                // Multi-aspect Share Bar
                Text("Paylaşım Boyutu", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuoteExportAspect.entries.forEach { asp ->
                        FilterChip(
                            selected = selectedAspect == asp,
                            onClick = { selectedAspect = asp },
                            label = { Text(asp.labelTr) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = {
                            runCatching {
                                QuoteShareUtil.shareQuoteAsImage(
                                    context = context,
                                    quote = previewQuote,
                                    aspect = selectedAspect,
                                    readerSignature = readerName,
                                )
                            }.onFailure {
                                onNotify("Görsel kart paylaşılırken hata oluştu.")
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_export_share_button"),
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Kartı Paylaş")
                    }
                    if (onShareToClub != null) {
                        OutlinedButton(
                            onClick = { onShareToClub(previewQuote) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Kulüp Duvarı")
                        }
                    }
                }

                Button(
                    onClick = {
                        onSaveStudio(
                            previewQuote.text,
                            previewQuote.themeKey,
                            previewQuote.highlightText,
                            previewQuote.highlightColorKey,
                            previewQuote.fontStyleKey,
                            previewQuote.alignmentKey,
                            previewQuote.personalNote,
                            previewQuote.tags,
                            previewQuote.isFavorite,
                            previewQuote.showCover,
                            previewQuote.showSignature,
                            previewQuote.customBgPath,
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("studio_save_button"),
                ) {
                    Text("Tasarımı Kaydet")
                }
            }
        }
    }
}

@Composable
private fun StudioLivePreviewCard(
    quote: BookQuote,
    readerName: String,
) {
    val palette = quotePaletteFor(quote.theme)
    val hasCustomBg = !quote.customBgPath.isNullOrBlank() && File(quote.customBgPath).exists()
    val textColor = if (hasCustomBg) Color(0xFFFAF6EE) else Color(palette.textColor)
    val accentColor = if (hasCustomBg) Color(0xFFE5B869) else Color(palette.accentColor)
    val mutedColor = if (hasCustomBg) Color(0xFFD5DCE8) else Color(palette.mutedColor)

    val fontStyle = QuoteFontStyle.fromKey(quote.fontStyleKey)
    val composeFont = when (fontStyle) {
        QuoteFontStyle.SERIF_LORA, QuoteFontStyle.ITALIC_CLASSIC -> LoraFontFamily
        QuoteFontStyle.SANS_MODERN -> PlusJakartaSansFontFamily
        QuoteFontStyle.TYPEWRITER_MONO -> FontFamily.Monospace
    }
    val composeItalic = if (fontStyle == QuoteFontStyle.ITALIC_CLASSIC) FontStyle.Italic else FontStyle.Normal
    val alignment = QuoteAlignment.fromKey(quote.alignmentKey)
    val textAlign = if (alignment == QuoteAlignment.CENTER) TextAlign.Center else TextAlign.Start
    val hAlign = if (alignment == QuoteAlignment.CENTER) Alignment.CenterHorizontally else Alignment.Start

    val highlightColor = QuoteHighlightColor.fromKey(quote.highlightColorKey)
    val highlightPhrase = quote.highlightText?.trim().orEmpty()
    val annotated = remember(quote.text, highlightPhrase, highlightColor) {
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

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(Color(palette.bgTop), Color(palette.bgBottom)))),
    ) {
        if (hasCustomBg) {
            Image(
                painter = rememberAsyncImagePainter(File(quote.customBgPath!!)),
                contentDescription = "Seçilen özel arka plan",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0xA608101E)),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = hAlign,
        ) {
            Icon(
                imageVector = Icons.Rounded.FormatQuote,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = annotated,
                fontFamily = composeFont,
                fontStyle = composeItalic,
                textAlign = textAlign,
                style = MaterialTheme.typography.titleMedium,
                color = textColor,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(accentColor),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = quote.bookTitle,
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.SemiBold,
                textAlign = textAlign,
                style = MaterialTheme.typography.titleSmall,
                color = textColor,
            )
            Text(
                text = buildString {
                    append(quote.bookAuthor)
                    if ((quote.pageNumber ?: 0L) > 0L) append(" • s. ${quote.pageNumber}")
                },
                textAlign = textAlign,
                style = MaterialTheme.typography.bodySmall,
                color = mutedColor,
            )
            if (!quote.personalNote.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Not: ${quote.personalNote}",
                    style = MaterialTheme.typography.labelSmall,
                    fontStyle = FontStyle.Italic,
                    textAlign = textAlign,
                    color = mutedColor,
                )
            }
            if (quote.showSignature && readerName.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "NYTHERON LIBRARY • ${readerName.uppercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                )
            }
        }
    }
}
