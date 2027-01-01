package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogBook
import com.example.data.model.UiState
import com.example.data.model.WishlistItem
import com.example.data.model.WishlistPriority
import com.example.ui.components.BookCoverImage
import com.example.ui.components.EmptyShelfState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.theme.LoraFontFamily

private enum class WishlistFilter(val labelTr: String) {
    PENDING("Alınacaklar"),
    HIGH("Yüksek Öncelik"),
    MEDIUM("Orta"),
    LOW("Düşük"),
    PURCHASED("Alınanlar"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
    wishlistState: UiState<List<WishlistItem>>,
    onBack: () -> Unit,
    onAddItem: (title: String, author: String, priority: WishlistPriority, priceTry: Int?, storeNote: String?) -> Unit,
    onTogglePurchased: (WishlistItem) -> Unit,
    onMoveToShelf: (CatalogBook) -> Unit,
    onDeleteItem: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var selectedFilter by remember { mutableStateOf(WishlistFilter.PENDING) }
    var showAddDialog by remember { mutableStateOf(false) }

    val allItems = (wishlistState as? UiState.Success)?.data.orEmpty()
    val pendingItems = remember(allItems) { allItems.filter { !it.purchased } }
    val purchasedItems = remember(allItems) { allItems.filter { it.purchased } }
    val totalPendingBudget = remember(pendingItems) { pendingItems.sumOf { it.priceTry ?: 0L } }

    val filteredItems by remember(allItems, selectedFilter) {
        derivedStateOf {
            when (selectedFilter) {
                WishlistFilter.PENDING -> allItems.filter { !it.purchased }
                WishlistFilter.HIGH -> allItems.filter { !it.purchased && it.priorityLevel == WishlistPriority.HIGH }
                WishlistFilter.MEDIUM -> allItems.filter { !it.purchased && it.priorityLevel == WishlistPriority.MEDIUM }
                WishlistFilter.LOW -> allItems.filter { !it.purchased && it.priorityLevel == WishlistPriority.LOW }
                WishlistFilter.PURCHASED -> allItems.filter { it.purchased }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Alınacaklar Listesi",
                        fontFamily = LoraFontFamily,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("wishlist_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("wishlist_add_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Alınacak kitap ekle")
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 88.dp),
        ) {
            // Budget summary card
            item(key = "budget_card") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ShoppingBag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Tahmini Bütçe",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (totalPendingBudget > 0L) "$totalPendingBudget ₺" else "Fiyat girilmedi",
                                fontFamily = LoraFontFamily,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = "${pendingItems.size} alınacak • ${purchasedItems.size} alındı",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            )
                        }
                    }
                }
            }

            item(key = "wishlist_filters") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(WishlistFilter.entries, key = { it.name }) { filter ->
                        val selected = selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = filter },
                            label = { Text(filter.labelTr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                            modifier = Modifier.testTag("wishlist_filter_${filter.name.lowercase()}"),
                        )
                    }
                }
            }

            when (wishlistState) {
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
                            message = wishlistState.message,
                            onRetry = {},
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }

                is UiState.Success -> {
                    if (filteredItems.isEmpty()) {
                        item(key = "empty") {
                            EmptyShelfState(
                                title = if (allItems.isEmpty()) "Alınacaklar listeniz boş" else "Bu filtrede kitap yok",
                                subtitle = "Almayı planladığınız kitapları öncelik ve tahmini fiyatıyla takip edin.",
                                actionLabel = "Kitap Ekle",
                                onAction = { showAddDialog = true },
                            )
                        }
                    } else {
                        items(filteredItems, key = { it.id }) { item ->
                            WishlistItemCard(
                                item = item,
                                onTogglePurchased = { onTogglePurchased(item) },
                                onMoveToShelf = { onMoveToShelf(item.toCatalogBook()) },
                                onDelete = { onDeleteItem(item.id) },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddWishlistDialog(
            initialTitle = "",
            initialAuthor = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { title, author, priority, price, note ->
                onAddItem(title, author, priority, price, note)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun WishlistItemCard(
    item: WishlistItem,
    onTogglePurchased: () -> Unit,
    onMoveToShelf: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (priorityBg, priorityFg) = when (item.priorityLevel) {
        WishlistPriority.HIGH -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        WishlistPriority.MEDIUM -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        WishlistPriority.LOW -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("wishlist_card_${item.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onTogglePurchased,
                modifier = Modifier.testTag("wishlist_toggle_${item.id}"),
            ) {
                Icon(
                    imageVector = if (item.purchased) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                    contentDescription = if (item.purchased) "Alınacaklara geri al" else "Alındı işaretle",
                    tint = if (item.purchased) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!item.coverUrl.isNullOrBlank()) {
                BookCoverImage(
                    coverUrl = item.coverUrl,
                    title = item.title,
                    modifier = Modifier
                        .width(46.dp)
                        .height(68.dp),
                    cornerRadius = 6.dp,
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = if (item.purchased) TextDecoration.LineThrough else TextDecoration.None,
                    ),
                    color = if (item.purchased) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.author,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(shape = RoundedCornerShape(999.dp), color = priorityBg) {
                        Text(
                            text = item.priorityLevel.labelTr,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = priorityFg,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    if ((item.priceTry ?: 0L) > 0L) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = "${item.priceTry} ₺",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                if (!item.storeNote.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.storeNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                IconButton(
                    onClick = onMoveToShelf,
                    modifier = Modifier.testTag("wishlist_to_shelf_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = "Kitaplığa ekle",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("wishlist_delete_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Listeden sil",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AddWishlistDialog(
    initialTitle: String,
    initialAuthor: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, author: String, priority: WishlistPriority, priceTry: Int?, storeNote: String?) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var author by remember { mutableStateOf(initialAuthor) }
    var priority by remember { mutableStateOf(WishlistPriority.MEDIUM) }
    var priceText by remember { mutableStateOf("") }
    var storeNote by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Alınacaklara Ekle", fontFamily = LoraFontFamily) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 250) title = it },
                    label = { Text("Kitap adı *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("wishlist_title_input"),
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { if (it.length <= 200) author = it },
                    label = { Text("Yazar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    WishlistPriority.entries.forEach { level ->
                        val selected = priority == level
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { priority = level },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = level.labelTr,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 6) priceText = it },
                    label = { Text("Tahmini fiyat (₺, isteğe bağlı)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = storeNote,
                    onValueChange = { if (it.length <= 300) storeNote = it },
                    label = { Text("Baskı / mağaza notu (isteğe bağlı)") },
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
                        author.trim().ifBlank { "Bilinmeyen Yazar" },
                        priority,
                        priceText.toIntOrNull(),
                        storeNote.trim().takeIf { it.isNotBlank() },
                    )
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("wishlist_save_button"),
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}
