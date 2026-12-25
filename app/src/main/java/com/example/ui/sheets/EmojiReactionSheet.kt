package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.theme.InstagramBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private data class EmojiCategory(
    val title: String,
    val emojis: List<String>,
)

private val quickReactions = listOf("❤️", "😂", "😮", "😢", "🙏", "🔥", "💗", "💔")

private val emojiCategories = listOf(
    EmojiCategory(
        title = "Smileys & Emotion",
        emojis = listOf(
            "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
            "🙂", "😉", "😊", "😇", "🥰", "😍", "🤩", "😘",
            "😋", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🥳",
            "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "😣",
            "😖", "😫", "😩", "🥺", "😢", "😭", "😤", "😠",
            "😡", "🤬", "🤯", "😳", "🥵", "🥶", "😱", "😨",
            "😰", "😥", "😓", "🫣", "🤫", "🤔", "🫡", "🤭",
            "😴", "🤤", "😮‍💨", "🫠", "😈", "👿", "💀", "👻",
        ),
    ),
    EmojiCategory(
        title = "Hearts & Love",
        emojis = listOf(
            "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
            "🤎", "🩷", "🩵", "🩶", "💔", "❤️‍🔥", "❤️‍🩹", "❣️",
            "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟",
        ),
    ),
    EmojiCategory(
        title = "Hands & People",
        emojis = listOf(
            "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🫰",
            "🤟", "🤘", "🤙", "👈", "👉", "👆", "👇", "☝️",
            "👋", "🤚", "🖐️", "✋", "👏", "🙌", "🫶", "👐",
            "🤲", "🤝", "🙏", "💪", "👀", "🫂", "🫀", "🧠",
        ),
    ),
    EmojiCategory(
        title = "Music, Studio & Vibes",
        emojis = listOf(
            "🎵", "🎶", "🎧", "🎤", "🎙️", "🎚️", "🎛️", "🎹",
            "🎸", "🥁", "🎷", "🎺", "🎻", "💿", "📀", "📻",
            "🔥", "✨", "💫", "⭐", "🌟", "⚡", "🌙", "☁️",
            "💯", "💥", "💢", "💨", "💎", "👑", "🎯", "🏆",
            "🎉", "🎊", "🍾", "🥂", "☕", "🌹", "🥀", "🦋",
        ),
    ),
)

/**
 * Full Instagram-style emoji reaction sheet with quick favorites,
 * categorized emoji grid, and a custom emoji input supporting the full
 * Android system emoji keyboard.
 */
@Composable
fun EmojiReactionSheet(
    currentReaction: String?,
    onSelectReaction: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var customEmoji by remember { mutableStateOf("") }

    StudioModalSheet(
        title = stringResource(R.string.title_react_emoji),
        onDismiss = onDismiss,
    ) {
        // Quick top bar with popular reactions + Remove button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(StudioSurfaceElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            quickReactions.forEach { emoji ->
                val isSelected = currentReaction == emoji
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) InstagramBlue.copy(alpha = 0.28f) else Color.Transparent,
                        )
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) InstagramBlue else Color.Transparent,
                            shape = CircleShape,
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                onSelectReaction(if (isSelected) null else emoji)
                                onDismiss()
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = emoji,
                        fontSize = 20.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        // Custom emoji input (supports ANY emoji from the user's system keyboard!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (customEmoji.isEmpty()) {
                    Text(
                        text = stringResource(R.string.hint_custom_emoji),
                        color = TextMuted,
                        fontSize = 13.sp,
                        maxLines = 1,
                    )
                }
                BasicTextField(
                    value = customEmoji,
                    onValueChange = { raw ->
                        // Allow up to 8 UTF-16 chars to support multi-codepoint emojis & ZWJ sequences
                        customEmoji = raw.take(8)
                    },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = TextPrimary,
                        fontSize = 18.sp,
                    ),
                    cursorBrush = SolidColor(InstagramBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_emoji_input"),
                )
            }

            LiquidGlassPillButton(
                onClick = {
                    val trimmed = customEmoji.trim()
                    if (trimmed.isNotEmpty()) {
                        onSelectReaction(trimmed)
                        onDismiss()
                    }
                },
                enabled = customEmoji.isNotBlank(),
                isActive = customEmoji.isNotBlank(),
                visualHeight = 44.dp,
                cornerRadius = 12.dp,
                horizontalPadding = 16.dp,
                modifier = Modifier.testTag("apply_custom_emoji_button"),
            ) {
                Text(
                    text = stringResource(R.string.action_react),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // Remove current reaction shortcut
        if (!currentReaction.isNullOrEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
                    .clickable(role = Role.Button) {
                        onSelectReaction(null)
                        onDismiss()
                    }
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_remove_reaction, currentReaction),
                    color = TextMuted,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Categorized emoji grid (8 per row)
        emojiCategories.forEach { category ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionLabel(category.title)
                val rows = remember(category.emojis) { category.emojis.chunked(8) }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    rows.forEach { rowEmojis ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            rowEmojis.forEach { emoji ->
                                val isSelected = currentReaction == emoji
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) InstagramBlue.copy(alpha = 0.28f) else Color.Transparent,
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Button,
                                            onClick = {
                                                onSelectReaction(if (isSelected) null else emoji)
                                                onDismiss()
                                            },
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = emoji,
                                        fontSize = 23.sp,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                            repeat(8 - rowEmojis.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
