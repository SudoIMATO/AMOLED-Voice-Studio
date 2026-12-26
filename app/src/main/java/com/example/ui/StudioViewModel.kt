package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioPlaybackEngine
import com.example.audio.AudioRecorderEngine
import com.example.data.AppUpdateChecker
import com.example.data.AppUpdateDownloader
import com.example.data.AppUpdateInfo
import com.example.data.CreatorProfileFetcher
import com.example.data.StudioDatabase
import com.example.data.StudioPreferences
import com.example.data.StudioRepository
import com.example.data.UpdateCheckResult
import com.example.data.UpdateDownloadState
import java.io.File
import com.example.model.ActiveSheet
import com.example.model.AvatarPreset
import com.example.model.CanvasMode
import com.example.model.CreatorProfileInfo
import com.example.model.PillStylePreset
import com.example.model.PlaybackSpeeds
import com.example.model.PlaybackState
import com.example.model.ReactionCycle
import com.example.model.RecorderState
import com.example.model.SOLO_AUDIO_KEY
import com.example.model.SpeakerProfile
import com.example.model.SpeakerSide
import com.example.model.StudioMessage
import com.example.model.StudioSettings
import com.example.model.TimerDisplay
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val database = StudioDatabase.getInstance(application)
    private val preferences = StudioPreferences(application)
    private val repository = StudioRepository(application, database.studioDao(), preferences)
    private val playbackEngine = AudioPlaybackEngine(application, viewModelScope)
    private val recorderEngine = AudioRecorderEngine(application, viewModelScope)

    val settings: StateFlow<StudioSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = StudioSettings(),
    )

    val messages: StateFlow<List<StudioMessage>> = repository.messagesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList(),
    )

    val profiles: StateFlow<Map<SpeakerSide, SpeakerProfile>> = repository.profilesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = mapOf(
            SpeakerSide.A to SpeakerProfile(
                side = SpeakerSide.A,
                displayName = "maya",
                username = "@maya.wav",
                avatarPreset = AvatarPreset.ECLIPSE,
                showStoryRing = true,
                showAvatarBesideBubbles = true,
            ),
            SpeakerSide.B to SpeakerProfile(
                side = SpeakerSide.B,
                displayName = "you",
                username = "@studio",
                avatarPreset = AvatarPreset.MONOLITH,
                showStoryRing = false,
                showAvatarBesideBubbles = false,
            ),
        ),
    )

    val playbackState: StateFlow<PlaybackState> = playbackEngine.playbackState
    val recorderState: StateFlow<RecorderState> = recorderEngine.recorderState

    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    val activeSheet: StateFlow<ActiveSheet> = _activeSheet.asStateFlow()

    private val _activeSpeaker = MutableStateFlow(SpeakerSide.A)
    val activeSpeaker: StateFlow<SpeakerSide> = _activeSpeaker.asStateFlow()

    private val _isCleanMode = MutableStateFlow(false)
    val isCleanMode: StateFlow<Boolean> = _isCleanMode.asStateFlow()

    private val _showCleanExitPill = MutableStateFlow(true)
    val showCleanExitPill: StateFlow<Boolean> = _showCleanExitPill.asStateFlow()

    private val _isImportingAudio = MutableStateFlow(false)
    val isImportingAudio: StateFlow<Boolean> = _isImportingAudio.asStateFlow()

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _showSplash = MutableStateFlow(true)
    val showSplash: StateFlow<Boolean> = _showSplash.asStateFlow()

    private val _showTutorial = MutableStateFlow(false)
    val showTutorial: StateFlow<Boolean> = _showTutorial.asStateFlow()

    val creatorProfile: StateFlow<CreatorProfileInfo> = preferences.creatorProfileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = CreatorProfileInfo(),
    )

    private val _showCreatorShowcase = MutableStateFlow(false)
    val showCreatorShowcase: StateFlow<Boolean> = _showCreatorShowcase.asStateFlow()

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    private val _isCheckingUpdate = MutableStateFlow(false)
    val isCheckingUpdate: StateFlow<Boolean> = _isCheckingUpdate.asStateFlow()

    private val _updateDownloadState = MutableStateFlow<UpdateDownloadState>(UpdateDownloadState.Idle)
    val updateDownloadState: StateFlow<UpdateDownloadState> = _updateDownloadState.asStateFlow()

    private var hasCompletedTutorialCache: Boolean? = null
    private var cleanFadeJob: Job? = null
    private var creatorRefreshJob: Job? = null
    private var updateCheckJob: Job? = null
    private var updateDownloadJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            hasCompletedTutorialCache = repository.hasCompletedTutorialFlow.first()
        }
        viewModelScope.launch {
            settings.collectLatest { s ->
                playbackEngine.setPlaybackSpeed(s.playbackSpeed)
            }
        }
        refreshCreatorProfile(force = false)
        checkForUpdates(manual = false)
    }

    // --- App Updates (GitHub Releases) ---

    fun checkForUpdates(
        manual: Boolean,
        upToDateMessage: String = "",
        errorMessage: String = "",
    ) {
        if (updateCheckJob?.isActive == true) return
        updateCheckJob = viewModelScope.launch {
            if (manual) _isCheckingUpdate.value = true
            when (val result = AppUpdateChecker.checkLatestRelease()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _availableUpdate.value = result.info
                }
                is UpdateCheckResult.UpToDate -> {
                    if (manual && upToDateMessage.isNotBlank()) {
                        _toastMessage.tryEmit(upToDateMessage)
                    }
                }
                UpdateCheckResult.Unavailable -> {
                    if (manual && errorMessage.isNotBlank()) {
                        _toastMessage.tryEmit(errorMessage)
                    }
                }
            }
            if (manual) _isCheckingUpdate.value = false
        }
    }

    fun dismissUpdateDialog() {
        updateDownloadJob?.cancel()
        _updateDownloadState.value = UpdateDownloadState.Idle
        _availableUpdate.value = null
    }

    fun startUpdateDownload() {
        val info = _availableUpdate.value ?: return
        if (!info.hasDirectApk) return
        updateDownloadJob?.cancel()
        updateDownloadJob = viewModelScope.launch {
            AppUpdateDownloader.downloadApk(getApplication(), info.downloadUrl).collect { state ->
                _updateDownloadState.value = state
                if (state is UpdateDownloadState.ReadyToInstall) {
                    runCatching {
                        AppUpdateDownloader.launchInstaller(getApplication(), state.apkFile)
                    }
                }
            }
        }
    }

    fun cancelUpdateDownload() {
        updateDownloadJob?.cancel()
        _updateDownloadState.value = UpdateDownloadState.Idle
    }

    fun installDownloadedApk(apkFile: File): Boolean {
        return runCatching {
            AppUpdateDownloader.launchInstaller(getApplication(), apkFile)
        }.getOrDefault(false)
    }

    // --- Creator Showcase (@imato_san) ---

    fun openCreatorShowcase() {
        _activeSheet.value = ActiveSheet.NONE
        playbackEngine.pauseIfActive()
        _showCreatorShowcase.value = true
        refreshCreatorProfile(force = true)
    }

    fun closeCreatorShowcase() {
        _showCreatorShowcase.value = false
    }

    private fun refreshCreatorProfile(force: Boolean) {
        if (creatorRefreshJob?.isActive == true) return
        creatorRefreshJob = viewModelScope.launch {
            val current = preferences.creatorProfileFlow.first()
            val sixHoursMs = 6L * 60L * 60L * 1000L
            val isStale = (System.currentTimeMillis() - current.lastSyncedMs) > sixHoursMs
            if (!force && !isStale) return@launch
            val updated = CreatorProfileFetcher.fetchLatest(getApplication(), current)
            if (updated != null) {
                preferences.saveCreatorProfile(updated)
            }
        }
    }

    // --- Startup Splash & Tutorial ---

    fun dismissSplash() {
        if (!_showSplash.value) return
        _showSplash.value = false
        viewModelScope.launch {
            val completed = hasCompletedTutorialCache ?: repository.hasCompletedTutorialFlow.first()
            hasCompletedTutorialCache = completed
            if (!completed) {
                _showTutorial.value = true
            }
        }
    }

    fun completeTutorial() {
        _showTutorial.value = false
        hasCompletedTutorialCache = true
        viewModelScope.launch {
            repository.setHasCompletedTutorial(true)
        }
    }

    fun replayTutorial() {
        _activeSheet.value = ActiveSheet.NONE
        _isCleanMode.value = false
        _showTutorial.value = true
    }

    // --- Navigation & Sheets ---

    fun openSheet(sheet: ActiveSheet) {
        _activeSheet.value = if (_activeSheet.value == sheet) ActiveSheet.NONE else sheet
    }

    fun closeSheet() {
        _activeSheet.value = ActiveSheet.NONE
    }

    fun setActiveSpeaker(side: SpeakerSide) {
        _activeSpeaker.value = side
    }

    // --- Clean Record Mode ---

    fun enterCleanMode() {
        _activeSheet.value = ActiveSheet.NONE
        _isCleanMode.value = true
        revealCleanExitPill()
    }

    fun exitCleanMode() {
        cleanFadeJob?.cancel()
        _isCleanMode.value = false
        _showCleanExitPill.value = true
    }

    fun revealCleanExitPill() {
        if (!_isCleanMode.value) return
        _showCleanExitPill.value = true
        cleanFadeJob?.cancel()
        cleanFadeJob = viewModelScope.launch {
            delay(2_000L)
            if (_isCleanMode.value) {
                _showCleanExitPill.value = false
            }
        }
    }

    // --- Playback ---

    fun togglePlayPause(key: String, audioPath: String, fallbackDurationMs: Long) {
        playbackEngine.togglePlayPause(key, audioPath, fallbackDurationMs)
    }

    fun startScrub(key: String, audioPath: String, fallbackDurationMs: Long, fraction: Float) {
        playbackEngine.startScrub(key, audioPath, fallbackDurationMs, fraction)
    }

    fun updateScrub(fraction: Float) {
        playbackEngine.updateScrub(fraction)
    }

    fun commitScrub(fraction: Float) {
        playbackEngine.commitScrub(fraction)
    }

    fun cyclePlaybackSpeed() {
        val next = PlaybackSpeeds.next(settings.value.playbackSpeed)
        setPlaybackSpeed(next)
    }

    fun setPlaybackSpeed(speed: Float) {
        playbackEngine.setPlaybackSpeed(speed)
        viewModelScope.launch { repository.setPlaybackSpeed(speed) }
    }

    // --- Style Settings ---

    fun setCanvasMode(mode: CanvasMode) {
        playbackEngine.pauseIfActive()
        viewModelScope.launch { repository.setCanvasMode(mode) }
    }

    fun setPillWidthFraction(fraction: Float) {
        viewModelScope.launch { repository.setPillWidthFraction(fraction) }
    }

    fun setEdgeWidthDp(widthDp: Float) {
        viewModelScope.launch { repository.setEdgeWidthDp(widthDp) }
    }

    fun setEdgeColor(argb: Int) {
        viewModelScope.launch { repository.setEdgeColor(argb) }
    }

    fun setFillColor(argb: Int) {
        viewModelScope.launch { repository.setFillColor(argb) }
    }

    fun applyStylePreset(preset: PillStylePreset) {
        viewModelScope.launch { repository.applyPreset(preset) }
    }

    fun setAmoledTextBubbles(enabled: Boolean) {
        viewModelScope.launch { repository.setAmoledTextBubbles(enabled) }
    }

    fun setShowSeenReceipt(enabled: Boolean) {
        viewModelScope.launch { repository.setShowSeenReceipt(enabled) }
    }

    fun setTimerDisplay(display: TimerDisplay) {
        viewModelScope.launch { repository.setTimerDisplay(display) }
    }

    // --- Messages & Reactions ---

    fun addTextMessage(text: String) {
        val speaker = _activeSpeaker.value
        viewModelScope.launch { repository.addTextMessage(speaker, text) }
    }

    fun addGalleryImage(uri: Uri, errorMessage: String) {
        val speaker = _activeSpeaker.value
        viewModelScope.launch {
            repository.copyChatImageFromUri(uri)
                .onSuccess { path ->
                    repository.addImageMessage(speaker, path)
                }
                .onFailure {
                    _toastMessage.tryEmit(errorMessage)
                }
        }
    }

    fun addTimestamp(label: String) {
        viewModelScope.launch { repository.addTimestamp(label) }
    }

    fun cycleReaction(message: StudioMessage) {
        val next = ReactionCycle.next(message.reaction)
        viewModelScope.launch { repository.updateMessageReaction(message.id, next) }
    }

    fun setReaction(message: StudioMessage, reaction: String?) {
        viewModelScope.launch { repository.updateMessageReaction(message.id, reaction) }
    }

    fun editMessageText(message: StudioMessage, newText: String) {
        viewModelScope.launch {
            repository.updateMessageText(
                id = message.id,
                newText = newText,
                isTimestamp = message.type == com.example.model.MessageType.TIMESTAMP,
            )
        }
    }

    fun moveMessageUp(message: StudioMessage) {
        viewModelScope.launch { repository.moveMessage(message.id, -1) }
    }

    fun moveMessageDown(message: StudioMessage) {
        viewModelScope.launch { repository.moveMessage(message.id, 1) }
    }

    fun deleteMessage(message: StudioMessage) {
        playbackEngine.stopAndClearIfMatches("msg_${message.id}")
        viewModelScope.launch { repository.deleteMessage(message.id) }
    }

    // --- Profiles & Avatars ---

    fun updateProfile(profile: SpeakerProfile) {
        viewModelScope.launch { repository.saveProfile(profile) }
    }

    fun importAvatar(side: SpeakerSide, uri: Uri, successMessage: String) {
        viewModelScope.launch {
            repository.copyAvatarFromUri(uri)
                .onSuccess { path ->
                    val current = profiles.value[side] ?: return@onSuccess
                    repository.saveProfile(current.copy(avatarImagePath = path))
                    _toastMessage.tryEmit(successMessage)
                }
        }
    }

    // --- Audio Recording, Import & Demo ---

    fun startRecording() {
        playbackEngine.pauseIfActive()
        recorderEngine.startRecording().onFailure {
            _toastMessage.tryEmit("Unable to start microphone recorder.")
        }
    }

    fun stopRecording() {
        recorderEngine.stopRecording()
    }

    fun cancelRecording() {
        recorderEngine.cancelRecording()
    }

    fun saveRecording(savedMessage: String) {
        val captured = recorderEngine.consumePendingRecording() ?: return
        val (path, durationMs, peaks) = captured
        saveAudioIntoActiveMode(path, durationMs, peaks, savedMessage)
    }

    fun insertDemoClip(message: String) {
        viewModelScope.launch {
            val (path, durationMs, peaks) = repository.getDemoAudio()
            saveAudioIntoActiveMode(path, durationMs, peaks, message)
        }
    }

    fun importAudioFile(uri: Uri, successMessage: String, errorMessage: String) {
        viewModelScope.launch {
            _isImportingAudio.value = true
            repository.copyAudioFromUri(uri)
                .onSuccess { (path, durationMs, peaks) ->
                    saveAudioIntoActiveMode(path, durationMs, peaks, successMessage)
                }
                .onFailure {
                    _toastMessage.tryEmit(errorMessage)
                }
            _isImportingAudio.value = false
        }
    }

    private fun saveAudioIntoActiveMode(
        path: String,
        durationMs: Long,
        peaks: List<Float>,
        toast: String,
    ) {
        viewModelScope.launch {
            if (settings.value.canvasMode == CanvasMode.SOLO) {
                playbackEngine.stopAndClearIfMatches(SOLO_AUDIO_KEY)
                repository.setSoloAudio(path, durationMs, peaks)
            } else {
                repository.addVoiceNote(
                    speaker = _activeSpeaker.value,
                    audioPath = path,
                    durationMs = durationMs,
                    peaks = peaks,
                )
            }
            _toastMessage.tryEmit(toast)
        }
    }

    fun emitToast(message: String) {
        _toastMessage.tryEmit(message)
    }

    override fun onCleared() {
        cleanFadeJob?.cancel()
        playbackEngine.release()
        recorderEngine.release()
        super.onCleared()
    }
}
