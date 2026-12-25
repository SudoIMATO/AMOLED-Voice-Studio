package com.example.ui.components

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
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal val IgSunsetYellow = Color(0xFFFEDA75)
internal val IgSunsetOrange = Color(0xFFFA7E1E)
internal val IgSunsetPink = Color(0xFFD62976)
internal val IgSunsetPurple = Color(0xFF962FBF)
internal val IgSunsetIndigo = Color(0xFF4F5BD5)
internal val IgAccentBlue = Color(0xFF0095F6)

internal val IgGradientStops = listOf(
    IgSunsetYellow,
    IgSunsetOrange,
    IgSunsetPink,
    IgSunsetPurple,
    IgSunsetIndigo,
    IgSunsetYellow,
)

private data class StarSeed(
    val x: Float,
    val y: Float,
    val radius: Float,
    val phase: Float,
    val color: Color,
)

/**
 * Full-screen kinetic cosmic AMOLED canvas with drifting Instagram aurora nebulas,
 * twinkling starfield, counter-rotating elliptical orbital rings, and glowing satellite comets.
 */
@Composable
internal fun CreatorCosmicBackdrop(
    orbitCenterYFraction: Float,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "creator_cosmic")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aurora_drift",
    )
    val cometAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "comet_orbit",
    )
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "aura_pulse",
    )

    val stars = remember {
        val colors = listOf(Color.White, IgSunsetYellow, IgSunsetPink, IgAccentBlue)
        List(44) { i ->
            val h1 = ((i * 73 + 19) % 100) / 100f
            val h2 = ((i * 41 + 37) % 100) / 100f
            val r = 0.8f + ((i * 17) % 10) * 0.14f
            StarSeed(
                x = h1,
                y = h2,
                radius = r,
                phase = i * 0.65f,
                color = colors[i % colors.size],
            )
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * orbitCenterYFraction)

        // Pure AMOLED base
        drawRect(Color.Black)

        // 4 softly drifting radial aurora nebulas
        val orbs = listOf(
            Triple(Offset(w * (0.28f + 0.12f * cos(drift)), h * (0.28f + 0.08f * sin(drift))), IgSunsetPink.copy(alpha = 0.24f), w * 0.72f),
            Triple(Offset(w * (0.76f + 0.10f * sin(drift)), h * (0.34f + 0.10f * cos(drift))), IgSunsetPurple.copy(alpha = 0.24f), w * 0.76f),
            Triple(Offset(w * (0.34f + 0.11f * sin(drift + 1.4f)), h * (0.64f + 0.08f * cos(drift))), IgAccentBlue.copy(alpha = 0.16f), w * 0.68f),
            Triple(Offset(w * (0.72f + 0.09f * cos(drift + 2.1f)), h * (0.74f + 0.06f * sin(drift))), IgSunsetOrange.copy(alpha = 0.15f), w * 0.60f),
        )
        orbs.forEach { (pos, color, radius) ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(color, Color.Transparent),
                    center = pos,
                    radius = radius,
                ),
                radius = radius,
                center = pos,
            )
        }

        // Twinkling cosmic starfield
        stars.forEach { star ->
            val twinkle = 0.22f + 0.65f * ((sin(drift * 2f + star.phase) + 1f) / 2f)
            drawCircle(
                color = star.color.copy(alpha = twinkle),
                radius = star.radius.dp.toPx(),
                center = Offset(star.x * w, star.y * h),
            )
        }

        // Expanding subtle sonic aura rings around the creator avatar
        for (ringIdx in 0..2) {
            val p = (pulse + ringIdx / 3f) % 1f
            val ringRadius = 74.dp.toPx() + p * 116.dp.toPx()
            drawCircle(
                color = IgSunsetPink.copy(alpha = (1f - p) * 0.22f),
                radius = ringRadius,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }

        // Counter-rotating dashed elliptical orbit 1 + glowing comet
        val rx1 = w * 0.36f
        val ry1 = 96.dp.toPx()
        rotate(degrees = -18f, pivot = center) {
            drawOval(
                color = Color.White.copy(alpha = 0.11f),
                topLeft = Offset(center.x - rx1, center.y - ry1),
                size = Size(rx1 * 2f, ry1 * 2f),
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 10f)),
                ),
            )
            // Comet trail
            for (tail in 0..10) {
                val a = cometAngle - tail * 0.08f
                val px = center.x + rx1 * cos(a)
                val py = center.y + ry1 * sin(a)
                val alpha = (1f - tail / 11f) * 0.72f
                val r = (3.8f - tail * 0.26f).coerceAtLeast(1f).dp.toPx()
                drawCircle(
                    color = if (tail < 3) IgSunsetYellow.copy(alpha = alpha) else IgSunsetOrange.copy(alpha = alpha),
                    radius = r,
                    center = Offset(px, py),
                )
            }
        }

        // Counter-rotating elliptical orbit 2 + blue/pink comet
        val rx2 = w * 0.42f
        val ry2 = 66.dp.toPx()
        rotate(degrees = 22f, pivot = center) {
            drawOval(
                color = IgSunsetIndigo.copy(alpha = 0.18f),
                topLeft = Offset(center.x - rx2, center.y - ry2),
                size = Size(rx2 * 2f, ry2 * 2f),
                style = Stroke(width = 0.9.dp.toPx()),
            )
            for (tail in 0..10) {
                val a = -cometAngle * 1.15f + 2.2f + tail * 0.08f
                val px = center.x + rx2 * cos(a)
                val py = center.y + ry2 * sin(a)
                val alpha = (1f - tail / 11f) * 0.75f
                val r = (3.4f - tail * 0.23f).coerceAtLeast(0.9f).dp.toPx()
                drawCircle(
                    color = if (tail < 3) Color.White.copy(alpha = alpha) else IgAccentBlue.copy(alpha = alpha),
                    radius = r,
                    center = Offset(px, py),
                )
            }
        }
    }
}

/**
 * Rotating Instagram gradient avatar medallion that displays the live cached profile photo
 * from @imato_san or falls back to a bespoke animated IMATO play-crest monogram.
 */
@Composable
internal fun CreatorAvatarMedallion(
    localAvatarPath: String?,
    displayName: String,
    ringSize: Dp = 136.dp,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "creator_ring")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ring_rotation",
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ring_glow",
    )

    val avatarFile = remember(localAvatarPath) {
        localAvatarPath?.let { File(it) }?.takeIf { it.exists() && it.length() > 512L }
    }

    Box(
        modifier = modifier.size(ringSize + 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Outer rotating conic gradient halo + crisp ring
        Canvas(modifier = Modifier.size(ringSize + 18.dp)) {
            val haloRadius = (ringSize.toPx() / 2f) + 9.dp.toPx()
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        IgSunsetPink.copy(alpha = 0.42f * glowPulse),
                        IgSunsetPurple.copy(alpha = 0.18f * glowPulse),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = haloRadius,
                ),
                radius = haloRadius,
                center = center,
            )
            rotate(degrees = ringRotation, pivot = center) {
                drawCircle(
                    brush = Brush.sweepGradient(IgGradientStops, center = center),
                    radius = (ringSize.toPx() / 2f) - 2.dp.toPx(),
                    center = center,
                    style = Stroke(width = 4.5.dp.toPx()),
                )
            }
        }

        // Inner dark bezel + live Instagram photo or custom animated crest
        Box(
            modifier = Modifier
                .size(ringSize - 16.dp)
                .clip(CircleShape)
                .background(Color(0xFF0E0E12))
                .border(3.dp, Color.Black, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (avatarFile != null) {
                AsyncImage(
                    model = avatarFile,
                    contentDescription = displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Sleek bespoke IMATO play-squircle crest fallback
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF1A1426), Color(0xFF0A0A10), Color(0xFF181124)),
                        ),
                    )
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val triSize = size.minDimension * 0.24f
                    val path = Path().apply {
                        moveTo(cx - triSize * 0.65f, cy - triSize)
                        lineTo(cx + triSize * 1.05f, cy)
                        lineTo(cx - triSize * 0.65f, cy + triSize)
                        close()
                    }
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            colors = listOf(IgSunsetYellow, IgSunsetPink, IgAccentBlue),
                        ),
                        style = Stroke(
                            width = 6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round,
                        ),
                    )
                    drawPath(path = path, color = Color.White.copy(alpha = 0.92f))
                }
            }
        }
    }
}

/**
 * Animated mini equalizer ribbon displayed inside the creator card border.
 */
@Composable
internal fun CreatorWaveRibbon(modifier: Modifier = Modifier) {
    val infinite = rememberInfiniteTransition(label = "creator_wave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )
    Canvas(modifier = modifier) {
        val count = 24
        val bw = 3.dp.toPx()
        val gap = (size.width - count * bw) / (count - 1).coerceAtLeast(1)
        val cy = size.height / 2f
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val amp = 0.25f + 0.72f * ((sin(phase * 1.5f + i * 0.55f) + 1f) / 2f)
            val h = (3.dp.toPx() + (size.height - 3.dp.toPx()) * amp).coerceAtMost(size.height)
            val barColor = when {
                t < 0.35f -> IgSunsetYellow.copy(alpha = 0.85f)
                t < 0.70f -> IgSunsetPink.copy(alpha = 0.90f)
                else -> IgAccentBlue.copy(alpha = 0.85f)
            }
            drawRoundRect(
                color = barColor,
                topLeft = Offset(i * (bw + gap), cy - h / 2f),
                size = Size(bw, h),
                cornerRadius = CornerRadius(bw / 2f, bw / 2f),
            )
        }
    }
}
