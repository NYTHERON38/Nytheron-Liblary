package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BlindBookPack
import com.example.data.model.BookMoodTag
import com.example.data.model.CatalogBook
import com.example.data.model.ClubBookPoll
import com.example.data.model.ClubDiscussion
import com.example.data.model.ClubDiscussionReply
import com.example.data.model.ClubMarathon
import com.example.data.model.ClubProfile
import com.example.data.model.ClubSharedQuote
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold

// =========================================================================
// 1. Club Book of the Month Poll Card (Ayın Kitabı Oylaması)
// =========================================================================

@Composable
fun ClubBookPollCard(
    poll: ClubBookPoll,
    currentUserId: String,
    isAdmin: Boolean = false,
    onVote: (optionIndex: Int) -> Unit,
    onClosePoll: () -> Unit = {},
    onDeletePoll: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val myVote = poll.myVoteIndex(currentUserId)
    val totalVotes = poll.totalVotes()
    val isOpen = poll.status == "open"

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (isOpen) 1.2.dp else 1.dp,
            color = if (isOpen) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("club_poll_card_${poll.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HowToVote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = poll.title.ifBlank { "Ayın Kitabı Oylaması" },
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (poll.monthLabel.isNotBlank()) {
                            Text(
                                text = "${poll.monthLabel} • $totalVotes oy",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isOpen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = if (isOpen) "Açık" else "Kapandı",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isOpen) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (isAdmin && onDeletePoll != null) {
                        IconButton(
                            onClick = onDeletePoll,
                            modifier = Modifier.testTag("club_poll_delete_${poll.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Oylamayı sil",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            poll.optionTitles.forEachIndexed { idx, bookTitle ->
                val author = poll.optionAuthors.getOrNull(idx).orEmpty()
                val votesForOption = poll.voteCountFor(idx)
                val fraction = if (totalVotes > 0) votesForOption.toFloat() / totalVotes.toFloat() else 0f
                val pct = (fraction * 100).toInt()
                val isSelected = myVote == idx

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = isOpen) { onVote(idx) }
                        .testTag("club_poll_option_${poll.id}_$idx"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Seçimin",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = bookTitle,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (author.isNotBlank()) {
                                        Text(
                                            text = author,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "%$pct ($votesForOption)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                        )
                    }
                }
            }

            if (isAdmin && isOpen) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onClosePoll,
                        modifier = Modifier.testTag("club_poll_close_${poll.id}"),
                    ) {
                        Text("Oylamayı Kapat")
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. Club Shared Reading Marathon Card & Creator Dialog
// =========================================================================

@Composable
fun ClubMarathonCard(
    marathon: ClubMarathon,
    currentUserId: String,
    canDelete: Boolean = false,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val totalPages = marathon.totalContributedPages()
    val progress = marathon.progressFraction()
    val pct = (progress * 100).toInt()
    val topContributors = remember(marathon.contributions, marathon.participantNames) {
        marathon.contributions.entries
            .sortedByDescending { it.value }
            .take(4)
            .map { (uid, pages) ->
                val name = marathon.participantNames[uid]?.takeIf { it.isNotBlank() }
                    ?: if (uid == currentUserId) "Sen" else "Okur"
                Triple(uid, name, pages)
            }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("club_marathon_card_${marathon.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = StarGold,
                        modifier = Modifier.size(22.dp),
                    )
                    Column {
                        Text(
                            text = marathon.title,
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${marathon.startDateIso} – ${marathon.endDateIso} • ${marathon.contributions.size} katılımcı",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = "%$pct",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    if (canDelete && onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("club_marathon_delete_${marathon.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Maratonu sil",
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            if (marathon.description.isNotBlank()) {
                Text(
                    text = marathon.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Toplam $totalPages / ${marathon.targetPages} sayfa",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    val remaining = (marathon.targetPages - totalPages).coerceAtLeast(0L)
                    Text(
                        text = if (remaining == 0L) "Hedef tamamlandı!" else "$remaining sayfa kaldı",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }

            if (topContributors.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    topContributors.forEachIndexed { idx, (uid, name, pages) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${idx + 1}. $name" + if (uid == currentUserId) " (Sen)" else "",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontWeight = if (uid == currentUserId) FontWeight.Bold else FontWeight.Normal,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "$pages syf",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateMarathonDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, description: String, targetPages: Int, durationDays: Int) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var targetPagesText by remember { mutableStateOf("2000") }
    var durationDays by remember { mutableStateOf(7) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ortak Okuma Maratonu Başlat", fontFamily = LoraFontFamily) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Tüm kulübün günlük okuduğu sayfalar otomatik toplanır!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text("Maraton adı") },
                    placeholder = { Text("Örn: Hafta Sonu 2000 Sayfa") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("marathon_title_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text("Kısa açıklama (isteğe bağlı)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetPagesText,
                    onValueChange = { targetPagesText = it.filter(Char::isDigit).take(6) },
                    label = { Text("Toplam hedef sayfa") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 7, 14, 30).forEach { days ->
                        FilterChip(
                            selected = durationDays == days,
                            onClick = { durationDays = days },
                            label = { Text("$days gün") },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = targetPagesText.toIntOrNull()?.coerceIn(100, 200000) ?: 2000
                    onConfirm(title.trim(), description.trim(), target, durationDays)
                },
                enabled = title.trim().length >= 3,
                modifier = Modifier.testTag("marathon_confirm_button"),
            ) {
                Text("Başlat")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}

// =========================================================================
// 3. Blind Book Gift Pack Card & Sender Dialog (Kör Kitap Paketi)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlindBookPackCard(
    pack: BlindBookPack,
    currentUserId: String,
    onUnwrap: () -> Unit,
    onOpenBook: (CatalogBook) -> Unit,
    onAddToShelf: (CatalogBook) -> Unit,
    canDelete: Boolean = false,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val isReceiver = pack.toUserId == currentUserId
    val canSeeReveal = pack.opened || !isReceiver

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (!pack.opened && isReceiver) 1.5.dp else 1.dp,
            color = if (!pack.opened && isReceiver) StarGold else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("blind_pack_card_${pack.id}"),
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (pack.opened) 0.16f else 0.38f),
                            MaterialTheme.colorScheme.surfaceContainerLowest,
                        )
                    )
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = StarGold.copy(alpha = 0.2f),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (pack.opened) Icons.Rounded.LockOpen else Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = StarGold,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isReceiver) {
                            "${pack.fromUserName} sana sürpriz kitap gönderdi!"
                        } else {
                            "${pack.toUserName} için Kör Kitap Paketi"
                        },
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = if (pack.opened) "Paket açıldı" else "Gizli hediye — önce ipuçlarına bak!",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (canDelete && onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("blind_pack_delete_${pack.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Paketi sil",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (pack.clueMoods.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    pack.clueMoods.forEach { key ->
                        val mood = BookMoodTag.fromKey(key)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = (mood?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = mood?.labelTr ?: key,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            if (pack.clueHint.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "“${pack.clueHint}”",
                        fontStyle = FontStyle.Italic,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }

            if (!canSeeReveal) {
                Button(
                    onClick = onUnwrap,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("blind_pack_unwrap_${pack.id}"),
                ) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Paketi Aç ve Kitabı Gör!")
                }
            } else {
                val catalogBook = pack.toCatalogBook()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .clickable { onOpenBook(catalogBook) }
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookCoverImage(
                        coverUrl = pack.coverUrl,
                        title = pack.bookTitle,
                        modifier = Modifier
                            .width(48.dp)
                            .height(72.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pack.bookTitle,
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = pack.bookAuthor,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    if (isReceiver) {
                        FilledTonalButton(
                            onClick = { onAddToShelf(catalogBook) },
                            modifier = Modifier.height(48.dp),
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Rafa Ekle")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SendBlindPackDialog(
    book: CatalogBook,
    members: List<ClubProfile>,
    currentUserId: String,
    preselectedRecipient: ClubProfile? = null,
    onDismiss: () -> Unit,
    onSend: (toUserId: String, toUserName: String, clueMoods: List<String>, clueHint: String) -> Unit,
) {
    val candidates = remember(members, currentUserId) {
        members.filter { it.userId != currentUserId }
    }
    var selectedRecipient by remember(preselectedRecipient, candidates) {
        mutableStateOf(preselectedRecipient ?: candidates.firstOrNull())
    }
    val selectedMoods = remember { mutableStateListOf<String>() }
    var clueHint by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Kör Kitap Paketi Gönder", fontFamily = LoraFontFamily) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "“${book.title}” kitabını kapağını ve adını gizleyerek 3 duygu ipucuyla hediye et!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (candidates.isEmpty()) {
                    Text(
                        text = "Gönderebileceğin başka kulüp üyesi henüz yok.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text("Alıcı Okur", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        candidates.take(10).forEach { member ->
                            FilterChip(
                                selected = selectedRecipient?.userId == member.userId,
                                onClick = { selectedRecipient = member },
                                label = { Text(member.displayName, maxLines = 1) },
                            )
                        }
                    }

                    Text("Duygu İpuçları (en fazla 3)", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        BookMoodTag.entries.forEach { mood ->
                            val isChosen = mood.key in selectedMoods
                            FilterChip(
                                selected = isChosen,
                                onClick = {
                                    if (isChosen) {
                                        selectedMoods.remove(mood.key)
                                    } else if (selectedMoods.size < 3) {
                                        selectedMoods.add(mood.key)
                                    }
                                },
                                label = { Text(mood.labelTr) },
                            )
                        }
                    }

                    OutlinedTextField(
                        value = clueHint,
                        onValueChange = { clueHint = it.take(160) },
                        label = { Text("Tek cümlelik gizemli ipucu") },
                        placeholder = { Text("Örn: Yağmurlu bir gecede elinden bırakamayacaksın…") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("blind_pack_hint_input"),
                    )
                }
            }
        },
        confirmButton = {
            val target = selectedRecipient
            Button(
                onClick = {
                    if (target != null) {
                        onSend(
                            target.userId,
                            target.displayName,
                            selectedMoods.toList().ifEmpty { listOf(BookMoodTag.THOUGHTFUL.key) },
                            clueHint.trim().ifBlank { "Senin için özenle seçilmiş sürpriz bir kitap!" },
                        )
                    }
                },
                enabled = target != null,
                modifier = Modifier.testTag("blind_pack_send_button"),
            ) {
                Text("Paketi Gönder")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        },
    )
}

// =========================================================================
// 4. Community Quote Wall Section (Topluluk Alıntı Duvarı)
// =========================================================================

@Composable
fun ClubQuoteWallSection(
    quotes: List<ClubSharedQuote>,
    currentUserId: String,
    isAdmin: Boolean = false,
    onToggleLike: (ClubSharedQuote) -> Unit,
    onDelete: (String) -> Unit,
    onSaveToMine: (ClubSharedQuote) -> Unit,
    modifier: Modifier = Modifier,
) {
    val topQuote = remember(quotes) {
        quotes.maxByOrNull { it.likedByUids.size }?.takeIf { it.likedByUids.isNotEmpty() }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (topQuote != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                border = BorderStroke(1.2.dp, StarGold),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StarGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Haftanın En Çok Beğenilen Alıntısı (${topQuote.likedByUids.size} beğeni)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        text = "“${topQuote.text}”",
                        fontFamily = LoraFontFamily,
                        fontStyle = FontStyle.Italic,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        text = "— ${topQuote.bookTitle} (${topQuote.bookAuthor}) • Paylaşan: ${topQuote.userName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (quotes.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Alıntı Duvarı'nda henüz paylaşım yok. Alıntı Stüdyosu'ndan ilk sözünü paylaş — tüm kulübün Alıntı Widget'ında görünsün!",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            quotes.take(25).forEach { item ->
                val likedByMe = currentUserId in item.likedByUids
                val isMine = item.userId == currentUserId
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("club_quote_item_${item.id}"),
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = item.userName.ifBlank { "Okur" },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                                if (item.isOfficialCurated) {
                                    Icon(
                                        imageVector = Icons.Rounded.Verified,
                                        contentDescription = "Resmi Seçki",
                                        tint = StarGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            if (isMine || isAdmin) {
                                IconButton(
                                    onClick = { onDelete(item.id) },
                                    modifier = Modifier.testTag("club_quote_delete_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Kaldır",
                                        tint = if (isAdmin && !isMine) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "“${item.text}”",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.bookTitle,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (item.bookAuthor.isNotBlank()) {
                                    Text(
                                        text = item.bookAuthor,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { onSaveToMine(item) },
                                    modifier = Modifier.testTag("club_quote_save_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BookmarkAdd,
                                        contentDescription = "Alıntılarıma Kaydet",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleLike(item) },
                                    modifier = Modifier.testTag("club_quote_like_${item.id}"),
                                ) {
                                    Icon(
                                        imageVector = if (likedByMe) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Beğen",
                                        tint = if (likedByMe) Color(0xFFD93848) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${item.likedByUids.size}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 5. Weekly Club Discussion Card (Haftanın Tartışma Sorusu)
// =========================================================================

@Composable
fun ClubWeeklyDiscussionCard(
    discussion: ClubDiscussion,
    replies: List<ClubDiscussionReply>,
    onPostReply: (String) -> Unit,
    currentUserId: String = "",
    isAdmin: Boolean = false,
    onDeleteDiscussion: (() -> Unit)? = null,
    onDeleteReply: ((replyId: String) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var replyText by remember(discussion.id) { mutableStateOf("") }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("club_discussion_card_${discussion.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Forum,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = discussion.weekLabel.ifBlank { "Haftanın Tartışması" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = discussion.questionTitle,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
                if (isAdmin && onDeleteDiscussion != null) {
                    IconButton(
                        onClick = onDeleteDiscussion,
                        modifier = Modifier.testTag("club_discussion_delete_${discussion.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Tartışmayı sil",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            if (discussion.questionPrompt.isNotBlank()) {
                Text(
                    text = discussion.questionPrompt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (replies.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    replies.takeLast(8).forEach { reply ->
                        val canDeleteReply = isAdmin || (currentUserId.isNotBlank() && reply.userId == currentUserId)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = reply.userName.ifBlank { "Okur" },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = reply.text,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                if (canDeleteReply && onDeleteReply != null) {
                                    IconButton(
                                        onClick = { onDeleteReply(reply.id) },
                                        modifier = Modifier.testTag("club_reply_delete_${reply.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Yanıtı sil",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (discussion.status == "open") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = replyText,
                        onValueChange = { replyText = it.take(400) },
                        placeholder = { Text("Düşünceni paylaş…") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("club_discussion_reply_input"),
                    )
                    IconButton(
                        onClick = {
                            val trimmed = replyText.trim()
                            if (trimmed.isNotEmpty()) {
                                onPostReply(trimmed)
                                replyText = ""
                            }
                        },
                        enabled = replyText.trim().isNotEmpty(),
                        modifier = Modifier.testTag("club_discussion_send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Gönder",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}
