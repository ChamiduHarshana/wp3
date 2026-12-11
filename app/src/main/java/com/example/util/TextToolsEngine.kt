package com.example.util

data class StylishTextVariant(
    val styleName: String,
    val transformed: String
)

object TextToolsEngine {

    private val styles: List<Pair<String, (Char) -> String>> = listOf(
        "Bold Serif" to { c -> mapAscii(c, 0x1D400, 0x1D41A, 0x1D7CE) },
        "Sans Bold" to { c -> mapAscii(c, 0x1D5D4, 0x1D5EE, 0x1D7EC) },
        "Italic Serif" to { c -> mapAscii(c, 0x1D434, 0x1D44E, null) },
        "Bold Script" to { c -> mapAscii(c, 0x1D4D0, 0x1D4EA, null) },
        "Fraktur" to { c -> mapAscii(c, 0x1D56C, 0x1D586, null) },
        "Monospace" to { c -> mapAscii(c, 0x1D670, 0x1D68A, 0x1D7F6) },
        "Double-Struck" to { c -> mapDoubleStruck(c) },
        "Circled" to { c -> mapCircled(c) },
        "Wide Aesthetic" to { c -> mapFullWidth(c) }
    )

    fun generateStylishVariants(input: String): List<StylishTextVariant> {
        val text = input.ifBlank { "WA Toolkit" }
        return styles.map { (name, mapper) ->
            val sb = StringBuilder()
            for (ch in text) {
                sb.append(mapper(ch))
            }
            StylishTextVariant(styleName = name, transformed = sb.toString())
        }
    }

    fun repeatText(input: String, count: Int, newLine: Boolean): String {
        if (input.isEmpty() || count <= 0) return ""
        val safeCount = count.coerceIn(1, 500)
        val separator = if (newLine) "\n" else " "
        return (1..safeCount).joinToString(separator) { input }
    }

    fun generateBlankMessage(length: Int): String {
        val safeLength = length.coerceIn(1, 100)
        // Hangul Filler (\u3164) is rendered invisibly while bypassing WhatsApp's whitespace trim
        return "\u3164".repeat(safeLength)
    }

    private fun mapAscii(c: Char, upperBase: Int, lowerBase: Int, digitBase: Int?): String {
        return when (c) {
            in 'A'..'Z' -> String(Character.toChars(upperBase + (c - 'A')))
            in 'a'..'z' -> String(Character.toChars(lowerBase + (c - 'a')))
            in '0'..'9' -> if (digitBase != null) String(Character.toChars(digitBase + (c - '0'))) else c.toString()
            else -> c.toString()
        }
    }

    private fun mapDoubleStruck(c: Char): String {
        return when (c) {
            'C' -> "ℂ"
            'H' -> "ℍ"
            'N' -> "ℕ"
            'P' -> "ℙ"
            'Q' -> "ℚ"
            'R' -> "ℝ"
            'Z' -> "ℤ"
            in 'A'..'Z' -> String(Character.toChars(0x1D538 + (c - 'A')))
            in 'a'..'z' -> String(Character.toChars(0x1D552 + (c - 'a')))
            in '0'..'9' -> String(Character.toChars(0x1D7D8 + (c - '0')))
            else -> c.toString()
        }
    }

    private fun mapCircled(c: Char): String {
        return when (c) {
            in 'A'..'Z' -> String(Character.toChars(0x24B6 + (c - 'A')))
            in 'a'..'z' -> String(Character.toChars(0x24D0 + (c - 'a')))
            '0' -> "⓪"
            in '1'..'9' -> String(Character.toChars(0x2460 + (c - '1')))
            else -> c.toString()
        }
    }

    private fun mapFullWidth(c: Char): String {
        return when {
            c == ' ' -> "\u3000"
            c in '!'..'~' -> String(Character.toChars(0xFF01 + (c - '!')))
            else -> c.toString()
        }
    }
}
