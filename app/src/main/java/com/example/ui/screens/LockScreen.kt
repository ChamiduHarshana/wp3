package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.CartoonCircleButton
import com.example.ui.components.ComicCard
import com.example.ui.components.ComicPatternBackground
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.LocalCartoonTheme
import kotlinx.coroutines.launch

@Composable
fun LockScreen(
    biometricEnabled: Boolean,
    biometricAvailable: Boolean,
    onVerifyPin: suspend (String) -> Boolean,
    onRequestBiometric: () -> Unit
) {
    val s = LocalStrings.current
    val theme = LocalCartoonTheme.current
    val scope = rememberCoroutineScope()
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(biometricEnabled, biometricAvailable) {
        if (biometricEnabled && biometricAvailable) {
            onRequestBiometric()
        }
    }

    ComicPatternBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            ComicCard(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = CircleShape,
                        color = theme.primaryAccent,
                        border = BorderStroke(3.dp, theme.inkBorderColor),
                        modifier = Modifier.size(68.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = s.securityLockTitle,
                                tint = theme.onPrimaryAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = s.appName,
                        style = MaterialTheme.typography.headlineSmall,
                        color = theme.textPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = s.enterPinPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    // 4 Comic PIN Dots
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(4) { index ->
                            val filled = index < enteredPin.length
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) theme.primaryAccent else theme.surfaceElevatedColor)
                                    .border(2.dp, theme.inkBorderColor, CircleShape)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    AnimatedContent(targetState = errorMessage, label = "pin_error") { err ->
                        if (err != null) {
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = theme.dangerAccent,
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Spacer(modifier = Modifier.height(17.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("BIO", "0", "DEL")
                    )

                    rows.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "BIO" -> {
                                        if (biometricEnabled && biometricAvailable) {
                                            KeypadIconCell(
                                                onClick = onRequestBiometric,
                                                testTag = "lock_biometric_btn"
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Fingerprint,
                                                    contentDescription = s.unlockWithBiometric,
                                                    tint = theme.onPrimaryAccent,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.size(68.dp))
                                        }
                                    }
                                    "DEL" -> {
                                        KeypadIconCell(
                                            onClick = {
                                                if (enteredPin.isNotEmpty()) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                    errorMessage = null
                                                }
                                            },
                                            testTag = "lock_backspace_btn"
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                contentDescription = s.delete,
                                                tint = theme.textPrimary,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        KeypadDigitCell(
                                            digit = key,
                                            onClick = {
                                                if (enteredPin.length < 4) {
                                                    errorMessage = null
                                                    val next = enteredPin + key
                                                    enteredPin = next
                                                    if (next.length == 4) {
                                                        scope.launch {
                                                            val ok = onVerifyPin(next)
                                                            if (!ok) {
                                                                errorMessage = s.wrongPinError
                                                                enteredPin = ""
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (biometricEnabled && biometricAvailable) {
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = onRequestBiometric) {
                            Text(s.unlockWithBiometric, color = theme.textPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadDigitCell(
    digit: String,
    onClick: () -> Unit
) {
    val theme = LocalCartoonTheme.current
    CartoonCircleButton(
        onClick = onClick,
        size = 68.dp,
        lipDepth = 4.dp,
        containerColor = theme.surfaceElevatedColor,
        contentColor = theme.textPrimary,
        modifier = Modifier.testTag("pin_key_$digit")
    ) {
        Text(
            text = digit,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = theme.textPrimary
        )
    }
}

@Composable
private fun KeypadIconCell(
    onClick: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val theme = LocalCartoonTheme.current
    CartoonCircleButton(
        onClick = onClick,
        size = 68.dp,
        lipDepth = 4.dp,
        containerColor = theme.tertiaryAccent,
        contentColor = theme.inkBorderColor,
        modifier = Modifier.testTag(testTag)
    ) {
        content()
    }
}
