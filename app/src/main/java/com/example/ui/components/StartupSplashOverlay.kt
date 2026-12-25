package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/**
 * Sleek AMOLED startup animation featuring the rounded squircle play logo,
 * expanding ripple ring, breathing waveform bars, app title, and "made by IMATO".
 */
@Composable
fun StartupSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringProgress = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(18f) }
    val brandAlpha = remember { Animatable(0f) }
    val brandOffsetY = remember { Animatable(12f) }
    val waveAlpha = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_wave_pulse")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "splash_wave_phase",
    )

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
            )
        }
        launch {
            delay(140L)
            ringProgress.animateTo(1f, tween(900, easing = FastOutSlowInEasing))
        }
        launch {
            delay(260L)
            waveAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            delay(360L)
            launch { titleAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
            launch { titleOffsetY.animateTo(0f, tween(460, easing = FastOutSlowInEasing)) }
        }
        launch {
            delay(560L)
            launch { brandAlpha.animateTo(1f, tween(440, easing = FastOutSlowInEasing)) }
            launch { brandOffsetY.animateTo(0f, tween(440, easing = FastOutSlowInEasing)) }
        }
        delay(2_100L)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("startup_splash_overlay")
            .background(AmoledBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Animated squircle play icon with expanding luminous ripple ring
            Box(
                modifier = Modifier.size(160.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val p = ringProgress.value
                    if (p > 0.01f && p < 1f) {
                        val radius = size.minDimension * (0.28f + 0.24f * p)
                        val alpha = (1f - p) * 0.35f
                        drawCircle(
                            color = Color.White.copy(alpha = alpha),
                            radius = radius,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                }

                Canvas(
                    modifier = Modifier
                        .size(96.dp)
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            alpha = logoAlpha.value
                        },
                ) {
                    val w = size.width
                    val h = size.height
                    val corner = w * 0.27f
                    val strokePx = 2.dp.toPx()

                    drawRoundRect(
                        color = StudioSurfaceElevated,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(w - strokePx, h - strokePx),
                        cornerRadius = CornerRadius(corner, corner),
                    )
                    drawRoundRect(
                        color = StudioBorder,
                        topLeft = Offset(strokePx / 2f, strokePx / 2f),
                        size = Size(w - strokePx, h - strokePx),
                        cornerRadius = CornerRadius(corner, corner),
                        style = Stroke(width = strokePx),
                    )

                    val playPath = Path().apply {
                        moveTo(w * 0.38f, h * 0.28f)
                        lineTo(w * 0.72f, h * 0.50f)
                        lineTo(w * 0.38f, h * 0.72f)
                        close()
                    }
                    drawPath(path = playPath, color = Color.White)
                    drawPath(
                        path = playPath,
                        color = Color.White,
                        style = Stroke(
                            width = 6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Breathing miniature waveform bars
            Canvas(
                modifier = Modifier
                    .width(96.dp)
                    .height(22.dp)
                    .graphicsLayer { alpha = waveAlpha.value },
            ) {
                val barCount = 11
                val barW = 3.dp.toPx()
                val gap = (size.width - barCount * barW) / (barCount - 1)
                val centerY = size.height / 2f
                val envelope = listOf(0.28f, 0.48f, 0.70f, 0.90f, 0.65f, 1.0f, 0.72f, 0.92f, 0.62f, 0.44f, 0.26f)
                for (i in 0 until barCount) {
                    val pulse = 0.55f + 0.45f * ((sin(wavePhase + i * 0.58f) + 1f) / 2f)
                    val h = (4.dp.toPx() + (size.height - 4.dp.toPx()) * envelope[i] * pulse)
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.45f + 0.55f * pulse),
                        topLeft = Offset(i * (barW + gap), centerY - h / 2f),
                        size = Size(barW, h),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // App title
            Text(
                text = stringResource(R.string.app_name),
                color = TextPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.2).sp,
                modifier = Modifier.graphicsLayer {
                    alpha = titleAlpha.value
                    translationY = titleOffsetY.value
                },
            )
        }

        // Bottom signature credit: "made by IMATO"
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp)
                .graphicsLayer {
                    alpha = brandAlpha.value
                    translationY = brandOffsetY.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.made_by_imato),
                color = TextMuted,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.4.sp,
            )
        }
    }
}
