package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SportsKabaddi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BuddyRead
import com.example.data.model.CatalogBook
import com.example.data.model.ClubSpotlight
import com.example.data.model.Friendship
import com.example.data.model.ReadingDuel
import com.example.ui.theme.LoraFontFamily

/**
 * Admin-published Book of the Month & Club Announcement banner with live club monthly page progress.
 */
@Composable
fun ClubSpotlightBannerCard(
    spotlight: ClubSpotlight,
    clubTotalMonthlyPages: Long,
    onOpenBook: (CatalogBook) -> Unit,
    modifier: Modifier = Modifier,
) {
    val goal = spotlight.clubMonthlyPageGoal.coerceAtLeast(100L)
    val progress = (clubTotalMonthlyPages.toFloat() / goal.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("club_spotlight_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Campaign,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = spotlight.monthLabel?.takeIf { it.isNotBlank() }?.let { "Ayın Kulüp Seçkisi • $it" }
                        ?: "Ayın Kulüp Kitabı & Duyuru",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                    .clickable { onOpenBook(spotlight.toCatalogBook()) }
                    .padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BookCoverImage(
                    coverUrl = spotlight.coverUrl,
                    title = spotlight.bookTitle,
                    modifier = Modifier
                        .width(48.dp)
                        .height(72.dp),
                    cornerRadius = 8.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = spotlight.bookTitle,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = spotlight.bookAuthor,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }

            if (spotlight.announcementTitle.isNotBlank() || spotlight.announcementBody.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (spotlight.announcementTitle.isNotBlank()) {
                        Text(
                            text = spotlight.announcementTitle,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    if (spotlight.announcementBody.isNotBlank()) {
                        Text(
                            text = spotlight.announcementBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            // Shared club monthly page goal
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Ortak Kulüp Aylık Hedefi",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "$clubTotalMonthlyPages / $goal sayfa (%${(progress * 100).toInt()})",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                )
            }
        }
    }
}

/**
 * Invite code copy strip + Add Friend by Code dialog (strictly opt-in mutual friendships).
 */
@Composable
fun InviteCodeAndFilterStrip(
    myInviteCode: String,
    friendsCount: Int,
    pendingRequestsCount: Int = 0,
    onAddFriendByCode: (String) -> Unit,
    onCodeCopied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    var showAddDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Davet Kodun • $friendsCount arkadaş",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = myInviteCode,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(myInviteCode))
                        onCodeCopied()
                    },
                    modifier = Modifier.testTag("club_copy_invite_code_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Davet kodunu kopyala",
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("club_add_friend_code_button"),
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Arkadaş Ekle")
                }
            }
        }

        if (friendsCount == 0 && pendingRequestsCount == 0) {
            Text(
                text = "Yalnızca eklediğin ve karşılıklı onayladığın arkadaşlarınla birbirinizi görebilirsiniz.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }

    if (showAddDialog) {
        var codeInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Davet Koduyla İstek Gönder", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Arkadaşının Nytheron davet kodunu (örn. NYT-7K4M) gir. Karşı taraf onayladığında birbirinizin serilerini ve önerilerini görebilirsiniz.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { if (it.length <= 16) codeInput = it.uppercase() },
                        label = { Text("Davet Kodu") },
                        placeholder = { Text("NYT-XXXX") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("invite_code_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddFriendByCode(codeInput.trim())
                        showAddDialog = false
                    },
                    enabled = codeInput.trim().length >= 4,
                    modifier = Modifier.testTag("confirm_add_friend_code_button"),
                ) { Text("İstek Gönder") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Vazgeç") }
            },
        )
    }
}

/**
 * Displays incoming pending friend requests (with Accept / Decline) and outgoing pending requests (with Cancel).
 */
@Composable
fun FriendRequestsSection(
    incomingRequests: List<Friendship>,
    outgoingRequests: List<Friendship>,
    onAccept: (Friendship) -> Unit,
    onDeclineOrCancel: (Friendship) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (incomingRequests.isEmpty() && outgoingRequests.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("friend_requests_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (incomingRequests.isNotEmpty()) {
            Text(
                text = "Gelen Arkadaşlık İstekleri (${incomingRequests.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            incomingRequests.forEach { req ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("incoming_friend_request_${req.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = req.requesterName.ifBlank { "Okur" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Seni arkadaş olarak eklemek istiyor",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = { onDeclineOrCancel(req) },
                            modifier = Modifier.testTag("decline_friend_request_${req.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Reddet",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = { onAccept(req) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("accept_friend_request_${req.id}"),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kabul Et")
                        }
                    }
                }
            }
        }

        if (outgoingRequests.isNotEmpty()) {
            Text(
                text = "Gönderilen İstekler (${outgoingRequests.size})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            outgoingRequests.forEach { req ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("outgoing_friend_request_${req.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = req.recipientName.ifBlank { "Okur" },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Onay bekleniyor...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        TextButton(
                            onClick = { onDeclineOrCancel(req) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("cancel_friend_request_${req.id}"),
                        ) {
                            Text("İptal")
                        }
                    }
                }
            }
        }
    }
}

/**
 * 1v1 7-Day Reading Duel card with live comparison bar and Accept/Decline actions.
 */
@Composable
fun ReadingDuelCard(
    duel: ReadingDuel,
    currentUserId: String,
    onRespond: (accept: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val myPages = duel.myPages(currentUserId)
    val rivalPages = duel.rivalPages(currentUserId)
    val rivalName = duel.rivalName(currentUserId)
    val total = (myPages + rivalPages).coerceAtLeast(1)
    val myRatio = (myPages.toFloat() / total.toFloat()).coerceIn(0.05f, 0.95f)
    val incoming = duel.isIncomingPending(currentUserId)

    val statusText = when (duel.status) {
        "pending" -> if (incoming) "Sana Düello Meydan Okuması!" else "Onay Bekleniyor"
        "active" -> "Aktif 7 Günlük Düello"
        "completed" -> when (duel.winnerUid) {
            currentUserId -> "Kazandın!"
            null, "" -> "Berabere Bitti"
            else -> "$rivalName Kazandı"
        }
        else -> "Reddedildi"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (incoming || duel.status == "active") 1.3.dp else 1.dp,
            color = if (incoming) MaterialTheme.colorScheme.tertiary else if (duel.status == "active") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("reading_duel_card_${duel.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                        imageVector = Icons.Rounded.SportsKabaddi,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column {
                        Text(
                            text = "Sen vs $rivalName",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "$statusText • ${duel.startDateIso} → ${duel.endDateIso}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (duel.status == "active" || duel.status == "completed") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Sen: $myPages syf",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "$rivalName: $rivalPages syf",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.7f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(myRatio)
                            .height(10.dp)
                            .background(MaterialTheme.colorScheme.primary),
                    )
                }
            }

            if (incoming) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { onRespond(false) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("duel_decline_${duel.id}"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reddet")
                    }
                    Button(
                        onClick = { onRespond(true) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("duel_accept_${duel.id}"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Kabul Et")
                    }
                }
            }
        }
    }
}

/**
 * Compact Buddy Read card displayed inside SocialClubScreen leading into BuddyReadDetailScreen.
 */
@Composable
fun BuddyReadSummaryCard(
    buddyRead: BuddyRead,
    currentUserId: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val myPage = buddyRead.myPage(currentUserId)
    val partnerPage = buddyRead.partnerCurrentPage(currentUserId)
    val partnerName = buddyRead.partnerDisplayName(currentUserId)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("buddy_read_card_${buddyRead.id}"),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            BookCoverImage(
                coverUrl = buddyRead.coverUrl,
                title = buddyRead.bookTitle,
                modifier = Modifier
                    .width(46.dp)
                    .height(68.dp),
                cornerRadius = 8.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "$partnerName ile Ortak Okuma",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = buddyRead.bookTitle,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Sen: s. $myPage • $partnerName: s. $partnerPage",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = "Ortak okumayı aç",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
