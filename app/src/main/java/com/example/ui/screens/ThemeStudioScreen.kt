package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ToolkitSettings
import com.example.ui.components.CartoonButton
import com.example.ui.components.ComicCard
import com.example.ui.components.ComicPatternBackground
import com.example.ui.components.SpeechBadge
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.CartoonThemeData
import com.example.ui.theme.CartoonThemePresets
import com.example.ui.theme.ClassicComicPopTheme
import com.example.ui.theme.ComicPatternType
import com.example.ui.theme.ComicPresetId
import com.example.ui.theme.JungleCartoonTheme
import com.example.ui.theme.LocalCartoonTheme
import com.example.ui.theme.PastelBubblyTheme
import com.example.ui.theme.Retro90sTheme
import java.util.Locale

private data class ThemePresetCardSpec(
    val id: ComicPresetId,
    val title: String,
    val previewTheme: CartoonThemeData
)

@Composable
fun ThemeStudioScreen(
    settings: ToolkitSettings,
    onSelectPreset: (ComicPresetId) -> Unit,
    onUpdateCustomTheme: (bgArgb: Long, btnArgb: Long, outlineDp: Float, pattern: ComicPatternType) -> Unit,
    onBack: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current

    var customBg by remember(settings.customBgColorArgb) { mutableLongStateOf(settings.customBgColorArgb) }
    var customBtn by remember(settings.customButtonColorArgb) { mutableLongStateOf(settings.customButtonColorArgb) }
    var customOutline by remember(settings.customOutlineThicknessDp) { mutableFloatStateOf(settings.customOutlineThicknessDp) }
    var customPattern by remember(settings.customPatternType) { mutableStateOf(settings.customPatternType) }

    val presets = listOf(
        ThemePresetCardSpec(ComicPresetId.JUNGLE_CARTOON, s.presetJungleCartoon, JungleCartoonTheme),
        ThemePresetCardSpec(ComicPresetId.CLASSIC_COMIC_POP, s.presetClassicComic, ClassicComicPopTheme),
        ThemePresetCardSpec(ComicPresetId.PASTEL_BUBBLY, s.presetPastelBubbly, PastelBubblyTheme),
        ThemePresetCardSpec(ComicPresetId.RETRO_90S, s.presetRetro90s, Retro90sTheme),
        ThemePresetCardSpec(
            ComicPresetId.CUSTOM,
            s.presetCustomBuilder,
            CartoonThemePresets.buildCustomTheme(customBg, customBtn, customOutline, customPattern)
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (onBack != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("theme_studio_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = theme.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.themeStudioTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = theme.textPrimary
                        )
                        Text(
                            text = s.themeStudioSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                    SpeechBadge(text = "PRO", containerColor = theme.tertiaryAccent)
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.themeStudioTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.textPrimary
                        )
                        Text(
                            text = s.themeStudioSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                    }
                    SpeechBadge(text = "PRO", containerColor = theme.tertiaryAccent)
                }
            }
        }

        // Live Interactive Comic Preview Card
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true, contentPadding = PaddingValues(12.dp)) {
                Text(
                    text = s.livePreviewLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(172.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(BorderStroke(theme.outlineThicknessDp.dp, theme.inkBorderColor), RoundedCornerShape(18.dp))
                ) {
                    ComicPatternBackground(themeOverride = theme) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ComicCard(
                                modifier = Modifier.fillMaxWidth(),
                                elevated = false,
                                contentPadding = PaddingValues(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SpeechBadge(text = "LIVE", containerColor = theme.primaryAccent, color = theme.onPrimaryAccent)
                                    SpeechBadge(text = "HD", containerColor = theme.secondaryAccent, color = theme.onPrimaryAccent, showTail = false)
                                    SpeechBadge(text = "VAULT", containerColor = theme.tertiaryAccent, color = theme.inkBorderColor, showTail = false)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = presets.first { it.id == settings.comicPresetId }.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                CartoonButton(
                                    onClick = {
                                        Toast.makeText(context, "Boing! ${presets.first { it.id == settings.comicPresetId }.title}", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("theme_preview_tap_btn")
                                ) {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.appName, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Theme Presets Selector
        item {
            Text(
                text = s.themePresetsLabel,
                style = MaterialTheme.typography.titleMedium,
                color = theme.textPrimary
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                presets.forEach { spec ->
                    val selected = settings.comicPresetId == spec.id
                    ComicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_preset_${spec.id.name.lowercase()}"),
                        elevated = selected,
                        onClick = { onSelectPreset(spec.id) },
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                // Mini comic swatch badge
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(spec.previewTheme.backgroundColor)
                                        .border(
                                            BorderStroke(2.5.dp, spec.previewTheme.inkBorderColor),
                                            RoundedCornerShape(14.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(CircleShape)
                                            .background(spec.previewTheme.primaryAccent)
                                            .border(2.dp, spec.previewTheme.inkBorderColor, CircleShape)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = spec.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = theme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${spec.previewTheme.patternType.name.replace('_', ' ')} • ${String.format(Locale.US, "%.1f", spec.previewTheme.outlineThicknessDp)}dp",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = theme.textSecondary
                                    )
                                }
                            }
                            if (selected) {
                                SpeechBadge(
                                    text = "ACTIVE",
                                    containerColor = theme.primaryAccent,
                                    color = theme.onPrimaryAccent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = spec.title,
                                    tint = theme.textSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Custom Theme Builder Section
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Text(
                    text = s.customBuilderTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = s.bgColorSwatchesLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CartoonThemePresets.CustomBackgroundSwatches.forEach { argb ->
                        val isPicked = customBg == argb
                        val swatchColor = Color(argb)
                        val checkTint = if (swatchColor.luminance() > 0.42f) Color(0xFF101318) else Color.White
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 51.dp)
                                .padding(bottom = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .offset(y = 3.dp)
                                    .clip(CircleShape)
                                    .background(theme.shadowColor)
                            )
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        BorderStroke(if (isPicked) 3.5.dp else 2.2.dp, theme.inkBorderColor),
                                        CircleShape
                                    )
                                    .clickable {
                                        customBg = argb
                                        onUpdateCustomTheme(argb, customBtn, customOutline, customPattern)
                                    }
                                    .testTag("custom_bg_${argb}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 10.dp, top = 6.dp)
                                        .size(width = 14.dp, height = 4.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.45f))
                                )
                                if (isPicked) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = checkTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = s.btnColorSwatchesLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CartoonThemePresets.CustomAccentSwatches.forEach { argb ->
                        val isPicked = customBtn == argb
                        val swatchColor = Color(argb)
                        val checkTint = if (swatchColor.luminance() > 0.42f) Color(0xFF101318) else Color.White
                        Box(
                            modifier = Modifier
                                .size(width = 48.dp, height = 51.dp)
                                .padding(bottom = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .offset(y = 3.dp)
                                    .clip(CircleShape)
                                    .background(theme.shadowColor)
                            )
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        BorderStroke(if (isPicked) 3.5.dp else 2.2.dp, theme.inkBorderColor),
                                        CircleShape
                                    )
                                    .clickable {
                                        customBtn = argb
                                        onUpdateCustomTheme(customBg, argb, customOutline, customPattern)
                                    }
                                    .testTag("custom_btn_${argb}"),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 10.dp, top = 6.dp)
                                        .size(width = 14.dp, height = 4.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.5f))
                                )
                                if (isPicked) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = checkTint,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "${s.outlineThicknessLabel}: ${String.format(Locale.US, "%.1f", customOutline)}dp",
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textPrimary
                )
                Slider(
                    value = customOutline,
                    onValueChange = { customOutline = it },
                    onValueChangeFinished = {
                        onUpdateCustomTheme(customBg, customBtn, customOutline, customPattern)
                    },
                    valueRange = 1.5f..4.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = theme.primaryAccent,
                        activeTrackColor = theme.primaryAccent,
                        inactiveTrackColor = theme.inkBorderColor.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier.testTag("custom_outline_slider")
                )

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = s.patternStyleLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ComicPatternType.HALFTONE_DOTS to s.patternHalftoneDots,
                        ComicPatternType.DIAGONAL_STRIPES to s.patternDiagonalStripes,
                        ComicPatternType.STARS to s.patternStars,
                        ComicPatternType.CLEAN to s.patternClean
                    ).forEach { (pat, label) ->
                        val active = customPattern == pat
                        FilterChip(
                            selected = active,
                            onClick = {
                                customPattern = pat
                                onUpdateCustomTheme(customBg, customBtn, customOutline, pat)
                            },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.primaryAccent,
                                selectedLabelColor = theme.onPrimaryAccent,
                                containerColor = theme.surfaceElevatedColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor),
                            modifier = Modifier.testTag("pattern_chip_${pat.name.lowercase()}")
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(18.dp)) }
    }
}
