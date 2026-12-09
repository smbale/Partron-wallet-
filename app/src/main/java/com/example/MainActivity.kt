package com.example

import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CurrencyCode
import com.example.data.RecoverySymptom
import com.example.data.WalletRepository
import com.example.security.BiometricAuthManager
import com.example.security.BiometricAuthOutcome
import com.example.security.SecurityPreferencesStore
import com.example.ui.RecoveryPrefill
import com.example.ui.UiState
import com.example.ui.WalletViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.BiometricVaultGateScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.ActivityLedgerScreen
import com.example.ui.screens.PayCheckoutScreen
import com.example.ui.screens.RecoveryAndGuideScreen
import com.example.ui.screens.SecurityVaultScreen
import com.example.ui.screens.WalletVaultScreen
import com.example.ui.theme.PatronWalletTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class WalletTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    VAULT("Vault", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    PAY("Pay", Icons.Filled.Payments, Icons.Outlined.Payments),
    ACTIVITY("Activity", Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong),
    RECOVERY("Recovery", Icons.Filled.Build, Icons.Outlined.Build),
    SECURITY("Security", Icons.Filled.Fingerprint, Icons.Outlined.Fingerprint)
}

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PatronWalletTheme {
                PatronWalletRoot(activity = this@MainActivity)
            }
        }
    }
}

@Composable
private fun PatronWalletRoot(activity: FragmentActivity) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedWalletHost(
                activity = activity,
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: "Patron Member",
                userEmail = user.email ?: ""
            )
        }
    }
}

@Composable
private fun AuthenticatedWalletHost(
    activity: FragmentActivity,
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val biometricManager = remember { BiometricAuthManager() }

    val viewModel: WalletViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                WalletViewModel(
                    repository = WalletRepository(db),
                    securityStore = SecurityPreferencesStore(app),
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val paymentMethodsState by viewModel.paymentMethodsState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val subscriptionsState by viewModel.subscriptionsState.collectAsStateWithLifecycle()
    val recoveryTicketsState by viewModel.recoveryTicketsState.collectAsStateWithLifecycle()
    val securitySettings by viewModel.securitySettings.collectAsStateWithLifecycle()
    val vaultUnlocked by viewModel.vaultUnlocked.collectAsStateWithLifecycle()
    val lastProofTag by viewModel.lastProofTag.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val recoveryPrefill by viewModel.recoveryPrefill.collectAsStateWithLifecycle()
    val checkedReadinessIds by viewModel.checkedReadinessIds.collectAsStateWithLifecycle()

    var capability by remember { mutableStateOf(biometricManager.checkCapability(activity)) }
    var keystoreDiagnostics by remember { mutableStateOf(biometricManager.getKeystoreDiagnostics()) }
    var biometricGateMessage by remember { mutableStateOf<String?>(null) }
    var selectedTab by remember { mutableStateOf(WalletTab.VAULT) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.initializeProfile(biometricEnrolled = capability.canLaunchSystemPrompt)
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeBanner()
        }
    }

    // Re-check biometric capability on resume and auto-lock vault when leaving app
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, securitySettings.autoLockOnBackground) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    capability = biometricManager.checkCapability(activity)
                    keystoreDiagnostics = biometricManager.getKeystoreDiagnostics()
                }
                Lifecycle.Event.ON_STOP -> {
                    if (securitySettings.autoLockOnBackground && !activity.isChangingConfigurations) {
                        viewModel.lockVault()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val needsGate = securitySettings.requireBiometricOnLaunch && !vaultUnlocked

    fun launchBiometricCheck(
        title: String,
        subtitle: String,
        description: String,
        payload: String,
        requireExplicitConfirmation: Boolean,
        onVerified: (String) -> Unit
    ) {
        val currentCapability = biometricManager.checkCapability(activity)
        capability = currentCapability
        if (!currentCapability.canLaunchSystemPrompt) {
            if (vaultUnlocked) {
                onVerified("VAULT-SESSION-${System.currentTimeMillis().toString(16).takeLast(6).uppercase()}")
            } else {
                biometricGateMessage = "No hardware biometrics enrolled on this device. Use Settings or your fallback vault passcode."
            }
            return
        }
        biometricManager.authenticate(
            activity = activity,
            title = title,
            subtitle = subtitle,
            description = description,
            challengePayload = payload,
            requireExplicitConfirmation = requireExplicitConfirmation
        ) { outcome ->
            keystoreDiagnostics = biometricManager.getKeystoreDiagnostics()
            when (outcome) {
                is BiometricAuthOutcome.Success -> {
                    biometricGateMessage = null
                    onVerified(outcome.proofToken)
                }
                is BiometricAuthOutcome.Cancelled -> {
                    biometricGateMessage = "Biometric verification cancelled."
                    if (vaultUnlocked) {
                        viewModel.showBanner("Action cancelled — biometric confirmation required.")
                    }
                }
                is BiometricAuthOutcome.Error -> {
                    biometricGateMessage = outcome.message
                    if (vaultUnlocked) {
                        viewModel.showBanner("Biometric error: ${outcome.message}")
                    }
                }
                BiometricAuthOutcome.NotEnrolled -> {
                    biometricGateMessage = "Enroll biometrics in Android Settings to use hardware authentication."
                }
            }
        }
    }

    if (needsGate) {
        BiometricVaultGateScreen(
            patronName = userDisplayName,
            capability = capability,
            hasFallbackPasscode = securitySettings.hasFallbackPasscode,
            authErrorMessage = biometricGateMessage,
            onRequestBiometricUnlock = {
                launchBiometricCheck(
                    title = "Unlock Patron Wallet",
                    subtitle = "Verify your identity to open the vault",
                    description = "Protects saved payment rails, Stripe receipts, and Mpelembe Media subscriptions.",
                    payload = "UNLOCK:$currentUserId:${System.currentTimeMillis()}",
                    requireExplicitConfirmation = false
                ) { proof ->
                    viewModel.markVaultUnlocked(proof)
                }
            },
            onOpenDeviceSettings = {
                try {
                    activity.startActivity(biometricManager.createEnrollIntent())
                } catch (_: Exception) {
                    biometricGateMessage = "Open Android Settings > Security to enroll biometrics."
                }
            },
            onSaveFallbackPasscode = { pin -> viewModel.saveFallbackPasscode(pin) },
            onVerifyFallbackPasscode = { pin -> viewModel.verifyFallbackPasscode(pin) },
            onSignOut = { signOutUser(credentialManager, scope) }
        )
        return
    }

    if (selectedTab != WalletTab.VAULT) {
        BackHandler {
            selectedTab = WalletTab.VAULT
        }
    }

    val defaultCurrency = (profileState as? UiState.Success)?.data?.preferredCurrency
        ?.let { CurrencyCode.fromRaw(it) } ?: CurrencyCode.ZMW
    val savedMethods = (paymentMethodsState as? UiState.Success)?.data.orEmpty()

    fun authorizeSensitiveAction(
        title: String,
        subtitle: String,
        payload: String,
        onVerified: (String) -> Unit
    ) {
        if (!securitySettings.requireBiometricForPayments) {
            onVerified("VAULT-OPEN-${System.currentTimeMillis().toString(16).takeLast(6).uppercase()}")
            return
        }
        launchBiometricCheck(
            title = title,
            subtitle = subtitle,
            description = "Confirm this Patron Wallet operation with your biometric credential.",
            payload = payload,
            requireExplicitConfirmation = true,
            onVerified = onVerified
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        WalletTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        WalletTab.entries.forEach { tab ->
                            val selected = tab == selectedTab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { selectedTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (selectedTab) {
                        WalletTab.VAULT -> WalletVaultScreen(
                            profileState = profileState,
                            paymentMethodsState = paymentMethodsState,
                            transactionsState = transactionsState,
                            lastProofTag = lastProofTag,
                            onSelectPreferredCurrency = { viewModel.updatePreferredCurrency(it) },
                            onRequestBiometricAction = ::authorizeSensitiveAction,
                            onAddPaymentMethod = { rail, label, curr, masked, isDefault, proof ->
                                viewModel.addPaymentMethod(rail, label, curr, masked, isDefault, proof)
                            },
                            onSetDefaultMethod = { viewModel.setDefaultPaymentMethod(it) },
                            onDeleteMethod = { id, proof -> viewModel.deletePaymentMethod(id, proof) },
                            onLockVault = { viewModel.lockVault() },
                            onNavigateToPay = { selectedTab = WalletTab.PAY }
                        )

                        WalletTab.PAY -> PayCheckoutScreen(
                            defaultCurrency = defaultCurrency,
                            savedMethods = savedMethods,
                            checkedReadinessIds = checkedReadinessIds,
                            requireBiometricForPayments = securitySettings.requireBiometricForPayments,
                            onToggleReadiness = { viewModel.toggleReadinessItem(it) },
                            onRequestPaymentAuthorization = ::authorizeSensitiveAction,
                            onRecordTransaction = { merchant, rail, curr, minor, desc, status, sessionRef, carrierRef, proof, cycle ->
                                viewModel.recordCheckoutOrSubscription(
                                    merchant = merchant,
                                    railType = rail,
                                    currency = curr,
                                    amountMinorUnits = minor,
                                    description = desc,
                                    status = status,
                                    stripeSessionRef = sessionRef,
                                    carrierTxnRef = carrierRef,
                                    biometricProofTag = proof,
                                    billingCycle = cycle
                                )
                            },
                            onOpenRecoveryForTimeout = { merchant, rail, curr, sessionRef, amountDisp ->
                                viewModel.setRecoveryPrefill(
                                    RecoveryPrefill(
                                        symptom = RecoverySymptom.TIMEOUT,
                                        merchant = merchant,
                                        rail = rail,
                                        currency = curr,
                                        sessionRef = sessionRef,
                                        amountDisplay = amountDisp
                                    )
                                )
                                selectedTab = WalletTab.RECOVERY
                            }
                        )

                        WalletTab.ACTIVITY -> ActivityLedgerScreen(
                            transactionsState = transactionsState,
                            subscriptionsState = subscriptionsState,
                            onRequestBiometricAction = ::authorizeSensitiveAction,
                            onReconcileTransaction = { id, status, ref ->
                                viewModel.reconcileTransaction(id, status, ref)
                            },
                            onUpdateSubscriptionStatus = { id, status, proof ->
                                viewModel.updateSubscriptionStatus(id, status, proof)
                            },
                            onLaunchRecovery = { prefill ->
                                viewModel.setRecoveryPrefill(prefill)
                                selectedTab = WalletTab.RECOVERY
                            },
                            onNavigateToPay = { selectedTab = WalletTab.PAY }
                        )

                        WalletTab.RECOVERY -> RecoveryAndGuideScreen(
                            recoveryPrefill = recoveryPrefill,
                            recoveryTicketsState = recoveryTicketsState,
                            onClearPrefill = { viewModel.setRecoveryPrefill(null) },
                            onSaveRecoveryTicket = { symptom, merchant, rail, curr, sessionRef, smsRef, body ->
                                viewModel.saveRecoveryTicket(
                                    symptom = symptom,
                                    merchant = merchant,
                                    railType = rail,
                                    currency = curr,
                                    sessionRef = sessionRef,
                                    carrierSmsRef = smsRef,
                                    escalationBody = body
                                )
                            },
                            onResolveTicket = { viewModel.resolveRecoveryTicket(it) },
                            onCopiedNotice = { viewModel.showBanner(it) }
                        )

                        WalletTab.SECURITY -> SecurityVaultScreen(
                            userEmail = userEmail,
                            userDisplayName = userDisplayName,
                            capability = capability,
                            keystoreDiagnostics = keystoreDiagnostics,
                            settings = securitySettings,
                            lastProofTag = lastProofTag,
                            onToggleLockOnLaunch = { viewModel.setRequireBiometricOnLaunch(it) },
                            onToggleBiometricForPayments = { viewModel.setRequireBiometricForPayments(it) },
                            onToggleAutoLockBackground = { viewModel.setAutoLockOnBackground(it) },
                            onTestBiometricNow = {
                                launchBiometricCheck(
                                    title = "Verify Biometric Vault Key",
                                    subtitle = "Testing AndroidKeyStore AES-256-GCM binding",
                                    description = "Confirms your enrolled biometric unlocks the Patron Wallet key.",
                                    payload = "TEST:${System.currentTimeMillis()}",
                                    requireExplicitConfirmation = true
                                ) { proof ->
                                    viewModel.markVaultUnlocked(proof)
                                    viewModel.showBanner("Biometric verification succeeded ($proof).")
                                }
                            },
                            onLockVaultNow = { viewModel.lockVault() },
                            onOpenBiometricSettings = {
                                try {
                                    activity.startActivity(biometricManager.createEnrollIntent())
                                } catch (_: Exception) {
                                    viewModel.showBanner("Open Android Settings > Security to enroll biometrics.")
                                }
                            },
                            onSignOut = { signOutUser(credentialManager, scope) }
                        )
                    }
                }
            }
        }
    }
}
