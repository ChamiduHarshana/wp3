package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CapturedMessageEntity::class,
        AutoReplyRuleEntity::class,
        ScheduledReminderEntity::class,
        RecentDirectChatEntity::class,
        VaultNoteEntity::class,
        SavedReplyEntity::class,
        VipSenderEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class WAToolkitDatabase : RoomDatabase() {
    abstract fun toolkitDao(): WAToolkitDao

    companion object {
        @Volatile
        private var INSTANCE: WAToolkitDatabase? = null

        fun getInstance(context: Context): WAToolkitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WAToolkitDatabase::class.java,
                    "wa_toolkit_db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build().also { INSTANCE = it }
            }
        }
    }
}
