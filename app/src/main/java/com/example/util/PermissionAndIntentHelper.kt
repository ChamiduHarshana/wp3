package com.example.util

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object PermissionAndIntentHelper {

    fun isNotificationAccessEnabled(context: Context): Boolean {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        return enabledPackages.contains(context.packageName)
    }

    fun openNotificationListenerSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    fun hasPostNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openWhatsAppDirectChat(
        context: Context,
        countryCode: String,
        phoneNumber: String,
        message: String,
        preferBusiness: Boolean = false
    ): Boolean {
        val cleanDigits = (countryCode + phoneNumber).filter { it.isDigit() }
        if (cleanDigits.length < 6) return false

        val encodedText = Uri.encode(message.trim())
        val uri = if (encodedText.isNotEmpty()) {
            Uri.parse("https://wa.me/$cleanDigits?text=$encodedText")
        } else {
            Uri.parse("https://wa.me/$cleanDigits")
        }

        val targetPackage = if (preferBusiness) "com.whatsapp.w4b" else "com.whatsapp"
        val targetedIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(targetPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        return try {
            context.startActivity(targetedIntent)
            true
        } catch (_: ActivityNotFoundException) {
            try {
                val genericIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(genericIntent)
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun shareText(context: Context, text: String, preferWhatsApp: Boolean = false) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            if (preferWhatsApp) {
                setPackage("com.whatsapp")
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            if (preferWhatsApp) {
                context.startActivity(sendIntent)
            } else {
                context.startActivity(Intent.createChooser(sendIntent, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        } catch (_: ActivityNotFoundException) {
            val fallback = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
            }
            context.startActivity(Intent.createChooser(fallback, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readFromClipboard(context: Context): String {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
        val clip = clipboard.primaryClip ?: return ""
        if (clip.itemCount <= 0) return ""
        return clip.getItemAt(0).coerceToText(context)?.toString().orEmpty()
    }

    /**
     * Extracts an optional phone number (e.g., from wa.me links or inline +XX numbers)
     * and message text from content shared into WA Toolkit.
     */
    fun parseSharedTextForDirectChat(rawText: String): Pair<String, String> {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return "" to ""

        val waLinkRegex = Regex("""wa\.me/(\d{6,15})([^\s]*)?""", RegexOption.IGNORE_CASE)
        val waMatch = waLinkRegex.find(trimmed)
        if (waMatch != null) {
            val digits = waMatch.groupValues[1]
            val tail = waMatch.groupValues.getOrNull(2).orEmpty()
            val textParam = Regex("""[?&]text=([^&\s]+)""", RegexOption.IGNORE_CASE)
                .find(tail)
                ?.groupValues
                ?.getOrNull(1)
                ?.let { encoded ->
                    runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded)
                }
                .orEmpty()
            return digits to textParam
        }

        val phoneRegex = Regex("""(\+?\d[\d\s\-]{5,18}\d)""")
        val phoneMatch = phoneRegex.find(trimmed)
        val candidateDigits = phoneMatch?.value?.filter { it.isDigit() }.orEmpty()
        return if (candidateDigits.length in 7..15) {
            val remaining = trimmed.replace(phoneMatch!!.value, "").trim(' ', '-', ':', '\n')
            candidateDigits to remaining
        } else {
            "" to trimmed
        }
    }
}
