package com.example.service

import android.app.Notification
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.WAToolkitApp
import com.example.data.local.AutoReplyRuleEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class WhatsAppNotificationListenerService : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val supportedPackages = setOf(
        "com.whatsapp",
        "com.whatsapp.w4b"
    )

    private val deletedMarkers = listOf(
        "this message was deleted",
        "you deleted this message",
        "මෙම පණිවිඩය මකා දමන ලදී",
        "මෙම පණිවුඩය මකා දමන ලදී",
        "ඔබ මෙම පණිවිඩය මකා දමන ලදී"
    )

    private val viewOnceHintMarkers = listOf(
        "view once",
        "1-time",
        "photo",
        "video",
        "voice message",
        "📷 photo",
        "🎥 video",
        "🎙️ voice message"
    )

    private val systemNoisePrefixes = listOf(
        "checking for new messages",
        "whatsapp web is currently active",
        "backup in progress",
        "restoring media",
        "sending",
        "incoming voice call",
        "incoming video call",
        "ongoing voice call"
    )

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val pkg = sbn.packageName ?: return
        if (pkg !in supportedPackages) return

        // Skip pure group summary notifications when no individual message text exists
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val rawText = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
        val conversationTitle = extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()?.trim()

        val messageBody = if (!bigText.isNullOrBlank() && bigText.length >= rawText.length) bigText else rawText
        if (rawTitle.isBlank() || messageBody.isBlank()) return

        val lowerBody = messageBody.lowercase()
        if (systemNoisePrefixes.any { lowerBody.startsWith(it) }) return
        if (Regex("^\\d+\\s+new\\s+messages?$").matches(lowerBody)) return

        val app = applicationContext as? WAToolkitApp ?: return
        val repository = app.repository
        val notifKey = sbn.key ?: "$pkg:$rawTitle"
        val postTime = sbn.postTime.takeIf { it > 0L } ?: System.currentTimeMillis()

        // Cache live RemoteInput reply action for in-app 1-tap quick replies
        val replyAction = notification.actions?.firstOrNull { action ->
            action.remoteInputs != null && action.remoteInputs.isNotEmpty()
        }
        if (replyAction != null) {
            ActiveReplyRegistry.registerAction(notifKey, rawTitle, replyAction)
        }

        val isViewOnceHint = viewOnceHintMarkers.any { marker ->
            lowerBody == marker || lowerBody.contains("view once") || lowerBody.startsWith("📷") || lowerBody.startsWith("🎥")
        }

        serviceScope.launch {
            val isDeletedAlert = deletedMarkers.any { lowerBody.contains(it) }
            if (isDeletedAlert) {
                repository.markMessageDeleted(
                    sender = rawTitle,
                    packageName = pkg,
                    notificationKey = notifKey,
                    deletedNoticeText = messageBody
                )
            } else {
                repository.recordIncomingMessage(
                    sender = rawTitle,
                    conversationTitle = conversationTitle,
                    messageText = messageBody,
                    packageName = pkg,
                    notificationKey = notifKey,
                    timestamp = postTime,
                    isViewOnceHint = isViewOnceHint
                )
                handleAutoReply(sbn, messageBody, repository)
            }
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        ActiveReplyRegistry.removeKey(key)
    }

    private suspend fun handleAutoReply(
        sbn: StatusBarNotification,
        incomingText: String,
        repository: com.example.data.repository.WAToolkitRepository
    ) {
        val settings = repository.getSettingsSnapshot()
        if (!settings.autoReplyEnabled) return

        val actions = sbn.notification.actions ?: return
        val replyAction = actions.firstOrNull { action ->
            action.remoteInputs != null && action.remoteInputs.isNotEmpty()
        } ?: return

        val activeRules = repository.getActiveAutoReplyRules()
        val now = System.currentTimeMillis()
        val matchingRule = activeRules.firstOrNull { rule ->
            val cooldownMs = rule.cooldownMinutes.coerceAtLeast(1) * 60_000L
            val cooldownElapsed = (now - rule.lastTriggeredAt) >= cooldownMs
            cooldownElapsed && ruleMatches(rule, incomingText)
        }

        val replyPayload: String? = when {
            matchingRule != null -> matchingRule.replyText
            settings.focusModeEnabled &&
                settings.awayAutoReplyText.isNotBlank() &&
                (now - settings.lastAwayReplyAt) >= 5 * 60_000L -> settings.awayAutoReplyText
            else -> null
        } ?: return

        val remoteInputs = replyAction.remoteInputs ?: return
        val intent = Intent()
        val bundle = Bundle()
        for (remoteInput in remoteInputs) {
            bundle.putCharSequence(remoteInput.resultKey, replyPayload)
        }
        RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)

        try {
            replyAction.actionIntent.send(applicationContext, 0, intent)
            if (matchingRule != null) {
                repository.updateAutoReplyRule(matchingRule.copy(lastTriggeredAt = now))
            } else {
                repository.markAwayReplyTriggered(now)
            }
        } catch (_: Exception) {
        }
    }

    private fun ruleMatches(rule: AutoReplyRuleEntity, incomingText: String): Boolean {
        val trimmedKeyword = rule.keyword.trim()
        return when (rule.triggerType) {
            "ALL" -> true
            "EXACT" -> trimmedKeyword.isNotEmpty() && incomingText.trim().equals(trimmedKeyword, ignoreCase = true)
            else -> trimmedKeyword.isNotEmpty() && incomingText.contains(trimmedKeyword, ignoreCase = true)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
