package com.example.service

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.WAToolkitApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object ReminderScheduler {

    fun scheduleReminder(context: Context, reminderId: Long, triggerAtMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(context, reminderId)
        val safeTrigger = triggerAtMillis.coerceAtLeast(System.currentTimeMillis() + 2_000L)
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pendingIntent)
    }

    fun cancelReminder(context: Context, reminderId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildPendingIntent(context, reminderId))
    }

    private fun buildPendingIntent(context: Context, reminderId: Long): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_ID, reminderId)
        }
        return PendingIntent.getBroadcast(
            context,
            reminderId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    const val EXTRA_REMINDER_ID = "extra_reminder_id"
}

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return

        val pendingResult = goAsync()
        val app = context.applicationContext as? WAToolkitApp
        if (app == null) {
            pendingResult.finish()
            return
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reminder = app.repository.getReminderById(reminderId) ?: return@launch
                app.repository.updateReminder(reminder.copy(isTriggered = true))

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    return@launch
                }

                val digits = (reminder.countryCode + reminder.phoneNumber).filter { it.isDigit() }
                val waUrl = "https://wa.me/$digits?text=${Uri.encode(reminder.messageText)}"
                val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val waPendingIntent = PendingIntent.getActivity(
                    context,
                    reminderId.toInt() + 10_000,
                    waIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                val openAppPendingIntent = PendingIntent.getActivity(
                    context,
                    reminderId.toInt() + 20_000,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val focusModeEnabled = app.repository.getSettingsSnapshot().focusModeEnabled
                val displayTitle = reminder.recipientName.ifBlank { "+$digits" }
                val notification = NotificationCompat.Builder(context, WAToolkitApp.REMINDER_CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(
                        if (focusModeEnabled) "Focus Queued: $displayTitle" else "WhatsApp Reminder: $displayTitle"
                    )
                    .setContentText(reminder.messageText)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.messageText))
                    .setPriority(if (focusModeEnabled) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
                    .setSilent(focusModeEnabled)
                    .setAutoCancel(true)
                    .setContentIntent(waPendingIntent)
                    .addAction(0, "Send on WhatsApp", waPendingIntent)
                    .addAction(0, "Open Toolkit", openAppPendingIntent)
                    .build()

                NotificationManagerCompat.from(context).notify(reminderId.toInt(), notification)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
