package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CurrencyCode(val label: String, val region: String, val minorFactor: Int, val sampleCheckoutMinor: Long) {
    ZMW("ZMW", "Zambian Kwacha", 100, 25000L),
    KES("KES", "Kenyan Shilling", 100, 180000L),
    UGX("UGX", "Ugandan Shilling", 1, 45000L),
    GHS("GHS", "Ghanaian Cedi", 100, 18500L),
    USD("USD", "US Dollar (Global)", 100, 2400L);

    fun formatMinor(minorUnits: Long): String {
        return if (minorFactor == 1) {
            "$name %,d".format(minorUnits)
        } else {
            val whole = minorUnits / minorFactor
            val frac = minorUnits % minorFactor
            "$name %,d.%02d".format(whole, frac)
        }
    }

    companion object {
        fun fromRaw(raw: String): CurrencyCode =
            entries.firstOrNull { it.name == raw } ?: ZMW
    }
}

enum class MerchantContext(val displayName: String, val flowType: String, val tagline: String) {
    ELEGANCE_POSSESSIONS(
        displayName = "Elegance Possessions",
        flowType = "ONE_TIME_CHECKOUT",
        tagline = "One-Time Retail Checkout"
    ),
    MPELEMBE_MEDIA(
        displayName = "Mpelembe Media",
        flowType = "SUBSCRIPTION_BILLING",
        tagline = "Recurring Subscription Billing"
    );

    companion object {
        fun fromRaw(raw: String): MerchantContext =
            entries.firstOrNull { it.name == raw } ?: ELEGANCE_POSSESSIONS
    }
}

enum class PaymentRailType(
    val displayName: String,
    val categoryLabel: String,
    val isMobileMoney: Boolean,
    val autoRenewalReady: Boolean,
    val supportedCurrencies: Set<CurrencyCode>
) {
    STRIPE(
        displayName = "Stripe Gateway",
        categoryLabel = "Core Payment Orchestrator",
        isMobileMoney = false,
        autoRenewalReady = true,
        supportedCurrencies = CurrencyCode.entries.toSet()
    ),
    VISA(
        displayName = "Visa",
        categoryLabel = "Card Rail (Credit / Debit / Prepaid)",
        isMobileMoney = false,
        autoRenewalReady = true,
        supportedCurrencies = CurrencyCode.entries.toSet()
    ),
    MASTERCARD(
        displayName = "Mastercard",
        categoryLabel = "Card Rail (Credit / Debit / Prepaid)",
        isMobileMoney = false,
        autoRenewalReady = true,
        supportedCurrencies = CurrencyCode.entries.toSet()
    ),
    APPLE_PAY(
        displayName = "Apple Pay",
        categoryLabel = "Device Wallet (Safari / iOS / macOS)",
        isMobileMoney = false,
        autoRenewalReady = true,
        supportedCurrencies = CurrencyCode.entries.toSet()
    ),
    GOOGLE_PAY(
        displayName = "Google Pay",
        categoryLabel = "Device Wallet (Chrome / Android)",
        isMobileMoney = false,
        autoRenewalReady = true,
        supportedCurrencies = CurrencyCode.entries.toSet()
    ),
    MTN_MOMO(
        displayName = "MTN MoMo",
        categoryLabel = "Mobile Money (USSD SIM Push)",
        isMobileMoney = true,
        autoRenewalReady = false,
        supportedCurrencies = setOf(CurrencyCode.ZMW, CurrencyCode.UGX, CurrencyCode.GHS)
    ),
    AIRTEL_MONEY(
        displayName = "Airtel Money",
        categoryLabel = "Mobile Money (USSD SIM Push)",
        isMobileMoney = true,
        autoRenewalReady = false,
        supportedCurrencies = setOf(CurrencyCode.ZMW, CurrencyCode.KES, CurrencyCode.UGX, CurrencyCode.GHS)
    );

    companion object {
        val savableRails: List<PaymentRailType> = listOf(
            VISA, MASTERCARD, GOOGLE_PAY, APPLE_PAY, MTN_MOMO, AIRTEL_MONEY
        )

        fun fromRaw(raw: String): PaymentRailType =
            entries.firstOrNull { it.name == raw } ?: VISA
    }
}

enum class TransactionStatus(val label: String) {
    SETTLED("Settled"),
    PENDING_WEBHOOK("Pending Webhook"),
    FAILED_TIMEOUT("Timed Out / Failed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): TransactionStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_WEBHOOK
    }
}

enum class SubscriptionStatus(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String): SubscriptionStatus =
            entries.firstOrNull { it.name == raw } ?: ACTIVE
    }
}

enum class RecoverySymptom(val key: String, val shortTitle: String) {
    NO_PROMPT("NO_PROMPT", "1. No USSD SIM push prompt appeared on my phone"),
    TIMEOUT("TIMEOUT", "2. USSD prompt timed out or was accidentally dismissed"),
    DEBITED_PENDING("DEBITED_PENDING", "3. Money was deducted, but checkout still shows Pending or Failed"),
    CARD_DECLINED("CARD_DECLINED", "4. Visa / Mastercard or 3D Secure check was declined"),
    WALLET_MISSING("WALLET_MISSING", "5. Apple Pay or Google Pay button did not appear or failed");

    companion object {
        fun fromRaw(raw: String): RecoverySymptom =
            entries.firstOrNull { it.key == raw } ?: NO_PROMPT
    }
}

@Keep
@IgnoreExtraProperties
data class WalletProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val preferredCurrency: String = CurrencyCode.ZMW.name,
    val biometricEnrolledOnDevice: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPaymentMethod(
    @DocumentId val id: String = "",
    val userId: String = "",
    val railType: String = PaymentRailType.VISA.name,
    val label: String = "",
    val currency: String = CurrencyCode.ZMW.name,
    val maskedIdentifier: String = "",
    val defaultRail: Boolean = false,
    val autoRenewalCapable: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val merchant: String = MerchantContext.ELEGANCE_POSSESSIONS.name,
    val flowType: String = MerchantContext.ELEGANCE_POSSESSIONS.flowType,
    val railType: String = PaymentRailType.VISA.name,
    val currency: String = CurrencyCode.ZMW.name,
    val amountMinorUnits: Long = 0L,
    val amountDisplay: String = "",
    val description: String = "",
    val status: String = TransactionStatus.SETTLED.name,
    val stripeSessionRef: String = "",
    val carrierTxnRef: String? = null,
    val biometricProofTag: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PatronSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val merchant: String = MerchantContext.MPELEMBE_MEDIA.name,
    val planName: String = "",
    val billingCycle: String = "MONTHLY",
    val currency: String = CurrencyCode.ZMW.name,
    val amountDisplay: String = "",
    val railType: String = PaymentRailType.VISA.name,
    val renewalMode: String = "AUTO_TOKENIZED",
    val status: String = SubscriptionStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecoveryTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val symptomKey: String = RecoverySymptom.NO_PROMPT.key,
    val merchant: String = MerchantContext.ELEGANCE_POSSESSIONS.name,
    val railType: String = PaymentRailType.MTN_MOMO.name,
    val currency: String = CurrencyCode.ZMW.name,
    val sessionRef: String = "",
    val carrierSmsRef: String? = null,
    val escalationBody: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
