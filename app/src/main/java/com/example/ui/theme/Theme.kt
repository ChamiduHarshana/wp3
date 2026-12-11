package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp

val WAToolkitShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun WAToolkitTheme(
    cartoonTheme: CartoonThemeData = JungleCartoonTheme,
    content: @Composable () -> Unit
) {
    val colorScheme = if (cartoonTheme.isDark) {
        darkColorScheme(
            primary = cartoonTheme.primaryAccent,
            onPrimary = cartoonTheme.onPrimaryAccent,
            primaryContainer = cartoonTheme.surfaceElevatedColor,
            onPrimaryContainer = cartoonTheme.textPrimary,
            secondary = cartoonTheme.secondaryAccent,
            onSecondary = cartoonTheme.onPrimaryAccent,
            secondaryContainer = cartoonTheme.surfaceColor,
            onSecondaryContainer = cartoonTheme.textPrimary,
            tertiary = cartoonTheme.tertiaryAccent,
            onTertiary = cartoonTheme.inkBorderColor,
            background = cartoonTheme.backgroundColor,
            onBackground = cartoonTheme.textPrimary,
            surface = cartoonTheme.surfaceColor,
            onSurface = cartoonTheme.textPrimary,
            surfaceVariant = cartoonTheme.surfaceElevatedColor,
            onSurfaceVariant = cartoonTheme.textSecondary,
            outline = cartoonTheme.inkBorderColor,
            outlineVariant = cartoonTheme.inkBorderColor.copy(alpha = 0.6f),
            error = cartoonTheme.dangerAccent,
            onError = cartoonTheme.onPrimaryAccent,
            errorContainer = cartoonTheme.dangerContainer,
            onErrorContainer = cartoonTheme.dangerAccent
        )
    } else {
        lightColorScheme(
            primary = cartoonTheme.primaryAccent,
            onPrimary = cartoonTheme.onPrimaryAccent,
            primaryContainer = cartoonTheme.surfaceElevatedColor,
            onPrimaryContainer = cartoonTheme.textPrimary,
            secondary = cartoonTheme.secondaryAccent,
            onSecondary = cartoonTheme.onPrimaryAccent,
            secondaryContainer = cartoonTheme.surfaceColor,
            onSecondaryContainer = cartoonTheme.textPrimary,
            tertiary = cartoonTheme.tertiaryAccent,
            onTertiary = cartoonTheme.inkBorderColor,
            background = cartoonTheme.backgroundColor,
            onBackground = cartoonTheme.textPrimary,
            surface = cartoonTheme.surfaceColor,
            onSurface = cartoonTheme.textPrimary,
            surfaceVariant = cartoonTheme.surfaceElevatedColor,
            onSurfaceVariant = cartoonTheme.textSecondary,
            outline = cartoonTheme.inkBorderColor,
            outlineVariant = cartoonTheme.inkBorderColor.copy(alpha = 0.6f),
            error = cartoonTheme.dangerAccent,
            onError = cartoonTheme.surfaceColor,
            errorContainer = cartoonTheme.dangerContainer,
            onErrorContainer = cartoonTheme.dangerAccent
        )
    }

    CompositionLocalProvider(LocalCartoonTheme provides cartoonTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WAToolkitTypography,
            shapes = WAToolkitShapes,
            content = content
        )
    }
}
