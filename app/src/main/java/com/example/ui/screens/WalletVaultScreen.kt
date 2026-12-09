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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import com.example.data.PatronGuideCatalog
import com.example.data.PaymentRailType
import com.example.data.RailGuideSpec
import com.example.data.SavedPaymentMethod
import com.example.data.TransactionStatus
import com.example.data.WalletProfile
import com.example.data.WalletTransaction
import com.example.ui.UiState
import com.example.ui.components.DossierHeaderBar
import com.example.ui.components.EditorialAsideBox
import com.example.ui.components.GatewayArchitectureSchematic
import com.example.ui.components.IndexSectionHeader
import com.example.ui.components.KpiFigureCard
import com.example.ui.components.StatusTagChip
import com.example.ui.components.TagTone

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalletVaultScreen(
    profileState: UiState<WalletProfile?>,
    paymentMethodsState: UiState<List<SavedPaymentMethod>>,
    transactionsState: UiState<List<WalletTransaction>>,
    lastProofTag: String?,
    onSelectPreferredCurrency: (CurrencyCode) -> Unit,
    onRequestBiometricAction: (title: String, subtitle: String, payload: String, onVerified: (String) -> Unit) -> Unit,
    onAddPaymentMethod: (PaymentRailType, String, CurrencyCode, String, Boolean, String) -> Unit,
    onSetDefaultMethod: (String) -> Unit,
    onDeleteMethod: (String, String) -> Unit,
    onLockVault: () -> Unit,
    onNavigateToPay: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var explorerMerchantFilter by remember { mutableStateOf<MerchantContext?>(null) } // null = All
    var explorerCurrencyFilter by remember { mutableStateOf<CurrencyCode?>(null) } // null = ALL

    val activeCurrency = (profileState as? UiState.Success)?.data?.preferredCurrency
        ?.let { CurrencyCode.fromRaw(it) } ?: CurrencyCode.ZMW
    val savedMethods = (paymentMethodsState as? UiState.Success)?.data.orEmpty()
    val settledCount = (transactionsState as? UiState.Success)?.data
        ?.count { it.status == TransactionStatus.SETTLED.name } ?: 0

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 840.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DossierHeaderBar(
                    pillText = "PATRON VAULT",
                    leftMeta = "ELEGANCE POSSESSIONS · MPELEMBE MEDIA",
                    rightMeta = activeCurrency.name
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wallet Details & Rails",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Biometric-protected Stripe gateway hub across 5 currencies and 7 integrated rails.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = onLockVault,
                        modifier = Modifier.testTag("header_lock_vault_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "Lock biometric vault",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (!lastProofTag.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fingerprint,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "SESSION PROOF: $lastProofTag",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Preferred Billing Currency Bar
        item {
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
                    Text(
                        text = "PREFERRED BILLING CURRENCY",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CurrencyCode.entries.forEach { code ->
                            FilterChip(
                                selected = code == activeCurrency,
                                onClick = { onSelectPreferredCurrency(code) },
                                label = {
                                    Text(
                                        text = code.name,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("preferred_currency_${code.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiFigureCard(
                        kicker = "Supported Currencies",
                        value = "05",
                        note = "ZMW · KES · UGX · GHS · USD",
                        modifier = Modifier.weight(1f)
                    )
                    KpiFigureCard(
                        kicker = "Integrated Rails",
                        value = "07",
                        note = "Stripe, Cards, Wallets, USSD",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiFigureCard(
                        kicker = "Saved Rails",
                        value = "%02d".format(savedMethods.size),
                        note = "Masked vault credentials",
                        modifier = Modifier.weight(1f)
                    )
                    KpiFigureCard(
                        kicker = "Settled Txns",
                        value = "%02d".format(settledCount),
                        note = "Biometric-signed receipts",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Saved Payment Rails Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MY SAVED PAYMENT RAILS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Tokenized cards, device wallets & SIM numbers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAddDialog = true },
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.testTag("add_payment_rail_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Add Rail")
                }
            }
        }

        when (paymentMethodsState) {
            is UiState.Loading -> {
                item {
                    BoxLoadingCard("Loading encrypted wallet rails...")
                }
            }
            is UiState.Error -> {
                item {
                    EditorialAsideBox(
                        title = "Sync Warning",
                        body = paymentMethodsState.message,
                        isWarning = true
                    )
                }
            }
            is UiState.Success -> {
                if (paymentMethodsState.data.isEmpty()) {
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
                                Text(
                                    text = "No saved payment rails yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Save a masked Visa/Mastercard, Apple/Google Pay preference, or MTN MoMo / Airtel Money SIM number to streamline Elegance Possessions checkouts and Mpelembe Media renewals.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { showAddDialog = true },
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text("Add First Rail")
                                    }
                                    Button(
                                        onClick = onNavigateToPay,
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text("Start Checkout")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(paymentMethodsState.data, key = { it.id }) { method ->
                        SavedMethodCard(
                            method = method,
                            onSetDefault = { onSetDefaultMethod(method.id) },
                            onDelete = {
                                onRequestBiometricAction(
                                    "Remove Payment Rail",
                                    "Confirm removing ${method.label}",
                                    "DELETE_RAIL:${method.id}"
                                ) { proof ->
                                    onDeleteMethod(method.id, proof)
                                }
                            }
                        )
                    }
                }
            }
        }

        // Section 01: Gateway Architecture
        item {
            IndexSectionHeader(
                indexNumber = "01",
                categoryMeta = "GATEWAY ARCHITECTURE",
                title = "Stripe routes checkouts and subscriptions across two rail families",
                lede = "Unified session creation, 3DS2 fraud screening, and async carrier webhook confirmation."
            )
        }

        item {
            GatewayArchitectureSchematic()
        }

        item {
            EditorialAsideBox(
                title = "Key Difference Between Merchants",
                body = "Elegance Possessions processes single-order retail checkouts. Mpelembe Media manages recurring subscriptions—Visa, Mastercard, Apple Pay, and Google Pay store Stripe-encrypted renewal tokens, while MTN MoMo and Airtel Money use fresh USSD SIM pushes per cycle unless a carrier mandate is enabled."
            )
        }

        // Section 02: Currencies & Rails Compatibility Explorer
        item {
            IndexSectionHeader(
                indexNumber = "02",
                categoryMeta = "CURRENCIES & PAYMENT RAILS",
                title = "Interactive compatibility matrix",
                lede = "Filter by merchant context and billing currency to verify authorization and auto-renewal support."
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "MERCHANT CONTEXT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = explorerMerchantFilter == null,
                            onClick = { explorerMerchantFilter = null },
                            label = { Text("All Contexts") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                        MerchantContext.entries.forEach { merchant ->
                            FilterChip(
                                selected = explorerMerchantFilter == merchant,
                                onClick = { explorerMerchantFilter = merchant },
                                label = { Text(merchant.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }

                    Text(
                        text = "BILLING CURRENCY FILTER",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = explorerCurrencyFilter == null,
                            onClick = { explorerCurrencyFilter = null },
                            label = { Text("ALL") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                        CurrencyCode.entries.forEach { curr ->
                            FilterChip(
                                selected = explorerCurrencyFilter == curr,
                                onClick = { explorerCurrencyFilter = curr },
                                label = { Text(curr.name) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        items(PatronGuideCatalog.railSpecs, key = { it.rail.name }) { spec ->
            RailCompatibilityCard(
                spec = spec,
                merchantFilter = explorerMerchantFilter,
                currencyFilter = explorerCurrencyFilter
            )
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    if (showAddDialog) {
        AddPaymentMethodDialog(
            initialCurrency = activeCurrency,
            onDismiss = { showAddDialog = false },
            onSubmit = { rail, label, currency, maskedId, isDefault ->
                showAddDialog = false
                onRequestBiometricAction(
                    "Save Payment Rail to Vault",
                    "Authorize adding ${rail.displayName} ($maskedId)",
                    "ADD_RAIL:${rail.name}:${currency.name}"
                ) { proof ->
                    onAddPaymentMethod(rail, label, currency, maskedId, isDefault, proof)
                }
            }
        )
    }
}

@Composable
private fun BoxLoadingCard(label: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun SavedMethodCard(
    method: SavedPaymentMethod,
    onSetDefault: () -> Unit,
    onDelete: () -> Unit
) {
    val rail = PaymentRailType.fromRaw(method.railType)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (method.defaultRail) 1.5.dp else 1.dp,
            color = if (method.defaultRail) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (rail.isMobileMoney) Icons.Default.PhoneAndroid else Icons.Default.CreditCard,
                        contentDescription = rail.displayName,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Column {
                        Text(
                            text = method.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${rail.displayName} · ${method.maskedIdentifier}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusTagChip(text = method.currency, tone = TagTone.INFO)
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_rail_${method.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Remove ${method.label}",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusTagChip(
                    text = if (method.autoRenewalCapable) "AUTO-RENEWAL READY" else "USSD SIM PUSH",
                    tone = if (method.autoRenewalCapable) TagTone.POSITIVE else TagTone.WARNING
                )

                if (method.defaultRail) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Default rail",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "DEFAULT",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                } else {
                    TextButton(onClick = onSetDefault) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Set Default")
                    }
                }
            }
        }
    }
}

@Composable
private fun RailCompatibilityCard(
    spec: RailGuideSpec,
    merchantFilter: MerchantContext?,
    currencyFilter: CurrencyCode?
) {
    val supportsCurrency = currencyFilter == null || currencyFilter in spec.rail.supportedCurrencies
    val (badgeLabel, badgeTone) = when {
        !supportsCurrency && currencyFilter == CurrencyCode.USD -> "Local FX Only" to TagTone.WARNING
        !supportsCurrency -> "Check Corridor" to TagTone.WARNING
        merchantFilter == MerchantContext.MPELEMBE_MEDIA && spec.rail.isMobileMoney ->
            "Push / Mandate" to TagTone.INFO
        spec.rail == PaymentRailType.AIRTEL_MONEY && currencyFilter == CurrencyCode.GHS ->
            "Corridor Check" to TagTone.INFO
        else -> "Available" to TagTone.POSITIVE
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (supportsCurrency) 1f else 0.72f),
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
                        text = spec.rail.displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = spec.rail.categoryLabel.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                StatusTagChip(text = badgeLabel, tone = badgeTone)
            }

            Text(
                text = spec.note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            MetaRow(
                label = "Currencies",
                value = spec.rail.supportedCurrencies.joinToString(" · ") { it.name }
            )
            MetaRow(
                label = if (merchantFilter == MerchantContext.ELEGANCE_POSSESSIONS) "Checkout" else "Subscription",
                value = if (merchantFilter == MerchantContext.ELEGANCE_POSSESSIONS) spec.eleganceSupport else spec.mpelembeSupport
            )
            MetaRow(label = "Authorization", value = spec.authMethod)
        }
    }
}

@Composable
private fun MetaRow(label: String, value: String) {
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddPaymentMethodDialog(
    initialCurrency: CurrencyCode,
    onDismiss: () -> Unit,
    onSubmit: (PaymentRailType, String, CurrencyCode, String, Boolean) -> Unit
) {
    var selectedRail by remember { mutableStateOf(PaymentRailType.MTN_MOMO) }
    var selectedCurrency by remember { mutableStateOf(initialCurrency) }
    var label by remember { mutableStateOf("MTN MoMo Primary") }
    var identifierInput by remember { mutableStateOf("") }
    var setAsDefault by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Payment Rail",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Only masked display metadata is saved (last 4 digits or masked SIM number). Never enter full card numbers, CVVs, or mobile money PINs.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "RAIL TYPE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentRailType.savableRails.forEach { rail ->
                        FilterChip(
                            selected = selectedRail == rail,
                            onClick = {
                                selectedRail = rail
                                label = when (rail) {
                                    PaymentRailType.MTN_MOMO -> "MTN MoMo Wallet"
                                    PaymentRailType.AIRTEL_MONEY -> "Airtel Money SIM"
                                    PaymentRailType.VISA -> "Visa Personal"
                                    PaymentRailType.MASTERCARD -> "Mastercard Debit"
                                    PaymentRailType.GOOGLE_PAY -> "Google Pay Android"
                                    PaymentRailType.APPLE_PAY -> "Apple Pay Safari"
                                    PaymentRailType.STRIPE -> "Stripe"
                                }
                                validationError = null
                            },
                            label = { Text(rail.displayName) }
                        )
                    }
                }

                Text(
                    text = "CURRENCY",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CurrencyCode.entries.forEach { curr ->
                        FilterChip(
                            selected = selectedCurrency == curr,
                            onClick = { selectedCurrency = curr },
                            label = { Text(curr.name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(60); validationError = null },
                    label = { Text("Nickname") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = identifierInput,
                    onValueChange = { identifierInput = it.take(24); validationError = null },
                    label = {
                        Text(
                            when {
                                selectedRail.isMobileMoney -> "Registered SIM Number (e.g. +260 96••• 4412)"
                                selectedRail == PaymentRailType.APPLE_PAY || selectedRail == PaymentRailType.GOOGLE_PAY -> "Wallet Email / Device Tag"
                                else -> "Last 4 Digits Only (e.g. 4242)"
                            }
                        )
                    },
                    singleLine = true,
                    isError = validationError != null,
                    supportingText = {
                        if (validationError != null) {
                            Text(validationError!!)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Set as default rail", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = setAsDefault, onCheckedChange = { setAsDefault = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmedLabel = label.trim()
                    val trimmedId = identifierInput.trim()
                    if (trimmedLabel.length < 2) {
                        validationError = "Enter a label of at least 2 characters."
                        return@Button
                    }
                    val masked = when {
                        selectedRail == PaymentRailType.VISA || selectedRail == PaymentRailType.MASTERCARD -> {
                            val digits = trimmedId.filter { it.isDigit() }
                            if (digits.length != 4) {
                                validationError = "Enter exactly the last 4 digits (never the full card number)."
                                return@Button
                            }
                            "•••• $digits"
                        }
                        selectedRail.isMobileMoney -> {
                            if (trimmedId.length < 4) {
                                validationError = "Enter your registered mobile money number or last digits."
                                return@Button
                            }
                            if (trimmedId.length > 8 && !trimmedId.contains("•")) {
                                "${trimmedId.take(6)}•••${trimmedId.takeLast(3)}"
                            } else {
                                trimmedId
                            }
                        }
                        else -> trimmedId.ifBlank { "${selectedRail.displayName} Device" }
                    }
                    onSubmit(selectedRail, trimmedLabel, selectedCurrency, masked, setAsDefault)
                },
                modifier = Modifier.testTag("confirm_add_rail_button")
            ) {
                Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Authorize & Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
