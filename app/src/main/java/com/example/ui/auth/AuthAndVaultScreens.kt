package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.security.BiometricCapabilityReport
import com.example.ui.components.DossierHeaderBar
import com.example.ui.components.EditorialAsideBox
import com.example.ui.components.KpiFigureCard
import com.example.ui.components.StatusTagChip
import com.example.ui.components.TagTone

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var isCheckingSilent by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingSilent = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingSilent = false
            },
            scope = scope
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            DossierHeaderBar(
                pillText = "PATRON WALLET",
                leftMeta = "STRIPE PAYMENT GATEWAY",
                rightMeta = "BIOMETRIC VAULT"
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Patron Wallet & Gateway Vault",
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Complete Elegance Possessions checkouts and Mpelembe Media subscriptions across ZMW, KES, UGX, GHS, and USD — secured by hardware biometric authentication.",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiFigureCard(
                    kicker = "Currencies",
                    value = "05",
                    note = "ZMW · KES · UGX · GHS · USD",
                    modifier = Modifier.weight(1f)
                )
                KpiFigureCard(
                    kicker = "Rails",
                    value = "07",
                    note = "Stripe, Cards, Wallets & USSD",
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "Cloud Sync and Biometric Security",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Column {
                            Text(
                                text = "Sign in to sync your Patron Wallet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Cloud-backed rails, receipts & biometric lock",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (errorMessage != null) {
                        EditorialAsideBox(
                            title = "Sign-In Notice",
                            body = errorMessage!!,
                            isWarning = true
                        )
                    }

                    Button(
                        onClick = {
                            errorMessage = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading && !isCheckingSilent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        if (isLoading || isCheckingSilent) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isCheckingSilent) "Checking account..." else "Signing in...",
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Sign in with Google",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            EditorialAsideBox(
                title = "Zero-Trust Security Architecture",
                body = "Your saved rails store masked identifiers only—never raw card PANs, CVVs, or mobile money SIM PINs. After signing in, your wallet vault is protected by Android BiometricPrompt and AndroidKeyStore AES-256-GCM."
            )
        }
    }
}

@Composable
fun BiometricVaultGateScreen(
    patronName: String,
    capability: BiometricCapabilityReport,
    hasFallbackPasscode: Boolean,
    authErrorMessage: String?,
    onRequestBiometricUnlock: () -> Unit,
    onOpenDeviceSettings: () -> Unit,
    onSaveFallbackPasscode: (String) -> Unit,
    onVerifyFallbackPasscode: (String) -> Boolean,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(capability.canLaunchSystemPrompt) {
        if (capability.canLaunchSystemPrompt) {
            onRequestBiometricUnlock()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            DossierHeaderBar(
                pillText = "VAULT LOCKED",
                leftMeta = "BIOMETRIC ACCESS GATE",
                rightMeta = "AES-256-GCM"
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (capability.canLaunchSystemPrompt) Icons.Default.Fingerprint else Icons.Default.Lock,
                            contentDescription = "Biometric Vault Lock",
                            tint = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    StatusTagChip(
                        text = capability.label,
                        tone = if (capability.canLaunchSystemPrompt) TagTone.POSITIVE else TagTone.WARNING
                    )

                    Text(
                        text = "Unlock Patron Vault",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = "Signed in as $patronName. Verify your identity to view saved payment rails, Stripe receipts, and Mpelembe Media subscriptions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!authErrorMessage.isNullOrBlank()) {
                        EditorialAsideBox(
                            title = "Authentication Status",
                            body = authErrorMessage,
                            isWarning = true
                        )
                    }

                    if (capability.canLaunchSystemPrompt) {
                        Button(
                            onClick = onRequestBiometricUnlock,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("unlock_vault_biometric_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Authenticate with Biometrics",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    } else {
                        // Device or emulator without enrolled biometrics: offer Android Settings enrollment
                        // plus a salted local 4-digit fallback vault PIN so the patron is never blocked.
                        EditorialAsideBox(
                            title = "Biometrics Not Yet Enrolled on Device",
                            body = capability.detail,
                            isWarning = true
                        )

                        OutlinedButton(
                            onClick = onOpenDeviceSettings,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("enroll_biometrics_settings_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Open Android Biometric Settings")
                        }

                        OutlinedTextField(
                            value = pinInput,
                            onValueChange = { raw ->
                                pinInput = raw.filter { it.isDigit() }.take(6)
                                pinError = null
                            },
                            label = {
                                Text(
                                    if (hasFallbackPasscode) "Enter 4–6 Digit Vault Passcode"
                                    else "Create Fallback 4–6 Digit Vault Passcode"
                                )
                            },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            isError = pinError != null,
                            supportingText = {
                                Text(
                                    pinError ?: "Used only while device biometric sensors are not enrolled."
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("vault_fallback_pin_input")
                        )

                        Button(
                            onClick = {
                                if (pinInput.length < 4) {
                                    pinError = "Enter at least 4 digits."
                                } else if (!hasFallbackPasscode) {
                                    onSaveFallbackPasscode(pinInput)
                                    pinInput = ""
                                } else {
                                    val valid = onVerifyFallbackPasscode(pinInput)
                                    if (!valid) {
                                        pinError = "Incorrect vault passcode. Try again."
                                    } else {
                                        pinInput = ""
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("vault_fallback_pin_submit_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                if (hasFallbackPasscode) "Unlock with Vault Passcode"
                                else "Set Passcode & Unlock Vault",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("vault_sign_out_button")
                    ) {
                        Text(
                            text = "Sign out of Google Account",
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
