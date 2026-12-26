package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.ActiveSheet
import com.example.model.AvatarPreset
import com.example.model.CanvasMode
import com.example.model.MessageType
import com.example.model.SOLO_AUDIO_KEY
import com.example.model.SpeakerProfile
import com.example.model.SpeakerSide
import com.example.model.StudioMessage
import com.example.ui.components.CreatorShowcaseOverlay
import com.example.ui.components.DmHeader
import com.example.ui.components.LiquidGlassPillButton
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.MessageItemRow
import com.example.ui.components.StartupSplashOverlay
import com.example.ui.components.StudioBottomDock
import com.example.ui.components.TutorialOverlay
import com.example.ui.components.VoiceNotePill
import com.example.ui.sheets.AudioSheet
import com.example.ui.sheets.ChatSheet
import com.example.ui.sheets.EditMessageTextDialog
import com.example.ui.sheets.EmojiReactionSheet
import com.example.ui.sheets.MessageOptionsSheet
import com.example.ui.sheets.SendPhotoSheet
import com.example.ui.sheets.StyleSheet
import com.example.ui.sheets.UpdateAvailableDialog
import com.example.ui.theme.AmoledBlack
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

@Composable
fun StudioScreen(
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier,
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val profiles by viewModel.profiles.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()
    val recorderState by viewModel.recorderState.collectAsStateWithLifecycle()
    val activeSheet by viewModel.activeSheet.collectAsStateWithLifecycle()
    val activeSpeaker by viewModel.activeSpeaker.collectAsStateWithLifecycle()
    val isCleanMode by viewModel.isCleanMode.collectAsStateWithLifecycle()
    val showCleanExitPill by viewModel.showCleanExitPill.collectAsStateWithLifecycle()
    val isImportingAudio by viewModel.isImportingAudio.collectAsStateWithLifecycle()
    val showSplash by viewModel.showSplash.collectAsStateWithLifecycle()
    val showTutorial by viewModel.showTutorial.collectAsStateWithLifecycle()
    val creatorProfile by viewModel.creatorProfile.collectAsStateWithLifecycle()
    val showCreatorShowcase by viewModel.showCreatorShowcase.collectAsStateWithLifecycle()
    val availableUpdate by viewModel.availableUpdate.collectAsStateWithLifecycle()
    val isCheckingUpdate by viewModel.isCheckingUpdate.collectAsStateWithLifecycle()
    val updateDownloadState by viewModel.updateDownloadState.collectAsStateWithLifecycle()

    val profileA = profiles[SpeakerSide.A] ?: SpeakerProfile(
        side = SpeakerSide.A,
        displayName = "maya",
        username = "@maya.wav",
        avatarPreset = AvatarPreset.ECLIPSE,
        showStoryRing = true,
        showAvatarBesideBubbles = true,
    )
    val profileB = profiles[SpeakerSide.B] ?: SpeakerProfile(
        side = SpeakerSide.B,
        displayName = "you",
        username = "@studio",
        avatarPreset = AvatarPreset.MONOLITH,
        showStoryRing = false,
        showAvatarBesideBubbles = false,
    )

    var optionsMessage by remember { mutableStateOf<StudioMessage?>(null) }
    var editingMessage by remember { mutableStateOf<StudioMessage?>(null) }
    var reactingMessage by remember { mutableStateOf<StudioMessage?>(null) }
    var toastBanner by remember { mutableStateOf<String?>(null) }

    val savedToastStr = stringResource(R.string.recording_saved)
    val demoToastStr = stringResource(R.string.demo_inserted)
    val avatarToastStr = stringResource(R.string.avatar_updated)
    val micDeniedStr = stringResource(R.string.mic_permission_denied)
    val importFailedStr = stringResource(R.string.audio_import_failed)
    val photoFailedStr = stringResource(R.string.photo_import_failed)
    val updateUpToDateStr = stringResource(R.string.update_up_to_date, com.example.BuildConfig.VERSION_NAME)
    val updateFailedStr = stringResource(R.string.update_check_failed)

    LaunchedEffect(viewModel) {
        viewModel.toastMessage.collect { msg ->
            toastBanner = msg
        }
    }

    LaunchedEffect(toastBanner) {
        if (toastBanner != null) {
            delay(2_200L)
            toastBanner = null
        }
    }

    BackHandler(enabled = isCleanMode) {
        viewModel.exitCleanMode()
    }

    BackHandler(enabled = !isCleanMode && activeSheet != ActiveSheet.NONE) {
        viewModel.closeSheet()
    }

    val exitPillAlpha by animateFloatAsState(
        targetValue = if (showCleanExitPill) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "clean_exit_pill_alpha",
    )

    // Precompute the last Person B message index for automatic "Seen" receipt
    val lastSpeakerBIndex = remember(messages) {
        messages.indexOfLast {
            it.speaker == SpeakerSide.B && it.type != MessageType.TIMESTAMP
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty() && settings.canvasMode == CanvasMode.DM) {
            val lastIdx = messages.lastIndex
            if (listState.firstVisibleItemIndex < lastIdx) {
                listState.animateScrollToItem(lastIdx)
            }
        }
    }

    val cleanCanvasDesc = stringResource(R.string.cd_clean_canvas)

    // Pure #000000 AMOLED canvas across the entire screen
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AmoledBlack)
            .then(
                if (isCleanMode) {
                    // Observe ANY touch on canvas without consuming Voice Note Play/Scrub gestures
                    Modifier
                        .semantics { contentDescription = cleanCanvasDesc }
                        .pointerInput(isCleanMode) {
                            awaitEachGesture {
                                awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Initial,
                                )
                                viewModel.revealCleanExitPill()
                            }
                        }
                } else {
                    Modifier
                },
            ),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            when (settings.canvasMode) {
                CanvasMode.DM -> {
                    DmHeader(
                        profile = profileA,
                        onBackClick = {},
                        onCallClick = {},
                        onVideoClick = {},
                    )

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .background(AmoledBlack)
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 20.dp,
                            bottom = if (isCleanMode) 90.dp else 88.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.Bottom),
                    ) {
                        itemsIndexed(
                            items = messages,
                            key = { _, item -> item.id },
                        ) { index, message ->
                            val speakerProfile = if (message.speaker == SpeakerSide.A) profileA else profileB
                            MessageItemRow(
                                message = message,
                                speakerProfile = speakerProfile,
                                settings = settings,
                                playbackState = playbackState,
                                showSeenReceipt = settings.showSeenReceipt && index == lastSpeakerBIndex,
                                isCleanMode = isCleanMode,
                                onTapCycleReaction = {
                                    if (!isCleanMode) {
                                        reactingMessage = message
                                    } else {
                                        viewModel.revealCleanExitPill()
                                    }
                                },
                                onLongPressActions = { optionsMessage = message },
                                onTogglePlay = { key, path, dur ->
                                    viewModel.togglePlayPause(key, path, dur)
                                },
                                onScrubStart = { key, path, dur, frac ->
                                    viewModel.startScrub(key, path, dur, frac)
                                },
                                onScrubChange = { frac -> viewModel.updateScrub(frac) },
                                onScrubEnd = { frac -> viewModel.commitScrub(frac) },
                                onCycleSpeed = { viewModel.cyclePlaybackSpeed() },
                            )
                        }
                    }
                }

                CanvasMode.SOLO -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(AmoledBlack)
                            .statusBarsPadding()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val soloWidth = (maxWidth * settings.pillWidthFraction).coerceAtMost(maxWidth)
                        val isSoloActive = playbackState.activeKey == SOLO_AUDIO_KEY
                        val soloPlaying = isSoloActive && playbackState.isPlaying
                        val soloScrubbing = isSoloActive && playbackState.isScrubbing
                        val soloPos = if (isSoloActive) playbackState.positionMs else 0L
                        val soloProg = if (isSoloActive) playbackState.progress else 0f
                        val soloDur = if (isSoloActive && playbackState.durationMs > 0L) {
                            playbackState.durationMs
                        } else {
                            settings.soloDurationMs
                        }

                        if (settings.soloAudioPath.isBlank()) {
                            Text(
                                text = stringResource(R.string.solo_empty_hint),
                                color = TextMuted,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            )
                        } else {
                            VoiceNotePill(
                                peaks = settings.soloPeaks,
                                durationMs = soloDur,
                                positionMs = soloPos,
                                progress = soloProg,
                                isPlaying = soloPlaying,
                                isScrubbing = soloScrubbing,
                                timerDisplay = settings.timerDisplay,
                                playbackSpeed = settings.playbackSpeed,
                                fillColor = Color(settings.fillColorArgb),
                                edgeColor = Color(settings.edgeColorArgb),
                                edgeWidthDp = settings.edgeWidthDp.dp,
                                onTogglePlay = {
                                    viewModel.togglePlayPause(
                                        SOLO_AUDIO_KEY,
                                        settings.soloAudioPath,
                                        soloDur,
                                    )
                                },
                                onScrubStart = { frac ->
                                    viewModel.startScrub(
                                        SOLO_AUDIO_KEY,
                                        settings.soloAudioPath,
                                        soloDur,
                                        frac,
                                    )
                                },
                                onScrubChange = { frac -> viewModel.updateScrub(frac) },
                                onScrubEnd = { frac -> viewModel.commitScrub(frac) },
                                onCycleSpeed = { viewModel.cyclePlaybackSpeed() },
                                modifier = Modifier.width(soloWidth),
                                pillTag = "solo_voice_note_pill",
                            )
                        }
                    }
                }
            }
        }

        // Instagram-style bottom message bar integrating Style, Chat, Audio, and Clean Mode
        AnimatedVisibility(
            visible = !isCleanMode,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            StudioBottomDock(
                activeSheet = activeSheet,
                activeSpeaker = activeSpeaker,
                onActiveSpeakerChange = viewModel::setActiveSpeaker,
                onSelectSheet = { viewModel.openSheet(it) },
                onSendMessage = { text -> viewModel.addTextMessage(text) },
                onEnterCleanMode = { viewModel.openCreatorShowcase() },
            )
        }

        // Clean Record Mode centered floating Exit pill with 2s auto-fade
        if (isCleanMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 32.dp)
                    .graphicsLayer { alpha = exitPillAlpha },
            ) {
                LiquidGlassPillButton(
                    onClick = {
                        if (showCleanExitPill) {
                            viewModel.exitCleanMode()
                        } else {
                            viewModel.revealCleanExitPill()
                        }
                    },
                    isActive = true,
                    visualHeight = 44.dp,
                    cornerRadius = 22.dp,
                    horizontalPadding = 18.dp,
                    modifier = Modifier.testTag("exit_clean_mode_pill"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.clean_mode_exit),
                            color = TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Subtle floating confirmation toast (hidden during Clean Record Mode)
        AnimatedVisibility(
            visible = !isCleanMode && toastBanner != null,
            enter = fadeIn(tween(160)),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 100.dp),
        ) {
            LiquidGlassSurface(
                shape = RoundedCornerShape(18.dp),
                cornerRadiusDp = 18.dp,
                isActive = false,
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { toastBanner = null },
                    ),
            ) {
                Text(
                    text = toastBanner.orEmpty(),
                    color = TextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                )
            }
        }

        // First-launch / replayable animated tutorial overlay
        AnimatedVisibility(
            visible = !showSplash && showTutorial,
            enter = fadeIn(tween(320)),
            exit = fadeOut(tween(280)),
            modifier = Modifier.fillMaxSize(),
        ) {
            TutorialOverlay(onFinish = viewModel::completeTutorial)
        }

        // Creator Showcase overlay opened from the Camera icon (@imato_san)
        AnimatedVisibility(
            visible = showCreatorShowcase,
            enter = fadeIn(tween(260)) + scaleIn(initialScale = 0.94f, animationSpec = tween(320)),
            exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.96f, animationSpec = tween(220)),
            modifier = Modifier.fillMaxSize(),
        ) {
            CreatorShowcaseOverlay(
                profile = creatorProfile,
                onDismiss = viewModel::closeCreatorShowcase,
            )
        }

        // Startup animation overlay with "made by IMATO"
        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(420)),
            modifier = Modifier.fillMaxSize(),
        ) {
            StartupSplashOverlay(onFinished = viewModel::dismissSplash)
        }
    }

    // Modal bottom sheets
    when (activeSheet) {
        ActiveSheet.STYLE -> {
            StyleSheet(
                settings = settings,
                onCanvasModeChange = viewModel::setCanvasMode,
                onEnterCleanMode = viewModel::enterCleanMode,
                onApplyPreset = viewModel::applyStylePreset,
                onPillWidthChange = viewModel::setPillWidthFraction,
                onEdgeWidthChange = viewModel::setEdgeWidthDp,
                onEdgeColorChange = viewModel::setEdgeColor,
                onFillColorChange = viewModel::setFillColor,
                onAmoledTextBubblesChange = viewModel::setAmoledTextBubbles,
                onTimerDisplayChange = viewModel::setTimerDisplay,
                onWatchTutorial = viewModel::replayTutorial,
                isCheckingUpdate = isCheckingUpdate,
                onCheckForUpdates = {
                    viewModel.checkForUpdates(
                        manual = true,
                        upToDateMessage = updateUpToDateStr,
                        errorMessage = updateFailedStr,
                    )
                },
                onDismiss = viewModel::closeSheet,
            )
        }

        ActiveSheet.CHAT -> {
            ChatSheet(
                activeSpeaker = activeSpeaker,
                profiles = profiles,
                showSeenReceipt = settings.showSeenReceipt,
                onShowSeenReceiptChange = viewModel::setShowSeenReceipt,
                onAddTimestamp = viewModel::addTimestamp,
                onUpdateProfile = viewModel::updateProfile,
                onImportAvatarUri = { side, uri ->
                    viewModel.importAvatar(side, uri, avatarToastStr)
                },
                onDismiss = viewModel::closeSheet,
            )
        }

        ActiveSheet.AUDIO -> {
            AudioSheet(
                canvasMode = settings.canvasMode,
                activeSpeaker = activeSpeaker,
                onActiveSpeakerChange = viewModel::setActiveSpeaker,
                recorderState = recorderState,
                playbackSpeed = settings.playbackSpeed,
                isImportingAudio = isImportingAudio,
                onStartRecording = viewModel::startRecording,
                onStopRecording = viewModel::stopRecording,
                onCancelRecording = viewModel::cancelRecording,
                onSaveRecording = { viewModel.saveRecording(savedToastStr) },
                onImportAudioUri = { uri ->
                    viewModel.importAudioFile(uri, savedToastStr, importFailedStr)
                },
                onInsertDemoClip = { viewModel.insertDemoClip(demoToastStr) },
                onPlaybackSpeedChange = viewModel::setPlaybackSpeed,
                onPermissionDenied = { viewModel.emitToast(micDeniedStr) },
                onDismiss = viewModel::closeSheet,
            )
        }

        ActiveSheet.PHOTO -> {
            SendPhotoSheet(
                canvasMode = settings.canvasMode,
                activeSpeaker = activeSpeaker,
                profiles = profiles,
                onActiveSpeakerChange = viewModel::setActiveSpeaker,
                onSendGalleryPhoto = { uri -> viewModel.addGalleryImage(uri, photoFailedStr) },
                onDismiss = viewModel::closeSheet,
            )
        }

        ActiveSheet.NONE -> Unit
    }

    // Long-press message options sheet
    optionsMessage?.let { target ->
        val idx = messages.indexOfFirst { it.id == target.id }
        MessageOptionsSheet(
            message = target,
            canMoveUp = idx > 0,
            canMoveDown = idx in 0 until messages.lastIndex,
            onReact = { reactingMessage = target },
            onEditText = { editingMessage = target },
            onMoveUp = { viewModel.moveMessageUp(target) },
            onMoveDown = { viewModel.moveMessageDown(target) },
            onDelete = { viewModel.deleteMessage(target) },
            onDismiss = { optionsMessage = null },
        )
    }

    // Full emoji reaction picker sheet (quick bar + 160+ emojis + full keyboard input)
    reactingMessage?.let { target ->
        EmojiReactionSheet(
            currentReaction = target.reaction,
            onSelectReaction = { emoji -> viewModel.setReaction(target, emoji) },
            onDismiss = { reactingMessage = null },
        )
    }

    // Edit text dialog
    editingMessage?.let { target ->
        EditMessageTextDialog(
            initialText = target.text,
            onSave = { newText -> viewModel.editMessageText(target, newText) },
            onDismiss = { editingMessage = null },
        )
    }

    // App update available dialog with direct in-app APK download & installer launch
    if (!showSplash && !showTutorial) {
        availableUpdate?.let { update ->
            UpdateAvailableDialog(
                updateInfo = update,
                downloadState = updateDownloadState,
                onStartDownload = viewModel::startUpdateDownload,
                onCancelDownload = viewModel::cancelUpdateDownload,
                onInstallReadyApk = viewModel::installDownloadedApk,
                onDismiss = viewModel::dismissUpdateDialog,
            )
        }
    }
}
