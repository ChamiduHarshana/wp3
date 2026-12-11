package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AutoReplyRuleEntity
import com.example.data.local.CapturedMessageEntity
import com.example.data.local.SavedReplyEntity
import com.example.data.local.ScheduledReminderEntity
import com.example.data.local.VaultNoteEntity
import com.example.data.local.VipSenderEntity
import com.example.data.prefs.ToolkitSettings
import com.example.ui.components.CartoonButton
import com.example.ui.components.ComicCard
import com.example.ui.components.ComicDialog
import com.example.ui.components.SpeechBadge
import com.example.ui.components.comicTextFieldColors
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalCartoonTheme
import com.example.ui.viewmodel.BatchSendState
import com.example.util.BridgeBotLogItem
import com.example.util.BridgeHealthStatus
import com.example.util.PermissionAndIntentHelper
import com.example.util.StatusMediaItem
import com.example.util.VaultMediaItem
import com.example.util.WebModeHelpers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WebModeToolsSheet(
    initialTab: Int = 0,
    settings: ToolkitSettings,
    bridgeHealth: BridgeHealthStatus,
    savedReplies: List<SavedReplyEntity>,
    vipSenders: List<VipSenderEntity>,
    autoReplyRules: List<AutoReplyRuleEntity>,
    scheduledReminders: List<ScheduledReminderEntity>,
    capturedMessages: List<CapturedMessageEntity>,
    vaultNotes: List<VaultNoteEntity>,
    vaultItems: List<VaultMediaItem>,
    statusItems: List<StatusMediaItem>,
    batchSendState: BatchSendState,
    bridgeBotLogs: List<BridgeBotLogItem>,
    voiceSpeed: Float,
    playingAudioPath: String?,
    onVoiceSpeedChange: (Float) -> Unit,
    onPlayVaultAudio: (VaultMediaItem) -> Unit,
    onDismiss: () -> Unit,
    onOpenDirectChat: () -> Unit,
    onOpenAutomation: () -> Unit,
    onJumpToVault: () -> Unit,
    onCheckBridgeHealth: () -> Unit,
    onAddSavedReply: (title: String, body: String, category: String) -> Unit,
    onDeleteSavedReply: (Long) -> Unit,
    onStartSafeBatchSend: (recipientsRaw: String, templateText: String) -> Unit,
    onStopSafeBatchSend: () -> Unit,
    onUpdateRateLimit: (delaySec: Int, dailyCap: Int) -> Unit,
    onToggleFocusMode: (Boolean) -> Unit,
    onSaveAwayReplyText: (String) -> Unit,
    onToggleAutoReplyRule: (AutoReplyRuleEntity) -> Unit,
    onScheduleQuickFollowUp: (contact: String, phone: String, delayMin: Long, note: String) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onAddVipSender: (senderKey: String, note: String) -> Unit,
    onDeleteVipSender: (Long) -> Unit,
    onAddVaultNote: (title: String, body: String) -> Unit,
    onBackupVaultJson: () -> Unit,
    onExportVaultTxt: () -> Unit,
    onUpdateBotStudioConfig: (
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
        syncToBridge: Boolean
    ) -> Unit,
    onRefreshBridgeBotLogs: () -> Unit,
    onOpenSoundSticker: () -> Unit,
    onOpenHdPrep: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenFloatingVideoPlayer: () -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 4)) }

    var showAddSnippetDialog by remember { mutableStateOf(false) }
    var newSnippetTitle by remember { mutableStateOf("") }
    var newSnippetBody by remember { mutableStateOf("") }
    var newSnippetCategory by remember { mutableStateOf("General") }

    val drawerTabs = listOf(
        s.drawerTabMessaging,
        s.drawerTabAutomation,
        s.drawerTabMedia,
        s.drawerTabSearchExport,
        s.drawerTabBotStudio
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = theme.backgroundColor,
        contentColor = theme.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = s.webModeTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary
                    )
                    SpeechBadge(text = "20 TOOLS", containerColor = theme.tertiaryAccent, color = theme.inkBorderColor, dotVisible = false, showTail = false)
                }
                TextButton(onClick = onDismiss) {
                    Text(s.cancel, color = theme.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            val tabShape = RoundedCornerShape(16.dp)
            val tabIndicatorColor = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
            SecondaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = theme.surfaceColor,
                contentColor = tabIndicatorColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(tabShape)
                    .border(BorderStroke(2.5.dp, theme.inkBorderColor), tabShape)
            ) {
                drawerTabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        text = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        selectedContentColor = tabIndicatorColor,
                        unselectedContentColor = theme.textSecondary,
                        modifier = Modifier.testTag("drawer_tab_$idx")
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when (selectedTab) {
                0 -> DrawerMessagingTab(
                    settings = settings,
                    savedReplies = savedReplies,
                    batchSendState = batchSendState,
                    onOpenDirectChat = {
                        onDismiss()
                        onOpenDirectChat()
                    },
                    onOpenAddSnippet = { showAddSnippetDialog = true },
                    onDeleteSnippet = onDeleteSavedReply,
                    onStartSafeBatchSend = onStartSafeBatchSend,
                    onStopSafeBatchSend = onStopSafeBatchSend,
                    onUpdateRateLimit = onUpdateRateLimit,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )

                1 -> DrawerAutomationTab(
                    settings = settings,
                    autoReplyRules = autoReplyRules,
                    scheduledReminders = scheduledReminders,
                    onToggleFocusMode = onToggleFocusMode,
                    onSaveAwayReplyText = onSaveAwayReplyText,
                    onToggleAutoReplyRule = onToggleAutoReplyRule,
                    onScheduleQuickFollowUp = onScheduleQuickFollowUp,
                    onDeleteReminder = onDeleteReminder,
                    onOpenAutomation = {
                        onDismiss()
                        onOpenAutomation()
                    },
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )

                2 -> DrawerMediaAndVipTab(
                    vaultItems = vaultItems,
                    statusItems = statusItems,
                    vipSenders = vipSenders,
                    voiceSpeed = voiceSpeed,
                    playingAudioPath = playingAudioPath,
                    onVoiceSpeedChange = onVoiceSpeedChange,
                    onPlayVaultAudio = onPlayVaultAudio,
                    onJumpToVault = {
                        onDismiss()
                        onJumpToVault()
                    },
                    onOpenSoundSticker = {
                        onDismiss()
                        onOpenSoundSticker()
                    },
                    onOpenHdPrep = {
                        onDismiss()
                        onOpenHdPrep()
                    },
                    onOpenThemeStudio = {
                        onDismiss()
                        onOpenThemeStudio()
                    },
                    onOpenFloatingVideoPlayer = {
                        onDismiss()
                        onOpenFloatingVideoPlayer()
                    },
                    onAddVipSender = onAddVipSender,
                    onDeleteVipSender = onDeleteVipSender,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )

                3 -> DrawerSearchAndExportTab(
                    bridgeHealth = bridgeHealth,
                    capturedMessages = capturedMessages,
                    vaultNotes = vaultNotes,
                    onCheckBridgeHealth = onCheckBridgeHealth,
                    onAddVaultNote = onAddVaultNote,
                    onBackupVaultJson = onBackupVaultJson,
                    onExportVaultTxt = onExportVaultTxt,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )

                else -> DrawerBotStudioTab(
                    settings = settings,
                    bridgeHealth = bridgeHealth,
                    bridgeBotLogs = bridgeBotLogs,
                    onUpdateBotStudioConfig = onUpdateBotStudioConfig,
                    onRefreshBridgeBotLogs = onRefreshBridgeBotLogs,
                    modifier = Modifier.fillMaxWidth().weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showAddSnippetDialog) {
        val categories = listOf("General", "Payment", "Price", "Address")
        ComicDialog(
            onDismissRequest = { showAddSnippetDialog = false },
            title = s.addSnippetBtn,
            badgeText = "REPLY",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = newSnippetCategory == cat,
                                onClick = { newSnippetCategory = cat },
                                label = { Text(cat) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = theme.primaryAccent,
                                    selectedLabelColor = theme.onPrimaryAccent,
                                    containerColor = theme.surfaceElevatedColor,
                                    labelColor = theme.textPrimary
                                ),
                                border = BorderStroke(2.dp, theme.inkBorderColor)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newSnippetTitle,
                        onValueChange = { newSnippetTitle = it },
                        placeholder = { Text(s.noteTitleHint, color = theme.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = comicTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("snippet_title_input")
                    )
                    OutlinedTextField(
                        value = newSnippetBody,
                        onValueChange = { newSnippetBody = it },
                        placeholder = { Text(s.replyBodyHint, color = theme.textSecondary) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(12.dp),
                        colors = comicTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("snippet_body_input")
                    )
                }
            },
            buttons = {
                TextButton(onClick = { showAddSnippetDialog = false }) {
                    Text(s.cancel, color = theme.textSecondary)
                }
                Spacer(modifier = Modifier.width(6.dp))
                CartoonButton(
                    onClick = {
                        if (newSnippetBody.isNotBlank()) {
                            onAddSavedReply(newSnippetTitle.trim(), newSnippetBody.trim(), newSnippetCategory)
                            newSnippetTitle = ""
                            newSnippetBody = ""
                            showAddSnippetDialog = false
                            Toast.makeText(context, s.savedToVaultNoteToast, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.testTag("save_snippet_btn")
                ) {
                    Text(s.save)
                }
            }
        )
    }
}

@Composable
private fun DrawerMessagingTab(
    settings: ToolkitSettings,
    savedReplies: List<SavedReplyEntity>,
    batchSendState: BatchSendState,
    onOpenDirectChat: () -> Unit,
    onOpenAddSnippet: () -> Unit,
    onDeleteSnippet: (Long) -> Unit,
    onStartSafeBatchSend: (recipientsRaw: String, templateText: String) -> Unit,
    onStopSafeBatchSend: () -> Unit,
    onUpdateRateLimit: (delaySec: Int, dailyCap: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current
    var recipientsRaw by remember { mutableStateOf("") }
    var batchTemplate by remember { mutableStateOf("") }
    var delaySlider by remember(settings.safeSendDelaySec) { mutableFloatStateOf(settings.safeSendDelaySec.toFloat()) }
    var capSlider by remember(settings.dailySendCap) { mutableFloatStateOf(settings.dailySendCap.toFloat()) }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tool 1: Quick Unsaved Chat Launcher
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.directChatTitle, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                        Text(s.directChatSubtitle, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    CartoonButton(
                        onClick = onOpenDirectChat,
                        modifier = Modifier.testTag("drawer_direct_chat_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.actionDirectChat)
                    }
                }
            }
        }

        // Tool 2: One-Tap Saved Reply Snippets
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${s.savedSnippetsTitle} (${savedReplies.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = theme.textPrimary
                    )
                    TextButton(
                        onClick = onOpenAddSnippet,
                        modifier = Modifier.testTag("drawer_add_snippet_btn")
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.addSnippetBtn, color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor)
                    }
                }
                if (savedReplies.isEmpty()) {
                    Text(s.vaultNotesEmpty, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedReplies.forEach { snippet ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${snippet.category} • ${snippet.title}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = snippet.body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        PermissionAndIntentHelper.copyToClipboard(context, snippet.title, snippet.body)
                                        Toast.makeText(context, s.copiedToast, Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = s.copyBtn, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    onClick = { PermissionAndIntentHelper.shareText(context, snippet.body, preferWhatsApp = true) }
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = s.shareWhatsAppBtn, tint = theme.secondaryAccent, modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Tool 3 & Tool 20: Controlled Batch Sender + Rate-Limit Guard
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, tint = theme.tertiaryAccent, modifier = Modifier.size(18.dp))
                    Text(s.rateLimitGuardTitle, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${s.sendDelaySecLabel}: ${delaySlider.roundToInt()}s  •  ${s.dailyCapLabel}: ${settings.dailySendCount}/${capSlider.roundToInt()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textPrimary
                )
                Slider(
                    value = delaySlider,
                    onValueChange = { delaySlider = it },
                    onValueChangeFinished = { onUpdateRateLimit(delaySlider.roundToInt(), capSlider.roundToInt()) },
                    valueRange = 4f..30f,
                    colors = SliderDefaults.colors(thumbColor = theme.primaryAccent, activeTrackColor = theme.primaryAccent)
                )
                Slider(
                    value = capSlider,
                    onValueChange = { capSlider = it },
                    onValueChangeFinished = { onUpdateRateLimit(delaySlider.roundToInt(), capSlider.roundToInt()) },
                    valueRange = 5f..100f,
                    colors = SliderDefaults.colors(thumbColor = theme.secondaryAccent, activeTrackColor = theme.secondaryAccent)
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(s.batchSenderTitle, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = recipientsRaw,
                    onValueChange = { recipientsRaw = it },
                    placeholder = { Text(s.batchRecipientsHint, color = theme.textSecondary) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("batch_recipients_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = batchTemplate,
                    onValueChange = { batchTemplate = it },
                    placeholder = { Text(s.batchMessageHint, color = theme.textSecondary) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("batch_message_input")
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    CartoonButton(
                        onClick = { onStartSafeBatchSend(recipientsRaw, batchTemplate) },
                        enabled = !batchSendState.isRunning,
                        modifier = Modifier.weight(1f).testTag("start_batch_btn")
                    ) {
                        Text(s.startBatchBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (batchSendState.isRunning) {
                        OutlinedButton(
                            onClick = onStopSafeBatchSend,
                            border = BorderStroke(2.dp, theme.dangerAccent),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(48.dp).testTag("stop_batch_btn")
                        ) {
                            Text(s.stopBatchBtn, color = theme.dangerAccent)
                        }
                    }
                }
                if (batchSendState.isRunning && batchSendState.totalCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { batchSendState.sentCount.toFloat() / batchSendState.totalCount.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                        color = theme.primaryAccent,
                        trackColor = theme.surfaceElevatedColor
                    )
                }
                batchSendState.statusText?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor)
                }
                batchSendState.errorText?.let {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = theme.dangerAccent)
                }
            }
        }
    }
}

@Composable
private fun DrawerAutomationTab(
    settings: ToolkitSettings,
    autoReplyRules: List<AutoReplyRuleEntity>,
    scheduledReminders: List<ScheduledReminderEntity>,
    onToggleFocusMode: (Boolean) -> Unit,
    onSaveAwayReplyText: (String) -> Unit,
    onToggleAutoReplyRule: (AutoReplyRuleEntity) -> Unit,
    onScheduleQuickFollowUp: (contact: String, phone: String, delayMin: Long, note: String) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onOpenAutomation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current
    var awayText by remember(settings.awayAutoReplyText) { mutableStateOf(settings.awayAutoReplyText) }
    var followUpName by remember { mutableStateOf("") }
    var followUpPhone by remember { mutableStateOf("") }
    var followUpNote by remember { mutableStateOf("") }
    val timeFormat = remember { SimpleDateFormat("MMM dd HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tool 11: Away / Focus Mode Auto-Reply Preset
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Filled.DoNotDisturbOn,
                            contentDescription = null,
                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(s.awayPresetTitle, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                    }
                    Switch(
                        checked = settings.focusModeEnabled,
                        onCheckedChange = onToggleFocusMode,
                        colors = SwitchDefaults.colors(checkedThumbColor = theme.onPrimaryAccent, checkedTrackColor = theme.primaryAccent)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = awayText,
                    onValueChange = { awayText = it },
                    placeholder = { Text(s.awayPresetHint, color = theme.textSecondary) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("away_preset_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                CartoonButton(
                    onClick = {
                        onSaveAwayReplyText(awayText)
                        Toast.makeText(context, s.savedToVaultNoteToast, Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Text(s.save)
                }
            }
        }

        // Tool 13: Chat Follow-Up Reminder Timer (15m / 1h / Tomorrow)
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, tint = theme.tertiaryAccent, modifier = Modifier.size(18.dp))
                    Text(s.followUpTitle, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = followUpName,
                        onValueChange = { followUpName = it },
                        placeholder = { Text(s.recipientNameHint, color = theme.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = comicTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = followUpPhone,
                        onValueChange = { followUpPhone = it.filter { c -> c.isDigit() || c == '+' } },
                        placeholder = { Text(s.pairingPhoneHint, color = theme.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = comicTextFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = followUpNote,
                    onValueChange = { followUpNote = it },
                    placeholder = { Text(s.noteBodyHint, color = theme.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(s.followUp15m to 15L, s.followUp1h to 60L, s.followUpTomorrow to 1440L).forEach { (label, mins) ->
                        OutlinedButton(
                            onClick = {
                                onScheduleQuickFollowUp(followUpName, followUpPhone, mins, followUpNote)
                                Toast.makeText(context, "$label scheduled!", Toast.LENGTH_SHORT).show()
                                followUpNote = ""
                            },
                            border = BorderStroke(2.dp, theme.inkBorderColor),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(label, color = theme.textPrimary, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Tool 8 & Tool 9: Auto-Reply Rules & Queued Reminders
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${s.automationTitle} (${autoReplyRules.size} / ${scheduledReminders.size})", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                    TextButton(onClick = onOpenAutomation) {
                        Text(s.navAutomation, color = theme.secondaryAccent)
                    }
                }
                autoReplyRules.take(3).forEach { rule ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${rule.triggerType}: ${rule.keyword.ifBlank { "*" }}", style = MaterialTheme.typography.labelMedium, color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor)
                            Text(rule.replyText, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Switch(
                            checked = rule.isActive,
                            onCheckedChange = { onToggleAutoReplyRule(rule) },
                            colors = SwitchDefaults.colors(checkedThumbColor = theme.onPrimaryAccent, checkedTrackColor = theme.primaryAccent)
                        )
                    }
                }
                scheduledReminders.take(3).forEach { rem ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${rem.recipientName} • ${timeFormat.format(Date(rem.scheduledAt))}",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.tertiaryAccent
                            )
                            Text(rem.messageText, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { onDeleteReminder(rem.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerMediaAndVipTab(
    vaultItems: List<VaultMediaItem>,
    statusItems: List<StatusMediaItem>,
    vipSenders: List<VipSenderEntity>,
    voiceSpeed: Float,
    playingAudioPath: String?,
    onVoiceSpeedChange: (Float) -> Unit,
    onPlayVaultAudio: (VaultMediaItem) -> Unit,
    onJumpToVault: () -> Unit,
    onOpenSoundSticker: () -> Unit,
    onOpenHdPrep: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenFloatingVideoPlayer: () -> Unit,
    onAddVipSender: (senderKey: String, note: String) -> Unit,
    onDeleteVipSender: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    var mediaFilter by remember { mutableStateOf("ALL") }
    var newVipSender by remember { mutableStateOf("") }
    var newVipNote by remember { mutableStateOf("") }

    val filteredVault = remember(vaultItems, mediaFilter) {
        when (mediaFilter) {
            "PHOTOS" -> vaultItems.filter { it.mediaType == "image" }
            "VIDEOS" -> vaultItems.filter { it.mediaType == "video" }
            "DOCS" -> vaultItems.filter { it.mediaType == "backup" }
            "AUDIO" -> vaultItems.filter { it.mediaType == "audio" }
            else -> vaultItems
        }
    }
    val audioItems = remember(vaultItems) { vaultItems.filter { it.mediaType == "audio" } }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Under-Web Media, Call & Theme Quick Launchers
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Text("${s.drawerTabMedia} & Call Utilities", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CartoonButton(
                        onClick = onOpenSoundSticker,
                        modifier = Modifier.weight(1f).testTag("drawer_sound_sticker_btn")
                    ) {
                        Text(s.openSoundStickerAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CartoonButton(
                        onClick = onOpenHdPrep,
                        modifier = Modifier.weight(1f).testTag("drawer_hd_prep_btn")
                    ) {
                        Text(s.openHdPrepAction, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onOpenFloatingVideoPlayer,
                        border = BorderStroke(2.dp, theme.inkBorderColor),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.2f).height(46.dp).testTag("drawer_floating_call_video_btn")
                    ) {
                        Text(s.floatingCallVideoTitle, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = onOpenThemeStudio,
                        border = BorderStroke(2.dp, theme.inkBorderColor),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(0.8f).height(46.dp).testTag("drawer_theme_studio_btn")
                    ) {
                        Text(s.openThemeStudioAction, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Tool 4 & Tool 6: View-Once Quick Vault + Media Filter
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${s.vaultTitle} (${vaultItems.size}) • Status (${statusItems.size})", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                    TextButton(onClick = onJumpToVault) {
                        Text(s.tabVaultShort, color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor)
                    }
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to s.mediaFilterAll,
                        "PHOTOS" to s.mediaFilterPhotos,
                        "VIDEOS" to s.mediaFilterVideos,
                        "DOCS" to s.mediaFilterDocs,
                        "AUDIO" to s.mediaFilterAudio
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = mediaFilter == key,
                            onClick = { mediaFilter = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.primaryAccent,
                                selectedLabelColor = theme.onPrimaryAccent,
                                containerColor = theme.surfaceElevatedColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor)
                        )
                    }
                }
                if (filteredVault.isEmpty()) {
                    Text(s.vaultEmptyDesc, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                } else {
                    filteredVault.take(5).forEach { item ->
                        Text(
                            text = "• ${item.fileName} (${item.mediaType.uppercase()})",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Tool 7: Voice Note Speed Control & Audio Quick Preview
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Text(s.voiceSpeedTitle, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                        FilterChip(
                            selected = voiceSpeed == spd,
                            onClick = { onVoiceSpeedChange(spd) },
                            label = { Text("${spd}x") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.primaryAccent,
                                selectedLabelColor = theme.onPrimaryAccent,
                                containerColor = theme.surfaceElevatedColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor)
                        )
                    }
                }
                if (audioItems.isEmpty()) {
                    Text(s.vaultEmptyDesc, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                } else {
                    audioItems.take(4).forEach { audio ->
                        val playing = playingAudioPath == audio.file.absolutePath
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.AudioFile,
                                contentDescription = null,
                                tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = audio.fileName,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onPlayVaultAudio(audio) }) {
                                Icon(
                                    imageVector = if (playing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = if (playing) s.stopAudioBtn else s.playPreviewBtn,
                                    tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tool 10: VIP / Priority Senders
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = theme.tertiaryAccent, modifier = Modifier.size(18.dp))
                    Text("${s.vipSendersTitle} (${vipSenders.size})", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newVipSender,
                        onValueChange = { newVipSender = it },
                        placeholder = { Text(s.vipSenderHint, color = theme.textSecondary) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = comicTextFieldColors(),
                        modifier = Modifier.weight(1f).testTag("vip_sender_input")
                    )
                    CartoonButton(
                        onClick = {
                            if (newVipSender.isNotBlank()) {
                                onAddVipSender(newVipSender.trim(), newVipNote.trim())
                                newVipSender = ""
                                newVipNote = ""
                            }
                        }
                    ) {
                        Text(s.save)
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                vipSenders.forEach { vip ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("★ ${vip.senderKey}", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                        IconButton(onClick = { onDeleteVipSender(vip.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSearchAndExportTab(
    bridgeHealth: BridgeHealthStatus,
    capturedMessages: List<CapturedMessageEntity>,
    vaultNotes: List<VaultNoteEntity>,
    onCheckBridgeHealth: () -> Unit,
    onAddVaultNote: (title: String, body: String) -> Unit,
    onBackupVaultJson: () -> Unit,
    onExportVaultTxt: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL | UNREAD | DELETED | EDITED
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }

    val extractedLinks = remember(capturedMessages, vaultNotes) {
        WebModeHelpers.extractLinksFromMessages(capturedMessages, vaultNotes)
    }

    val filteredMessages = remember(capturedMessages, searchQuery, filterMode) {
        val q = searchQuery.trim().lowercase()
        capturedMessages.filter { m ->
            val modeOk = when (filterMode) {
                "UNREAD" -> !m.isRead
                "DELETED" -> m.isDeleted
                "EDITED" -> m.isEdited
                else -> true
            }
            val queryOk = q.isEmpty() ||
                m.sender.lowercase().contains(q) ||
                m.messageText.lowercase().contains(q) ||
                m.previousTexts.lowercase().contains(q)
            modeOk && queryOk
        }.take(25)
    }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Tool 19: Session Health & Connection Monitor
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Filled.HealthAndSafety,
                            contentDescription = null,
                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(s.sessionHealthTitle, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                    }
                    IconButton(onClick = onCheckBridgeHealth) {
                        Icon(Icons.Filled.Refresh, contentDescription = s.refresh, tint = theme.secondaryAccent, modifier = Modifier.size(18.dp))
                    }
                }
                val (badgeText, badgeColor, badgeBg) = when {
                    bridgeHealth.waConnected -> Triple("open", theme.onPrimaryAccent, theme.primaryAccent)
                    bridgeHealth.isOnline -> Triple(bridgeHealth.status, theme.inkBorderColor, theme.tertiaryAccent)
                    else -> Triple("offline", theme.dangerAccent, theme.dangerContainer)
                }
                SpeechBadge(text = badgeText.uppercase(), color = badgeColor, containerColor = badgeBg)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Phone: ${bridgeHealth.linkedPhone ?: "—"} • ${s.bridgeUptimeLabel}: ${bridgeHealth.uptimeSec}s • ${s.bridgeDbStatusLabel}: ${bridgeHealth.dbStatus} • Reconnects: ${bridgeHealth.reconnectAttempts}/${bridgeHealth.maxReconnectAttempts}",
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
                Text(
                    text = "Bridge Sends: ${bridgeHealth.bridgeDailySendCount}/${bridgeHealth.bridgeDailySendCap} • Plugins: ${bridgeHealth.pluginsLoaded} • Errors Logged: ${bridgeHealth.recentErrors.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary
                )
                bridgeHealth.lastError?.let { lastErr ->
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "[${lastErr.category}/${lastErr.code}] ${lastErr.userMessage}",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.dangerAccent
                    )
                }
            }
        }

        // Tool 16: Chat Export & Clean Reader (JSON & TXT)
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Text("${s.vaultTitle} Export", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = onBackupVaultJson,
                        border = BorderStroke(2.dp, theme.inkBorderColor),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("drawer_export_json_btn")
                    ) {
                        Icon(Icons.Filled.Backup, contentDescription = null, tint = theme.textPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.backupVaultBtn, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    CartoonButton(
                        onClick = onExportVaultTxt,
                        modifier = Modifier.weight(1f).testTag("drawer_export_txt_btn")
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.exportTxtBtn, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        // Tool 15: Important Info / Note Clipper
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.AutoMirrored.Filled.NoteAdd,
                        contentDescription = null,
                        tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(s.addNoteBtn, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = noteTitle,
                    onValueChange = { noteTitle = it },
                    placeholder = { Text(s.noteTitleHint, color = theme.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = noteBody,
                    onValueChange = { noteBody = it },
                    placeholder = { Text(s.noteBodyHint, color = theme.textSecondary) },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                CartoonButton(
                    onClick = {
                        if (noteBody.isNotBlank()) {
                            onAddVaultNote(noteTitle.trim(), noteBody.trim())
                            noteTitle = ""
                            noteBody = ""
                            Toast.makeText(context, s.savedToVaultNoteToast, Toast.LENGTH_SHORT).show()
                        }
                    }
                ) {
                    Text(s.save)
                }
            }
        }

        // Tool 14: Extracted Links & Domains
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Link, contentDescription = null, tint = theme.secondaryAccent, modifier = Modifier.size(18.dp))
                    Text("${s.linksExtractorTitle} (${extractedLinks.size})", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (extractedLinks.isEmpty()) {
                    Text(s.noLinksFound, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                } else {
                    extractedLinks.take(8).forEach { link ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(link.domain, style = MaterialTheme.typography.labelMedium, color = theme.secondaryAccent)
                                Text(link.url, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(
                                onClick = {
                                    PermissionAndIntentHelper.copyToClipboard(context, link.domain, link.url)
                                    Toast.makeText(context, s.copiedToast, Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = s.copyBtn, tint = theme.textSecondary, modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link.url)))
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open",
                                    tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Tools 5, 12, 17: Search + Unread / Deleted / Edited History Tracker
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(s.searchMessagesHint, color = theme.textSecondary) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = null,
                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("drawer_search_input")
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        "ALL" to s.filterAll,
                        "UNREAD" to s.filterUnread,
                        "DELETED" to s.filterDeleted,
                        "EDITED" to s.editedBadge
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = filterMode == key,
                            onClick = { filterMode = key },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.primaryAccent,
                                selectedLabelColor = theme.onPrimaryAccent,
                                containerColor = theme.surfaceElevatedColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor)
                        )
                    }
                }
            }
        }

        items(filteredMessages, key = { "drawer_msg_${it.id}" }) { msg ->
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        msg.sender,
                        style = MaterialTheme.typography.titleSmall,
                        color = theme.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (msg.isVip) {
                            SpeechBadge(text = s.vipBadge, color = theme.inkBorderColor, containerColor = theme.tertiaryAccent, dotVisible = false, showTail = false)
                        }
                        if (msg.isEdited) {
                            SpeechBadge(text = s.editedBadge, color = theme.onPrimaryAccent, containerColor = theme.secondaryAccent, dotVisible = false, showTail = false)
                        }
                        if (msg.isDeleted) {
                            SpeechBadge(text = s.deletedBadge, color = theme.dangerAccent, containerColor = theme.dangerContainer, dotVisible = false, showTail = false)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(msg.messageText, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                if (msg.isEdited && msg.previousTexts.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${s.previousTextLabel}: ${msg.previousTexts}",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.tertiaryAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerBotStudioTab(
    settings: ToolkitSettings,
    bridgeHealth: BridgeHealthStatus,
    bridgeBotLogs: List<BridgeBotLogItem>,
    onUpdateBotStudioConfig: (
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
        syncToBridge: Boolean
    ) -> Unit,
    onRefreshBridgeBotLogs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current

    var prefixInput by remember(settings.botCommandPrefix) { mutableStateOf(settings.botCommandPrefix) }
    var masterEnabled by remember(settings.botMasterEnabled) { mutableStateOf(settings.botMasterEnabled) }
    var welcomeEnabled by remember(settings.botWelcomeGroupEnabled) { mutableStateOf(settings.botWelcomeGroupEnabled) }
    var antiLinkEnabled by remember(settings.botAntiLinkGuardEnabled) { mutableStateOf(settings.botAntiLinkGuardEnabled) }
    var timeGreetingEnabled by remember(settings.botTimeGreetingEnabled) { mutableStateOf(settings.botTimeGreetingEnabled) }
    var autoVaultEnabled by remember(settings.botAutoVaultHookEnabled) { mutableStateOf(settings.botAutoVaultHookEnabled) }
    var afkEnabled by remember(settings.botAfkEnabled) { mutableStateOf(settings.botAfkEnabled) }
    var afkMessage by remember(settings.botAfkMessage) { mutableStateOf(settings.botAfkMessage) }
    var welcomeMessage by remember(settings.botWelcomeMessage) { mutableStateOf(settings.botWelcomeMessage) }
    var goodbyeMessage by remember(settings.botGoodbyeMessage) { mutableStateOf(settings.botGoodbyeMessage) }
    var forbiddenWordsCsv by remember(settings.botForbiddenWordsCsv) { mutableStateOf(settings.botForbiddenWordsCsv) }

    fun pushUpdate(syncToBridge: Boolean) {
        onUpdateBotStudioConfig(
            masterEnabled,
            prefixInput,
            welcomeEnabled,
            antiLinkEnabled,
            timeGreetingEnabled,
            autoVaultEnabled,
            afkEnabled,
            afkMessage,
            welcomeMessage,
            goodbyeMessage,
            forbiddenWordsCsv,
            syncToBridge
        )
    }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true, contentPadding = PaddingValues(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.botMasterToggleLabel, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                        Text(
                            "Plugins active: ${bridgeHealth.pluginsLoaded} • Prefix '${prefixInput}'",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                    }
                    Switch(
                        checked = masterEnabled,
                        onCheckedChange = {
                            masterEnabled = it
                            pushUpdate(false)
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = theme.onPrimaryAccent, checkedTrackColor = theme.primaryAccent),
                        modifier = Modifier.testTag("bot_master_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = prefixInput,
                    onValueChange = { prefixInput = it.take(2) },
                    label = { Text(s.botPrefixLabel) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("bot_prefix_input")
                )

                Spacer(modifier = Modifier.height(8.dp))
                BotToggleRow(s.botWelcomeGroupLabel, welcomeEnabled) {
                    welcomeEnabled = it
                    pushUpdate(false)
                }
                BotToggleRow(s.botAntiLinkGuardLabel, antiLinkEnabled) {
                    antiLinkEnabled = it
                    pushUpdate(false)
                }
                BotToggleRow(s.botTimeGreetingLabel, timeGreetingEnabled) {
                    timeGreetingEnabled = it
                    pushUpdate(false)
                }
                BotToggleRow(s.botAutoVaultHookLabel, autoVaultEnabled) {
                    autoVaultEnabled = it
                    pushUpdate(false)
                }
                BotToggleRow(s.botAfkToggleLabel, afkEnabled) {
                    afkEnabled = it
                    pushUpdate(false)
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = afkMessage,
                    onValueChange = { afkMessage = it },
                    placeholder = { Text(s.botAfkMessageHint, color = theme.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("bot_afk_message_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = welcomeMessage,
                    onValueChange = { welcomeMessage = it },
                    placeholder = { Text(s.botWelcomeMsgHint, color = theme.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("bot_welcome_message_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = goodbyeMessage,
                    onValueChange = { goodbyeMessage = it },
                    placeholder = { Text(s.botGoodbyeMsgHint, color = theme.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("bot_goodbye_message_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = forbiddenWordsCsv,
                    onValueChange = { forbiddenWordsCsv = it },
                    placeholder = { Text(s.botForbiddenWordsHint, color = theme.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("bot_forbidden_words_input")
                )

                Spacer(modifier = Modifier.height(10.dp))
                CartoonButton(
                    onClick = {
                        pushUpdate(true)
                        Toast.makeText(context, s.botSyncToBridgeBtn, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("sync_bot_studio_btn")
                ) {
                    Text(s.botSyncToBridgeBtn)
                }
            }
        }

        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(s.botLiveLogsTitle, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                    IconButton(
                        onClick = onRefreshBridgeBotLogs,
                        modifier = Modifier.size(36.dp).testTag("refresh_bot_logs_btn")
                    ) {
                        Icon(
                            Icons.Filled.Refresh,
                            contentDescription = s.refresh,
                            tint = theme.secondaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                if (bridgeBotLogs.isEmpty()) {
                    Text(s.botNoLogsYet, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                } else {
                    bridgeBotLogs.take(12).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpeechBadge(
                                text = log.tag,
                                containerColor = theme.tertiaryAccent,
                                color = theme.inkBorderColor,
                                dotVisible = false,
                                showTail = false
                            )
                            Text(
                                text = log.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                Text("20 Web-Connected Bot Workflows", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                val features = listOf(
                    "1. Prefix Router (${prefixInput}menu / ${prefixInput}ping)",
                    "2. Sticker / Sound-Clip Command (${prefixInput}sticker)",
                    "3. View-Once Command (${prefixInput}vo)",
                    "4. SAF Status & Media Saver Hook",
                    "5. Chat / Group Info (${prefixInput}info)",
                    "6. Tracking Link Cleaner (${prefixInput}clean)",
                    "7. Multi-Rule Keyword Auto-Bot",
                    "8. Group Welcome / Goodbye Responder",
                    "9. Anti-Link & Forbidden-Word Guard",
                    "10. AFK / Focus Auto-Responder",
                    "11. Interactive Text Menu (${prefixInput}help)",
                    "12. VIP / Priority Escalation",
                    "13. Time-Based Greetings (${prefixInput}greet)",
                    "14. Scheduled Reminder Runner",
                    "15. Auto-Vault View-Once Hook",
                    "16. Deleted & Edited Tracker",
                    "17. Daily Chat Digest (${prefixInput}digest)",
                    "18. Chat-to-Note Clipper (${prefixInput}note)",
                    "19. Safe Rate-Limit & Anti-Spam Queue",
                    "20. Bridge Health & Plugin Guard"
                )
                features.forEach { feat ->
                    Text(
                        text = feat,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BotToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val theme = LocalCartoonTheme.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = theme.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = theme.onPrimaryAccent, checkedTrackColor = theme.primaryAccent)
        )
    }
}
