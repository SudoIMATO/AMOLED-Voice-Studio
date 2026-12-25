package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveSheet
import com.example.model.SpeakerSide
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.BubblePersonA
import com.example.ui.theme.BubblePersonB
import com.example.ui.theme.InstagramBarBorder
import com.example.ui.theme.InstagramBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

/**
 * Instagram-style AMOLED DM bottom message capsule:
 * - Blue Camera circle: enters Clean Record Mode directly
 * - "Message..." input: shows Person 1 / Person 2 selector above bar before sending
 * - Mic icon: opens Audio sheet directly (includes Person 1 / Person 2 selector)
 * - Gallery icon: opens Send Photo sheet to choose Person 1 or Person 2 before picking a photo
 * - Sticker icon: edits how the chat looks (opens Chat sheet)
 * - Plus (+) icon: opens Style editor directly (no Chat or Audio inside +)
 */
@Composable
fun StudioBottomDock(
    activeSheet: ActiveSheet,
    activeSpeaker: SpeakerSide,
    onActiveSpeakerChange: (SpeakerSide) -> Unit,
    onSelectSheet: (ActiveSheet) -> Unit,
    onSendMessage: (String) -> Unit,
    onEnterCleanMode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var draftMessage by remember { mutableStateOf("") }
    var isInputFocused by remember { mutableStateOf(false) }
    var wasImeVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    val hasDraft = draftMessage.isNotBlank()

    LaunchedEffect(isImeVisible) {
        if (wasImeVisible && !isImeVisible) {
            isInputFocused = false
            focusManager.clearFocus()
        }
        wasImeVisible = isImeVisible
    }

    val showSpeakerPicker = isInputFocused

    fun submitDraft() {
        val text = draftMessage.trim()
        if (text.isNotEmpty()) {
            onSendMessage(text)
            draftMessage = ""
            focusManager.clearFocus()
            isInputFocused = false
        }
    }

    val bottomPadding = if (isImeVisible) 8.dp else 22.dp

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(AmoledBlack.copy(alpha = 0.92f))
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Person 1 / Person 2 selector revealed when clicking on "Message..." before sending
        AnimatedVisibility(
            visible = showSpeakerPicker,
            enter = expandVertically(tween(180)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(140)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.send_as_label),
                    color = TextMuted,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(start = 4.dp),
                )
                SpeakerPickerChip(
                    label = stringResource(R.string.person_1),
                    isSelected = activeSpeaker == SpeakerSide.A,
                    activeColor = BubblePersonA,
                    activeBorder = Color.White.copy(alpha = 0.55f),
                    tag = "speaker_picker_person_1",
                    onClick = { onActiveSpeakerChange(SpeakerSide.A) },
                    modifier = Modifier.weight(1f),
                )
                SpeakerPickerChip(
                    label = stringResource(R.string.person_2),
                    isSelected = activeSpeaker == SpeakerSide.B,
                    activeColor = BubblePersonB,
                    activeBorder = Color.White.copy(alpha = 0.35f),
                    tag = "speaker_picker_person_2",
                    onClick = { onActiveSpeakerChange(SpeakerSide.B) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Authentic Instagram DM capsule pill bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(AmoledBlack)
                .border(1.dp, InstagramBarBorder, RoundedCornerShape(27.dp))
                .padding(start = 7.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left: Solid Instagram blue circular Camera button -> Clean Record Mode
            val camInteraction = remember { MutableInteractionSource() }
            val camPressed by camInteraction.collectIsPressedAsState()
            val camScale by animateFloatAsState(
                targetValue = if (camPressed) 0.90f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessHigh,
                ),
                label = "ig_camera_scale",
            )
            val camDesc = stringResource(R.string.cd_ig_camera_clean_mode)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .testTag("ig_camera_clean_button")
                    .graphicsLayer {
                        scaleX = camScale
                        scaleY = camScale
                    }
                    .clip(CircleShape)
                    .background(InstagramBlue)
                    .semantics { contentDescription = camDesc }
                    .clickable(
                        interactionSource = camInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            focusManager.clearFocus()
                            isInputFocused = false
                            onEnterCleanMode()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.CameraAlt,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(21.dp),
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Center: Inline "Message..." input (shows Person 1 / Person 2 above on focus)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 40.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (draftMessage.isEmpty()) {
                    Text(
                        text = stringResource(R.string.hint_ig_message),
                        color = TextMuted,
                        fontSize = 15.sp,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = draftMessage,
                    onValueChange = { draftMessage = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 15.sp,
                    ),
                    cursorBrush = SolidColor(InstagramBlue),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submitDraft() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ig_message_input")
                        .onFocusChanged { state ->
                            isInputFocused = state.isFocused
                        },
                )
            }

            if (hasDraft) {
                Box(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(InstagramBlue)
                        .testTag("ig_send_button")
                        .clickable(
                            role = Role.Button,
                            onClick = { submitDraft() },
                        )
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.action_send),
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    // 1. Mic -> Audio Sheet (includes Person 1 / Person 2 selector)
                    IgBarIconButton(
                        onClick = {
                            focusManager.clearFocus()
                            isInputFocused = false
                            onSelectSheet(ActiveSheet.AUDIO)
                        },
                        isActive = activeSheet == ActiveSheet.AUDIO,
                        contentDescription = stringResource(R.string.cd_ig_audio_sheet),
                        tag = "dock_audio_button",
                    ) { tint ->
                        Canvas(modifier = Modifier.size(22.dp)) {
                            drawIgMicIcon(tint)
                        }
                    }

                    // 2. Gallery -> Send Photo sheet (pick Person 1 or Person 2 first)
                    IgBarIconButton(
                        onClick = {
                            focusManager.clearFocus()
                            isInputFocused = false
                            onSelectSheet(ActiveSheet.PHOTO)
                        },
                        isActive = activeSheet == ActiveSheet.PHOTO,
                        contentDescription = stringResource(R.string.cd_ig_gallery_send),
                        tag = "ig_gallery_send_button",
                    ) { tint ->
                        Canvas(modifier = Modifier.size(22.dp)) {
                            drawIgGalleryIcon(tint)
                        }
                    }

                    // 3. Sticker -> Edit how the chat looks (Chat Sheet)
                    IgBarIconButton(
                        onClick = {
                            focusManager.clearFocus()
                            isInputFocused = false
                            onSelectSheet(ActiveSheet.CHAT)
                        },
                        isActive = activeSheet == ActiveSheet.CHAT,
                        contentDescription = stringResource(R.string.cd_ig_chat_edit),
                        tag = "dock_chat_button",
                    ) { tint ->
                        Canvas(modifier = Modifier.size(22.dp)) {
                            drawIgStickerIcon(tint)
                        }
                    }

                    // 4. Plus Circle -> Style Editor ONLY (no Chat or Audio inside +)
                    IgBarIconButton(
                        onClick = {
                            focusManager.clearFocus()
                            isInputFocused = false
                            onSelectSheet(ActiveSheet.STYLE)
                        },
                        isActive = activeSheet == ActiveSheet.STYLE,
                        contentDescription = stringResource(R.string.cd_ig_style_edit),
                        tag = "dock_style_button",
                    ) { tint ->
                        Canvas(modifier = Modifier.size(22.dp)) {
                            drawIgPlusCircleIcon(tint)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeakerPickerChip(
    label: String,
    isSelected: Boolean,
    activeColor: Color,
    activeBorder: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .testTag(tag)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) activeColor else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (isSelected) activeBorder else StudioBorder,
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (isSelected) TextPrimary else TextMuted,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
private fun IgBarIconButton(
    onClick: () -> Unit,
    isActive: Boolean,
    contentDescription: String,
    tag: String,
    content: @Composable (Color) -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.86f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "ig_icon_scale",
    )

    val tint = if (isActive) InstagramBlue else Color.White

    Box(
        modifier = Modifier
            .width(39.dp)
            .height(48.dp)
            .testTag(tag)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { this.contentDescription = contentDescription }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content(tint)
    }
}

// --- Custom Crisp Instagram-Style Outline Vector Icons ---

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIgMicIcon(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.34f, h * 0.11f),
        size = Size(w * 0.32f, h * 0.48f),
        cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
        style = stroke,
    )
    val cradle = Path().apply {
        moveTo(w * 0.21f, h * 0.45f)
        cubicTo(w * 0.21f, h * 0.78f, w * 0.79f, h * 0.78f, w * 0.79f, h * 0.45f)
    }
    drawPath(cradle, color = color, style = stroke)
    drawLine(color, Offset(w * 0.50f, h * 0.71f), Offset(w * 0.50f, h * 0.89f), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(color, Offset(w * 0.34f, h * 0.89f), Offset(w * 0.66f, h * 0.89f), strokeWidth = stroke.width, cap = StrokeCap.Round)
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIgGalleryIcon(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val pad = w * 0.11f

    drawRoundRect(
        color = color,
        topLeft = Offset(pad, pad),
        size = Size(w - pad * 2f, h - pad * 2f),
        cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
        style = stroke,
    )
    drawCircle(
        color = color,
        radius = w * 0.065f,
        center = Offset(w * 0.34f, h * 0.35f),
    )
    val ridge = Path().apply {
        moveTo(pad + stroke.width * 0.5f, h * 0.74f)
        lineTo(w * 0.40f, h * 0.54f)
        lineTo(w * 0.55f, h * 0.66f)
        lineTo(w * 0.72f, h * 0.48f)
        lineTo(w - pad - stroke.width * 0.5f, h * 0.66f)
    }
    drawPath(ridge, color = color, style = stroke)
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIgStickerIcon(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    val pad = w * 0.11f
    val r = w * 0.22f

    val body = Path().apply {
        moveTo(pad + r, pad)
        lineTo(w - pad - r, pad)
        quadraticTo(w - pad, pad, w - pad, pad + r)
        lineTo(w - pad, h * 0.61f)
        lineTo(w * 0.61f, h - pad)
        lineTo(pad + r, h - pad)
        quadraticTo(pad, h - pad, pad, h - pad - r)
        lineTo(pad, pad + r)
        quadraticTo(pad, pad, pad + r, pad)
        close()
    }
    drawPath(body, color = color, style = stroke)

    val fold = Path().apply {
        moveTo(w - pad, h * 0.61f)
        lineTo(w * 0.72f, h * 0.61f)
        quadraticTo(w * 0.61f, h * 0.61f, w * 0.61f, h * 0.72f)
        lineTo(w * 0.61f, h - pad)
    }
    drawPath(fold, color = color, style = stroke)

    drawCircle(color = color, radius = w * 0.048f, center = Offset(w * 0.37f, h * 0.41f))
    drawCircle(color = color, radius = w * 0.048f, center = Offset(w * 0.61f, h * 0.41f))

    val smile = Path().apply {
        moveTo(w * 0.35f, h * 0.57f)
        quadraticTo(w * 0.48f, h * 0.68f, w * 0.58f, h * 0.57f)
    }
    drawPath(smile, color = color, style = stroke)
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawIgPlusCircleIcon(color: Color) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round)
    val c = Offset(w / 2f, h / 2f)

    drawCircle(
        color = color,
        radius = w * 0.39f,
        center = c,
        style = stroke,
    )
    val arm = w * 0.17f
    drawLine(color, Offset(c.x - arm, c.y), Offset(c.x + arm, c.y), strokeWidth = stroke.width, cap = StrokeCap.Round)
    drawLine(color, Offset(c.x, c.y - arm), Offset(c.x, c.y + arm), strokeWidth = stroke.width, cap = StrokeCap.Round)
}
