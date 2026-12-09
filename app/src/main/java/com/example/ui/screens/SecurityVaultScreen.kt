package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.security.BiometricCapabilityReport
import com.example.security.BiometricKeystoreManager
import com.example.security.VaultSecuritySettings
import com.example.ui.components.DossierHeaderBar
import com.example.ui.components.EditorialAsideBox
import com.example.ui.components.StatusTagChip
import com.example.ui.components.TagTone

@Composable
fun SecurityVaultScreen(
    userEmail: String,
    userDisplayName: String,
    capability: BiometricCapabilityReport,
    keystoreDiagnostics: BiometricKeystoreManager.KeystoreDiagnostics,
    settings: VaultSecuritySettings,
    lastProofTag: String?,
    onToggleLockOnLaunch: (Boolean) -> Unit,
    onToggleBiometricForPayments: (Boolean) -> Unit,
    onToggleAutoLockBackground: (Boolean) -> Unit,
    onTestBiometricNow: () -> Unit,
    onLockVaultNow: () -> Unit,
    onOpenBiometricSettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DossierHeaderBar(
                    pillText = "BIOMETRIC VAULT",
                    leftMeta = "ANDROID KEYSTORE & AUTH",
                    rightMeta = "AES-256-GCM"
                )
                Text(
                    text = "Security & Account",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Manage hardware biometric authentication, AndroidKeyStore cryptographic sealing, and your connected Patron Google account.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Biometric Hardware & Keystore Diagnostics Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.VerifiedUser,
                                contentDescription = "Biometric Diagnostics",
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "Biometric & Keystore Status",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        StatusTagChip(
                            text = if (capability.canLaunchSystemPrompt) "ACTIVE" else "ACTION NEEDED",
                            tone = if (capability.canLaunchSystemPrompt) TagTone.POSITIVE else TagTone.WARNING
                        )
                    }

                    Text(
                        text = capability.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    DiagnosticRow("Authenticator Class", capability.label)
                    DiagnosticRow("Cipher Spec", keystoreDiagnostics.algorithm)
                    DiagnosticRow("Keystore Alias", keystoreDiagnostics.alias)
                    DiagnosticRow(
                        "Invalidates on New Biometric",
                        if (keystoreDiagnostics.invalidatedByNewBiometrics) "Enabled" else "Disabled"
                    )
                    DiagnosticRow(
                        "Auth-Per-Use Key (API 30+)",
                        if (keystoreDiagnostics.authPerUseSupported) "Supported" else "Legacy Validity"
                    )
                    if (!lastProofTag.isNullOrBlank()) {
                        DiagnosticRow("Latest Cryptographic Proof", lastProofTag)
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onTestBiometricNow,
                            enabled = capability.canLaunchSystemPrompt,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_biometric_button")
                        ) {
                            Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Verify Now")
                        }
                        OutlinedButton(
                            onClick = onLockVaultNow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("lock_vault_now_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Lock Vault")
                        }
                    }

                    if (!capability.canLaunchSystemPrompt) {
                        OutlinedButton(
                            onClick = onOpenBiometricSettings,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Enroll Biometrics in Android Settings")
                        }
                    }
                }
            }
        }

        // Security Toggles
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "VAULT PROTECTION POLICIES",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )

                    SecuritySwitchRow(
                        title = "Require Biometric on Launch",
                        subtitle = "Gate saved payment rails and transaction receipts behind BiometricPrompt on startup.",
                        checked = settings.requireBiometricOnLaunch,
                        onCheckedChange = onToggleLockOnLaunch
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecuritySwitchRow(
                        title = "Require Biometric for Payments",
                        subtitle = "Demand explicit biometric confirmation before every checkout, USSD push, or subscription change.",
                        checked = settings.requireBiometricForPayments,
                        onCheckedChange = onToggleBiometricForPayments
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SecuritySwitchRow(
                        title = "Auto-Lock on Background",
                        subtitle = "Immediately seal the wallet vault whenever you switch away from the app.",
                        checked = settings.autoLockOnBackground,
                        onCheckedChange = onToggleAutoLockBackground
                    )
                }
            }
        }

        item {
            EditorialAsideBox(
                title = "Payment Privacy Guarantee",
                body = "This wallet never stores raw 16-digit card numbers, CVV security codes, or MTN MoMo / Airtel Money SIM PINs. Mobile money PIN entry happens strictly inside your carrier's SIM Toolkit overlay."
            )
        }

        // Account Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "CONNECTED PATRON ACCOUNT",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = userDisplayName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = userEmail.ifBlank { "Google Account Synced" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun SecuritySwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
