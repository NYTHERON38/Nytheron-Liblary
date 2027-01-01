package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlaylistRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogBook
import com.example.data.model.ListColorKey
import com.example.data.model.ReadingList
import com.example.data.model.UiState
import com.example.data.model.UserBook
import com.example.ui.components.BookCoverImage
import com.example.ui.components.EmptyShelfState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.components.StatusBadge
import com.example.ui.components.listAccentColor
import com.example.ui.theme.LoraFontFamily

@Composable
fun ListsScreen(
    listsState: UiState<List<ReadingList>>,
    userBooksMap: Map<String, UserBook>,
    onCreateList: (String, String, ListColorKey) -> Unit,
    onUpdateList: (String, String, String, ListColorKey) -> Unit,
    onDeleteList: (String) -> Unit,
    onOpenList: (ReadingList) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingList by remember { mutableStateOf<ReadingList?>(null) }
    var deletingList by remember { mutableStateOf<ReadingList?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            item(key = "header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 18.dp, bottom = 12.dp),
                ) {
                    Text(
                        text = "Listelerim",
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Tematik okuma koleksiyonlarınızı oluşturun ve düzenleyin",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (listsState) {
                is UiState.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 64.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                is UiState.Error -> {
                    item(key = "error") {
                        ErrorRetryBanner(
                            message = listsState.message,
                            onRetry = {},
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }
                is UiState.Success -> {
                    val lists = listsState.data
                    if (lists.isEmpty()) {
                        item(key = "empty") {
                            EmptyShelfState(
                                title = "Henüz okuma listeniz yok",
                                subtitle = "“Yaz Okumaları”, “Türk Klasikleri” veya “Bilim Kurgu” gibi özel listeler oluşturabilirsiniz.",
                                actionLabel = "İlk Listeni Oluştur",
                                onAction = { showCreateDialog = true },
                            )
                        }
                    } else {
                        items(lists, key = { it.id }) { list ->
                            val previewBooks = list.bookIds.mapNotNull { userBooksMap[it] }.take(3)
                            ReadingListCard(
                                list = list,
                                previewBooks = previewBooks,
                                onClick = { onOpenList(list) },
                                onEdit = { editingList = list },
                                onDelete = { deletingList = list },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_list_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Yeni okuma listesi oluştur")
        }
    }

    if (showCreateDialog) {
        ReadingListEditorDialog(
            title = "Yeni Okuma Listesi",
            initialName = "",
            initialDescription = "",
            initialColor = ListColorKey.FOREST,
            confirmLabel = "Oluştur",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, desc, color ->
                onCreateList(name, desc, color)
                showCreateDialog = false
            },
        )
    }

    editingList?.let { list ->
        ReadingListEditorDialog(
            title = "Listeyi Düzenle",
            initialName = list.name,
            initialDescription = list.description.orEmpty(),
            initialColor = list.color,
            confirmLabel = "Kaydet",
            onDismiss = { editingList = null },
            onConfirm = { name, desc, color ->
                onUpdateList(list.id, name, desc, color)
                editingList = null
            },
        )
    }

    deletingList?.let { list ->
        AlertDialog(
            onDismissRequest = { deletingList = null },
            title = { Text("Listeyi Sil") },
            text = { Text("“${list.name}” listesini silmek istediğinize emin misiniz? Kitaplarınız kitaplığınızda kalmaya devam eder.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteList(list.id)
                        deletingList = null
                    },
                    modifier = Modifier.testTag("confirm_delete_list_button"),
                ) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { deletingList = null }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
private fun ReadingListCard(
    list: ReadingList,
    previewBooks: List<UserBook>,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = listAccentColor(list.color)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("reading_list_card_${list.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Color bar + overlapping cover collage
            Box(
                modifier = Modifier
                    .width(84.dp)
                    .height(78.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (previewBooks.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accent.copy(alpha = 0.16f),
                        modifier = Modifier.size(width = 62.dp, height = 78.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(accent)
                            )
                        }
                    }
                } else {
                    previewBooks.forEachIndexed { idx, book ->
                        BookCoverImage(
                            coverUrl = book.coverUrl,
                            title = book.title,
                            showSmallTitleFallback = false,
                            cornerRadius = 8.dp,
                            elevation = 3.dp,
                            modifier = Modifier
                                .offset(x = (idx * 16).dp)
                                .size(width = 50.dp, height = 74.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Text(
                        text = "${list.bookCount} kitap",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent,
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = list.name,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!list.description.isNullOrBlank()) {
                    Text(
                        text = list.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column {
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_list_${list.id}")) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Listeyi düzenle",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_list_${list.id}")) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Listeyi sil",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun ReadingListDetailScreen(
    list: ReadingList,
    userBooksMap: Map<String, UserBook>,
    onBack: () -> Unit,
    onBookClick: (CatalogBook) -> Unit,
    onRemoveFromList: (ReadingList, CatalogBook) -> Unit,
    onGoExplore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val accent = listAccentColor(list.color)
    val listBooks = list.bookIds.mapNotNull { userBooksMap[it] }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp),
    ) {
        item(key = "header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent.copy(alpha = 0.1f))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("list_detail_back")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                }
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(
                        text = list.name,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    if (!list.description.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = list.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "${listBooks.size} kitap",
                        style = MaterialTheme.typography.labelLarge,
                        color = accent,
                    )
                }
            }
        }

        if (listBooks.isEmpty()) {
            item(key = "empty") {
                EmptyShelfState(
                    title = "Bu liste henüz boş",
                    subtitle = "Keşfet bölümünden bir kitabın detayına gidip “Listeye Ekle” seçeneğini kullanın.",
                    actionLabel = "Kitap Keşfet",
                    onAction = onGoExplore,
                )
            }
        } else {
            items(listBooks, key = { it.bookId }) { userBook ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onBookClick(userBook.toCatalogBook()) },
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BookCoverImage(
                            coverUrl = userBook.coverUrl,
                            title = userBook.title,
                            modifier = Modifier
                                .width(56.dp)
                                .height(84.dp),
                            cornerRadius = 8.dp,
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = userBook.title,
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = userBook.author,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            StatusBadge(status = userBook.readingStatus)
                        }
                        IconButton(onClick = { onRemoveFromList(list, userBook.toCatalogBook()) }) {
                            Icon(
                                imageVector = Icons.Rounded.PlaylistRemove,
                                contentDescription = "Listeden çıkar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReadingListEditorDialog(
    title: String,
    initialName: String,
    initialDescription: String,
    initialColor: ListColorKey,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String, ListColorKey) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }
    var selectedColor by remember { mutableStateOf(initialColor) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontFamily = LoraFontFamily) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Liste Adı") },
                    placeholder = { Text("Örn. Yaz Okumaları") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("list_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 400) description = it },
                    label = { Text("Açıklama (isteğe bağlı)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = "Renk Etiketi",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ListColorKey.entries.forEach { colorKey ->
                        val c = listAccentColor(colorKey)
                        val selected = selectedColor == colorKey
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { selectedColor = colorKey },
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .then(
                                        if (selected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = colorKey.labelTr,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name.trim(), description.trim(), selectedColor) },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_save_list_button"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}
