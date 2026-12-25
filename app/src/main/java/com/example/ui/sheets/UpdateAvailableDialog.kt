package com.example.ui.sheets

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.AppUpdateDownloader
import com.example.data.AppUpdateInfo
import com.example.data.UpdateDownloadState
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.theme.DangerRed
import com.example.ui.theme.InstagramBlue
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSheetBg
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TabularTimerStyle
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import java.io.File
import java.util.Locale

/**
 * Polished AMOLED modal shown when a newer GitHub release is detected.
 * Supports direct in-app APK downloading with live progress and launches the Android
 * installer automatically when ready (with browser fallback if no .apk asset exists).
 */
@Composable
fun UpdateAvailableDialog(
    updateInfo: AppUpdateInfo,
    downloadState: UpdateDownloadState,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallReadyApk: (File) -> Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var needsInstallPermissionHint by remember { mutableStateOf(false) }

    val isDownloading = downloadState is UpdateDownloadState.Downloading

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(dismissOnBackPress = !isDownloading, dismissOnClickOutside = !isDownloading),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("update_available_dialog")
                .clip(RoundedCornerShape(26.dp))
                .background(StudioSheetBg)
                .border(1.dp, StudioBorder, RoundedCornerShape(26.dp))
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Top status badge
            val badgeTint = when (downloadState) {
                is UpdateDownloadState.ReadyToInstall -> Color(0xFF34D399)
                is UpdateDownloadState.Failed -> DangerRed
                else -> InstagramBlue
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(badgeTint.copy(alpha = 0.16f))
                    .border(1.dp, badgeTint.copy(alpha = 0.45f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = when (downloadState) {
                        is UpdateDownloadState.ReadyToInstall -> Icons.Rounded.CheckCircle
                        is UpdateDownloadState.Failed -> Icons.Rounded.ErrorOutline
                        else -> Icons.Rounded.SystemUpdateAlt
                    },
                    contentDescription = null,
                    tint = badgeTint,
                    modifier = Modifier.size(26.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = when (downloadState) {
                        is UpdateDownloadState.Downloading -> stringResource(R.string.update_downloading)
                        is UpdateDownloadState.ReadyToInstall -> stringResource(R.string.update_ready_install)
                        else -> stringResource(R.string.update_available_title)
                    },
                    color = TextPrimary,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )

                // Version transition pill
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioSurfaceElevated)
                        .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "v${updateInfo.currentVersion}",
                        style = TabularTimerStyle.copy(color = TextMuted, fontSize = 12.sp),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = InstagramBlue,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "v${updateInfo.latestVersion}",
                        style = TabularTimerStyle.copy(
                            color = TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }

            // State body
            when (downloadState) {
                is UpdateDownloadState.Downloading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioSurfaceElevated)
                            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (downloadState.progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { downloadState.progress },
                                color = InstagramBlue,
                                trackColor = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = formatBytesMb(downloadState.downloadedBytes, downloadState.totalBytes),
                                    style = TabularTimerStyle.copy(color = TextMuted, fontSize = 11.5.sp),
                                )
                                Text(
                                    text = "${(downloadState.progress * 100).toInt()}%",
                                    style = TabularTimerStyle.copy(
                                        color = TextPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                        } else {
                            LinearProgressIndicator(
                                color = InstagramBlue,
                                trackColor = Color.White.copy(alpha = 0.12f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                            )
                            Text(
                                text = formatSingleMb(downloadState.downloadedBytes),
                                style = TabularTimerStyle.copy(color = TextMuted, fontSize = 11.5.sp),
                            )
                        }
                    }
                }

                is UpdateDownloadState.ReadyToInstall -> {
                    Text(
                        text = if (needsInstallPermissionHint) {
                            stringResource(R.string.update_allow_installs)
                        } else {
                            stringResource(R.string.update_ready_install)
                        },
                        color = if (needsInstallPermissionHint) TextPrimary else TextMuted,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                is UpdateDownloadState.Failed -> {
                    Text(
                        text = downloadState.reason,
                        color = DangerRed,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        textAlign = TextAlign.Center,
                    )
                }

                UpdateDownloadState.Idle -> {
                    if (updateInfo.releaseNotes.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 140.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioSurfaceElevated)
                                .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.update_notes_label),
                                color = TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = updateInfo.releaseNotes,
                                color = TextPrimary.copy(alpha = 0.88f),
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.update_available_desc),
                            color = TextMuted,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Action buttons
            when (downloadState) {
                is UpdateDownloadState.Downloading -> {
                    LiquidGlassPillButton(
                        onClick = onCancelDownload,
                        visualHeight = 46.dp,
                        cornerRadius = 15.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_cancel_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.action_cancel),
                            color = TextPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }

                is UpdateDownloadState.ReadyToInstall -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassPillButton(
                            onClick = onDismiss,
                            visualHeight = 46.dp,
                            cornerRadius = 15.dp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.update_later),
                                color = TextMuted,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        LiquidGlassPillButton(
                            onClick = {
                                val launched = onInstallReadyApk(downloadState.apkFile)
                                needsInstallPermissionHint = !launched
                            },
                            isActive = true,
                            visualHeight = 46.dp,
                            cornerRadius = 15.dp,
                            modifier = Modifier
                                .weight(1.35f)
                                .testTag("update_install_now_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.update_install_now),
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                is UpdateDownloadState.Failed -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassPillButton(
                            onClick = onDismiss,
                            visualHeight = 46.dp,
                            cornerRadius = 15.dp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(R.string.update_later),
                                color = TextMuted,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        LiquidGlassPillButton(
                            onClick = onStartDownload,
                            isActive = true,
                            visualHeight = 46.dp,
                            cornerRadius = 15.dp,
                            modifier = Modifier
                                .weight(1.35f)
                                .testTag("update_retry_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.update_retry),
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                UpdateDownloadState.Idle -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassPillButton(
                            onClick = onDismiss,
                            visualHeight = 46.dp,
                            cornerRadius = 15.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("update_later_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.update_later),
                                color = TextMuted,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        LiquidGlassPillButton(
                            onClick = {
                                if (updateInfo.hasDirectApk) {
                                    onStartDownload()
                                } else {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(updateInfo.releasePageUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    runCatching { context.startActivity(intent) }
                                    onDismiss()
                                }
                            },
                            isActive = true,
                            visualHeight = 46.dp,
                            cornerRadius = 15.dp,
                            modifier = Modifier
                                .weight(1.4f)
                                .testTag("update_download_button"),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdateAlt,
                                    contentDescription = null,
                                    tint = InstagramBlue,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (updateInfo.hasDirectApk) {
                                            R.string.update_download_cta
                                        } else {
                                            R.string.update_open_release_cta
                                        },
                                    ),
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatBytesMb(downloaded: Long, total: Long): String {
    val dMb = downloaded / (1024f * 1024f)
    val tMb = total / (1024f * 1024f)
    return String.format(Locale.US, "%.1f / %.1f MB", dMb, tMb)
}

private fun formatSingleMb(downloaded: Long): String {
    val dMb = downloaded / (1024f * 1024f)
    return String.format(Locale.US, "%.1f MB", dMb)
}
