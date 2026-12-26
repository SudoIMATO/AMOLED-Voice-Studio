package com.example.ui.sheets

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Image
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AvatarPreset
import com.example.model.SpeakerProfile
import com.example.model.SpeakerSide
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.PresetAvatarGraphic
import com.example.ui.components.SpeakerAvatar
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun ChatSheet(
    activeSpeaker: SpeakerSide,
    profiles: Map<SpeakerSide, SpeakerProfile>,
    showSeenReceipt: Boolean,
    onShowSeenReceiptChange: (Boolean) -> Unit,
    onAddTimestamp: (String) -> Unit,
    onUpdateProfile: (SpeakerProfile) -> Unit,
    onImportAvatarUri: (SpeakerSide, android.net.Uri) -> Unit,
    onDismiss: () -> Unit,
) {
    var timestampText by remember { mutableStateOf("NOV 20, 12:28 PM") }
    var editingSide by remember { mutableStateOf(activeSpeaker) }

    val editedProfile = profiles[editingSide] ?: SpeakerProfile(
        side = editingSide,
        displayName = if (editingSide == SpeakerSide.A) "maya" else "you",
        username = if (editingSide == SpeakerSide.A) "@maya.wav" else "@studio",
        avatarPreset = if (editingSide == SpeakerSide.A) AvatarPreset.ECLIPSE else AvatarPreset.MONOLITH,
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onImportAvatarUri(editingSide, uri)
        }
    }

    StudioModalSheet(
        title = stringResource(R.string.sheet_chat_title),
        onDismiss = onDismiss,
    ) {
        // Centered Timestamp insert
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetSectionLabel(stringResource(R.string.label_add_timestamp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StudioInputField(
                    value = timestampText,
                    onValueChange = { timestampText = it },
                    placeholder = stringResource(R.string.hint_timestamp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_timestamp_input"),
                )
                LiquidGlassPillButton(
                    onClick = {
                        if (timestampText.isNotBlank()) {
                            onAddTimestamp(timestampText)
                        }
                    },
                    enabled = timestampText.isNotBlank(),
                    visualHeight = 44.dp,
                    cornerRadius = 14.dp,
                    horizontalPadding = 14.dp,
                    modifier = Modifier.testTag("chat_insert_timestamp_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_insert),
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        // Profile & Avatar Editor
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SheetSectionLabel(stringResource(R.string.label_profile_avatar))

            StudioSegmentedRow(
                options = listOf(
                    SpeakerSide.A to stringResource(R.string.speaker_a),
                    SpeakerSide.B to stringResource(R.string.speaker_b),
                ),
                selected = editingSide,
                onSelect = { editingSide = it },
            )

            // Current avatar preview + Upload button (zero-permission Android Photo Picker)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpeakerAvatar(
                    profile = editedProfile,
                    size = 44.dp,
                    showStoryRing = editedProfile.showStoryRing && editingSide == SpeakerSide.A,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = editedProfile.displayName.ifBlank { "—" },
                        color = TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = editedProfile.username.ifBlank { "—" },
                        color = TextMuted,
                        fontSize = 11.5.sp,
                    )
                }
                LiquidGlassPillButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    visualHeight = 36.dp,
                    cornerRadius = 12.dp,
                    horizontalPadding = 12.dp,
                    modifier = Modifier.testTag("chat_upload_avatar_button"),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Image,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_upload_avatar),
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            // Display Name & Username fields
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.label_display_name),
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                    StudioInputField(
                        value = editedProfile.displayName,
                        onValueChange = { onUpdateProfile(editedProfile.copy(displayName = it)) },
                        placeholder = "maya",
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.label_username),
                        color = TextMuted,
                        fontSize = 11.sp,
                    )
                    StudioInputField(
                        value = editedProfile.username,
                        onValueChange = { onUpdateProfile(editedProfile.copy(username = it)) },
                        placeholder = "@maya.wav",
                    )
                }
            }

            // 4 built-in minimalist avatar presets
            Text(
                text = stringResource(R.string.label_avatar_preset),
                color = TextMuted,
                fontSize = 11.sp,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AvatarPreset.entries.forEach { preset ->
                    val isSelected = editedProfile.avatarImagePath == null && editedProfile.avatarPreset == preset
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioSurfaceElevated)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) Color.White else StudioBorder,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable {
                                onUpdateProfile(
                                    editedProfile.copy(
                                        avatarPreset = preset,
                                        avatarImagePath = null,
                                    ),
                                )
                            }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(androidx.compose.foundation.shape.CircleShape),
                        ) {
                            PresetAvatarGraphic(
                                preset = preset,
                                displayName = editedProfile.displayName,
                                innerSize = 30.dp,
                            )
                        }
                        Text(
                            text = preset.label,
                            color = if (isSelected) TextPrimary else TextMuted,
                            fontSize = 10.sp,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Story ring toggle (relevant for header speaker A)
            if (editingSide == SpeakerSide.A) {
                StudioToggleRow(
                    title = stringResource(R.string.label_story_ring),
                    checked = editedProfile.showStoryRing,
                    onCheckedChange = { onUpdateProfile(editedProfile.copy(showStoryRing = it)) },
                )
            }

            StudioToggleRow(
                title = stringResource(R.string.label_show_bubble_avatar),
                checked = editedProfile.showAvatarBesideBubbles,
                onCheckedChange = { onUpdateProfile(editedProfile.copy(showAvatarBesideBubbles = it)) },
            )

            StudioToggleRow(
                title = stringResource(R.string.label_show_seen_receipt),
                checked = showSeenReceipt,
                onCheckedChange = onShowSeenReceiptChange,
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
fun StudioInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (value.isEmpty()) {
            Text(
                text = placeholder,
                color = TextMuted,
                fontSize = 13.sp,
                maxLines = 1,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(
                color = TextPrimary,
                fontSize = 13.sp,
            ),
            cursorBrush = SolidColor(Color.White),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}
