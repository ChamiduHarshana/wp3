package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WAToolkitDao {
    // --- Captured Messages (Anti-Delete, Edit Tracker & Unified Alert Logger) ---
    @Query("SELECT * FROM captured_messages ORDER BY timestamp DESC")
    fun observeAllMessages(): Flow<List<CapturedMessageEntity>>

    @Query("SELECT COUNT(*) FROM captured_messages")
    fun observeMessageCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM captured_messages WHERE isDeleted = 1")
    fun observeDeletedCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM captured_messages WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT * FROM captured_messages ORDER BY timestamp DESC")
    suspend fun getAllMessagesSnapshot(): List<CapturedMessageEntity>

    @Query(
        """
        SELECT * FROM captured_messages 
        WHERE sender = :sender AND messageText = :text AND packageName = :packageName 
        AND timestamp >= :sinceTime
        LIMIT 1
        """
    )
    suspend fun findRecentDuplicate(
        sender: String,
        text: String,
        packageName: String,
        sinceTime: Long
    ): CapturedMessageEntity?

    @Query(
        """
        SELECT * FROM captured_messages 
        WHERE sender = :sender AND packageName = :packageName AND isDeleted = 0
        ORDER BY timestamp DESC LIMIT 1
        """
    )
    suspend fun findLatestBySender(sender: String, packageName: String): CapturedMessageEntity?

    @Query(
        """
        SELECT * FROM captured_messages 
        WHERE notificationKey = :notificationKey AND isDeleted = 0
        ORDER BY timestamp DESC LIMIT 1
        """
    )
    suspend fun findLatestByNotificationKey(notificationKey: String): CapturedMessageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(entity: CapturedMessageEntity): Long

    @Update
    suspend fun updateMessage(entity: CapturedMessageEntity)

    @Query("UPDATE captured_messages SET isRead = 1 WHERE id = :id")
    suspend fun markMessageAsRead(id: Long)

    @Query("UPDATE captured_messages SET isRead = 1")
    suspend fun markAllMessagesAsRead()

    @Query("DELETE FROM captured_messages WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Query("DELETE FROM captured_messages")
    suspend fun clearAllMessages()

    // --- Auto-Reply Rules ---
    @Query("SELECT * FROM auto_reply_rules ORDER BY id DESC")
    fun observeAutoReplyRules(): Flow<List<AutoReplyRuleEntity>>

    @Query("SELECT * FROM auto_reply_rules WHERE isActive = 1")
    suspend fun getActiveAutoReplyRules(): List<AutoReplyRuleEntity>

    @Query("SELECT COUNT(*) FROM auto_reply_rules WHERE isActive = 1")
    fun observeActiveRuleCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAutoReplyRule(rule: AutoReplyRuleEntity): Long

    @Update
    suspend fun updateAutoReplyRule(rule: AutoReplyRuleEntity)

    @Query("DELETE FROM auto_reply_rules WHERE id = :id")
    suspend fun deleteAutoReplyRule(id: Long)

    // --- Scheduled Reminders ---
    @Query("SELECT * FROM scheduled_reminders ORDER BY scheduledAt ASC")
    fun observeScheduledReminders(): Flow<List<ScheduledReminderEntity>>

    @Query("SELECT COUNT(*) FROM scheduled_reminders WHERE isTriggered = 0")
    fun observePendingReminderCount(): Flow<Int>

    @Query("SELECT * FROM scheduled_reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: Long): ScheduledReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReminder(reminder: ScheduledReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ScheduledReminderEntity)

    @Query("DELETE FROM scheduled_reminders WHERE id = :id")
    suspend fun deleteReminder(id: Long)

    // --- Recent Direct Chats ---
    @Query("SELECT * FROM recent_direct_chats ORDER BY usedAt DESC LIMIT 15")
    fun observeRecentDirectChats(): Flow<List<RecentDirectChatEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecentDirectChat(chat: RecentDirectChatEntity)

    @Query("DELETE FROM recent_direct_chats WHERE id = :id")
    suspend fun deleteRecentDirectChat(id: Long)

    // --- Vault Pinned Notes ---
    @Query("SELECT * FROM vault_notes ORDER BY createdAt DESC")
    fun observeVaultNotes(): Flow<List<VaultNoteEntity>>

    @Query("SELECT * FROM vault_notes ORDER BY createdAt DESC")
    suspend fun getVaultNotesSnapshot(): List<VaultNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVaultNote(note: VaultNoteEntity): Long

    @Query("DELETE FROM vault_notes WHERE id = :id")
    suspend fun deleteVaultNote(id: Long)

    // --- Saved Reply Snippets ---
    @Query("SELECT * FROM saved_reply_snippets ORDER BY createdAt DESC")
    fun observeSavedReplies(): Flow<List<SavedReplyEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedReply(snippet: SavedReplyEntity): Long

    @Query("DELETE FROM saved_reply_snippets WHERE id = :id")
    suspend fun deleteSavedReply(id: Long)

    // --- VIP Priority Senders ---
    @Query("SELECT * FROM vip_senders ORDER BY createdAt DESC")
    fun observeVipSenders(): Flow<List<VipSenderEntity>>

    @Query("SELECT * FROM vip_senders")
    suspend fun getVipSendersSnapshot(): List<VipSenderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVipSender(vip: VipSenderEntity): Long

    @Query("DELETE FROM vip_senders WHERE id = :id")
    suspend fun deleteVipSender(id: Long)
}
