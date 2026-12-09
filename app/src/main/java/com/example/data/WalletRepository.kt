package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class WalletRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        }
        return uid
    }

    // --- Real-time Observation Flows ---

    fun observeProfile(userId: String): Flow<WalletProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            WalletProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observePaymentMethods(userId: String): Flow<List<SavedPaymentMethod>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/payment_methods"
        emitAll(
            db.collection("users").document(uid).collection("payment_methods")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SavedPaymentMethod::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<SavedPaymentMethod> { it.defaultRail }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/transactions"
        emitAll(
            db.collection("users").document(uid).collection("transactions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        WalletTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSubscriptions(userId: String): Flow<List<PatronSubscription>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/subscriptions"
        emitAll(
            db.collection("users").document(uid).collection("subscriptions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PatronSubscription::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRecoveryTickets(userId: String): Flow<List<RecoveryTicket>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/recovery_tickets"
        emitAll(
            db.collection("users").document(uid).collection("recovery_tickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RecoveryTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    // --- Profile Mutations ---

    suspend fun ensureProfileInitialized(
        userId: String,
        displayName: String,
        biometricEnrolled: Boolean
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Patron Member" }.take(80)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "preferredCurrency" to CurrencyCode.ZMW.name,
                    "biometricEnrolledOnDevice" to biometricEnrolled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "biometricEnrolledOnDevice" to biometricEnrolled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredCurrency(userId: String, currency: CurrencyCode): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val name = auth.currentUser?.displayName?.take(80)?.ifBlank { "Patron Member" }
                    ?: "Patron Member"
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to name,
                        "preferredCurrency" to currency.name,
                        "biometricEnrolledOnDevice" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "preferredCurrency" to currency.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Saved Payment Method Mutations ---

    suspend fun addPaymentMethod(
        userId: String,
        railType: PaymentRailType,
        label: String,
        currency: CurrencyCode,
        maskedIdentifier: String,
        defaultRail: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/payment_methods"
        return try {
            val uid = requireUserId(userId)
            require(railType != PaymentRailType.STRIPE) { "Select a specific payment rail to save." }
            val cleanLabel = label.trim()
            val cleanIdentifier = maskedIdentifier.trim()
            require(cleanLabel.length in 2..60) { "Label must be 2 to 60 characters." }
            require(cleanIdentifier.length in 2..32) { "Masked identifier must be 2 to 32 characters." }

            val colRef = db.collection("users").document(uid).collection("payment_methods")
            if (defaultRail) {
                val existingDefaults = colRef.get().await().documents
                for (doc in existingDefaults) {
                    if (doc.getBoolean("defaultRail") == true) {
                        doc.reference.update(
                            mapOf(
                                "defaultRail" to false,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }

            val docRef = colRef.document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "railType" to railType.name,
                "label" to cleanLabel,
                "currency" to currency.name,
                "maskedIdentifier" to cleanIdentifier,
                "defaultRail" to defaultRail,
                "autoRenewalCapable" to railType.autoRenewalReady,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setDefaultPaymentMethod(userId: String, methodId: String): Result<Unit> {
        val docPath = "users/$userId/payment_methods/$methodId"
        return try {
            val uid = requireUserId(userId)
            require(methodId.isNotBlank()) { "Method ID must not be blank." }
            val colRef = db.collection("users").document(uid).collection("payment_methods")
            val docs = colRef.get().await().documents
            for (doc in docs) {
                val shouldBeDefault = doc.id == methodId
                if (doc.getBoolean("defaultRail") != shouldBeDefault) {
                    doc.reference.update(
                        mapOf(
                            "defaultRail" to shouldBeDefault,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePaymentMethod(userId: String, methodId: String): Result<Unit> {
        val docPath = "users/$userId/payment_methods/$methodId"
        return try {
            val uid = requireUserId(userId)
            require(methodId.isNotBlank()) { "Method ID must not be blank." }
            db.collection("users").document(uid)
                .collection("payment_methods").document(methodId)
                .delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Transaction & Subscription Mutations ---

    suspend fun recordTransaction(
        userId: String,
        merchant: MerchantContext,
        railType: PaymentRailType,
        currency: CurrencyCode,
        amountMinorUnits: Long,
        description: String,
        status: TransactionStatus,
        stripeSessionRef: String,
        carrierTxnRef: String?,
        biometricProofTag: String
    ): Result<String> {
        var docPath = "users/$userId/transactions"
        return try {
            val uid = requireUserId(userId)
            require(amountMinorUnits in 1L..1_000_000_000L) { "Amount must be positive." }
            val cleanDesc = description.trim().take(120)
            require(cleanDesc.length >= 2) { "Description must be at least 2 characters." }
            val cleanSession = stripeSessionRef.trim().take(64)
            require(cleanSession.length >= 4) { "Session ref invalid." }
            val cleanProof = biometricProofTag.trim().take(64)
            require(cleanProof.length >= 4) { "Biometric proof tag invalid." }

            val docRef = db.collection("users").document(uid).collection("transactions").document()
            docPath = docRef.path

            val rawPayload: Map<String, Any?> = mapOf(
                "userId" to uid,
                "merchant" to merchant.name,
                "flowType" to merchant.flowType,
                "railType" to railType.name,
                "currency" to currency.name,
                "amountMinorUnits" to amountMinorUnits,
                "amountDisplay" to currency.formatMinor(amountMinorUnits).take(32),
                "description" to cleanDesc,
                "status" to status.name,
                "stripeSessionRef" to cleanSession,
                "carrierTxnRef" to carrierTxnRef?.trim()?.take(64)?.ifBlank { null },
                "biometricProofTag" to cleanProof,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val filtered = rawPayload.filterValues { it != null } as Map<String, Any>
            docRef.set(filtered).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun reconcileTransaction(
        userId: String,
        transactionId: String,
        newStatus: TransactionStatus,
        carrierTxnRef: String?
    ): Result<Unit> {
        val docPath = "users/$userId/transactions/$transactionId"
        return try {
            val uid = requireUserId(userId)
            require(transactionId.isNotBlank()) { "Transaction ID required." }
            val rawUpdate: Map<String, Any?> = mapOf(
                "status" to newStatus.name,
                "carrierTxnRef" to carrierTxnRef?.trim()?.take(64)?.ifBlank { null },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val filtered = rawUpdate.filterValues { it != null } as Map<String, Any>
            db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
                .update(filtered).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createSubscription(
        userId: String,
        planName: String,
        billingCycle: String,
        currency: CurrencyCode,
        amountDisplay: String,
        railType: PaymentRailType
    ): Result<Unit> {
        var docPath = "users/$userId/subscriptions"
        return try {
            val uid = requireUserId(userId)
            require(railType != PaymentRailType.STRIPE) { "Choose a concrete billing rail." }
            val cleanPlan = planName.trim().take(80)
            require(cleanPlan.length >= 2) { "Plan name too short." }
            val safeCycle = if (billingCycle == "ANNUAL") "ANNUAL" else "MONTHLY"
            val renewalMode = if (railType.autoRenewalReady) "AUTO_TOKENIZED" else "USSD_PUSH_PER_CYCLE"

            val docRef = db.collection("users").document(uid).collection("subscriptions").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "merchant" to MerchantContext.MPELEMBE_MEDIA.name,
                "planName" to cleanPlan,
                "billingCycle" to safeCycle,
                "currency" to currency.name,
                "amountDisplay" to amountDisplay.trim().take(32),
                "railType" to railType.name,
                "renewalMode" to renewalMode,
                "status" to SubscriptionStatus.ACTIVE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSubscriptionStatus(
        userId: String,
        subscriptionId: String,
        newStatus: SubscriptionStatus
    ): Result<Unit> {
        val docPath = "users/$userId/subscriptions/$subscriptionId"
        return try {
            val uid = requireUserId(userId)
            require(subscriptionId.isNotBlank()) { "Subscription ID required." }
            db.collection("users").document(uid)
                .collection("subscriptions").document(subscriptionId)
                .update(
                    mapOf(
                        "status" to newStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Recovery Ticket Mutations ---

    suspend fun createRecoveryTicket(
        userId: String,
        symptom: RecoverySymptom,
        merchant: MerchantContext,
        railType: PaymentRailType,
        currency: CurrencyCode,
        sessionRef: String,
        carrierSmsRef: String?,
        escalationBody: String
    ): Result<Unit> {
        var docPath = "users/$userId/recovery_tickets"
        return try {
            val uid = requireUserId(userId)
            val cleanSession = sessionRef.trim().ifBlank { "PENDING-REF" }.take(64)
            val cleanBody = escalationBody.trim().take(1500)
            require(cleanBody.length >= 10) { "Escalation note must be at least 10 characters." }

            val docRef = db.collection("users").document(uid).collection("recovery_tickets").document()
            docPath = docRef.path
            val rawPayload: Map<String, Any?> = mapOf(
                "userId" to uid,
                "symptomKey" to symptom.key,
                "merchant" to merchant.name,
                "railType" to railType.name,
                "currency" to currency.name,
                "sessionRef" to cleanSession,
                "carrierSmsRef" to carrierSmsRef?.trim()?.take(64)?.ifBlank { null },
                "escalationBody" to cleanBody,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            @Suppress("UNCHECKED_CAST")
            val filtered = rawPayload.filterValues { it != null } as Map<String, Any>
            docRef.set(filtered).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveRecoveryTicket(userId: String, ticketId: String): Result<Unit> {
        val docPath = "users/$userId/recovery_tickets/$ticketId"
        return try {
            val uid = requireUserId(userId)
            require(ticketId.isNotBlank()) { "Ticket ID required." }
            db.collection("users").document(uid)
                .collection("recovery_tickets").document(ticketId)
                .update(
                    mapOf(
                        "status" to "RESOLVED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    private fun handleFlowError(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
