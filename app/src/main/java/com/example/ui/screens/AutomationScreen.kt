package com.example.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AutoReplyRuleEntity
import com.example.data.local.ScheduledReminderEntity
import com.example.ui.components.CartoonButton
import com.example.ui.components.ComicCard
import com.example.ui.components.ComicDialog
import com.example.ui.components.SpeechBadge
import com.example.ui.components.comicTextFieldColors
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalCartoonTheme
import com.example.util.PermissionAndIntentHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutomationScreen(
    autoReplyEnabled: Boolean,
    notificationAccessGranted: Boolean,
    rules: List<AutoReplyRuleEntity>,
    reminders: List<ScheduledReminderEntity>,
    onToggleMasterAutoReply: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onAddRule: (triggerType: String, keyword: String, replyText: String, cooldownMinutes: Int) -> Unit,
    onToggleRule: (AutoReplyRuleEntity) -> Unit,
    onDeleteRule: (Long) -> Unit,
    onAddReminder: (name: String, code: String, phone: String, msg: String, timeMillis: Long) -> Unit,
    onDeleteReminder: (Long) -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddRuleDialog by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }

    var hasPostNotifPerm by remember {
        mutableStateOf(PermissionAndIntentHelper.hasPostNotificationPermission(context))
    }
    val postNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPostNotifPerm = granted
    }

    val dateTimeFormatter = remember { SimpleDateFormat("MMM dd, yyyy • hh:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = s.automationTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = theme.textPrimary
                )
                Text(
                    text = s.automationSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
            SpeechBadge(text = "AUTO", containerColor = theme.tertiaryAccent, color = theme.inkBorderColor)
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
                text = { Text(s.tabAutoReply, maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_auto_reply")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(s.tabReminders, maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_reminders")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            // Play Store Safe Architecture Note
            item {
                ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = theme.secondaryAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = s.playSafetyNoteTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = theme.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = s.playSafetyNoteDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                }
            }

            if (selectedTab == 0) {
                // Master Auto-Reply Switch
                item {
                    ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.autoReplyMasterTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = s.autoReplyMasterDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Switch(
                                checked = autoReplyEnabled,
                                onCheckedChange = onToggleMasterAutoReply,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = theme.onPrimaryAccent,
                                    checkedTrackColor = theme.primaryAccent
                                ),
                                modifier = Modifier.testTag("master_autoreply_switch")
                            )
                        }

                        if (!notificationAccessGranted) {
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = onOpenNotificationSettings,
                                border = BorderStroke(2.dp, theme.tertiaryAccent),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(s.enableNotificationAccess, color = theme.textPrimary)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        CartoonButton(
                            onClick = { showAddRuleDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_autoreply_rule_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.addRule)
                        }
                    }
                }

                if (rules.isEmpty()) {
                    item {
                        ComicCard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(s.noRulesYet, style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                            }
                        }
                    }
                } else {
                    items(rules, key = { it.id }) { rule ->
                        ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val triggerLabel = when (rule.triggerType) {
                                            "ALL" -> s.allIncomingTrigger
                                            "EXACT" -> s.exactTrigger
                                            else -> s.keywordTrigger
                                        }
                                        SpeechBadge(
                                            text = triggerLabel,
                                            color = theme.onPrimaryAccent,
                                            containerColor = theme.secondaryAccent,
                                            dotVisible = false,
                                            showTail = false
                                        )
                                        if (rule.triggerType != "ALL" && rule.keyword.isNotBlank()) {
                                            Text(
                                                text = "\"${rule.keyword}\"",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = rule.replyText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = theme.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${s.cooldownLabel}: ${rule.cooldownMinutes}m",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.textSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Switch(
                                        checked = rule.isActive,
                                        onCheckedChange = { onToggleRule(rule) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = theme.onPrimaryAccent,
                                            checkedTrackColor = theme.primaryAccent
                                        )
                                    )
                                    IconButton(onClick = { onDeleteRule(rule.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = s.delete,
                                            tint = theme.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Reminders Queue Tab
                if (!hasPostNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    item {
                        ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                            Text(
                                text = s.notificationPermTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = theme.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = s.notificationPermDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.textSecondary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            CartoonButton(
                                onClick = { postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                containerColor = theme.tertiaryAccent,
                                contentColor = theme.inkBorderColor
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(s.allowNotifications)
                            }
                        }
                    }
                }

                item {
                    CartoonButton(
                        onClick = { showAddReminderDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_reminder_btn")
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.addReminder, style = MaterialTheme.typography.labelLarge)
                    }
                }

                if (reminders.isEmpty()) {
                    item {
                        ComicCard(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(s.noRemindersYet, style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                            }
                        }
                    }
                } else {
                    items(reminders, key = { it.id }) { reminder ->
                        ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = reminder.recipientName.ifBlank { "${reminder.countryCode} ${reminder.phoneNumber}" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = theme.textPrimary
                                        )
                                        SpeechBadge(
                                            text = if (reminder.isTriggered) s.sentLabel else s.pendingLabel,
                                            color = if (reminder.isTriggered) theme.onPrimaryAccent else theme.inkBorderColor,
                                            containerColor = if (reminder.isTriggered) theme.primaryAccent else theme.tertiaryAccent,
                                            showTail = false
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "${reminder.countryCode} ${reminder.phoneNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.secondaryAccent
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = reminder.messageText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = theme.textPrimary
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${s.dueLabel}: ${dateTimeFormatter.format(Date(reminder.scheduledAt))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = theme.textSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    IconButton(
                                        onClick = {
                                            PermissionAndIntentHelper.openWhatsAppDirectChat(
                                                context = context,
                                                countryCode = reminder.countryCode,
                                                phoneNumber = reminder.phoneNumber,
                                                message = reminder.messageText
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = s.openInWhatsApp,
                                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                        )
                                    }
                                    IconButton(onClick = { onDeleteReminder(reminder.id) }) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = s.delete,
                                            tint = theme.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddRuleDialog) {
        AddAutoReplyRuleDialog(
            onDismiss = { showAddRuleDialog = false },
            onSave = { triggerType, keyword, reply, cooldown ->
                onAddRule(triggerType, keyword, reply, cooldown)
                showAddRuleDialog = false
            }
        )
    }

    if (showAddReminderDialog) {
        AddReminderDialog(
            onDismiss = { showAddReminderDialog = false },
            onSave = { name, code, phone, msg, timeMillis ->
                onAddReminder(name, code, phone, msg, timeMillis)
                showAddReminderDialog = false
                Toast.makeText(context, s.scheduledReminderToastFallback(dateTimeFormatter.format(Date(timeMillis))), Toast.LENGTH_SHORT).show()
            }
        )
    }
}

private fun com.example.ui.i18n.AppStrings.scheduledReminderToastFallback(timeText: String): String {
    return "$dueLabel: $timeText"
}

@Composable
private fun AddAutoReplyRuleDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int) -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    var triggerType by remember { mutableStateOf("CONTAINS") }
    var keyword by remember { mutableStateOf("") }
    var replyText by remember { mutableStateOf("") }
    var cooldown by remember { mutableStateOf("5") }

    ComicDialog(
        onDismissRequest = onDismiss,
        title = s.addRule,
        badgeText = "BOT",
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "CONTAINS" to s.keywordTrigger,
                        "ALL" to s.allIncomingTrigger,
                        "EXACT" to s.exactTrigger
                    ).forEach { (type, label) ->
                        FilterChip(
                            selected = triggerType == type,
                            onClick = { triggerType = type },
                            label = { Text(label, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.primaryAccent,
                                selectedLabelColor = theme.onPrimaryAccent,
                                containerColor = theme.surfaceElevatedColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor)
                        )
                    }
                }

                if (triggerType != "ALL") {
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        label = { Text(s.triggerKeywordHint) },
                        singleLine = true,
                        colors = comicTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text(s.replyBodyHint) },
                    minLines = 2,
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = cooldown,
                    onValueChange = { cooldown = it.filter { ch -> ch.isDigit() } },
                    label = { Text(s.cooldownLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = theme.textSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            CartoonButton(
                onClick = {
                    if (replyText.isNotBlank() && (triggerType == "ALL" || keyword.isNotBlank())) {
                        onSave(triggerType, keyword, replyText, cooldown.toIntOrNull() ?: 5)
                    }
                }
            ) {
                Text(s.save)
            }
        }
    )
}

@Composable
private fun AddReminderDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Long) -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current

    var recipientName by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("+94") }
    var phone by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var scheduledMillis by remember { mutableLongStateOf(System.currentTimeMillis() + 15 * 60_000L) }

    val formattedTime = remember(scheduledMillis) {
        SimpleDateFormat("MMM dd, hh:mm a", Locale.getDefault()).format(Date(scheduledMillis))
    }

    ComicDialog(
        onDismissRequest = onDismiss,
        title = s.addReminder,
        badgeText = "ALARM",
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text(s.recipientNameHint) },
                    singleLine = true,
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = countryCode,
                        onValueChange = { countryCode = it },
                        label = { Text(s.countryCodeLabel) },
                        singleLine = true,
                        colors = comicTextFieldColors(),
                        modifier = Modifier.weight(0.35f)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { ch -> ch.isDigit() } },
                        label = { Text(s.phoneNumberLabel) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        colors = comicTextFieldColors(),
                        modifier = Modifier.weight(0.65f)
                    )
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = { Text(s.messageOptionalLabel) },
                    minLines = 2,
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                        DatePickerDialog(
                            context,
                            { _, y, m, d ->
                                cal.set(Calendar.YEAR, y)
                                cal.set(Calendar.MONTH, m)
                                cal.set(Calendar.DAY_OF_MONTH, d)
                                TimePickerDialog(
                                    context,
                                    { _, h, min ->
                                        cal.set(Calendar.HOUR_OF_DAY, h)
                                        cal.set(Calendar.MINUTE, min)
                                        cal.set(Calendar.SECOND, 0)
                                        scheduledMillis = cal.timeInMillis
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    false
                                ).show()
                            },
                            cal.get(Calendar.YEAR),
                            cal.get(Calendar.MONTH),
                            cal.get(Calendar.DAY_OF_MONTH)
                        ).show()
                    },
                    border = BorderStroke(2.dp, theme.inkBorderColor),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = theme.textPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("${s.pickDateTime}: $formattedTime", color = theme.textPrimary)
                }
            }
        },
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel, color = theme.textSecondary)
            }
            Spacer(modifier = Modifier.width(8.dp))
            CartoonButton(
                onClick = {
                    val digits = (countryCode + phone).filter { it.isDigit() }
                    if (digits.length >= 6 && message.isNotBlank()) {
                        onSave(recipientName, countryCode, phone, message, scheduledMillis)
                    } else {
                        Toast.makeText(context, s.invalidPhoneMsg, Toast.LENGTH_SHORT).show()
                    }
                }
            ) {
                Text(s.scheduleReminderBtn)
            }
        }
    )
}
