package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.UiState
import com.example.data.model.VocabEntry
import com.example.ui.components.EmptyShelfState
import com.example.ui.components.ErrorRetryBanner
import com.example.ui.theme.LoraFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(
    vocabularyState: UiState<List<VocabEntry>>,
    onBack: () -> Unit,
    onAddWord: (word: String, meaning: String, example: String?, bookTitle: String?, page: Int?) -> Unit,
    onDeleteWord: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val allWords = (vocabularyState as? UiState.Success)?.data.orEmpty()
    val filteredWords by remember(allWords, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) allWords
            else allWords.filter {
                it.word.lowercase().contains(q) ||
                    it.meaning.lowercase().contains(q) ||
                    (it.bookTitle?.lowercase()?.contains(q) == true)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Kelime Defterim",
                            fontFamily = LoraFontFamily,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (allWords.isNotEmpty()) {
                            Text(
                                text = "${allWords.size} kayıtlı kelime",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("vocab_back_button"),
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
                modifier = Modifier.testTag("vocab_add_fab"),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Kelime ekle")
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
            if (allWords.size >= 3) {
                item(key = "vocab_search") {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Kelime, anlam veya kitap ara...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                    )
                }
            }

            when (vocabularyState) {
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
                            message = vocabularyState.message,
                            onRetry = {},
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                }

                is UiState.Success -> {
                    if (filteredWords.isEmpty()) {
                        item(key = "empty") {
                            EmptyShelfState(
                                title = if (allWords.isEmpty()) "Kelime defteriniz boş" else "Eşleşen kelime yok",
                                subtitle = if (allWords.isEmpty()) {
                                    "Okurken karşılaştığınız yeni veya güzel kelimeleri anlamı ve örnek cümlesiyle kaydedin."
                                } else {
                                    "Farklı bir arama kelimesi deneyin."
                                },
                                actionLabel = "İlk Kelimeyi Ekle",
                                onAction = { showAddDialog = true },
                            )
                        }
                    } else {
                        items(filteredWords, key = { it.id }) { entry ->
                            VocabCard(
                                entry = entry,
                                onDelete = { onDeleteWord(entry.id) },
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddVocabDialog(
            initialBookTitle = "",
            onDismiss = { showAddDialog = false },
            onConfirm = { word, meaning, example, bookTitle, page ->
                onAddWord(word, meaning, example, bookTitle, page)
                showAddDialog = false
            },
        )
    }
}

@Composable
private fun VocabCard(
    entry: VocabEntry,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("vocab_card_${entry.id}"),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = entry.word,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("vocab_delete_${entry.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Kelimeyi sil",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Text(
                text = entry.meaning,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!entry.exampleSentence.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "“${entry.exampleSentence}”",
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val sourceMeta = buildList {
                entry.bookTitle?.takeIf { it.isNotBlank() }?.let { add(it) }
                entry.pageNumber?.takeIf { it > 0L }?.let { add("s. $it") }
            }.joinToString(" • ")
            if (sourceMeta.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                ) {
                    Text(
                        text = sourceMeta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AddVocabDialog(
    initialBookTitle: String,
    initialPage: String = "",
    onDismiss: () -> Unit,
    onConfirm: (word: String, meaning: String, example: String?, bookTitle: String?, page: Int?) -> Unit,
) {
    var word by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }
    var bookTitle by remember { mutableStateOf(initialBookTitle) }
    var pageText by remember { mutableStateOf(initialPage) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kelime Ekle", fontFamily = LoraFontFamily) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = word,
                    onValueChange = { if (it.length <= 100) word = it },
                    label = { Text("Kelime *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("vocab_word_input"),
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { if (it.length <= 600) meaning = it },
                    label = { Text("Anlamı *") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("vocab_meaning_input"),
                )
                OutlinedTextField(
                    value = example,
                    onValueChange = { if (it.length <= 600) example = it },
                    label = { Text("Örnek cümle (isteğe bağlı)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = bookTitle,
                        onValueChange = { if (it.length <= 250) bookTitle = it },
                        label = { Text("Kitap") },
                        singleLine = true,
                        modifier = Modifier.weight(1.6f),
                    )
                    OutlinedTextField(
                        value = pageText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) pageText = it },
                        label = { Text("Sayfa") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        word.trim(),
                        meaning.trim(),
                        example.trim().takeIf { it.isNotBlank() },
                        bookTitle.trim().takeIf { it.isNotBlank() },
                        pageText.toIntOrNull(),
                    )
                },
                enabled = word.trim().isNotEmpty() && meaning.trim().isNotEmpty(),
                modifier = Modifier.testTag("vocab_save_button"),
            ) { Text("Kaydet") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}
