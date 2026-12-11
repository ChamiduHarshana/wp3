package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.example.ui.components.CartoonButton
import com.example.ui.components.ComicCard
import com.example.ui.components.SpeechBadge
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalCartoonTheme
import com.example.util.HdPreparedAsset
import com.example.util.HdSourceSummary
import com.example.util.HdStatusPreparerEngine
import com.example.util.SplitVideoChunk
import com.example.util.StatusFramingMode
import com.example.util.StatusMediaItem
import com.example.util.StatusSafHelper
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusSaverScreen(
    initialTab: Int = 0,
    statusTreeUri: String?,
    statusItems: List<StatusMediaItem>,
    isScanning: Boolean,
    splitChunks: List<SplitVideoChunk>,
    isSplitting: Boolean,
    splitProgress: Float,
    splitError: String?,
    hdSourceSummary: HdSourceSummary?,
    hdFramingMode: StatusFramingMode,
    hdSplitLongVideo: Boolean,
    hdPreparedAssets: List<HdPreparedAsset>,
    isPreparingHd: Boolean,
    hdPrepProgress: Float,
    hdPrepError: String?,
    onFolderPicked: (Uri) -> Unit,
    onRescan: () -> Unit,
    onSaveStatus: suspend (StatusMediaItem) -> Boolean,
    onSplitVideo: (Uri) -> Unit,
    onPickHdMedia: (Uri) -> Unit,
    onSetHdFramingMode: (StatusFramingMode) -> Unit,
    onSetHdSplitLongVideo: (Boolean) -> Unit,
    onPrepareHdExport: () -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var useBusinessFolder by remember { mutableStateOf(false) }
    var previewItem by remember { mutableStateOf<StatusMediaItem?>(null) }

    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, 2)
    }

    val safFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
            }
            onFolderPicked(uri)
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSplitVideo(uri)
        }
    }

    val hdMediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickHdMedia(uri)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 900.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (selectedTab == 2) s.hdPreparerTitle else s.statusSaverTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = theme.textPrimary
                )
                Text(
                    text = if (selectedTab == 2) s.hdPreparerSubtitle else s.statusSaverSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
            SpeechBadge(
                text = if (selectedTab == 2) "HD" else "MEDIA",
                containerColor = if (selectedTab == 2) theme.tertiaryAccent else theme.secondaryAccent,
                color = if (selectedTab == 2) theme.inkBorderColor else theme.onPrimaryAccent
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val tabShape = RoundedCornerShape(16.dp)
        val tabIndicatorColor = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = theme.surfaceColor,
            contentColor = tabIndicatorColor,
            modifier = Modifier
                .clip(tabShape)
                .border(BorderStroke(2.5.dp, theme.inkBorderColor), tabShape)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(s.navStatus, maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_status_saver")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("30s Splitter", maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_video_splitter")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(s.tabHdPreparer, maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_hd_preparer")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedTab) {
            0 -> {
                // SAF Folder Controls
                ComicCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    if (statusTreeUri == null) {
                        Text(
                            text = s.statusOnboardingTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = s.statusOnboardingDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CartoonButton(
                            onClick = {
                                safFolderLauncher.launch(
                                    StatusSafHelper.buildInitialStatusTreeUri(useBusinessFolder)
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("pick_status_folder_btn")
                        ) {
                            Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (statusTreeUri == null) s.selectStatusFolder else s.switchBusinessFolder,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (statusTreeUri != null) {
                            OutlinedButton(
                                onClick = onRescan,
                                modifier = Modifier.height(48.dp).testTag("rescan_status_btn"),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(2.dp, theme.inkBorderColor)
                            ) {
                                Icon(
                                    Icons.Filled.Refresh,
                                    contentDescription = s.rescanFolder,
                                    tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (useBusinessFolder) "Target: WhatsApp Business" else "Target: WhatsApp",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.secondaryAccent
                        )
                        TextButton(onClick = { useBusinessFolder = !useBusinessFolder }) {
                            Text(
                                text = if (useBusinessFolder) "Use Standard WA" else "Use WA Business",
                                color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isScanning) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = theme.primaryAccent)
                    }
                } else if (statusItems.isEmpty()) {
                    ComicCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PermMedia,
                                contentDescription = null,
                                tint = theme.textSecondary,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = s.noStatusFound,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(150.dp),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        items(statusItems, key = { it.uri.toString() }) { item ->
                            StatusMediaCard(
                                item = item,
                                saveLabel = s.saveToGallery,
                                onPreview = { previewItem = item },
                                onSave = {
                                    scope.launch {
                                        val saved = onSaveStatus(item)
                                        Toast.makeText(
                                            context,
                                            if (saved) s.savedSuccess else s.saveFailed,
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            )
                        }
                    }
                }
            }

            1 -> {
                // 30-Second Video Splitter Tab
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    item {
                        ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                            Text(
                                text = s.videoSplitterTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = s.videoSplitterSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            CartoonButton(
                                onClick = {
                                    videoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                enabled = !isSplitting,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pick_video_split_btn")
                            ) {
                                Icon(Icons.Filled.ContentCut, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.pickVideoToSplit, style = MaterialTheme.typography.labelLarge)
                            }

                            if (isSplitting) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = s.splittingProgress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { splitProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                                    color = theme.primaryAccent,
                                    trackColor = theme.surfaceElevatedColor
                                )
                            }

                            if (splitError != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = splitError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.dangerAccent
                                )
                            }
                        }
                    }

                    if (splitChunks.isNotEmpty()) {
                        item {
                            Text(
                                text = "${s.splitChunksTitle} (${splitChunks.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                        }
                        items(splitChunks, key = { it.uri.toString() }) { chunk ->
                            ComicCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = theme.primaryAccent,
                                        border = BorderStroke(2.dp, theme.inkBorderColor),
                                        modifier = Modifier.size(44.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.VideoFile,
                                                contentDescription = null,
                                                tint = theme.onPrimaryAccent
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = chunk.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = theme.textPrimary
                                        )
                                        Text(
                                            text = "${(chunk.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = theme.textSecondary
                                        )
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            val playIntent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(chunk.uri, "video/mp4")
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
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(s.playChunk, style = MaterialTheme.typography.labelMedium, color = theme.textPrimary)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    CartoonButton(
                                        onClick = {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "video/mp4"
                                                putExtra(Intent.EXTRA_STREAM, chunk.uri)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, s.shareChunk))
                                        },
                                        containerColor = theme.primaryAccent,
                                        contentColor = theme.onPrimaryAccent,
                                        lipDepth = 3.dp,
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = s.shareChunk, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(s.shareChunk, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // HD Status Upload Preparer Tab
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    // HD Reminder Banner
                    item {
                        ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.TipsAndUpdates,
                                    contentDescription = null,
                                    tint = theme.tertiaryAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = s.hdQualityReminderTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = theme.textPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = s.hdQualityReminderDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                    }

                    // Media Picker & Framing Options Card
                    item {
                        ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                            CartoonButton(
                                onClick = {
                                    hdMediaPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                                enabled = !isPreparingHd,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("pick_hd_media_btn")
                            ) {
                                Icon(Icons.Filled.HighQuality, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(s.pickMediaForHd, style = MaterialTheme.typography.labelLarge)
                            }

                            if (hdSourceSummary != null) {
                                Spacer(modifier = Modifier.height(14.dp))

                                // Source Metadata Pill Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = s.sourceInfoLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = theme.textSecondary
                                    )
                                    val infoText = buildString {
                                        append("${hdSourceSummary.width}×${hdSourceSummary.height}")
                                        if (hdSourceSummary.isVideo) {
                                            val secs = (hdSourceSummary.durationMs / 1000L).coerceAtLeast(1L)
                                            append(" • ${secs}s • ${HdStatusPreparerEngine.formatBitrateMbps(hdSourceSummary.bitrateBps)}")
                                        }
                                    }
                                    SpeechBadge(
                                        text = infoText,
                                        color = theme.onPrimaryAccent,
                                        containerColor = theme.secondaryAccent,
                                        dotVisible = false,
                                        showTail = false
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                // Live 9:16 Preview Frame
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(230.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(9f / 16f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(theme.backgroundColor)
                                            .border(2.5.dp, theme.inkBorderColor, RoundedCornerShape(16.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (hdFramingMode == StatusFramingMode.FIT_BLUR) {
                                            AsyncImage(
                                                model = hdSourceSummary.uri,
                                                contentDescription = null,
                                                modifier = Modifier.fillMaxSize().blur(18.dp),
                                                contentScale = ContentScale.Crop
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(theme.backgroundColor.copy(alpha = 0.35f))
                                            )
                                            AsyncImage(
                                                model = hdSourceSummary.uri,
                                                contentDescription = s.sourceInfoLabel,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Fit
                                            )
                                        } else {
                                            AsyncImage(
                                                model = hdSourceSummary.uri,
                                                contentDescription = s.sourceInfoLabel,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                        if (hdSourceSummary.isVideo) {
                                            Surface(
                                                shape = CircleShape,
                                                color = theme.primaryAccent,
                                                border = BorderStroke(2.dp, theme.inkBorderColor),
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PlayArrow,
                                                        contentDescription = null,
                                                        tint = theme.onPrimaryAccent
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = s.framingModeLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textSecondary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = hdFramingMode == StatusFramingMode.FIT_BLUR,
                                        onClick = { onSetHdFramingMode(StatusFramingMode.FIT_BLUR) },
                                        leadingIcon = { Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(s.framingFitBlur) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = theme.primaryAccent,
                                            selectedLabelColor = theme.onPrimaryAccent,
                                            containerColor = theme.surfaceElevatedColor,
                                            labelColor = theme.textPrimary
                                        ),
                                        border = BorderStroke(2.dp, theme.inkBorderColor),
                                        modifier = Modifier.testTag("hd_mode_fit_blur")
                                    )
                                    FilterChip(
                                        selected = hdFramingMode == StatusFramingMode.CLEAN_CROP,
                                        onClick = { onSetHdFramingMode(StatusFramingMode.CLEAN_CROP) },
                                        leadingIcon = { Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(s.framingCleanCrop) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = theme.primaryAccent,
                                            selectedLabelColor = theme.onPrimaryAccent,
                                            containerColor = theme.surfaceElevatedColor,
                                            labelColor = theme.textPrimary
                                        ),
                                        border = BorderStroke(2.dp, theme.inkBorderColor),
                                        modifier = Modifier.testTag("hd_mode_clean_crop")
                                    )
                                }

                                if (hdSourceSummary.isVideo) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = s.splitLongVideoToggle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = theme.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Switch(
                                            checked = hdSplitLongVideo,
                                            onCheckedChange = onSetHdSplitLongVideo,
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = theme.onPrimaryAccent,
                                                checkedTrackColor = theme.primaryAccent
                                            ),
                                            modifier = Modifier.testTag("hd_split_video_switch")
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                CartoonButton(
                                    onClick = onPrepareHdExport,
                                    enabled = !isPreparingHd,
                                    containerColor = theme.secondaryAccent,
                                    contentColor = theme.onPrimaryAccent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("prepare_hd_export_btn")
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(s.prepareHdExportBtn, style = MaterialTheme.typography.labelLarge)
                                }
                            }

                            if (isPreparingHd) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = s.preparingHdProgress,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                LinearProgressIndicator(
                                    progress = { hdPrepProgress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                                    color = theme.primaryAccent,
                                    trackColor = theme.surfaceElevatedColor
                                )
                            }

                            if (hdPrepError != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = hdPrepError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.dangerAccent
                                )
                            }
                        }
                    }

                    if (hdPreparedAssets.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpeechBadge(
                                    text = s.hdExportSuccess,
                                    color = theme.onPrimaryAccent,
                                    containerColor = theme.primaryAccent
                                )
                                if (hdPreparedAssets.size > 1) {
                                    CartoonButton(
                                        onClick = {
                                            shareMultipleToWhatsApp(
                                                context = context,
                                                assets = hdPreparedAssets,
                                                reminderToast = s.hdQualityReminderDesc
                                            )
                                        },
                                        containerColor = theme.primaryAccent,
                                        contentColor = theme.onPrimaryAccent,
                                        lipDepth = 3.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.testTag("share_all_hd_btn")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(s.shareAllPartsHd, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }

                        items(hdPreparedAssets, key = { it.uri.toString() }) { asset ->
                            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(theme.backgroundColor)
                                            .border(2.dp, theme.inkBorderColor, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = asset.uri,
                                            contentDescription = asset.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = asset.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = theme.textPrimary
                                        )
                                        Text(
                                            text = "${asset.folderDisplay} • ${(asset.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = theme.secondaryAccent
                                        )
                                    }
                                    CartoonButton(
                                        onClick = {
                                            shareSingleToWhatsApp(
                                                context = context,
                                                asset = asset,
                                                reminderToast = s.hdQualityReminderDesc
                                            )
                                        },
                                        containerColor = theme.primaryAccent,
                                        contentColor = theme.onPrimaryAccent,
                                        lipDepth = 3.dp,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier.testTag("share_hd_asset_btn")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = s.shareToWhatsAppHd, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.shareToWhatsAppHd, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewItem?.let { item ->
        Dialog(onDismissRequest = { previewItem = null }) {
            ComicCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.85f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(theme.backgroundColor)
                        .border(2.dp, theme.inkBorderColor, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                    if (item.isVideo) {
                        CartoonButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(item.uri, "video/mp4")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                try {
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                }
                            }
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.playChunk)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { previewItem = null }) {
                        Text(s.cancel, color = theme.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    CartoonButton(
                        onClick = {
                            scope.launch {
                                val ok = onSaveStatus(item)
                                Toast.makeText(
                                    context,
                                    if (ok) s.savedSuccess else s.saveFailed,
                                    Toast.LENGTH_SHORT
                                ).show()
                                previewItem = null
                            }
                        }
                    ) {
                        Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.saveToGallery)
                    }
                }
            }
        }
    }
}

private fun shareSingleToWhatsApp(
    context: Context,
    asset: HdPreparedAsset,
    reminderToast: String
) {
    Toast.makeText(context, reminderToast, Toast.LENGTH_LONG).show()
    val mimeType = if (asset.isVideo) "video/mp4" else "image/jpeg"
    val waIntent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, asset.uri)
        setPackage("com.whatsapp")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(waIntent)
    } catch (_: ActivityNotFoundException) {
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, asset.uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            null
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}

private fun shareMultipleToWhatsApp(
    context: Context,
    assets: List<HdPreparedAsset>,
    reminderToast: String
) {
    Toast.makeText(context, reminderToast, Toast.LENGTH_LONG).show()
    val uris = ArrayList(assets.map { it.uri })
    val waIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = if (assets.all { it.isVideo }) "video/mp4" else "*/*"
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
        setPackage("com.whatsapp")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(waIntent)
    } catch (_: ActivityNotFoundException) {
        val chooser = Intent.createChooser(
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            },
            null
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}

@Composable
private fun StatusMediaCard(
    item: StatusMediaItem,
    saveLabel: String,
    onPreview: () -> Unit,
    onSave: () -> Unit
) {
    val theme = LocalCartoonTheme.current
    ComicCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(theme.backgroundColor)
                .border(2.dp, theme.inkBorderColor, RoundedCornerShape(14.dp))
                .clickable(onClick = onPreview),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = item.uri,
                contentDescription = item.name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            if (item.isVideo) {
                Surface(
                    shape = CircleShape,
                    color = theme.primaryAccent,
                    border = BorderStroke(2.dp, theme.inkBorderColor),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "Video",
                            tint = theme.onPrimaryAccent,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        CartoonButton(
            onClick = onSave,
            modifier = Modifier.fillMaxWidth(),
            lipDepth = 3.dp,
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            containerColor = theme.primaryAccent,
            contentColor = theme.onPrimaryAccent
        ) {
            Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(saveLabel, style = MaterialTheme.typography.labelMedium)
        }
    }
}
