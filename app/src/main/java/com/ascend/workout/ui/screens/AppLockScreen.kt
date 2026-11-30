package com.ascend.workout.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.ascend.workout.data.security.AppLockManager
import com.ascend.workout.data.security.BiometricCapability
import com.ascend.workout.domain.security.PinHasher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AppLockScreen(
    appLockManager: AppLockManager,
    biometricEnabled: Boolean,
    verifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    val scope = rememberCoroutineScope()

    val biometricAvailable = remember(context, biometricEnabled) {
        biometricEnabled &&
            activity != null &&
            appLockManager.getBiometricCapability(context) == BiometricCapability.AVAILABLE
    }

    var pin by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }
    var isVerifying by remember { mutableStateOf(false) }

    fun triggerBiometric() {
        val hostActivity = activity ?: return
        if (!biometricAvailable) return
        appLockManager.launchBiometricPrompt(
            activity = hostActivity,
            onAuthenticated = {
                failedAttempts = 0
                lockoutSeconds = 0
                onUnlocked()
            },
            onFallbackToPin = {
                statusMessage = "Enter your backup PIN"
                isError = false
            },
            onErrorMessage = { msg ->
                statusMessage = msg
                isError = true
            }
        )
    }

    LaunchedEffect(biometricAvailable) {
        if (biometricAvailable) {
            triggerBiometric()
        }
    }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            delay(1000L)
            lockoutSeconds -= 1
        }
    }

    fun submitPin(explicitSubmit: Boolean) {
        if (lockoutSeconds > 0 || isVerifying) return
        if (pin.length < PinHasher.MIN_PIN_LENGTH) {
            if (explicitSubmit) {
                statusMessage = "Enter at least ${PinHasher.MIN_PIN_LENGTH} digits"
                isError = true
            }
            return
        }
        val candidate = pin
        isVerifying = true
        scope.launch {
            val matched = withContext(Dispatchers.Default) { verifyPin(candidate) }
            isVerifying = false
            if (matched) {
                failedAttempts = 0
                pin = ""
                onUnlocked()
            } else if (explicitSubmit || candidate.length >= PinHasher.MAX_PIN_LENGTH) {
                failedAttempts += 1
                pin = ""
                isError = true
                if (failedAttempts >= 5) {
                    lockoutSeconds = 30
                    failedAttempts = 0
                    statusMessage = "Too many attempts. Try fingerprint or wait 30s."
                } else {
                    statusMessage = "Incorrect PIN. Try again."
                }
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(12.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (biometricAvailable) Icons.Rounded.Fingerprint else Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = "Ascend Locked",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                val helperText = when {
                    lockoutSeconds > 0 -> "PIN locked for ${lockoutSeconds}s"
                    statusMessage != null -> statusMessage!!
                    biometricAvailable -> "Use fingerprint or enter backup PIN"
                    else -> "Enter your ${PinHasher.MIN_PIN_LENGTH}–${PinHasher.MAX_PIN_LENGTH} digit PIN"
                }
                Text(
                    text = helperText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isError || lockoutSeconds > 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))

                // PIN dot indicators
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val slotCount = maxOf(PinHasher.MIN_PIN_LENGTH, pin.length).coerceAtMost(PinHasher.MAX_PIN_LENGTH)
                    for (i in 0 until slotCount) {
                        val filled = i < pin.length
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHighest
                                    }
                                )
                        )
                    }
                }
            }

            // Numeric PIN Keypad
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9")
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { digit ->
                            KeypadDigitButton(
                                digit = digit,
                                enabled = lockoutSeconds == 0 && !isVerifying,
                                onClick = {
                                    if (pin.length < PinHasher.MAX_PIN_LENGTH) {
                                        isError = false
                                        statusMessage = null
                                        pin += digit
                                        submitPin(explicitSubmit = false)
                                    }
                                }
                            )
                        }
                    }
                }

                // Bottom row: Fingerprint (or spacer) / 0 / Backspace or Check
                Row(
                    horizontalArrangement = Arrangement.spacedBy(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (biometricAvailable) {
                        FilledTonalIconButton(
                            onClick = { triggerBiometric() },
                            modifier = Modifier.size(68.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        ) {
                            Icon(
                                Icons.Rounded.Fingerprint,
                                contentDescription = "Unlock with fingerprint",
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    } else {
                        Spacer(Modifier.size(68.dp))
                    }

                    KeypadDigitButton(
                        digit = "0",
                        enabled = lockoutSeconds == 0 && !isVerifying,
                        onClick = {
                            if (pin.length < PinHasher.MAX_PIN_LENGTH) {
                                isError = false
                                statusMessage = null
                                pin += "0"
                                submitPin(explicitSubmit = false)
                            }
                        }
                    )

                    if (pin.isEmpty()) {
                        Spacer(Modifier.size(68.dp))
                    } else {
                        Column(
                            modifier = Modifier.width(68.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            FilledTonalIconButton(
                                onClick = {
                                    if (pin.isNotEmpty()) {
                                        pin = pin.dropLast(1)
                                        isError = false
                                    }
                                },
                                modifier = Modifier.size(68.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Delete digit"
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (pin.length >= PinHasher.MIN_PIN_LENGTH) {
                        TextButton(
                            onClick = { submitPin(explicitSubmit = true) },
                            enabled = lockoutSeconds == 0 && !isVerifying
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Unlock with PIN")
                        }
                    } else if (biometricAvailable) {
                        TextButton(onClick = { triggerBiometric() }) {
                            Text("Use Fingerprint")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadDigitButton(
    digit: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    FilledTonalIconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(68.dp),
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Text(
            text = digit,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold
        )
    }
}
