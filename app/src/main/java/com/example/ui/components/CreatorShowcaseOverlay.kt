package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CreatorProfileInfo
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private const val IG_USERNAME = "imato_san"

/**
 * Full-screen kinetic developer showcase opened from the Camera button,
 * showcasing @imato_san with live-synced Instagram profile photo, cosmic orbits,
 * gradient shimmer handle, celebratory particle burst, and direct Follow link.
 */
@Composable
fun CreatorShowcaseOverlay(
    profile: CreatorProfileInfo,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    BackHandler(onBack = onDismiss)

    // Staggered entrance choreography
    val badgeAlpha = remember { Animatable(0f) }
    val avatarScale = remember { Animatable(0.45f) }
    val avatarAlpha = remember { Animatable(0f) }
    val textProgress = remember { Animatable(0f) }
    val cardProgress = remember { Animatable(0f) }
    val ctaProgress = remember { Animatable(0f) }

    var burstTrigger by remember { mutableIntStateOf(0) }
    var isOpening by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch { badgeAlpha.animateTo(1f, tween(400)) }
        launch {
            avatarAlpha.animateTo(1f, tween(460))
        }
        launch {
            avatarScale.animateTo(
                1f,
                spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessLow),
            )
        }
        delay(220)
        launch { textProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
        delay(180)
        launch { cardProgress.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
        delay(180)
        launch { ctaProgress.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
    }

    val shimmerTransition = rememberInfiniteTransition(label = "creator_shimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -220f,
        targetValue = 760f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "shimmer_x",
    )
    val ctaGlow by shimmerTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_650, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "cta_glow",
    )

    val burstProgress = remember { Animatable(0f) }
    LaunchedEffect(burstTrigger) {
        if (burstTrigger > 0) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(1f, tween(durationMillis = 900, easing = FastOutSlowInEasing))
            delay(250)
            isOpening = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("creator_showcase_overlay"),
    ) {
        // Deep animated cosmic aurora backdrop + orbital rings + comets
        CreatorCosmicBackdrop(orbitCenterYFraction = 0.31f)

        // Celebratory particle burst overlay when Follow is tapped
        if (burstTrigger > 0 && burstProgress.value < 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = burstProgress.value
                val origin = Offset(size.width * 0.5f, size.height * 0.77f)
                val colors = listOf(IgSunsetYellow, IgSunsetOrange, IgSunsetPink, IgSunsetPurple, IgAccentBlue, Color.White)
                for (i in 0 until 20) {
                    val angle = (i.toFloat() / 20f) * (2.0 * PI).toFloat()
                    val dist = (28.dp.toPx() + 190.dp.toPx() * p) * (0.65f + (i % 4) * 0.14f)
                    val x = origin.x + cos(angle) * dist
                    val y = origin.y + sin(angle) * dist - (45.dp.toPx() * p)
                    val r = (5.5f * (1f - p * 0.72f)).dp.toPx()
                    drawCircle(
                        color = colors[i % colors.size].copy(alpha = (1f - p).coerceIn(0f, 1f)),
                        radius = r,
                        center = Offset(x, y),
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Close button aligned cleanly at top-right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = badgeAlpha.value },
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LiquidGlassIconButton(
                    onClick = onDismiss,
                    contentDescription = stringResource(R.string.cd_close_creator),
                    visualSize = 42.dp,
                    modifier = Modifier.testTag("creator_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.75f))

            // Hero rotating Instagram avatar medallion
            CreatorAvatarMedallion(
                localAvatarPath = profile.localAvatarPath,
                displayName = profile.displayName,
                ringSize = 142.dp,
                modifier = Modifier.graphicsLayer {
                    alpha = avatarAlpha.value
                    scaleX = avatarScale.value
                    scaleY = avatarScale.value
                },
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Kinetic shimmer @imato_san handle & display name
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = textProgress.value
                    translationY = (1f - textProgress.value) * 26.dp.toPx()
                },
            ) {
                Text(
                    text = "@$IG_USERNAME",
                    style = TextStyle(
                        brush = Brush.linearGradient(
                            colors = listOf(IgSunsetYellow, IgSunsetOrange, IgSunsetPink, IgAccentBlue, Color.White),
                            start = Offset(shimmerOffset - 180f, 0f),
                            end = Offset(shimmerOffset + 220f, 120f),
                        ),
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp,
                    ),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = profile.displayName.ifBlank { "IMATO" },
                    color = TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.4.sp,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.creator_subtitle),
                    color = TextMuted,
                    fontSize = 12.5.sp,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Frosted AMOLED glass showcase card with animated wave ribbon
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = cardProgress.value
                        translationY = (1f - cardProgress.value) * 32.dp.toPx()
                    }
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.09f),
                                Color(0xFF0E0E14).copy(alpha = 0.86f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                IgSunsetPink.copy(alpha = 0.45f),
                                Color.White.copy(alpha = 0.14f),
                                IgAccentBlue.copy(alpha = 0.35f),
                            ),
                        ),
                        shape = RoundedCornerShape(24.dp),
                    )
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CreatorWaveRibbon(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                )
                Text(
                    text = profile.bio.ifBlank { stringResource(R.string.creator_default_bio) },
                    color = Color.White.copy(alpha = 0.88f),
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Irresistible animated Follow @imato_san CTA button
            val ctaInteraction = remember { MutableInteractionSource() }
            val ctaPressed by ctaInteraction.collectIsPressedAsState()
            val ctaScale by animateFloatAsState(
                targetValue = if (ctaPressed) 0.94f else 1f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessHigh),
                label = "follow_cta_scale",
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = ctaProgress.value
                        translationY = (1f - ctaProgress.value) * 34.dp.toPx()
                        scaleX = ctaScale
                        scaleY = ctaScale
                    }
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(IgSunsetOrange, IgSunsetPink, IgSunsetPurple, IgSunsetIndigo),
                            start = Offset(0f, 0f),
                            end = Offset(700f, 220f),
                        ),
                    )
                    .border(
                        width = 1.5.dp,
                        color = Color.White.copy(alpha = 0.35f * ctaGlow),
                        shape = RoundedCornerShape(28.dp),
                    )
                    .testTag("creator_follow_button")
                    .clickable(
                        interactionSource = ctaInteraction,
                        indication = null,
                        role = Role.Button,
                    ) {
                        isOpening = true
                        burstTrigger++
                        openInstagramProfile(context)
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(
                            if (isOpening) R.string.creator_opening_ig else R.string.creator_follow_cta,
                        ),
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.2.sp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Secondary subtle back control with 48.dp touch target
            Box(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .testTag("creator_back_button")
                    .clickable(role = Role.Button, onClick = onDismiss)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.creator_back_studio),
                    color = TextMuted,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

private fun openInstagramProfile(context: Context) {
    val appUri = Uri.parse("http://instagram.com/_u/$IG_USERNAME")
    val appIntent = Intent(Intent.ACTION_VIEW, appUri).apply {
        setPackage("com.instagram.android")
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(appIntent)
    } catch (_: ActivityNotFoundException) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://www.instagram.com/$IG_USERNAME/"),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(webIntent) }
    }
}
