package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogBook
import com.example.data.model.ClubProfile
import com.example.ui.theme.LoraFontFamily

/**
 * Dialog allowing a reader to recommend a book to the entire Reading Club
 * or a specific friend with a short personal note ("Mutlaka oku!").
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RecommendBookDialog(
    book: CatalogBook,
    clubMembers: List<ClubProfile>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSend: (toUserId: String, toUserName: String, message: String) -> Unit,
) {
    val otherMembers = remember(clubMembers, currentUserId) {
        clubMembers.filter { it.userId != currentUserId && it.displayName.isNotBlank() }
    }
    var selectedTargetId by remember { mutableStateOf("all") }
    var selectedTargetName by remember { mutableStateOf("Tüm Arkadaşlarım") }
    var message by remember { mutableStateOf("Bu kitabı mutlaka okumalısın, harika bir akışı var!") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text("Arkadaşa Kitap Öner", fontFamily = LoraFontFamily)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "“${book.title}” — ${book.author}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                Text(
                    text = "Kime önerilsin?",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilterChip(
                        selected = selectedTargetId == "all",
                        onClick = {
                            selectedTargetId = "all"
                            selectedTargetName = "Tüm Arkadaşlarım"
                        },
                        label = { Text("Tüm Arkadaşlarım") },
                        modifier = Modifier.testTag("recommend_target_all"),
                    )
                    otherMembers.take(12).forEach { member ->
                        val isSelected = selectedTargetId == member.userId
                        val streakSuffix = if (member.currentStreakDays > 0L) " • ${member.currentStreakDays}g" else ""
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                selectedTargetId = member.userId
                                selectedTargetName = member.displayName
                            },
                            label = { Text("${member.displayName}$streakSuffix") },
                            modifier = Modifier.testTag("recommend_target_${member.userId}"),
                        )
                    }
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 400) message = it },
                    label = { Text("Öneri notun") },
                    placeholder = { Text("Neden bu kitabı öneriyorsun?") },
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recommend_message_input"),
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    listOf("Mutlaka oku!", "Soluksuz bitti!", "Favorim oldu").forEach { quick ->
                        FilterChip(
                            selected = message == quick,
                            onClick = { message = quick },
                            label = { Text(quick, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(selectedTargetId, selectedTargetName, message.trim()) },
                enabled = message.trim().isNotEmpty(),
                modifier = Modifier.testTag("recommend_confirm_button"),
            ) {
                Text("Öneriyi Gönder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}
