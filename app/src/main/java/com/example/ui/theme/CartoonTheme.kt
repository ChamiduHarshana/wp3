package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

enum class ComicPresetId {
    JUNGLE_CARTOON,
    CLASSIC_COMIC_POP,
    PASTEL_BUBBLY,
    RETRO_90S,
    CUSTOM
}

enum class ComicPatternType {
    HALFTONE_DOTS,
    DIAGONAL_STRIPES,
    STARS,
    CLEAN
}

@Immutable
data class CartoonThemeData(
    val presetId: ComicPresetId,
    val backgroundColor: Color,
    val surfaceColor: Color,
    val surfaceElevatedColor: Color,
    val primaryAccent: Color,
    val onPrimaryAccent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val inkBorderColor: Color,
    val shadowColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val dangerAccent: Color,
    val dangerContainer: Color,
    val patternColor: Color,
    val outlineThicknessDp: Float,
    val patternType: ComicPatternType,
    val isDark: Boolean
)

val JungleCartoonTheme = CartoonThemeData(
    presetId = ComicPresetId.JUNGLE_CARTOON,
    backgroundColor = Color(0xFF0A2218),
    surfaceColor = Color(0xFF123626),
    surfaceElevatedColor = Color(0xFF194732),
    primaryAccent = Color(0xFF68F86A),
    onPrimaryAccent = Color(0xFF05180C),
    secondaryAccent = Color(0xFF2EE5C7),
    tertiaryAccent = Color(0xFFFDE047),
    inkBorderColor = Color(0xFF04110A),
    shadowColor = Color(0xFF020B06),
    textPrimary = Color(0xFFF1FFF5),
    textSecondary = Color(0xFFA7DFBE),
    dangerAccent = Color(0xFFFF6B7A),
    dangerContainer = Color(0xFF471621),
    patternColor = Color(0xFF39A96B),
    outlineThicknessDp = 3f,
    patternType = ComicPatternType.HALFTONE_DOTS,
    isDark = true
)

val ClassicComicPopTheme = CartoonThemeData(
    presetId = ComicPresetId.CLASSIC_COMIC_POP,
    backgroundColor = Color(0xFFFFF39C),
    surfaceColor = Color(0xFFFFFFFF),
    surfaceElevatedColor = Color(0xFFE6FAFF),
    primaryAccent = Color(0xFF00D4FF),
    onPrimaryAccent = Color(0xFF0B131A),
    secondaryAccent = Color(0xFFFFD600),
    tertiaryAccent = Color(0xFFFF2E63),
    inkBorderColor = Color(0xFF111116),
    shadowColor = Color(0xFF111116),
    textPrimary = Color(0xFF111116),
    textSecondary = Color(0xFF3D4451),
    dangerAccent = Color(0xFFE11D48),
    dangerContainer = Color(0xFFFFE4EA),
    patternColor = Color(0xFFFF9F1C),
    outlineThicknessDp = 3f,
    patternType = ComicPatternType.HALFTONE_DOTS,
    isDark = false
)

val PastelBubblyTheme = CartoonThemeData(
    presetId = ComicPresetId.PASTEL_BUBBLY,
    backgroundColor = Color(0xFFE2FFF4),
    surfaceColor = Color(0xFFFFFBF4),
    surfaceElevatedColor = Color(0xFFFFE7D8),
    primaryAccent = Color(0xFF67E8C3),
    onPrimaryAccent = Color(0xFF1A2836),
    secondaryAccent = Color(0xFFFFAD9F),
    tertiaryAccent = Color(0xFFFFD97D),
    inkBorderColor = Color(0xFF28264C),
    shadowColor = Color(0xFF28264C),
    textPrimary = Color(0xFF222040),
    textSecondary = Color(0xFF56547A),
    dangerAccent = Color(0xFFF43F5E),
    dangerContainer = Color(0xFFFFE5EC),
    patternColor = Color(0xFF7AD9BD),
    outlineThicknessDp = 2.6f,
    patternType = ComicPatternType.STARS,
    isDark = false
)

val Retro90sTheme = CartoonThemeData(
    presetId = ComicPresetId.RETRO_90S,
    backgroundColor = Color(0xFFF9EED7),
    surfaceColor = Color(0xFFFFFDF7),
    surfaceElevatedColor = Color(0xFFE7F6F4),
    primaryAccent = Color(0xFFFF7A2F),
    onPrimaryAccent = Color(0xFF1C130C),
    secondaryAccent = Color(0xFF14B8A6),
    tertiaryAccent = Color(0xFFFACC15),
    inkBorderColor = Color(0xFF201814),
    shadowColor = Color(0xFF201814),
    textPrimary = Color(0xFF201814),
    textSecondary = Color(0xFF5C4D43),
    dangerAccent = Color(0xFFDC2626),
    dangerContainer = Color(0xFFFEE2E2),
    patternColor = Color(0xFFE0B473),
    outlineThicknessDp = 3f,
    patternType = ComicPatternType.DIAGONAL_STRIPES,
    isDark = false
)

object CartoonThemePresets {

    val CustomBackgroundSwatches: List<Long> = listOf(
        0xFF0A2218, // Deep Jungle
        0xFFFFF39C, // Comic Yellow
        0xFFE2FFF4, // Pastel Mint
        0xFFF9EED7, // Retro Cream
        0xFF1A1638, // Midnight Comic Indigo
        0xFFE0F4FF, // Sky Pop Blue
        0xFFFFE5EE, // Bubblegum Pink
        0xFF171A21  // Ink Slate Dark
    )

    val CustomAccentSwatches: List<Long> = listOf(
        0xFF68F86A, // Lime Punch
        0xFF00D4FF, // Electric Cyan
        0xFFFF7A2F, // Tangerine
        0xFFFF4D8D, // Pop Magenta
        0xFFFFD600, // Comic Gold
        0xFF67E8C3, // Mint Fizz
        0xFFA78BFA, // Cartoon Violet
        0xFF2EE5C7  // Moss Teal
    )

    fun parsePresetId(raw: String?): ComicPresetId {
        return ComicPresetId.entries.firstOrNull { it.name == raw } ?: ComicPresetId.JUNGLE_CARTOON
    }

    fun parsePatternType(raw: String?): ComicPatternType {
        return ComicPatternType.entries.firstOrNull { it.name == raw } ?: ComicPatternType.HALFTONE_DOTS
    }

    fun buildCustomTheme(
        bgColorArgb: Long,
        buttonColorArgb: Long,
        outlineThicknessDp: Float,
        patternType: ComicPatternType
    ): CartoonThemeData {
        val bg = Color(bgColorArgb)
        val accent = Color(buttonColorArgb)
        val isDark = bg.luminance() < 0.35f
        val safeOutline = outlineThicknessDp.coerceIn(1.5f, 4.5f)

        val surface = if (isDark) {
            Color(
                red = (bg.red + 0.06f).coerceAtMost(1f),
                green = (bg.green + 0.08f).coerceAtMost(1f),
                blue = (bg.blue + 0.06f).coerceAtMost(1f),
                alpha = 1f
            )
        } else {
            Color(0xFFFFFFFF)
        }

        val surfaceElevated = if (isDark) {
            Color(
                red = (surface.red + 0.05f).coerceAtMost(1f),
                green = (surface.green + 0.06f).coerceAtMost(1f),
                blue = (surface.blue + 0.05f).coerceAtMost(1f),
                alpha = 1f
            )
        } else {
            Color(
                red = (bg.red * 0.3f + 0.7f).coerceAtMost(1f),
                green = (bg.green * 0.3f + 0.7f).coerceAtMost(1f),
                blue = (bg.blue * 0.3f + 0.7f).coerceAtMost(1f),
                alpha = 1f
            )
        }

        val onAccent = if (accent.luminance() < 0.4f) Color(0xFFFFFFFF) else Color(0xFF101318)
        val ink = if (isDark) Color(0xFF040907) else Color(0xFF15151B)

        return CartoonThemeData(
            presetId = ComicPresetId.CUSTOM,
            backgroundColor = bg,
            surfaceColor = surface,
            surfaceElevatedColor = surfaceElevated,
            primaryAccent = accent,
            onPrimaryAccent = onAccent,
            secondaryAccent = if (isDark) Color(0xFF38BDF8) else Color(0xFF14B8A6),
            tertiaryAccent = Color(0xFFFACC15),
            inkBorderColor = ink,
            shadowColor = ink,
            textPrimary = if (isDark) Color(0xFFF4FFF8) else Color(0xFF14151A),
            textSecondary = if (isDark) Color(0xFFB6D8C6) else Color(0xFF4A505D),
            dangerAccent = if (isDark) Color(0xFFFF6B7A) else Color(0xFFE11D48),
            dangerContainer = if (isDark) Color(0xFF471621) else Color(0xFFFFE4EA),
            patternColor = if (isDark) accent.copy(alpha = 0.45f) else ink.copy(alpha = 0.25f),
            outlineThicknessDp = safeOutline,
            patternType = patternType,
            isDark = isDark
        )
    }

    fun resolveTheme(
        presetId: ComicPresetId,
        customBgArgb: Long,
        customButtonArgb: Long,
        customOutlineDp: Float,
        customPatternType: ComicPatternType
    ): CartoonThemeData {
        return when (presetId) {
            ComicPresetId.JUNGLE_CARTOON -> JungleCartoonTheme
            ComicPresetId.CLASSIC_COMIC_POP -> ClassicComicPopTheme
            ComicPresetId.PASTEL_BUBBLY -> PastelBubblyTheme
            ComicPresetId.RETRO_90S -> Retro90sTheme
            ComicPresetId.CUSTOM -> buildCustomTheme(
                bgColorArgb = customBgArgb,
                buttonColorArgb = customButtonArgb,
                outlineThicknessDp = customOutlineDp,
                patternType = customPatternType
            )
        }
    }
}

val LocalCartoonTheme = staticCompositionLocalOf { JungleCartoonTheme }
