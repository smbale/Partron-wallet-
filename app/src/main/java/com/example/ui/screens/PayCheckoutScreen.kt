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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyCode
import com.example.data.MerchantContext
import com.example.data.PatronGuideCatalog
import com.example.data.PaymentRailType
import com.example.data.SavedPaymentMethod
import com.example.data.TransactionStatus
import com.example.ui.components.DossierHeaderBar
import com.example.ui.components.EditorialAsideBox
import com.example.ui.components.IndexSectionHeader
import com.example.ui.components.StatusTagChip
import com.example.ui.components.TagTone
import com.example.ui.components.UssdHandsetTerminal
import java.util.Locale

private data class ActiveUssdSession(
    val merchant: MerchantContext,
    val rail: PaymentRailType,
    val currency: CurrencyCode,
    val amountMinorUnits: Long,
    val description: String,
    val billingCycle: String?,
    val maskedPhone: String,
    val stripeSessionRef: String,
    val biometricProofTag: String
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PayCheckoutScreen(
    defaultCurrency: CurrencyCode,
    savedMethods: List<SavedPaymentMethod>,
    checkedReadinessIds: Set<Int>,
    requireBiometricForPayments: Boolean,
    onToggleReadiness: (Int) -> Unit,
    onRequestPaymentAuthorization: (title: String, subtitle: String, payload: String, onVerified: (String) -> Unit) -> Unit,
    onRecordTransaction: (
        merchant: MerchantContext,
        rail: PaymentRailType,
        currency: CurrencyCode,
        amountMinorUnits: Long,
        description: String,
        status: TransactionStatus,
        stripeSessionRef: String,
        carrierTxnRef: String?,
        biometricProofTag: String,
        billingCycle: String?
    ) -> Unit,
    onOpenRecoveryForTimeout: (MerchantContext, PaymentRailType, CurrencyCode, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMerchant by remember { mutableStateOf(MerchantContext.ELEGANCE_POSSESSIONS) }
    var selectedCurrency by remember(defaultCurrency) { mutableStateOf(defaultCurrency) }
    var selectedRail by remember {
        mutableStateOf(
            savedMethods.firstOrNull { it.defaultRail }?.let { PaymentRailType.fromRaw(it.railType) }
                ?: PaymentRailType.MTN_MOMO
        )
    }
    var billingCycle by remember { mutableStateOf("MONTHLY") }
    var amountInput by remember(defaultCurrency) {
        mutableStateOf(defaultSampleText(defaultCurrency))
    }
    var descriptionInput by remember { mutableStateOf("Elegance Possessions Order") }
    var simPhoneInput by remember {
        mutableStateOf(
            savedMethods.firstOrNull { PaymentRailType.fromRaw(it.railType).isMobileMoney }?.maskedIdentifier
                ?: "+260 96••• 4412"
        )
    }

    var activeUssdSession by remember { mutableStateOf<ActiveUssdSession?>(null) }
    var ussdStepIndex by remember { mutableIntStateOf(0) }
    var ussdTimeoutMode by remember { mutableStateOf(false) }

    val corridorIssue: String? = when {
        selectedRail == PaymentRailType.MTN_MOMO && selectedCurrency == CurrencyCode.KES ->
            "MTN MoMo is not a domestic KES wallet in Kenya. Select Airtel Money or Visa/Mastercard/Apple Pay/Google Pay for KES."
        selectedRail.isMobileMoney && selectedCurrency == CurrencyCode.USD ->
            "USD settles via Stripe card and device-wallet rails (Visa, Mastercard, Apple Pay, Google Pay). Mobile money handles local currency corridors."
        else -> null
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DossierHeaderBar(
                    pillText = "STRIPE CHECKOUT",
                    leftMeta = selectedMerchant.displayName,
                    rightMeta = if (requireBiometricForPayments) "BIOMETRIC SIGNED" else "VAULT UNLOCKED"
                )
                Text(
                    text = "Checkout & Subscriptions",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Authorize Elegance Possessions orders or Mpelembe Media recurring passes via Stripe cards, device wallets, or real-time USSD SIM Toolkit push.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Merchant & Currency Selector Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "01 · MERCHANT FLOW",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MerchantContext.entries.forEach { merchant ->
                            FilterChip(
                                selected = selectedMerchant == merchant,
                                onClick = {
                                    selectedMerchant = merchant
                                    descriptionInput = if (merchant == MerchantContext.ELEGANCE_POSSESSIONS) {
                                        "Elegance Possessions Order"
                                    } else {
                                        if (billingCycle == "ANNUAL") "Mpelembe Media Annual Pass" else "Mpelembe Media Monthly Pass"
                                    }
                                },
                                label = { Text(merchant.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("merchant_chip_${merchant.name.lowercase()}")
                            )
                        }
                    }

                    if (selectedMerchant == MerchantContext.MPELEMBE_MEDIA) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("MONTHLY" to "Monthly Pass", "ANNUAL" to "Annual Patron").forEach { (cycle, label) ->
                                FilterChip(
                                    selected = billingCycle == cycle,
                                    onClick = {
                                        billingCycle = cycle
                                        descriptionInput = "Mpelembe Media $label"
                                    },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }

                    Text(
                        text = "02 · BILLING CURRENCY",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CurrencyCode.entries.forEach { code ->
                            FilterChip(
                                selected = selectedCurrency == code,
                                onClick = {
                                    selectedCurrency = code
                                    amountInput = defaultSampleText(code)
                                },
                                label = { Text(code.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    Text(
                        text = "03 · PAYMENT RAIL",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentRailType.savableRails.forEach { rail ->
                            FilterChip(
                                selected = selectedRail == rail,
                                onClick = { selectedRail = rail },
                                label = { Text(rail.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("pay_rail_${rail.name.lowercase()}")
                            )
                        }
                    }

                    if (corridorIssue != null) {
                        EditorialAsideBox(
                            title = "Corridor Compatibility Guardrail",
                            body = corridorIssue,
                            isWarning = true
                        )
                    }

                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { raw ->
                            amountInput = raw.filter { it.isDigit() || it == '.' }.take(12)
                        },
                        label = { Text("Amount (${selectedCurrency.name})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_amount_input")
                    )

                    OutlinedTextField(
                        value = descriptionInput,
                        onValueChange = { descriptionInput = it.take(120) },
                        label = { Text("Order / Subscription Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (selectedRail.isMobileMoney) {
                        OutlinedTextField(
                            value = simPhoneInput,
                            onValueChange = { simPhoneInput = it.take(24) },
                            label = { Text("Active ${selectedRail.displayName} SIM Number (MSISDN)") },
                            supportingText = {
                                Text("Your SIM PIN is never entered here—only on your handset's carrier USSD overlay.")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    val parsedMinor = parseAmountToMinor(amountInput, selectedCurrency)
                    val formattedDisplay = selectedCurrency.formatMinor(parsedMinor)

                    Button(
                        onClick = {
                            val sessionRef = "STRIPE-INT-${(1000..9999).random()}"
                            val challenge = "PAY:${selectedMerchant.name}:${selectedRail.name}:$formattedDisplay:$sessionRef"
                            onRequestPaymentAuthorization(
                                "Authorize ${selectedMerchant.displayName}",
                                "$formattedDisplay via ${selectedRail.displayName}",
                                challenge
                            ) { proofTag ->
                                if (selectedRail.isMobileMoney) {
                                    activeUssdSession = ActiveUssdSession(
                                        merchant = selectedMerchant,
                                        rail = selectedRail,
                                        currency = selectedCurrency,
                                        amountMinorUnits = parsedMinor,
                                        description = descriptionInput.ifBlank { selectedMerchant.displayName },
                                        billingCycle = if (selectedMerchant == MerchantContext.MPELEMBE_MEDIA) billingCycle else null,
                                        maskedPhone = simPhoneInput.ifBlank { "+260 96••• 4412" },
                                        stripeSessionRef = sessionRef,
                                        biometricProofTag = proofTag
                                    )
                                    ussdStepIndex = 0
                                    ussdTimeoutMode = false
                                } else {
                                    onRecordTransaction(
                                        selectedMerchant,
                                        selectedRail,
                                        selectedCurrency,
                                        parsedMinor,
                                        descriptionInput.ifBlank { selectedMerchant.displayName },
                                        TransactionStatus.SETTLED,
                                        sessionRef,
                                        null,
                                        proofTag,
                                        if (selectedMerchant == MerchantContext.MPELEMBE_MEDIA) billingCycle else null
                                    )
                                }
                            }
                        },
                        enabled = parsedMinor > 0 && corridorIssue == null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("authorize_pay_button"),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Icon(
                            imageVector = if (selectedRail.isMobileMoney) Icons.Default.SimCard else Icons.Default.Fingerprint,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (selectedRail.isMobileMoney) {
                                "Biometric Verify & Launch USSD Push ($formattedDisplay)"
                            } else {
                                "Biometric Authorize $formattedDisplay"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }

        // Section 03: Interactive USSD SIM Push Simulator / Active Session
        item {
            val previewRail = activeUssdSession?.rail
                ?: if (selectedRail.isMobileMoney) selectedRail else PaymentRailType.MTN_MOMO
            val previewCurrency = activeUssdSession?.currency
                ?: if (selectedCurrency == CurrencyCode.USD) CurrencyCode.ZMW else selectedCurrency
            val previewMerchant = activeUssdSession?.merchant ?: selectedMerchant
            val previewAmount = activeUssdSession?.let { it.currency.formatMinor(it.amountMinorUnits) }
                ?: previewCurrency.formatMinor(previewCurrency.sampleCheckoutMinor)
            val previewPhone = activeUssdSession?.maskedPhone ?: simPhoneInput
            val previewSessionRef = activeUssdSession?.stripeSessionRef ?: "STRIPE-INT-8841"

            val steps = PatronGuideCatalog.buildUssdSteps(
                carrier = previewRail,
                merchant = previewMerchant,
                currency = previewCurrency,
                amountDisplay = previewAmount,
                maskedPhone = previewPhone,
                sessionRef = previewSessionRef,
                simulateTimeout = ussdTimeoutMode
            )
            val currentStep = steps[ussdStepIndex.coerceIn(0, steps.lastIndex)]

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IndexSectionHeader(
                    indexNumber = "03",
                    categoryMeta = "MOBILE MONEY USSD SIM PUSH",
                    title = if (activeUssdSession != null) {
                        "Active ${previewRail.displayName} SIM Push Session"
                    } else {
                        "Step through the MTN MoMo & Airtel Money USSD push flow"
                    },
                    lede = "Stripe dispatches a carrier SIM Toolkit overlay directly to your handset so your PIN never touches the app or browser."
                )

                // Normal vs Timeout mode switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !ussdTimeoutMode,
                        onClick = { ussdTimeoutMode = false },
                        label = { Text("Normal Push") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("ussd_mode_normal")
                    )
                    FilterChip(
                        selected = ussdTimeoutMode,
                        onClick = { ussdTimeoutMode = true },
                        label = { Text("Simulate Timeout") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("ussd_mode_timeout")
                    )
                }

                // 5 Step Tabs
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    steps.forEach { step ->
                        FilterChip(
                            selected = step.stepIndex == ussdStepIndex,
                            onClick = { ussdStepIndex = step.stepIndex },
                            label = {
                                Text(
                                    text = "0${step.stepIndex + 1} ${step.shortTitle}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                // Authentic Handset SIM Toolkit Terminal Preview
                UssdHandsetTerminal(
                    networkLabel = if (previewRail == PaymentRailType.MTN_MOMO) "MTN SIM 1 · 4G/STK" else "AIRTEL SIM 1 · 4G/STK",
                    timerLabel = currentStep.timerLabel,
                    carrierBadge = previewRail.displayName,
                    screenText = currentStep.handsetScreen,
                    inputLine = currentStep.handsetInput,
                    currencyTag = previewCurrency.name
                )

                // Step Explanation + Controls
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
                            text = currentStep.heading,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = currentStep.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        EditorialAsideBox(
                            title = "Patron Check",
                            body = currentStep.patronTip,
                            isWarning = ussdTimeoutMode
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            OutlinedButton(
                                onClick = { if (ussdStepIndex > 0) ussdStepIndex-- },
                                enabled = ussdStepIndex > 0
                            ) {
                                Text("Previous")
                            }
                            Button(
                                onClick = { if (ussdStepIndex < 4) ussdStepIndex++ },
                                enabled = ussdStepIndex < 4
                            ) {
                                Text("Next Step")
                            }
                        }

                        // Action buttons when an active biometric-authorized USSD session is underway
                        val session = activeUssdSession
                        if (session != null && ussdStepIndex == 4) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!ussdTimeoutMode) {
                                    Button(
                                        onClick = {
                                            val carrierRef = "MM-${(202600..202699).random()}-${(100..999).random()}"
                                            onRecordTransaction(
                                                session.merchant,
                                                session.rail,
                                                session.currency,
                                                session.amountMinorUnits,
                                                session.description,
                                                TransactionStatus.SETTLED,
                                                session.stripeSessionRef,
                                                carrierRef,
                                                session.biometricProofTag,
                                                session.billingCycle
                                            )
                                            activeUssdSession = null
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("confirm_ussd_settled_button")
                                    ) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text("Confirm Carrier SMS & Settle")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            onRecordTransaction(
                                                session.merchant,
                                                session.rail,
                                                session.currency,
                                                session.amountMinorUnits,
                                                session.description,
                                                TransactionStatus.PENDING_WEBHOOK,
                                                session.stripeSessionRef,
                                                null,
                                                session.biometricProofTag,
                                                session.billingCycle
                                            )
                                            activeUssdSession = null
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Log Pending Webhook (Awaiting Callback)")
                                    }
                                } else {
                                    Button(
                                        onClick = {
                                            onRecordTransaction(
                                                session.merchant,
                                                session.rail,
                                                session.currency,
                                                session.amountMinorUnits,
                                                session.description,
                                                TransactionStatus.FAILED_TIMEOUT,
                                                session.stripeSessionRef,
                                                null,
                                                session.biometricProofTag,
                                                session.billingCycle
                                            )
                                            onOpenRecoveryForTimeout(
                                                session.merchant,
                                                session.rail,
                                                session.currency,
                                                session.stripeSessionRef,
                                                session.currency.formatMinor(session.amountMinorUnits)
                                            )
                                            activeUssdSession = null
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Log Timeout & Open Recovery Playbook")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 04: Pre-Checkout Readiness Checklist
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IndexSectionHeader(
                    indexNumber = "04",
                    categoryMeta = "CARDS, WALLETS & READINESS",
                    title = "Confirm before clicking Pay",
                    lede = "Verify bank 3DS2 toggles, express device wallet browsers, and SIM Toolkit signal before authorizing."
                )

                val total = PatronGuideCatalog.readinessChecklist.size
                val done = checkedReadinessIds.size
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$done of $total verified" + if (done == total) " — Ready to pay" else "",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.secondary
                            )
                            StatusTagChip(
                                text = if (done == total) "READY" else "CHECKLIST",
                                tone = if (done == total) TagTone.POSITIVE else TagTone.INFO
                            )
                        }
                        LinearProgressIndicator(
                            progress = { done.toFloat() / total.toFloat() },
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )

                        PatronGuideCatalog.readinessChecklist.forEach { item ->
                            val isChecked = item.id in checkedReadinessIds
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { onToggleReadiness(item.id) }
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(top = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = item.detail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

private fun defaultSampleText(currency: CurrencyCode): String {
    return if (currency.minorFactor == 1) {
        currency.sampleCheckoutMinor.toString()
    } else {
        String.format(Locale.US, "%.2f", currency.sampleCheckoutMinor.toDouble() / currency.minorFactor)
    }
}

private fun parseAmountToMinor(raw: String, currency: CurrencyCode): Long {
    val value = raw.toDoubleOrNull() ?: return 0L
    if (value <= 0.0) return 0L
    return (value * currency.minorFactor).toLong().coerceAtMost(1_000_000_000L)
}
