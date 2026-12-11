package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalCartoonTheme

@Composable
fun RainyForestBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    ComicPatternBackground(
        modifier = modifier,
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    shape: Shape = RoundedCornerShape(22.dp),
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    ComicCard(
        modifier = modifier,
        elevated = elevated,
        shape = shape,
        contentPadding = contentPadding,
        onClick = onClick,
        content = content
    )
}

@Composable
fun StatusPill(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
    dotVisible: Boolean = true
) {
    SpeechBadge(
        text = text,
        color = color,
        containerColor = containerColor,
        modifier = modifier,
        dotVisible = dotVisible,
        showTail = true
    )
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier, verticalPadding: Dp = 8.dp) {
    val theme = LocalCartoonTheme.current
    Box(
        modifier = modifier
            .padding(vertical = verticalPadding)
            .fillMaxWidth()
            .height(2.dp)
            .background(theme.inkBorderColor.copy(alpha = 0.25f))
    )
}
