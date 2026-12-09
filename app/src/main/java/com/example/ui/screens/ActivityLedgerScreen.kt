package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyCode
import com.example.data.MerchantContext
import com.example.data.PatronSubscription
import com.example.data.PaymentRailType
import com.example.data.RecoverySymptom
import com.example.data.SubscriptionStatus
import com.example.data.TransactionStatus
import com.example.data.WalletTransaction
import com.example.ui.RecoveryPrefill
import com.example.ui.UiState
import com.example.ui.components.DossierHeaderBar
import com.example.ui.components.EditorialAsideBox
import com.example.ui.components.StatusTagChip
import com.example.ui.components.TagTone
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ActivityLedgerScreen(
    transactionsState: UiState<List<WalletTransaction>>,
    subscriptionsState: UiState<List<PatronSubscription>>,
    onRequestBiometricAction: (title: String, subtitle: String, payload: String, onVerified: (String) -> Unit) -> Unit,
    onReconcileTransaction: (String, TransactionStatus, String?) -> Unit,
    onUpdateSubscriptionStatus: (String, SubscriptionStatus, String) -> Unit,
    onLaunchRecovery: (RecoveryPrefill) -> Unit,
    onNavigateToPay: () -> Unit,
    modifier: Modifier = Modifier
) {
    var merchantFilter by remember { mutableStateOf<MerchantContext?>(null) }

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
                    pillText = "ACTIVITY LEDGER",
                    leftMeta = "ORDERS & SUBSCRIPTIONS",
                    rightMeta = "CLOUD SYNCED"
                )
                Text(
                    text = "Receipts & Memberships",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Track biometric-authorized Elegance Possessions orders, manage Mpelembe Media renewals, and reconcile delayed carrier webhooks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Mpelembe Media Subscriptions Section
        item {
            Text(
                text = "MPELEMBE MEDIA SUBSCRIPTIONS",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.secondary
            )
        }

        when (subscriptionsState) {
            is UiState.Loading -> {
                item { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) }
            }
            is UiState.Error -> {
                item {
                    EditorialAsideBox(
                        title = "Subscriptions Sync Error",
                        body = subscriptionsState.message,
                        isWarning = true
                    )
                }
            }
            is UiState.Success -> {
                if (subscriptionsState.data.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "No active Mpelembe Media subscriptions",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Activate a Monthly or Annual Pass from the Pay tab using Stripe tokenized cards, device wallets, or USSD SIM Push.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(subscriptionsState.data, key = { it.id }) { sub ->
                        SubscriptionCard(
                            subscription = sub,
                            onTogglePause = { nextStatus ->
                                onRequestBiometricAction(
                                    "Update Subscription",
                                    "Set ${sub.planName} to ${nextStatus.label}",
                                    "SUB:${sub.id}:${nextStatus.name}"
                                ) { proof ->
                                    onUpdateSubscriptionStatus(sub.id, nextStatus, proof)
                                }
                            },
                            onCancel = {
                                onRequestBiometricAction(
                                    "Cancel Subscription",
                                    "Permanently cancel ${sub.planName}",
                                    "SUB_CANCEL:${sub.id}"
                                ) { proof ->
                                    onUpdateSubscriptionStatus(sub.id, SubscriptionStatus.CANCELLED, proof)
                                }
                            }
                        )
                    }
                }
            }
        }

        // Transactions Section Header + Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TRANSACTION LEDGER",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = merchantFilter == null,
                        onClick = { merchantFilter = null },
                        label = { Text("All Merchants") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    MerchantContext.entries.forEach { merchant ->
                        FilterChip(
                            selected = merchantFilter == merchant,
                            onClick = { merchantFilter = merchant },
                            label = { Text(merchant.displayName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }
            }
        }

        when (transactionsState) {
            is UiState.Loading -> {
                item { CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp) }
            }
            is UiState.Error -> {
                item {
                    EditorialAsideBox(
                        title = "Ledger Sync Error",
                        body = transactionsState.message,
                        isWarning = true
                    )
                }
            }
            is UiState.Success -> {
                val filtered = transactionsState.data.filter { txn ->
                    merchantFilter == null || txn.merchant == merchantFilter!!.name
                }
                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = "No transactions recorded yet",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Complete an Elegance Possessions checkout or Mpelembe Media subscription on the Pay tab to see biometric-signed receipts here.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = onNavigateToPay,
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Text("Go to Pay")
                                }
                            }
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { txn ->
                        TransactionCard(
                            txn = txn,
                            onReconcileSettled = {
                                val ref = txn.carrierTxnRef ?: "MM-REC-${(10000..99999).random()}"
                                onReconcileTransaction(txn.id, TransactionStatus.SETTLED, ref)
                            },
                            onOpenRecovery = {
                                val symptom = if (txn.status == TransactionStatus.PENDING_WEBHOOK.name) {
                                    RecoverySymptom.DEBITED_PENDING
                                } else {
                                    RecoverySymptom.TIMEOUT
                                }
                                onLaunchRecovery(
                                    RecoveryPrefill(
                                        symptom = symptom,
                                        merchant = MerchantContext.fromRaw(txn.merchant),
                                        rail = PaymentRailType.fromRaw(txn.railType),
                                        currency = CurrencyCode.fromRaw(txn.currency),
                                        sessionRef = txn.stripeSessionRef,
                                        amountDisplay = txn.amountDisplay,
                                        carrierSmsRef = txn.carrierTxnRef
                                    )
                                )
                            }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun SubscriptionCard(
    subscription: PatronSubscription,
    onTogglePause: (SubscriptionStatus) -> Unit,
    onCancel: () -> Unit
) {
    val status = SubscriptionStatus.fromRaw(subscription.status)
    val rail = PaymentRailType.fromRaw(subscription.railType)
    val statusTone = when (status) {
        SubscriptionStatus.ACTIVE -> TagTone.POSITIVE
        SubscriptionStatus.PAUSED -> TagTone.WARNING
        SubscriptionStatus.CANCELLED -> TagTone.ERROR
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subscription.planName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${subscription.amountDisplay} / ${subscription.billingCycle} · ${rail.displayName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusTagChip(text = status.label, tone = statusTone)
            }

            StatusTagChip(
                text = if (subscription.renewalMode == "AUTO_TOKENIZED") {
                    "STRIPE TOKEN AUTO-RENEWAL"
                } else {
                    "USSD SIM PUSH PER CYCLE"
                },
                tone = TagTone.INFO
            )

            if (status != SubscriptionStatus.CANCELLED) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val nextStatus = if (status == SubscriptionStatus.ACTIVE) {
                        SubscriptionStatus.PAUSED
                    } else {
                        SubscriptionStatus.ACTIVE
                    }
                    OutlinedButton(
                        onClick = { onTogglePause(nextStatus) },
                        modifier = Modifier.testTag("toggle_sub_${subscription.id}")
                    ) {
                        Text(if (status == SubscriptionStatus.ACTIVE) "Pause" else "Resume")
                    }
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.testTag("cancel_sub_${subscription.id}")
                    ) {
                        Text("Cancel Pass", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionCard(
    txn: WalletTransaction,
    onReconcileSettled: () -> Unit,
    onOpenRecovery: () -> Unit
) {
    val merchant = MerchantContext.fromRaw(txn.merchant)
    val rail = PaymentRailType.fromRaw(txn.railType)
    val status = TransactionStatus.fromRaw(txn.status)
    val tone = when (status) {
        TransactionStatus.SETTLED -> TagTone.POSITIVE
        TransactionStatus.PENDING_WEBHOOK -> TagTone.WARNING
        TransactionStatus.FAILED_TIMEOUT -> TagTone.ERROR
        TransactionStatus.CANCELLED -> TagTone.INFO
    }

    val dateLabel = remember(txn.updatedAt, txn.createdAt) {
        val ts = txn.updatedAt ?: txn.createdAt ?: Timestamp.now()
        SimpleDateFormat("dd MMM yyyy · HH:mm", Locale.getDefault()).format(ts.toDate())
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = merchant.displayName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = txn.description,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${rail.displayName} · $dateLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = txn.amountDisplay,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    StatusTagChip(text = status.label, tone = tone)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "REF: ${txn.stripeSessionRef}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Biometric proof",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = txn.biometricProofTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!txn.carrierTxnRef.isNullOrBlank()) {
                Text(
                    text = "CARRIER SMS TXN ID: ${txn.carrierTxnRef}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }

            if (status == TransactionStatus.PENDING_WEBHOOK || status == TransactionStatus.FAILED_TIMEOUT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (status == TransactionStatus.PENDING_WEBHOOK) {
                        Button(
                            onClick = onReconcileSettled,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Mark Webhook Settled")
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenRecovery,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Recover / Escalate")
                    }
                }
            }
        }
    }
}
