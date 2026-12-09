package com.example.data

data class RailGuideSpec(
    val rail: PaymentRailType,
    val eleganceSupport: String,
    val mpelembeSupport: String,
    val authMethod: String,
    val note: String
)

data class UssdPushStepContent(
    val stepIndex: Int,
    val shortTitle: String,
    val heading: String,
    val body: String,
    val patronTip: String,
    val timerLabel: String,
    val handsetScreen: String,
    val handsetInput: String
)

data class RecoveryProtocol(
    val symptom: RecoverySymptom,
    val kicker: String,
    val title: String,
    val likelyCause: String,
    val steps: List<String>,
    val avoidThis: String,
    val defaultTemplate: String
)

data class FeeScheduleRow(
    val railLabel: String,
    val eleganceFee: String,
    val mpelembeFee: String,
    val surchargeNote: String
)

data class CurrencyLimitRow(
    val currency: CurrencyCode,
    val mtnStatus: String,
    val airtelStatus: String,
    val minPlaceholder: String,
    val maxCardPlaceholder: String,
    val mobileMoneyCapPlaceholder: String
)

data class SupportDeskInfo(
    val kicker: String,
    val title: String,
    val emailPlaceholder: String,
    val phonePlaceholder: String,
    val hoursPlaceholder: String,
    val slaPlaceholder: String
)

data class ReadinessChecklistItem(
    val id: Int,
    val title: String,
    val detail: String
)

object PatronGuideCatalog {

    val railSpecs: List<RailGuideSpec> = listOf(
        RailGuideSpec(
            rail = PaymentRailType.STRIPE,
            eleganceSupport = "Supported",
            mpelembeSupport = "Auto-Billing Engine",
            authMethod = "Checkout Session + Webhooks",
            note = "Coordinates cards, Apple Pay, Google Pay, and reconciliation state across both merchants."
        ),
        RailGuideSpec(
            rail = PaymentRailType.VISA,
            eleganceSupport = "Supported",
            mpelembeSupport = "Auto-Renewal Ready",
            authMethod = "3D Secure 2 (OTP / App)",
            note = "Requires online and international e-commerce permissions enabled with your issuing bank."
        ),
        RailGuideSpec(
            rail = PaymentRailType.MASTERCARD,
            eleganceSupport = "Supported",
            mpelembeSupport = "Auto-Renewal Ready",
            authMethod = "3D Secure 2 (Identity Check)",
            note = "Supports tokenized recurring charges on Mpelembe Media and single checkouts on Elegance Possessions."
        ),
        RailGuideSpec(
            rail = PaymentRailType.APPLE_PAY,
            eleganceSupport = "Supported",
            mpelembeSupport = "Auto-Renewal Ready",
            authMethod = "Face ID / Touch ID",
            note = "Appears automatically in Safari when a supported Visa or Mastercard is provisioned in Apple Wallet."
        ),
        RailGuideSpec(
            rail = PaymentRailType.GOOGLE_PAY,
            eleganceSupport = "Supported",
            mpelembeSupport = "Auto-Renewal Ready",
            authMethod = "Device Biometric / PIN",
            note = "Appears in Chrome or Android checkout when a card is saved in your Google Wallet."
        ),
        RailGuideSpec(
            rail = PaymentRailType.MTN_MOMO,
            eleganceSupport = "Supported",
            mpelembeSupport = "Push Per Cycle / Mandate",
            authMethod = "Handset STK Push + MoMo PIN",
            note = "Available for ZMW, UGX, and GHS wallets. Not domestic for KES; USD routes via card or device wallet."
        ),
        RailGuideSpec(
            rail = PaymentRailType.AIRTEL_MONEY,
            eleganceSupport = "Supported",
            mpelembeSupport = "Push Per Cycle / Mandate",
            authMethod = "Handset STK Push + Airtel PIN",
            note = "Covers ZMW, KES, and UGX directly (GHS corridor dependent). USD routes via card or device wallet."
        )
    )

    val readinessChecklist: List<ReadinessChecklistItem> = listOf(
        ReadinessChecklistItem(
            id = 1,
            title = "Online & cross-border spend enabled",
            detail = "Your Visa or Mastercard allows e-commerce transactions in your chosen billing currency (ZMW, KES, UGX, GHS, or USD)."
        ),
        ReadinessChecklistItem(
            id = 2,
            title = "3D Secure channel reachable",
            detail = "You have access to your bank's mobile app or SMS OTP line to approve the 3DS2 challenge before it expires."
        ),
        ReadinessChecklistItem(
            id = 3,
            title = "Device wallet browser match",
            detail = "Use Safari for Apple Pay or Chrome/Android for Google Pay if you prefer biometric express checkout."
        ),
        ReadinessChecklistItem(
            id = 4,
            title = "Active SIM & signal (MoMo / Airtel Money)",
            detail = "The SIM registered to your mobile wallet is active in your phone with cellular signal and Do-Not-Disturb disabled for SIM Toolkit prompts."
        ),
        ReadinessChecklistItem(
            id = 5,
            title = "Balance covers total + fee buffer",
            detail = "Your wallet or card balance covers the checkout subtotal plus any applicable [FEE PLACEHOLDER]."
        )
    )

    fun buildUssdSteps(
        carrier: PaymentRailType,
        merchant: MerchantContext,
        currency: CurrencyCode,
        amountDisplay: String,
        maskedPhone: String,
        sessionRef: String,
        simulateTimeout: Boolean
    ): List<UssdPushStepContent> {
        val carrierLabel = carrier.displayName
        val purpose = if (merchant == MerchantContext.ELEGANCE_POSSESSIONS) "Order Checkout" else "Subscription Pass"
        val corridorWarning = if (carrier == PaymentRailType.MTN_MOMO && currency == CurrencyCode.KES) {
            "Note: MTN MoMo is not a domestic KES wallet in Kenya; choose Airtel Money or Visa/Mastercard/Apple Pay/Google Pay for KES."
        } else {
            "Ensure your $carrierLabel wallet holds $amountDisplay plus any carrier fee placeholder."
        }

        val step0 = UssdPushStepContent(
            stepIndex = 0,
            shortTitle = "Enter SIM",
            heading = "01. Select $carrierLabel & confirm your SIM number",
            body = "At the Stripe checkout for ${merchant.displayName}, select $carrierLabel under ${currency.name} and enter the registered mobile number (MSISDN) matching the active SIM in your handset.",
            patronTip = corridorWarning,
            timerLabel = "STK SESSION: READY",
            handsetScreen = "Wallet Checkout (${merchant.displayName})\nRail: $carrierLabel\nAmount: $amountDisplay\nSIM: $maskedPhone\n\nBiometric intent verified. Ready to dispatch push.",
            handsetInput = "ACTION: DISPATCH SIM PUSH"
        )

        val step1 = UssdPushStepContent(
            stepIndex = 1,
            shortTitle = "Send Push",
            heading = "02. Stripe initiates payment intent & dispatches push",
            body = "Stripe locks the checkout session in \"Awaiting Action\" and dispatches an encrypted collection request to the $carrierLabel gateway. Keep the wallet open while your carrier routes the SIM push.",
            patronTip = "Do not refresh or leave the session during this 5–10 second handoff.",
            timerLabel = "STK SESSION: DISPATCHING",
            handsetScreen = "Incoming Carrier Notification...\nFrom: $carrierLabel Gateway\nMerchant: ${merchant.displayName}\nRef: $sessionRef\n\nWaking phone SIM Toolkit...",
            handsetInput = "CONNECTING TO HANDSET..."
        )

        if (simulateTimeout) {
            return listOf(
                step0,
                step1,
                UssdPushStepContent(
                    stepIndex = 2,
                    shortTitle = "Blocked",
                    heading = "03. SIM push delayed or blocked on handset",
                    body = "In a failure scenario, the USSD overlay may fail to surface because the SIM is in Slot 2, the phone has weak cellular signal, or Do-Not-Disturb / carrier STK blocks suppressed the popup.",
                    patronTip = "Check your carrier USSD approval menu manually (or carrier app notifications) before trying again.",
                    timerLabel = "STK SESSION: TIMEOUT RISK",
                    handsetScreen = "No USSD Popup Received\nPossible causes:\n- Dual-SIM data mismatch\n- Wi-Fi Calling / VoLTE drop\n- Carrier STK queue delay",
                    handsetInput = "STATUS: NO PROMPT RECEIVED"
                ),
                UssdPushStepContent(
                    stepIndex = 3,
                    shortTitle = "Expired",
                    heading = "04. Prompt expires before PIN submission",
                    body = "The carrier USSD window closes after 60–120 seconds without a PIN. Stripe marks the attempt as Expired / Requires Payment Method so no funds leave your wallet.",
                    patronTip = "Check your wallet balance via SMS/USSD first. If untouched, return to checkout and trigger one fresh push.",
                    timerLabel = "STK SESSION: EXPIRED (0s)",
                    handsetScreen = "Connection problem or invalid MMI / Session timed out.\n\nNo PIN submitted.\nPlease restart transaction from checkout.",
                    handsetInput = "STATUS: TIMED OUT"
                ),
                UssdPushStepContent(
                    stepIndex = 4,
                    shortTitle = "Recover",
                    heading = "05. Recovery: Wait for webhook or escalate with SMS Ref",
                    body = "If you entered your PIN right as the screen closed and received a debit SMS, do not pay again immediately. Wait through [RECONCILIATION WINDOW PLACEHOLDER: e.g., 5–15 minutes] or open Recovery.",
                    patronTip = "Never submit two consecutive pushes while the first debit is still reconciling.",
                    timerLabel = "STK SESSION: RECOVERY",
                    handsetScreen = "Check SMS Receipts:\n1) No debit SMS -> Safe to retry once.\n2) Debit SMS received -> Hold & escalate Txn ID.",
                    handsetInput = "OPEN RECOVERY PLAYBOOK"
                )
            )
        }

        return listOf(
            step0,
            step1,
            UssdPushStepContent(
                stepIndex = 2,
                shortTitle = "SIM Popup",
                heading = "03. USSD SIM Toolkit overlay unlocks on your phone",
                body = "A full-screen system USSD/STK modal pops over your phone screen—even if your phone is locked. Verify that the merchant name (${merchant.displayName}) and amount ($amountDisplay) match.",
                patronTip = "If no prompt appears within 20 seconds, check signal bars, disable Wi-Fi Calling, or open your carrier app's Pending Approvals menu.",
                timerLabel = "STK SESSION: 90s LEFT",
                handsetScreen = "$carrierLabel Payment Request\nPay: ${merchant.displayName}\nFor: $purpose\nAmount: $amountDisplay\nFee: [FEE PLACEHOLDER]\n\n1. Approve\n2. Cancel",
                handsetInput = "REPLY: 1 (APPROVE)"
            ),
            UssdPushStepContent(
                stepIndex = 3,
                shortTitle = "SIM PIN",
                heading = "04. Enter your $carrierLabel PIN privately on the handset",
                body = "Enter your 4- or 5-digit $carrierLabel PIN directly inside the carrier USSD overlay and tap Send. Your PIN stays strictly between your SIM and your mobile network—it is never entered in this app or sent to Stripe.",
                patronTip = "Verify the amount one last time before pressing Send. Entering an incorrect PIN 3 times may lock your mobile wallet.",
                timerLabel = "STK SESSION: 45s LEFT",
                handsetScreen = "$carrierLabel Authorization\nMerchant: ${merchant.displayName}\nTotal: $amountDisplay\n\nEnter your $carrierLabel PIN on SIM Toolkit:",
                handsetInput = "SIM PIN: • • • •   [SEND]"
            ),
            UssdPushStepContent(
                stepIndex = 4,
                shortTitle = "Settled",
                heading = "05. Carrier sends SMS receipt & webhook updates checkout",
                body = "Your carrier debits $amountDisplay, sends an SMS transaction receipt to your phone, and fires an asynchronous webhook to Stripe. The ${merchant.displayName} screen updates from Processing to Paid / Active.",
                patronTip = "Save the carrier SMS Transaction ID until your ${merchant.displayName} confirmation receipt arrives.",
                timerLabel = "STK SESSION: SETTLED",
                handsetScreen = "Confirmed. You paid $amountDisplay to ${merchant.displayName} ($purpose).\n\nTxn ID: MM-2026-99142\nStatus: COMPLETED",
                handsetInput = "CHECKOUT STATUS: SETTLED"
            )
        )
    }

    val recoveryProtocols: Map<RecoverySymptom, RecoveryProtocol> = mapOf(
        RecoverySymptom.NO_PROMPT to RecoveryProtocol(
            symptom = RecoverySymptom.NO_PROMPT,
            kicker = "SYMPTOM 01 · SILENT / MISSING USSD PUSH",
            title = "No USSD SIM push prompt appeared on my phone",
            likelyCause = "Typically caused by dual-SIM routing mismatch, weak cellular signal, Wi-Fi Calling / VoLTE blocking USSD packets, or a typo in the mobile number country code.",
            steps = listOf(
                "Confirm your checkout number matches the active MTN MoMo or Airtel Money SIM currently receiving cellular bars.",
                "Temporarily switch off Wi-Fi Calling or Airplane Mode, and ensure the mobile money SIM is set as primary for calls/SMS.",
                "Open your carrier's mobile app or dial your carrier's My Approvals / Pending Requests USSD menu to see if the push is queued.",
                "Confirm no debit SMS arrived, then return to Stripe checkout and trigger one fresh payment request."
            ),
            avoidThis = "Do not tap Pay repeatedly in rapid succession—queued pushes can arrive back-to-back and confuse which session is active.",
            defaultTemplate = "Merchant: [Elegance Possessions / Mpelembe Media]\nStripe Checkout / Session ID: [SESSION_ID]\nRail & Currency: [MTN MoMo / Airtel Money] — [ZMW/KES/UGX/GHS]\nPhone Number (last 4 digits): [XXXX]\nIssue: No USSD SIM push prompt arrived after initiating checkout.\nWallet Debited?: No debit SMS received."
        ),
        RecoverySymptom.TIMEOUT to RecoveryProtocol(
            symptom = RecoverySymptom.TIMEOUT,
            kicker = "SYMPTOM 02 · SESSION EXPIRED BEFORE PIN",
            title = "USSD prompt timed out or was accidentally dismissed",
            likelyCause = "Carrier SIM Toolkit overlays auto-close after roughly 60–120 seconds for security. Pressing Back or Home also cancels the USSD session.",
            steps = listOf(
                "Check your mobile money SMS inbox to confirm no debit occurred.",
                "Keep your phone unlocked and stay on the checkout screen before retrying.",
                "Tap Retry / Pay Again on the Stripe checkout page to generate a fresh intent and new 90-second SIM push.",
                "Enter your PIN promptly on the SIM Toolkit overlay once the new prompt appears."
            ),
            avoidThis = "Do not enter your PIN into an old/stale USSD prompt after refreshing checkout—start from the newest session.",
            defaultTemplate = "Merchant: [Elegance Possessions / Mpelembe Media]\nStripe Checkout / Session ID: [SESSION_ID]\nRail & Currency: [MTN MoMo / Airtel Money] — [ZMW/KES/UGX/GHS]\nTimestamp: [YYYY-MM-DD HH:MM]\nIssue: USSD prompt timed out before PIN submission and retry failed."
        ),
        RecoverySymptom.DEBITED_PENDING to RecoveryProtocol(
            symptom = RecoverySymptom.DEBITED_PENDING,
            kicker = "SYMPTOM 03 · ASYNC WEBHOOK DELAY",
            title = "Money was deducted, but checkout still shows Pending or Failed",
            likelyCause = "Mobile carrier settlement confirmed on your phone, but the asynchronous webhook callback to Stripe was delayed by network congestion or session timeout.",
            steps = listOf(
                "Screenshot or copy your carrier SMS Transaction ID (e.g., MTN MoMo / Airtel Money reference) and exact timestamp.",
                "Wait through [RECONCILIATION WINDOW PLACEHOLDER: e.g., 5–15 minutes] and check your email for an Elegance Possessions order receipt or Mpelembe Media activation notice.",
                "If the order or subscription remains unpaid after the reconciliation window, copy or log the escalation ticket below for the support desk."
            ),
            avoidThis = "Never submit a second payment while an SMS-confirmed debit is awaiting webhook reconciliation.",
            defaultTemplate = "URGENT — DEBITED BUT UNCONFIRMED\nMerchant: [Elegance Possessions / Mpelembe Media]\nStripe Session ID: [SESSION_ID]\nCarrier SMS Transaction ID: [MOMO_OR_AIRTEL_TXN_ID]\nCurrency & Amount Debited: [ZMW/KES/UGX/GHS + AMOUNT]\nTimestamp of SMS: [YYYY-MM-DD HH:MM]\nAction Requested: Reconcile webhook or process refund."
        ),
        RecoverySymptom.CARD_DECLINED to RecoveryProtocol(
            symptom = RecoverySymptom.CARD_DECLINED,
            kicker = "SYMPTOM 04 · CARD OR 3DS2 AUTHORIZATION DECLINE",
            title = "Visa / Mastercard or 3D Secure check was declined",
            likelyCause = "Most declines stem from bank e-commerce toggles being turned off, cross-border / USD FX limits on local-currency cards, insufficient balance for fee buffers, or missed 3DS2 OTP verification.",
            steps = listOf(
                "Open your bank's mobile app and verify \"Online Payments\" and \"International / Cross-Border Transactions\" are enabled.",
                "Verify your daily card spend ceiling exceeds the checkout amount plus any FX spread.",
                "Retry once and complete the 3D Secure 2 OTP or in-app banking approval within the prompt window.",
                "Alternatively, switch to Apple Pay, Google Pay, or MTN MoMo / Airtel Money (for ZMW, KES, UGX, GHS)."
            ),
            avoidThis = "Avoid retrying the exact same declined card more than 2–3 times, which can trigger automated bank fraud locks.",
            defaultTemplate = "Merchant: [Elegance Possessions / Mpelembe Media]\nStripe Session ID: [SESSION_ID]\nRail & Currency: [Visa / Mastercard] — [ZMW/KES/UGX/GHS/USD]\nCard Last 4 Digits: [XXXX]\nIssue: Bank confirmed card is active for online spend, but Stripe 3DS2 / checkout declined."
        ),
        RecoverySymptom.WALLET_MISSING to RecoveryProtocol(
            symptom = RecoverySymptom.WALLET_MISSING,
            kicker = "SYMPTOM 05 · EXPRESS DEVICE WALLET AVAILABILITY",
            title = "Apple Pay or Google Pay button did not appear or failed",
            likelyCause = "Device wallets only render when browser, OS, and wallet provisioning align (Safari for Apple Pay; Chrome/Android with saved card for Google Pay).",
            steps = listOf(
                "For Apple Pay: switch from Chrome/in-app social browsers to Safari on iOS/macOS and verify a valid Visa or Mastercard is active in Apple Wallet.",
                "For Google Pay: open checkout in Chrome (not an embedded social-app webview) signed into your Google profile with a verified card.",
                "If the express wallet still fails 3DS verification, enter your Visa or Mastercard directly in Stripe's card fields or use MTN MoMo / Airtel Money where eligible."
            ),
            avoidThis = "Do not check out inside an embedded social-media in-app browser, which frequently suppresses Apple Pay and Google Pay sheets.",
            defaultTemplate = "Merchant: [Elegance Possessions / Mpelembe Media]\nStripe Session ID: [SESSION_ID]\nDevice & Browser: [e.g., Android Chrome / iOS Safari]\nWallet Attempted: [Google Pay / Apple Pay]\nCurrency: [ZMW/KES/UGX/GHS/USD]\nIssue: Express wallet failed or did not appear at checkout."
        )
    )

    val feeSchedules: List<FeeScheduleRow> = listOf(
        FeeScheduleRow(
            railLabel = "Stripe — Visa / Mastercard",
            eleganceFee = "[FEE PLACEHOLDER: X.X% + $0.XX]",
            mpelembeFee = "[FEE PLACEHOLDER: X.X% + $0.XX / cycle]",
            surchargeNote = "[FX PLACEHOLDER: X.X% cross-currency spread if card currency differs]"
        ),
        FeeScheduleRow(
            railLabel = "Apple Pay / Google Pay (via Stripe)",
            eleganceFee = "[FEE PLACEHOLDER: Standard Stripe card rate]",
            mpelembeFee = "[FEE PLACEHOLDER: Standard Stripe billing rate]",
            surchargeNote = "No additional device-wallet markup from Apple or Google; bank FX rules apply."
        ),
        FeeScheduleRow(
            railLabel = "MTN MoMo (USSD SIM Push)",
            eleganceFee = "[FEE PLACEHOLDER: X.X% or carrier tariff]",
            mpelembeFee = "[FEE PLACEHOLDER: X.X% per push renewal]",
            surchargeNote = "Confirm whether carrier tariff is merchant-absorbed or patron-borne at checkout."
        ),
        FeeScheduleRow(
            railLabel = "Airtel Money (USSD SIM Push)",
            eleganceFee = "[FEE PLACEHOLDER: X.X% or carrier tariff]",
            mpelembeFee = "[FEE PLACEHOLDER: X.X% per push renewal]",
            surchargeNote = "Confirm whether carrier tariff is merchant-absorbed or patron-borne at checkout."
        )
    )

    val currencyLimits: List<CurrencyLimitRow> = listOf(
        CurrencyLimitRow(
            currency = CurrencyCode.ZMW,
            mtnStatus = "Supported",
            airtelStatus = "Supported",
            minPlaceholder = "[MIN PLACEHOLDER: ZMW —]",
            maxCardPlaceholder = "[MAX PLACEHOLDER: ZMW —]",
            mobileMoneyCapPlaceholder = "[MOMO CAP: Carrier tier limit ZMW —]"
        ),
        CurrencyLimitRow(
            currency = CurrencyCode.KES,
            mtnStatus = "Not Domestic",
            airtelStatus = "Supported",
            minPlaceholder = "[MIN PLACEHOLDER: KES —]",
            maxCardPlaceholder = "[MAX PLACEHOLDER: KES —]",
            mobileMoneyCapPlaceholder = "[AIRTEL CAP: Carrier tier limit KES —]"
        ),
        CurrencyLimitRow(
            currency = CurrencyCode.UGX,
            mtnStatus = "Supported",
            airtelStatus = "Supported",
            minPlaceholder = "[MIN PLACEHOLDER: UGX —]",
            maxCardPlaceholder = "[MAX PLACEHOLDER: UGX —]",
            mobileMoneyCapPlaceholder = "[MOMO CAP: Carrier tier limit UGX —]"
        ),
        CurrencyLimitRow(
            currency = CurrencyCode.GHS,
            mtnStatus = "Supported",
            airtelStatus = "Corridor Dependent",
            minPlaceholder = "[MIN PLACEHOLDER: GHS —]",
            maxCardPlaceholder = "[MAX PLACEHOLDER: GHS —]",
            mobileMoneyCapPlaceholder = "[MOMO CAP: Carrier tier limit GHS —]"
        ),
        CurrencyLimitRow(
            currency = CurrencyCode.USD,
            mtnStatus = "Local FX Only",
            airtelStatus = "Local FX Only",
            minPlaceholder = "[MIN PLACEHOLDER: USD —]",
            maxCardPlaceholder = "[MAX PLACEHOLDER: USD —]",
            mobileMoneyCapPlaceholder = "N/A — USD settles via Stripe card & device-wallet rails."
        )
    )

    val supportDesks: List<SupportDeskInfo> = listOf(
        SupportDeskInfo(
            kicker = "RETAIL CHECKOUT SUPPORT",
            title = "Elegance Possessions Patron Desk",
            emailPlaceholder = "[EMAIL: orders@elegance-possessions-domain]",
            phonePlaceholder = "[PHONE: +XXX XXX XXX XXX]",
            hoursPlaceholder = "[HOURS: Mon–Sat HH:MM–HH:MM]",
            slaPlaceholder = "[SLA: Within X business hours]"
        ),
        SupportDeskInfo(
            kicker = "SUBSCRIPTION BILLING SUPPORT",
            title = "Mpelembe Media Patron Desk",
            emailPlaceholder = "[EMAIL: billing@mpelembe-media-domain]",
            phonePlaceholder = "[PHONE: +XXX XXX XXX XXX]",
            hoursPlaceholder = "[HOURS: Mon–Fri HH:MM–HH:MM]",
            slaPlaceholder = "[SLA: Within X business hours]"
        )
    )
}
