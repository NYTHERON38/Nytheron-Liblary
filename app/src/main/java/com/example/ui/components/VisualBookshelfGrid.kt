package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CatalogBook
import com.example.data.model.ReadingStatus
import com.example.data.model.UserBook
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold

import androidx.compose.ui.graphics.Color
import com.example.data.preferences.BookshelfStyle

/**
 * Tiered visual bookshelf row rendering 3 book covers resting on a styled oak, walnut, or glass shelf plank.
 */
@Composable
fun VisualBookshelfRow(
    rowBooks: List<UserBook>,
    onBookClick: (CatalogBook) -> Unit,
    modifier: Modifier = Modifier,
    bookshelfStyle: BookshelfStyle = BookshelfStyle.OAK_WOOD,
) {
    val shelfGradient = when (bookshelfStyle) {
        BookshelfStyle.OAK_WOOD -> listOf(Color(0xFFD8B68A), Color(0xFFA97B4F), Color(0xFF7D5632))
        BookshelfStyle.DARK_WALNUT -> listOf(Color(0xFF5D4031), Color(0xFF3E271E), Color(0xFF261712))
        BookshelfStyle.MODERN_GLASS -> listOf(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            rowBooks.forEach { userBook ->
                BookshelfTile(
                    userBook = userBook,
                    onClick = { onBookClick(userBook.toCatalogBook()) },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat((3 - rowBooks.size).coerceAtLeast(0)) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }

        // Architectural shelf ledge with material finish (Oak / Walnut / Glass)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp, topStart = 3.dp, topEnd = 3.dp))
                .background(Brush.verticalGradient(shelfGradient)),
        )
    }
}

@Composable
private fun BookshelfTile(
    userBook: UserBook,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 6.dp)
            .testTag("visual_shelf_book_${userBook.bookId}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            BookCoverImage(
                coverUrl = userBook.coverUrl,
                localCoverPath = userBook.customLocalCoverPath,
                title = userBook.title,
                cornerRadius = 10.dp,
                elevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.67f),
            )
            if (userBook.favorite) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favori",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            if (userBook.rating > 0L) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = StarGold,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = "${userBook.rating}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        if (userBook.readingStatus == ReadingStatus.READING && (userBook.pageCount ?: 0L) > 0L) {
            Spacer(modifier = Modifier.height(5.dp))
            LinearProgressIndicator(
                progress = { userBook.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(99.dp)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            )
        }

        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = userBook.title,
            fontFamily = LoraFontFamily,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
