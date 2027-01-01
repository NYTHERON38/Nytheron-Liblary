package com.example.ui.components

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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.StreakMilestone
import com.example.ui.theme.LoraFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen milestone celebration dialog featuring 12 COMPLETELY DISTINCT custom Canvas
 * animations (10, 50, 100..1000 days) PLUS the ultra-extravagant LEGENDARY final ascension
 * unlocked immediately after 1000 days (nothing comes after LEGENDARY).
 */
@Composable
fun StreakMilestoneCelebrationDialog(
    milestone: StreakMilestone,
    isPreviewMode: Boolean = false,
    onShareStory: () -> Unit,
    onProceedToLegendary: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val isLegendary = milestone.isFinalLegendary
    val primary = Color(0xFF000000L or (milestone.primaryHex and 0xFFFFFFL))
    val secondary = Color(0xFF000000L or (milestone.secondaryHex and 0xFFFFFFL))
    val accent = Color(0xFF000000L or (milestone.accentHex and 0xFFFFFFL))
    val bgTop = Color(0xFF000000L or (milestone.bgTopHex and 0xFFFFFFL))
    val bgBottom = Color(0xFF000000L or (milestone.bgBottomHex and 0xFFFFFFL))

    val effectiveDismiss = {
        if (milestone == StreakMilestone.DAYS_1000 && !isPreviewMode && onProceedToLegendary != null) {
            onProceedToLegendary()
        } else {
            onDismiss()
        }
    }

    var revealed by remember(milestone) { mutableStateOf(false) }
    LaunchedEffect(milestone) { revealed = true }

    val badgeScale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.25f,
        animationSpec = spring(
            dampingRatio = if (isLegendary) Spring.DampingRatioLowBouncy else Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
        label = "milestone_badge_scale",
    )

    val infinite = rememberInfiniteTransition(label = "milestone_anim_${milestone.name}")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isLegendary) 5600 else 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "milestone_phase",
    )
    val fastPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "milestone_fast_phase",
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isLegendary) 1100 else 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "milestone_pulse",
    )

    Dialog(
        onDismissRequest = effectiveDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val rootTag = if (isLegendary) {
            "streak_milestone_celebration_legendary"
        } else {
            "streak_milestone_celebration_${milestone.days}"
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isLegendary) {
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFF1A083B),
                                Color(0xFF070514),
                                Color(0xFF140728),
                                Color(0xFF04030A),
                            )
                        )
                    } else {
                        Brush.verticalGradient(listOf(bgTop, bgBottom, bgTop))
                    }
                )
                .testTag(rootTag),
        ) {
            // Unique Canvas choreography per milestone tier
            Canvas(modifier = Modifier.fillMaxSize()) {
                when (milestone) {
                    StreakMilestone.DAYS_10 -> drawEmberIgnition(phase, pulse, primary, secondary, accent)
                    StreakMilestone.DAYS_50 -> drawSolarFlare(phase, pulse, primary, secondary, accent)
                    StreakMilestone.DAYS_100 -> drawEmeraldAurora(phase, primary, secondary, accent)
                    StreakMilestone.DAYS_200 -> drawSapphireConstellation(phase, pulse, primary, secondary, accent)
                    StreakMilestone.DAYS_300 -> drawRubyVortex(phase, primary, secondary, accent)
                    StreakMilestone.DAYS_400 -> drawAmethystPrism(phase, pulse, primary, secondary, accent)
                    StreakMilestone.DAYS_500 -> drawGoldenPhoenix(phase, pulse, primary, secondary, accent)
                    StreakMilestone.DAYS_600 -> drawPolarWaves(phase, primary, secondary, accent)
                    StreakMilestone.DAYS_700 -> drawCosmicSupernova(phase, pulse, primary, secondary, accent)
                    StreakMilestone.DAYS_800 -> drawImperialMandala(phase, pulse, primary, secondary, accent)
                    StreakMilestone.DAYS_900 -> drawMeteorShower(phase, primary, secondary, accent)
                    StreakMilestone.DAYS_1000 -> drawMillenniumFireworks(phase, pulse, primary, secondary, accent)
                    StreakMilestone.LEGENDARY -> drawLegendaryAscension(phase, pulse, fastPhase)
                }
            }

            IconButton(
                onClick = effectiveDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .testTag("milestone_close_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Kapat",
                    tint = Color.White,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = if (isLegendary) Color(0xFFFFD700).copy(alpha = 0.20f) else Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(
                        width = if (isLegendary) 1.5.dp else 1.dp,
                        brush = if (isLegendary) {
                            Brush.horizontalGradient(
                                listOf(Color(0xFFFFD700), Color(0xFF22D3EE), Color(0xFFF43F5E), Color(0xFFFFD700))
                            )
                        } else {
                            Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), accent.copy(alpha = 0.55f)))
                        },
                    ),
                ) {
                    Text(
                        text = when {
                            isLegendary && isPreviewMode -> "LEGENDARY • SON ZİRVE ÖNİZLEME"
                            isLegendary -> "EFSANEVİ SON ZİRVE • BUNDAN SONRASI YOK"
                            isPreviewMode -> "ÖZEL SERİ ANİMASYONU ÖNİZLEME"
                            else -> "YENİ SERİ KİLOMETRE TAŞI!"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = if (isLegendary) Color(0xFFFEF08A) else accent,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (isLegendary) {
                        // Ultra-extravagant holographic LEGENDARY crest
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.scale(badgeScale * (0.96f + (pulse - 0.92f) * 0.28f)),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(0xFF0B061C).copy(alpha = 0.72f),
                                border = BorderStroke(
                                    4.dp,
                                    Brush.sweepGradient(
                                        listOf(
                                            Color(0xFFFFD700),
                                            Color(0xFF22D3EE),
                                            Color(0xFFA855F7),
                                            Color(0xFFF43F5E),
                                            Color(0xFFFFFBEB),
                                            Color(0xFFFFD700),
                                        )
                                    ),
                                ),
                                modifier = Modifier.size(230.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(10.dp)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    Color(0xFFFFD700).copy(alpha = 0.36f),
                                                    Color(0xFFA855F7).copy(alpha = 0.22f),
                                                    Color(0xFF080514).copy(alpha = 0.92f),
                                                )
                                            ),
                                            CircleShape,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.WorkspacePremium,
                                            contentDescription = "Legendary",
                                            tint = Color(0xFFFFD700),
                                            modifier = Modifier.size(44.dp),
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "LEGENDARY",
                                            fontFamily = LoraFontFamily,
                                            fontSize = 27.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 2.2.sp,
                                            color = Color(0xFFFFFBEB),
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "1000+ GÜN",
                                            style = MaterialTheme.typography.labelLarge.copy(
                                                letterSpacing = 2.4.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = Color(0xFF22D3EE),
                                        )
                                        Text(
                                            text = "SON ZİRVE",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                letterSpacing = 1.8.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = Color(0xFFFFD700),
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Standard Glowing Emblem Crest (10..1000 days)
                        Surface(
                            shape = CircleShape,
                            color = primary.copy(alpha = 0.22f),
                            border = BorderStroke(3.dp, Brush.sweepGradient(listOf(primary, accent, secondary, primary))),
                            modifier = Modifier
                                .size(196.dp)
                                .scale(badgeScale * (0.97f + (pulse - 0.92f) * 0.2f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = when {
                                        milestone.days >= 800 -> Icons.Rounded.WorkspacePremium
                                        milestone.days >= 300 -> Icons.Rounded.EmojiEvents
                                        milestone.days >= 100 -> Icons.Rounded.AutoAwesome
                                        else -> Icons.Rounded.LocalFireDepartment
                                    },
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = milestone.days.toString(),
                                    fontFamily = LoraFontFamily,
                                    fontSize = if (milestone.days >= 1000) 52.sp else 60.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                                Text(
                                    text = "GÜN SERİ",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        letterSpacing = 2.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = accent,
                                )
                            }
                        }
                    }

                    Text(
                        text = milestone.titleTr,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isLegendary) Color(0xFFFFFBEB) else Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = milestone.subtitleTr,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (milestone == StreakMilestone.DAYS_1000 && onProceedToLegendary != null) {
                        Button(
                            onClick = onProceedToLegendary,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFD700),
                                contentColor = Color(0xFF140A2B),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("milestone_proceed_legendary_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "LEGENDARY Zirvesini Aç",
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    Button(
                        onClick = onShareStory,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isLegendary) Color(0xFFFFD700) else primary,
                            contentColor = if (isLegendary) Color(0xFF120826) else Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("milestone_share_story_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isLegendary) {
                                "LEGENDARY Kartını Paylaş (9:16)"
                            } else {
                                "TikTok / Instagram'da Paylaş (9:16)"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    OutlinedButton(
                        onClick = effectiveDismiss,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isLegendary) Color(0xFFFFD700).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.35f),
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("milestone_continue_button"),
                    ) {
                        Text(
                            text = when {
                                milestone == StreakMilestone.DAYS_1000 && !isPreviewMode && onProceedToLegendary != null ->
                                    "Devam Et → LEGENDARY"
                                isPreviewMode -> "Önizlemeyi Kapat"
                                isLegendary -> "Efsane Olarak Devam Et"
                                else -> "Harika! Okumaya Devam Et"
                            }
                        )
                    }
                }
            }
        }
    }
}

// 1. 10 DAYS: Rising fire embers + warm pulsing rings
private fun DrawScope.drawEmberIgnition(phase: Float, pulse: Float, p: Color, s: Color, a: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.44f
    for (r in 1..4) {
        drawCircle(
            color = p.copy(alpha = 0.14f / r),
            radius = 95f * r * pulse,
            center = Offset(cx, cy),
            style = Stroke(width = 3f),
        )
    }
    for (i in 0 until 26) {
        val t = (phase + i * 0.038f) % 1f
        val x = size.width * ((i * 37 % 100) / 100f) + sin(t * 2 * PI + i).toFloat() * 24f
        val y = size.height * (1.05f - t * 1.15f)
        val alpha = (1f - t).coerceIn(0f, 1f) * 0.85f
        drawCircle(
            color = if (i % 2 == 0) a.copy(alpha = alpha) else s.copy(alpha = alpha),
            radius = 3.5f + (i % 4) * 2.2f,
            center = Offset(x, y),
        )
    }
}

// 2. 50 DAYS: Rotating golden solar beams + orbiting sparks
private fun DrawScope.drawSolarFlare(phase: Float, pulse: Float, p: Color, s: Color, a: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.44f
    val rot = phase * 2f * PI.toFloat()
    val rayCount = 18
    for (i in 0 until rayCount) {
        val ang = rot + (2f * PI.toFloat() * i / rayCount)
        val len = (if (i % 2 == 0) 420f else 310f) * pulse
        drawLine(
            color = (if (i % 2 == 0) p else s).copy(alpha = 0.34f),
            start = Offset(cx + cos(ang) * 110f, cy + sin(ang) * 110f),
            end = Offset(cx + cos(ang) * len, cy + sin(ang) * len),
            strokeWidth = if (i % 2 == 0) 7f else 3.5f,
            cap = StrokeCap.Round,
        )
    }
    for (i in 0 until 12) {
        val ang = -rot * 1.5f + (2f * PI.toFloat() * i / 12f)
        val r = 210f + (i % 3) * 42f
        drawCircle(color = a.copy(alpha = 0.85f), radius = 6f, center = Offset(cx + cos(ang) * r, cy + sin(ang) * r))
    }
}

// 3. 100 DAYS: Flowing emerald aurora ribbons + diamond glints
private fun DrawScope.drawEmeraldAurora(phase: Float, p: Color, s: Color, a: Color) {
    for (band in 0 until 4) {
        val path = Path()
        val baseY = size.height * (0.22f + band * 0.14f)
        path.moveTo(0f, baseY)
        val steps = 28
        for (i in 0..steps) {
            val x = size.width * i / steps
            val wave = sin(phase * 2 * PI + i * 0.45 + band * 1.2).toFloat() * (46f + band * 12f)
            path.lineTo(x, baseY + wave)
        }
        drawPath(
            path = path,
            color = (if (band % 2 == 0) p else s).copy(alpha = 0.28f),
            style = Stroke(width = 24f - band * 3f, cap = StrokeCap.Round),
        )
    }
    for (i in 0 until 18) {
        val t = (phase + i * 0.055f) % 1f
        val cx = size.width * ((i * 53 % 92 + 4) / 100f)
        val cy = size.height * (0.85f - t * 0.72f)
        val sz = 10f * sin(t * PI).toFloat()
        if (sz > 1f) {
            drawLine(a.copy(alpha = 0.8f), Offset(cx - sz, cy), Offset(cx + sz, cy), strokeWidth = 2.5f)
            drawLine(a.copy(alpha = 0.8f), Offset(cx, cy - sz), Offset(cx, cy + sz), strokeWidth = 2.5f)
        }
    }
}

// 4. 200 DAYS: Sapphire constellation network with pulsing stars
private fun DrawScope.drawSapphireConstellation(phase: Float, pulse: Float, p: Color, s: Color, a: Color) {
    val pts = (0 until 14).map { i ->
        val angle = (2.0 * PI * i / 14.0) + phase * 0.35
        val rx = size.width * (0.18f + (i % 4) * 0.09f)
        val ry = size.height * (0.14f + (i % 3) * 0.11f)
        Offset(
            size.width / 2f + cos(angle).toFloat() * rx,
            size.height * 0.44f + sin(angle).toFloat() * ry,
        )
    }
    for (i in pts.indices) {
        val next = pts[(i + 1) % pts.size]
        val skip = pts[(i + 3) % pts.size]
        drawLine(s.copy(alpha = 0.25f), pts[i], next, strokeWidth = 2f)
        if (i % 2 == 0) drawLine(p.copy(alpha = 0.18f), pts[i], skip, strokeWidth = 1.5f)
    }
    pts.forEachIndexed { idx, pt ->
        val r = (4f + (idx % 3) * 2.5f) * pulse
        drawCircle(a.copy(alpha = 0.9f), radius = r, center = pt)
        drawCircle(p.copy(alpha = 0.28f), radius = r * 2.6f, center = pt)
    }
}

// 5. 300 DAYS: Ruby dual spiral vortex + expanding shockwaves
private fun DrawScope.drawRubyVortex(phase: Float, p: Color, s: Color, a: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.44f
    for (arm in 0 until 2) {
        val offset = arm * PI.toFloat()
        for (i in 0 until 40) {
            val frac = i / 40f
            val theta = phase * 2f * PI.toFloat() + frac * 5.2f + offset
            val radius = 70f + frac * 340f
            val x = cx + cos(theta) * radius
            val y = cy + sin(theta) * radius
            drawCircle(
                color = (if (arm == 0) p else s).copy(alpha = (1f - frac * 0.7f) * 0.85f),
                radius = 9f * (1f - frac * 0.55f),
                center = Offset(x, y),
            )
        }
    }
    val waveR = 110f + (phase * 360f)
    drawCircle(a.copy(alpha = (1f - phase) * 0.5f), radius = waveR, center = Offset(cx, cy), style = Stroke(4f))
}

// 6. 400 DAYS: Rotating amethyst crystalline prisms
private fun DrawScope.drawAmethystPrism(phase: Float, pulse: Float, p: Color, s: Color, a: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.44f
    val layers = listOf(165f to 6, 240f to 6, 320f to 8)
    layers.forEachIndexed { idx, (rad, sides) ->
        val dir = if (idx % 2 == 0) 1f else -1f
        val rot = phase * 2f * PI.toFloat() * dir
        val path = Path()
        for (k in 0..sides) {
            val ang = rot + (2f * PI.toFloat() * k / sides)
            val px = cx + cos(ang) * rad * pulse
            val py = cy + sin(ang) * rad * pulse
            if (k == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        drawPath(
            path = path,
            color = when (idx) {
                0 -> a.copy(alpha = 0.55f)
                1 -> s.copy(alpha = 0.40f)
                else -> p.copy(alpha = 0.30f)
            },
            style = Stroke(width = 4f - idx * 0.8f),
        )
    }
}

// 7. 500 DAYS: Golden Phoenix symmetrical wing arcs + champagne confetti
private fun DrawScope.drawGoldenPhoenix(phase: Float, pulse: Float, p: Color, s: Color, a: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.44f
    for (wing in 1..5) {
        val spread = 90f + wing * 54f * pulse
        val lift = sin(phase * 2 * PI + wing * 0.4).toFloat() * 26f
        val leftWing = Path().apply {
            moveTo(cx - 50f, cy)
            quadraticTo(cx - spread * 0.65f, cy - 120f - wing * 24f + lift, cx - spread, cy - 20f + lift)
        }
        val rightWing = Path().apply {
            moveTo(cx + 50f, cy)
            quadraticTo(cx + spread * 0.65f, cy - 120f - wing * 24f + lift, cx + spread, cy - 20f + lift)
        }
        val wingColor = (if (wing % 2 == 0) p else s).copy(alpha = 0.55f - wing * 0.07f)
        drawPath(leftWing, color = wingColor, style = Stroke(width = 7f - wing, cap = StrokeCap.Round))
        drawPath(rightWing, color = wingColor, style = Stroke(width = 7f - wing, cap = StrokeCap.Round))
    }
    for (i in 0 until 24) {
        val t = (phase + i * 0.042f) % 1f
        val x = size.width * ((i * 29 + 11) % 100 / 100f)
        val y = size.height * t
        drawCircle(
            color = (if (i % 3 == 0) a else p).copy(alpha = 0.75f * (1f - t * 0.5f)),
            radius = 5f,
            center = Offset(x, y),
        )
    }
}

// 8. 600 DAYS: Polar multi-harmonic cyan curtain waves + drifting light snow
private fun DrawScope.drawPolarWaves(phase: Float, p: Color, s: Color, a: Color) {
    for (col in 0 until 16) {
        val x = size.width * (col + 0.5f) / 16f
        val topY = size.height * 0.08f + sin(phase * 2 * PI + col * 0.5).toFloat() * 60f
        val bottomY = size.height * 0.75f + cos(phase * 2 * PI + col * 0.4).toFloat() * 70f
        drawLine(
            brush = Brush.verticalGradient(listOf(Color.Transparent, p.copy(alpha = 0.28f), s.copy(alpha = 0.18f), Color.Transparent)),
            start = Offset(x, topY),
            end = Offset(x, bottomY),
            strokeWidth = 28f,
            cap = StrokeCap.Round,
        )
    }
    for (i in 0 until 22) {
        val t = (phase + i * 0.045f) % 1f
        val x = size.width * ((i * 41 % 100) / 100f) + cos(t * 2 * PI).toFloat() * 18f
        val y = size.height * t
        drawCircle(a.copy(alpha = 0.75f), radius = 3.5f + (i % 3), center = Offset(x, y))
    }
}

// 9. 700 DAYS: Cosmic supernova rays + tilted planetary rings
private fun DrawScope.drawCosmicSupernova(phase: Float, pulse: Float, p: Color, s: Color, a: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.44f
    for (i in 0 until 24) {
        val ang = phase * PI.toFloat() + (2f * PI.toFloat() * i / 24f)
        val len = 210f + (i % 3) * 85f * pulse
        drawLine(
            color = (if (i % 2 == 0) p else s).copy(alpha = 0.35f),
            start = Offset(cx, cy),
            end = Offset(cx + cos(ang) * len, cy + sin(ang) * len),
            strokeWidth = 3f,
        )
    }
    // Tilted orbital ellipse approximated by points
    val orbitPath = Path()
    for (i in 0..48) {
        val t = 2.0 * PI * i / 48.0
        val ox = cos(t).toFloat() * 310f
        val oy = sin(t).toFloat() * 96f
        val tilt = 0.45f
        val rx = cx + ox * cos(tilt) - oy * sin(tilt)
        val ry = cy + ox * sin(tilt) + oy * cos(tilt)
        if (i == 0) orbitPath.moveTo(rx, ry) else orbitPath.lineTo(rx, ry)
    }
    drawPath(orbitPath, color = a.copy(alpha = 0.55f), style = Stroke(3.5f))
    val planetT = phase * 2.0 * PI
    val px0 = cos(planetT).toFloat() * 310f
    val py0 = sin(planetT).toFloat() * 96f
    val tilt = 0.45f
    drawCircle(
        color = a,
        radius = 12f,
        center = Offset(cx + px0 * cos(tilt) - py0 * sin(tilt), cy + px0 * sin(tilt) + py0 * cos(tilt)),
    )
}

// 10. 800 DAYS: Obsidian & Gold imperial rotating 12-point mandala
private fun DrawScope.drawImperialMandala(phase: Float, pulse: Float, p: Color, s: Color, a: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.44f
    val rot = phase * 2f * PI.toFloat()
    val petals = 12
    for (i in 0 until petals) {
        val ang = rot + (2f * PI.toFloat() * i / petals)
        val px = cx + cos(ang) * 235f * pulse
        val py = cy + sin(ang) * 235f * pulse
        drawCircle(color = p.copy(alpha = 0.30f), radius = 64f, center = Offset(px, py), style = Stroke(2.5f))
        drawLine(s.copy(alpha = 0.45f), Offset(cx, cy), Offset(px, py), strokeWidth = 2f)
    }
    drawCircle(a.copy(alpha = 0.25f), radius = 300f * pulse, center = Offset(cx, cy), style = Stroke(2f))
}

// 11. 900 DAYS: Silver-cyan diagonal meteor shower
private fun DrawScope.drawMeteorShower(phase: Float, p: Color, s: Color, a: Color) {
    for (i in 0 until 16) {
        val t = (phase * 1.4f + i * 0.09f) % 1f
        val startX = size.width * ((i * 23 % 110) / 100f) + 120f
        val startY = -60f + (i % 5) * 140f
        val headX = startX - t * size.width * 0.95f
        val headY = startY + t * size.height * 0.72f
        val tailX = headX + 110f
        val tailY = headY - 82f
        drawLine(
            brush = Brush.linearGradient(listOf(a, p.copy(alpha = 0.4f), Color.Transparent), Offset(headX, headY), Offset(tailX, tailY)),
            start = Offset(headX, headY),
            end = Offset(tailX, tailY),
            strokeWidth = 4.5f,
            cap = StrokeCap.Round,
        )
        drawCircle(s.copy(alpha = 0.9f), radius = 4.5f, center = Offset(headX, headY))
    }
}

// 12. 1000 DAYS: Millennium Legend — multi-burst chromatic fireworks + golden crown halo
private fun DrawScope.drawMillenniumFireworks(phase: Float, pulse: Float, p: Color, s: Color, a: Color) {
    val cx = size.width / 2f
    val cy = size.height * 0.44f
    // Rotating golden crown rays
    for (i in 0 until 32) {
        val ang = phase * PI.toFloat() + (2f * PI.toFloat() * i / 32f)
        val outer = (if (i % 2 == 0) 360f else 280f) * pulse
        drawLine(
            color = (when (i % 3) { 0 -> p; 1 -> s; else -> a }).copy(alpha = 0.38f),
            start = Offset(cx + cos(ang) * 120f, cy + sin(ang) * 120f),
            end = Offset(cx + cos(ang) * outer, cy + sin(ang) * outer),
            strokeWidth = if (i % 2 == 0) 5f else 2.5f,
            cap = StrokeCap.Round,
        )
    }
    // 4 staggered firework bursts across the sky
    val burstCenters = listOf(
        Offset(size.width * 0.22f, size.height * 0.20f) to p,
        Offset(size.width * 0.78f, size.height * 0.24f) to s,
        Offset(size.width * 0.20f, size.height * 0.70f) to a,
        Offset(size.width * 0.80f, size.height * 0.68f) to p,
    )
    burstCenters.forEachIndexed { idx, (center, col) ->
        val t = (phase + idx * 0.25f) % 1f
        val radius = 20f + t * 140f
        val alpha = (1f - t).coerceIn(0f, 1f)
        for (spark in 0 until 12) {
            val ang = 2f * PI.toFloat() * spark / 12f
            drawCircle(
                color = col.copy(alpha = alpha * 0.9f),
                radius = 5.5f * (1f - t * 0.5f),
                center = Offset(center.x + cos(ang) * radius, center.y + sin(ang) * radius),
            )
        }
    }
}

// 13. FINAL CAPSTONE — LEGENDARY: Ultra-extravagant 6-layer prismatic ascension choreography
// (Shifting cosmic nebula + 28 volumetric god-rays + triple counter-rotating sacred mandalas
//  + sweeping seraphim/phoenix light wings + crackling energy arcs & dual shockwaves + 72-star storm)
private fun DrawScope.drawLegendaryAscension(phase: Float, pulse: Float, fastPhase: Float) {
    val cx = size.width / 2f
    val cy = size.height * 0.43f
    val minDim = minOf(size.width, size.height)

    val gold = Color(0xFFFFD700)
    val cyan = Color(0xFF22D3EE)
    val violet = Color(0xFFA855F7)
    val rose = Color(0xFFF43F5E)
    val starlight = Color(0xFFFFFBEB)

    // Layer 1: Breathing multi-stop hyper-prismatic nebula halo
    val nebulaRadius = minDim * (0.72f + (pulse - 0.92f) * 0.45f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                gold.copy(alpha = 0.42f),
                cyan.copy(alpha = 0.24f),
                violet.copy(alpha = 0.20f),
                rose.copy(alpha = 0.10f),
                Color.Transparent,
            ),
            center = Offset(cx, cy),
            radius = nebulaRadius,
        ),
        radius = nebulaRadius,
        center = Offset(cx, cy),
    )

    // Layer 2: 28 Volumetric rotating prismatic god-rays
    val rayCount = 28
    val rayColors = listOf(gold, cyan, violet, rose, starlight)
    val slowRot = phase * 2f * PI.toFloat()
    for (i in 0 until rayCount) {
        val ang = slowRot * 0.5f + (2f * PI.toFloat() * i / rayCount)
        val innerR = minDim * 0.16f
        val outerR = minDim * (if (i % 2 == 0) 0.85f else 0.60f) * pulse
        val col = rayColors[i % rayColors.size]
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(col.copy(alpha = 0.65f), col.copy(alpha = 0.15f), Color.Transparent),
                start = Offset(cx + cos(ang) * innerR, cy + sin(ang) * innerR),
                end = Offset(cx + cos(ang) * outerR, cy + sin(ang) * outerR),
            ),
            start = Offset(cx + cos(ang) * innerR, cy + sin(ang) * innerR),
            end = Offset(cx + cos(ang) * outerR, cy + sin(ang) * outerR),
            strokeWidth = if (i % 2 == 0) 11f else 4.5f,
            cap = StrokeCap.Round,
        )
    }

    // Layer 3: Sweeping symmetrical Seraphim / Phoenix Ascension Wings (7 feathered tiers)
    for (wing in 1..7) {
        val spread = minDim * (0.28f + wing * 0.088f) * (0.96f + (pulse - 0.92f) * 0.25f)
        val flap = sin(phase * 2.0 * PI + wing * 0.38).toFloat() * 36f
        val lift = minDim * (0.14f + wing * 0.042f)
        val leftWing = Path().apply {
            moveTo(cx - minDim * 0.10f, cy + 12f)
            quadraticTo(cx - spread * 0.66f, cy - lift + flap, cx - spread, cy - 18f + wing * 16f + flap)
        }
        val rightWing = Path().apply {
            moveTo(cx + minDim * 0.10f, cy + 12f)
            quadraticTo(cx + spread * 0.66f, cy - lift + flap, cx + spread, cy - 18f + wing * 16f + flap)
        }
        val wingCol = when (wing % 3) {
            0 -> cyan
            1 -> gold
            else -> rose
        }.copy(alpha = (0.72f - wing * 0.07f).coerceAtLeast(0.18f))
        val strokeW = (11f - wing * 1.1f).coerceAtLeast(2.5f)
        drawPath(leftWing, color = wingCol, style = Stroke(width = strokeW, cap = StrokeCap.Round))
        drawPath(rightWing, color = wingCol, style = Stroke(width = strokeW, cap = StrokeCap.Round))
    }

    // Layer 4: Triple counter-rotating sacred geometry mandalas (12-gon, 8-gon, 6-gon)
    val mandalaConfigs = listOf(
        Triple(minDim * 0.44f, 12, 1f to gold),
        Triple(minDim * 0.35f, 8, -1.4f to cyan),
        Triple(minDim * 0.27f, 6, 2.0f to rose),
    )
    mandalaConfigs.forEach { (radius, sides, dirAndCol) ->
        val (speed, col) = dirAndCol
        val rot = slowRot * speed
        val polyPath = Path()
        for (k in 0..sides) {
            val ang = rot + (2f * PI.toFloat() * k / sides)
            val px = cx + cos(ang) * radius * pulse
            val py = cy + sin(ang) * radius * pulse
            if (k == 0) polyPath.moveTo(px, py) else polyPath.lineTo(px, py)
        }
        drawPath(polyPath, color = col.copy(alpha = 0.48f), style = Stroke(width = 3.2f))
    }

    // Layer 5: Dual expanding cosmic shockwaves + crackling prismatic lightning arcs
    for (waveIdx in 0..1) {
        val wt = (fastPhase + waveIdx * 0.5f) % 1f
        val wr = minDim * (0.18f + wt * 0.68f)
        val wa = (1f - wt).coerceIn(0f, 1f)
        drawCircle(
            color = (if (waveIdx == 0) gold else cyan).copy(alpha = wa * 0.55f),
            radius = wr,
            center = Offset(cx, cy),
            style = Stroke(width = 5f * wa + 1f),
        )
    }

    val arcCount = 8
    for (i in 0 until arcCount) {
        val baseAng = fastPhase * 2f * PI.toFloat() + (2f * PI.toFloat() * i / arcCount)
        val boltPath = Path()
        val startR = minDim * 0.22f
        boltPath.moveTo(cx + cos(baseAng) * startR, cy + sin(baseAng) * startR)
        for (seg in 1..4) {
            val r = startR + seg * (minDim * 0.085f)
            val jitter = sin(fastPhase * 12.0 * PI + i * 2.1 + seg * 1.7).toFloat() * 0.16f
            boltPath.lineTo(cx + cos(baseAng + jitter) * r, cy + sin(baseAng + jitter) * r)
        }
        val boltCol = if (i % 2 == 0) cyan else starlight
        drawPath(
            path = boltPath,
            color = boltCol.copy(alpha = 0.52f),
            style = Stroke(width = 2.6f, cap = StrokeCap.Round),
        )
    }

    // Layer 6: 72-particle diamond starlight & golden meteor storm across the entire screen
    for (i in 0 until 72) {
        val t = (phase * (0.8f + (i % 3) * 0.35f) + i * 0.014f) % 1f
        val col = rayColors[i % rayColors.size]
        if (i % 5 == 0) {
            // Diagonal golden-cyan shooting star
            val sx = size.width * ((i * 19 % 110) / 100f) + 60f
            val sy = -40f + (i % 6) * (size.height * 0.14f)
            val hx = sx - t * size.width * 0.85f
            val hy = sy + t * size.height * 0.65f
            drawLine(
                brush = Brush.linearGradient(
                    colors = listOf(starlight, col.copy(alpha = 0.5f), Color.Transparent),
                    start = Offset(hx, hy),
                    end = Offset(hx + 76f, hy - 54f),
                ),
                start = Offset(hx, hy),
                end = Offset(hx + 76f, hy - 54f),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round,
            )
            drawCircle(starlight.copy(alpha = 0.95f), radius = 4f, center = Offset(hx, hy))
        } else {
            // Rising & twinkling prismatic diamond sparkles
            val px = size.width * ((i * 37 + 13) % 96 + 2) / 100f + sin(t * 2 * PI + i).toFloat() * 20f
            val py = size.height * (1.05f - t * 1.12f)
            val twinkle = sin(fastPhase * 2 * PI + i).toFloat().let { (it + 1f) * 0.5f }
            val alpha = (1f - t * 0.7f) * (0.35f + twinkle * 0.65f)
            val sz = 4f + (i % 4) * 2.5f
            drawCircle(col.copy(alpha = alpha), radius = sz * 0.65f, center = Offset(px, py))
            if (i % 3 == 0) {
                drawLine(starlight.copy(alpha = alpha), Offset(px - sz * 1.5f, py), Offset(px + sz * 1.5f, py), strokeWidth = 1.8f)
                drawLine(starlight.copy(alpha = alpha), Offset(px, py - sz * 1.5f), Offset(px, py + sz * 1.5f), strokeWidth = 1.8f)
            }
        }
    }
}

