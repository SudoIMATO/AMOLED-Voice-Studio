package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.InstagramBlue
import com.example.ui.theme.StudioSheetBg
import com.example.ui.theme.TabularTimerStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private const val TOTAL_TUTORIAL_STEPS = 4

/**
 * Polished animated onboarding tutorial displayed automatically on first launch
 * and replayable anytime via "Watch Tutorial" inside the Style sheet.
 */
@Composable
fun TutorialOverlay(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var step by remember { mutableIntStateOf(0) }

    BackHandler {
        if (step > 0) step-- else onFinish()
    }

    val titleRes = when (step) {
        0 -> R.string.tutorial_step_1_title
        1 -> R.string.tutorial_step_2_title
        2 -> R.string.tutorial_step_3_title
        else -> R.string.tutorial_step_4_title
    }
    val descRes = when (step) {
        0 -> R.string.tutorial_step_1_desc
        1 -> R.string.tutorial_step_2_desc
        2 -> R.string.tutorial_step_3_desc
        else -> R.string.tutorial_step_4_desc
    }
    val glowColor by animateColorAsState(
        targetValue = when (step) {
            0 -> InstagramBlue.copy(alpha = 0.22f)
            1 -> Color(0xFF8A4FFF).copy(alpha = 0.20f)
            2 -> InstagramBlue.copy(alpha = 0.18f)
            else -> Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(durationMillis = 480),
        label = "tutorial_ambient_glow",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("tutorial_overlay")
            .background(AmoledBlack)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor, Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.38f),
                        radius = size.width * 0.85f,
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.5f, size.height * 0.38f),
                )
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: step counter & Skip button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${step + 1} / $TOTAL_TUTORIAL_STEPS",
                    style = TabularTimerStyle.copy(
                        color = TextMuted,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                LiquidGlassPillButton(
                    onClick = onFinish,
                    visualHeight = 36.dp,
                    cornerRadius = 18.dp,
                    horizontalPadding = 16.dp,
                    modifier = Modifier.testTag("tutorial_skip_button"),
                ) {
                    Text(
                        text = stringResource(R.string.tutorial_skip),
                        color = TextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Elevated AMOLED animated preview stage card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(256.dp)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF14141A).copy(alpha = 0.94f),
                                StudioSheetBg.copy(alpha = 0.96f),
                            ),
                        ),
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.16f),
                                Color.White.copy(alpha = 0.05f),
                            ),
                        ),
                        shape = RoundedCornerShape(30.dp),
                    )
                    .padding(20.dp),
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState >= initialState
                        (slideInHorizontally(tween(300, easing = FastOutSlowInEasing)) { if (forward) it / 4 else -it / 4 } + fadeIn(tween(240))) togetherWith
                            (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { if (forward) -it / 4 else it / 4 } + fadeOut(tween(160)))
                    },
                    label = "tutorial_stage_content",
                ) { currentStep ->
                    when (currentStep) {
                        0 -> DemoVoicePillStep()
                        1 -> DemoDmReactionsStep()
                        2 -> DemoDockModesStep()
                        else -> DemoCleanRecordStep()
                    }
                }
            }

            Spacer(modifier = Modifier.height(34.dp))

            // Step title & concise copy
            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    fadeIn(tween(240)) togetherWith fadeOut(tween(160))
                },
                label = "tutorial_copy",
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = stringResource(titleRes),
                        color = TextPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        letterSpacing = (-0.3).sp,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(descRes),
                        color = TextMuted,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Animated capsule progress dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(TOTAL_TUTORIAL_STEPS) { idx ->
                    val isCurrent = idx == step
                    val dotWidth by animateDpAsState(
                        targetValue = if (isCurrent) 24.dp else 7.dp,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "tutorial_dot_width",
                    )
                    val dotColor by animateColorAsState(
                        targetValue = if (isCurrent) Color.White else Color.White.copy(alpha = 0.20f),
                        animationSpec = tween(220),
                        label = "tutorial_dot_color",
                    )
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(dotWidth)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Navigation footer
            val isLast = step == TOTAL_TUTORIAL_STEPS - 1
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (step > 0) {
                    LiquidGlassIconButton(
                        onClick = { step-- },
                        contentDescription = stringResource(R.string.tutorial_back),
                        visualSize = 48.dp,
                        modifier = Modifier.testTag("tutorial_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                LiquidGlassPillButton(
                    onClick = {
                        if (!isLast) step++ else onFinish()
                    },
                    isActive = true,
                    visualHeight = 50.dp,
                    cornerRadius = 25.dp,
                    horizontalPadding = 26.dp,
                    modifier = Modifier.testTag("tutorial_next_button"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(if (!isLast) R.string.tutorial_next else R.string.tutorial_done),
                            color = TextPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = if (isLast) InstagramBlue else Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
