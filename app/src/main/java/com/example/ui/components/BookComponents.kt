package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ListColorKey
import com.example.data.model.ReadingStatus
import com.example.ui.theme.AccentPlum
import com.example.ui.theme.AccentSlateBlue
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.GoldTertiary
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.StarGold
import com.example.ui.theme.TerracottaSecondary
import kotlin.math.abs

@Composable
fun listAccentColor(colorKey: ListColorKey): Color = when (colorKey) {
    ListColorKey.FOREST -> ForestPrimary
    ListColorKey.TERRACOTTA -> TerracottaSecondary
    ListColorKey.GOLD -> GoldTertiary
    ListColorKey.SLATE -> AccentSlateBlue
    ListColorKey.PLUM -> AccentPlum
}

/**
 * Displays a book cover image from Open Library, falling back to a handsome clothbound hardcover
 * design featuring the book's title so missing covers still look editorial and intentional.
 */
@Composable
fun BookCoverImage(
    coverUrl: String?,
    title: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 10.dp,
    elevation: Dp = 3.dp,
    showSmallTitleFallback: Boolean = true,
    localCoverPath: String? = null,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val palette = listOf(
        Color(0xFF0B1C30) to Color(0xFF1B3168),
        Color(0xFF7D3442) to Color(0xFF4A1B25),
        Color(0xFF164A41) to Color(0xFF0C2E28),
        Color(0xFF5A4535) to Color(0xFF392B20),
        Color(0xFF283A5E) to Color(0xFF14213D),
    )
    val pair = palette[abs(title.hashCode()) % palette.size]
    val localFile = localCoverPath?.takeIf { it.isNotBlank() }?.let { java.io.File(it) }?.takeIf { it.exists() }
    val imageData: Any? = localFile ?: coverUrl?.takeIf { it.isNotBlank() }

    Box(
        modifier = modifier
            .shadow(elevation = elevation, shape = shape, clip = false)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(pair.first, pair.second))),
    ) {
        if (imageData != null) {
            val context = androidx.compose.ui.platform.LocalContext.current
            SubcomposeAsyncImage(
                model = coil.request.ImageRequest.Builder(context)
                    .data(imageData)
                    .crossfade(true)
                    .build(),
                contentDescription = "$title kapağı",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    ClothboundPlaceholder(title = title, showTitle = showSmallTitleFallback)
                },
                error = {
                    ClothboundPlaceholder(title = title, showTitle = showSmallTitleFallback)
                },
            )
        } else {
            ClothboundPlaceholder(title = title, showTitle = showSmallTitleFallback)
        }
        // Subtle book spine crease on the left edge for tactile realism
        Box(
            modifier = Modifier
                .width(5.dp)
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.10f),
                            Color.Transparent,
                        )
                    )
                )
        )
    }
}

@Composable
private fun ClothboundPlaceholder(title: String, showTitle: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (showTitle) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(1.dp)
                        .background(Color(0xFFF3EFE6).copy(alpha = 0.45f))
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    fontFamily = LoraFontFamily,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                    color = Color(0xFFF5F2EA),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(1.dp)
                        .background(Color(0xFFF3EFE6).copy(alpha = 0.45f))
                )
            }
        } else {
            Icon(
                imageVector = Icons.Outlined.AutoStories,
                contentDescription = null,
                tint = Color(0xFFF5F2EA).copy(alpha = 0.78f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun StarRatingRow(
    rating: Double,
    modifier: Modifier = Modifier,
    starSize: Dp = 15.dp,
    showValue: Boolean = true,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        val fullStars = rating.toInt().coerceIn(0, 5)
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= fullStars) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                contentDescription = null,
                tint = if (i <= fullStars) StarGold else MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.size(starSize),
            )
        }
        if (showValue && rating > 0.0) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = String.format(java.util.Locale.US, "%.1f", rating),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun InteractiveStarPicker(
    rating: Int,
    onRatingSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 1..5) {
            val selected = i <= rating
            val tint by animateColorAsState(
                targetValue = if (selected) StarGold else MaterialTheme.colorScheme.outlineVariant,
                animationSpec = spring(),
                label = "starTint",
            )
            IconButton(
                onClick = { onRatingSelected(if (rating == i) 0 else i) },
                modifier = Modifier.testTag("star_picker_$i"),
            ) {
                Icon(
                    imageVector = if (selected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "$i yıldız ver",
                    tint = tint,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    status: ReadingStatus,
    modifier: Modifier = Modifier,
) {
    val (container, content, icon) = when (status) {
        ReadingStatus.READ -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Rounded.CheckCircle,
        )
        ReadingStatus.READING -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Rounded.MenuBook,
        )
        ReadingStatus.WANT_TO_READ -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Rounded.Bookmark,
        )
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = status.shortLabelTr,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = content,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun StatusSegmentedBar(
    currentStatus: ReadingStatus?,
    onSelectStatus: (ReadingStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ReadingStatus.entries.forEach { status ->
            val selected = currentStatus == status
            val bgColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                animationSpec = spring(),
                label = "statusBg",
            )
            val fgColor by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                animationSpec = spring(),
                label = "statusFg",
            )
            val icon = when (status) {
                ReadingStatus.WANT_TO_READ -> if (selected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
                ReadingStatus.READING -> Icons.Rounded.MenuBook
                ReadingStatus.READ -> Icons.Rounded.CheckCircle
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .clickable { onSelectStatus(status) }
                    .testTag("status_option_${status.key}"),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = status.labelTr,
                        tint = fgColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = status.shortLabelTr,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = fgColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyShelfState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_shelf_1798800952449)
    } else {
        null
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = R.drawable.img_empty_shelf_1798800952449,
            contentDescription = title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(200.dp)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("empty_state_action"),
            ) {
                Text(actionLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun ErrorRetryBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(34.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("retry_button"),
            ) {
                Text("Tekrar Dene")
            }
        }
    }
}
