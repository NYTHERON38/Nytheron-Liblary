package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LoraFontFamily
import kotlinx.coroutines.launch

/**
 * Clean, theme-matched Nytheron Library emblem.
 * Uses a restrained matte tactile surface derived directly from the active theme's colorScheme
 * (all 5 palettes, Light & Dark) so the transparent open-book mark looks like a real debossed
 * publisher bookplate rather than a flashy gradient badge.
 */
@Composable
fun NytheronBrandLogo(
    size: Dp,
    cornerRadius: Dp = (size * 0.22f),
    animatedSheen: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDarkSurface = scheme.background.luminance() < 0.35f

    // Grounded, realistic matte container derived from the active palette
    val containerColor = remember(scheme.primary, scheme.surfaceContainerHigh, isDarkSurface) {
        if (isDarkSurface) {
            lerp(scheme.surfaceContainerHigh, scheme.background, 0.25f)
        } else {
            scheme.primary
        }
    }
    val borderColor = remember(scheme.outlineVariant, scheme.primary, isDarkSurface) {
        if (isDarkSurface) {
            scheme.outlineVariant.copy(alpha = 0.9f)
        } else {
            lerp(scheme.primary, Color.Black, 0.18f).copy(alpha = 0.45f)
        }
    }

    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        shadowElevation = if (size >= 64.dp) 4.dp else 1.dp,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .size(size)
            .testTag("nytheron_brand_logo"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize(),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_nytheron_mark),
                contentDescription = "Nytheron Library logosu",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.16f),
            )
        }
    }
}

/**
 * Clean, understated editorial launch transition matching the active Light/Dark theme.
 * Driven purely by Compose's Animatable clock so it plays smoothly at 60/120fps on devices
 * and fast-forwards cleanly during Compose UI tests. Tap anywhere to dismiss immediately.
 */
@Composable
fun NytheronLaunchSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    val timeline = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.88f) }
    var dismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 1050,
                easing = LinearEasing,
            ),
        )
        if (!dismissed) {
            dismissed = true
            onFinished()
        }
    }

    val t = timeline.value
    val exitFraction = ((t - 0.76f) / 0.24f).coerceIn(0f, 1f)
    val overlayAlpha = 1f - CubicBezierEasing(0.4f, 0f, 0.2f, 1f).transform(exitFraction)

    val logoAlpha = (t / 0.24f).coerceIn(0f, 1f)
    val ruleFraction = ((t - 0.20f) / 0.24f).coerceIn(0f, 1f)
    val titleAlpha = ((t - 0.18f) / 0.26f).coerceIn(0f, 1f)
    val titleOffsetY = (1f - titleAlpha) * 14f
    val subtitleAlpha = ((t - 0.32f) / 0.24f).coerceIn(0f, 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha }
            .background(scheme.background)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                if (!dismissed) {
                    dismissed = true
                    scope.launch { timeline.snapTo(1f) }
                    onFinished()
                }
            }
            .testTag("nytheron_launch_splash"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            NytheronBrandLogo(
                size = 96.dp,
                cornerRadius = 22.dp,
                modifier = Modifier.graphicsLayer {
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                    alpha = logoAlpha
                },
            )

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Nytheron Library",
                fontFamily = LoraFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 28.sp,
                letterSpacing = (-0.4).sp,
                color = scheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha
                    translationY = titleOffsetY
                },
            )

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .width((38f * ruleFraction).dp)
                    .height(1.5.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(scheme.secondary),
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Kişisel Kitaplık ve Okuma Arşivi",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer {
                    alpha = subtitleAlpha
                },
            )
        }
    }
}

/**
 * Reusable subtle entrance container (clean fade + short vertical slide) for hero elements & cards.
 */
@Composable
fun StaggeredEntrance(
    delayMillis: Int = 0,
    durationMillis: Int = 260,
    offsetYDp: Float = 10f,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = durationMillis,
                delayMillis = delayMillis,
                easing = FastOutSlowInEasing,
            ),
        )
    }
    Box(
        modifier = modifier
            .alpha(progress.value)
            .graphicsLayer {
                translationY = (1f - progress.value) * offsetYDp * density
            },
    ) {
        content()
    }
}
