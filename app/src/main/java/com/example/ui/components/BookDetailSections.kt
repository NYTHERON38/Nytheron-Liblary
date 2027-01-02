package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CardMembership
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.BookFinishEstimate
import com.example.data.model.CatalogBook
import com.example.data.model.PageReadingNote
import com.example.data.model.UserBook
import com.example.data.model.formatIsoDateTr
import com.example.data.model.todayIsoDate
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold
import java.util.Locale

@Composable
fun SubRatingsCard(
    pacingRating: Int,
    plotRating: Int,
    styleRating: Int,
    onSaveSubRatings: (pacing: Int, plot: Int, style: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Detaylı Alt Puanlama",
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            SubRatingRow(
                label = "Akıcılık",
                value = pacingRating,
                tagPrefix = "sub_pacing",
                onSelect = { onSaveSubRatings(it, plotRating, styleRating) },
            )
            SubRatingRow(
                label = "Kurgu",
                value = plotRating,
                tagPrefix = "sub_plot",
                onSelect = { onSaveSubRatings(pacingRating, it, styleRating) },
            )
            SubRatingRow(
                label = "Anlatım",
                value = styleRating,
                tagPrefix = "sub_style",
                onSelect = { onSaveSubRatings(pacingRating, plotRating, it) },
            )
        }
    }
}

@Composable
private fun SubRatingRow(
    label: String,
    value: Int,
    tagPrefix: String,
    onSelect: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(84.dp),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            for (star in 1..5) {
                val filled = star <= value
                val starScale by animateFloatAsState(
                    targetValue = if (star == value && value > 0) 1.18f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                    label = "${tagPrefix}_pop_$star",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onSelect(if (star == value) 0 else star) }
                        .testTag("${tagPrefix}_$star"),
                ) {
                    Icon(
                        imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "$label $star yıldız",
                        tint = if (filled) StarGold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = starScale
                                scaleY = starScale
                            },
                    )
                }
            }
        }
    }
}

@Composable
fun ReadingSpeedEstimateCard(
    estimate: BookFinishEstimate,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Speed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Okuma Hızı ve Tahmini Bitiş",
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
            Text(
                text = "Kalan ${estimate.remainingPages} sayfa • Tahmini bitiş: ${estimate.estimatedFinishDateTr} (~${estimate.estimatedDaysLeft} gün)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            val minsLeft = estimate.estimatedMinutesLeft
            val pph = estimate.pagesPerHour
            if (minsLeft != null && pph != null) {
                val hours = minsLeft / 60
                val remMins = minsLeft % 60
                val durationLabel = if (hours > 0) "${hours} sa ${remMins} dk" else "$remMins dk"
                Text(
                    text = "Okuma hızınız: ${String.format(Locale.US, "%.0f", pph)} sayfa/saat • Kalan süre: ~$durationLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.82f),
                )
            } else {
                Text(
                    text = "Kişisel okuma hızınızı görmek için en az bir zamanlı okuma oturumu kaydedin.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
fun BookSeriesCard(
    userBook: UserBook,
    seriesSiblings: List<UserBook>,
    onEditSeries: (seriesName: String, seriesOrder: Int?) -> Unit,
    onOpenSiblingBook: (CatalogBook) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSeriesDialog by remember { mutableStateOf(false) }
    val seriesName = userBook.seriesName?.trim().orEmpty()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Seri Takibi",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (seriesName.isNotBlank()) {
                                val ord = userBook.seriesOrder?.takeIf { it > 0L }?.let { " • #$it. Kitap" }.orEmpty()
                                "$seriesName$ord"
                            } else {
                                "Bir seriye bağlı değil"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = { showSeriesDialog = true },
                    modifier = Modifier.testTag("edit_series_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Seri bilgisini düzenle",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (seriesSiblings.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = "Aynı Serideki Diğer Kitaplarınız",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                seriesSiblings.forEach { sibling ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenSiblingBook(sibling.toCatalogBook()) }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val prefix = sibling.seriesOrder?.takeIf { it > 0L }?.let { "#$it " }.orEmpty()
                        Text(
                            text = "$prefix${sibling.title}",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(status = sibling.readingStatus)
                    }
                }
            }
        }
    }

    if (showSeriesDialog) {
        var nameInput by remember { mutableStateOf(seriesName) }
        var orderInput by remember { mutableStateOf(userBook.seriesOrder?.takeIf { it > 0L }?.toString().orEmpty()) }
        AlertDialog(
            onDismissRequest = { showSeriesDialog = false },
            title = { Text("Seri Bilgisi", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { if (it.length <= 120) nameInput = it },
                        label = { Text("Seri adı (boş bırakılırsa kaldırılır)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = orderInput,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) orderInput = it },
                        label = { Text("Seri sırası (örn. 1, 2, 3)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditSeries(nameInput.trim(), orderInput.toIntOrNull())
                    showSeriesDialog = false
                }) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showSeriesDialog = false }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
fun DatesAndRereadCard(
    userBook: UserBook,
    onSaveDatesAndReread: (startedDate: String, finishedDate: String, rereadCount: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showEditDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Tarihler ve Yeniden Okuma",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                IconButton(
                    onClick = { showEditDialog = true },
                    modifier = Modifier.testTag("edit_dates_reread_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Tarihleri ve yeniden okuma sayısını düzenle",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Başlama",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatIsoDateTr(userBook.startedDate),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bitirme",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatIsoDateTr(userBook.finishedDate),
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (userBook.rereadCount > 0L) {
                        "Yeniden okuma: ${userBook.rereadCount} kez (Toplam ${userBook.rereadCount + 1}. okuma)"
                    } else {
                        "Yeniden okuma: Henüz yok"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showEditDialog) {
        var startInput by remember { mutableStateOf(userBook.startedDate.orEmpty()) }
        var finishInput by remember { mutableStateOf(userBook.finishedDate.orEmpty()) }
        var rereadInput by remember { mutableIntStateOf(userBook.rereadCount.toInt().coerceIn(0, 99)) }
        val dateRegex = remember { Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$") }
        val startValid = startInput.isBlank() || dateRegex.matches(startInput.trim())
        val finishValid = finishInput.isBlank() || dateRegex.matches(finishInput.trim())

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Tarihler ve Yeniden Okuma", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = startInput,
                            onValueChange = { if (it.length <= 10) startInput = it },
                            label = { Text("Başlama (YYYY-AA-GG)") },
                            isError = !startValid,
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { startInput = todayIsoDate() }) { Text("Bugün") }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        OutlinedTextField(
                            value = finishInput,
                            onValueChange = { if (it.length <= 10) finishInput = it },
                            label = { Text("Bitirme (YYYY-AA-GG)") },
                            isError = !finishValid,
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { finishInput = todayIsoDate() }) { Text("Bugün") }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Yeniden Okuma Sayısı",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (rereadInput > 0) rereadInput-- },
                                modifier = Modifier.testTag("reread_decrement"),
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Azalt")
                            }
                            Text(
                                text = "$rereadInput",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                            IconButton(
                                onClick = { if (rereadInput < 99) rereadInput++ },
                                modifier = Modifier.testTag("reread_increment"),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Artır")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveDatesAndReread(startInput.trim(), finishInput.trim(), rereadInput)
                        showEditDialog = false
                    },
                    enabled = startValid && finishValid,
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
fun PageReadingNotesCard(
    notes: List<PageReadingNote>,
    defaultPage: Int?,
    onAddNote: (text: String, pageNumber: Int?) -> Unit,
    onDeleteNote: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Sayfa Bazlı Okuma Notları",
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                TextButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_page_note_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Not Ekle")
                }
            }

            if (notes.isEmpty()) {
                Text(
                    text = "Okurken önemli bulduğunuz bölümlere sayfa numarasıyla tarihli notlar düşebilirsiniz.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                notes.forEach { note ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val header = buildList {
                                    note.pageNumber?.takeIf { it > 0L }?.let { add("Sayfa $it") }
                                    if (note.noteDate.isNotBlank()) add(formatIsoDateTr(note.noteDate))
                                }.joinToString(" • ")
                                if (header.isNotBlank()) {
                                    Text(
                                        text = header,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                }
                                Text(
                                    text = note.text,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteNote(note.id) },
                                modifier = Modifier.testTag("delete_page_note_${note.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Notu sil",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var noteText by remember { mutableStateOf("") }
        var pageText by remember { mutableStateOf(defaultPage?.takeIf { it > 0 }?.toString().orEmpty()) }
        var voiceError by remember { mutableStateOf<String?>(null) }
        val launchVoice = rememberVoiceDictationLauncher(
            promptText = "Sayfa notunuzu söyleyin…",
            onResult = { spoken ->
                voiceError = null
                noteText = if (noteText.isBlank()) spoken else "${noteText.trimEnd()} $spoken".take(2000)
            },
            onUnavailable = { msg -> voiceError = msg },
        )
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Sayfa Notu Ekle", fontFamily = LoraFontFamily)
                    VoiceDictationIconButton(
                        onClick = launchVoice,
                        contentDescription = "Sayfa notunu sesle yazdır",
                        modifier = Modifier.testTag("page_note_voice_button"),
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pageText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) pageText = it },
                        label = { Text("Sayfa numarası (isteğe bağlı)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 2000) noteText = it },
                        label = { Text("Notunuz *") },
                        placeholder = { Text("Yazın veya sağ üstteki mikrofonla söyleyin…") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth().testTag("page_note_text_input"),
                    )
                    if (!voiceError.isNullOrBlank()) {
                        Text(
                            text = voiceError.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddNote(noteText.trim(), pageText.toIntOrNull())
                        showAddDialog = false
                    },
                    enabled = noteText.trim().isNotEmpty(),
                    modifier = Modifier.testTag("page_note_save_button"),
                ) { Text("Kaydet") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Vazgeç") }
            },
        )
    }
}

@Composable
fun BookQuickExtrasRow(
    showCompletionCardShare: Boolean,
    onShareCompletionCard: () -> Unit,
    onAddWord: () -> Unit,
    onAddToWishlist: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showCompletionCardShare) {
            FilledTonalButton(
                onClick = onShareCompletionCard,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_completion_card_button"),
            ) {
                Icon(Icons.Rounded.CardMembership, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Kitap Bitirme Kartı Paylaş", maxLines = 1)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onAddWord,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("book_add_vocab_button"),
            ) {
                Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Kelime Ekle", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            OutlinedButton(
                onClick = onAddToWishlist,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("book_add_wishlist_button"),
            ) {
                Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Alınacaklar", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
