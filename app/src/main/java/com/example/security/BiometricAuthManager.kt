package com.example.security

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

enum class BiometricCapabilityStatus {
    STRONG_BIOMETRIC_READY,
    BIOMETRIC_OR_DEVICE_CREDENTIAL_READY,
    NOT_ENROLLED,
    HARDWARE_UNAVAILABLE
}

data class BiometricCapabilityReport(
    val status: BiometricCapabilityStatus,
    val label: String,
    val detail: String,
    val canLaunchSystemPrompt: Boolean,
    val supportsCryptoObject: Boolean
)

sealed interface BiometricAuthOutcome {
    data class Success(val proofToken: String, val usedCryptoObject: Boolean) : BiometricAuthOutcome
    data class Cancelled(val message: String) : BiometricAuthOutcome
    data class Error(val errorCode: Int, val message: String) : BiometricAuthOutcome
    data object NotEnrolled : BiometricAuthOutcome
}

class BiometricAuthManager(
    private val keystoreManager: BiometricKeystoreManager = BiometricKeystoreManager()
) {

    fun checkCapability(context: Context): BiometricCapabilityReport {
        val biometricManager = BiometricManager.from(context)
        val strongResult = biometricManager.canAuthenticate(BIOMETRIC_STRONG)
        if (strongResult == BiometricManager.BIOMETRIC_SUCCESS) {
            return BiometricCapabilityReport(
                status = BiometricCapabilityStatus.STRONG_BIOMETRIC_READY,
                label = "BIOMETRIC STRONG · KEYSTORE BOUND",
                detail = "Hardware Class 3 biometrics enrolled. Vault unlocks and payments are cryptographically sealed via AndroidKeyStore AES-256-GCM.",
                canLaunchSystemPrompt = true,
                supportsCryptoObject = true
            )
        }

        val combinedAuthenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        } else {
            BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        }
        val combinedResult = biometricManager.canAuthenticate(combinedAuthenticators)
        return when (combinedResult) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricCapabilityReport(
                status = BiometricCapabilityStatus.BIOMETRIC_OR_DEVICE_CREDENTIAL_READY,
                label = "DEVICE BIOMETRIC / CREDENTIAL READY",
                detail = "Biometric or system PIN/Pattern/Password lock is active for wallet authorization.",
                canLaunchSystemPrompt = true,
                supportsCryptoObject = false
            )
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricCapabilityReport(
                status = BiometricCapabilityStatus.NOT_ENROLLED,
                label = "NO BIOMETRICS ENROLLED",
                detail = "Enroll a fingerprint, face unlock, or screen lock in Android Settings to activate hardware biometric protection.",
                canLaunchSystemPrompt = false,
                supportsCryptoObject = false
            )
            else -> BiometricCapabilityReport(
                status = BiometricCapabilityStatus.HARDWARE_UNAVAILABLE,
                label = "BIOMETRIC HARDWARE UNAVAILABLE",
                detail = "This device or emulator does not currently expose active biometric sensors.",
                canLaunchSystemPrompt = false,
                supportsCryptoObject = false
            )
        }
    }

    /**
     * Launches the Android system BiometricPrompt dialog.
     * For high-value actions (payments, rail deletion), requireExplicitConfirmation = true
     * forces explicit user confirmation after passive biometric recognition.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        description: String,
        challengePayload: String,
        requireExplicitConfirmation: Boolean = true,
        onResult: (BiometricAuthOutcome) -> Unit
    ) {
        val capability = checkCapability(activity)
        if (!capability.canLaunchSystemPrompt) {
            onResult(BiometricAuthOutcome.NotEnrolled)
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val cipher = if (capability.supportsCryptoObject) {
            keystoreManager.createBiometricEncryptCipher()
        } else {
            null
        }
        val useCryptoPrompt = cipher != null

        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                super.onAuthenticationSucceeded(result)
                val proof = keystoreManager.sealAuthorizationProof(
                    unlockedCipher = result.cryptoObject?.cipher,
                    payload = challengePayload
                )
                onResult(
                    BiometricAuthOutcome.Success(
                        proofToken = proof,
                        usedCryptoObject = result.cryptoObject?.cipher != null
                    )
                )
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                super.onAuthenticationError(errorCode, errString)
                val message = errString.toString().ifBlank { "Authentication interrupted" }
                if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED
                ) {
                    onResult(BiometricAuthOutcome.Cancelled(message))
                } else {
                    Log.w(TAG, "BiometricPrompt error ($errorCode): $message")
                    onResult(BiometricAuthOutcome.Error(errorCode, message))
                }
            }

            override fun onAuthenticationFailed() {
                super.onAuthenticationFailed()
                Log.d(TAG, "Biometric sample not recognized; prompt remains active for retry")
            }
        }

        val biometricPrompt = BiometricPrompt(activity, executor, callback)

        try {
            if (useCryptoPrompt && cipher != null) {
                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setDescription(description)
                    .setAllowedAuthenticators(BIOMETRIC_STRONG)
                    .setNegativeButtonText("Cancel")
                    .setConfirmationRequired(requireExplicitConfirmation)
                    .build()
                biometricPrompt.authenticate(promptInfo, BiometricPrompt.CryptoObject(cipher))
            } else {
                // Note: Android BiometricPrompt forbids setting negativeButtonText when DEVICE_CREDENTIAL is included.
                val authenticators = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    BIOMETRIC_STRONG or BIOMETRIC_WEAK or DEVICE_CREDENTIAL
                } else {
                    BIOMETRIC_WEAK or DEVICE_CREDENTIAL
                }
                val promptInfo = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setDescription(description)
                    .setAllowedAuthenticators(authenticators)
                    .setConfirmationRequired(requireExplicitConfirmation)
                    .build()
                biometricPrompt.authenticate(promptInfo)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to present BiometricPrompt", e)
            onResult(BiometricAuthOutcome.Error(-1, e.localizedMessage ?: "Biometric prompt unavailable"))
        }
    }

    fun createEnrollIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                putExtra(
                    Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                    BIOMETRIC_STRONG or DEVICE_CREDENTIAL
                )
            }
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun getKeystoreDiagnostics(): BiometricKeystoreManager.KeystoreDiagnostics =
        keystoreManager.getDiagnostics()

    companion object {
        private const val TAG = "BiometricAuthManager"
    }
}
