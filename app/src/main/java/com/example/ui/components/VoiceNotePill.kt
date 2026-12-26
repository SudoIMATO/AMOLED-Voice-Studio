package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.WaveformUtils
import com.example.model.PlaybackSpeeds
import com.example.model.TimerDisplay
import com.example.model.formatTimerMs
import com.example.ui.theme.SpeedBadgeBg
import com.example.ui.theme.SpeedBadgeTextStyle
import com.example.ui.theme.TabularTimerStyle
import com.example.ui.theme.WaveformPlayed
import com.example.ui.theme.WaveformUnplayed

/**
 * Pixel-accurate AMOLED Voice Note Pill with locked 3-column internal geometry
 * guaranteeing 0px horizontal or vertical jump on Play / Pause / Scrub.
 */
@Composable
fun VoiceNotePill(
    peaks: List<Float>,
    durationMs: Long,
    positionMs: Long,
    progress: Float,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    timerDisplay: TimerDisplay,
    playbackSpeed: Float,
    fillColor: Color,
    edgeColor: Color,
    edgeWidthDp: Dp,
    onTogglePlay: () -> Unit,
    onScrubStart: (Float) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    onCycleSpeed: () -> Unit,
    modifier: Modifier = Modifier,
    pillTag: String = "voice_note_pill",
) {
    val isActiveVisual = isPlaying || isScrubbing || progress > 0.002f
    val clampedProgress = progress.coerceIn(0f, 1f)
    val shape = RoundedCornerShape(22.dp)

    val displayedMs = when {
        !isActiveVisual -> durationMs
        timerDisplay == TimerDisplay.ELAPSED -> positionMs.coerceIn(0L, durationMs)
        else -> (durationMs - positionMs).coerceAtLeast(0L)
    }

    // Idle vertical centering offset inside the locked 40.dp right slot
    val timerOffsetY by animateDpAsState(
        targetValue = if (isActiveVisual) 0.dp else 9.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "timer_vertical_offset",
    )

    val borderModifier = if (edgeWidthDp > 0.dp) {
        Modifier.border(width = edgeWidthDp, color = edgeColor, shape = shape)
    } else {
        Modifier
    }

    val playDesc = stringResource(
        if (isPlaying) R.string.cd_pause_voice_note else R.string.cd_play_voice_note,
    )
    val waveDesc = stringResource(R.string.cd_waveform)
    val speedDesc = stringResource(R.string.cd_playback_speed)

    Box(
        modifier = modifier
            .testTag(pillTag)
            .height(64.dp)
            .clip(shape)
            .background(color = fillColor, shape = shape)
            .then(borderModifier),
        contentAlignment = Alignment.Center,
    ) {
        // Locked 3-column row — strictly fixed left (28.dp) and right (42.dp) slots
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 1. Left column: 32.dp fixed width, centered 20.dp Play / Pause glyph
            Box(
                modifier = Modifier
                    .width(32.dp)
                    .fillMaxHeight()
                    .testTag("pill_play_button")
                    .semantics { contentDescription = playDesc }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onTogglePlay,
                    ),
                contentAlignment = Alignment.CenterStart,
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    if (isPlaying) {
                        drawPauseGlyph(color = Color.White)
                    } else {
                        drawPlayTriangle(color = Color.White)
                    }
                }
            }

            // 2. Center column: dynamic full-width Canvas waveform (zero overflow / dead gap)
            val currentOnScrubStart by rememberUpdatedState(onScrubStart)
            val currentOnScrubChange by rememberUpdatedState(onScrubChange)
            val currentOnScrubEnd by rememberUpdatedState(onScrubEnd)

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp)
                    .semantics { contentDescription = waveDesc }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val frac = if (size.width > 0) {
                                (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            currentOnScrubStart(frac)
                            currentOnScrubEnd(frac)
                        }
                    }
                    .pointerInput(Unit) {
                        var lastFraction = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                lastFraction = if (size.width > 0) {
                                    (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                currentOnScrubStart(lastFraction)
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                lastFraction = if (size.width > 0) {
                                    (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                                currentOnScrubChange(lastFraction)
                            },
                            onDragEnd = {
                                currentOnScrubEnd(lastFraction)
                            },
                            onDragCancel = {
                                currentOnScrubEnd(lastFraction)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                val density = LocalDensity.current
                val widthPx = with(density) { maxWidth.toPx() }
                val barWidthPx = with(density) { 2.8.dp.toPx() }
                val minGapPx = with(density) { 2.4.dp.toPx() }
                val maxGapPx = with(density) { 3.6.dp.toPx() }
                val targetGapPx = with(density) { 3.dp.toPx() }

                val layout = remember(widthPx, barWidthPx) {
                    WaveformUtils.computeBarLayout(
                        availableWidthPx = widthPx,
                        barWidthPx = barWidthPx,
                        minGapPx = minGapPx,
                        maxGapPx = maxGapPx,
                        targetGapPx = targetGapPx,
                    )
                }
                val normalizedBars = remember(peaks, layout.barCount) {
                    WaveformUtils.normalizeForDisplay(peaks, layout.barCount)
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp),
                ) {
                    // Silence renders as a crisp circular dot (height == barWidth)
                    val minBarH = barWidthPx
                    val maxBarH = 31.dp.toPx()
                    val cornerR = barWidthPx / 2f

                    if (!isActiveVisual) {
                        // Idle: all bars solid #FFFFFF
                        drawWaveformBars(
                            bars = normalizedBars,
                            barWidthPx = barWidthPx,
                            gapPx = layout.gapPx,
                            minHeightPx = minBarH,
                            maxHeightPx = maxBarH,
                            cornerRadiusPx = cornerR,
                            color = WaveformPlayed,
                        )
                    } else {
                        // Active / Scrubbing: base #5A5A5E + clipped #FFFFFF foreground
                        drawWaveformBars(
                            bars = normalizedBars,
                            barWidthPx = barWidthPx,
                            gapPx = layout.gapPx,
                            minHeightPx = minBarH,
                            maxHeightPx = maxBarH,
                            cornerRadiusPx = cornerR,
                            color = WaveformUnplayed,
                        )
                        val clipRight = size.width * clampedProgress
                        clipRect(left = 0f, top = 0f, right = clipRight, bottom = size.height) {
                            drawWaveformBars(
                                bars = normalizedBars,
                                barWidthPx = barWidthPx,
                                gapPx = layout.gapPx,
                                minHeightPx = minBarH,
                                maxHeightPx = maxBarH,
                                cornerRadiusPx = cornerR,
                                color = WaveformPlayed,
                            )
                        }
                    }
                }
            }

            // 3. Right column: strictly locked 42.dp × 40.dp slot (0px layout shift)
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(40.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Text(
                    text = formatTimerMs(displayedMs),
                    style = TabularTimerStyle,
                    maxLines = 1,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 3.dp)
                        .offset(y = timerOffsetY),
                )

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .height(16.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isActiveVisual,
                        enter = fadeIn() + scaleIn(initialScale = 0.8f),
                        exit = fadeOut() + scaleOut(targetScale = 0.8f),
                    ) {
                        Box(
                            modifier = Modifier
                                .height(16.dp)
                                .testTag("pill_speed_badge")
                                .clip(RoundedCornerShape(8.dp))
                                .background(SpeedBadgeBg)
                                .semantics { contentDescription = speedDesc }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = onCycleSpeed,
                                )
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = PlaybackSpeeds.format(playbackSpeed),
                                style = SpeedBadgeTextStyle,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawWaveformBars(
    bars: List<Float>,
    barWidthPx: Float,
    gapPx: Float,
    minHeightPx: Float,
    maxHeightPx: Float,
    cornerRadiusPx: Float,
    color: Color,
) {
    val centerY = size.height / 2f
    var x = 0f
    for (i in bars.indices) {
        val amp = bars[i].coerceIn(0f, 1f)
        val barH = if (amp <= 0.02f) {
            minHeightPx
        } else {
            (minHeightPx + (maxHeightPx - minHeightPx) * amp).coerceAtMost(size.height)
        }
        val top = centerY - barH / 2f
        drawRoundRect(
            color = color,
            topLeft = Offset(x, top),
            size = Size(barWidthPx, barH),
            cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
        )
        x += barWidthPx + gapPx
    }
}

private fun DrawScope.drawPlayTriangle(color: Color) {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.22f, h * 0.14f)
        lineTo(w * 0.84f, h * 0.50f)
        lineTo(w * 0.22f, h * 0.86f)
        close()
    }
    drawPath(path = path, color = color)
    drawPath(
        path = path,
        color = color,
        style = Stroke(
            width = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
        ),
    )
}

private fun DrawScope.drawPauseGlyph(color: Color) {
    val w = size.width
    val h = size.height
    val barW = w * 0.24f
    val barH = h * 0.72f
    val top = (h - barH) / 2f
    val cr = barW / 2f
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.18f, top),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(cr, cr),
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.58f, top),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(cr, cr),
    )
}
