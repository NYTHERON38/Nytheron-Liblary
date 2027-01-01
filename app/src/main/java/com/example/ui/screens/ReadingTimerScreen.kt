package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CatalogBook
import com.example.data.model.UserBook
import com.example.ui.components.BookCoverImage
import com.example.ui.theme.LoraFontFamily
import kotlinx.coroutines.delay

private enum class TimerMode(val labelTr: String, val targetSeconds: Int?) {
    STOPWATCH("Kronometre", null),
    POMODORO_25("Odak 25 dk", 25 * 60),
    FOCUS_15("Hızlı 15 dk", 15 * 60),
}

@Composable
fun ReadingTimerScreen(
    book: CatalogBook,
    userBook: UserBook?,
    onBack: () -> Unit,
    onSaveSession: (durationSeconds: Int, newCurrentPage: Int?, pagesReadOverride: Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var mode by remember { mutableStateOf(TimerMode.STOPWATCH) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var isRunning by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, mode) {
        while (isRunning) {
            delay(1000L)
            elapsedSeconds += 1
            val target = mode.targetSeconds
            if (target != null && elapsedSeconds >= target) {
                isRunning = false
                showFinishDialog = true
            }
        }
    }

    val displaySeconds = mode.targetSeconds?.let { (it - elapsedSeconds).coerceAtLeast(0) } ?: elapsedSeconds
    val minutes = displaySeconds / 60
    val seconds = displaySeconds % 60
    val formattedTime = String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)

    val ringFraction = mode.targetSeconds?.let {
        (elapsedSeconds.toFloat() / it.toFloat()).coerceIn(0f, 1f)
    } ?: ((elapsedSeconds % 60) / 60f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("timer_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
            }
            Text(
                text = "Okuma Oturumu",
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // Active book pill
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookCoverImage(
                    coverUrl = book.thumbnailUrl ?: book.coverUrl,
                    title = book.title,
                    modifier = Modifier
                        .width(44.dp)
                        .height(66.dp),
                    cornerRadius = 8.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(book.author)
                            val cur = userBook?.currentPage ?: 0L
                            val tot = userBook?.pageCount ?: book.pageCount?.toLong()
                            if (cur > 0L || (tot != null && tot > 0L)) {
                                append(" • s. $cur")
                                if (tot != null && tot > 0L) append("/$tot")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Mode Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            TimerMode.entries.forEach { option ->
                val selected = mode == option
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (!isRunning) {
                            mode = option
                            elapsedSeconds = 0
                        }
                    },
                    label = { Text(option.labelTr) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Circular timer ring
        val primaryColor = MaterialTheme.colorScheme.primary
        val trackColor = MaterialTheme.colorScheme.primaryContainer
        Box(
            modifier = Modifier.size(260.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke,
                )
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * ringFraction,
                    useCenter = false,
                    style = stroke,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formattedTime,
                    fontFamily = LoraFontFamily,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (isRunning) "Okuma sürüyor..." else if (elapsedSeconds > 0) "Duraklatıldı" else "Başlamaya hazır",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Controls row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(bottom = 18.dp),
        ) {
            OutlinedButton(
                onClick = {
                    isRunning = false
                    elapsedSeconds = 0
                },
                enabled = elapsedSeconds > 0,
                shape = CircleShape,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("timer_reset_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla")
            }

            FilledIconButton(
                onClick = { isRunning = !isRunning },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .size(78.dp)
                    .testTag("timer_play_pause_button"),
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isRunning) "Duraklat" else "Başlat",
                    modifier = Modifier.size(38.dp),
                )
            }

            OutlinedButton(
                onClick = {
                    isRunning = false
                    showFinishDialog = true
                },
                enabled = elapsedSeconds >= 10,
                shape = CircleShape,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("timer_finish_button"),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Oturumu Bitir")
            }
        }

        Text(
            text = if (elapsedSeconds >= 10) "Bitirip kaydetmek için ✓ simgesine dokunun" else "Oturumu kaydetmek için en az 10 sn okuyun",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 28.dp, start = 24.dp, end = 24.dp),
        )
    }

    if (showFinishDialog) {
        val prevPage = userBook?.currentPage?.toInt() ?: 0
        var newPageText by remember { mutableStateOf(if (prevPage > 0) prevPage.toString() else "") }
        val durationMins = ((elapsedSeconds + 30) / 60).coerceAtLeast(1)

        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Oturumu Kaydet", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "$durationMins dakikalık okumanız istatistiklerinize ve serinize eklenecek.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newPageText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) newPageText = it },
                        label = { Text("Şu an hangi sayfadasınız?") },
                        placeholder = { Text(if (prevPage > 0) "Önceki: $prevPage" else "Örn: 42") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timer_new_page_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedPage = newPageText.toIntOrNull()
                        val readDelta = if (parsedPage != null && parsedPage > prevPage) parsedPage - prevPage else 0
                        onSaveSession(elapsedSeconds.coerceAtLeast(1), parsedPage, readDelta)
                        showFinishDialog = false
                        onBack()
                    },
                    modifier = Modifier.testTag("confirm_save_session_button"),
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) { Text("Devam Et") }
            },
        )
    }
}
