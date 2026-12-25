package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.formatTimerMs
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BubblePersonA
import com.example.ui.theme.BubblePersonB
import com.example.ui.theme.InstagramBarBorder
import com.example.ui.theme.InstagramBlue
import com.example.ui.theme.ReactionPillBg
import com.example.ui.theme.SpeedBadgeBg
import com.example.ui.theme.SpeedBadgeTextStyle
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TabularTimerStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.WaveformPlayed
import com.example.ui.theme.WaveformUnplayed
import kotlinx.coroutines.delay

@Composable
internal fun DemoVoicePillStep() {
    val transition = rememberInfiniteTransition(label = "demo_pill")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "demo_pill_progress",
    )
    val speedStage = when {
        progress < 0.34f -> 0
        progress < 0.68f -> 1
        else -> 2
    }
    val speedLabel = when (speedStage) {
        0 -> "1x"
        1 -> "1.5x"
        else -> "2x"
    }
    val remainingMs = ((1f - progress) * 20_000f).toLong()
    val bars = remember {
        listOf(
            0.28f, 0.56f, 0.82f, 0.48f, 0.72f, 0.96f, 0.64f, 0.36f, 0.24f, 0.60f,
            0.90f, 0.70f, 0.44f, 0.80f, 0.94f, 0.62f, 0.34f, 0.68f, 0.42f, 0.26f,
        )
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF101014), Color(0xFF050507)),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val barW = size.width * 0.24f
                        val barH = size.height * 0.74f
                        val top = (size.height - barH) / 2f
                        drawRoundRect(
                            Color.White,
                            Offset(size.width * 0.16f, top),
                            Size(barW, barH),
                            CornerRadius(barW / 2f, barW / 2f),
                        )
                        drawRoundRect(
                            Color.White,
                            Offset(size.width * 0.60f, top),
                            Size(barW, barH),
                            CornerRadius(barW / 2f, barW / 2f),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp),
                ) {
                    val barW = 3.dp.toPx()
                    val gap = (size.width - bars.size * barW) / (bars.size - 1)
                    val cy = size.height / 2f
                    val drawBars: (Color) -> Unit = { c ->
                        bars.forEachIndexed { idx, amp ->
                            val h = 4.dp.toPx() + (size.height - 4.dp.toPx()) * amp
                            drawRoundRect(
                                c,
                                Offset(idx * (barW + gap), cy - h / 2f),
                                Size(barW, h),
                                CornerRadius(barW / 2f, barW / 2f),
                            )
                        }
                    }
                    drawBars(WaveformUnplayed)
                    val playheadX = size.width * progress
                    clipRect(right = playheadX) {
                        drawBars(WaveformPlayed)
                    }
                    drawRoundRect(
                        color = InstagramBlue,
                        topLeft = Offset((playheadX - 1.dp.toPx()).coerceAtLeast(0f), 1.dp.toPx()),
                        size = Size(2.dp.toPx(), size.height - 2.dp.toPx()),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier.width(42.dp),
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(text = formatTimerMs(remainingMs), style = TabularTimerStyle)
                    Box(
                        modifier = Modifier
                            .height(17.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (speedStage > 0) InstagramBlue.copy(alpha = 0.25f) else SpeedBadgeBg)
                            .border(
                                1.dp,
                                if (speedStage > 0) InstagramBlue.copy(alpha = 0.65f) else Color.Transparent,
                                RoundedCornerShape(9.dp),
                            )
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = speedLabel,
                            style = SpeedBadgeTextStyle.copy(
                                color = if (speedStage > 0) Color.White else TextMuted,
                            ),
                        )
                    }
                }
            }
        }

        // Subtle live feature indicators
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TutorialFeatureTag(label = "Play", isActive = true)
            TutorialFeatureTag(label = "Scrub", isActive = progress in 0.2f..0.75f)
            TutorialFeatureTag(label = "Speed $speedLabel", isActive = speedStage > 0)
        }
    }
}

@Composable
internal fun DemoDmReactionsStep() {
    val emojis = remember { listOf("❤️", "😂", "😮", "🔥", "👏", "✨") }
    val transition = rememberInfiniteTransition(label = "demo_dm")
    val tick by transition.animateFloat(
        initialValue = 0f,
        targetValue = emojis.size.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "demo_reaction_tick",
    )
    val emojiIdx = tick.toInt().coerceIn(0, emojis.lastIndex)
    val emoji = emojis[emojiIdx]
    val frac = (tick - tick.toInt()).coerceIn(0f, 1f)
    val popScale = 1f + 0.16f * (1f - (frac * 2.5f).coerceAtMost(1f))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Aesthetic rounded gallery photo preview (no technical ratio text)
        Box(
            modifier = Modifier
                .width(86.dp)
                .height(116.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(18.dp)),
        ) {
            DemoScenicPhotoCanvas(modifier = Modifier.fillMaxSize())
        }

        // Chat bubbles + animated emoji reaction picker bar
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Compact floating reaction bar hinting at full emoji picker
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1A1A1F))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                emojis.forEachIndexed { i, item ->
                    val isSelected = i == emojiIdx
                    Text(
                        text = item,
                        fontSize = 12.5.sp,
                        modifier = Modifier
                            .graphicsLayer {
                                val s = if (isSelected) 1.25f else 0.90f
                                scaleX = s
                                scaleY = s
                                alpha = if (isSelected) 1f else 0.55f
                            }
                            .padding(horizontal = 1.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                }
            }

            // Person 1 bubble with tucked reaction pill
            Column(horizontalAlignment = Alignment.Start) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp))
                        .background(BubblePersonA)
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "rough cut?",
                        color = TextPrimary,
                        fontSize = 12.5.sp,
                    )
                }
                Box(
                    modifier = Modifier
                        .offset(x = 12.dp, y = (-6).dp)
                        .graphicsLayer {
                            scaleX = popScale
                            scaleY = popScale
                        }
                        .height(23.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(ReactionPillBg)
                        .border(1.5.dp, Color(0xFF0A0A0D), RoundedCornerShape(12.dp))
                        .padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = emoji, fontSize = 12.sp)
                }
            }

            // Person 2 reply with Seen receipt
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.End,
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp))
                        .background(BubblePersonB)
                        .padding(horizontal = 13.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "love this vibe",
                        color = TextPrimary,
                        fontSize = 12.5.sp,
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = stringResource(R.string.label_seen),
                    color = TextMuted,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun DemoScenicPhotoCanvas(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Rich twilight sky gradient
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to Color(0xFF151936),
                    0.42f to Color(0xFF3E2D5F),
                    0.72f to Color(0xFFC96A6B),
                    1.0f to Color(0xFF1D1429),
                ),
            ),
        )

        // Soft glowing sunset/moon orb
        val orbCenter = Offset(w * 0.62f, h * 0.44f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFD6A5).copy(alpha = 0.85f),
                    Color(0xFFFF9F7F).copy(alpha = 0.25f),
                    Color.Transparent,
                ),
                center = orbCenter,
                radius = w * 0.42f,
            ),
            radius = w * 0.42f,
            center = orbCenter,
        )
        drawCircle(
            color = Color(0xFFFFEAD2),
            radius = w * 0.13f,
            center = orbCenter,
        )

        // Distant mountain ridge
        val backMountain = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.26f, h * 0.56f)
            lineTo(w * 0.52f, h * 0.68f)
            lineTo(w * 0.78f, h * 0.54f)
            lineTo(w, h * 0.64f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(backMountain, color = Color(0xFF281D3D).copy(alpha = 0.88f))

        // Foreground silhouette ridge
        val frontMountain = Path().apply {
            moveTo(0f, h * 0.82f)
            lineTo(w * 0.34f, h * 0.69f)
            lineTo(w * 0.66f, h * 0.80f)
            lineTo(w, h * 0.67f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(frontMountain, color = Color(0xFF100C18))

        // Tiny subtle stars
        val stars = listOf(
            Offset(w * 0.20f, h * 0.18f),
            Offset(w * 0.38f, h * 0.12f),
            Offset(w * 0.76f, h * 0.20f),
            Offset(w * 0.28f, h * 0.28f),
            Offset(w * 0.84f, h * 0.11f),
        )
        stars.forEachIndexed { idx, offset ->
            drawCircle(
                color = Color.White.copy(alpha = if (idx % 2 == 0) 0.7f else 0.42f),
                radius = if (idx % 2 == 0) 1.3.dp.toPx() else 0.9.dp.toPx(),
                center = offset,
            )
        }
    }
}

@Composable
internal fun DemoDockModesStep() {
    var activeIdx by remember { mutableIntStateOf(1) }
    var userInteracted by remember { mutableStateOf(false) }

    LaunchedEffect(userInteracted) {
        if (!userInteracted) {
            while (true) {
                delay(1_450)
                activeIdx = (activeIdx + 1) % 6
            }
        }
    }

    val caption = when (activeIdx) {
        0 -> "Camera → Meet @imato_san"
        1 -> "Message… → Pick Person 1 or 2"
        2 -> "Mic → Voice Note (Person 1 or 2)"
        3 -> "Gallery → Photo (Person 1 or 2)"
        4 -> "Sticker → Edit Chat Look"
        else -> "+ → Customize Style"
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Animated action label chip
        AnimatedContent(
            targetState = caption,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.95f, animationSpec = tween(180))) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.95f, animationSpec = tween(140)))
            },
            label = "dock_caption",
        ) { text ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            ) {
                Text(
                    text = text,
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }

        // Context preview matching active button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = when (activeIdx) {
                    1, 2 -> "speaker"
                    3 -> "photo"
                    4 -> "chat"
                    5 -> "style"
                    else -> "clean"
                },
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                label = "dock_preview_strip",
            ) { mode ->
                when (mode) {
                    "speaker" -> Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.send_as_label),
                            color = TextMuted,
                            fontSize = 11.sp,
                        )
                        listOf("Person 1" to BubblePersonA, "Person 2" to BubblePersonB).forEach { (label, bg) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 11.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = label,
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    "photo" -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp, 30.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(6.dp)),
                        ) {
                            DemoScenicPhotoCanvas(modifier = Modifier.fillMaxSize())
                        }
                        listOf("Person 1" to BubblePersonA, "Person 2" to BubblePersonB).forEach { (label, bg) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = label,
                                    color = TextPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    "chat" -> TutorialFeatureTag(label = "Names • Avatars • Bubbles", isActive = true)
                    "style" -> TutorialFeatureTag(label = "Width • Colors • Clean Mode", isActive = true)
                    else -> TutorialFeatureTag(label = "Creator Instagram Showcase", isActive = true)
                }
            }
        }

        // Exact pixel-matched miniature Instagram-style bottom bar (interactive on tap)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(25.dp))
                .background(AmoledBlack)
                .border(1.dp, InstagramBarBorder, RoundedCornerShape(25.dp))
                .padding(start = 6.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Camera circle (0)
            val camActive = activeIdx == 0
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .graphicsLayer {
                        val s = if (camActive) 1.08f else 0.96f
                        scaleX = s
                        scaleY = s
                    }
                    .clip(CircleShape)
                    .background(InstagramBlue)
                    .border(
                        width = if (camActive) 2.dp else 0.dp,
                        color = if (camActive) Color.White else Color.Transparent,
                        shape = CircleShape,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) {
                        userInteracted = true
                        activeIdx = 0
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Message… (1)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) {
                        userInteracted = true
                        activeIdx = 1
                    },
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = stringResource(R.string.hint_ig_message),
                    color = if (activeIdx == 1) TextPrimary else TextMuted,
                    fontSize = 13.5.sp,
                    fontWeight = if (activeIdx == 1) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
            }

            // Right custom icons: Mic (2), Gallery (3), Sticker (4), Plus (5)
            Row(verticalAlignment = Alignment.CenterVertically) {
                val iconDrawers: List<Pair<Int, androidx.compose.ui.graphics.drawscope.DrawScope.(Color) -> Unit>> = listOf(
                    2 to { c -> drawIgMicIcon(c) },
                    3 to { c -> drawIgGalleryIcon(c) },
                    4 to { c -> drawIgStickerIcon(c) },
                    5 to { c -> drawIgPlusCircleIcon(c) },
                )
                iconDrawers.forEach { (idx, drawer) ->
                    val isActive = activeIdx == idx
                    Box(
                        modifier = Modifier
                            .size(34.dp, 40.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) {
                                userInteracted = true
                                activeIdx = idx
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    val s = if (isActive) 1.22f else 0.94f
                                    scaleX = s
                                    scaleY = s
                                },
                        ) {
                            drawer(if (isActive) InstagramBlue else Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DemoCleanRecordStep() {
    val transition = rememberInfiniteTransition(label = "demo_clean")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "demo_clean_phase",
    )
    val exitAlpha = when {
        phase < 0.28f -> 1f
        phase < 0.46f -> 1f - (phase - 0.28f) / 0.18f
        phase < 0.72f -> 0f
        phase < 0.86f -> (phase - 0.72f) / 0.14f
        else -> 1f
    }
    val rippleProgress = if (phase in 0.60f..0.82f) {
        FastOutSlowInEasing.transform((phase - 0.60f) / 0.22f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(20.dp))
            .background(AmoledBlack)
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(20.dp)),
    ) {
        // Subtle header silhouette fading out in clean mode
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .graphicsLayer { alpha = exitAlpha * 0.45f },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
            )
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.2f)),
            )
        }

        // Centered minimal voice note pill
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.76f)
                .height(46.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF070709))
                .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp),
            ) {
                val count = 16
                val bw = 2.6.dp.toPx()
                val gap = (size.width - count * bw) / (count - 1)
                val cy = size.height / 2f
                val amps = listOf(0.28f, 0.65f, 0.90f, 0.50f, 0.42f, 0.80f, 1f, 0.62f, 0.36f, 0.74f, 0.92f, 0.54f, 0.34f, 0.62f, 0.44f, 0.26f)
                for (i in 0 until count) {
                    val h = 3.dp.toPx() + (size.height - 3.dp.toPx()) * amps[i]
                    drawRoundRect(
                        color = if (i < 9) Color.White else Color.White.copy(alpha = 0.34f),
                        topLeft = Offset(i * (bw + gap), cy - h / 2f),
                        size = Size(bw, h),
                        cornerRadius = CornerRadius(bw / 2f, bw / 2f),
                    )
                }
            }
        }

        // Animated tap ripple + fingertip dot
        if (rippleProgress > 0f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * 0.76f, size.height * 0.26f)
                drawCircle(
                    color = Color.White.copy(alpha = (1f - rippleProgress) * 0.55f),
                    radius = 8.dp.toPx() + 28.dp.toPx() * rippleProgress,
                    center = center,
                    style = Stroke(width = 1.8.dp.toPx()),
                )
                drawCircle(
                    color = Color.White.copy(alpha = (1f - rippleProgress) * 0.85f),
                    radius = 4.dp.toPx(),
                    center = center,
                )
            }
        }

        // Floating Exit Clean Mode pill fading out and returning
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
                .graphicsLayer { alpha = exitAlpha },
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(16.dp),
                cornerRadiusDp = 16.dp,
                isActive = true,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.clean_mode_exit),
                        color = TextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
private fun TutorialFeatureTag(
    label: String,
    isActive: Boolean,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isActive) InstagramBlue.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
            .border(
                width = 1.dp,
                color = if (isActive) InstagramBlue.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 11.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = if (isActive) Color.White else TextMuted,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}
