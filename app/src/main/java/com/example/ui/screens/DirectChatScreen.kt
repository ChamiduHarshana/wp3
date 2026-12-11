package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.RecentDirectChatEntity
import com.example.ui.components.CartoonButton
import com.example.ui.components.ComicCard
import com.example.ui.components.SpeechBadge
import com.example.ui.components.comicTextFieldColors
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalCartoonTheme
import com.example.util.PermissionAndIntentHelper

data class CountryDialCode(val flag: String, val name: String, val dialCode: String)

val DefaultCountryCodes = listOf(
    CountryDialCode("🇱🇰", "Sri Lanka", "+94"),
    CountryDialCode("🇮🇳", "India", "+91"),
    CountryDialCode("🇺🇸", "United States", "+1"),
    CountryDialCode("🇬🇧", "United Kingdom", "+44"),
    CountryDialCode("🇦🇪", "UAE", "+971"),
    CountryDialCode("🇦🇺", "Australia", "+61"),
    CountryDialCode("🇸🇬", "Singapore", "+65"),
    CountryDialCode("🇲🇾", "Malaysia", "+60"),
    CountryDialCode("🇩🇪", "Germany", "+49"),
    CountryDialCode("🇸🇦", "Saudi Arabia", "+966"),
    CountryDialCode("🇶🇦", "Qatar", "+974"),
    CountryDialCode("🇨🇦", "Canada", "+1"),
    CountryDialCode("🇯🇵", "Japan", "+81")
)

@Composable
fun DirectChatScreen(
    recentChats: List<RecentDirectChatEntity>,
    prefillPhone: String? = null,
    prefillMessage: String? = null,
    onConsumePrefill: () -> Unit = {},
    onRecordDirectChat: (countryCode: String, phone: String, message: String) -> Unit,
    onDeleteRecent: (Long) -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val context = LocalContext.current

    var selectedCountry by remember { mutableStateOf(DefaultCountryCodes.first()) }
    var countryMenuExpanded by remember { mutableStateOf(false) }
    var phoneNumber by remember { mutableStateOf("") }
    var messageBody by remember { mutableStateOf("") }

    LaunchedEffect(prefillPhone, prefillMessage) {
        if (prefillPhone != null || prefillMessage != null) {
            val digits = prefillPhone?.filter { it.isDigit() }.orEmpty()
            if (digits.isNotEmpty()) {
                val matched = DefaultCountryCodes
                    .sortedByDescending { it.dialCode.length }
                    .firstOrNull { digits.startsWith(it.dialCode.filter { ch -> ch.isDigit() }) }
                if (matched != null) {
                    selectedCountry = matched
                    phoneNumber = digits.removePrefix(matched.dialCode.filter { ch -> ch.isDigit() })
                } else {
                    phoneNumber = digits
                }
            }
            if (!prefillMessage.isNullOrBlank()) {
                messageBody = prefillMessage
            }
            onConsumePrefill()
        }
    }

    val quickTemplates = listOf(
        s.templateGreeting,
        s.templateCallBack,
        s.templateLocation,
        s.templatePrice
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = s.directChatTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = theme.textPrimary
                    )
                    Text(
                        text = s.directChatSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary
                    )
                }
                SpeechBadge(text = "FAST", containerColor = theme.secondaryAccent, color = theme.onPrimaryAccent)
            }
        }

        item {
            ComicCard(modifier = Modifier.fillMaxWidth(), elevated = true) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Country Code Dropdown
                    Column {
                        Surface(
                            modifier = Modifier
                                .height(56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { countryMenuExpanded = true }
                                .testTag("country_code_selector"),
                            shape = RoundedCornerShape(14.dp),
                            color = theme.surfaceElevatedColor,
                            border = BorderStroke(2.dp, theme.inkBorderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedCountry.flag} ${selectedCountry.dialCode}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = theme.textPrimary
                                )
                                Icon(
                                    imageVector = Icons.Filled.ArrowDropDown,
                                    contentDescription = s.countryCodeLabel,
                                    tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = countryMenuExpanded,
                            onDismissRequest = { countryMenuExpanded = false },
                            containerColor = theme.surfaceColor
                        ) {
                            DefaultCountryCodes.forEach { item ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "${item.flag}  ${item.name} (${item.dialCode})",
                                            color = theme.textPrimary
                                        )
                                    },
                                    onClick = {
                                        selectedCountry = item
                                        countryMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it.filter { ch -> ch.isDigit() || ch == ' ' || ch == '-' } },
                        label = { Text(s.phoneNumberLabel) },
                        placeholder = { Text(s.phoneNumberHint, color = theme.textSecondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    val pasted = PermissionAndIntentHelper.readFromClipboard(context)
                                    val cleaned = pasted.filter { it.isDigit() }
                                    if (cleaned.isNotEmpty()) {
                                        phoneNumber = cleaned.removePrefix(selectedCountry.dialCode.filter { it.isDigit() })
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentPaste,
                                    contentDescription = s.pasteFromClipboard,
                                    tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = comicTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("direct_chat_phone_input")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = messageBody,
                    onValueChange = { messageBody = it },
                    label = { Text(s.messageOptionalLabel) },
                    placeholder = { Text(s.messageOptionalHint, color = theme.textSecondary) },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = comicTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("direct_chat_msg_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = s.quickTemplates,
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickTemplates) { template ->
                        AssistChip(
                            onClick = { messageBody = template },
                            label = {
                                Text(
                                    text = template,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 180.dp)
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = theme.surfaceElevatedColor,
                                labelColor = theme.textPrimary
                            ),
                            border = BorderStroke(2.dp, theme.inkBorderColor)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CartoonButton(
                        onClick = {
                            val digits = (selectedCountry.dialCode + phoneNumber).filter { it.isDigit() }
                            if (digits.length < 6) {
                                Toast.makeText(context, s.invalidPhoneMsg, Toast.LENGTH_SHORT).show()
                                return@CartoonButton
                            }
                            onRecordDirectChat(selectedCountry.dialCode, phoneNumber.trim(), messageBody.trim())
                            val launched = PermissionAndIntentHelper.openWhatsAppDirectChat(
                                context = context,
                                countryCode = selectedCountry.dialCode,
                                phoneNumber = phoneNumber,
                                message = messageBody,
                                preferBusiness = false
                            )
                            if (!launched) {
                                Toast.makeText(context, s.whatsappNotInstalled, Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier
                            .weight(1.35f)
                            .testTag("launch_whatsapp_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.openInWhatsApp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    CartoonButton(
                        onClick = {
                            val digits = (selectedCountry.dialCode + phoneNumber).filter { it.isDigit() }
                            if (digits.length < 6) {
                                Toast.makeText(context, s.invalidPhoneMsg, Toast.LENGTH_SHORT).show()
                                return@CartoonButton
                            }
                            onRecordDirectChat(selectedCountry.dialCode, phoneNumber.trim(), messageBody.trim())
                            val launched = PermissionAndIntentHelper.openWhatsAppDirectChat(
                                context = context,
                                countryCode = selectedCountry.dialCode,
                                phoneNumber = phoneNumber,
                                message = messageBody,
                                preferBusiness = true
                            )
                            if (!launched) {
                                Toast.makeText(context, s.whatsappNotInstalled, Toast.LENGTH_SHORT).show()
                            }
                        },
                        containerColor = theme.secondaryAccent,
                        contentColor = theme.onPrimaryAccent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("launch_wa_business_btn")
                    ) {
                        Icon(Icons.Filled.Business, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(s.openInBusiness, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        if (recentChats.isNotEmpty()) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.History,
                        contentDescription = null,
                        tint = if (theme.isDark) theme.primaryAccent else theme.inkBorderColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = s.recentNumbers,
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary
                    )
                }
            }

            items(recentChats, key = { it.id }) { recent ->
                ComicCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(12.dp),
                    onClick = {
                        DefaultCountryCodes.firstOrNull { it.dialCode == recent.countryCode }?.let {
                            selectedCountry = it
                        }
                        phoneNumber = recent.phoneNumber
                        messageBody = recent.lastMessage
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${recent.countryCode} ${recent.phoneNumber}",
                                style = MaterialTheme.typography.titleSmall,
                                color = theme.textPrimary
                            )
                            if (recent.lastMessage.isNotBlank()) {
                                Text(
                                    text = recent.lastMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = theme.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteRecent(recent.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = s.delete, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
