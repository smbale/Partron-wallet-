package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalWalletSemanticColors

enum class TagTone {
    POSITIVE, WARNING, INFO, ERROR, PLACEHOLDER, GOLD
}

@Composable
fun DossierHeaderBar(
    pillText: String,
    leftMeta: String,
    rightMeta: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalWalletSemanticColors.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = pillText.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = leftMeta.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (rightMeta.isNotBlank()) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = rightMeta.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        HorizontalDivider(thickness = 1.5.dp, color = semantic.sectionRule)
    }
}

@Composable
fun IndexSectionHeader(
    indexNumber: String,
    categoryMeta: String,
    title: String,
    lede: String? = null,
    rightMeta: String = "",
    modifier: Modifier = Modifier
) {
    val semantic = LocalWalletSemanticColors.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainer)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = indexNumber,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = categoryMeta.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (rightMeta.isNotBlank()) {
                Text(
                    text = rightMeta.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(thickness = 1.5.dp, color = semantic.sectionRule)
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        if (!lede.isNullOrBlank()) {
            Text(
                text = lede,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StatusTagChip(
    text: String,
    tone: TagTone,
    modifier: Modifier = Modifier
) {
    val semantic = LocalWalletSemanticColors.current
    val (bg, fg, border) = when (tone) {
        TagTone.POSITIVE -> Triple(semantic.positiveContainer, semantic.positive, null)
        TagTone.WARNING -> Triple(semantic.warningContainer, semantic.warning, null)
        TagTone.INFO -> Triple(semantic.infoContainer, semantic.info, null)
        TagTone.ERROR -> Triple(MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.error, null)
        TagTone.PLACEHOLDER -> Triple(semantic.warningContainer, semantic.warning, BorderStroke(1.dp, semantic.warning))
        TagTone.GOLD -> Triple(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer, null)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(3.dp),
        color = bg,
        border = border
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun KpiFigureCard(
    kicker: String,
    value: String,
    note: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = kicker.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EditorialAsideBox(
    title: String,
    body: String,
    isWarning: Boolean = false,
    modifier: Modifier = Modifier
) {
    val semantic = LocalWalletSemanticColors.current
    val bg = if (isWarning) semantic.warningContainer else MaterialTheme.colorScheme.surfaceContainer
    val ruleColor = if (isWarning) semantic.warning else semantic.sectionRule

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 6.dp, bottomEnd = 6.dp))
            .background(bg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .background(ruleColor)
        )
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isWarning) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = "Warning",
                        tint = semantic.warning,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isWarning) semantic.warning else MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun GatewayArchitectureSchematic(modifier: Modifier = Modifier) {
    val semantic = LocalWalletSemanticColors.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val outlineColor = MaterialTheme.colorScheme.outlineVariant

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, outlineColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Row 1: Two Merchant Flows
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SchematicNode(
                    kicker = "ONE-TIME CHECKOUT",
                    title = "Elegance Possessions",
                    subtitle = "Immediate cart capture",
                    containerColor = MaterialTheme.colorScheme.background,
                    borderColor = semantic.sectionRule,
                    kickerColor = secondaryColor,
                    modifier = Modifier.weight(1f)
                )
                SchematicNode(
                    kicker = "SUBSCRIPTIONS",
                    title = "Mpelembe Media",
                    subtitle = "Monthly / annual cycle",
                    containerColor = MaterialTheme.colorScheme.background,
                    borderColor = semantic.sectionRule,
                    kickerColor = secondaryColor,
                    modifier = Modifier.weight(1f)
                )
            }

            // Connector lines down to Stripe Hub
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                val leftX = size.width * 0.25f
                val rightX = size.width * 0.75f
                val centerX = size.width * 0.5f
                drawLine(secondaryColor, Offset(leftX, 0f), Offset(centerX, size.height), strokeWidth = 3f)
                drawLine(secondaryColor, Offset(rightX, 0f), Offset(centerX, size.height), strokeWidth = 3f)
                drawCircle(secondaryColor, radius = 6f, center = Offset(centerX, size.height - 2f))
            }

            // Row 2: Unified Stripe Gateway Hub + Biometric Shield
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = primaryColor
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
                        StatusTagChip(text = "GATEWAY HUB", tone = TagTone.GOLD)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fingerprint,
                                contentDescription = "Biometric Verified",
                                tint = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "BIOMETRIC SIGNED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primaryContainer
                            )
                        }
                    }
                    Text(
                        text = "Stripe Payment Gateway",
                        style = MaterialTheme.typography.titleLarge,
                        color = onPrimaryColor
                    )
                    Text(
                        text = "ZMW · KES · UGX · GHS · USD  |  Session intents, 3DS2 & webhooks",
                        style = MaterialTheme.typography.labelSmall,
                        color = onPrimaryColor.copy(alpha = 0.8f)
                    )
                }
            }

            // Connector lines splitting to two rail families
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(20.dp)
            ) {
                val leftX = size.width * 0.25f
                val rightX = size.width * 0.75f
                val centerX = size.width * 0.5f
                val dash = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                drawLine(secondaryColor, Offset(centerX, 0f), Offset(leftX, size.height), strokeWidth = 3f)
                drawLine(semantic.warning, Offset(centerX, 0f), Offset(rightX, size.height), strokeWidth = 3f, pathEffect = dash)
                drawCircle(secondaryColor, radius = 6f, center = Offset(leftX, size.height - 2f))
                drawCircle(semantic.warning, radius = 6f, center = Offset(rightX, size.height - 2f))
            }

            // Row 3: Two Rail Families
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SchematicNode(
                    kicker = "CARDS & WALLETS",
                    title = "Visa · Mastercard",
                    subtitle = "Apple Pay & Google Pay · Tokenized auto-renewal",
                    containerColor = semantic.infoContainer,
                    borderColor = semantic.info,
                    kickerColor = semantic.info,
                    modifier = Modifier.weight(1f)
                )
                SchematicNode(
                    kicker = "USSD SIM PUSH",
                    title = "MTN MoMo · Airtel",
                    subtitle = "Handset STK PIN approval & async webhook",
                    containerColor = semantic.warningContainer,
                    borderColor = semantic.warning,
                    kickerColor = semantic.warning,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "FIG 1.1 — Unified Stripe orchestration separating immediate card/wallet tokenization from carrier USSD SIM push settlement.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SchematicNode(
    kicker: String,
    title: String,
    subtitle: String,
    containerColor: Color,
    borderColor: Color,
    kickerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.2.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = kicker,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = kickerColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun UssdHandsetTerminal(
    networkLabel: String,
    timerLabel: String,
    carrierBadge: String,
    screenText: String,
    inputLine: String,
    currencyTag: String,
    modifier: Modifier = Modifier
) {
    val semantic = LocalWalletSemanticColors.current
    val gold = MaterialTheme.colorScheme.primaryContainer
    val onGold = MaterialTheme.colorScheme.onPrimaryContainer

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(semantic.terminalBackground)
            .border(1.5.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.large)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.SimCard,
                    contentDescription = "SIM Toolkit",
                    tint = gold,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = networkLabel,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    color = semantic.terminalMuted
                )
            }
            Text(
                text = timerLabel,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = gold
            )
        }

        HorizontalDivider(color = semantic.terminalMuted.copy(alpha = 0.25f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .background(Color(0xFF222428))
                .border(1.dp, semantic.terminalMuted.copy(alpha = 0.35f), MaterialTheme.shapes.small)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .background(gold)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = carrierBadge.uppercase(),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = onGold
                )
            }
            Text(
                text = screenText,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = semantic.terminalInk
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = inputLine,
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = gold
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.5.dp)
                        .background(gold)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "SIM security rule",
                    tint = semantic.terminalMuted,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "NEVER ENTER SIM PIN IN WEB/APP",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.sp,
                    color = semantic.terminalMuted
                )
            }
            Text(
                text = currencyTag,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = semantic.terminalInk
            )
        }
    }
}
