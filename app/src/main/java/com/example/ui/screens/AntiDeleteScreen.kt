package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CapturedMessageEntity
import com.example.ui.components.CartoonButton
import com.example.ui.components.ComicCard
import com.example.ui.components.ComicDialog
import com.example.ui.components.SpeechBadge
import com.example.ui.components.comicTextFieldColors
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalCartoonTheme
import com.example.util.PermissionAndIntentHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AlertFilter {
    ALL, UNREAD, DELETED, VIEW_ONCE
}

@Composable
fun AntiDeleteScreen(
    messages: List<CapturedMessageEntity>,
    unreadCount: Int,
    focusModeEnabled: Boolean,
    notificationAccessGranted: Boolean,
    onOpenNotificationSettings: () -> Unit,
    onMarkRead: (Long) -> Unit,
    onMarkAllRead: () -> Unit,
    onQuickReply: (notificationKey: String, sender: String, replyText: String) -> Boolean,
    onOpenDirectChat: (phoneDigits: String, message: String) -> Unit,
    onSaveNoteToVault: (sender: String, body: String) -> Unit,
    onFetchViewOnce: () -> Unit,
    onDeleteMessage: (Long) -> Unit,
    onClearAll: () -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember(focusModeEnabled) {
        mutableStateOf(if (focusModeEnabled) AlertFilter.UNREAD else AlertFilter.ALL)
    }
    var showClearDialog by remember { mutableStateOf(false) }
    var quickReplyTarget by remember { mutableStateOf<CapturedMessageEntity?>(null) }
    var quickReplyText by remember { mutableStateOf("") }

    val filteredMessages = remember(messages, searchQuery, activeFilter) {
        messages.filter { msg ->
            val matchesFilter = when (activeFilter) {
                AlertFilter.ALL -> true
                AlertFilter.UNREAD -> !msg.isRead
                AlertFilter.DELETED -> msg.isDeleted
                AlertFilter.VIEW_ONCE -> msg.isViewOnceHint
            }
            val matchesQuery = searchQuery.isBlank() ||
                msg.sender.contains(searchQuery, ignoreCase = true) ||
                msg.messageText.contains(searchQuery, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    val timeFormat = remember { SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.antiDeleteTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = theme.textPrimary
                    )
                    Text(
                        text = s.antiDeleteSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                }
                if (unreadCount > 0) {
                    TextButton(
                        onClick = onMarkAllRead,
                        modifier = Modifier.testTag("mark_all_read_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = s.markAllReadBtn,
                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            s.markAllReadBtn,
                            color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_logs_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = s.clearLogs,
                            tint = theme.dangerAccent
                        )
                    }
                }
            }
        }

        // Permission Onboarding Card
        item {
            AnimatedVisibility(visible = !notificationAccessGranted) {
                ComicCard(
                    modifier = Modifier.fillMaxWidth(),
                    elevated = true
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = theme.tertiaryAccent,
                            border = BorderStroke(2.dp, theme.inkBorderColor),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = theme.inkBorderColor
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.antiDeleteOnboardingTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = s.setupNeeded,
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.dangerAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = s.antiDeleteOnboardingDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(text = s.antiDeleteStep1, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = s.antiDeleteStep2, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = s.antiDeleteStep3, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)

                    Spacer(modifier = Modifier.height(14.dp))
                    CartoonButton(
                        onClick = onOpenNotificationSettings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("enable_notification_access_btn")
                    ) {
                        Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.enableNotificationAccess, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // Active status & Search + Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (notificationAccessGranted) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpeechBadge(
                            text = "${s.activeStatus} • ${messages.size} ${s.senderChatCount}",
                            color = theme.onPrimaryAccent,
                            containerColor = theme.primaryAccent
                        )
                        if (focusModeEnabled) {
                            SpeechBadge(
                                text = s.focusModeActiveLabel,
                                color = theme.onPrimaryAccent,
                                containerColor = theme.secondaryAccent,
                                showTail = false
                            )
                        } else {
                            TextButton(onClick = onOpenNotificationSettings) {
                                Text(s.openSettings, color = theme.textSecondary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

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
                    shape = RoundedCornerShape(16.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("logs_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = activeFilter == AlertFilter.ALL,
                            onClick = { activeFilter = AlertFilter.ALL },
                            label = { Text(s.filterAll) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.primaryAccent,
                                selectedLabelColor = theme.onPrimaryAccent,
                                containerColor = theme.surfaceColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor),
                            modifier = Modifier.testTag("filter_all_chip")
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeFilter == AlertFilter.UNREAD,
                            onClick = { activeFilter = AlertFilter.UNREAD },
                            label = { Text("${s.filterUnread} ($unreadCount)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.primaryAccent,
                                selectedLabelColor = theme.onPrimaryAccent,
                                containerColor = theme.surfaceColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor),
                            modifier = Modifier.testTag("filter_unread_chip")
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeFilter == AlertFilter.DELETED,
                            onClick = { activeFilter = AlertFilter.DELETED },
                            label = { Text(s.filterDeleted) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.dangerContainer,
                                selectedLabelColor = theme.dangerAccent,
                                containerColor = theme.surfaceColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor),
                            modifier = Modifier.testTag("filter_deleted_chip")
                        )
                    }
                    item {
                        FilterChip(
                            selected = activeFilter == AlertFilter.VIEW_ONCE,
                            onClick = { activeFilter = AlertFilter.VIEW_ONCE },
                            label = { Text(s.filterViewOnce) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.tertiaryAccent,
                                selectedLabelColor = theme.inkBorderColor,
                                containerColor = theme.surfaceColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor),
                            modifier = Modifier.testTag("filter_view_once_chip")
                        )
                    }
                }
            }
        }

        // Empty State or Messages List
        if (filteredMessages.isEmpty()) {
            item {
                ComicCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.NotificationsOff,
                            contentDescription = null,
                            tint = theme.textSecondary,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = s.noMessagesTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = s.noMessagesDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                }
            }
        } else {
            items(filteredMessages, key = { it.id }) { msg ->
                CapturedMessageCard(
                    message = msg,
                    formattedTime = timeFormat.format(Date(msg.timestamp)),
                    deletedBadgeText = s.deletedBadge,
                    unreadBadgeText = s.unreadBadge,
                    viewOnceBadgeText = s.viewOnceBadge,
                    editedBadgeText = s.editedBadge,
                    vipBadgeText = s.vipBadge,
                    previousLabel = s.previousTextLabel,
                    directChatLabel = s.actionDirectChat,
                    quickReplyLabel = s.actionQuickReply,
                    saveNoteLabel = s.actionSaveNote,
                    fetchViewOnceLabel = s.actionFetchViewOnce,
                    onCopy = {
                        PermissionAndIntentHelper.copyToClipboard(context, msg.sender, msg.messageText)
                        Toast.makeText(context, s.copiedToast, Toast.LENGTH_SHORT).show()
                    },
                    onMarkRead = { onMarkRead(msg.id) },
                    onDirectChat = {
                        val digits = msg.sender.filter { it.isDigit() }
                        onMarkRead(msg.id)
                        onOpenDirectChat(digits, "")
                    },
                    onQuickReply = {
                        quickReplyTarget = msg
                        quickReplyText = ""
                    },
                    onSaveNote = {
                        onSaveNoteToVault(msg.sender, msg.messageText)
                        onMarkRead(msg.id)
                        Toast.makeText(context, s.savedToVaultNoteToast, Toast.LENGTH_SHORT).show()
                    },
                    onFetchViewOnce = {
                        onMarkRead(msg.id)
                        onFetchViewOnce()
                    },
                    onDelete = { onDeleteMessage(msg.id) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    quickReplyTarget?.let { target ->
        val templates = listOf(s.templateGreeting, s.templateCallBack, s.templateLocation, s.templatePrice)
        ComicDialog(
            onDismissRequest = { quickReplyTarget = null },
            title = "${s.quickReplyDialogTitle}: ${target.sender}",
            badgeText = "REPLY",
            content = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(templates) { tpl ->
                            AssistChip(
                                onClick = { quickReplyText = tpl },
                                label = {
                                    Text(
                                        text = tpl,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.widthIn(max = 160.dp)
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = theme.surfaceElevatedColor,
                                    labelColor = theme.textPrimary
                                ),
                                border = BorderStroke(1.5.dp, theme.inkBorderColor)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = quickReplyText,
                        onValueChange = { quickReplyText = it },
                        placeholder = { Text(s.quickReplyHint, color = theme.textSecondary) },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(14.dp),
                        colors = comicTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_reply_input")
                    )
                }
            },
            buttons = {
                TextButton(onClick = { quickReplyTarget = null }) {
                    Text(s.cancel, color = theme.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                CartoonButton(
                    onClick = {
                        val reply = quickReplyText.trim()
                        if (reply.isNotEmpty()) {
                            val sentViaNotif = onQuickReply(target.notificationKey, target.sender, reply)
                            onMarkRead(target.id)
                            quickReplyTarget = null
                            if (sentViaNotif) {
                                Toast.makeText(context, s.quickReplySentToast, Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, s.quickReplyFallbackToast, Toast.LENGTH_SHORT).show()
                                val digits = target.sender.filter { it.isDigit() }
                                onOpenDirectChat(digits, reply)
                            }
                        }
                    },
                    modifier = Modifier.testTag("send_quick_reply_btn")
                ) {
                    Text(s.sendReplyBtn)
                }
            }
        )
    }

    if (showClearDialog) {
        ComicDialog(
            onDismissRequest = { showClearDialog = false },
            title = s.clearLogs,
            badgeText = "CLEAR",
            content = {
                Text(s.noMessagesDesc, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
            },
            buttons = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(s.cancel, color = theme.textSecondary)
                }
                Spacer(modifier = Modifier.width(8.dp))
                CartoonButton(
                    onClick = {
                        onClearAll()
                        showClearDialog = false
                    },
                    containerColor = theme.dangerAccent,
                    contentColor = theme.onPrimaryAccent
                ) {
                    Text(s.delete)
                }
            }
        )
    }
}

@Composable
private fun CapturedMessageCard(
    message: CapturedMessageEntity,
    formattedTime: String,
    deletedBadgeText: String,
    unreadBadgeText: String,
    viewOnceBadgeText: String,
    editedBadgeText: String,
    vipBadgeText: String,
    previousLabel: String,
    directChatLabel: String,
    quickReplyLabel: String,
    saveNoteLabel: String,
    fetchViewOnceLabel: String,
    onCopy: () -> Unit,
    onMarkRead: () -> Unit,
    onDirectChat: () -> Unit,
    onQuickReply: () -> Unit,
    onSaveNote: () -> Unit,
    onFetchViewOnce: () -> Unit,
    onDelete: () -> Unit
) {
    val theme = LocalCartoonTheme.current
    val isBusiness = message.packageName == "com.whatsapp.w4b"
    val initials = message.sender.trim().take(2).uppercase().ifBlank { "WA" }

    ComicCard(
        modifier = Modifier.fillMaxWidth(),
        elevated = message.isDeleted || !message.isRead,
        onClick = if (!message.isRead) onMarkRead else null,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (message.isDeleted) theme.dangerContainer else theme.primaryAccent)
                    .border(2.dp, theme.inkBorderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (message.isDeleted) theme.dangerAccent else theme.onPrimaryAccent
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = message.sender,
                        style = MaterialTheme.typography.titleSmall,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!message.isRead) {
                        SpeechBadge(
                            text = unreadBadgeText,
                            color = theme.onPrimaryAccent,
                            containerColor = theme.primaryAccent,
                            dotVisible = true,
                            showTail = false
                        )
                    }
                    if (isBusiness) {
                        SpeechBadge(
                            text = "W4B",
                            color = theme.onPrimaryAccent,
                            containerColor = theme.secondaryAccent,
                            dotVisible = false,
                            showTail = false
                        )
                    }
                    if (message.isVip) {
                        SpeechBadge(
                            text = vipBadgeText,
                            color = theme.inkBorderColor,
                            containerColor = theme.tertiaryAccent,
                            dotVisible = true,
                            showTail = false
                        )
                    }
                    if (message.isEdited) {
                        SpeechBadge(
                            text = editedBadgeText,
                            color = theme.onPrimaryAccent,
                            containerColor = theme.secondaryAccent,
                            dotVisible = false,
                            showTail = false
                        )
                    }
                    if (message.isViewOnceHint) {
                        SpeechBadge(
                            text = viewOnceBadgeText,
                            color = theme.inkBorderColor,
                            containerColor = theme.tertiaryAccent,
                            dotVisible = false,
                            showTail = false
                        )
                    }
                    if (message.isDeleted) {
                        SpeechBadge(
                            text = deletedBadgeText,
                            color = theme.dangerAccent,
                            containerColor = theme.dangerContainer,
                            dotVisible = true,
                            showTail = false
                        )
                    }
                }
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary
                )
            }

            IconButton(onClick = onCopy, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = "Copy",
                    tint = theme.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete",
                    tint = theme.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = message.messageText,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textPrimary
        )
        if (message.isEdited && message.previousTexts.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$previousLabel: ${message.previousTexts}",
                style = MaterialTheme.typography.bodySmall,
                color = theme.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                AssistChip(
                    onClick = onQuickReply,
                    label = { Text(quickReplyLabel, style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Reply,
                            contentDescription = quickReplyLabel,
                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = theme.surfaceElevatedColor,
                        labelColor = theme.textPrimary
                    ),
                    border = BorderStroke(1.8.dp, theme.inkBorderColor),
                    modifier = Modifier.testTag("alert_quick_reply_${message.id}")
                )
            }
            item {
                AssistChip(
                    onClick = onDirectChat,
                    label = { Text(directChatLabel, style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = directChatLabel,
                            tint = theme.secondaryAccent,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = theme.surfaceElevatedColor,
                        labelColor = theme.textPrimary
                    ),
                    border = BorderStroke(1.8.dp, theme.inkBorderColor),
                    modifier = Modifier.testTag("alert_direct_chat_${message.id}")
                )
            }
            item {
                AssistChip(
                    onClick = onSaveNote,
                    label = { Text(saveNoteLabel, style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.BookmarkAdd,
                            contentDescription = saveNoteLabel,
                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = theme.surfaceElevatedColor,
                        labelColor = theme.textPrimary
                    ),
                    border = BorderStroke(1.8.dp, theme.inkBorderColor),
                    modifier = Modifier.testTag("alert_save_note_${message.id}")
                )
            }
            item {
                AssistChip(
                    onClick = onFetchViewOnce,
                    label = { Text(fetchViewOnceLabel, style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.VisibilityOff,
                            contentDescription = fetchViewOnceLabel,
                            tint = theme.inkBorderColor,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (message.isViewOnceHint) theme.tertiaryAccent else theme.surfaceElevatedColor,
                        labelColor = if (message.isViewOnceHint) theme.inkBorderColor else theme.textPrimary
                    ),
                    border = BorderStroke(1.8.dp, theme.inkBorderColor),
                    modifier = Modifier.testTag("alert_fetch_vo_${message.id}")
                )
            }
        }
    }
}
