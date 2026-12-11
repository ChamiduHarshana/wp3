package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ScheduleSend
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.CartoonButton
import com.example.ui.components.CartoonPillButton
import com.example.ui.components.ComicCard
import com.example.ui.components.SpeechBadge
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalCartoonTheme
import com.example.util.BridgeHealthStatus

@Composable
fun DashboardScreen(
    language: AppLanguage,
    notificationAccessGranted: Boolean,
    hasPinConfigured: Boolean,
    focusModeEnabled: Boolean,
    bridgeHealth: BridgeHealthStatus,
    messageCount: Int,
    unreadCount: Int,
    deletedCount: Int,
    activeRuleCount: Int,
    pendingReminderCount: Int,
    onToggleLanguage: () -> Unit,
    onToggleFocusMode: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onNavigateToLogs: () -> Unit,
    onNavigateToStatus: () -> Unit,
    onNavigateToHdPrep: () -> Unit,
    onNavigateToSoundSticker: () -> Unit,
    onNavigateToViewOnce: () -> Unit,
    onNavigateToThemeStudio: () -> Unit,
    onNavigateToDirectChat: () -> Unit,
    onNavigateToAutomation: () -> Unit,
    onNavigateToTools: () -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Comic Header Bar with Theme Studio Palette Launcher
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = theme.textPrimary
                        )
                        SpeechBadge(
                            text = "PRO",
                            containerColor = theme.tertiaryAccent,
                            color = theme.inkBorderColor
                        )
                    }
                    Text(
                        text = s.appTagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CartoonPillButton(
                        onClick = onNavigateToThemeStudio,
                        containerColor = theme.tertiaryAccent,
                        contentColor = theme.inkBorderColor,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                        modifier = Modifier.testTag("dashboard_theme_studio_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = s.themeStudioTitle,
                            tint = theme.inkBorderColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = s.tabThemeStudio,
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.inkBorderColor
                        )
                    }

                    CartoonPillButton(
                        onClick = onToggleLanguage,
                        containerColor = theme.surfaceElevatedColor,
                        contentColor = theme.textPrimary,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp),
                        modifier = Modifier.testTag("language_toggle_chip")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = s.languageLabel,
                            tint = theme.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (language == AppLanguage.ENGLISH) "EN|සිං" else "සිං|EN",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textPrimary
                        )
                    }

                    if (hasPinConfigured) {
                        IconButton(
                            onClick = onLockNow,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("dashboard_lock_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = s.lockNow,
                                tint = theme.textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Hero Comic Panel Banner Card
        item {
            ComicCard(
                modifier = Modifier.fillMaxWidth(),
                elevated = true,
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_forest_rain_hero_1797001600897),
                        contentDescription = s.appTagline,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.25f),
                                        Color.Black.copy(alpha = 0.82f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(186.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SpeechBadge(
                                    text = if (notificationAccessGranted) "LIVE" else s.setupNeeded,
                                    color = theme.onPrimaryAccent,
                                    containerColor = if (notificationAccessGranted) theme.primaryAccent else theme.tertiaryAccent
                                )
                                CartoonPillButton(
                                    onClick = { onToggleFocusMode(!focusModeEnabled) },
                                    containerColor = if (focusModeEnabled) theme.secondaryAccent else Color.Black.copy(alpha = 0.72f),
                                    contentColor = if (focusModeEnabled) theme.onPrimaryAccent else Color.White,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                    modifier = Modifier.testTag("focus_mode_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DoNotDisturbOn,
                                        contentDescription = s.focusModeLabel,
                                        tint = if (focusModeEnabled) theme.onPrimaryAccent else Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (focusModeEnabled) s.focusModeActiveLabel else s.focusModeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (focusModeEnabled) theme.onPrimaryAccent else Color.White
                                    )
                                }
                            }

                            if (!notificationAccessGranted) {
                                CartoonButton(
                                    onClick = onOpenNotificationSettings,
                                    lipDepth = 3.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("hero_grant_access_btn")
                                ) {
                                    Text(s.grantAccess, style = MaterialTheme.typography.labelMedium)
                                }
                            } else {
                                Box(modifier = Modifier.clickable(onClick = onNavigateToViewOnce)) {
                                    val (bridgeText, bridgeBg, bridgeFg) = when {
                                        bridgeHealth.isOnline && bridgeHealth.waConnected ->
                                            Triple("WA: OPEN", theme.primaryAccent, theme.onPrimaryAccent)
                                        bridgeHealth.isOnline && bridgeHealth.status == "logged_out" ->
                                            Triple("LOGGED OUT", theme.dangerAccent, Color.White)
                                        bridgeHealth.isOnline ->
                                            Triple("PAIR: ${bridgeHealth.status.uppercase()}", theme.tertiaryAccent, theme.inkBorderColor)
                                        else ->
                                            Triple("WEB MODE", theme.surfaceColor, theme.textPrimary)
                                    }
                                    SpeechBadge(
                                        text = bridgeText,
                                        color = bridgeFg,
                                        containerColor = bridgeBg,
                                        showTail = false
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = s.antiDeleteTitle,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (focusModeEnabled) s.focusModeDesc else s.companionDisclaimer,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFE5F6EC),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2x2 Comic Metric Tiles
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricComicTile(
                        title = s.messagesCaptured,
                        value = messageCount.toString(),
                        accentColor = theme.primaryAccent,
                        onAccentColor = theme.onPrimaryAccent,
                        icon = Icons.Filled.NotificationsActive,
                        onClick = onNavigateToLogs,
                        modifier = Modifier.weight(1f).testTag("metric_captured")
                    )
                    MetricComicTile(
                        title = s.deletedCaught,
                        value = deletedCount.toString(),
                        accentColor = theme.dangerAccent,
                        onAccentColor = Color.White,
                        icon = Icons.Filled.DeleteSweep,
                        onClick = onNavigateToLogs,
                        modifier = Modifier.weight(1f).testTag("metric_deleted")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricComicTile(
                        title = s.activeRules,
                        value = activeRuleCount.toString(),
                        accentColor = theme.secondaryAccent,
                        onAccentColor = theme.onPrimaryAccent,
                        icon = Icons.AutoMirrored.Filled.ScheduleSend,
                        onClick = onNavigateToAutomation,
                        modifier = Modifier.weight(1f).testTag("metric_rules")
                    )
                    MetricComicTile(
                        title = s.queuedReminders,
                        value = pendingReminderCount.toString(),
                        accentColor = theme.tertiaryAccent,
                        onAccentColor = theme.inkBorderColor,
                        icon = Icons.AutoMirrored.Filled.ScheduleSend,
                        onClick = onNavigateToAutomation,
                        modifier = Modifier.weight(1f).testTag("metric_reminders")
                    )
                }
            }
        }

        // Toolkit Modules Header
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 2.dp)
            ) {
                Text(
                    text = s.quickActions,
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary
                )
                SpeechBadge(
                    text = "LIVE",
                    containerColor = theme.primaryAccent,
                    color = theme.onPrimaryAccent,
                    showTail = false
                )
            }
        }

        // Comic Module Cards
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleComicCard(
                    title = s.antiDeleteTitle,
                    subtitle = s.antiDeleteSubtitle,
                    icon = Icons.Filled.DeleteSweep,
                    accent = theme.primaryAccent,
                    onAccent = theme.onPrimaryAccent,
                    badge = when {
                        unreadCount > 0 -> "$unreadCount NEW"
                        notificationAccessGranted -> "LIVE"
                        else -> s.setupNeeded
                    },
                    onClick = onNavigateToLogs,
                    testTag = "module_anti_delete"
                )
                ModuleComicCard(
                    title = s.statusSaverTitle,
                    subtitle = s.statusSaverSubtitle,
                    icon = Icons.Filled.DownloadForOffline,
                    accent = theme.secondaryAccent,
                    onAccent = theme.onPrimaryAccent,
                    badge = "SAF",
                    onClick = onNavigateToStatus,
                    testTag = "module_status_saver"
                )
                ModuleComicCard(
                    title = s.hdPreparerTitle,
                    subtitle = s.hdPreparerSubtitle,
                    icon = Icons.Filled.HighQuality,
                    accent = theme.tertiaryAccent,
                    onAccent = theme.inkBorderColor,
                    badge = "HD",
                    onClick = onNavigateToHdPrep,
                    testTag = "module_hd_preparer"
                )
                ModuleComicCard(
                    title = s.stickerMakerTitle,
                    subtitle = s.stickerMakerSubtitle,
                    icon = Icons.Filled.MovieCreation,
                    accent = theme.secondaryAccent,
                    onAccent = theme.onPrimaryAccent,
                    badge = "PRO",
                    onClick = onNavigateToSoundSticker,
                    testTag = "module_sound_sticker"
                )
                ModuleComicCard(
                    title = s.webModeTitle,
                    subtitle = s.viewOnceSubtitle,
                    icon = Icons.Filled.VisibilityOff,
                    accent = theme.primaryAccent,
                    onAccent = theme.onPrimaryAccent,
                    badge = "VAULT",
                    onClick = onNavigateToViewOnce,
                    testTag = "module_view_once"
                )
                ModuleComicCard(
                    title = s.themeStudioTitle,
                    subtitle = s.themeStudioSubtitle,
                    icon = Icons.Filled.Palette,
                    accent = theme.tertiaryAccent,
                    onAccent = theme.inkBorderColor,
                    badge = "THEME",
                    onClick = onNavigateToThemeStudio,
                    testTag = "module_theme_studio"
                )
                ModuleComicCard(
                    title = s.directChatTitle,
                    subtitle = s.directChatSubtitle,
                    icon = Icons.AutoMirrored.Filled.Send,
                    accent = theme.primaryAccent,
                    onAccent = theme.onPrimaryAccent,
                    onClick = onNavigateToDirectChat,
                    testTag = "module_direct_chat"
                )
                ModuleComicCard(
                    title = s.automationTitle,
                    subtitle = s.automationSubtitle,
                    icon = Icons.AutoMirrored.Filled.ScheduleSend,
                    accent = theme.tertiaryAccent,
                    onAccent = theme.inkBorderColor,
                    onClick = onNavigateToAutomation,
                    testTag = "module_automation"
                )
                ModuleComicCard(
                    title = s.textToolsTitle,
                    subtitle = s.textToolsSubtitle,
                    icon = Icons.Filled.AutoAwesome,
                    accent = theme.secondaryAccent,
                    onAccent = theme.onPrimaryAccent,
                    badge = if (hasPinConfigured) "PIN" else null,
                    onClick = onNavigateToTools,
                    testTag = "module_tools"
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun MetricComicTile(
    title: String,
    value: String,
    accentColor: Color,
    onAccentColor: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalCartoonTheme.current
    ComicCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = theme.textPrimary
            )
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accentColor)
                    .border(2.dp, theme.inkBorderColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = onAccentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = theme.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ModuleComicCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    onAccent: Color,
    badge: String? = null,
    onClick: () -> Unit,
    testTag: String
) {
    val theme = LocalCartoonTheme.current
    ComicCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag),
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent)
                    .border(2.5.dp, theme.inkBorderColor, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = onAccent,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (badge != null) {
                        SpeechBadge(
                            text = badge,
                            color = onAccent,
                            containerColor = accent,
                            dotVisible = false,
                            showTail = false
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = theme.textPrimary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
