package com.example.ui.components

import android.graphics.BitmapFactory
import android.media.ExifInterface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import java.io.File
import kotlin.math.ceil
import com.example.R
import com.example.model.MessageType
import com.example.model.PlaybackState
import com.example.model.SpeakerProfile
import com.example.model.SpeakerSide
import com.example.model.StudioMessage
import com.example.model.StudioSettings
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BubblePersonA
import com.example.ui.theme.BubblePersonB
import com.example.ui.theme.ReactionPillBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageItemRow(
    message: StudioMessage,
    speakerProfile: SpeakerProfile,
    settings: StudioSettings,
    playbackState: PlaybackState,
    showSeenReceipt: Boolean,
    isCleanMode: Boolean,
    onTapCycleReaction: () -> Unit,
    onLongPressActions: () -> Unit,
    onTogglePlay: (String, String, Long) -> Unit,
    onScrubStart: (String, String, Long, Float) -> Unit,
    onScrubChange: (Float) -> Unit,
    onScrubEnd: (Float) -> Unit,
    onCycleSpeed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (message.type) {
        MessageType.TIMESTAMP -> {
            Box(
                modifier = modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                        onLongClick = if (!isCleanMode) onLongPressActions else null,
                    )
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = message.text.uppercase(),
                    color = TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }

        MessageType.TEXT -> {
            val isRight = message.speaker == SpeakerSide.B
            val fillColor = when {
                settings.amoledTextBubbles -> AmoledBlack
                isRight -> BubblePersonB
                else -> BubblePersonA
            }
            val edgeColor = when {
                settings.amoledTextBubbles -> Color(settings.edgeColorArgb)
                else -> Color.Transparent
            }
            val hasBorder = settings.amoledTextBubbles
            val bubbleShape = RoundedCornerShape(20.dp)

            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val density = LocalDensity.current
                    val textMeasurer = rememberTextMeasurer()
                    val avatarSpace = if (speakerProfile.showAvatarBesideBubbles) 34.dp else 0.dp
                    val maxBubbleWidth = ((maxWidth - avatarSpace) * 0.76f).coerceAtLeast(80.dp)
                    val hPad = 14.dp
                    val vPad = 9.dp
                    val bubbleTextStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                    )
                    val maxTextWidthPx = with(density) {
                        (maxBubbleWidth - hPad * 2).toPx().toInt().coerceAtLeast(1)
                    }
                    val measuredLayout = remember(message.text, maxTextWidthPx, bubbleTextStyle) {
                        textMeasurer.measure(
                            text = message.text,
                            style = bubbleTextStyle,
                            constraints = Constraints(maxWidth = maxTextWidthPx),
                        )
                    }
                    val widestLinePx = remember(measuredLayout) {
                        var maxLine = 0f
                        for (i in 0 until measuredLayout.lineCount) {
                            val lineW = measuredLayout.getLineRight(i) - measuredLayout.getLineLeft(i)
                            if (lineW > maxLine) maxLine = lineW
                        }
                        maxLine
                    }
                    val tightBubbleWidth = with(density) {
                        (ceil(widestLinePx).toDp() + hPad * 2 + 1.dp).coerceIn(36.dp, maxBubbleWidth)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isRight) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        if (!isRight && speakerProfile.showAvatarBesideBubbles) {
                            SpeakerAvatar(
                                profile = speakerProfile,
                                size = 26.dp,
                                showStoryRing = false,
                                modifier = Modifier.padding(bottom = if (message.reaction != null) 14.dp else 0.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Column(
                            horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(tightBubbleWidth)
                                    .clip(bubbleShape)
                                    .background(fillColor, bubbleShape)
                                    .then(
                                        if (hasBorder) {
                                            Modifier.border(
                                                width = settings.edgeWidthDp.coerceAtLeast(1f).dp,
                                                color = edgeColor,
                                                shape = bubbleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onTapCycleReaction,
                                        onLongClick = if (!isCleanMode) onLongPressActions else null,
                                    )
                                    .padding(horizontal = hPad, vertical = vPad),
                            ) {
                                Text(
                                    text = message.text,
                                    style = bubbleTextStyle,
                                )
                            }

                            ReactionPillSlot(
                                reaction = message.reaction,
                                alignEnd = isRight,
                                onClick = onTapCycleReaction,
                            )
                        }

                        if (isRight && speakerProfile.showAvatarBesideBubbles) {
                            Spacer(modifier = Modifier.width(8.dp))
                            SpeakerAvatar(
                                profile = speakerProfile,
                                size = 26.dp,
                                showStoryRing = false,
                                modifier = Modifier.padding(bottom = if (message.reaction != null) 14.dp else 0.dp),
                            )
                        }
                    }
                }

                if (showSeenReceipt) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.label_seen),
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(
                            end = if (speakerProfile.showAvatarBesideBubbles) 38.dp else 4.dp,
                        ),
                    )
                }
            }
        }

        MessageType.VOICE_NOTE -> {
            val isRight = message.speaker == SpeakerSide.B
            val noteKey = "msg_${message.id}"
            val audioPath = message.audioPath.orEmpty()
            val isThisActive = playbackState.activeKey == noteKey
            val isPlaying = isThisActive && playbackState.isPlaying
            val isScrubbing = isThisActive && playbackState.isScrubbing
            val posMs = if (isThisActive) playbackState.positionMs else 0L
            val prog = if (isThisActive) playbackState.progress else 0f
            val durMs = if (isThisActive && playbackState.durationMs > 0L) {
                playbackState.durationMs
            } else {
                message.durationMs
            }

            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val avatarSpace = if (speakerProfile.showAvatarBesideBubbles) 34.dp else 0.dp
                    val pillWidth = ((maxWidth - avatarSpace) * settings.pillWidthFraction)
                        .coerceAtMost(maxWidth - avatarSpace)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isRight) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        if (!isRight && speakerProfile.showAvatarBesideBubbles) {
                            SpeakerAvatar(
                                profile = speakerProfile,
                                size = 26.dp,
                                showStoryRing = false,
                                modifier = Modifier.padding(bottom = if (message.reaction != null) 14.dp else 0.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Column(
                            horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
                        ) {
                            Box(
                                modifier = Modifier
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onTapCycleReaction,
                                        onLongClick = if (!isCleanMode) onLongPressActions else null,
                                    ),
                            ) {
                                VoiceNotePill(
                                    peaks = message.peaks,
                                    durationMs = durMs,
                                    positionMs = posMs,
                                    progress = prog,
                                    isPlaying = isPlaying,
                                    isScrubbing = isScrubbing,
                                    timerDisplay = settings.timerDisplay,
                                    playbackSpeed = settings.playbackSpeed,
                                    fillColor = Color(settings.fillColorArgb),
                                    edgeColor = Color(settings.edgeColorArgb),
                                    edgeWidthDp = settings.edgeWidthDp.dp,
                                    onTogglePlay = { onTogglePlay(noteKey, audioPath, durMs) },
                                    onScrubStart = { frac -> onScrubStart(noteKey, audioPath, durMs, frac) },
                                    onScrubChange = onScrubChange,
                                    onScrubEnd = onScrubEnd,
                                    onCycleSpeed = onCycleSpeed,
                                    modifier = Modifier.width(pillWidth),
                                    pillTag = "voice_note_msg_${message.id}",
                                )
                            }

                            ReactionPillSlot(
                                reaction = message.reaction,
                                alignEnd = isRight,
                                onClick = onTapCycleReaction,
                            )
                        }

                        if (isRight && speakerProfile.showAvatarBesideBubbles) {
                            Spacer(modifier = Modifier.width(8.dp))
                            SpeakerAvatar(
                                profile = speakerProfile,
                                size = 26.dp,
                                showStoryRing = false,
                                modifier = Modifier.padding(bottom = if (message.reaction != null) 14.dp else 0.dp),
                            )
                        }
                    }
                }

                if (showSeenReceipt) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.label_seen),
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(
                            end = if (speakerProfile.showAvatarBesideBubbles) 38.dp else 4.dp,
                        ),
                    )
                }
            }
        }

        MessageType.IMAGE -> {
            val isRight = message.speaker == SpeakerSide.B
            val imageFile = remember(message.audioPath) {
                message.audioPath?.let { File(it) }?.takeIf { it.exists() }
            }
            val naturalRatio = remember(imageFile?.absolutePath) {
                imageFile?.let { readImageAspectRatio(it) }
            }
            val photoShape = RoundedCornerShape(20.dp)
            val sentPhotoDesc = stringResource(R.string.cd_sent_photo)

            Column(
                modifier = modifier.fillMaxWidth(),
                horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val maxPhotoWidth = (maxWidth * 0.68f).coerceAtMost(260.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isRight) Arrangement.End else Arrangement.Start,
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        if (!isRight && speakerProfile.showAvatarBesideBubbles) {
                            SpeakerAvatar(
                                profile = speakerProfile,
                                size = 26.dp,
                                showStoryRing = false,
                                modifier = Modifier.padding(bottom = if (message.reaction != null) 14.dp else 0.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        Column(
                            horizontalAlignment = if (isRight) Alignment.End else Alignment.Start,
                        ) {
                            val clampedRatio = naturalRatio?.coerceIn(0.42f, 2.4f)
                            val sizeModifier = if (clampedRatio != null) {
                                Modifier
                                    .widthIn(max = maxPhotoWidth)
                                    .heightIn(max = 360.dp)
                                    .aspectRatio(
                                        ratio = clampedRatio,
                                        matchHeightConstraintsFirst = clampedRatio < 0.72f,
                                    )
                            } else {
                                Modifier
                                    .widthIn(max = maxPhotoWidth)
                                    .heightIn(min = 120.dp, max = 340.dp)
                            }

                            Box(
                                modifier = Modifier
                                    .then(sizeModifier)
                                    .testTag("image_bubble_${message.id}")
                                    .clip(photoShape)
                                    .background(
                                        if (imageFile != null) Color.Transparent else BubblePersonA,
                                        photoShape,
                                    )
                                    .then(
                                        if (settings.amoledTextBubbles) {
                                            Modifier.border(
                                                width = settings.edgeWidthDp.coerceAtLeast(1f).dp,
                                                color = Color(settings.edgeColorArgb),
                                                shape = photoShape,
                                            )
                                        } else {
                                            Modifier.border(
                                                width = 0.5.dp,
                                                color = Color.White.copy(alpha = 0.08f),
                                                shape = photoShape,
                                            )
                                        },
                                    )
                                    .combinedClickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        onClick = onTapCycleReaction,
                                        onLongClick = if (!isCleanMode) onLongPressActions else null,
                                    ),
                            ) {
                                if (imageFile != null) {
                                    AsyncImage(
                                        model = imageFile,
                                        contentDescription = sentPhotoDesc,
                                        contentScale = if (clampedRatio != null && naturalRatio == clampedRatio) {
                                            ContentScale.Fit
                                        } else if (clampedRatio != null) {
                                            ContentScale.Crop
                                        } else {
                                            ContentScale.Fit
                                        },
                                        modifier = if (clampedRatio != null) {
                                            Modifier.fillMaxSize()
                                        } else {
                                            Modifier.widthIn(max = maxPhotoWidth).heightIn(max = 340.dp)
                                        },
                                    )
                                }
                            }

                            ReactionPillSlot(
                                reaction = message.reaction,
                                alignEnd = isRight,
                                onClick = onTapCycleReaction,
                            )
                        }

                        if (isRight && speakerProfile.showAvatarBesideBubbles) {
                            Spacer(modifier = Modifier.width(8.dp))
                            SpeakerAvatar(
                                profile = speakerProfile,
                                size = 26.dp,
                                showStoryRing = false,
                                modifier = Modifier.padding(bottom = if (message.reaction != null) 14.dp else 0.dp),
                            )
                        }
                    }
                }

                if (showSeenReceipt) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = stringResource(R.string.label_seen),
                        color = TextMuted,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(
                            end = if (speakerProfile.showAvatarBesideBubbles) 38.dp else 4.dp,
                        ),
                    )
                }
            }
        }
    }
}

/**
 * Tucked emoji reaction pill: 20.dp tall, #1C1C1F fill, 1.dp #000000 border,
 * overlapping beneath the bubble edge by -6.dp.
 */
@Composable
private fun ReactionPillSlot(
    reaction: String?,
    alignEnd: Boolean,
    onClick: () -> Unit,
) {
    AnimatedContent(
        targetState = reaction,
        transitionSpec = {
            (fadeIn() + scaleIn(initialScale = 0.6f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))) togetherWith
                (fadeOut() + scaleOut(targetScale = 0.6f))
        },
        label = "reaction_pill_transition",
        modifier = Modifier
            .zIndex(2f)
            .offset(y = (-6).dp)
            .padding(
                start = if (!alignEnd) 12.dp else 0.dp,
                end = if (alignEnd) 12.dp else 0.dp,
            ),
    ) { emoji ->
        if (!emoji.isNullOrEmpty()) {
            Box(
                modifier = Modifier
                    .height(20.dp)
                    .testTag("reaction_pill")
                    .clip(RoundedCornerShape(10.dp))
                    .background(ReactionPillBg)
                    .border(1.dp, AmoledBlack, RoundedCornerShape(10.dp))
                    .combinedClickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onClick,
                    )
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = emoji,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                )
            }
        } else {
            Spacer(modifier = Modifier.height(0.dp))
        }
    }
}

private fun readImageAspectRatio(file: File): Float? {
    return try {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, opts)
        var w = opts.outWidth
        var h = opts.outHeight
        if (w <= 0 || h <= 0) return null

        val exif = runCatching { ExifInterface(file.absolutePath) }.getOrNull()
        val orientation = exif?.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL,
        )
        if (orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            orientation == ExifInterface.ORIENTATION_ROTATE_270 ||
            orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            orientation == ExifInterface.ORIENTATION_TRANSVERSE
        ) {
            val tmp = w
            w = h
            h = tmp
        }
        w.toFloat() / h.toFloat()
    } catch (_: Exception) {
        null
    }
}
