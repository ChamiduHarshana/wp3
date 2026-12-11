package com.example.data.repository

import com.example.data.local.AutoReplyRuleEntity
import com.example.data.local.CapturedMessageEntity
import com.example.data.local.RecentDirectChatEntity
import com.example.data.local.SavedReplyEntity
import com.example.data.local.ScheduledReminderEntity
import com.example.data.local.VaultNoteEntity
import com.example.data.local.VipSenderEntity
import com.example.data.local.WAToolkitDao
import com.example.data.prefs.ToolkitPreferences
import com.example.data.prefs.ToolkitSettings
import com.example.security.SecurityHelper
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.ComicPatternType
import com.example.ui.theme.ComicPresetId
import kotlinx.coroutines.flow.Flow

class WAToolkitRepository(
    private val dao: WAToolkitDao,
    private val prefs: ToolkitPreferences
) {
    val settingsFlow: Flow<ToolkitSettings> = prefs.settingsFlow
    val allMessages: Flow<List<CapturedMessageEntity>> = dao.observeAllMessages()
    val messageCount: Flow<Int> = dao.observeMessageCount()
    val deletedCount: Flow<Int> = dao.observeDeletedCount()
    val unreadCount: Flow<Int> = dao.observeUnreadCount()
    val autoReplyRules: Flow<List<AutoReplyRuleEntity>> = dao.observeAutoReplyRules()
    val activeRuleCount: Flow<Int> = dao.observeActiveRuleCount()
    val scheduledReminders: Flow<List<ScheduledReminderEntity>> = dao.observeScheduledReminders()
    val pendingReminderCount: Flow<Int> = dao.observePendingReminderCount()
    val recentDirectChats: Flow<List<RecentDirectChatEntity>> = dao.observeRecentDirectChats()
    val vaultNotes: Flow<List<VaultNoteEntity>> = dao.observeVaultNotes()
    val savedReplies: Flow<List<SavedReplyEntity>> = dao.observeSavedReplies()
    val vipSenders: Flow<List<VipSenderEntity>> = dao.observeVipSenders()

    suspend fun getSettingsSnapshot(): ToolkitSettings = prefs.getSettingsSnapshot()

    suspend fun setLanguage(language: AppLanguage) = prefs.setLanguage(language)

    suspend fun setStatusTreeUri(uri: String?) = prefs.setStatusTreeUri(uri)

    suspend fun setAutoReplyEnabled(enabled: Boolean) = prefs.setAutoReplyEnabled(enabled)

    suspend fun setPinLockEnabled(enabled: Boolean) = prefs.setPinLockEnabled(enabled)

    suspend fun setBiometricEnabled(enabled: Boolean) = prefs.setBiometricEnabled(enabled)

    suspend fun setBridgeConfig(url: String, token: String) = prefs.setBridgeConfig(url, token)

    suspend fun setFocusModeEnabled(enabled: Boolean) = prefs.setFocusModeEnabled(enabled)

    suspend fun setWebPrivacyBlurEnabled(enabled: Boolean) = prefs.setWebPrivacyBlurEnabled(enabled)

    suspend fun setAwayAutoReplyText(text: String) = prefs.setAwayAutoReplyText(text)

    suspend fun markAwayReplyTriggered(timestamp: Long) = prefs.markAwayReplyTriggered(timestamp)

    suspend fun setRateLimitConfig(delaySec: Int, dailyCap: Int) = prefs.setRateLimitConfig(delaySec, dailyCap)

    suspend fun incrementDailySendCount() = prefs.incrementDailySendCount()

    suspend fun setComicPreset(presetId: ComicPresetId) = prefs.setComicPreset(presetId)

    suspend fun setCustomThemeConfig(
        bgColorArgb: Long,
        buttonColorArgb: Long,
        outlineThicknessDp: Float,
        patternType: ComicPatternType
    ) = prefs.setCustomThemeConfig(bgColorArgb, buttonColorArgb, outlineThicknessDp, patternType)

    suspend fun setBotStudioConfig(
        masterEnabled: Boolean,
        commandPrefix: String,
        welcomeGroupEnabled: Boolean,
        antiLinkGuardEnabled: Boolean,
        timeGreetingEnabled: Boolean,
        autoVaultHookEnabled: Boolean,
        afkEnabled: Boolean = false,
        afkMessage: String = "Hi! I'm away/studying right now and will respond shortly.",
        welcomeMessage: String = "Welcome to the group!",
        goodbyeMessage: String = "Goodbye!",
        forbiddenWordsCsv: String = ""
    ) = prefs.setBotStudioConfig(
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

    suspend fun saveNewPin(rawPin: String) {
        val salt = SecurityHelper.generateSalt()
        val hash = SecurityHelper.hashPin(rawPin, salt)
        prefs.savePinCredentials(hash, salt)
    }

    suspend fun verifyPin(rawPin: String): Boolean {
        val (savedHash, savedSalt) = prefs.getPinHashAndSalt()
        if (savedHash.isNullOrBlank() || savedSalt.isNullOrBlank()) return false
        return SecurityHelper.hashPin(rawPin, savedSalt) == savedHash
    }

    suspend fun recordIncomingMessage(
        sender: String,
        conversationTitle: String?,
        messageText: String,
        packageName: String,
        notificationKey: String,
        timestamp: Long,
        isViewOnceHint: Boolean = false
    ): Boolean {
        val dup = dao.findRecentDuplicate(
            sender = sender,
            text = messageText,
            packageName = packageName,
            sinceTime = timestamp - 8_000L
        )
        if (dup != null) return dup.isVip

        val vips = dao.getVipSendersSnapshot()
        val isVip = vips.any { vip ->
            val key = vip.senderKey.trim()
            key.isNotEmpty() && (
                sender.contains(key, ignoreCase = true) ||
                    (conversationTitle?.contains(key, ignoreCase = true) == true)
                )
        }

        // Check if an active notification with same key updated its text (Edit History Tracker)
        val existingByKey = dao.findLatestByNotificationKey(notificationKey)
        if (existingByKey != null &&
            existingByKey.sender == sender &&
            existingByKey.messageText != messageText &&
            (timestamp - existingByKey.timestamp) <= 15 * 60_000L &&
            !messageText.startsWith(existingByKey.messageText)
        ) {
            val history = if (existingByKey.previousTexts.isBlank()) {
                existingByKey.messageText
            } else {
                "${existingByKey.previousTexts}\n• ${existingByKey.messageText}"
            }
            dao.updateMessage(
                existingByKey.copy(
                    messageText = messageText,
                    timestamp = timestamp,
                    isEdited = true,
                    previousTexts = history,
                    isRead = false,
                    isVip = existingByKey.isVip || isVip
                )
            )
            return isVip
        }

        dao.insertMessage(
            CapturedMessageEntity(
                sender = sender,
                conversationTitle = conversationTitle,
                messageText = messageText,
                packageName = packageName,
                notificationKey = notificationKey,
                timestamp = timestamp,
                isDeleted = false,
                isRead = false,
                isViewOnceHint = isViewOnceHint,
                isVip = isVip
            )
        )
        return isVip
    }

    suspend fun markMessageDeleted(
        sender: String,
        packageName: String,
        notificationKey: String,
        deletedNoticeText: String
    ) {
        val now = System.currentTimeMillis()
        val target = dao.findLatestByNotificationKey(notificationKey)
            ?: dao.findLatestBySender(sender, packageName)

        if (target != null) {
            dao.updateMessage(
                target.copy(
                    isDeleted = true,
                    deletedAt = now,
                    isRead = false
                )
            )
        } else {
            dao.insertMessage(
                CapturedMessageEntity(
                    sender = sender,
                    messageText = deletedNoticeText,
                    packageName = packageName,
                    notificationKey = notificationKey,
                    timestamp = now,
                    isDeleted = true,
                    deletedAt = now,
                    isRead = false
                )
            )
        }
    }

    suspend fun markMessageRead(id: Long) = dao.markMessageAsRead(id)

    suspend fun markAllMessagesRead() = dao.markAllMessagesAsRead()

    suspend fun getAllMessagesSnapshot(): List<CapturedMessageEntity> = dao.getAllMessagesSnapshot()

    suspend fun deleteMessageById(id: Long) = dao.deleteMessageById(id)

    suspend fun clearAllMessages() = dao.clearAllMessages()

    suspend fun getActiveAutoReplyRules(): List<AutoReplyRuleEntity> = dao.getActiveAutoReplyRules()

    suspend fun insertAutoReplyRule(rule: AutoReplyRuleEntity): Long = dao.insertAutoReplyRule(rule)

    suspend fun updateAutoReplyRule(rule: AutoReplyRuleEntity) = dao.updateAutoReplyRule(rule)

    suspend fun deleteAutoReplyRule(id: Long) = dao.deleteAutoReplyRule(id)

    suspend fun insertReminder(reminder: ScheduledReminderEntity): Long = dao.insertReminder(reminder)

    suspend fun getReminderById(id: Long): ScheduledReminderEntity? = dao.getReminderById(id)

    suspend fun updateReminder(reminder: ScheduledReminderEntity) = dao.updateReminder(reminder)

    suspend fun deleteReminder(id: Long) = dao.deleteReminder(id)

    suspend fun saveRecentDirectChat(countryCode: String, phoneNumber: String, message: String) {
        dao.insertRecentDirectChat(
            RecentDirectChatEntity(
                countryCode = countryCode,
                phoneNumber = phoneNumber,
                lastMessage = message,
                usedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteRecentDirectChat(id: Long) = dao.deleteRecentDirectChat(id)

    suspend fun insertVaultNote(title: String, body: String, sourceSender: String? = null): Long {
        return dao.insertVaultNote(
            VaultNoteEntity(
                title = title.trim(),
                body = body.trim(),
                sourceSender = sourceSender?.trim()
            )
        )
    }

    suspend fun getVaultNotesSnapshot(): List<VaultNoteEntity> = dao.getVaultNotesSnapshot()

    suspend fun deleteVaultNote(id: Long) = dao.deleteVaultNote(id)

    suspend fun insertSavedReply(title: String, body: String, category: String): Long {
        return dao.insertSavedReply(
            SavedReplyEntity(
                title = title.trim(),
                body = body.trim(),
                category = category
            )
        )
    }

    suspend fun deleteSavedReply(id: Long) = dao.deleteSavedReply(id)

    suspend fun insertVipSender(senderKey: String, priorityNote: String): Long {
        return dao.insertVipSender(
            VipSenderEntity(
                senderKey = senderKey.trim(),
                priorityNote = priorityNote.trim()
            )
        )
    }

    suspend fun deleteVipSender(id: Long) = dao.deleteVipSender(id)
}
