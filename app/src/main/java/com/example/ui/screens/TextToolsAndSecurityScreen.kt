package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.prefs.ToolkitSettings
import com.example.ui.components.CartoonButton
import com.example.ui.components.ComicCard
import com.example.ui.components.ComicDialog
import com.example.ui.components.SpeechBadge
import com.example.ui.components.comicTextFieldColors
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.ComicPatternType
import com.example.ui.theme.ComicPresetId
import com.example.ui.theme.LocalCartoonTheme
import com.example.util.PermissionAndIntentHelper
import com.example.util.TextToolsEngine
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TextToolsAndSecurityScreen(
    settings: ToolkitSettings,
    biometricAvailable: Boolean,
    onSetLanguage: (AppLanguage) -> Unit,
    onSavePin: (String) -> Unit,
    onTogglePinLock: (Boolean) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onLockNow: () -> Unit,
    onSelectComicPreset: (ComicPresetId) -> Unit,
    onUpdateCustomTheme: (Long, Long, Float, ComicPatternType) -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var stylishInput by remember { mutableStateOf("WA Toolkit") }
    var repeatInput by remember { mutableStateOf("Hello!") }
    var repeatCountSlider by remember { mutableFloatStateOf(10f) }
    var repeatNewLine by remember { mutableStateOf(true) }
    var blankLengthSlider by remember { mutableFloatStateOf(12f) }

    var showPinSetupDialog by remember { mutableStateOf(false) }

    val stylishVariants = remember(stylishInput) {
        TextToolsEngine.generateStylishVariants(stylishInput)
    }

    val repeatedOutput = remember(repeatInput, repeatCountSlider, repeatNewLine) {
        TextToolsEngine.repeatText(repeatInput, repeatCountSlider.roundToInt(), repeatNewLine)
    }

    val blankOutput = remember(blankLengthSlider) {
        TextToolsEngine.generateBlankMessage(blankLengthSlider.roundToInt())
    }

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
                    text = s.textToolsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = theme.textPrimary
                )
                Text(
                    text = s.textToolsSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = theme.textSecondary
                )
            }
            SpeechBadge(text = "TOOLS", containerColor = theme.tertiaryAccent, color = theme.inkBorderColor)
        }

        Spacer(modifier = Modifier.height(12.dp))

        val tabShape = RoundedCornerShape(16.dp)
        val tabIndicatorColor = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
        SecondaryScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = theme.surfaceColor,
            contentColor = tabIndicatorColor,
            edgePadding = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(tabShape)
                .border(BorderStroke(2.5.dp, theme.inkBorderColor), tabShape)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(s.tabStylishText, maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_stylish_text")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(s.tabRepeater, maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_repeater")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(s.tabBlankText, maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_blank_text")
            )
            Tab(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                text = { Text("Vault", maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_security_vault")
            )
            Tab(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                text = { Text(s.tabThemeStudio, maxLines = 1) },
                selectedContentColor = tabIndicatorColor,
                unselectedContentColor = theme.textSecondary,
                modifier = Modifier.testTag("tab_theme_studio")
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 4) {
            ThemeStudioScreen(
                settings = settings,
                onSelectPreset = onSelectComicPreset,
                onUpdateCustomTheme = onUpdateCustomTheme
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        item {
                            OutlinedTextField(
                                value = stylishInput,
                                onValueChange = { stylishInput = it },
                                label = { Text(s.enterTextHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                colors = comicTextFieldColors(),
                                modifier = Modifier.fillMaxWidth().testTag("stylish_text_input")
                            )
                        }
                        items(stylishVariants) { variant ->
                            ComicCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = variant.styleName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = theme.secondaryAccent
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = variant.transformed,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = theme.textPrimary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            PermissionAndIntentHelper.copyToClipboard(
                                                context,
                                                variant.styleName,
                                                variant.transformed
                                            )
                                            Toast.makeText(context, s.copiedToast, Toast.LENGTH_SHORT).show()
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.ContentCopy,
                                            contentDescription = s.copyBtn,
                                            tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            PermissionAndIntentHelper.shareText(
                                                context,
                                                variant.transformed,
                                                preferWhatsApp = true
                                            )
                                        }
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = s.shareWhatsAppBtn,
                                            tint = theme.secondaryAccent
                                        )
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        item {
                            ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                                OutlinedTextField(
                                    value = repeatInput,
                                    onValueChange = { repeatInput = it },
                                    label = { Text(s.enterTextHint) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = comicTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth().testTag("repeater_input")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "${s.repeatCountLabel}: ${repeatCountSlider.roundToInt()}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = theme.textPrimary
                                )
                                Slider(
                                    value = repeatCountSlider,
                                    onValueChange = { repeatCountSlider = it },
                                    valueRange = 1f..200f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = theme.primaryAccent,
                                        activeTrackColor = theme.primaryAccent
                                    )
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(s.newLineSeparator, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                    Switch(
                                        checked = repeatNewLine,
                                        onCheckedChange = { repeatNewLine = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = theme.onPrimaryAccent,
                                            checkedTrackColor = theme.primaryAccent
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CartoonButton(
                                        onClick = {
                                            PermissionAndIntentHelper.copyToClipboard(context, "Repeated", repeatedOutput)
                                            Toast.makeText(context, s.copiedToast, Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f).testTag("repeater_copy_btn")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.copyBtn)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            PermissionAndIntentHelper.shareText(context, repeatedOutput, preferWhatsApp = true)
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(2.dp, theme.inkBorderColor)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = null,
                                            tint = theme.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.shareWhatsAppBtn, color = theme.textPrimary)
                                    }
                                }
                            }
                        }
                        item {
                            ComicCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = repeatedOutput.take(600),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }

                    2 -> {
                        item {
                            ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                                Text(
                                    text = s.generateInvisibleDesc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "${s.charCountLabel}: ${blankLengthSlider.roundToInt()}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = theme.textPrimary
                                )
                                Slider(
                                    value = blankLengthSlider,
                                    onValueChange = { blankLengthSlider = it },
                                    valueRange = 1f..100f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = theme.primaryAccent,
                                        activeTrackColor = theme.primaryAccent
                                    )
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CartoonButton(
                                        onClick = {
                                            PermissionAndIntentHelper.copyToClipboard(context, "Blank", blankOutput)
                                            Toast.makeText(context, s.copiedToast, Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f).testTag("blank_copy_btn")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.copyBtn)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            PermissionAndIntentHelper.shareText(context, blankOutput, preferWhatsApp = true)
                                        },
                                        modifier = Modifier.weight(1f).height(48.dp),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(2.dp, theme.inkBorderColor)
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Send,
                                            contentDescription = null,
                                            tint = theme.textPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.shareWhatsAppBtn, color = theme.textPrimary)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Vault & App Lock + Language
                        item {
                            ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                    )
                                    Column {
                                        Text(s.securityLockTitle, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                        Text(s.securityLockSubtitle, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(s.enablePinLock, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = settings.pinLockEnabled && settings.hasPinConfigured,
                                        onCheckedChange = { enabled ->
                                            if (enabled && !settings.hasPinConfigured) {
                                                showPinSetupDialog = true
                                            } else {
                                                onTogglePinLock(enabled)
                                            }
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = theme.onPrimaryAccent,
                                            checkedTrackColor = theme.primaryAccent
                                        ),
                                        modifier = Modifier.testTag("pin_lock_switch")
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.Fingerprint, contentDescription = null, tint = theme.secondaryAccent, modifier = Modifier.size(18.dp))
                                            Text(s.enableBiometric, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                                        }
                                        if (!biometricAvailable) {
                                            Text(s.biometricUnavailable, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                                        }
                                    }
                                    Switch(
                                        checked = settings.biometricEnabled,
                                        enabled = biometricAvailable && settings.hasPinConfigured,
                                        onCheckedChange = onToggleBiometric,
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = theme.onPrimaryAccent,
                                            checkedTrackColor = theme.primaryAccent
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CartoonButton(
                                        onClick = { showPinSetupDialog = true },
                                        modifier = Modifier.weight(1f).testTag("set_pin_btn")
                                    ) {
                                        Icon(Icons.Filled.Pin, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.setChangePin, maxLines = 1)
                                    }
                                    if (settings.hasPinConfigured) {
                                        OutlinedButton(
                                            onClick = onLockNow,
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(16.dp),
                                            border = BorderStroke(2.dp, theme.inkBorderColor)
                                        ) {
                                            Text(s.lockNow, color = theme.textPrimary)
                                        }
                                    }
                                }
                            }
                        }

                        // Language Switcher Card
                        item {
                            ComicCard(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Translate,
                                        contentDescription = null,
                                        tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                    )
                                    Text(s.languageLabel, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    CartoonButton(
                                        onClick = { onSetLanguage(AppLanguage.ENGLISH) },
                                        containerColor = if (settings.language == AppLanguage.ENGLISH) theme.primaryAccent else theme.surfaceElevatedColor,
                                        contentColor = if (settings.language == AppLanguage.ENGLISH) theme.onPrimaryAccent else theme.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("English")
                                    }
                                    CartoonButton(
                                        onClick = { onSetLanguage(AppLanguage.SINHALA) },
                                        containerColor = if (settings.language == AppLanguage.SINHALA) theme.primaryAccent else theme.surfaceElevatedColor,
                                        contentColor = if (settings.language == AppLanguage.SINHALA) theme.onPrimaryAccent else theme.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("සිංහල")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPinSetupDialog) {
        SetupPinDialog(
            onDismiss = { showPinSetupDialog = false },
            onPinCreated = { newPin ->
                onSavePin(newPin)
                showPinSetupDialog = false
                Toast.makeText(context, s.pinSavedSuccess, Toast.LENGTH_SHORT).show()
            }
        )
    }
}

@Composable
private fun SetupPinDialog(
    onDismiss: () -> Unit,
    onPinCreated: (String) -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    var pin1 by remember { mutableStateOf("") }
    var pin2 by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    ComicDialog(
        onDismissRequest = onDismiss,
        title = s.setChangePin,
        badgeText = "LOCK",
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = pin1,
                    onValueChange = { if (it.length <= 4) pin1 = it.filter { ch -> ch.isDigit() } },
                    label = { Text(s.createPinPrompt) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("setup_pin_field_1")
                )
                OutlinedTextField(
                    value = pin2,
                    onValueChange = { if (it.length <= 4) pin2 = it.filter { ch -> ch.isDigit() } },
                    label = { Text(s.confirmPinPrompt) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    colors = comicTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("setup_pin_field_2")
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = theme.dangerAccent)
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
                    if (pin1.length != 4 || pin1 != pin2) {
                        error = s.pinMismatchError
                    } else {
                        onPinCreated(pin1)
                    }
                }
            ) {
                Text(s.save)
            }
        }
    )
}
