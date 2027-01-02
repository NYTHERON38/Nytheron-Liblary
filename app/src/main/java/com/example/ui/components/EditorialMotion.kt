package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.rounded.StarHalf
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.StarGold
import java.util.Locale

/**
 * Tactile spring-compression modifier for editorial cards and action tiles.
 */
fun Modifier.editorialPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.97f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "editorial_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Understated editorial entrance motion for cards & list sections (subtle fade + gentle upward settle).
 */
@Composable
fun EditorialCardEntrance(
    index: Int = 0,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
    }
    val delayMs = (index.coerceIn(0, 6) * 35)
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = fadeIn(
            animationSpec = tween(durationMillis = 280, delayMillis = delayMs, easing = FastOutSlowInEasing),
        ) + slideInVertically(
            animationSpec = tween(durationMillis = 320, delayMillis = delayMs, easing = FastOutSlowInEasing),
            initialOffsetY = { (it / 8).coerceAtMost(24) },
        ),
    ) {
        content()
    }
}

/**
 * Smoothly animated linear progress bar so page updates glide instead of snapping.
 */
@Composable
fun AnimatedEditorialProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "animated_progress_bar",
    )
    LinearProgressIndicator(
        progress = { animated },
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp)),
        color = color,
        trackColor = trackColor,
        strokeCap = StrokeCap.Round,
    )
}

/**
 * Interactive half-star rating bar (0.5 to 5.0 in 0.5 increments, represented as 0..10 halfSteps).
 * - Tap left half of any star for `.5`, right half for full star.
 * - Also provides crisp `-0.5` / `+0.5` tactile steppers with spring pop feedback and 48dp touch targets.
 */
@Composable
fun HalfStarRatingBar(
    halfSteps: Int,
    onSelectHalfSteps: (Int) -> Unit,
    modifier: Modifier = Modifier,
    starSize: Dp = 32.dp,
    showStepperControls: Boolean = true,
) {
    val safeHalf = halfSteps.coerceIn(0, 10)
    val haptic = LocalHapticFeedback.current
    val formatted = when {
        safeHalf <= 0 -> "Puanlanmadı"
        safeHalf % 2 == 0 -> "${safeHalf / 2},0 / 5"
        else -> String.format(Locale.forLanguageTag("tr-TR"), "%.1f / 5", safeHalf / 2.0)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("half_star_rating_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                for (starIndex in 1..5) {
                    val fullThreshold = starIndex * 2
                    val halfThreshold = fullThreshold - 1
                    val isFull = safeHalf >= fullThreshold
                    val isHalf = !isFull && safeHalf >= halfThreshold
                    val targetScale = when {
                        safeHalf == fullThreshold || safeHalf == halfThreshold -> 1.16f
                        isFull || isHalf -> 1.04f
                        else -> 1f
                    }
                    val scale by animateFloatAsState(
                        targetValue = targetScale,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                        label = "star_pop_$starIndex",
                    )

                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .pointerInput(safeHalf, starIndex) {
                                detectTapGestures { offset ->
                                    val tappedLeftHalf = offset.x < size.width / 2f
                                    val next = if (tappedLeftHalf) {
                                        if (safeHalf == halfThreshold) 0 else halfThreshold
                                    } else {
                                        if (safeHalf == fullThreshold) halfThreshold else fullThreshold
                                    }
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectHalfSteps(next)
                                }
                            }
                            .testTag("rating_star_$starIndex"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = when {
                                isFull -> Icons.Rounded.Star
                                isHalf -> Icons.AutoMirrored.Rounded.StarHalf
                                else -> Icons.Outlined.StarOutline
                            },
                            contentDescription = "$starIndex yıldız (sol yarı buçuk)",
                            tint = if (isFull || isHalf) StarGold else MaterialTheme.colorScheme.outline,
                            modifier = Modifier
                                .size(starSize)
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                },
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (safeHalf > 0) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    text = formatted,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (safeHalf > 0) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("half_star_value_label"),
                )
            }
        }

        if (showStepperControls) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Yıldızın soluna dokunarak yarım puan (ör. 4,5) verebilirsin",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = {
                            if (safeHalf > 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectHalfSteps(safeHalf - 1)
                            }
                        },
                        enabled = safeHalf > 0,
                        modifier = Modifier.testTag("half_star_decrement"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "0,5 puan azalt",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "0,5",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    IconButton(
                        onClick = {
                            if (safeHalf < 10) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectHalfSteps(safeHalf + 1)
                            }
                        },
                        enabled = safeHalf < 10,
                        modifier = Modifier.testTag("half_star_increment"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "0,5 puan artır",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Clean, understated horizontal scan line for the OCR book-page scanner viewfinder.
 */
@Composable
fun OcrScanLineOverlay(
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.secondary,
) {
    val transition = rememberInfiniteTransition(label = "ocr_scan_line")
    val fraction by transition.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ocr_scan_y",
    )
    Canvas(modifier = modifier) {
        val y = size.height * fraction
        drawLine(
            color = lineColor.copy(alpha = 0.85f),
            start = Offset(size.width * 0.06f, y),
            end = Offset(size.width * 0.94f, y),
            strokeWidth = 2.5.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Compact rating pill displaying half-star values like "4,5 ★".
 */
@Composable
fun HalfStarBadgePill(
    formattedRating: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = StarGold,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = formattedRating,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
