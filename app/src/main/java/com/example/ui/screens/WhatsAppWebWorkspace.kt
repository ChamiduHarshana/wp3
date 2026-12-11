package com.example.ui.screens

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.CartoonButton
import com.example.ui.components.CartoonPillButton
import com.example.ui.components.ComicCard
import com.example.ui.components.SpeechBadge
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalCartoonTheme
import com.example.util.BridgeErrorInfo
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val DESKTOP_CHROME_UA =
    "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun WhatsAppWebWorkspaceTab(
    privacyShieldActive: Boolean,
    hasPinConfigured: Boolean,
    bridgeLastError: BridgeErrorInfo?,
    floatingVideoUri: Uri?,
    onDismissBridgeError: () -> Unit,
    onRetryBridgeHealth: () -> Unit,
    onTogglePrivacyShield: () -> Unit,
    onLockAppNow: () -> Unit,
    onOpenQuickPair: () -> Unit,
    onOpenBotStudio: () -> Unit,
    onOpenVaultTab: () -> Unit,
    onOpenFloatingVideo: () -> Unit,
    onCloseFloatingVideo: () -> Unit,
    onOpenToolsDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val density = LocalDensity.current

    var desktopMode by remember { mutableStateOf(true) }
    var webViewReady by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var loadProgress by remember { mutableIntStateOf(15) }
    var webError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    var pipOffsetX by remember { mutableFloatStateOf(20f) }
    var pipOffsetY by remember { mutableFloatStateOf(32f) }
    var pipPaused by remember { mutableStateOf(false) }
    var pipErrorText by remember { mutableStateOf<String?>(null) }

    // Render UI shell first, then mount Chromium WebView to eliminate cold-start frame stalls
    LaunchedEffect(Unit) {
        delay(90L)
        webViewReady = true
    }

    // Prevent indefinite spinner if web.whatsapp.com stalls on a slow connection
    LaunchedEffect(isLoading, webViewReady) {
        if (webViewReady && isLoading) {
            delay(15_000L)
            if (isLoading) {
                isLoading = false
                if (webError == null) {
                    webError = "WhatsApp Web is taking longer than expected. Tap Refresh to retry."
                }
            }
        }
    }

    BackHandler(enabled = webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.apply {
                    stopLoading()
                    destroy()
                }
            }
            webViewRef = null
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Non-Blocking Smart Error Strip (never blocks WebView usage)
        bridgeLastError?.let { smartErr ->
            Surface(
                modifier = Modifier.fillMaxWidth().testTag("smart_error_strip"),
                shape = RoundedCornerShape(16.dp),
                color = theme.dangerContainer,
                border = BorderStroke(2.dp, theme.inkBorderColor)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SpeechBadge(
                        text = smartErr.category,
                        color = theme.onPrimaryAccent,
                        containerColor = theme.dangerAccent,
                        dotVisible = false,
                        showTail = false
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = smartErr.userMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        val meta = buildList {
                            add(smartErr.code)
                            if (smartErr.count > 1) add("x${smartErr.count}")
                            smartErr.retryAfterMs?.let { add("wait ${((it + 999L) / 1000L)}s") }
                        }.joinToString(" • ")
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                    }
                    if (smartErr.retryable) {
                        TextButton(onClick = onRetryBridgeHealth, modifier = Modifier.testTag("smart_error_retry_btn")) {
                            Text(s.retryAction, color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor)
                        }
                    }
                    IconButton(onClick = onDismissBridgeError, modifier = Modifier.size(32.dp).testTag("smart_error_dismiss_btn")) {
                        Icon(Icons.Filled.Close, contentDescription = s.dismissAction, tint = theme.textPrimary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Compact Browser Controls Bar (Back / Forward / Reload / Desktop Mode + real progress)
        ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Web Back", tint = theme.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }, modifier = Modifier.size(38.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Web Forward", tint = theme.textPrimary, modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = {
                            webError = null
                            isLoading = true
                            loadProgress = 15
                            webViewRef?.reload()
                        },
                        modifier = Modifier.size(38.dp).testTag("wa_web_reload_btn")
                    ) {
                        Icon(Icons.Filled.Refresh, contentDescription = s.waWebReloadBtn, tint = theme.secondaryAccent, modifier = Modifier.size(18.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Filled.Language,
                        contentDescription = null,
                        tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(s.waWebDesktopToggle, style = MaterialTheme.typography.labelMedium, color = theme.textPrimary)
                    Switch(
                        checked = desktopMode,
                        onCheckedChange = { enabled ->
                            desktopMode = enabled
                            webError = null
                            isLoading = true
                            loadProgress = 15
                            webViewRef?.let { wv ->
                                wv.settings.userAgentString = if (enabled) DESKTOP_CHROME_UA else null
                                wv.loadUrl("https://web.whatsapp.com/")
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = theme.onPrimaryAccent, checkedTrackColor = theme.primaryAccent),
                        modifier = Modifier.testTag("wa_web_desktop_switch")
                    )
                }
            }
            if (isLoading) {
                LinearProgressIndicator(
                    progress = { (loadProgress.coerceIn(5, 100)) / 100f },
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)),
                    color = theme.primaryAccent,
                    trackColor = theme.surfaceElevatedColor
                )
            }
        }

        // WebView Workspace + Container-Bounded Draggable PiP Player + Privacy Shield + Compact Action Bar
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().weight(1f)) {
            val pipWidthDp = 168.dp
            val pipHeightDp = 220.dp
            val bottomBarReserveDp = 74.dp

            val maxOffsetXPx = with(density) { (maxWidth - pipWidthDp - 8.dp).coerceAtLeast(0.dp).toPx() }
            val maxOffsetYPx = with(density) { (maxHeight - pipHeightDp - bottomBarReserveDp).coerceAtLeast(0.dp).toPx() }

            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(theme.outlineThicknessDp.dp, theme.inkBorderColor),
                color = theme.backgroundColor
            ) {
                if (!webViewReady) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = theme.primaryAccent)
                            Text(
                                text = "Starting WhatsApp Web workspace...",
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                        }
                    }
                } else {
                    AndroidView(
                        factory = { ctx ->
                            try {
                                WebView(ctx).apply {
                                    runCatching {
                                        CookieManager.getInstance().setAcceptCookie(true)
                                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                                    }
                                    settings.apply {
                                        javaScriptEnabled = true
                                        domStorageEnabled = true
                                        @Suppress("DEPRECATION")
                                        databaseEnabled = true
                                        useWideViewPort = true
                                        loadWithOverviewMode = true
                                        setSupportZoom(true)
                                        builtInZoomControls = true
                                        displayZoomControls = false
                                        cacheMode = WebSettings.LOAD_DEFAULT
                                        userAgentString = if (desktopMode) DESKTOP_CHROME_UA else userAgentString
                                    }
                                    webChromeClient = object : WebChromeClient() {
                                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                            loadProgress = newProgress
                                            if (newProgress >= 100) {
                                                isLoading = false
                                            }
                                        }
                                    }
                                    webViewClient = object : WebViewClient() {
                                        override fun onPageFinished(view: WebView?, url: String?) {
                                            isLoading = false
                                            loadProgress = 100
                                        }

                                        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
                                            if (request?.isForMainFrame == true) {
                                                isLoading = false
                                                webError = error?.description?.toString() ?: "Unable to load WhatsApp Web"
                                            }
                                        }
                                    }
                                    loadUrl("https://web.whatsapp.com/")
                                    webViewRef = this
                                }
                            } catch (t: Throwable) {
                                isLoading = false
                                webError = t.localizedMessage ?: "System WebView unavailable on this device"
                                android.view.View(ctx)
                            }
                        },
                        modifier = Modifier.fillMaxSize().testTag("wa_web_webview")
                    )
                }
            }

            // Draggable In-Call Floating Video Preview Window (clamped inside container bounds)
            floatingVideoUri?.let { uri ->
                var videoViewRef by remember(uri) { mutableStateOf<VideoView?>(null) }

                LaunchedEffect(uri) {
                    pipErrorText = null
                    pipPaused = false
                }

                DisposableEffect(uri) {
                    onDispose {
                        runCatching { videoViewRef?.stopPlayback() }
                        videoViewRef = null
                    }
                }

                val clampedX = pipOffsetX.coerceIn(8f, maxOffsetXPx.coerceAtLeast(8f))
                val clampedY = pipOffsetY.coerceIn(8f, maxOffsetYPx.coerceAtLeast(8f))

                Surface(
                    modifier = Modifier
                        .offset { IntOffset(clampedX.roundToInt(), clampedY.roundToInt()) }
                        .size(width = pipWidthDp, height = pipHeightDp)
                        .pointerInput(maxOffsetXPx, maxOffsetYPx) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                pipOffsetX = (pipOffsetX + dragAmount.x).coerceIn(8f, maxOffsetXPx.coerceAtLeast(8f))
                                pipOffsetY = (pipOffsetY + dragAmount.y).coerceIn(8f, maxOffsetYPx.coerceAtLeast(8f))
                            }
                        }
                        .testTag("floating_video_overlay"),
                    shape = RoundedCornerShape(16.dp),
                    color = theme.surfaceColor,
                    border = BorderStroke(3.dp, theme.inkBorderColor),
                    tonalElevation = 10.dp
                ) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = {
                                    videoViewRef?.let { vv ->
                                        if (vv.isPlaying) {
                                            vv.pause()
                                            pipPaused = true
                                        } else {
                                            vv.start()
                                            pipPaused = false
                                        }
                                    }
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(
                                    imageVector = if (pipPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = "Play/Pause",
                                    tint = theme.textPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text("PiP Preview", style = MaterialTheme.typography.labelSmall, color = theme.textPrimary)
                            IconButton(onClick = onCloseFloatingVideo, modifier = Modifier.size(30.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Close video", tint = theme.dangerAccent, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (pipErrorText != null) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = pipErrorText ?: "Unable to play clip",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = theme.dangerAccent,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            pipPaused = false
                                            start()
                                        }
                                        setOnErrorListener { _, what, _ ->
                                            pipErrorText = "Video format not supported ($what)"
                                            true
                                        }
                                        setVideoURI(uri)
                                        videoViewRef = this
                                    }
                                },
                                update = { vv ->
                                    if (vv.tag != uri.toString()) {
                                        vv.tag = uri.toString()
                                        vv.setVideoURI(uri)
                                    }
                                },
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                            )
                        }
                    }
                }
            }

            // WebView Error Banner
            webError?.let { err ->
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = theme.surfaceColor,
                    border = BorderStroke(2.dp, theme.inkBorderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(err, style = MaterialTheme.typography.bodySmall, color = theme.dangerAccent, modifier = Modifier.weight(1f))
                        TextButton(onClick = { webError = null; isLoading = true; loadProgress = 15; webViewRef?.reload() }) {
                            Text(s.refresh, color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor)
                        }
                    }
                }
            }

            // Tool 18: WebView Privacy Shield Overlay
            if (privacyShieldActive) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(20.dp))
                        .background(theme.backgroundColor.copy(alpha = 0.94f)),
                    contentAlignment = Alignment.Center
                ) {
                    ComicCard(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        elevated = true
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                            Icon(
                                Icons.Filled.Shield,
                                contentDescription = null,
                                tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(s.privacyShieldActiveTitle, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(s.privacyShieldActiveDesc, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary, textAlign = TextAlign.Center)
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                CartoonButton(
                                    onClick = onTogglePrivacyShield,
                                    modifier = Modifier.testTag("reveal_privacy_shield_btn")
                                ) {
                                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(s.unlockRevealBtn)
                                }
                                if (hasPinConfigured) {
                                    OutlinedButton(
                                        onClick = onLockAppNow,
                                        border = BorderStroke(2.dp, theme.inkBorderColor),
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = theme.textPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(s.lockNow, color = theme.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Compact 3D Comic Floating Action Bar
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                shape = RoundedCornerShape(24.dp),
                color = theme.surfaceColor,
                border = BorderStroke(2.5.dp, theme.inkBorderColor),
                tonalElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FloatingBarAction(Icons.Filled.Key, s.tabPairingShort, onOpenQuickPair, "fab_quick_pair")
                    FloatingBarAction(Icons.Filled.SmartToy, s.drawerTabBotStudio, onOpenBotStudio, "fab_bot_studio")
                    FloatingBarAction(Icons.Filled.VisibilityOff, s.tabVaultShort, onOpenVaultTab, "fab_vault")
                    FloatingBarAction(Icons.Filled.PictureInPictureAlt, "PiP", onOpenFloatingVideo, "fab_floating_video")
                    FloatingBarAction(Icons.Filled.Shield, s.privacyShieldBtn, onTogglePrivacyShield, "fab_privacy_shield", active = privacyShieldActive)
                    FloatingBarAction(Icons.Filled.Apps, s.toolsDrawerBtn, onOpenToolsDrawer, "fab_tools_drawer", highlighted = true)
                }
            }
        }
    }
}

@Composable
private fun FloatingBarAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
    active: Boolean = false,
    highlighted: Boolean = false
) {
    val theme = LocalCartoonTheme.current
    val bg = when {
        highlighted -> theme.primaryAccent
        active -> theme.tertiaryAccent
        else -> theme.surfaceElevatedColor
    }
    val fg = when {
        highlighted -> theme.onPrimaryAccent
        active -> theme.inkBorderColor
        else -> theme.textPrimary
    }
    CartoonPillButton(
        onClick = onClick,
        containerColor = bg,
        contentColor = fg,
        lipDepth = 2.5.dp,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
    }
}
