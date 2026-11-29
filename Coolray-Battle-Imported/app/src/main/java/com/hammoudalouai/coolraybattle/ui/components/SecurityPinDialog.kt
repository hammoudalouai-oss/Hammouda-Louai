package com.hammoudalouai.coolraybattle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.hammoudalouai.coolraybattle.core.security.PinVerifyResult
import com.hammoudalouai.coolraybattle.ui.theme.GlacierWhite
import com.hammoudalouai.coolraybattle.ui.theme.HairlineBorder
import com.hammoudalouai.coolraybattle.ui.theme.Obsidian
import com.hammoudalouai.coolraybattle.ui.theme.SlateTelemetry
import com.hammoudalouai.coolraybattle.ui.theme.StatusFault
import com.hammoudalouai.coolraybattle.ui.theme.StatusVerified
import kotlinx.coroutines.delay

enum class SecurityPinDialogMode {
    SETUP,
    CHANGE,
    REMOVE,
    VERIFY
}

private enum class PinStep {
    VERIFY_CURRENT,
    ENTER_NEW,
    CONFIRM_NEW
}

/**
 * Modal Security PIN dialog matching the COOLRAY BATTLE Liquid Glass design system.
 * Handles verification, setup with confirmation, change, removal, and lockout countdowns
 * without ever logging or persisting raw PIN values.
 */
@Composable
fun SecurityPinDialog(
    mode: SecurityPinDialogMode,
    actionDescription: String? = null,
    onVerifyPin: (String) -> PinVerifyResult = { PinVerifyResult.Verified },
    onConfigurePin: (String) -> Boolean = { false },
    onClearPin: () -> Unit = {},
    onVerified: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val initialStep = when (mode) {
        SecurityPinDialogMode.SETUP -> PinStep.ENTER_NEW
        SecurityPinDialogMode.CHANGE,
        SecurityPinDialogMode.REMOVE,
        SecurityPinDialogMode.VERIFY -> PinStep.VERIFY_CURRENT
    }

    var step by remember(mode) { mutableStateOf(initialStep) }
    var currentInput by remember(mode) { mutableStateOf("") }
    var pendingNewPin by remember(mode) { mutableStateOf("") }
    var errorMessage by remember(mode) { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember(mode) { mutableLongStateOf(0L) }
    var stepSequence by remember(mode) { mutableIntStateOf(0) }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0L) {
            delay(1_000L)
            lockoutSeconds = (lockoutSeconds - 1L).coerceAtLeast(0L)
            if (lockoutSeconds == 0L) {
                errorMessage = null
            }
        }
    }

    val titleText = when (mode) {
        SecurityPinDialogMode.SETUP -> when (step) {
            PinStep.ENTER_NEW -> "Set Security PIN"
            PinStep.CONFIRM_NEW -> "Confirm Security PIN"
            PinStep.VERIFY_CURRENT -> "Verify Security PIN"
        }
        SecurityPinDialogMode.CHANGE -> when (step) {
            PinStep.VERIFY_CURRENT -> "Verify Current PIN"
            PinStep.ENTER_NEW -> "Enter New PIN"
            PinStep.CONFIRM_NEW -> "Confirm New PIN"
        }
        SecurityPinDialogMode.REMOVE -> "Remove Security PIN"
        SecurityPinDialogMode.VERIFY -> "Security PIN Required"
    }

    val subtitleText = when (step) {
        PinStep.VERIFY_CURRENT -> actionDescription
            ?: when (mode) {
                SecurityPinDialogMode.CHANGE -> "Enter your current 4–8 digit PIN before setting a new one."
                SecurityPinDialogMode.REMOVE -> "Enter your current PIN to disable local PIN protection."
                else -> "Enter your 4–8 digit PIN to authorize this protected action."
            }
        PinStep.ENTER_NEW -> "Choose a 4–8 digit numeric PIN. Stored only as a salted PBKDF2 hash."
        PinStep.CONFIRM_NEW -> "Re-enter your new PIN to confirm."
    }

    val clearAndDismiss: () -> Unit = {
        currentInput = ""
        pendingNewPin = ""
        errorMessage = null
        onDismiss()
    }

    val submitStep: () -> Unit = submit@{
        if (lockoutSeconds > 0L) return@submit
        val sanitized = currentInput.filter { it.isDigit() }
        if (sanitized.length !in 4..8) {
            errorMessage = "PIN must be 4 to 8 digits."
            return@submit
        }

        when (step) {
            PinStep.VERIFY_CURRENT -> {
                when (val result = onVerifyPin(sanitized)) {
                    PinVerifyResult.Verified -> {
                        currentInput = ""
                        errorMessage = null
                        when (mode) {
                            SecurityPinDialogMode.VERIFY -> {
                                onVerified()
                                clearAndDismiss()
                            }
                            SecurityPinDialogMode.REMOVE -> {
                                onClearPin()
                                clearAndDismiss()
                            }
                            SecurityPinDialogMode.CHANGE -> {
                                step = PinStep.ENTER_NEW
                                stepSequence++
                            }
                            SecurityPinDialogMode.SETUP -> {
                                step = PinStep.ENTER_NEW
                                stepSequence++
                            }
                        }
                    }
                    is PinVerifyResult.Invalid -> {
                        currentInput = ""
                        errorMessage = if (result.attemptsRemaining > 0) {
                            "Incorrect PIN. ${result.attemptsRemaining} attempt(s) remaining."
                        } else {
                            "Incorrect PIN. Too many failed attempts."
                        }
                    }
                    is PinVerifyResult.LockedOut -> {
                        currentInput = ""
                        lockoutSeconds = result.secondsRemaining
                        errorMessage = "Too many failed attempts. Locked for ${result.secondsRemaining}s."
                    }
                }
            }
            PinStep.ENTER_NEW -> {
                pendingNewPin = sanitized
                currentInput = ""
                errorMessage = null
                step = PinStep.CONFIRM_NEW
                stepSequence++
            }
            PinStep.CONFIRM_NEW -> {
                if (sanitized != pendingNewPin) {
                    currentInput = ""
                    pendingNewPin = ""
                    errorMessage = "PINs did not match. Enter your new PIN again."
                    step = PinStep.ENTER_NEW
                    stepSequence++
                } else {
                    val saved = onConfigurePin(sanitized)
                    currentInput = ""
                    pendingNewPin = ""
                    if (saved) {
                        clearAndDismiss()
                    } else {
                        errorMessage = "Invalid PIN format. Use 4 to 8 digits."
                        step = PinStep.ENTER_NEW
                        stepSequence++
                    }
                }
            }
        }
    }

    Dialog(onDismissRequest = clearAndDismiss) {
        LiquidGlassSurface(
            variant = LiquidGlassVariant.MODAL_OVERLAY,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .testTag("security_pin_dialog")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (mode == SecurityPinDialogMode.VERIFY) Icons.Rounded.Lock else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = GlacierWhite
                        )
                        Text(
                            text = if (mode == SecurityPinDialogMode.SETUP || mode == SecurityPinDialogMode.CHANGE) {
                                "STEP ${stepSequence + 1}"
                            } else {
                                "LOCAL PBKDF2 SECURITY"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateTelemetry
                        )
                    }
                }

                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateTelemetry
                )

                // Masked dot indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val dotCount = maxOf(4, currentInput.length)
                    repeat(dotCount) { index ->
                        val filled = index < currentInput.length
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 5.dp)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(if (filled) MaterialTheme.colorScheme.primary else Obsidian.copy(alpha = 0.7f))
                                .border(
                                    width = 1.dp,
                                    color = if (filled) MaterialTheme.colorScheme.primary else HairlineBorder,
                                    shape = CircleShape
                                )
                        )
                    }
                }

                OutlinedTextField(
                    value = currentInput,
                    onValueChange = { raw ->
                        currentInput = raw.filter { it.isDigit() }.take(8)
                        if (lockoutSeconds == 0L) errorMessage = null
                    },
                    label = {
                        Text(
                            when (step) {
                                PinStep.VERIFY_CURRENT -> "Current PIN (4–8 digits)"
                                PinStep.ENTER_NEW -> "New PIN (4–8 digits)"
                                PinStep.CONFIRM_NEW -> "Confirm PIN (4–8 digits)"
                            }
                        )
                    },
                    singleLine = true,
                    enabled = lockoutSeconds == 0L,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitStep() }),
                    isError = errorMessage != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("security_pin_input")
                )

                if (lockoutSeconds > 0L) {
                    Text(
                        text = "Locked out for ${lockoutSeconds}s due to repeated incorrect attempts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusFault,
                        modifier = Modifier.testTag("security_pin_error")
                    )
                } else if (errorMessage != null) {
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusFault,
                        modifier = Modifier.testTag("security_pin_error")
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = clearAndDismiss,
                        modifier = Modifier.testTag("security_pin_cancel")
                    ) {
                        Text("CANCEL", color = SlateTelemetry)
                    }
                    Button(
                        onClick = submitStep,
                        enabled = lockoutSeconds == 0L && currentInput.length >= 4,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (mode == SecurityPinDialogMode.REMOVE) StatusFault else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("security_pin_confirm")
                    ) {
                        Text(
                            when (step) {
                                PinStep.VERIFY_CURRENT -> when (mode) {
                                    SecurityPinDialogMode.REMOVE -> "REMOVE PIN"
                                    SecurityPinDialogMode.CHANGE -> "NEXT"
                                    else -> "VERIFY"
                                }
                                PinStep.ENTER_NEW -> "NEXT"
                                PinStep.CONFIRM_NEW -> "SAVE PIN"
                            }
                        )
                    }
                }
            }
        }
    }
}
