package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ReadingStatus
import com.example.data.model.SessionMood
import com.example.data.model.UserBook
import com.example.ui.theme.LoraFontFamily

/**
 * Duolingo-style quick daily page & minute check-in dialog.
 * Lets readers enter how many pages (and/or minutes) they read today so their streak advances day by day.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DailyCheckInDialog(
    books: List<UserBook>,
    todayPages: Int,
    todayMinutes: Int,
    dailyPageGoal: Int,
    dailyMinuteGoal: Int,
    currentStreak: Int,
    onDismiss: () -> Unit,
    onConfirm: (bookId: String, bookTitle: String, pagesRead: Int, minutesRead: Int) -> Unit,
    onConfirmWithMood: ((bookId: String, bookTitle: String, pagesRead: Int, minutesRead: Int, moodKey: String?) -> Unit)? = null,
) {
    val activeBooks = remember(books) {
        val reading = books.filter { it.readingStatus == ReadingStatus.READING }
        if (reading.isNotEmpty()) reading else books.take(6)
    }
    var selectedBook by remember(activeBooks) { mutableStateOf(activeBooks.firstOrNull()) }
    var pagesText by remember { mutableStateOf(dailyPageGoal.coerceAtMost(50).toString()) }
    var minutesText by remember { mutableStateOf(dailyMinuteGoal.coerceAtMost(30).toString()) }
    var selectedMood by remember { mutableStateOf<SessionMood?>(null) }

    val addedPages = pagesText.toIntOrNull()?.coerceIn(0, 2000) ?: 0
    val addedMinutes = minutesText.toIntOrNull()?.coerceIn(0, 600) ?: 0
    val projectedPages = todayPages + addedPages
    val projectedMinutes = todayMinutes + addedMinutes
    val willHitGoal = projectedPages >= dailyPageGoal.coerceAtLeast(1) || projectedMinutes >= dailyMinuteGoal.coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text("Bugünkü Okumanı Gir", fontFamily = LoraFontFamily)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Live daily streak status card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Mevcut Seri: $currentStreak gün",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "$projectedPages / $dailyPageGoal sayfa",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (projectedPages.toFloat() / dailyPageGoal.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(99.dp)),
                        )
                        Text(
                            text = if (willHitGoal) {
                                "Harika! Bu kayıtla bugünkü hedefin tamamlanıyor ve serin ilerliyor."
                            } else {
                                "Günlük hedefin: $dailyPageGoal sayfa veya $dailyMinuteGoal dk."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Book selector (optional — falls back to General Daily Reading)
                if (activeBooks.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Hangi kitaptan okudun?",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            activeBooks.take(4).forEach { b ->
                                FilterChip(
                                    selected = selectedBook?.id == b.id,
                                    onClick = { selectedBook = b },
                                    label = {
                                        Text(
                                            text = b.title,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                )
                            }
                            FilterChip(
                                selected = selectedBook == null,
                                onClick = { selectedBook = null },
                                label = { Text("Genel Okuma") },
                            )
                        }
                    }
                }

                // Pages read input + quick chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = pagesText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 4) pagesText = it },
                        label = { Text("Okunan sayfa sayısı") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_checkin_pages_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(5, 10, 20, 30, 50).forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (pagesText == preset.toString()) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { pagesText = preset.toString() },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = "+$preset",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }
                        }
                    }
                }

                // Minutes read input + Duolingo pace chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) minutesText = it },
                        label = { Text("Okuma süresi (dakika, isteğe bağlı)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_checkin_minutes_input"),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(5, 10, 15, 30).forEach { mins ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (minutesText == mins.toString()) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerLow
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { minutesText = mins.toString() },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = "$mins dk",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    )
                                }
                            }
                        }
                    }
                }

                // Optional Session Mood selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Bugünkü okuma hissin nasıldı?",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SessionMood.entries.forEach { mood ->
                            FilterChip(
                                selected = selectedMood == mood,
                                onClick = { selectedMood = if (selectedMood == mood) null else mood },
                                label = { Text(mood.labelTr) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val bookId = selectedBook?.bookId?.ifBlank { selectedBook?.id } ?: "daily_reading_log"
                    val bookTitle = selectedBook?.title?.ifBlank { "Günlük Okuma" } ?: "Günlük Okuma"
                    if (onConfirmWithMood != null) {
                        onConfirmWithMood(bookId, bookTitle, addedPages, addedMinutes, selectedMood?.key)
                    } else {
                        onConfirm(bookId, bookTitle, addedPages, addedMinutes)
                    }
                },
                enabled = addedPages > 0 || addedMinutes > 0,
                modifier = Modifier.testTag("daily_checkin_save_button"),
            ) {
                Text("Kaydet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}
