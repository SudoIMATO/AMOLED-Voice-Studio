package com.example.ui.sheets

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AvatarPreset
import com.example.model.CanvasMode
import com.example.model.SpeakerProfile
import com.example.model.SpeakerSide
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.SpeakerAvatar
import com.example.ui.theme.InstagramBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

/**
 * Compact modal sheet opened by the Gallery icon so the user can clearly choose
 * Person 1 or Person 2 before picking a photo from the device gallery.
 */
@Composable
fun SendPhotoSheet(
    canvasMode: CanvasMode,
    activeSpeaker: SpeakerSide,
    profiles: Map<SpeakerSide, SpeakerProfile>,
    onActiveSpeakerChange: (SpeakerSide) -> Unit,
    onSendGalleryPhoto: (Uri) -> Unit,
    onDismiss: () -> Unit,
) {
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onSendGalleryPhoto(uri)
            onDismiss()
        }
    }

    val selectedProfile = profiles[activeSpeaker] ?: SpeakerProfile(
        side = activeSpeaker,
        displayName = if (activeSpeaker == SpeakerSide.A) "maya" else "you",
        username = if (activeSpeaker == SpeakerSide.A) "@maya.wav" else "@studio",
        avatarPreset = if (activeSpeaker == SpeakerSide.A) AvatarPreset.ECLIPSE else AvatarPreset.MONOLITH,
    )

    StudioModalSheet(
        title = stringResource(R.string.sheet_photo_title),
        onDismiss = onDismiss,
    ) {
        if (canvasMode == CanvasMode.SOLO) {
            Text(
                text = stringResource(R.string.photo_solo_hint),
                color = TextMuted,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SheetSectionLabel(stringResource(R.string.send_as_label))
                StudioSegmentedRow(
                    options = listOf(
                        SpeakerSide.A to stringResource(R.string.person_1),
                        SpeakerSide.B to stringResource(R.string.person_2),
                    ),
                    selected = activeSpeaker,
                    onSelect = onActiveSpeakerChange,
                    modifier = Modifier.testTag("photo_speaker_selector"),
                )
            }

            // Live preview of who will send the photo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioSurfaceElevated)
                    .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SpeakerAvatar(
                    profile = selectedProfile,
                    size = 40.dp,
                    showStoryRing = selectedProfile.showStoryRing && activeSpeaker == SpeakerSide.A,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedProfile.displayName.ifBlank {
                            if (activeSpeaker == SpeakerSide.A) {
                                stringResource(R.string.person_1)
                            } else {
                                stringResource(R.string.person_2)
                            }
                        },
                        color = TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.photo_sender_hint),
                        color = TextMuted,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                    )
                }
            }

            LiquidGlassPillButton(
                onClick = {
                    galleryPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                    )
                },
                isActive = true,
                visualHeight = 48.dp,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("choose_gallery_photo_button"),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Image,
                        contentDescription = null,
                        tint = InstagramBlue,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.action_choose_photo),
                        color = TextPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}
