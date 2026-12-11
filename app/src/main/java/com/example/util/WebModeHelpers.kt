package com.example.util

import com.example.data.local.CapturedMessageEntity
import com.example.data.local.VaultNoteEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExtractedLinkItem(
    val url: String,
    val domain: String,
    val sender: String,
    val timestamp: Long
)

object WebModeHelpers {

    private val URL_REGEX = Regex("""https?://[^\s<>"{}|\\^`\[\]]+""", RegexOption.IGNORE_CASE)

    fun extractLinksFromMessages(
        messages: List<CapturedMessageEntity>,
        notes: List<VaultNoteEntity>
    ): List<ExtractedLinkItem> {
        val results = mutableListOf<ExtractedLinkItem>()
        val seenUrls = HashSet<String>()

        fun scan(text: String, sender: String, timestamp: Long) {
            for (match in URL_REGEX.findAll(text)) {
                val url = match.value.trimEnd('.', ',', ';', ')', ']')
                if (seenUrls.add(url)) {
                    val afterProto = url.substringAfter("://", url)
                    val host = afterProto.substringBefore('/').substringBefore('?').substringBefore(':')
                    results.add(
                        ExtractedLinkItem(
                            url = url,
                            domain = host.lowercase(),
                            sender = sender,
                            timestamp = timestamp
                        )
                    )
                }
            }
        }

        messages.forEach { scan(it.messageText, it.sender, it.timestamp) }
        notes.forEach { scan("${it.title} ${it.body}", it.sourceSender ?: it.title, it.createdAt) }
        return results.sortedByDescending { it.timestamp }
    }

    /**
     * Parses multiline input such as:
     * 94771234567, Kasun
     * +94 71 555 1234
     */
    fun parseBatchRecipients(rawInput: String): List<Pair<String, String>> {
        return rawInput.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull { line ->
                val parts = line.split(',', limit = 2)
                val digits = parts[0].filter { it.isDigit() }
                if (digits.length in 7..15) {
                    val name = parts.getOrNull(1)?.trim().orEmpty()
                    digits to name
                } else {
                    null
                }
            }
            .distinctBy { it.first }
            .toList()
    }

    fun formatPersonalizedMessage(template: String, name: String): String {
        val safeName = name.trim().ifBlank { "there" }
        return template.replace("{name}", safeName, ignoreCase = true)
    }

    fun buildReadableChatExportTxt(
        messages: List<CapturedMessageEntity>,
        notes: List<VaultNoteEntity>,
        exportedAtMillis: Long = System.currentTimeMillis()
    ): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("WA Toolkit — Clean Chat & Vault Reader Export")
        sb.appendLine("Exported: ${fmt.format(Date(exportedAtMillis))}")
        sb.appendLine("Messages: ${messages.size} | Pinned Notes: ${notes.size}")
        sb.appendLine("====================================================")
        sb.appendLine()

        if (notes.isNotEmpty()) {
            sb.appendLine("--- PINNED VAULT NOTES ---")
            notes.forEach { note ->
                sb.appendLine("[${fmt.format(Date(note.createdAt))}] ${note.title}")
                sb.appendLine(note.body)
                sb.appendLine()
            }
        }

        sb.appendLine("--- CAPTURED MESSAGES & HISTORY ---")
        messages.forEach { m ->
            val flags = buildList {
                if (m.isDeleted) add("DELETED")
                if (m.isEdited) add("EDITED")
                if (m.isViewOnceHint) add("VIEW-ONCE")
                if (m.isVip) add("VIP")
            }.joinToString(", ")
            val flagSuffix = if (flags.isNotEmpty()) " [$flags]" else ""
            sb.appendLine("[${fmt.format(Date(m.timestamp))}] ${m.sender}$flagSuffix")
            sb.appendLine("  ${m.messageText}")
            if (m.isEdited && m.previousTexts.isNotBlank()) {
                sb.appendLine("  Previous: ${m.previousTexts}")
            }
            sb.appendLine()
        }
        return sb.toString()
    }
}
