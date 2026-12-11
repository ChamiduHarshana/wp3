package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "captured_messages")
data class CapturedMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sender: String,
    val conversationTitle: String? = null,
    val messageText: String,
    val packageName: String,
    val notificationKey: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val isRead: Boolean = false,
    val isViewOnceHint: Boolean = false,
    val isEdited: Boolean = false,
    val previousTexts: String = "",
    val isVip: Boolean = false
)

@Entity(tableName = "auto_reply_rules")
data class AutoReplyRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val triggerType: String, // "ALL", "CONTAINS", "EXACT"
    val keyword: String,
    val replyText: String,
    val cooldownMinutes: Int = 5,
    val lastTriggeredAt: Long = 0L,
    val isActive: Boolean = true
)

@Entity(tableName = "scheduled_reminders")
data class ScheduledReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipientName: String,
    val countryCode: String,
    val phoneNumber: String,
    val messageText: String,
    val scheduledAt: Long,
    val isTriggered: Boolean = false
)

@Entity(tableName = "recent_direct_chats")
data class RecentDirectChatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val countryCode: String,
    val phoneNumber: String,
    val lastMessage: String,
    val usedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vault_notes")
data class VaultNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val sourceSender: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_reply_snippets")
data class SavedReplyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val category: String = "General", // "General" | "Payment" | "Price" | "Address"
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "vip_senders")
data class VipSenderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val senderKey: String,
    val priorityNote: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
