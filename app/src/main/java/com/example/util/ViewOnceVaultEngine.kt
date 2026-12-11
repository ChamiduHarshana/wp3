package com.example.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.data.local.CapturedMessageEntity
import com.example.data.local.VaultNoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class BridgeErrorInfo(
    val code: String = "BRIDGE_ERROR",
    val category: String = "NETWORK",
    val severity: String = "WARN",
    val userMessage: String = "Bridge connection interrupted.",
    val retryable: Boolean = true,
    val retryAfterMs: Long? = null,
    val count: Int = 1,
    val timestamp: String = ""
)

class BridgeApiException(val errorInfo: BridgeErrorInfo) : IllegalStateException(errorInfo.userMessage)

data class BridgeHealthStatus(
    val isOnline: Boolean = false,
    val waConnected: Boolean = false,
    val status: String = "offline",
    val linkedPhone: String? = null,
    val lastPairingCode: String? = null,
    val lastConnectedAt: Long? = null,
    val lastHeartbeatAt: Long? = null,
    val reconnectAttempts: Int = 0,
    val maxReconnectAttempts: Int = 6,
    val lastDisconnectReason: String? = null,
    val uptimeSec: Long = 0,
    val activeSessions: Int = 0,
    val dbStatus: String = "disabled",
    val pluginsLoaded: Int = 0,
    val bridgeDailySendCount: Int = 0,
    val bridgeDailySendCap: Int = 40,
    val cachedMessages: Int = 0,
    val lastError: BridgeErrorInfo? = null,
    val recentErrors: List<BridgeErrorInfo> = emptyList(),
    val error: String? = null
)

data class PairingCodeResult(
    val code: String,
    val formattedCode: String,
    val alreadyLinked: Boolean = false,
    val linkedPhone: String? = null
)

data class BridgeRecentViewOnceItem(
    val messageId: String,
    val sender: String,
    val mediaType: String,
    val timestamp: Long
)

data class BridgeBotLogItem(
    val timestamp: String,
    val tag: String,
    val detail: String
)

data class VaultMediaItem(
    val file: File,
    val uri: Uri,
    val fileName: String,
    val mediaType: String, // "image" | "video" | "audio" | "backup"
    val mimeType: String,
    val sizeBytes: Long,
    val lastModified: Long
)

object ViewOnceVaultEngine {

    private const val VAULT_DIR_NAME = "wa_toolkit_vault"

    fun getVaultDir(context: Context): File {
        return File(context.filesDir, VAULT_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    internal fun parseBridgeErrorJson(jsonText: String, httpCode: Int = 500): BridgeErrorInfo {
        val json = runCatching { JSONObject(jsonText.ifBlank { "{}" }) }.getOrDefault(JSONObject())
        val fallbackCategory = when (httpCode) {
            401, 403, 409 -> "PAIRING_AUTH"
            429 -> "RATE_LIMIT"
            else -> "NETWORK"
        }
        val msg = json.optString("userMessage")
            .ifBlank { json.optString("error") }
            .ifBlank { json.optString("message") }
            .ifBlank { "Bridge returned HTTP $httpCode" }
        val retryAfter = if (json.has("retryAfterMs") && !json.isNull("retryAfterMs")) {
            json.optLong("retryAfterMs", 0L).takeIf { it > 0L }
        } else {
            null
        }
        return BridgeErrorInfo(
            code = json.optString("errorCode").ifBlank { json.optString("code", "HTTP_$httpCode") },
            category = json.optString("category", fallbackCategory),
            severity = json.optString("severity", if (httpCode >= 500) "ERROR" else "WARN"),
            userMessage = msg,
            retryable = json.optBoolean("retryable", httpCode >= 500 || httpCode == 429),
            retryAfterMs = retryAfter,
            count = json.optInt("count", 1).coerceAtLeast(1),
            timestamp = json.optString("timestamp", "")
        )
    }

    internal fun parseHealthStatusJson(jsonText: String): BridgeHealthStatus {
        val json = runCatching { JSONObject(jsonText.ifBlank { "{}" }) }.getOrDefault(JSONObject())
        if (!json.optBoolean("ok", false)) {
            val parsedErr = parseBridgeErrorJson(jsonText, 503)
            return BridgeHealthStatus(
                isOnline = false,
                lastError = parsedErr,
                error = parsedErr.userMessage
            )
        }

        val recentErrors = mutableListOf<BridgeErrorInfo>()
        val recentArr = json.optJSONArray("recentErrors")
        if (recentArr != null) {
            for (i in 0 until recentArr.length()) {
                val obj = recentArr.optJSONObject(i) ?: continue
                recentErrors.add(parseBridgeErrorJson(obj.toString(), obj.optInt("httpStatus", 500)))
            }
        }
        val lastErrObj = json.optJSONObject("lastError")
        val lastError = lastErrObj?.let { parseBridgeErrorJson(it.toString(), it.optInt("httpStatus", 500)) }
            ?: recentErrors.firstOrNull()

        return BridgeHealthStatus(
            isOnline = true,
            waConnected = json.optBoolean("connected", false),
            status = json.optString("status", "unknown"),
            linkedPhone = json.optString("linkedPhone").takeIf { it.isNotBlank() && it != "null" },
            lastPairingCode = json.optString("lastPairingCode").takeIf { it.isNotBlank() && it != "null" },
            lastConnectedAt = json.optLong("lastConnectedAt", 0L).takeIf { it > 0L },
            lastHeartbeatAt = json.optLong("lastHeartbeatAt", 0L).takeIf { it > 0L },
            reconnectAttempts = json.optInt("reconnectAttempts", 0),
            maxReconnectAttempts = json.optInt("maxReconnectAttempts", 6),
            lastDisconnectReason = json.optString("lastDisconnectReason").takeIf { it.isNotBlank() && it != "null" },
            uptimeSec = json.optLong("uptimeSec", 0L),
            activeSessions = json.optInt("activeSessions", 0),
            dbStatus = json.optString("dbStatus", "disabled"),
            pluginsLoaded = json.optInt("pluginsLoaded", 0),
            bridgeDailySendCount = json.optInt("dailySendCount", 0),
            bridgeDailySendCap = json.optInt("dailySendCap", 40),
            cachedMessages = json.optInt("cachedMessages", 0),
            lastError = lastError,
            recentErrors = recentErrors,
            error = null
        )
    }

    suspend fun checkBridgeHealth(baseUrl: String): BridgeHealthStatus = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (cleanBase.isEmpty()) {
                return@withContext BridgeHealthStatus(
                    isOnline = false,
                    lastError = BridgeErrorInfo(
                        code = "MISSING_BRIDGE_URL",
                        category = "PAIRING_AUTH",
                        userMessage = "Bridge URL is required"
                    ),
                    error = "Bridge URL is required"
                )
            }
            conn = (URL("$cleanBase/api/health").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5_000
                readTimeout = 5_000
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            if (code in 200..299) {
                parseHealthStatusJson(body)
            } else {
                val errInfo = parseBridgeErrorJson(body, code)
                BridgeHealthStatus(
                    isOnline = false,
                    lastError = errInfo,
                    error = errInfo.userMessage
                )
            }
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "Bridge server offline or unreachable"
            BridgeHealthStatus(
                isOnline = false,
                lastError = BridgeErrorInfo(
                    code = "BRIDGE_UNREACHABLE",
                    category = "NETWORK",
                    severity = "WARN",
                    userMessage = msg,
                    retryable = true,
                    retryAfterMs = 3000L
                ),
                error = msg
            )
        } finally {
            conn?.disconnect()
        }
    }

    internal fun sanitizePhoneForPairing(rawPhone: String): String {
        return rawPhone.filter { it.isDigit() }
    }

    suspend fun requestPairingCode(
        baseUrl: String,
        bearerToken: String,
        phoneNumber: String,
        resetSession: Boolean = false
    ): Result<PairingCodeResult> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cleanBase = baseUrl.trim().trimEnd('/')
            val cleanPhone = sanitizePhoneForPairing(phoneNumber)
            if (cleanBase.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Bridge URL is required"))
            }
            if (cleanPhone.length !in 7..15) {
                return@withContext Result.failure(
                    IllegalArgumentException("Enter full number with country code (7–15 digits, e.g. 94771234567)")
                )
            }

            val reqJson = JSONObject().apply {
                put("phoneNumber", cleanPhone)
                put("resetSession", resetSession)
            }.toString()

            conn = (URL("$cleanBase/api/auth/pairing-code").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 25_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
            }
            conn.outputStream.use { it.write(reqJson.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val bodyText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            val json = JSONObject(bodyText.ifBlank { "{}" })

            if (code !in 200..299 || !json.optBoolean("ok", false)) {
                return@withContext Result.failure(BridgeApiException(parseBridgeErrorJson(bodyText, code)))
            }

            val alreadyLinked = json.optBoolean("alreadyLinked", false)
            val rawCode = json.optString("code", "")
            val formatted = json.optString("formattedCode", rawCode)
            val linkedPhone = json.optString("linkedPhone").takeIf { it.isNotBlank() && it != "null" }

            Result.success(
                PairingCodeResult(
                    code = rawCode,
                    formattedCode = formatted,
                    alreadyLinked = alreadyLinked,
                    linkedPhone = linkedPhone
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun resetBridgeSession(
        baseUrl: String,
        bearerToken: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (cleanBase.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Bridge URL is required"))
            }
            conn = (URL("$cleanBase/api/auth/reset").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
            }
            conn.outputStream.use { it.write("{}".toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val bodyText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            val json = JSONObject(bodyText.ifBlank { "{}" })
            if (code !in 200..299 || !json.optBoolean("ok", false)) {
                return@withContext Result.failure(BridgeApiException(parseBridgeErrorJson(bodyText, code)))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun sendViaBridgeSession(
        baseUrl: String,
        bearerToken: String,
        phoneNumber: String,
        text: String
    ): Result<String> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cleanBase = baseUrl.trim().trimEnd('/')
            val cleanPhone = sanitizePhoneForPairing(phoneNumber)
            if (cleanBase.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Bridge URL is required"))
            }
            if (cleanPhone.length !in 7..15 || text.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Valid phone and message are required"))
            }
            val payload = JSONObject().apply {
                put("phoneNumber", cleanPhone)
                put("text", text.trim())
            }.toString()
            conn = (URL("$cleanBase/api/session/send").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 15_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val bodyText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            val json = JSONObject(bodyText.ifBlank { "{}" })
            if (code !in 200..299 || !json.optBoolean("ok", false)) {
                return@withContext Result.failure(BridgeApiException(parseBridgeErrorJson(bodyText, code)))
            }
            Result.success(json.optString("messageId", "sent"))
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun fetchRecentFromBridge(
        baseUrl: String,
        bearerToken: String
    ): Result<List<BridgeRecentViewOnceItem>> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (cleanBase.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Bridge URL is required"))
            }
            conn = (URL("$cleanBase/api/view-once/recent").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
                setRequestProperty("Accept", "application/json")
            }

            val code = conn.responseCode
            val bodyText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()

            val json = JSONObject(bodyText.ifBlank { "{}" })
            if (code !in 200..299 || !json.optBoolean("ok", false)) {
                return@withContext Result.failure(BridgeApiException(parseBridgeErrorJson(bodyText, code)))
            }

            val arr = json.optJSONArray("items")
            val list = mutableListOf<BridgeRecentViewOnceItem>()
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    list.add(
                        BridgeRecentViewOnceItem(
                            messageId = obj.optString("messageId"),
                            sender = obj.optString("sender", "Unknown"),
                            mediaType = obj.optString("mediaType", "image"),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun extractAndSaveToVault(
        context: Context,
        baseUrl: String,
        bearerToken: String,
        messageIdOrPayload: String
    ): Result<VaultMediaItem> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cleanBase = baseUrl.trim().trimEnd('/')
            val input = messageIdOrPayload.trim()
            if (cleanBase.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Bridge URL is required"))
            }
            if (input.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Enter a Message ID or JSON payload"))
            }

            val payloadBody = buildExtractRequestJson(input)
            conn = (URL("$cleanBase/api/view-once/extract").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 15_000
                readTimeout = 30_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
            }
            conn.outputStream.use { it.write(payloadBody.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val responseText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()

            val json = JSONObject(responseText.ifBlank { "{}" })
            if (code !in 200..299 || !json.optBoolean("ok", false)) {
                return@withContext Result.failure(BridgeApiException(parseBridgeErrorJson(responseText, code)))
            }

            val mediaType = json.optString("mediaType", "image")
            val mimeType = json.optString("mimetype", defaultMimeForType(mediaType))
            val b64 = json.optString("mediaBase64")
            if (b64.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Bridge returned empty mediaBase64"))
            }

            val bytes = Base64.decode(b64, Base64.DEFAULT)
            if (bytes.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Decoded media bytes were empty"))
            }

            val ext = extensionForMime(mediaType, mimeType)
            val fileName = "VO_${mediaType}_${System.currentTimeMillis()}.$ext"
            val outFile = File(getVaultDir(context), fileName)
            outFile.writeBytes(bytes)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )

            Result.success(
                VaultMediaItem(
                    file = outFile,
                    uri = uri,
                    fileName = fileName,
                    mediaType = mediaType,
                    mimeType = mimeType,
                    sizeBytes = outFile.length(),
                    lastModified = outFile.lastModified()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    internal fun buildExtractRequestJson(input: String): String {
        val trimmed = input.trim()
        val body = JSONObject()
        if (trimmed.startsWith("{")) {
            body.put("messagePayload", JSONObject(trimmed))
        } else {
            body.put("messageId", trimmed)
        }
        return body.toString()
    }

    suspend fun listVaultItems(context: Context): List<VaultMediaItem> = withContext(Dispatchers.IO) {
        val dir = getVaultDir(context)
        val files = dir.listFiles()?.filter { it.isFile } ?: return@withContext emptyList()
        files.sortedByDescending { it.lastModified() }.map { file ->
            val ext = file.extension.lowercase()
            val (mediaType, mime) = when (ext) {
                "mp4", "mkv", "3gp" -> "video" to "video/mp4"
                "ogg", "opus", "mp3", "m4a", "aac" -> "audio" to "audio/$ext"
                "png" -> "image" to "image/png"
                "webp" -> "image" to "image/webp"
                "json" -> "backup" to "application/json"
                "txt" -> "backup" to "text/plain"
                else -> "image" to "image/jpeg"
            }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            VaultMediaItem(
                file = file,
                uri = uri,
                fileName = file.name,
                mediaType = mediaType,
                mimeType = mime,
                sizeBytes = file.length(),
                lastModified = file.lastModified()
            )
        }
    }

    suspend fun deleteVaultItem(item: VaultMediaItem): Boolean = withContext(Dispatchers.IO) {
        item.file.delete()
    }

    internal fun buildVaultBackupJsonString(
        messages: List<CapturedMessageEntity>,
        notes: List<VaultNoteEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject().apply {
            put("app", "WA Toolkit")
            put("schemaVersion", 2)
            put("exportedAt", exportedAtMillis)
            put("messageCount", messages.size)
            put("noteCount", notes.size)
        }

        val msgArray = JSONArray()
        for (m in messages) {
            msgArray.put(
                JSONObject().apply {
                    put("id", m.id)
                    put("sender", m.sender)
                    put("messageText", m.messageText)
                    put("packageName", m.packageName)
                    put("timestamp", m.timestamp)
                    put("isDeleted", m.isDeleted)
                    put("isViewOnceHint", m.isViewOnceHint)
                    put("isRead", m.isRead)
                }
            )
        }
        root.put("capturedMessages", msgArray)

        val noteArray = JSONArray()
        for (n in notes) {
            noteArray.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("title", n.title)
                    put("body", n.body)
                    put("sourceSender", n.sourceSender ?: "")
                    put("createdAt", n.createdAt)
                }
            )
        }
        root.put("vaultNotes", noteArray)
        return root.toString(2)
    }

    suspend fun exportLocalVaultBackup(
        context: Context,
        messages: List<CapturedMessageEntity>,
        notes: List<VaultNoteEntity>
    ): Result<VaultMediaItem> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val jsonText = buildVaultBackupJsonString(messages, notes, now)
            val fileName = "wa_toolkit_backup_$now.json"
            val outFile = File(getVaultDir(context), fileName)
            outFile.writeText(jsonText, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            Result.success(
                VaultMediaItem(
                    file = outFile,
                    uri = uri,
                    fileName = fileName,
                    mediaType = "backup",
                    mimeType = "application/json",
                    sizeBytes = outFile.length(),
                    lastModified = outFile.lastModified()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportLocalVaultTextBackup(
        context: Context,
        messages: List<CapturedMessageEntity>,
        notes: List<VaultNoteEntity>
    ): Result<VaultMediaItem> = withContext(Dispatchers.IO) {
        try {
            val now = System.currentTimeMillis()
            val txt = WebModeHelpers.buildReadableChatExportTxt(messages, notes, now)
            val fileName = "wa_toolkit_reader_$now.txt"
            val outFile = File(getVaultDir(context), fileName)
            outFile.writeText(txt, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                outFile
            )
            Result.success(
                VaultMediaItem(
                    file = outFile,
                    uri = uri,
                    fileName = fileName,
                    mediaType = "backup",
                    mimeType = "text/plain",
                    sizeBytes = outFile.length(),
                    lastModified = outFile.lastModified()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportVaultItemToPublicFolder(context: Context, item: VaultMediaItem): Boolean =
        withContext(Dispatchers.IO) {
            try {
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return@withContext false
                val resolver = context.contentResolver
                val (collection, relPath) = when (item.mediaType) {
                    "video" -> MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                        "${Environment.DIRECTORY_MOVIES}/WA Toolkit Vault"
                    "audio", "backup" -> MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                        "${Environment.DIRECTORY_DOWNLOADS}/WA Toolkit Vault"
                    else -> MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) to
                        "${Environment.DIRECTORY_PICTURES}/WA Toolkit Vault"
                }

                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, item.fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, item.mimeType.substringBefore(';').trim())
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }

                val destUri = resolver.insert(collection, values) ?: return@withContext false
                item.file.inputStream().use { input ->
                    resolver.openOutputStream(destUri)?.use { output ->
                        input.copyTo(output)
                    }
                }
                resolver.update(
                    destUri,
                    ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                    null,
                    null
                )
                true
            } catch (_: Exception) {
                false
            }
        }

    private fun defaultMimeForType(mediaType: String): String = when (mediaType) {
        "video" -> "video/mp4"
        "audio" -> "audio/ogg"
        else -> "image/jpeg"
    }

    internal fun extensionForMime(mediaType: String, mimeType: String): String {
        val lower = mimeType.lowercase()
        return when {
            lower.contains("png") -> "png"
            lower.contains("webp") -> "webp"
            lower.contains("mp4") -> "mp4"
            lower.contains("mpeg") -> "mp3"
            lower.contains("m4a") || lower.contains("aac") -> "m4a"
            lower.contains("ogg") || lower.contains("opus") -> "ogg"
            mediaType == "video" -> "mp4"
            mediaType == "audio" -> "ogg"
            else -> "jpg"
        }
    }

    suspend fun syncBotConfig(
        baseUrl: String,
        bearerToken: String,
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
    ): Result<Unit> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (cleanBase.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Bridge URL is required"))
            }
            val forbiddenArr = JSONArray().apply {
                forbiddenWordsCsv.split(',', ';', '\n')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()
                    .take(50)
                    .forEach { put(it) }
            }
            val body = JSONObject().apply {
                put("masterEnabled", masterEnabled)
                put("commandPrefix", commandPrefix.trim().ifBlank { "." }.take(2))
                put("welcomeGroupEnabled", welcomeGroupEnabled)
                put("antiLinkGuardEnabled", antiLinkGuardEnabled)
                put("timeGreetingsEnabled", timeGreetingEnabled)
                put("autoVaultHookEnabled", autoVaultHookEnabled)
                put("afkEnabled", afkEnabled)
                put("afkMessage", afkMessage.trim())
                put("welcomeMessage", welcomeMessage.trim())
                put("goodbyeMessage", goodbyeMessage.trim())
                put("forbiddenWords", forbiddenArr)
            }.toString()

            conn = (URL("$cleanBase/api/bot/config").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 8_000
                readTimeout = 8_000
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
            }
            conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            val responseText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            val json = runCatching { JSONObject(responseText.ifBlank { "{}" }) }.getOrDefault(JSONObject())
            if (code !in 200..299 || !json.optBoolean("ok", false)) {
                return@withContext Result.failure(BridgeApiException(parseBridgeErrorJson(responseText, code)))
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun fetchBridgeBotLogs(
        baseUrl: String,
        bearerToken: String
    ): Result<List<BridgeBotLogItem>> = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            val cleanBase = baseUrl.trim().trimEnd('/')
            if (cleanBase.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("Bridge URL is required"))
            }
            conn = (URL("$cleanBase/api/bot/logs").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 6_000
                readTimeout = 6_000
                setRequestProperty("Authorization", "Bearer ${bearerToken.trim()}")
                setRequestProperty("Accept", "application/json")
            }
            val code = conn.responseCode
            val responseText = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
            val json = runCatching { JSONObject(responseText.ifBlank { "{}" }) }.getOrDefault(JSONObject())
            if (code !in 200..299 || !json.optBoolean("ok", false)) {
                return@withContext Result.failure(BridgeApiException(parseBridgeErrorJson(responseText, code)))
            }
            val arr = json.optJSONArray("items") ?: JSONArray()
            val out = mutableListOf<BridgeBotLogItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                out.add(
                    BridgeBotLogItem(
                        timestamp = obj.optString("timestamp", ""),
                        tag = obj.optString("tag", "BOT"),
                        detail = obj.optString("detail", "")
                    )
                )
            }
            Result.success(out)
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            conn?.disconnect()
        }
    }
}
