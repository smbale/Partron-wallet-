package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CurrencyCode
import com.example.data.MerchantContext
import com.example.data.PatronGuideCatalog
import com.example.data.PaymentRailType
import com.example.data.RecoverySymptom
import com.example.data.RecoveryTicket
import com.example.ui.RecoveryPrefill
import com.example.ui.UiState
import com.example.ui.components.DossierHeaderBar
import com.example.ui.components.EditorialAsideBox
import com.example.ui.components.IndexSectionHeader
import com.example.ui.components.StatusTagChip
import com.example.ui.components.TagTone
import com.example.ui.theme.JetBrainsMonoFamily

@Composable
fun RecoveryAndGuideScreen(
    recoveryPrefill: RecoveryPrefill?,
    recoveryTicketsState: UiState<List<RecoveryTicket>>,
    onClearPrefill: () -> Unit,
    onSaveRecoveryTicket: (
        symptom: RecoverySymptom,
        merchant: MerchantContext,
        rail: PaymentRailType,
        currency: CurrencyCode,
        sessionRef: String,
        carrierSmsRef: String?,
        escalationBody: String
    ) -> Unit,
    onResolveTicket: (String) -> Unit,
    onCopiedNotice: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboard = LocalClipboardManager.current
    var selectedSymptom by remember { mutableStateOf(recoveryPrefill?.symptom ?: RecoverySymptom.NO_PROMPT) }

    LaunchedEffect(recoveryPrefill) {
        if (recoveryPrefill != null) {
            selectedSymptom = recoveryPrefill.symptom
        }
    }

    val protocol = PatronGuideCatalog.recoveryProtocols[selectedSymptom]
        ?: PatronGuideCatalog.recoveryProtocols.values.first()

    val filledTemplate = remember(selectedSymptom, recoveryPrefill) {
        if (recoveryPrefill != null && recoveryPrefill.symptom == selectedSymptom) {
            buildString {
                if (selectedSymptom == RecoverySymptom.DEBITED_PENDING) {
                    appendLine("URGENT — DEBITED BUT UNCONFIRMED")
                }
                appendLine("Merchant: ${recoveryPrefill.merchant.displayName}")
                appendLine("Stripe Session ID: ${recoveryPrefill.sessionRef}")
                appendLine("Rail & Currency: ${recoveryPrefill.rail.displayName} — ${recoveryPrefill.currency.name}")
                appendLine("Amount: ${recoveryPrefill.amountDisplay}")
                if (!recoveryPrefill.carrierSmsRef.isNullOrBlank()) {
                    appendLine("Carrier SMS Transaction ID: ${recoveryPrefill.carrierSmsRef}")
                }
                append("Issue: ${protocol.title}")
            }
        } else {
            protocol.defaultTemplate
        }
    }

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
                    pillText = "RECOVERY DESK",
                    leftMeta = "DIAGNOSTIC PLAYBOOK & SCHEDULES",
                    rightMeta = "SEC 05 · 06"
                )
                IndexSectionHeader(
                    indexNumber = "05",
                    categoryMeta = "FAILED-PROMPT RECOVERY",
                    title = "Diagnose failed prompts without risking double charges",
                    lede = "Select what happened during checkout to follow the exact recovery sequence and copy or log a support escalation ticket."
                )
            }
        }

        item {
            EditorialAsideBox(
                title = "Critical Rule Before Retrying",
                body = "If your phone shows an SMS debit from MTN MoMo or Airtel Money—or a pending bank alert—while checkout still says Processing or Failed, do not submit a second payment immediately. Wait through [RECONCILIATION WINDOW PLACEHOLDER: e.g., 5–15 minutes] for the carrier webhook to settle, then escalate using the SMS reference ID below.",
                isWarning = true
            )
        }

        // Symptom Selector Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RecoverySymptom.entries.forEach { symptom ->
                    val isSelected = symptom == selectedSymptom
                    Surface(
                        onClick = {
                            selectedSymptom = symptom
                            if (recoveryPrefill != null && recoveryPrefill.symptom != symptom) {
                                onClearPrefill()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("recovery_symptom_${symptom.key.lowercase()}"),
                        shape = MaterialTheme.shapes.small,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Text(
                            text = symptom.shortTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }

        // Active Recovery Detail Panel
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
                        text = protocol.kicker,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = protocol.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Likely Cause: ${protocol.likelyCause}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "DO THIS NOW",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        protocol.steps.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    EditorialAsideBox(
                        title = "Avoid This",
                        body = protocol.avoidThis
                    )

                    Text(
                        text = "SUPPORT ESCALATION TEMPLATE",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Text(
                        text = filledTemplate,
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(filledTemplate))
                                onCopiedNotice("Escalation template copied to clipboard.")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_escalation_button")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy Note")
                        }
                        Button(
                            onClick = {
                                onSaveRecoveryTicket(
                                    selectedSymptom,
                                    recoveryPrefill?.merchant ?: MerchantContext.ELEGANCE_POSSESSIONS,
                                    recoveryPrefill?.rail ?: PaymentRailType.MTN_MOMO,
                                    recoveryPrefill?.currency ?: CurrencyCode.ZMW,
                                    recoveryPrefill?.sessionRef ?: "STRIPE-ESC-${(1000..9999).random()}",
                                    recoveryPrefill?.carrierSmsRef,
                                    filledTemplate
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_recovery_ticket_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save Ticket")
                        }
                    }
                }
            }
        }

        // Saved Recovery Tickets
        if (recoveryTicketsState is UiState.Success && recoveryTicketsState.data.isNotEmpty()) {
            item {
                Text(
                    text = "LOGGED ESCALATION TICKETS",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            items(recoveryTicketsState.data, key = { it.id }) { ticket ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${ticket.sessionRef} · ${ticket.currency}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            StatusTagChip(
                                text = ticket.status,
                                tone = if (ticket.status == "RESOLVED") TagTone.POSITIVE else TagTone.WARNING
                            )
                        }
                        Text(
                            text = RecoverySymptom.fromRaw(ticket.symptomKey).shortTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ticket.status == "OPEN") {
                            TextButton(
                                onClick = { onResolveTicket(ticket.id) },
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mark Resolved")
                            }
                        }
                    }
                }
            }
        }

        // Section 06: Fees, Limits & Support Desks
        item {
            IndexSectionHeader(
                indexNumber = "06",
                categoryMeta = "FEES, LIMITS & SUPPORT",
                title = "Fee schedules, limits, and patron support desks",
                lede = "Structured placeholders ready to be populated with finalized merchant and carrier commercial terms."
            )
        }

        // Fee Schedules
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
                        text = "FEE SCHEDULE PLACEHOLDERS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    PatronGuideCatalog.feeSchedules.forEachIndexed { idx, row ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(row.railLabel, style = MaterialTheme.typography.titleSmall)
                            Text("Elegance Checkout: ${row.eleganceFee}", style = MaterialTheme.typography.bodySmall)
                            Text("Mpelembe Subscription: ${row.mpelembeFee}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                text = row.surchargeNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Currency Limits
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
                        text = "TRANSACTION LIMITS BY CURRENCY",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                    PatronGuideCatalog.currencyLimits.forEachIndexed { idx, row ->
                        if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${row.currency.name} — ${row.currency.region}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                StatusTagChip(text = "MTN: ${row.mtnStatus}", tone = TagTone.INFO)
                            }
                            Text(
                                text = "Airtel Money: ${row.airtelStatus} · ${row.minPlaceholder} · ${row.maxCardPlaceholder}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = row.mobileMoneyCapPlaceholder,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }
        }

        // Support Desks
        items(PatronGuideCatalog.supportDesks, key = { it.title }) { desk ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = desk.kicker,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = desk.title,
                        style = MaterialTheme.typography.titleLarge
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Email: ${desk.emailPlaceholder}", style = MaterialTheme.typography.bodySmall)
                    Text("Phone / WhatsApp: ${desk.phonePlaceholder}", style = MaterialTheme.typography.bodySmall)
                    Text("Hours: ${desk.hoursPlaceholder}", style = MaterialTheme.typography.bodySmall)
                    Text("Response SLA: ${desk.slaPlaceholder}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
