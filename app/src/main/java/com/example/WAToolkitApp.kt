package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import android.util.Log
import com.example.data.local.WAToolkitDatabase
import com.example.data.prefs.ToolkitPreferences
import com.example.data.repository.WAToolkitRepository

class WAToolkitApp : Application() {

    val database by lazy { WAToolkitDatabase.getInstance(this) }
    val preferences by lazy { ToolkitPreferences(this) }
    val repository by lazy { WAToolkitRepository(database.toolkitDao(), preferences) }

    override fun onCreate() {
        super.onCreate()
        installCrashDiagnostics()
        runCatching { createNotificationChannel() }
            .onFailure { err -> Log.w(TAG, "Channel init skipped: ${err.message}") }
    }

    private fun installCrashDiagnostics() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Log.e(TAG, "Uncaught exception on thread=${thread.name}: ${throwable.message}", throwable)
            runCatching {
                getSharedPreferences(DIAG_PREFS, MODE_PRIVATE)
                    .edit()
                    .putString("last_crash_summary", "${throwable.javaClass.simpleName}: ${throwable.message}")
                    .putLong("last_crash_at", System.currentTimeMillis())
                    .apply()
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                REMINDER_CHANNEL_ID,
                getString(R.string.reminder_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.reminder_channel_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val REMINDER_CHANNEL_ID = "wa_toolkit_reminders"
        private const val TAG = "WAToolkitApp"
        private const val DIAG_PREFS = "wa_toolkit_diagnostics"
    }
}
