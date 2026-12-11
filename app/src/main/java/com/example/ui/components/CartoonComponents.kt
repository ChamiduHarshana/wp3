package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CartoonThemeData
import com.example.ui.theme.ComicPatternType
import com.example.ui.theme.LocalCartoonTheme
import kotlin.math.roundToInt

@Composable
fun ComicPatternBackground(
    modifier: Modifier = Modifier,
    themeOverride: CartoonThemeData? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = themeOverride ?: LocalCartoonTheme.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        theme.backgroundColor,
                        theme.backgroundColor.copy(alpha = 0.94f),
                        theme.surfaceColor.copy(alpha = 0.35f)
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val topBurst = Brush.radialGradient(
                        colors = listOf(theme.primaryAccent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.12f, size.height * 0.08f),
                        radius = size.width * 0.65f
                    )
                    val bottomBurst = Brush.radialGradient(
                        colors = listOf(theme.secondaryAccent.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(size.width * 0.9f, size.height * 0.78f),
                        radius = size.width * 0.6f
                    )
                    val dotList = if (theme.patternType == ComicPatternType.HALFTONE_DOTS) {
                        val step = 38.dp.toPx()
                        val cols = (size.width / step).toInt() + 1
                        val rows = (size.height / step).toInt() + 1
                        buildList(rows * cols) {
                            for (r in 0..rows) {
                                val rowOffset = if (r % 2 == 0) 0f else step * 0.5f
                                val edgeDist = r.toFloat() / rows.coerceAtLeast(1)
                                val radius = (3.2f + (1f - edgeDist) * 2.2f).coerceAtLeast(1.8f)
                                for (c in 0..cols) {
                                    add(Triple(c * step + rowOffset, r * step, radius))
                                }
                            }
                        }
                    } else {
                        emptyList()
                    }
                    val combinedStarPath = if (theme.patternType == ComicPatternType.STARS) {
                        val step = 68.dp.toPx()
                        val cols = (size.width / step).toInt() + 1
                        val rows = (size.height / step).toInt() + 1
                        Path().apply {
                            for (r in 0..rows) {
                                for (c in 0..cols) {
                                    val cx = c * step + if (r % 2 == 0) 14f else 42f
                                    val cy = r * step + ((c * 19) % 24)
                                    val starSize = if ((r + c) % 3 == 0) 9.dp.toPx() else 6.dp.toPx()
                                    moveTo(cx, cy - starSize)
                                    lineTo(cx + starSize * 0.3f, cy - starSize * 0.3f)
                                    lineTo(cx + starSize, cy)
                                    lineTo(cx + starSize * 0.3f, cy + starSize * 0.3f)
                                    lineTo(cx, cy + starSize)
                                    lineTo(cx - starSize * 0.3f, cy + starSize * 0.3f)
                                    lineTo(cx - starSize, cy)
                                    lineTo(cx - starSize * 0.3f, cy - starSize * 0.3f)
                                    close()
                                }
                            }
                        }
                    } else {
                        null
                    }
                    val stripeSpacing = 30.dp.toPx()
                    val stripeStroke = 6.dp.toPx()

                    onDrawBehind {
                        drawCircle(
                            brush = topBurst,
                            radius = size.width * 0.65f,
                            center = Offset(size.width * 0.12f, size.height * 0.08f)
                        )
                        drawCircle(
                            brush = bottomBurst,
                            radius = size.width * 0.6f,
                            center = Offset(size.width * 0.9f, size.height * 0.78f)
                        )

                        when (theme.patternType) {
                            ComicPatternType.HALFTONE_DOTS -> {
                                val dotColor = theme.patternColor.copy(alpha = 0.16f)
                                for (i in dotList.indices) {
                                    val dot = dotList[i]
                                    drawCircle(
                                        color = dotColor,
                                        radius = dot.third,
                                        center = Offset(dot.first, dot.second)
                                    )
                                }
                            }

                            ComicPatternType.DIAGONAL_STRIPES -> {
                                val stripeColor = theme.patternColor.copy(alpha = 0.15f)
                                val total = size.width + size.height
                                var x = -size.height
                                while (x < total) {
                                    drawLine(
                                        color = stripeColor,
                                        start = Offset(x, 0f),
                                        end = Offset(x + size.height, size.height),
                                        strokeWidth = stripeStroke
                                    )
                                    x += stripeSpacing
                                }
                            }

                            ComicPatternType.STARS -> {
                                combinedStarPath?.let { path ->
                                    drawPath(
                                        path = path,
                                        color = theme.patternColor.copy(alpha = 0.22f)
                                    )
                                }
                            }

                            ComicPatternType.CLEAN -> Unit
                        }
                    }
                }
        )
        content()
    }
}

@Composable
fun CartoonButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    cornerRadius: Dp = 16.dp,
    lipDepth: Dp = 5.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val theme = LocalCartoonTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressOffsetDp by animateDpAsState(
        targetValue = if (pressed && enabled) lipDepth - 1.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cartoon_btn_offset"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cartoon_btn_scale"
    )

    val fill = (containerColor ?: theme.primaryAccent).let {
        if (enabled) it else it.copy(alpha = 0.5f)
    }
    val fg = contentColor ?: theme.onPrimaryAccent
    val outlineDp = theme.outlineThicknessDp.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .padding(bottom = lipDepth),
        propagateMinConstraints = true
    ) {
        // Chunky 3D comic bottom lip shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = lipDepth)
                .clip(shape)
                .background(theme.shadowColor.copy(alpha = if (enabled) 1f else 0.45f))
        )

        // Tactile foreground face
        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .offset { IntOffset(0, pressOffsetDp.roundToPx()) }
                .clip(shape)
                .background(fill)
                .border(BorderStroke(outlineDp, theme.inkBorderColor), shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            // Top-left glossy comic highlight pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 5.dp)
                    .size(width = 30.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (enabled) 0.52f else 0.2f))
            )

            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CompositionLocalProvider(LocalContentColor provides fg) {
                    content()
                }
            }
        }
    }
}

@Composable
fun ComicCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalCartoonTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val offsetDelta by animateDpAsState(
        targetValue = if (onClick != null && pressed) 2.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "comic_card_offset"
    )

    val bgColor = containerColor ?: if (elevated) theme.surfaceElevatedColor else theme.surfaceColor
    val shadowOffset = if (elevated) 5.dp else 3.5.dp
    val outlineDp = theme.outlineThicknessDp.dp

    Box(
        modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        // Hard comic ink shadow backing
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .clip(shape)
                .background(theme.shadowColor)
        )

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetDelta.roundToPx(), offsetDelta.roundToPx()) }
                .then(
                    if (onClick != null) {
                        Modifier
                            .clip(shape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null,
                                onClick = onClick
                            )
                    } else {
                        Modifier
                    }
                ),
            shape = shape,
            color = bgColor,
            border = BorderStroke(outlineDp, theme.inkBorderColor)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                // Subtle top glossy rim highlight inside comic panel
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 6.dp)
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (theme.isDark) 0.16f else 0.55f))
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(contentPadding),
                    content = content
                )
            }
        }
    }
}

@Composable
fun SpeechBadge(
    text: String,
    color: Color? = null,
    containerColor: Color? = null,
    modifier: Modifier = Modifier,
    dotVisible: Boolean = true,
    showTail: Boolean = true
) {
    val theme = LocalCartoonTheme.current
    val fillColor = containerColor ?: theme.tertiaryAccent
    val labelColor = color ?: if (fillColor == theme.tertiaryAccent) theme.inkBorderColor else theme.textPrimary
    val bubbleShape = RoundedCornerShape(
        topStart = 12.dp,
        topEnd = 12.dp,
        bottomEnd = 12.dp,
        bottomStart = if (showTail) 2.dp else 12.dp
    )

    Column(modifier = modifier) {
        Surface(
            shape = bubbleShape,
            color = fillColor,
            border = BorderStroke(2.dp, theme.inkBorderColor)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (dotVisible) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(labelColor)
                    )
                }
                Text(
                    text = text.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = labelColor,
                    maxLines = 1
                )
            }
        }
        if (showTail) {
            Canvas(modifier = Modifier.padding(start = 6.dp).size(width = 10.dp, height = 5.dp)) {
                val tail = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path = tail, color = fillColor)
                drawPath(
                    path = tail,
                    color = theme.inkBorderColor,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun comicTextFieldColors(): TextFieldColors {
    val theme = LocalCartoonTheme.current
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = theme.primaryAccent,
        unfocusedBorderColor = theme.inkBorderColor.copy(alpha = 0.7f),
        focusedContainerColor = theme.surfaceColor.copy(alpha = 0.85f),
        unfocusedContainerColor = theme.surfaceColor.copy(alpha = 0.65f),
        focusedTextColor = theme.textPrimary,
        unfocusedTextColor = theme.textPrimary,
        focusedLabelColor = if (theme.isDark) theme.primaryAccent else theme.textPrimary,
        unfocusedLabelColor = theme.textSecondary,
        focusedPlaceholderColor = theme.textSecondary,
        unfocusedPlaceholderColor = theme.textSecondary
    )
}

@Composable
fun CartoonCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 68.dp,
    lipDepth: Dp = 4.dp,
    containerColor: Color? = null,
    contentColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val theme = LocalCartoonTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressOffsetDp by animateDpAsState(
        targetValue = if (pressed && enabled) lipDepth - 1.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cartoon_circle_offset"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cartoon_circle_scale"
    )

    val fill = (containerColor ?: theme.surfaceElevatedColor).let {
        if (enabled) it else it.copy(alpha = 0.55f)
    }
    val fg = contentColor ?: theme.textPrimary
    val outlineDp = theme.outlineThicknessDp.dp

    Box(
        modifier = modifier
            .size(width = size, height = size + lipDepth)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .padding(bottom = lipDepth)
    ) {
        // Chunky bottom comic ink shadow
        Box(
            modifier = Modifier
                .size(size)
                .offset(y = lipDepth)
                .clip(CircleShape)
                .background(theme.shadowColor.copy(alpha = if (enabled) 1f else 0.45f))
        )

        // Tactile circular button face
        Box(
            modifier = Modifier
                .size(size)
                .offset { IntOffset(0, pressOffsetDp.roundToPx()) }
                .clip(CircleShape)
                .background(fill)
                .border(BorderStroke(outlineDp, theme.inkBorderColor), CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            // Top-left glossy comic shine pill
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = size * 0.22f, top = size * 0.12f)
                    .size(width = size * 0.34f, height = 5.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (enabled) 0.45f else 0.18f))
            )
            CompositionLocalProvider(LocalContentColor provides fg) {
                content()
            }
        }
    }
}

@Composable
fun CartoonPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    lipDepth: Dp = 3.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 11.dp, vertical = 6.dp),
    content: @Composable RowScope.() -> Unit
) {
    val theme = LocalCartoonTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val pressOffsetDp by animateDpAsState(
        targetValue = if (pressed && enabled) lipDepth - 0.5.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cartoon_pill_offset"
    )
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "cartoon_pill_scale"
    )

    val fill = (containerColor ?: theme.surfaceElevatedColor).let {
        if (enabled) it else it.copy(alpha = 0.55f)
    }
    val fg = contentColor ?: theme.textPrimary
    val outlineDp = theme.outlineThicknessDp.coerceAtMost(2.6f).dp
    val shape = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .padding(bottom = lipDepth),
        propagateMinConstraints = true
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(y = lipDepth)
                .clip(shape)
                .background(theme.shadowColor.copy(alpha = if (enabled) 1f else 0.45f))
        )

        Box(
            modifier = Modifier
                .defaultMinSize(minHeight = 36.dp)
                .offset { IntOffset(0, pressOffsetDp.roundToPx()) }
                .clip(shape)
                .background(fill)
                .border(BorderStroke(outlineDp, theme.inkBorderColor), shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 10.dp, top = 3.dp)
                    .size(width = 18.dp, height = 3.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = if (enabled) 0.48f else 0.18f))
            )

            Row(
                modifier = Modifier.padding(contentPadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CompositionLocalProvider(LocalContentColor provides fg) {
                    content()
                }
            }
        }
    }
}

@Composable
fun ComicDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    content: @Composable ColumnScope.() -> Unit,
    buttons: @Composable RowScope.() -> Unit
) {
    val theme = LocalCartoonTheme.current
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest) {
        ComicCard(
            modifier = modifier.fillMaxWidth(),
            elevated = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (!badgeText.isNullOrBlank()) {
                    SpeechBadge(
                        text = badgeText,
                        containerColor = theme.tertiaryAccent,
                        color = theme.inkBorderColor,
                        dotVisible = false,
                        showTail = false
                    )
                }
            }
            Box(modifier = Modifier.height(10.dp))
            content()
            Box(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                content = buttons
            )
        }
    }
}

