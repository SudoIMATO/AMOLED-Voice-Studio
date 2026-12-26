package com.example.ui.sheets

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.CanvasMode
import com.example.model.PlaybackSpeeds
import com.example.model.RecorderState
import com.example.model.SpeakerSide
import com.example.model.formatTimerMs
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.theme.DangerRed
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TabularTimerStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

@Composable
fun AudioSheet(
    canvasMode: CanvasMode,
    activeSpeaker: SpeakerSide,
    onActiveSpeakerChange: (SpeakerSide) -> Unit,
    recorderState: RecorderState,
    playbackSpeed: Float,
    isImportingAudio: Boolean,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onSaveRecording: () -> Unit,
    onImportAudioUri: (android.net.Uri) -> Unit,
    onInsertDemoClip: () -> Unit,
    onPlaybackSpeedChange: (Float) -> Unit,
    onPermissionDenied: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onStartRecording()
        } else {
            onPermissionDenied()
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportAudioUri(uri)
        }
    }

    StudioModalSheet(
        title = stringResource(R.string.sheet_audio_title),
        onDismiss = onDismiss,
    ) {
        if (canvasMode == CanvasMode.SOLO) {
            Text(
                text = stringResource(R.string.solo_audio_hint),
                color = TextMuted,
                fontSize = 12.sp,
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
                    modifier = Modifier.testTag("audio_speaker_selector"),
                )
            }
        }

        // Live Microphone Recorder card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(StudioSurfaceElevated)
                .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    recorderState.isRecording -> DangerRed
                                    recorderState.hasPendingRecording -> Color.White
                                    else -> TextMuted
                                },
                            ),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when {
                            recorderState.isRecording -> stringResource(R.string.recording_in_progress)
                            recorderState.hasPendingRecording -> stringResource(R.string.recording_ready_to_save)
                            else -> stringResource(R.string.label_mic_recorder)
                        },
                        color = TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = formatTimerMs(recorderState.elapsedMs),
                    style = TabularTimerStyle,
                )
            }

            // Live scrolling white waveform preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (recorderState.livePeaks.isEmpty()) {
                    Text(
                        text = stringResource(R.string.recording_idle_hint),
                        color = TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                } else {
                    LiveRecorderWaveform(
                        peaks = recorderState.livePeaks,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(30.dp),
                    )
                }
            }

            // Recorder Controls
            when {
                recorderState.isRecording -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiquidGlassPillButton(
                            onClick = onCancelRecording,
                            visualHeight = 40.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recorder_cancel_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                color = TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        LiquidGlassPillButton(
                            onClick = onStopRecording,
                            isActive = true,
                            visualHeight = 40.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recorder_stop_button"),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Stop,
                                    contentDescription = null,
                                    tint = DangerRed,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_stop_recording),
                                    color = TextPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                        LiquidGlassPillButton(
                            onClick = onSaveRecording,
                            isActive = true,
                            visualHeight = 40.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .weight(1.1f)
                                .testTag("recorder_save_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_save_note),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                recorderState.hasPendingRecording -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiquidGlassPillButton(
                            onClick = onCancelRecording,
                            visualHeight = 42.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("recorder_cancel_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_cancel),
                                color = TextMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        LiquidGlassPillButton(
                            onClick = onSaveRecording,
                            isActive = true,
                            visualHeight = 42.dp,
                            cornerRadius = 14.dp,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("recorder_save_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.action_save_note),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                else -> {
                    LiquidGlassPillButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onStartRecording()
                            } else {
                                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        isActive = true,
                        visualHeight = 44.dp,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recorder_start_button"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.action_start_recording),
                                color = TextPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        // Import Audio File (.mp3, .wav, .m4a, .ogg)
        LiquidGlassPillButton(
            onClick = {
                audioPickerLauncher.launch(
                    arrayOf(
                        "audio/*",
                        "audio/mpeg",
                        "audio/wav",
                        "audio/x-wav",
                        "audio/mp4",
                        "audio/m4a",
                        "audio/ogg",
                        "application/ogg",
                    ),
                )
            },
            enabled = !isImportingAudio,
            visualHeight = 46.dp,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("import_audio_button"),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isImportingAudio) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_import_audio),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Insert 0:20 Demo Clip
        LiquidGlassPillButton(
            onClick = onInsertDemoClip,
            visualHeight = 46.dp,
            cornerRadius = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("insert_demo_button"),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.action_insert_demo),
                    color = TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // Playback Speed selector (1x / 1.5x / 2x)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetSectionLabel(stringResource(R.string.label_playback_speed))
            StudioSegmentedRow(
                options = PlaybackSpeeds.values.map { it to PlaybackSpeeds.format(it) },
                selected = PlaybackSpeeds.values.minByOrNull { kotlin.math.abs(it - playbackSpeed) } ?: 1f,
                onSelect = onPlaybackSpeedChange,
                modifier = Modifier.testTag("playback_speed_selector"),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun LiveRecorderWaveform(
    peaks: List<Float>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val barWidth = 2.8.dp.toPx()
        val gap = 3.dp.toPx()
        val maxBars = ((size.width + gap) / (barWidth + gap)).toInt().coerceAtLeast(1)
        val visible = if (peaks.size > maxBars) peaks.takeLast(maxBars) else peaks
        val centerY = size.height / 2f
        val minH = barWidth
        val maxH = size.height
        val cornerR = barWidth / 2f

        var x = size.width - visible.size * barWidth - (visible.size - 1).coerceAtLeast(0) * gap
        visible.forEach { amp ->
            val clamped = amp.coerceIn(0f, 1f)
            val h = if (clamped <= 0.02f) {
                minH
            } else {
                (minH + (maxH - minH) * clamped).coerceAtMost(size.height)
            }
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(x, centerY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(cornerR, cornerR),
            )
            x += barWidth + gap
        }
    }
}
