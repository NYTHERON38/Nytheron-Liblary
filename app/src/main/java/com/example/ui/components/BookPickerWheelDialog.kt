package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CatalogBook
import com.example.data.model.ReadingStatus
import com.example.data.model.UserBook
import com.example.ui.theme.LoraFontFamily
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.random.Random

@Composable
fun BookPickerWheelDialog(
    books: List<UserBook>,
    onDismiss: () -> Unit,
    onOpenBook: (CatalogBook) -> Unit,
    onStartReading: (CatalogBook) -> Unit,
) {
    val candidates = remember(books) {
        val want = books.filter { it.readingStatus == ReadingStatus.WANT_TO_READ }
        (if (want.isNotEmpty()) want else books).take(12)
    }
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var isSpinning by remember { mutableStateOf(false) }
    var pickedBook by remember { mutableStateOf<UserBook?>(null) }

    val sliceColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.primaryContainer,
        MaterialTheme.colorScheme.secondaryContainer,
        MaterialTheme.colorScheme.tertiaryContainer,
    )
    val rimColor = MaterialTheme.colorScheme.outlineVariant
    val pointerColor = MaterialTheme.colorScheme.error
    val centerBg = MaterialTheme.colorScheme.surface

    Dialog(
        onDismissRequest = { if (!isSpinning) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("book_picker_wheel_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ne Okusam? Çarkı",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = if (candidates.isEmpty()) {
                                "Önce kitaplığına birkaç kitap ekle"
                            } else {
                                "${candidates.size} kitap arasından rastgele seç"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        enabled = !isSpinning,
                        modifier = Modifier.testTag("wheel_close_button"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Kapat")
                    }
                }

                if (candidates.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "“Okumak İstiyorum” rafına birkaç kitap eklediğinde çark senin için sıradaki kitabını seçebilir.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(20.dp),
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.size(230.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val count = candidates.size.coerceAtLeast(1)
                            val sweep = 360f / count
                            val diameter = size.minDimension - 18.dp.toPx()
                            val topLeft = Offset(
                                (size.width - diameter) / 2f,
                                (size.height - diameter) / 2f + 6.dp.toPx(),
                            )
                            val wheelSize = Size(diameter, diameter)
                            val wheelCenter = Offset(
                                topLeft.x + diameter / 2f,
                                topLeft.y + diameter / 2f,
                            )

                            rotate(degrees = rotation.value, pivot = wheelCenter) {
                                for (i in 0 until count) {
                                    drawArc(
                                        color = sliceColors[i % sliceColors.size],
                                        startAngle = -90f + i * sweep,
                                        sweepAngle = sweep,
                                        useCenter = true,
                                        topLeft = topLeft,
                                        size = wheelSize,
                                    )
                                }
                                drawCircle(
                                    color = rimColor,
                                    radius = diameter / 2f,
                                    center = wheelCenter,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()),
                                )
                            }

                            // Center hub
                            drawCircle(
                                color = centerBg,
                                radius = 24.dp.toPx(),
                                center = wheelCenter,
                            )

                            // Top indicator triangle
                            val pointerPath = Path().apply {
                                val cx = size.width / 2f
                                moveTo(cx, 20.dp.toPx())
                                lineTo(cx - 12.dp.toPx(), 2.dp.toPx())
                                lineTo(cx + 12.dp.toPx(), 2.dp.toPx())
                                close()
                            }
                            drawPath(pointerPath, color = pointerColor)
                        }

                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Casino,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (isSpinning || candidates.isEmpty()) return@Button
                            isSpinning = true
                            pickedBook = null
                            scope.launch {
                                val extraSpins = 360f * (5 + Random.nextInt(3))
                                val randomOffset = Random.nextFloat() * 360f
                                val target = rotation.value + extraSpins + randomOffset
                                rotation.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(
                                        durationMillis = 2600,
                                        easing = CubicBezierEasing(0.12f, 0.85f, 0.18f, 1f),
                                    ),
                                )
                                val normalized = ((360f - (rotation.value % 360f)) + 360f) % 360f
                                val sweep = 360f / candidates.size
                                val idx = floor(normalized / sweep).toInt().coerceIn(0, candidates.lastIndex)
                                pickedBook = candidates[idx]
                                isSpinning = false
                            }
                        },
                        enabled = !isSpinning,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("wheel_spin_button"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isSpinning) "Çark Dönüyor..." else "Çarkı Çevir")
                    }

                    if (pickedBook != null) {
                        val winner = pickedBook!!
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("wheel_winner_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    BookCoverImage(
                                        coverUrl = winner.coverUrl,
                                        title = winner.title,
                                        modifier = Modifier
                                            .width(48.dp)
                                            .height(72.dp),
                                        cornerRadius = 8.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Sıradaki Kitabın",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = winner.title,
                                            fontFamily = LoraFontFamily,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = winner.author,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            onDismiss()
                                            onOpenBook(winner.toCatalogBook())
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                    ) {
                                        Text("Detayı Aç", maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            onStartReading(winner.toCatalogBook())
                                            onDismiss()
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("wheel_start_reading_button"),
                                    ) {
                                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Başla", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
