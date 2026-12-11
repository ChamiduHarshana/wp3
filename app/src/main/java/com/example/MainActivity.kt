package com.example

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScheduleSend
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.outlined.ScheduleSend
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.security.SecurityHelper
import com.example.ui.components.CartoonButton
import com.example.ui.components.ComicDialog
import com.example.ui.components.RainyForestBackground
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.EnglishStrings
import com.example.ui.i18n.LocalStrings
import com.example.ui.i18n.SinhalaStrings
import com.example.ui.screens.AntiDeleteScreen
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DirectChatScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.SoundStickerScreen
import com.example.ui.screens.StatusSaverScreen
import com.example.ui.screens.TextToolsAndSecurityScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.ViewOnceFetcherScreen
import com.example.ui.theme.LocalCartoonTheme
import com.example.ui.theme.WAToolkitTheme
import com.example.ui.viewmodel.WAToolkitViewModel
import com.example.util.PermissionAndIntentHelper
import kotlinx.serialization.Serializable

@Serializable object HomeRoute
@Serializable object LogsRoute
@Serializable data class StatusRoute(val initialTab: Int = 0)
@Serializable object SoundStickerRoute
@Serializable object ViewOnceRoute
@Serializable object ThemeStudioRoute
@Serializable object ChatRoute
@Serializable object QueueRoute
@Serializable object ToolsRoute

private data class NavTabItem(
    val route: Any,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : FragmentActivity() {

    private val viewModel: WAToolkitViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            LaunchedEffect(Unit) {
                runCatching { viewModel.handleIncomingShareIntent(intent) }
            }
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isLocked by viewModel.isLocked.collectAsStateWithLifecycle()
            val pinGateReady by viewModel.pinGateReady.collectAsStateWithLifecycle()
            val notificationAccessGranted by viewModel.notificationAccessGranted.collectAsStateWithLifecycle()
            val capturedMessages by viewModel.capturedMessages.collectAsStateWithLifecycle()
            val messageCount by viewModel.messageCount.collectAsStateWithLifecycle()
            val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
            val deletedCount by viewModel.deletedCount.collectAsStateWithLifecycle()
            val autoReplyRules by viewModel.autoReplyRules.collectAsStateWithLifecycle()
            val activeRuleCount by viewModel.activeRuleCount.collectAsStateWithLifecycle()
            val scheduledReminders by viewModel.scheduledReminders.collectAsStateWithLifecycle()
            val pendingReminderCount by viewModel.pendingReminderCount.collectAsStateWithLifecycle()
            val recentDirectChats by viewModel.recentDirectChats.collectAsStateWithLifecycle()
            val statusItems by viewModel.statusItems.collectAsStateWithLifecycle()
            val isScanningStatuses by viewModel.isScanningStatuses.collectAsStateWithLifecycle()
            val splitChunks by viewModel.splitChunks.collectAsStateWithLifecycle()
            val isSplittingVideo by viewModel.isSplittingVideo.collectAsStateWithLifecycle()
            val splitProgress by viewModel.splitProgress.collectAsStateWithLifecycle()
            val splitError by viewModel.splitError.collectAsStateWithLifecycle()

            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                runCatching {
                    viewModel.refreshPermissionStates()
                    viewModel.checkBridgeHealth()
                }
            }

            val strings = if (settings.language == AppLanguage.SINHALA) SinhalaStrings else EnglishStrings
            val biometricAvailable = remember { SecurityHelper.isBiometricAvailable(this) }
            val activeCartoonTheme = settings.activeCartoonTheme

            WAToolkitTheme(cartoonTheme = activeCartoonTheme) {
                CompositionLocalProvider(LocalStrings provides strings) {
                    if (!pinGateReady) {
                        RainyForestBackground {}
                    } else if (isLocked) {
                        LockScreen(
                            biometricEnabled = settings.biometricEnabled,
                            biometricAvailable = biometricAvailable,
                            onVerifyPin = { pin -> viewModel.verifyPin(pin) },
                            onRequestBiometric = {
                                SecurityHelper.showBiometricPrompt(
                                    activity = this,
                                    title = strings.appName,
                                    subtitle = strings.unlockWithBiometric,
                                    negativeButtonText = strings.cancel,
                                    onSuccess = { viewModel.unlockWithBiometric() },
                                    onError = { err ->
                                        Toast.makeText(this, err, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        )
                    } else {
                        WAToolkitMainShell(
                            viewModel = viewModel,
                            biometricAvailable = biometricAvailable,
                            settings = settings,
                            notificationAccessGranted = notificationAccessGranted,
                            capturedMessages = capturedMessages,
                            messageCount = messageCount,
                            unreadCount = unreadCount,
                            deletedCount = deletedCount,
                            autoReplyRules = autoReplyRules,
                            activeRuleCount = activeRuleCount,
                            scheduledReminders = scheduledReminders,
                            pendingReminderCount = pendingReminderCount,
                            recentDirectChats = recentDirectChats,
                            statusItems = statusItems,
                            isScanningStatuses = isScanningStatuses,
                            splitChunks = splitChunks,
                            isSplittingVideo = isSplittingVideo,
                            splitProgress = splitProgress,
                            splitError = splitError,
                            onOpenNotificationSettings = {
                                PermissionAndIntentHelper.openNotificationListenerSettings(this)
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleIncomingShareIntent(intent)
    }
}

@Composable
private fun WAToolkitMainShell(
    viewModel: WAToolkitViewModel,
    biometricAvailable: Boolean,
    settings: com.example.data.prefs.ToolkitSettings,
    notificationAccessGranted: Boolean,
    capturedMessages: List<com.example.data.local.CapturedMessageEntity>,
    messageCount: Int,
    unreadCount: Int,
    deletedCount: Int,
    autoReplyRules: List<com.example.data.local.AutoReplyRuleEntity>,
    activeRuleCount: Int,
    scheduledReminders: List<com.example.data.local.ScheduledReminderEntity>,
    pendingReminderCount: Int,
    recentDirectChats: List<com.example.data.local.RecentDirectChatEntity>,
    statusItems: List<com.example.util.StatusMediaItem>,
    isScanningStatuses: Boolean,
    splitChunks: List<com.example.util.SplitVideoChunk>,
    isSplittingVideo: Boolean,
    splitProgress: Float,
    splitError: String?,
    onOpenNotificationSettings: () -> Unit
) {
    val s = LocalStrings.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val bridgeHealth by viewModel.bridgeHealth.collectAsStateWithLifecycle()
    val bridgeLastError by viewModel.bridgeLastError.collectAsStateWithLifecycle()
    val pendingSharedVideoUri by viewModel.pendingSharedVideoUri.collectAsStateWithLifecycle()
    val pendingNavRoute by viewModel.pendingNavRoute.collectAsStateWithLifecycle()
    val pendingDirectChatPrefill by viewModel.pendingDirectChatPrefill.collectAsStateWithLifecycle()

    val navItems = listOf(
        NavTabItem(ViewOnceRoute, s.navWebHub, Icons.Filled.Language, Icons.Outlined.Language, "nav_web_hub"),
        NavTabItem(LogsRoute, s.navAntiDelete, Icons.Filled.DeleteSweep, Icons.Outlined.DeleteSweep, "nav_logs"),
        NavTabItem(StatusRoute(), s.navStatus, Icons.Filled.DownloadForOffline, Icons.Outlined.DownloadForOffline, "nav_status"),
        NavTabItem(ChatRoute, s.navChat, Icons.AutoMirrored.Filled.Send, Icons.AutoMirrored.Outlined.Send, "nav_chat"),
        NavTabItem(QueueRoute, s.navAutomation, Icons.AutoMirrored.Filled.ScheduleSend, Icons.AutoMirrored.Outlined.ScheduleSend, "nav_queue"),
        NavTabItem(HomeRoute, s.navOverview, Icons.Filled.Home, Icons.Outlined.Home, "nav_home")
    )

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingNavRoute) {
        when (pendingNavRoute) {
            "status_hd" -> {
                navController.navigate(StatusRoute(2))
                viewModel.consumePendingNavRoute()
            }
            "sound_sticker" -> {
                navController.navigate(SoundStickerRoute)
                viewModel.consumePendingNavRoute()
            }
            "direct_chat" -> {
                navigateToTab(ChatRoute)
                viewModel.consumePendingNavRoute()
            }
        }
    }

    val cartoonTheme = LocalCartoonTheme.current

    RainyForestBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 640.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                bottomBar = {
                    if (!useRail) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(cartoonTheme.outlineThicknessDp.dp)
                                    .background(cartoonTheme.inkBorderColor)
                            )
                            NavigationBar(
                                containerColor = cartoonTheme.surfaceColor,
                                tonalElevation = 0.dp
                            ) {
                                navItems.forEach { item ->
                                    val selected = currentDestination?.hasRoute(item.route::class) == true
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(item.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = cartoonTheme.onPrimaryAccent,
                                            selectedTextColor = cartoonTheme.textPrimary,
                                            indicatorColor = cartoonTheme.primaryAccent,
                                            unselectedIconColor = cartoonTheme.textSecondary,
                                            unselectedTextColor = cartoonTheme.textSecondary
                                        ),
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = cartoonTheme.surfaceColor,
                            modifier = Modifier.fillMaxHeight().statusBarsPadding()
                        ) {
                            navItems.forEach { item ->
                                val selected = currentDestination?.hasRoute(item.route::class) == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(item.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = { Text(item.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = cartoonTheme.onPrimaryAccent,
                                        selectedTextColor = cartoonTheme.textPrimary,
                                        indicatorColor = cartoonTheme.primaryAccent,
                                        unselectedIconColor = cartoonTheme.textSecondary,
                                        unselectedTextColor = cartoonTheme.textSecondary
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(cartoonTheme.outlineThicknessDp.dp)
                                .background(cartoonTheme.inkBorderColor)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ViewOnceRoute
                        ) {
                            composable<HomeRoute> {
                                DashboardScreen(
                                    language = settings.language,
                                    notificationAccessGranted = notificationAccessGranted,
                                    hasPinConfigured = settings.hasPinConfigured,
                                    focusModeEnabled = settings.focusModeEnabled,
                                    bridgeHealth = bridgeHealth,
                                    messageCount = messageCount,
                                    unreadCount = unreadCount,
                                    deletedCount = deletedCount,
                                    activeRuleCount = activeRuleCount,
                                    pendingReminderCount = pendingReminderCount,
                                    onToggleLanguage = viewModel::toggleLanguage,
                                    onToggleFocusMode = viewModel::setFocusModeEnabled,
                                    onLockNow = viewModel::lockNow,
                                    onOpenNotificationSettings = onOpenNotificationSettings,
                                    onNavigateToLogs = { navigateToTab(LogsRoute) },
                                    onNavigateToStatus = { navigateToTab(StatusRoute(0)) },
                                    onNavigateToHdPrep = { navController.navigate(StatusRoute(2)) },
                                    onNavigateToSoundSticker = { navController.navigate(SoundStickerRoute) },
                                    onNavigateToViewOnce = { navigateToTab(ViewOnceRoute) },
                                    onNavigateToThemeStudio = { navController.navigate(ThemeStudioRoute) },
                                    onNavigateToDirectChat = { navigateToTab(ChatRoute) },
                                    onNavigateToAutomation = { navigateToTab(QueueRoute) },
                                    onNavigateToTools = { navController.navigate(ToolsRoute) }
                                )
                            }
                            composable<LogsRoute> {
                                AntiDeleteScreen(
                                    messages = capturedMessages,
                                    unreadCount = unreadCount,
                                    focusModeEnabled = settings.focusModeEnabled,
                                    notificationAccessGranted = notificationAccessGranted,
                                    onOpenNotificationSettings = onOpenNotificationSettings,
                                    onMarkRead = viewModel::markMessageRead,
                                    onMarkAllRead = viewModel::markAllMessagesRead,
                                    onQuickReply = viewModel::sendQuickReplyOrFallback,
                                    onOpenDirectChat = { phoneDigits, msg ->
                                        viewModel.setDirectChatPrefill(phoneDigits, msg)
                                        navigateToTab(ChatRoute)
                                    },
                                    onSaveNoteToVault = viewModel::saveAlertAsVaultNote,
                                    onFetchViewOnce = {
                                        viewModel.loadRecentBridgeViewOnce(settings.bridgeUrl, settings.bridgeToken)
                                        navigateToTab(ViewOnceRoute)
                                    },
                                    onDeleteMessage = viewModel::deleteCapturedMessage,
                                    onClearAll = viewModel::clearAllCapturedMessages
                                )
                            }
                            composable<StatusRoute> { backStackEntry ->
                                val routeArgs = backStackEntry.toRoute<StatusRoute>()
                                val hdSourceSummary by viewModel.hdSourceSummary.collectAsStateWithLifecycle()
                                val hdFramingMode by viewModel.hdFramingMode.collectAsStateWithLifecycle()
                                val hdSplitLongVideo by viewModel.hdSplitLongVideo.collectAsStateWithLifecycle()
                                val hdPreparedAssets by viewModel.hdPreparedAssets.collectAsStateWithLifecycle()
                                val isPreparingHd by viewModel.isPreparingHd.collectAsStateWithLifecycle()
                                val hdPrepProgress by viewModel.hdPrepProgress.collectAsStateWithLifecycle()
                                val hdPrepError by viewModel.hdPrepError.collectAsStateWithLifecycle()

                                StatusSaverScreen(
                                    initialTab = routeArgs.initialTab,
                                    statusTreeUri = settings.statusTreeUri,
                                    statusItems = statusItems,
                                    isScanning = isScanningStatuses,
                                    splitChunks = splitChunks,
                                    isSplitting = isSplittingVideo,
                                    splitProgress = splitProgress,
                                    splitError = splitError,
                                    hdSourceSummary = hdSourceSummary,
                                    hdFramingMode = hdFramingMode,
                                    hdSplitLongVideo = hdSplitLongVideo,
                                    hdPreparedAssets = hdPreparedAssets,
                                    isPreparingHd = isPreparingHd,
                                    hdPrepProgress = hdPrepProgress,
                                    hdPrepError = hdPrepError,
                                    onFolderPicked = viewModel::onStatusFolderPicked,
                                    onRescan = { viewModel.rescanStatuses() },
                                    onSaveStatus = viewModel::saveStatusToGallery,
                                    onSplitVideo = viewModel::splitVideo,
                                    onPickHdMedia = viewModel::inspectMediaForHd,
                                    onSetHdFramingMode = viewModel::setHdFramingMode,
                                    onSetHdSplitLongVideo = viewModel::setHdSplitLongVideo,
                                    onPrepareHdExport = viewModel::prepareAndExportHdStatus
                                )
                            }
                            composable<SoundStickerRoute> {
                                val sourceInfo by viewModel.stickerVideoInfo.collectAsStateWithLifecycle()
                                val exportResult by viewModel.stickerExportResult.collectAsStateWithLifecycle()
                                val isRendering by viewModel.isRenderingSticker.collectAsStateWithLifecycle()
                                val renderProgress by viewModel.stickerRenderProgress.collectAsStateWithLifecycle()
                                val renderError by viewModel.stickerRenderError.collectAsStateWithLifecycle()

                                SoundStickerScreen(
                                    sourceInfo = sourceInfo,
                                    exportResult = exportResult,
                                    isRendering = isRendering,
                                    renderProgress = renderProgress,
                                    renderError = renderError,
                                    onBack = { navController.popBackStack() },
                                    onPickVideo = viewModel::inspectVideoForSticker,
                                    onCreateSticker = viewModel::createSoundSticker
                                )
                            }
                            composable<ViewOnceRoute> {
                                val recentBridgeItems by viewModel.bridgeRecentItems.collectAsStateWithLifecycle()
                                val pairingCode by viewModel.pairingCode.collectAsStateWithLifecycle()
                                val vaultItems by viewModel.vaultItems.collectAsStateWithLifecycle()
                                val vaultNotes by viewModel.vaultNotes.collectAsStateWithLifecycle()
                                val savedReplies by viewModel.savedReplies.collectAsStateWithLifecycle()
                                val vipSenders by viewModel.vipSenders.collectAsStateWithLifecycle()
                                val batchSendState by viewModel.batchSendState.collectAsStateWithLifecycle()
                                val bridgeBotLogs by viewModel.bridgeBotLogs.collectAsStateWithLifecycle()
                                val isBusy by viewModel.isViewOnceBusy.collectAsStateWithLifecycle()
                                val statusMessage by viewModel.viewOnceStatus.collectAsStateWithLifecycle()
                                val errorMessage by viewModel.viewOnceError.collectAsStateWithLifecycle()

                                ViewOnceFetcherScreen(
                                    settings = settings,
                                    bridgeHealth = bridgeHealth,
                                    bridgeLastError = bridgeLastError,
                                    pairingCode = pairingCode,
                                    recentBridgeItems = recentBridgeItems,
                                    vaultItems = vaultItems,
                                    vaultNotes = vaultNotes,
                                    savedReplies = savedReplies,
                                    vipSenders = vipSenders,
                                    autoReplyRules = autoReplyRules,
                                    scheduledReminders = scheduledReminders,
                                    capturedMessages = capturedMessages,
                                    statusItems = statusItems,
                                    batchSendState = batchSendState,
                                    bridgeBotLogs = bridgeBotLogs,
                                    isBusy = isBusy,
                                    statusMessage = statusMessage,
                                    errorMessage = errorMessage,
                                    showBackButton = false,
                                    onBack = { navigateToTab(HomeRoute) },
                                    onOpenDirectChat = { navigateToTab(ChatRoute) },
                                    onOpenAutomation = { navigateToTab(QueueRoute) },
                                    onOpenSoundSticker = { navController.navigate(SoundStickerRoute) },
                                    onOpenHdPrep = { navController.navigate(StatusRoute(2)) },
                                    onOpenThemeStudio = { navController.navigate(ThemeStudioRoute) },
                                    onLockAppNow = viewModel::lockNow,
                                    onCheckBridgeHealth = viewModel::checkBridgeHealth,
                                    onDismissBridgeError = viewModel::dismissBridgeError,
                                    onGeneratePairingCode = viewModel::requestBridgePairingCode,
                                    onResetBridgeSession = viewModel::resetBridgeSession,
                                    onLoadRecentIds = viewModel::loadRecentBridgeViewOnce,
                                    onExtractViewOnce = viewModel::extractViewOnceToVault,
                                    onAddVaultNote = viewModel::addVaultNote,
                                    onDeleteVaultNote = viewModel::deleteVaultNote,
                                    onBackupVaultJson = viewModel::exportVaultBackup,
                                    onExportVaultTxt = viewModel::exportVaultTextBackup,
                                    onExportVaultItem = viewModel::exportVaultItemToGallery,
                                    onDeleteVaultItem = viewModel::deleteVaultItem,
                                    onTogglePrivacyBlur = viewModel::setWebPrivacyBlurEnabled,
                                    onAddSavedReply = viewModel::addSavedReply,
                                    onDeleteSavedReply = viewModel::deleteSavedReply,
                                    onStartSafeBatchSend = viewModel::startSafeBatchSend,
                                    onStopSafeBatchSend = viewModel::stopSafeBatchSend,
                                    onUpdateRateLimit = viewModel::setRateLimitConfig,
                                    onToggleFocusMode = viewModel::setFocusModeEnabled,
                                    onSaveAwayReplyText = viewModel::setAwayAutoReplyText,
                                    onToggleAutoReplyRule = viewModel::toggleAutoReplyRule,
                                    onScheduleQuickFollowUp = viewModel::scheduleQuickFollowUp,
                                    onDeleteReminder = viewModel::deleteReminder,
                                    onAddVipSender = viewModel::addVipSender,
                                    onDeleteVipSender = viewModel::deleteVipSender,
                                    onUpdateBotStudioConfig = viewModel::updateBotStudioConfig,
                                    onRefreshBridgeBotLogs = { viewModel.refreshBridgeBotLogs() }
                                )
                            }
                            composable<ChatRoute> {
                                DirectChatScreen(
                                    recentChats = recentDirectChats,
                                    prefillPhone = pendingDirectChatPrefill?.first,
                                    prefillMessage = pendingDirectChatPrefill?.second,
                                    onConsumePrefill = viewModel::clearDirectChatPrefill,
                                    onRecordDirectChat = viewModel::recordDirectChat,
                                    onDeleteRecent = viewModel::deleteRecentDirectChat
                                )
                            }
                            composable<QueueRoute> {
                                AutomationScreen(
                                    autoReplyEnabled = settings.autoReplyEnabled,
                                    notificationAccessGranted = notificationAccessGranted,
                                    rules = autoReplyRules,
                                    reminders = scheduledReminders,
                                    onToggleMasterAutoReply = viewModel::setAutoReplyEnabled,
                                    onOpenNotificationSettings = onOpenNotificationSettings,
                                    onAddRule = viewModel::addAutoReplyRule,
                                    onToggleRule = viewModel::toggleAutoReplyRule,
                                    onDeleteRule = viewModel::deleteAutoReplyRule,
                                    onAddReminder = viewModel::addScheduledReminder,
                                    onDeleteReminder = viewModel::deleteReminder
                                )
                            }
                            composable<ThemeStudioRoute> {
                                ThemeStudioScreen(
                                    settings = settings,
                                    onSelectPreset = viewModel::selectComicPreset,
                                    onUpdateCustomTheme = viewModel::updateCustomTheme,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                            composable<ToolsRoute> {
                                TextToolsAndSecurityScreen(
                                    settings = settings,
                                    biometricAvailable = biometricAvailable,
                                    onSetLanguage = viewModel::setLanguage,
                                    onSavePin = viewModel::savePin,
                                    onTogglePinLock = viewModel::setPinLockEnabled,
                                    onToggleBiometric = viewModel::setBiometricEnabled,
                                    onLockNow = viewModel::lockNow,
                                    onSelectComicPreset = viewModel::selectComicPreset,
                                    onUpdateCustomTheme = viewModel::updateCustomTheme
                                )
                            }
                        }
                    }
                }
            }

            if (pendingSharedVideoUri != null) {
                ComicDialog(
                    onDismissRequest = viewModel::dismissSharedVideoHandoff,
                    title = s.shareHandoffTitle,
                    badgeText = "SHARE",
                    content = {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(s.shareHandoffDesc, color = cartoonTheme.textSecondary, style = MaterialTheme.typography.bodySmall)
                            CartoonButton(
                                onClick = viewModel::handoffSharedVideoToHd,
                                containerColor = cartoonTheme.primaryAccent,
                                contentColor = cartoonTheme.onPrimaryAccent,
                                modifier = Modifier.fillMaxWidth().testTag("handoff_hd_status_btn")
                            ) {
                                Icon(Icons.Filled.HighQuality, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.chooseHdStatusBtn)
                            }
                            OutlinedButton(
                                onClick = viewModel::handoffSharedVideoToSoundSticker,
                                border = BorderStroke(2.dp, cartoonTheme.inkBorderColor),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("handoff_sound_sticker_btn")
                            ) {
                                Icon(Icons.Filled.MovieCreation, contentDescription = null, tint = cartoonTheme.textPrimary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.chooseSoundStickerBtn, color = cartoonTheme.textPrimary)
                            }
                        }
                    },
                    buttons = {
                        TextButton(onClick = viewModel::dismissSharedVideoHandoff) {
                            Text(s.cancel, color = cartoonTheme.textPrimary)
                        }
                    }
                )
            }
        }
    }
}
