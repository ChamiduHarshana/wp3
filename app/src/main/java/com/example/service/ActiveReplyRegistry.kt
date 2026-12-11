package com.example.service

import android.app.Notification
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import java.util.concurrent.ConcurrentHashMap

/**
 * Holds live RemoteInput reply actions from active WhatsApp notifications
 * so users can trigger one-tap Quick Replies directly from WA Toolkit's alert feed.
 */
object ActiveReplyRegistry {

    private val actionsByKey = ConcurrentHashMap<String, Notification.Action>()
    private val actionsBySender = ConcurrentHashMap<String, Notification.Action>()

    fun registerAction(notificationKey: String, sender: String, action: Notification.Action) {
        actionsByKey[notificationKey] = action
        actionsBySender[sender.lowercase()] = action
    }

    fun removeKey(notificationKey: String) {
        actionsByKey.remove(notificationKey)
    }

    fun hasQuickReply(notificationKey: String, sender: String): Boolean {
        return actionsByKey.containsKey(notificationKey) || actionsBySender.containsKey(sender.lowercase())
    }

    fun sendReply(context: Context, notificationKey: String, sender: String, replyText: String): Boolean {
        val action = actionsByKey[notificationKey] ?: actionsBySender[sender.lowercase()] ?: return false
        val remoteInputs = action.remoteInputs ?: return false
        if (remoteInputs.isEmpty()) return false

        val intent = Intent()
        val bundle = Bundle()
        for (input in remoteInputs) {
            bundle.putCharSequence(input.resultKey, replyText)
        }
        RemoteInput.addResultsToIntent(remoteInputs, intent, bundle)

        return try {
            action.actionIntent.send(context.applicationContext, 0, intent)
            true
        } catch (_: Exception) {
            false
        }
    }
}
