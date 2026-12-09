package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CurrencyCode
import com.example.data.MerchantContext
import com.example.data.PatronSubscription
import com.example.data.PaymentRailType
import com.example.data.RecoverySymptom
import com.example.data.RecoveryTicket
import com.example.data.SavedPaymentMethod
import com.example.data.SubscriptionStatus
import com.example.data.TransactionStatus
import com.example.data.WalletProfile
import com.example.data.WalletRepository
import com.example.data.WalletTransaction
import com.example.security.SecurityPreferencesStore
import com.example.security.VaultSecuritySettings
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class RecoveryPrefill(
    val symptom: RecoverySymptom,
    val merchant: MerchantContext,
    val rail: PaymentRailType,
    val currency: CurrencyCode,
    val sessionRef: String,
    val amountDisplay: String,
    val carrierSmsRef: String? = null
)

class WalletViewModel(
    private val repository: WalletRepository,
    private val securityStore: SecurityPreferencesStore,
    val currentUserId: String,
    val userDisplayName: String
) : ViewModel() {

    val profileState: StateFlow<UiState<WalletProfile?>> =
        repository.observeProfile(currentUserId)
            .toUiStateFlow("Failed to load wallet profile")

    val paymentMethodsState: StateFlow<UiState<List<SavedPaymentMethod>>> =
        repository.observePaymentMethods(currentUserId)
            .toUiStateFlow("Failed to load saved payment methods")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeTransactions(currentUserId)
            .toUiStateFlow("Failed to load wallet activity")

    val subscriptionsState: StateFlow<UiState<List<PatronSubscription>>> =
        repository.observeSubscriptions(currentUserId)
            .toUiStateFlow("Failed to load subscriptions")

    val recoveryTicketsState: StateFlow<UiState<List<RecoveryTicket>>> =
        repository.observeRecoveryTickets(currentUserId)
            .toUiStateFlow("Failed to load recovery tickets")

    val securitySettings: StateFlow<VaultSecuritySettings> =
        securityStore.settings.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = VaultSecuritySettings()
        )

    private val _vaultUnlocked = MutableStateFlow(false)
    val vaultUnlocked: StateFlow<Boolean> = _vaultUnlocked.asStateFlow()

    private val _lastProofTag = MutableStateFlow<String?>(null)
    val lastProofTag: StateFlow<String?> = _lastProofTag.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _recoveryPrefill = MutableStateFlow<RecoveryPrefill?>(null)
    val recoveryPrefill: StateFlow<RecoveryPrefill?> = _recoveryPrefill.asStateFlow()

    private val _checkedReadinessIds = MutableStateFlow<Set<Int>>(emptySet())
    val checkedReadinessIds: StateFlow<Set<Int>> = _checkedReadinessIds.asStateFlow()

    fun initializeProfile(biometricEnrolled: Boolean) {
        viewModelScope.launch {
            repository.ensureProfileInitialized(
                userId = currentUserId,
                displayName = userDisplayName,
                biometricEnrolled = biometricEnrolled
            ).onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Could not sync wallet profile."
            }
        }
    }

    fun markVaultUnlocked(proofTag: String) {
        _lastProofTag.value = proofTag
        _vaultUnlocked.value = true
    }

    fun lockVault() {
        _vaultUnlocked.value = false
    }

    fun consumeBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun toggleReadinessItem(id: Int) {
        val current = _checkedReadinessIds.value
        _checkedReadinessIds.value = if (id in current) current - id else current + id
    }

    fun setRecoveryPrefill(prefill: RecoveryPrefill?) {
        _recoveryPrefill.value = prefill
    }

    fun updatePreferredCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            repository.updatePreferredCurrency(currentUserId, currency)
                .onSuccess { _bannerMessage.value = "Default billing currency set to ${currency.name}." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update currency." }
        }
    }

    fun addPaymentMethod(
        railType: PaymentRailType,
        label: String,
        currency: CurrencyCode,
        maskedIdentifier: String,
        defaultRail: Boolean,
        proofTag: String
    ) {
        _lastProofTag.value = proofTag
        viewModelScope.launch {
            repository.addPaymentMethod(
                userId = currentUserId,
                railType = railType,
                label = label,
                currency = currency,
                maskedIdentifier = maskedIdentifier,
                defaultRail = defaultRail
            ).onSuccess {
                _bannerMessage.value = "${railType.displayName} rail added to vault."
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Unable to add payment rail."
            }
        }
    }

    fun setDefaultPaymentMethod(methodId: String) {
        viewModelScope.launch {
            repository.setDefaultPaymentMethod(currentUserId, methodId)
                .onSuccess { _bannerMessage.value = "Default payment rail updated." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not update default rail." }
        }
    }

    fun deletePaymentMethod(methodId: String, proofTag: String) {
        _lastProofTag.value = proofTag
        viewModelScope.launch {
            repository.deletePaymentMethod(currentUserId, methodId)
                .onSuccess { _bannerMessage.value = "Payment rail removed from vault." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not remove payment rail." }
        }
    }

    fun recordCheckoutOrSubscription(
        merchant: MerchantContext,
        railType: PaymentRailType,
        currency: CurrencyCode,
        amountMinorUnits: Long,
        description: String,
        status: TransactionStatus,
        stripeSessionRef: String,
        carrierTxnRef: String?,
        biometricProofTag: String,
        billingCycle: String? = null
    ) {
        _lastProofTag.value = biometricProofTag
        viewModelScope.launch {
            val txnResult = repository.recordTransaction(
                userId = currentUserId,
                merchant = merchant,
                railType = railType,
                currency = currency,
                amountMinorUnits = amountMinorUnits,
                description = description,
                status = status,
                stripeSessionRef = stripeSessionRef,
                carrierTxnRef = carrierTxnRef,
                biometricProofTag = biometricProofTag
            )
            txnResult.onSuccess {
                if (merchant == MerchantContext.MPELEMBE_MEDIA &&
                    status == TransactionStatus.SETTLED &&
                    railType != PaymentRailType.STRIPE
                ) {
                    repository.createSubscription(
                        userId = currentUserId,
                        planName = description,
                        billingCycle = billingCycle ?: "MONTHLY",
                        currency = currency,
                        amountDisplay = currency.formatMinor(amountMinorUnits),
                        railType = railType
                    )
                }
                _bannerMessage.value = when (status) {
                    TransactionStatus.SETTLED -> "${merchant.displayName} payment settled ($stripeSessionRef)."
                    TransactionStatus.PENDING_WEBHOOK -> "Recorded pending webhook ($stripeSessionRef). Wait before retrying."
                    TransactionStatus.FAILED_TIMEOUT -> "Recorded timed-out prompt ($stripeSessionRef). Open Recovery if needed."
                    TransactionStatus.CANCELLED -> "Transaction cancelled."
                }
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Failed to save transaction."
            }
        }
    }

    fun reconcileTransaction(transactionId: String, newStatus: TransactionStatus, carrierTxnRef: String?) {
        viewModelScope.launch {
            repository.reconcileTransaction(currentUserId, transactionId, newStatus, carrierTxnRef)
                .onSuccess { _bannerMessage.value = "Transaction updated to ${newStatus.label}." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to reconcile transaction." }
        }
    }

    fun updateSubscriptionStatus(subscriptionId: String, status: SubscriptionStatus, proofTag: String) {
        _lastProofTag.value = proofTag
        viewModelScope.launch {
            repository.updateSubscriptionStatus(currentUserId, subscriptionId, status)
                .onSuccess { _bannerMessage.value = "Subscription marked ${status.label}." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Failed to update subscription." }
        }
    }

    fun saveRecoveryTicket(
        symptom: RecoverySymptom,
        merchant: MerchantContext,
        railType: PaymentRailType,
        currency: CurrencyCode,
        sessionRef: String,
        carrierSmsRef: String?,
        escalationBody: String
    ) {
        viewModelScope.launch {
            repository.createRecoveryTicket(
                userId = currentUserId,
                symptom = symptom,
                merchant = merchant,
                railType = railType,
                currency = currency,
                sessionRef = sessionRef,
                carrierSmsRef = carrierSmsRef,
                escalationBody = escalationBody
            ).onSuccess {
                _bannerMessage.value = "Escalation ticket saved to your recovery log."
            }.onFailure {
                _bannerMessage.value = it.localizedMessage ?: "Could not save recovery ticket."
            }
        }
    }

    fun resolveRecoveryTicket(ticketId: String) {
        viewModelScope.launch {
            repository.resolveRecoveryTicket(currentUserId, ticketId)
                .onSuccess { _bannerMessage.value = "Recovery ticket marked resolved." }
                .onFailure { _bannerMessage.value = it.localizedMessage ?: "Could not resolve ticket." }
        }
    }

    fun setRequireBiometricOnLaunch(enabled: Boolean) {
        viewModelScope.launch {
            securityStore.setRequireBiometricOnLaunch(enabled)
        }
    }

    fun setRequireBiometricForPayments(enabled: Boolean) {
        viewModelScope.launch {
            securityStore.setRequireBiometricForPayments(enabled)
        }
    }

    fun setAutoLockOnBackground(enabled: Boolean) {
        viewModelScope.launch {
            securityStore.setAutoLockOnBackground(enabled)
        }
    }

    fun saveFallbackPasscode(passcode: String) {
        viewModelScope.launch {
            securityStore.saveFallbackPasscode(passcode, currentUserId)
            markVaultUnlocked("VAULT-PIN-${System.currentTimeMillis().toString(16).takeLast(6).uppercase()}")
            _bannerMessage.value = "Fallback vault PIN configured and unlocked."
        }
    }

    fun verifyFallbackPasscode(passcode: String): Boolean {
        val ok = securityStore.verifyFallbackPasscode(
            passcode = passcode,
            saltUid = currentUserId,
            storedHash = securitySettings.value.fallbackPasscodeHash
        )
        if (ok) {
            markVaultUnlocked("VAULT-PIN-${System.currentTimeMillis().toString(16).takeLast(6).uppercase()}")
        }
        return ok
    }

    private fun <T> Flow<T>.toUiStateFlow(fallbackError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    companion object {
        private const val TAG = "WalletViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
