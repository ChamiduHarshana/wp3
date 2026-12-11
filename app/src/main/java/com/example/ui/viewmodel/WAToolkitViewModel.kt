package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.WAToolkitApp
import com.example.data.local.AutoReplyRuleEntity
import com.example.data.local.CapturedMessageEntity
import com.example.data.local.RecentDirectChatEntity
import com.example.data.local.SavedReplyEntity
import com.example.data.local.ScheduledReminderEntity
import com.example.data.local.VaultNoteEntity
import com.example.data.local.VipSenderEntity
import com.example.data.prefs.ToolkitSettings
import com.example.service.ActiveReplyRegistry
import com.example.service.ReminderScheduler
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.ComicPatternType
import com.example.ui.theme.ComicPresetId
import com.example.util.BridgeApiException
import com.example.util.BridgeBotLogItem
import com.example.util.BridgeErrorInfo
import com.example.util.BridgeHealthStatus
import com.example.util.BridgeRecentViewOnceItem
import com.example.util.WebModeHelpers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import android.util.Log
import com.example.util.HdPreparedAsset
import com.example.util.HdSourceSummary
import com.example.util.HdStatusPreparerEngine
import com.example.util.PermissionAndIntentHelper
import com.example.util.SoundStickerEngine
import com.example.util.SoundStickerExportResult
import com.example.util.SplitVideoChunk
import com.example.util.StatusFramingMode
import com.example.util.StatusMediaItem
import com.example.util.StatusSafHelper
import com.example.util.StickerVideoSourceInfo
import com.example.util.VaultMediaItem
import com.example.util.VideoSplitterEngine
import com.example.util.ViewOnceVaultEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

data class BatchSendState(
    val isRunning: Boolean = false,
    val sentCount: Int = 0,
    val totalCount: Int = 0,
    val statusText: String? = null,
    val errorText: String? = null
)

class WAToolkitViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as WAToolkitApp
    private val repository = app.repository

    val settings: StateFlow<ToolkitSettings> = repository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ToolkitSettings()
    )

    val capturedMessages: StateFlow<List<CapturedMessageEntity>> = repository.allMessages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val messageCount: StateFlow<Int> = repository.messageCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val deletedCount: StateFlow<Int> = repository.deletedCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val unreadCount: StateFlow<Int> = repository.unreadCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val vaultNotes: StateFlow<List<VaultNoteEntity>> = repository.vaultNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val savedReplies: StateFlow<List<SavedReplyEntity>> = repository.savedReplies.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val vipSenders: StateFlow<List<VipSenderEntity>> = repository.vipSenders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val autoReplyRules: StateFlow<List<AutoReplyRuleEntity>> = repository.autoReplyRules.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val activeRuleCount: StateFlow<Int> = repository.activeRuleCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val scheduledReminders: StateFlow<List<ScheduledReminderEntity>> = repository.scheduledReminders.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val pendingReminderCount: StateFlow<Int> = repository.pendingReminderCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    val recentDirectChats: StateFlow<List<RecentDirectChatEntity>> = repository.recentDirectChats.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _notificationAccessGranted = MutableStateFlow(false)
    val notificationAccessGranted: StateFlow<Boolean> = _notificationAccessGranted.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    private val _pinGateReady = MutableStateFlow(false)
    val pinGateReady: StateFlow<Boolean> = _pinGateReady.asStateFlow()

    private val _statusItems = MutableStateFlow<List<StatusMediaItem>>(emptyList())
    val statusItems: StateFlow<List<StatusMediaItem>> = _statusItems.asStateFlow()

    private val _isScanningStatuses = MutableStateFlow(false)
    val isScanningStatuses: StateFlow<Boolean> = _isScanningStatuses.asStateFlow()

    private val _splitChunks = MutableStateFlow<List<SplitVideoChunk>>(emptyList())
    val splitChunks: StateFlow<List<SplitVideoChunk>> = _splitChunks.asStateFlow()

    private val _isSplittingVideo = MutableStateFlow(false)
    val isSplittingVideo: StateFlow<Boolean> = _isSplittingVideo.asStateFlow()

    private val _splitProgress = MutableStateFlow(0f)
    val splitProgress: StateFlow<Float> = _splitProgress.asStateFlow()

    private val _splitError = MutableStateFlow<String?>(null)
    val splitError: StateFlow<String?> = _splitError.asStateFlow()

    // --- HD Status Upload Preparer ---
    private val _hdSourceSummary = MutableStateFlow<HdSourceSummary?>(null)
    val hdSourceSummary: StateFlow<HdSourceSummary?> = _hdSourceSummary.asStateFlow()

    private val _hdFramingMode = MutableStateFlow(StatusFramingMode.FIT_BLUR)
    val hdFramingMode: StateFlow<StatusFramingMode> = _hdFramingMode.asStateFlow()

    private val _hdSplitLongVideo = MutableStateFlow(true)
    val hdSplitLongVideo: StateFlow<Boolean> = _hdSplitLongVideo.asStateFlow()

    private val _hdPreparedAssets = MutableStateFlow<List<HdPreparedAsset>>(emptyList())
    val hdPreparedAssets: StateFlow<List<HdPreparedAsset>> = _hdPreparedAssets.asStateFlow()

    private val _isPreparingHd = MutableStateFlow(false)
    val isPreparingHd: StateFlow<Boolean> = _isPreparingHd.asStateFlow()

    private val _hdPrepProgress = MutableStateFlow(0f)
    val hdPrepProgress: StateFlow<Float> = _hdPrepProgress.asStateFlow()

    private val _hdPrepError = MutableStateFlow<String?>(null)
    val hdPrepError: StateFlow<String?> = _hdPrepError.asStateFlow()

    // --- Sound Sticker Clip Maker ---
    private val _stickerVideoInfo = MutableStateFlow<StickerVideoSourceInfo?>(null)
    val stickerVideoInfo: StateFlow<StickerVideoSourceInfo?> = _stickerVideoInfo.asStateFlow()

    private val _stickerExportResult = MutableStateFlow<SoundStickerExportResult?>(null)
    val stickerExportResult: StateFlow<SoundStickerExportResult?> = _stickerExportResult.asStateFlow()

    private val _isRenderingSticker = MutableStateFlow(false)
    val isRenderingSticker: StateFlow<Boolean> = _isRenderingSticker.asStateFlow()

    private val _stickerRenderProgress = MutableStateFlow(0f)
    val stickerRenderProgress: StateFlow<Float> = _stickerRenderProgress.asStateFlow()

    private val _stickerRenderError = MutableStateFlow<String?>(null)
    val stickerRenderError: StateFlow<String?> = _stickerRenderError.asStateFlow()

    // --- View-Once Fetcher (Baileys Bridge + wa_toolkit_vault) ---
    private val _bridgeRecentItems = MutableStateFlow<List<BridgeRecentViewOnceItem>>(emptyList())
    val bridgeRecentItems: StateFlow<List<BridgeRecentViewOnceItem>> = _bridgeRecentItems.asStateFlow()

    private val _vaultItems = MutableStateFlow<List<VaultMediaItem>>(emptyList())
    val vaultItems: StateFlow<List<VaultMediaItem>> = _vaultItems.asStateFlow()

    private val _isViewOnceBusy = MutableStateFlow(false)
    val isViewOnceBusy: StateFlow<Boolean> = _isViewOnceBusy.asStateFlow()

    private val _viewOnceStatus = MutableStateFlow<String?>(null)
    val viewOnceStatus: StateFlow<String?> = _viewOnceStatus.asStateFlow()

    private val _viewOnceError = MutableStateFlow<String?>(null)
    val viewOnceError: StateFlow<String?> = _viewOnceError.asStateFlow()

    private val _bridgeHealth = MutableStateFlow(BridgeHealthStatus())
    val bridgeHealth: StateFlow<BridgeHealthStatus> = _bridgeHealth.asStateFlow()

    private val _bridgeLastError = MutableStateFlow<BridgeErrorInfo?>(null)
    val bridgeLastError: StateFlow<BridgeErrorInfo?> = _bridgeLastError.asStateFlow()

    private val _pairingCode = MutableStateFlow<String?>(null)
    val pairingCode: StateFlow<String?> = _pairingCode.asStateFlow()

    private val _bridgeBotLogs = MutableStateFlow<List<BridgeBotLogItem>>(emptyList())
    val bridgeBotLogs: StateFlow<List<BridgeBotLogItem>> = _bridgeBotLogs.asStateFlow()

    private val _batchSendState = MutableStateFlow(BatchSendState())
    val batchSendState: StateFlow<BatchSendState> = _batchSendState.asStateFlow()
    private var batchSendJob: Job? = null

    // --- Unified Share-Sheet Handoff & Direct Chat Prefill ---
    private val _pendingDirectChatPrefill = MutableStateFlow<Pair<String, String>?>(null)
    val pendingDirectChatPrefill: StateFlow<Pair<String, String>?> = _pendingDirectChatPrefill.asStateFlow()

    private val _pendingSharedVideoUri = MutableStateFlow<Uri?>(null)
    val pendingSharedVideoUri: StateFlow<Uri?> = _pendingSharedVideoUri.asStateFlow()

    private val _pendingNavRoute = MutableStateFlow<String?>(null)
    val pendingNavRoute: StateFlow<String?> = _pendingNavRoute.asStateFlow()

    private var healthCheckJob: Job? = null
    private var lastHealthCheckAtMs: Long = 0L

    init {
        viewModelScope.launch {
            val initialSettings = runCatching {
                withTimeoutOrNull(2_500L) { repository.settingsFlow.first() }
            }.onFailure { err ->
                Log.w("WAToolkitStartup", "Settings fallback triggered: ${err.message}")
            }.getOrNull() ?: ToolkitSettings()

            _isLocked.value = initialSettings.pinLockEnabled && initialSettings.hasPinConfigured
            _pinGateReady.value = true

            // Run secondary startup tasks concurrently off the main thread
            launch(Dispatchers.IO) {
                refreshPermissionStatesSync()
            }
            launch(Dispatchers.IO) {
                runCatching {
                    withTimeoutOrNull(5_000L) { ViewOnceVaultEngine.listVaultItems(app) }
                }.getOrNull()?.let { _vaultItems.value = it }
            }
            initialSettings.statusTreeUri?.let { uriStr ->
                rescanStatuses(Uri.parse(uriStr))
            }
            checkBridgeHealth(initialSettings.bridgeUrl, force = true)
        }
    }

    private fun refreshPermissionStatesSync() {
        runCatching {
            _notificationAccessGranted.value = PermissionAndIntentHelper.isNotificationAccessEnabled(app)
        }
    }

    fun refreshPermissionStates() {
        viewModelScope.launch(Dispatchers.IO) {
            refreshPermissionStatesSync()
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.setLanguage(language)
        }
    }

    fun toggleLanguage() {
        val next = if (settings.value.language == AppLanguage.ENGLISH) {
            AppLanguage.SINHALA
        } else {
            AppLanguage.ENGLISH
        }
        setLanguage(next)
    }

    // --- Anti-Delete & Unified Alert Pipeline Actions ---
    fun markMessageRead(id: Long) {
        viewModelScope.launch { repository.markMessageRead(id) }
    }

    fun markAllMessagesRead() {
        viewModelScope.launch { repository.markAllMessagesRead() }
    }

    fun sendQuickReplyOrFallback(notificationKey: String, sender: String, replyText: String): Boolean {
        val clean = replyText.trim()
        if (clean.isEmpty()) return false
        return ActiveReplyRegistry.sendReply(app, notificationKey, sender, clean)
    }

    fun saveAlertAsVaultNote(sender: String, body: String) {
        viewModelScope.launch {
            repository.insertVaultNote(title = sender, body = body, sourceSender = sender)
        }
    }

    fun addVaultNote(title: String, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            repository.insertVaultNote(
                title = title.ifBlank { "Vault Note" },
                body = body,
                sourceSender = null
            )
        }
    }

    fun deleteVaultNote(id: Long) {
        viewModelScope.launch { repository.deleteVaultNote(id) }
    }

    fun setFocusModeEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setFocusModeEnabled(enabled) }
    }

    fun setWebPrivacyBlurEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setWebPrivacyBlurEnabled(enabled) }
    }

    fun selectComicPreset(presetId: ComicPresetId) {
        viewModelScope.launch { repository.setComicPreset(presetId) }
    }

    fun updateCustomTheme(
        bgColorArgb: Long,
        buttonColorArgb: Long,
        outlineThicknessDp: Float,
        patternType: ComicPatternType
    ) {
        viewModelScope.launch {
            repository.setCustomThemeConfig(bgColorArgb, buttonColorArgb, outlineThicknessDp, patternType)
        }
    }

    fun setAwayAutoReplyText(text: String) {
        viewModelScope.launch { repository.setAwayAutoReplyText(text) }
    }

    fun setRateLimitConfig(delaySec: Int, dailyCap: Int) {
        viewModelScope.launch { repository.setRateLimitConfig(delaySec, dailyCap) }
    }

    fun addSavedReply(title: String, body: String, category: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            repository.insertSavedReply(
                title = title.ifBlank { category },
                body = body,
                category = category
            )
        }
    }

    fun deleteSavedReply(id: Long) {
        viewModelScope.launch { repository.deleteSavedReply(id) }
    }

    fun addVipSender(senderKey: String, note: String) {
        if (senderKey.isBlank()) return
        viewModelScope.launch {
            repository.insertVipSender(senderKey, note)
        }
    }

    fun deleteVipSender(id: Long) {
        viewModelScope.launch { repository.deleteVipSender(id) }
    }

    fun scheduleQuickFollowUp(contactLabel: String, phoneDigits: String, delayMinutes: Long, note: String) {
        val cleanPhone = phoneDigits.filter { it.isDigit() }
        val triggerAt = System.currentTimeMillis() + delayMinutes * 60_000L
        addScheduledReminder(
            recipientName = contactLabel.ifBlank { "Follow-up" },
            countryCode = "",
            phoneNumber = cleanPhone.ifBlank { "000000" },
            messageText = note.ifBlank { "Following up on our WhatsApp chat." },
            scheduledAtMillis = triggerAt
        )
    }

    fun startSafeBatchSend(recipientsRaw: String, templateText: String) {
        if (_batchSendState.value.isRunning) return
        val targets = WebModeHelpers.parseBatchRecipients(recipientsRaw)
        if (targets.isEmpty() || templateText.isBlank()) {
            _batchSendState.value = BatchSendState(
                errorText = "Add at least one valid phone number and message text."
            )
            return
        }

        batchSendJob?.cancel()
        batchSendJob = viewModelScope.launch {
            val currentSettings = repository.getSettingsSnapshot()
            if (currentSettings.dailySendCount >= currentSettings.dailySendCap) {
                _batchSendState.value = BatchSendState(
                    errorText = "Daily safe send cap reached (${currentSettings.dailySendCount}/${currentSettings.dailySendCap})."
                )
                return@launch
            }

            _batchSendState.value = BatchSendState(
                isRunning = true,
                sentCount = 0,
                totalCount = targets.size,
                statusText = "Starting safe batch (${currentSettings.safeSendDelaySec}s delay)..."
            )

            var sent = 0
            for ((index, target) in targets.withIndex()) {
                val snap = repository.getSettingsSnapshot()
                if (snap.dailySendCount >= snap.dailySendCap) {
                    _batchSendState.value = BatchSendState(
                        isRunning = false,
                        sentCount = sent,
                        totalCount = targets.size,
                        errorText = "Stopped: daily safe cap reached (${snap.dailySendCount}/${snap.dailySendCap})."
                    )
                    return@launch
                }

                val personalized = WebModeHelpers.formatPersonalizedMessage(templateText, target.second)
                val res = ViewOnceVaultEngine.sendViaBridgeSession(
                    baseUrl = snap.bridgeUrl,
                    bearerToken = snap.bridgeToken,
                    phoneNumber = target.first,
                    text = personalized
                )
                if (res.isFailure) {
                    _batchSendState.value = BatchSendState(
                        isRunning = false,
                        sentCount = sent,
                        totalCount = targets.size,
                        errorText = res.exceptionOrNull()?.localizedMessage ?: "Batch paused"
                    )
                    return@launch
                }

                sent += 1
                repository.incrementDailySendCount()
                _batchSendState.value = BatchSendState(
                    isRunning = true,
                    sentCount = sent,
                    totalCount = targets.size,
                    statusText = "Sent $sent/${targets.size} (+${target.first})"
                )

                if (index < targets.lastIndex) {
                    delay(snap.safeSendDelaySec * 1000L)
                }
            }

            _batchSendState.value = BatchSendState(
                isRunning = false,
                sentCount = sent,
                totalCount = targets.size,
                statusText = "Batch completed safely ($sent/${targets.size})."
            )
            checkBridgeHealth()
        }
    }

    fun stopSafeBatchSend() {
        batchSendJob?.cancel()
        batchSendJob = null
        val prev = _batchSendState.value
        _batchSendState.value = prev.copy(
            isRunning = false,
            statusText = "Batch stopped (${prev.sentCount}/${prev.totalCount})."
        )
    }

    fun deleteCapturedMessage(id: Long) {
        viewModelScope.launch { repository.deleteMessageById(id) }
    }

    fun clearAllCapturedMessages() {
        viewModelScope.launch { repository.clearAllMessages() }
    }

    // --- Status Saver & Video Splitter ---
    fun onStatusFolderPicked(uri: Uri) {
        viewModelScope.launch {
            repository.setStatusTreeUri(uri.toString())
            rescanStatuses(uri)
        }
    }

    fun rescanStatuses(uriOverride: Uri? = null) {
        val targetUri = uriOverride ?: settings.value.statusTreeUri?.let { Uri.parse(it) } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            _isScanningStatuses.value = true
            val scanned = runCatching {
                withTimeoutOrNull(8_000L) { StatusSafHelper.scanStatusFolder(app, targetUri) }
            }.getOrNull()
            if (scanned != null) {
                _statusItems.value = scanned
            }
            _isScanningStatuses.value = false
        }
    }

    suspend fun saveStatusToGallery(item: StatusMediaItem): Boolean {
        return StatusSafHelper.saveStatusToGallery(app, item)
    }

    fun splitVideo(sourceUri: Uri) {
        if (_isSplittingVideo.value) return
        viewModelScope.launch {
            _isSplittingVideo.value = true
            _splitProgress.value = 0f
            _splitError.value = null
            _splitChunks.value = emptyList()

            val result = VideoSplitterEngine.splitVideoInto30SecChunks(app, sourceUri) { progress ->
                _splitProgress.value = progress
            }
            result.onSuccess { chunks ->
                _splitChunks.value = chunks
            }.onFailure { err ->
                _splitError.value = err.localizedMessage ?: "Video split failed"
            }
            _isSplittingVideo.value = false
        }
    }

    // --- HD Status Upload Preparer Actions ---
    fun inspectMediaForHd(uri: Uri) {
        viewModelScope.launch {
            _hdPrepError.value = null
            _hdPreparedAssets.value = emptyList()
            _hdSourceSummary.value = HdStatusPreparerEngine.inspectMedia(app, uri)
        }
    }

    fun setHdFramingMode(mode: StatusFramingMode) {
        _hdFramingMode.value = mode
    }

    fun setHdSplitLongVideo(enabled: Boolean) {
        _hdSplitLongVideo.value = enabled
    }

    fun prepareAndExportHdStatus() {
        val source = _hdSourceSummary.value ?: return
        if (_isPreparingHd.value) return
        viewModelScope.launch {
            _isPreparingHd.value = true
            _hdPrepProgress.value = 0f
            _hdPrepError.value = null
            _hdPreparedAssets.value = emptyList()

            val result = HdStatusPreparerEngine.prepareHdStatusMedia(
                context = app,
                source = source,
                framingMode = _hdFramingMode.value,
                splitLongVideo = _hdSplitLongVideo.value
            ) { progress ->
                _hdPrepProgress.value = progress
            }

            result.onSuccess { assets ->
                _hdPreparedAssets.value = assets
            }.onFailure { err ->
                _hdPrepError.value = err.localizedMessage ?: "Failed to prepare HD status"
            }
            _isPreparingHd.value = false
        }
    }

    // --- Sound Sticker Clip Maker Actions ---
    fun inspectVideoForSticker(uri: Uri) {
        viewModelScope.launch {
            _stickerRenderError.value = null
            _stickerExportResult.value = null
            _stickerVideoInfo.value = SoundStickerEngine.inspectVideo(app, uri)
        }
    }

    fun createSoundSticker(
        trimStartMs: Long,
        trimEndMs: Long,
        whiteBorder: Boolean,
        cornerRadiusDp: Float,
        caption: String,
        exportWebp: Boolean
    ) {
        val source = _stickerVideoInfo.value ?: return
        if (_isRenderingSticker.value) return
        viewModelScope.launch {
            _isRenderingSticker.value = true
            _stickerRenderProgress.value = 0f
            _stickerRenderError.value = null
            _stickerExportResult.value = null

            val result = SoundStickerEngine.createSoundStickerClip(
                context = app,
                source = source,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs,
                whiteBorder = whiteBorder,
                cornerRadiusDp = cornerRadiusDp,
                caption = caption,
                exportAnimatedWebp = exportWebp
            ) { progress ->
                _stickerRenderProgress.value = progress
            }

            result.onSuccess { exported ->
                _stickerExportResult.value = exported
            }.onFailure { err ->
                _stickerRenderError.value = err.localizedMessage ?: "Sticker render failed"
            }
            _isRenderingSticker.value = false
        }
    }

    // --- View-Once Fetcher, Pairing Code & Bridge Health Actions ---
    fun dismissBridgeError() {
        _bridgeLastError.value = null
        _viewOnceError.value = null
    }

    fun updateBotStudioConfig(
        masterEnabled: Boolean,
        commandPrefix: String,
        welcomeGroupEnabled: Boolean,
        antiLinkGuardEnabled: Boolean,
        timeGreetingEnabled: Boolean,
        autoVaultHookEnabled: Boolean,
        afkEnabled: Boolean,
        afkMessage: String,
        welcomeMessage: String,
        goodbyeMessage: String,
        forbiddenWordsCsv: String,
        syncToBridge: Boolean = false
    ) {
        viewModelScope.launch {
            repository.setBotStudioConfig(
                masterEnabled = masterEnabled,
                commandPrefix = commandPrefix,
                welcomeGroupEnabled = welcomeGroupEnabled,
                antiLinkGuardEnabled = antiLinkGuardEnabled,
                timeGreetingEnabled = timeGreetingEnabled,
                autoVaultHookEnabled = autoVaultHookEnabled,
                afkEnabled = afkEnabled,
                afkMessage = afkMessage,
                welcomeMessage = welcomeMessage,
                goodbyeMessage = goodbyeMessage,
                forbiddenWordsCsv = forbiddenWordsCsv
            )
            if (syncToBridge) {
                val snap = repository.getSettingsSnapshot()
                val res = ViewOnceVaultEngine.syncBotConfig(
                    baseUrl = snap.bridgeUrl,
                    bearerToken = snap.bridgeToken,
                    masterEnabled = masterEnabled,
                    commandPrefix = commandPrefix,
                    welcomeGroupEnabled = welcomeGroupEnabled,
                    antiLinkGuardEnabled = antiLinkGuardEnabled,
                    timeGreetingEnabled = timeGreetingEnabled,
                    autoVaultHookEnabled = autoVaultHookEnabled,
                    afkEnabled = afkEnabled,
                    afkMessage = afkMessage,
                    welcomeMessage = welcomeMessage,
                    goodbyeMessage = goodbyeMessage,
                    forbiddenWordsCsv = forbiddenWordsCsv
                )
                res.onSuccess {
                    _bridgeLastError.value = null
                    _viewOnceStatus.value = "Bot Studio synced with Baileys bridge"
                    refreshBridgeBotLogs(snap.bridgeUrl, snap.bridgeToken)
                }.onFailure { err ->
                    val structured = (err as? BridgeApiException)?.errorInfo ?: BridgeErrorInfo(
                        code = "BOT_SYNC_FAILED",
                        category = "NETWORK",
                        userMessage = err.localizedMessage ?: "Could not sync Bot Studio to bridge"
                    )
                    _bridgeLastError.value = structured
                }
            }
        }
    }

    fun refreshBridgeBotLogs(urlOverride: String? = null, tokenOverride: String? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            val snap = runCatching { repository.getSettingsSnapshot() }.getOrNull() ?: settings.value
            val targetUrl = urlOverride ?: snap.bridgeUrl
            val targetToken = tokenOverride ?: snap.bridgeToken
            val result = withTimeoutOrNull(7_000L) {
                ViewOnceVaultEngine.fetchBridgeBotLogs(targetUrl, targetToken)
            }
            result?.onSuccess { logs ->
                _bridgeBotLogs.value = logs
            }
        }
    }

    fun checkBridgeHealth(urlOverride: String? = null, force: Boolean = true) {
        val now = System.currentTimeMillis()
        if (!force && (now - lastHealthCheckAtMs) < 3_000L && healthCheckJob?.isActive == true) {
            return
        }
        lastHealthCheckAtMs = now
        healthCheckJob?.cancel()
        healthCheckJob = viewModelScope.launch(Dispatchers.IO) {
            val targetUrl = urlOverride ?: settings.value.bridgeUrl
            val health = withTimeoutOrNull(6_500L) {
                ViewOnceVaultEngine.checkBridgeHealth(targetUrl)
            } ?: BridgeHealthStatus(
                isOnline = false,
                lastError = BridgeErrorInfo(
                    code = "BRIDGE_TIMEOUT",
                    category = "NETWORK",
                    severity = "WARN",
                    userMessage = "Bridge health check timed out.",
                    retryable = true,
                    retryAfterMs = 3000L
                ),
                error = "Bridge health check timed out."
            )
            _bridgeHealth.value = health
            if (health.lastError != null && !health.waConnected) {
                _bridgeLastError.value = health.lastError
            } else if (health.isOnline && health.waConnected && health.lastError == null) {
                _bridgeLastError.value = null
            }
            if (health.waConnected) {
                _pairingCode.value = null
            } else if (!health.lastPairingCode.isNullOrBlank() && _pairingCode.value.isNullOrBlank()) {
                _pairingCode.value = health.lastPairingCode
            }
        }
    }

    fun requestBridgePairingCode(
        url: String,
        token: String,
        phoneNumber: String,
        resetSession: Boolean = false
    ) {
        if (_isViewOnceBusy.value) return
        viewModelScope.launch {
            _isViewOnceBusy.value = true
            _viewOnceError.value = null
            _viewOnceStatus.value = null
            repository.setBridgeConfig(url, token)

            val result = ViewOnceVaultEngine.requestPairingCode(
                baseUrl = url,
                bearerToken = token,
                phoneNumber = phoneNumber,
                resetSession = resetSession
            )
            result.onSuccess { pairing ->
                _bridgeLastError.value = null
                if (pairing.alreadyLinked) {
                    _pairingCode.value = null
                    _viewOnceStatus.value = "WhatsApp already linked (${pairing.linkedPhone ?: "active"})"
                } else {
                    _pairingCode.value = pairing.formattedCode
                    _viewOnceStatus.value = "Pairing code ready: ${pairing.formattedCode}"
                }
                _bridgeHealth.value = ViewOnceVaultEngine.checkBridgeHealth(url)
            }.onFailure { err ->
                val structured = (err as? BridgeApiException)?.errorInfo ?: BridgeErrorInfo(
                    code = "PAIRING_REQUEST_FAILED",
                    category = "PAIRING_AUTH",
                    userMessage = err.localizedMessage ?: "Could not generate pairing code"
                )
                _bridgeLastError.value = structured
                _viewOnceError.value = structured.userMessage
            }
            _isViewOnceBusy.value = false
        }
    }

    fun resetBridgeSession(url: String, token: String) {
        if (_isViewOnceBusy.value) return
        viewModelScope.launch {
            _isViewOnceBusy.value = true
            _viewOnceError.value = null
            _viewOnceStatus.value = null
            repository.setBridgeConfig(url, token)

            val result = ViewOnceVaultEngine.resetBridgeSession(url, token)
            result.onSuccess {
                _pairingCode.value = null
                _bridgeLastError.value = null
                _viewOnceStatus.value = "Bridge session reset. Enter phone number to pair."
                _bridgeHealth.value = ViewOnceVaultEngine.checkBridgeHealth(url)
            }.onFailure { err ->
                val structured = (err as? BridgeApiException)?.errorInfo ?: BridgeErrorInfo(
                    code = "SESSION_RESET_FAILED",
                    category = "PAIRING_AUTH",
                    userMessage = err.localizedMessage ?: "Reset failed"
                )
                _bridgeLastError.value = structured
                _viewOnceError.value = structured.userMessage
            }
            _isViewOnceBusy.value = false
        }
    }

    fun loadRecentBridgeViewOnce(url: String, token: String) {
        if (_isViewOnceBusy.value) return
        viewModelScope.launch {
            _isViewOnceBusy.value = true
            _viewOnceError.value = null
            _viewOnceStatus.value = null
            repository.setBridgeConfig(url, token)
            _bridgeHealth.value = ViewOnceVaultEngine.checkBridgeHealth(url)

            val result = ViewOnceVaultEngine.fetchRecentFromBridge(url, token)
            result.onSuccess { items ->
                _bridgeLastError.value = null
                _bridgeRecentItems.value = items
                _viewOnceStatus.value = "Found ${items.size} View-Once item(s) on bridge"
            }.onFailure { err ->
                val structured = (err as? BridgeApiException)?.errorInfo ?: BridgeErrorInfo(
                    code = "BRIDGE_UNREACHABLE",
                    category = "NETWORK",
                    userMessage = err.localizedMessage ?: "Could not reach bridge"
                )
                _bridgeLastError.value = structured
                _viewOnceError.value = structured.userMessage
            }
            _isViewOnceBusy.value = false
        }
    }

    fun extractViewOnceToVault(url: String, token: String, messageIdOrPayload: String) {
        if (_isViewOnceBusy.value) return
        viewModelScope.launch {
            _isViewOnceBusy.value = true
            _viewOnceError.value = null
            _viewOnceStatus.value = null
            repository.setBridgeConfig(url, token)
            _bridgeHealth.value = ViewOnceVaultEngine.checkBridgeHealth(url)

            val result = ViewOnceVaultEngine.extractAndSaveToVault(
                context = app,
                baseUrl = url,
                bearerToken = token,
                messageIdOrPayload = messageIdOrPayload
            )
            result.onSuccess { savedItem ->
                _bridgeLastError.value = null
                _vaultItems.value = ViewOnceVaultEngine.listVaultItems(app)
                _viewOnceStatus.value = "Saved ${savedItem.fileName} to wa_toolkit_vault"
            }.onFailure { err ->
                val structured = (err as? BridgeApiException)?.errorInfo ?: BridgeErrorInfo(
                    code = "VIEW_ONCE_EXTRACT_FAILED",
                    category = "NETWORK",
                    userMessage = err.localizedMessage ?: "Extraction failed"
                )
                _bridgeLastError.value = structured
                _viewOnceError.value = structured.userMessage
            }
            _isViewOnceBusy.value = false
        }
    }

    fun exportVaultBackup() {
        if (_isViewOnceBusy.value) return
        viewModelScope.launch {
            _isViewOnceBusy.value = true
            _viewOnceError.value = null
            _viewOnceStatus.value = null
            val messages = repository.getAllMessagesSnapshot()
            val notes = repository.getVaultNotesSnapshot()
            val result = ViewOnceVaultEngine.exportLocalVaultBackup(app, messages, notes)
            result.onSuccess { item ->
                _vaultItems.value = ViewOnceVaultEngine.listVaultItems(app)
                _viewOnceStatus.value = "Backup saved: ${item.fileName}"
            }.onFailure { err ->
                _viewOnceError.value = err.localizedMessage ?: "Backup failed"
            }
            _isViewOnceBusy.value = false
        }
    }

    fun exportVaultTextBackup() {
        if (_isViewOnceBusy.value) return
        viewModelScope.launch {
            _isViewOnceBusy.value = true
            _viewOnceError.value = null
            _viewOnceStatus.value = null
            val messages = repository.getAllMessagesSnapshot()
            val notes = repository.getVaultNotesSnapshot()
            val result = ViewOnceVaultEngine.exportLocalVaultTextBackup(app, messages, notes)
            result.onSuccess { item ->
                _vaultItems.value = ViewOnceVaultEngine.listVaultItems(app)
                _viewOnceStatus.value = "Reader TXT saved: ${item.fileName}"
            }.onFailure { err ->
                _viewOnceError.value = err.localizedMessage ?: "TXT export failed"
            }
            _isViewOnceBusy.value = false
        }
    }

    suspend fun exportVaultItemToGallery(item: VaultMediaItem): Boolean {
        return ViewOnceVaultEngine.exportVaultItemToPublicFolder(app, item)
    }

    fun deleteVaultItem(item: VaultMediaItem) {
        viewModelScope.launch {
            ViewOnceVaultEngine.deleteVaultItem(item)
            _vaultItems.value = ViewOnceVaultEngine.listVaultItems(app)
        }
    }

    // --- Share Sheet & Cross-Module Handoff Actions ---
    fun setDirectChatPrefill(phoneDigits: String, message: String) {
        _pendingDirectChatPrefill.value = phoneDigits to message
    }

    fun clearDirectChatPrefill() {
        _pendingDirectChatPrefill.value = null
    }

    fun consumePendingNavRoute() {
        _pendingNavRoute.value = null
    }

    fun handleIncomingShareIntent(intent: Intent?) {
        if (intent == null || intent.action != Intent.ACTION_SEND) return
        if (intent.getBooleanExtra("wa_toolkit_handled", false)) return
        intent.putExtra("wa_toolkit_handled", true)

        val mime = intent.type.orEmpty()
        val streamUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }
        val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)

        when {
            mime.startsWith("image/") && streamUri != null -> {
                inspectMediaForHd(streamUri)
                _pendingNavRoute.value = "status_hd"
            }
            mime.startsWith("video/") && streamUri != null -> {
                _pendingSharedVideoUri.value = streamUri
            }
            !sharedText.isNullOrBlank() -> {
                val (digits, msg) = PermissionAndIntentHelper.parseSharedTextForDirectChat(sharedText)
                _pendingDirectChatPrefill.value = digits to msg
                _pendingNavRoute.value = "direct_chat"
            }
        }
    }

    fun handoffSharedVideoToHd() {
        val uri = _pendingSharedVideoUri.value ?: return
        _pendingSharedVideoUri.value = null
        inspectMediaForHd(uri)
        _pendingNavRoute.value = "status_hd"
    }

    fun handoffSharedVideoToSoundSticker() {
        val uri = _pendingSharedVideoUri.value ?: return
        _pendingSharedVideoUri.value = null
        inspectVideoForSticker(uri)
        _pendingNavRoute.value = "sound_sticker"
    }

    fun dismissSharedVideoHandoff() {
        _pendingSharedVideoUri.value = null
    }

    // --- Direct Chat ---
    fun recordDirectChat(countryCode: String, phone: String, message: String) {
        viewModelScope.launch {
            repository.saveRecentDirectChat(countryCode, phone, message)
        }
    }

    fun deleteRecentDirectChat(id: Long) {
        viewModelScope.launch {
            repository.deleteRecentDirectChat(id)
        }
    }

    // --- Auto-Reply & Reminders ---
    fun setAutoReplyEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoReplyEnabled(enabled) }
    }

    fun addAutoReplyRule(triggerType: String, keyword: String, replyText: String, cooldownMinutes: Int) {
        viewModelScope.launch {
            repository.insertAutoReplyRule(
                AutoReplyRuleEntity(
                    triggerType = triggerType,
                    keyword = keyword.trim(),
                    replyText = replyText.trim(),
                    cooldownMinutes = cooldownMinutes.coerceIn(1, 1440),
                    isActive = true
                )
            )
        }
    }

    fun toggleAutoReplyRule(rule: AutoReplyRuleEntity) {
        viewModelScope.launch {
            repository.updateAutoReplyRule(rule.copy(isActive = !rule.isActive))
        }
    }

    fun deleteAutoReplyRule(id: Long) {
        viewModelScope.launch { repository.deleteAutoReplyRule(id) }
    }

    fun addScheduledReminder(
        recipientName: String,
        countryCode: String,
        phoneNumber: String,
        messageText: String,
        scheduledAtMillis: Long
    ) {
        viewModelScope.launch {
            val insertedId = repository.insertReminder(
                ScheduledReminderEntity(
                    recipientName = recipientName.trim(),
                    countryCode = countryCode.trim(),
                    phoneNumber = phoneNumber.trim(),
                    messageText = messageText.trim(),
                    scheduledAt = scheduledAtMillis,
                    isTriggered = false
                )
            )
            ReminderScheduler.scheduleReminder(app, insertedId, scheduledAtMillis)
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch {
            ReminderScheduler.cancelReminder(app, id)
            repository.deleteReminder(id)
        }
    }

    // --- Security Lock ---
    suspend fun verifyPin(pin: String): Boolean {
        val valid = repository.verifyPin(pin)
        if (valid) _isLocked.value = false
        return valid
    }

    fun unlockWithBiometric() {
        _isLocked.value = false
    }

    fun lockNow() {
        if (settings.value.hasPinConfigured) {
            _isLocked.value = true
        }
    }

    fun savePin(newPin: String) {
        viewModelScope.launch {
            repository.saveNewPin(newPin)
        }
    }

    fun setPinLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setPinLockEnabled(enabled)
        }
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setBiometricEnabled(enabled)
        }
    }
}
