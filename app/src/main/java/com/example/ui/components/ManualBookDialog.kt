package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ReadingStatus
import com.example.data.remote.BookLinkMetadataFetcher
import com.example.ui.theme.LoraFontFamily
import kotlinx.coroutines.launch
import java.net.URLEncoder

@Composable
fun ManualBookDialog(
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        author: String,
        pageCount: Int?,
        publishYear: Int?,
        isbn: String?,
        seriesName: String?,
        seriesOrder: Int?,
        coverUrl: String?,
        status: ReadingStatus,
    ) -> Unit,
    onConfirmDetailed: (
        (
            title: String,
            author: String,
            pageCount: Int?,
            publishYear: Int?,
            isbn: String?,
            seriesName: String?,
            seriesOrder: Int?,
            coverUrl: String?,
            status: ReadingStatus,
            description: String?,
            sourceHost: String?,
            shareToCommunity: Boolean,
        ) -> Unit
    )? = null,
    initialTitle: String = "",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val linkFetcher = remember { BookLinkMetadataFetcher() }

    var bookLink by remember { mutableStateOf("") }
    var isFetchingLink by remember { mutableStateOf(false) }
    var linkStatusMessage by remember { mutableStateOf<String?>(null) }
    var linkIsError by remember { mutableStateOf(false) }

    var title by remember(initialTitle) { mutableStateOf(initialTitle.take(250)) }
    var author by remember { mutableStateOf("") }
    var pageCountText by remember { mutableStateOf("") }
    var yearText by remember { mutableStateOf("") }
    var isbn by remember { mutableStateOf("") }
    var seriesName by remember { mutableStateOf("") }
    var seriesOrderText by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var extractedDescription by remember { mutableStateOf<String?>(null) }
    var extractedSourceHost by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf(ReadingStatus.WANT_TO_READ) }
    var shareToCommunity by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kitap Ekle", fontFamily = LoraFontFamily) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Bookstore link auto-import card (zero AI, real JSON-LD / OpenGraph data)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Link,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Kitap Linkinden Otomatik Doldur",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "Kitapyurdu, D&R, İdefix, BKM veya 1000Kitap linkini yapıştırarak kapak ve bilgileri otomatik çekebilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = bookLink,
                            onValueChange = { if (it.length <= 800) bookLink = it },
                            label = { Text("https://... kitap bağlantısı") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("manual_book_link_input"),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    val url = bookLink.trim()
                                    if (url.isEmpty()) return@FilledTonalButton
                                    scope.launch {
                                        isFetchingLink = true
                                        linkStatusMessage = null
                                        linkIsError = false
                                        linkFetcher.fetchFromUrl(url)
                                            .onSuccess { meta ->
                                                title = meta.title.take(250)
                                                if (!meta.author.isNullOrBlank()) author = meta.author.take(200)
                                                if (meta.pageCount != null) pageCountText = meta.pageCount.toString()
                                                if (meta.publishYear != null) yearText = meta.publishYear.toString()
                                                if (!meta.isbn.isNullOrBlank()) isbn = meta.isbn.take(32)
                                                if (!meta.coverUrl.isNullOrBlank()) coverUrl = meta.coverUrl.take(500)
                                                extractedDescription = meta.description
                                                extractedSourceHost = meta.sourceHost
                                                linkStatusMessage = "Bilgiler başarıyla çekildi. Eksik alan varsa düzenleyebilirsin."
                                                linkIsError = false
                                            }
                                            .onFailure { err ->
                                                linkStatusMessage = err.localizedMessage
                                                    ?: "Bağlantıdan bilgiler çekilemedi."
                                                linkIsError = true
                                            }
                                        isFetchingLink = false
                                    }
                                },
                                enabled = bookLink.trim().length >= 8 && !isFetchingLink,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("manual_book_fetch_link_button"),
                            ) {
                                if (isFetchingLink) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Çekiliyor...")
                                } else {
                                    Text("Bilgileri Çek", maxLines = 1)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val searchTerm = title.trim().ifBlank { initialTitle.trim() }.ifBlank { "kitap" }
                                    val encoded = runCatching {
                                        URLEncoder.encode("$searchTerm kitap", "UTF-8")
                                    }.getOrDefault(searchTerm)
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://www.google.com/search?q=$encoded"),
                                    )
                                    runCatching { context.startActivity(intent) }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("manual_book_web_search_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = "Tarayıcıda kitap ara",
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Ara", maxLines = 1)
                            }
                        }
                        if (!linkStatusMessage.isNullOrBlank()) {
                            Text(
                                text = linkStatusMessage.orEmpty(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (linkIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }

                if (coverUrl.trim().startsWith("https://")) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BookCoverImage(
                            coverUrl = coverUrl.trim(),
                            title = title.ifBlank { "Kitap Kapağı" },
                            cornerRadius = 8.dp,
                            modifier = Modifier
                                .width(46.dp)
                                .height(68.dp),
                        )
                        Text(
                            text = "Kapak önizlemesi hazır",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 250) title = it },
                    label = { Text("Kitap adı *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_book_title_input"),
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { if (it.length <= 200) author = it },
                    label = { Text("Yazar adı *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("manual_book_author_input"),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ReadingStatus.entries.forEach { st ->
                        val selected = status == st
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { status = st },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = st.shortLabelTr,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pageCountText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) pageCountText = it },
                        label = { Text("Sayfa") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = yearText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) yearText = it },
                        label = { Text("Yayın yılı") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = seriesName,
                        onValueChange = { if (it.length <= 120) seriesName = it },
                        label = { Text("Seri adı (isteğe bağlı)") },
                        singleLine = true,
                        modifier = Modifier.weight(1.8f),
                    )
                    OutlinedTextField(
                        value = seriesOrderText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) seriesOrderText = it },
                        label = { Text("Sıra") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f),
                    )
                }
                OutlinedTextField(
                    value = isbn,
                    onValueChange = { if (it.length <= 32) isbn = it },
                    label = { Text("ISBN (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = coverUrl,
                    onValueChange = { if (it.length <= 500) coverUrl = it },
                    label = { Text("Kapak görseli bağlantısı (https://)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { shareToCommunity = !shareToCommunity }
                        .padding(vertical = 4.dp),
                ) {
                    Checkbox(
                        checked = shareToCommunity,
                        onCheckedChange = { shareToCommunity = it },
                        modifier = Modifier.testTag("manual_book_share_community_checkbox"),
                    )
                    Column {
                        Text(
                            text = "Topluluk kataloğuyla paylaş",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Diğer kullanıcılar da bu kitabı aramada doğrudan bulabilsin",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanAuthor = author.trim()
                    val cleanPages = pageCountText.toIntOrNull()
                    val cleanYear = yearText.toIntOrNull()
                    val cleanIsbn = isbn.trim().takeIf { it.isNotBlank() }
                    val cleanSeries = seriesName.trim().takeIf { it.isNotBlank() }
                    val cleanOrder = seriesOrderText.toIntOrNull()
                    val cleanCover = coverUrl.trim().takeIf { it.startsWith("https://") }
                    if (onConfirmDetailed != null) {
                        onConfirmDetailed(
                            cleanTitle,
                            cleanAuthor,
                            cleanPages,
                            cleanYear,
                            cleanIsbn,
                            cleanSeries,
                            cleanOrder,
                            cleanCover,
                            status,
                            extractedDescription,
                            extractedSourceHost,
                            shareToCommunity,
                        )
                    } else {
                        onConfirm(
                            cleanTitle,
                            cleanAuthor,
                            cleanPages,
                            cleanYear,
                            cleanIsbn,
                            cleanSeries,
                            cleanOrder,
                            cleanCover,
                            status,
                        )
                    }
                },
                enabled = title.trim().isNotEmpty() && author.trim().isNotEmpty(),
                modifier = Modifier.testTag("manual_book_save_button"),
            ) { Text("Kitaplığa Ekle") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}
