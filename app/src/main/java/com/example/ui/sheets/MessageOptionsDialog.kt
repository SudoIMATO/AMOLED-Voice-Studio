package com.example.ui.sheets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddReaction
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.MessageType
import com.example.model.StudioMessage
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.theme.DangerRed
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSheetBg
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun MessageOptionsSheet(
    message: StudioMessage,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onReact: () -> Unit,
    onEditText: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    StudioModalSheet(
        title = stringResource(R.string.title_message_options),
        onDismiss = onDismiss,
    ) {
        if (message.type != MessageType.TIMESTAMP) {
            OptionRow(
                icon = Icons.Rounded.AddReaction,
                label = stringResource(R.string.action_react_emoji),
                onClick = {
                    onDismiss()
                    onReact()
                },
            )
        }
        if (message.type == MessageType.TEXT || message.type == MessageType.TIMESTAMP) {
            OptionRow(
                icon = Icons.Rounded.Edit,
                label = stringResource(R.string.action_edit_message),
                onClick = {
                    onDismiss()
                    onEditText()
                },
            )
        }
        OptionRow(
            icon = Icons.Rounded.ArrowUpward,
            label = stringResource(R.string.action_move_up),
            enabled = canMoveUp,
            onClick = {
                onMoveUp()
                onDismiss()
            },
        )
        OptionRow(
            icon = Icons.Rounded.ArrowDownward,
            label = stringResource(R.string.action_move_down),
            enabled = canMoveDown,
            onClick = {
                onMoveDown()
                onDismiss()
            },
        )
        OptionRow(
            icon = Icons.Rounded.DeleteOutline,
            label = stringResource(R.string.action_delete),
            tint = DangerRed,
            onClick = {
                onDelete()
                onDismiss()
            },
        )
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun OptionRow(
    icon: ImageVector,
    label: String,
    tint: Color = TextPrimary,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) tint else tint.copy(alpha = 0.35f),
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            color = if (enabled) tint else tint.copy(alpha = 0.35f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
fun EditMessageTextDialog(
    initialText: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember(initialText) { mutableStateOf(initialText) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSheetBg,
        titleContentColor = TextPrimary,
        textContentColor = TextPrimary,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = stringResource(R.string.action_edit_message),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                StudioInputField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = stringResource(R.string.hint_text_message),
                )
            }
        },
        confirmButton = {
            LiquidGlassPillButton(
                onClick = {
                    if (text.isNotBlank()) {
                        onSave(text)
                    }
                    onDismiss()
                },
                isActive = true,
                visualHeight = 36.dp,
                cornerRadius = 12.dp,
                horizontalPadding = 16.dp,
            ) {
                Text(
                    text = stringResource(R.string.action_save),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            LiquidGlassPillButton(
                onClick = onDismiss,
                visualHeight = 36.dp,
                cornerRadius = 12.dp,
                horizontalPadding = 14.dp,
            ) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = TextMuted,
                    fontSize = 13.sp,
                )
            }
        },
    )
}
