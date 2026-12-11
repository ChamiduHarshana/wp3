package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.components.CartoonButton
import com.example.ui.components.ComicCard
import com.example.ui.components.SpeechBadge
import com.example.ui.components.comicTextFieldColors
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalCartoonTheme
import com.example.util.SoundStickerExportResult
import com.example.util.StickerVideoSourceInfo
import kotlin.math.roundToInt

@Composable
fun SoundStickerScreen(
    sourceInfo: StickerVideoSourceInfo?,
    exportResult: SoundStickerExportResult?,
    isRendering: Boolean,
    renderProgress: Float,
    renderError: String?,
    onBack: () -> Unit,
    onPickVideo: (Uri) -> Unit,
    onCreateSticker: (
        trimStartMs: Long,
        trimEndMs: Long,
        whiteBorder: Boolean,
        cornerRadiusDp: Float,
        caption: String,
        exportWebp: Boolean
    ) -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current

    var trimRangeSec by remember { mutableStateOf(0f..8f) }
    var whiteBorder by remember { mutableStateOf(true) }
    var cornerRadiusDp by remember { mutableFloatStateOf(28f) }
    var captionText by remember { mutableStateOf("") }
    var exportAnimatedWebp by remember { mutableStateOf(true) }

    val totalSec = remember(sourceInfo) {
        ((sourceInfo?.durationMs ?: 0L) / 1000f).coerceAtLeast(1f)
    }

    LaunchedEffect(sourceInfo) {
        if (sourceInfo != null) {
            val durSec = (sourceInfo.durationMs / 1000f).coerceAtLeast(1f)
            val initialEnd = durSec.coerceAtMost(10f)
            trimRangeSec = 0f..initialEnd
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickVideo(uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header with Back button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("sticker_back_btn")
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
                        text = s.stickerMakerTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = theme.textPrimary
                    )
                    Text(
                        text = s.stickerMakerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                }
                SpeechBadge(text = "SFX", containerColor = theme.tertiaryAccent, color = theme.inkBorderColor)
            }
        }

        // Video Picker & Live Sticker Preview
        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                CartoonButton(
                    onClick = {
                        videoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    enabled = !isRendering,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pick_sticker_video_btn")
                ) {
                    Icon(Icons.Filled.VideoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(s.pickVideoForSticker, style = MaterialTheme.typography.labelLarge)
                }

                if (sourceInfo != null) {
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SpeechBadge(
                            text = "512×512 • ${totalSec.roundToInt()}s",
                            color = theme.onPrimaryAccent,
                            containerColor = theme.secondaryAccent,
                            dotVisible = false,
                            showTail = false
                        )
                        if (sourceInfo.hasAudio) {
                            SpeechBadge(
                                text = s.audioPreservedTag,
                                color = theme.onPrimaryAccent,
                                containerColor = theme.primaryAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live 1:1 Die-Cut Sticker Preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewShape = RoundedCornerShape(cornerRadiusDp.dp)
                        Box(
                            modifier = Modifier
                                .size(210.dp)
                                .aspectRatio(1f)
                                .clip(previewShape)
                                .background(theme.backgroundColor)
                                .then(
                                    if (whiteBorder) {
                                        Modifier.border(6.dp, Color.White, previewShape)
                                    } else {
                                        Modifier.border(2.5.dp, theme.inkBorderColor, previewShape)
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = sourceInfo.uri,
                                contentDescription = s.stickerMakerTitle,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(if (whiteBorder) 4.dp else 0.dp)
                                    .clip(previewShape),
                                contentScale = ContentScale.Crop
                            )

                            if (captionText.isNotBlank()) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 14.dp, start = 14.dp, end = 14.dp),
                                    shape = RoundedCornerShape(50),
                                    color = theme.surfaceColor,
                                    border = BorderStroke(2.dp, theme.inkBorderColor)
                                ) {
                                    Text(
                                        text = captionText.trim(),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = theme.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Trim Controls (3s - 15s)
                    val startS = trimRangeSec.start
                    val endS = trimRangeSec.endInclusive
                    val clipDur = (endS - startS).coerceAtLeast(1f)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = s.trimWindowLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = theme.textPrimary
                        )
                        Text(
                            text = "${startS.roundToInt()}s – ${endS.roundToInt()}s (${clipDur.roundToInt()}s)",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                        )
                    }
                    RangeSlider(
                        value = trimRangeSec,
                        onValueChange = { raw ->
                            val minSpan = if (totalSec >= 3f) 3f else totalSec
                            val newStart = raw.start.coerceIn(0f, (totalSec - minSpan).coerceAtLeast(0f))
                            var newEnd = raw.endInclusive.coerceIn(newStart + minSpan, totalSec)
                            if (newEnd - newStart > 15f) {
                                newEnd = newStart + 15f
                            }
                            trimRangeSec = newStart..newEnd
                        },
                        valueRange = 0f..totalSec,
                        colors = SliderDefaults.colors(
                            thumbColor = theme.primaryAccent,
                            activeTrackColor = theme.primaryAccent,
                            inactiveTrackColor = theme.surfaceElevatedColor
                        ),
                        modifier = Modifier.testTag("sticker_trim_slider")
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Die-cut white border toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.stickerBorderToggle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textPrimary
                        )
                        Switch(
                            checked = whiteBorder,
                            onCheckedChange = { whiteBorder = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = theme.onPrimaryAccent,
                                checkedTrackColor = theme.primaryAccent
                            ),
                            modifier = Modifier.testTag("sticker_border_switch")
                        )
                    }

                    // Corner Roundness Slider
                    Text(
                        text = "Corner Radius: ${cornerRadiusDp.roundToInt()}dp",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textSecondary
                    )
                    Slider(
                        value = cornerRadiusDp,
                        onValueChange = { cornerRadiusDp = it },
                        valueRange = 8f..56f,
                        colors = SliderDefaults.colors(
                            thumbColor = theme.primaryAccent,
                            activeTrackColor = theme.primaryAccent
                        )
                    )

                    // Optional Caption Overlay
                    OutlinedTextField(
                        value = captionText,
                        onValueChange = { if (it.length <= 28) captionText = it },
                        label = { Text(s.stickerCaptionHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = comicTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("sticker_caption_input")
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Optional Animated WebP Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Animation, contentDescription = null, tint = theme.secondaryAccent, modifier = Modifier.size(18.dp))
                            Text(
                                text = s.exportWebpToggle,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textPrimary
                            )
                        }
                        Switch(
                            checked = exportAnimatedWebp,
                            onCheckedChange = { exportAnimatedWebp = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = theme.onPrimaryAccent,
                                checkedTrackColor = theme.primaryAccent
                            ),
                            modifier = Modifier.testTag("sticker_webp_switch")
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    CartoonButton(
                        onClick = {
                            onCreateSticker(
                                (trimRangeSec.start * 1000L).toLong(),
                                (trimRangeSec.endInclusive * 1000L).toLong(),
                                whiteBorder,
                                cornerRadiusDp,
                                captionText,
                                exportAnimatedWebp
                            )
                        },
                        enabled = !isRendering,
                        containerColor = theme.secondaryAccent,
                        contentColor = theme.onPrimaryAccent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_sound_sticker_btn")
                    ) {
                        Icon(Icons.Filled.MovieCreation, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.createSoundStickerBtn, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (isRendering) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = s.creatingStickerProgress,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { renderProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                        color = theme.primaryAccent,
                        trackColor = theme.surfaceElevatedColor
                    )
                }

                if (renderError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = renderError,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.dangerAccent
                    )
                }
            }
        }

        // Exported Sticker Results
        if (exportResult != null) {
            item {
                ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                    Text(
                        text = s.stickerReadyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    // MP4 with Sound Card
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.mp4WithSoundLabel, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                            Text(
                                text = "${(exportResult.mp4SizeBytes / 1024).coerceAtLeast(1)} KB • ${(exportResult.durationMs / 1000L).coerceAtLeast(1)}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.textSecondary
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val playIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(exportResult.mp4Uri, "video/mp4")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                try {
                                    context.startActivity(playIntent)
                                } catch (_: Exception) {
                                }
                            },
                            border = BorderStroke(2.dp, theme.inkBorderColor),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = s.playChunk, tint = theme.textPrimary, modifier = Modifier.size(16.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        CartoonButton(
                            onClick = {
                                shareMediaToWhatsApp(context, exportResult.mp4Uri, "video/mp4")
                            },
                            containerColor = theme.primaryAccent,
                            contentColor = theme.onPrimaryAccent,
                            lipDepth = 3.dp,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("share_sticker_mp4_btn")
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(s.shareStickerMp4, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Silent Animated WebP Card (if generated)
                    if (exportResult.webpUri != null) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Animation,
                                contentDescription = null,
                                tint = theme.secondaryAccent,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.animatedWebpLabel, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                                Text(
                                    text = "${(exportResult.webpSizeBytes / 1024).coerceAtLeast(1)} KB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.textSecondary
                                )
                            }
                            CartoonButton(
                                onClick = {
                                    shareMediaToWhatsApp(context, exportResult.webpUri, "image/webp")
                                },
                                containerColor = theme.secondaryAccent,
                                contentColor = theme.onPrimaryAccent,
                                lipDepth = 3.dp,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("share_sticker_webp_btn")
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(s.shareStickerWebp, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

private fun shareMediaToWhatsApp(context: Context, uri: Uri, mimeType: String) {
    val waIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        setPackage("com.whatsapp")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(waIntent)
    } catch (_: ActivityNotFoundException) {
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            null
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
