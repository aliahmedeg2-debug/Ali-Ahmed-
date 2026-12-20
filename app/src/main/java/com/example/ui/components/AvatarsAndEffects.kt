package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AiFriend
import com.example.data.RosChatConstants
import com.example.ui.theme.AVATAR_GRADIENTS
import com.example.ui.theme.LocalRosChatPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun RosAvatar(
    name: String,
    emoji: String = "",
    colorIndex: Int = -1,
    botFriend: AiFriend? = null,
    size: Dp = 42.dp,
    borderColor: Color? = null,
    borderWidth: Dp = 0.dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalRosChatPalette.current
    val baseMod = modifier
        .size(size)
        .clip(CircleShape)
        .let { if (borderColor != null && borderWidth > 0.dp) it.border(borderWidth, borderColor, CircleShape) else it }

    if (botFriend != null) {
        AiFriendAvatar(friend = botFriend, modifier = baseMod)
        return
    }

    val useGradient = emoji.isNotBlank() || colorIndex in 0..5
    val bgBrush = if (useGradient) {
        val g = AVATAR_GRADIENTS[(if (colorIndex in 0..5) colorIndex else 0)]
        Brush.linearGradient(g)
    } else {
        Brush.linearGradient(listOf(palette.chip, palette.chip))
    }
    val textColor = if (useGradient) Color.White else palette.chipInk
    val label = if (emoji.isNotBlank()) emoji.take(4) else RosChatConstants.avatarInitial(name)
    val fontSize = (size.value * if (emoji.isNotBlank()) 0.48f else 0.38f).sp

    Box(
        modifier = baseMod.background(bgBrush),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
fun AiFriendAvatar(friend: AiFriend, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 64f
        val c1 = Color.hsl(friend.hue, 0.80f, 0.74f)
        val c2 = Color.hsl((friend.hue + 40f) % 360f, 0.70f, 0.52f)
        drawRect(
            brush = Brush.linearGradient(listOf(c1, c2), start = Offset.Zero, end = Offset(size.width, size.height))
        )

        val hair = Color(friend.hairHex)
        val skin = Color(friend.skinHex)
        val shirt = Color(friend.shirtHex)

        // Back hair
        if (friend.hairStyle == 0 || friend.hairStyle == 3) {
            drawRoundRect(
                color = hair,
                topLeft = Offset(16f * s, 14f * s),
                size = Size(32f * s, 38f * s),
                cornerRadius = CornerRadius(16f * s, 16f * s)
            )
        }
        // Shoulders
        drawOval(
            color = shirt,
            topLeft = Offset(10f * s, 46f * s),
            size = Size(44f * s, 34f * s)
        )
        // Neck
        drawRoundRect(
            color = skin,
            topLeft = Offset(28f * s, 38f * s),
            size = Size(8f * s, 11f * s),
            cornerRadius = CornerRadius(3f * s, 3f * s)
        )
        // Head
        drawCircle(color = skin, radius = 12f * s, center = Offset(32f * s, 30f * s))
        // Front hair
        when (friend.hairStyle) {
            2 -> {
                drawCircle(hair, 6f * s, Offset(22f * s, 21f * s))
                drawCircle(hair, 6.5f * s, Offset(29f * s, 16f * s))
                drawCircle(hair, 6.5f * s, Offset(37f * s, 16f * s))
                drawCircle(hair, 6f * s, Offset(43f * s, 21f * s))
                drawCircle(hair, 6f * s, Offset(32f * s, 19f * s))
            }
            else -> {
                drawOval(
                    color = hair,
                    topLeft = Offset(19f * s, 15f * s),
                    size = Size(26f * s, 12f * s)
                )
            }
        }
        // Eyes
        val eyeColor = Color(0xFF2A1A12)
        drawCircle(eyeColor, 1.6f * s, Offset(27.5f * s, 30.5f * s))
        drawCircle(eyeColor, 1.6f * s, Offset(36.5f * s, 30.5f * s))
        // Cheeks
        drawCircle(Color(0x59FF8A8A), 2.3f * s, Offset(24.5f * s, 34f * s))
        drawCircle(Color(0x59FF8A8A), 2.3f * s, Offset(39.5f * s, 34f * s))
        // Smile
        val smile = Path().apply {
            moveTo(28f * s, 35.5f * s)
            quadraticTo(32f * s, 39.2f * s, 36f * s, 35.5f * s)
        }
        drawPath(smile, color = eyeColor, style = Stroke(width = 1.5f * s, cap = StrokeCap.Round))
    }
}

@Composable
fun AmbientFloatingBubbles(enabled: Boolean, modifier: Modifier = Modifier) {
    if (!enabled) return
    val palette = LocalRosChatPalette.current
    val inf = rememberInfiniteTransition(label = "bubbles")
    val drift by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(22000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val d1 = Offset(sin(drift) * w * 0.04f, cos(drift) * h * 0.05f)
        val d2 = Offset(-cos(drift * 0.8f) * w * 0.05f, sin(drift * 0.8f) * h * 0.04f)
        val d3 = Offset(sin(drift * 0.6f) * w * 0.03f, -cos(drift * 0.6f) * h * 0.04f)
        drawCircle(
            brush = Brush.radialGradient(listOf(palette.orb1.copy(alpha = 0.55f), Color.Transparent)),
            radius = w * 0.34f,
            center = Offset(w * 0.16f, h * 0.18f) + d1
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(palette.orb2.copy(alpha = 0.45f), Color.Transparent)),
            radius = w * 0.25f,
            center = Offset(w * 0.86f, h * 0.58f) + d2
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(palette.orb1.copy(alpha = 0.4f), Color.Transparent)),
            radius = w * 0.18f,
            center = Offset(w * 0.6f, h * 0.12f) + d3
        )
    }
}

/**
 * Full-screen cosmic theme transition matching rosChat's dark galaxy & light sun/rainbow sweep.
 */
@Composable
fun CosmicThemeOverlay(
    targetDark: Boolean?,
    motion: String,
    perf: Boolean,
    cosmicEnabled: Boolean,
    onSwapTheme: (Boolean) -> Unit,
    onFinished: () -> Unit
) {
    if (targetDark == null) return
    val progress = remember(targetDark) { Animatable(0f) }
    val stars = remember {
        val rnd = Random(42)
        List(56) { Triple(rnd.nextFloat(), rnd.nextFloat(), 1.2f + rnd.nextFloat() * 2.4f) }
    }
    val sparkles = remember {
        val rnd = Random(77)
        List(12) { Triple(0.08f + rnd.nextFloat() * 0.84f, 0.05f + rnd.nextFloat() * 0.45f, 0.5f + rnd.nextFloat() * 0.7f) }
    }

    LaunchedEffect(targetDark) {
        if (motion == "off" || !cosmicEnabled) {
            onSwapTheme(targetDark)
            onFinished()
            return@LaunchedEffect
        }
        val full = motion == "full" && !perf
        val dur = if (full) 1550 else 580
        var swapped = false
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = dur, easing = CubicBezierEasing(0.68f, 0f, 0.32f, 1f))
        ) {
            if (!swapped && value >= 0.32f) {
                swapped = true
                onSwapTheme(targetDark)
            }
        }
        if (!swapped) onSwapTheme(targetDark)
        onFinished()
    }

    val p = progress.value
    val slideFraction = when {
        p < 0.25f -> {
            val t = p / 0.25f
            (if (targetDark) 1f else -1f) * (1f - t)
        }
        p > 0.75f -> {
            val t = (p - 0.75f) / 0.25f
            (if (targetDark) -1f else 1f) * t
        }
        else -> 0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { translationX = slideFraction * size.width }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (targetDark) {
                // Dark Galaxy scene
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0A0B26), Color(0xFF05051A), Color(0xFF010104))
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x8C7C5CFF), Color.Transparent)),
                    radius = w * 0.72f,
                    center = Offset(w * 0.22f, h * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x6600AAFF), Color.Transparent)),
                    radius = w * 0.65f,
                    center = Offset(w * 0.85f, h * 0.72f)
                )
                // Twinkling stars
                stars.forEachIndexed { idx, (sx, sy, sr) ->
                    val alpha = (0.35f + 0.65f * sin(p * PI * 4f + idx).toFloat().let { (it + 1f) / 2f })
                    drawCircle(
                        color = Color.White.copy(alpha = alpha),
                        radius = sr.dp.toPx(),
                        center = Offset(sx * w - p * w * 0.08f, sy * h)
                    )
                }
                // Rising Moon
                val mp = p.coerceIn(0f, 1f)
                val moonCenter = Offset(
                    x = -w * 0.1f + mp * w * 0.82f,
                    y = h * 0.85f - sin(mp * PI * 0.62).toFloat() * h * 0.68f
                )
                val moonR = w.coerceAtMost(h) * 0.10f
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x66FFF5C8), Color.Transparent)),
                    radius = moonR * 2.2f,
                    center = moonCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFFFDF0), Color(0xFFECE6C8), Color(0xFFB4AD90)),
                        center = moonCenter - Offset(moonR * 0.3f, moonR * 0.3f),
                        radius = moonR * 1.4f
                    ),
                    radius = moonR,
                    center = moonCenter
                )
                // Shooting star
                if (p in 0.25f..0.75f) {
                    val sp = (p - 0.25f) / 0.5f
                    val st = Offset(w * (-0.1f + sp * 1.3f), h * (0.14f + sp * 0.34f))
                    drawLine(
                        brush = Brush.linearGradient(listOf(Color.Transparent, Color.White), st - Offset(140f, 40f), st),
                        start = st - Offset(140f, 40f),
                        end = st,
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            } else {
                // Light Sky + Sun + Rainbow scene
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF4FA8FF), Color(0xFF8FD0FF), Color(0xFFD7EFFF), Color(0xFFFFE9BF))
                    )
                )
                // Rainbow arcs
                val rbCenter = Offset(w * 0.5f, h * 0.92f)
                val rbColors = listOf(
                    Color(0xB8FF4646), Color(0xB8FFA028), Color(0xB8FFE646),
                    Color(0xB850DC6E), Color(0xB846AAFF), Color(0xB86E5AF0), Color(0xA8B45AF0)
                )
                val rbAlpha = ((p - 0.12f) * 2.5f).coerceIn(0f, 0.92f)
                rbColors.forEachIndexed { i, col ->
                    val r = w * (0.78f - i * 0.032f)
                    drawCircle(
                        color = col.copy(alpha = col.alpha * rbAlpha),
                        radius = r,
                        center = rbCenter,
                        style = Stroke(width = (w * 0.032f))
                    )
                }
                // Rising Sun + Rotating Rays
                val sunCenter = Offset(w * 0.78f, h * (0.85f - p.coerceAtMost(0.6f) * 1.12f))
                val sunR = w.coerceAtMost(h) * 0.11f
                rotate(degrees = p * 90f, pivot = sunCenter) {
                    for (i in 0 until 12) {
                        rotate(degrees = i * 30f, pivot = sunCenter) {
                            drawLine(
                                brush = Brush.linearGradient(
                                    listOf(Color(0x99FFF096), Color.Transparent),
                                    start = sunCenter,
                                    end = sunCenter - Offset(0f, sunR * 2.8f)
                                ),
                                start = sunCenter,
                                end = sunCenter - Offset(0f, sunR * 2.8f),
                                strokeWidth = 10.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0x99FFD65A), Color.Transparent)),
                    radius = sunR * 2.3f,
                    center = sunCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color.White, Color(0xFFFFF6B8), Color(0xFFFFD34A), Color(0xFFFFA927))),
                    radius = sunR,
                    center = sunCenter
                )
                // Sparkles
                sparkles.forEachIndexed { i, (sx, sy, sz) ->
                    val spAlpha = (0.3f + 0.7f * sin(p * PI * 5f + i).toFloat().let { (it + 1f) / 2f })
                    drawCircle(
                        color = Color(0xFFFFF3A0).copy(alpha = spAlpha),
                        radius = (6f * sz).dp.toPx(),
                        center = Offset(sx * w, sy * h)
                    )
                }
            }
        }
    }
}
