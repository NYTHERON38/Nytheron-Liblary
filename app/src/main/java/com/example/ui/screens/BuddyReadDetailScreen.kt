package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BuddyRead
import com.example.data.model.BuddyReadNote
import com.example.data.model.UiState
import com.example.ui.components.BookCoverImage
import com.example.ui.theme.LoraFontFamily

/**
 * 2-person Buddy Read detail room with side-by-side live progress & spoiler-protected chapter notes.
 * Partner notes anchored to pages ahead of the reader's current page stay locked until reached or explicitly tapped.
 */
@Composable
fun BuddyReadDetailScreen(
    buddyRead: BuddyRead,
    currentUserId: String,
    notesState: UiState<List<BuddyReadNote>>,
    onBack: () -> Unit,
    onUpdateMyPage: (Int) -> Unit,
    onAddNote: (pageNumber: Int, text: String) -> Unit,
    onDeleteBuddyRead: () -> Unit,
    isAdmin: Boolean = false,
    onDeleteNote: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val myPage = buddyRead.myPage(currentUserId)
    val partnerPage = buddyRead.partnerCurrentPage(currentUserId)
    val partnerName = buddyRead.partnerDisplayName(currentUserId)
    val totalPages = (buddyRead.pageCount?.toInt() ?: 0).coerceAtLeast(maxOf(myPage, partnerPage, 1))

    var showPageDialog by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var manuallyRevealedNoteIds by remember { mutableStateOf(setOf<String>()) }

    val notes = (notesState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("buddy_read_detail_screen"),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("buddy_read_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                    Text(
                        text = "Ortak Okuma",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("buddy_read_delete_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Ortak okumayı bitir",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        // Book & dual progress card
        item(key = "book_progress") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        BookCoverImage(
                            coverUrl = buddyRead.coverUrl,
                            title = buddyRead.bookTitle,
                            modifier = Modifier
                                .width(58.dp)
                                .height(86.dp),
                            cornerRadius = 10.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = buddyRead.bookTitle,
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = buddyRead.bookAuthor,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "$partnerName ile birlikte okunuyor",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    // My progress
                    ParticipantProgressBar(
                        label = "Sen",
                        page = myPage,
                        totalPages = totalPages,
                        barColor = MaterialTheme.colorScheme.primary,
                    )

                    // Partner progress
                    ParticipantProgressBar(
                        label = partnerName,
                        page = partnerPage,
                        totalPages = totalPages,
                        barColor = MaterialTheme.colorScheme.secondary,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = { showPageDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("buddy_read_update_page_button"),
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Sayfamı Güncelle", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { showNoteDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("buddy_read_add_note_button"),
                        ) {
                            Icon(Icons.Rounded.AddComment, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Bölüm Notu", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item(key = "notes_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 6.dp),
            ) {
                Text(
                    text = "Spoiler Korumalı Bölüm Notları",
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    text = "Kendi sayfandan (s. $myPage) ilerideki arkadaş notları otomatik gizlenir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        when (notesState) {
            is UiState.Loading -> {
                item(key = "notes_loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item(key = "notes_error") {
                    Text(
                        text = notesState.message,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                    )
                }
            }
            is UiState.Success -> {
                if (notes.isEmpty()) {
                    item(key = "notes_empty") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = "Henüz bölüm notu yok. Kaldığın sayfa için ilk düşünceni bırak; arkadaşın o sayfaya ulaşınca spoiler yemeden okuyabilecek!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp),
                            )
                        }
                    }
                } else {
                    items(notes, key = { it.id.ifBlank { "${it.authorUid}_${it.pageNumber}_${it.hashCode()}" } }) { note ->
                        val isOwn = note.authorUid == currentUserId
                        val isLocked = !isOwn && note.pageNumber > myPage.toLong() && note.id !in manuallyRevealedNoteIds
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isLocked) {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            } else if (isOwn) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isLocked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 5.dp)
                                .testTag("buddy_note_${note.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = if (isOwn) "${note.authorName} (Sen)" else note.authorName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                        ) {
                                            Text(
                                                text = "Sayfa ${note.pageNumber}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                            )
                                        }
                                        if ((isOwn || isAdmin) && note.id.isNotBlank()) {
                                            IconButton(
                                                onClick = { onDeleteNote(note.id) },
                                                modifier = Modifier.testTag("buddy_note_delete_${note.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Mesajı Sil",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                if (isLocked) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                                            .clickable { manuallyRevealedNoteIds = manuallyRevealedNoteIds + note.id }
                                            .padding(12.dp)
                                            .testTag("buddy_note_spoiler_lock_${note.id}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = "Spoiler Korumalı",
                                            tint = MaterialTheme.colorScheme.secondary,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Sayfa ${note.pageNumber} Spoiler Koruması",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            )
                                            Text(
                                                text = "Bu sayfaya ulaştığında otomatik açılır. İstersen dokunarak şimdi gör.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.Visibility,
                                            contentDescription = "Göster",
                                            tint = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = note.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPageDialog) {
        var pageInput by remember { mutableStateOf(myPage.toString()) }
        AlertDialog(
            onDismissRequest = { showPageDialog = false },
            title = { Text("Kaldığın Sayfayı Güncelle", fontFamily = LoraFontFamily) },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) pageInput = it },
                    label = { Text("Şu anki sayfan") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(onClick = {
                    val p = pageInput.toIntOrNull() ?: myPage
                    onUpdateMyPage(p.coerceAtLeast(0))
                    showPageDialog = false
                }) { Text("Güncelle") }
            },
            dismissButton = {
                TextButton(onClick = { showPageDialog = false }) { Text("Vazgeç") }
            },
        )
    }

    if (showNoteDialog) {
        var pageInput by remember { mutableStateOf(myPage.coerceAtLeast(1).toString()) }
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("Spoiler Korumalı Not Ekle", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pageInput,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) pageInput = it },
                        label = { Text("Hangi sayfa için?") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 1000) noteText = it },
                        label = { Text("Bölüm notun / tepkin") },
                        placeholder = { Text("Bu sahnede hiç beklemediğim bir şey oldu...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val page = pageInput.toIntOrNull() ?: myPage
                        onAddNote(page.coerceAtLeast(0), noteText.trim())
                        showNoteDialog = false
                    },
                    enabled = noteText.trim().isNotEmpty(),
                ) { Text("Paylaş") }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("Vazgeç") }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Ortak Okumayı Sonlandır") },
            text = { Text("“${buddyRead.bookTitle}” ortak okuma odasını kapatmak istiyor musun?") },
            confirmButton = {
                OutlinedButton(onClick = {
                    onDeleteBuddyRead()
                    showDeleteConfirm = false
                    onBack()
                }) { Text("Sonlandır") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
private fun ParticipantProgressBar(
    label: String,
    page: Int,
    totalPages: Int,
    barColor: androidx.compose.ui.graphics.Color,
) {
    val fraction = (page.toFloat() / totalPages.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = "s. $page / $totalPages (%${(fraction * 100).toInt()})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { fraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = barColor,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}
