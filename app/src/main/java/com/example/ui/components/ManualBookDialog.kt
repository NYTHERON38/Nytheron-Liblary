package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ReadingStatus
import com.example.ui.theme.LoraFontFamily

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
) {
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var pageCountText by remember { mutableStateOf("") }
    var yearText by remember { mutableStateOf("") }
    var isbn by remember { mutableStateOf("") }
    var seriesName by remember { mutableStateOf("") }
    var seriesOrderText by remember { mutableStateOf("") }
    var coverUrl by remember { mutableStateOf("") }
    var status by remember { mutableStateOf(ReadingStatus.WANT_TO_READ) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manuel Kitap Ekle", fontFamily = LoraFontFamily) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                    label = { Text("Kapak görseli bağlantısı (isteğe bağlı)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        title.trim(),
                        author.trim(),
                        pageCountText.toIntOrNull(),
                        yearText.toIntOrNull(),
                        isbn.trim().takeIf { it.isNotBlank() },
                        seriesName.trim().takeIf { it.isNotBlank() },
                        seriesOrderText.toIntOrNull(),
                        coverUrl.trim().takeIf { it.isNotBlank() },
                        status,
                    )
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
