package com.example.security

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.securityDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "patron_wallet_security_prefs"
)

data class VaultSecuritySettings(
    val requireBiometricOnLaunch: Boolean = true,
    val requireBiometricForPayments: Boolean = true,
    val autoLockOnBackground: Boolean = true,
    val fallbackPasscodeHash: String? = null
) {
    val hasFallbackPasscode: Boolean get() = !fallbackPasscodeHash.isNullOrBlank()
}

class SecurityPreferencesStore(context: Context) {
    private val appContext = context.applicationContext

    val settings: Flow<VaultSecuritySettings> = appContext.securityDataStore.data.map { prefs ->
        VaultSecuritySettings(
            requireBiometricOnLaunch = prefs[KEY_LOCK_ON_LAUNCH] ?: true,
            requireBiometricForPayments = prefs[KEY_BIOMETRIC_PAYMENTS] ?: true,
            autoLockOnBackground = prefs[KEY_AUTO_LOCK_BG] ?: true,
            fallbackPasscodeHash = prefs[KEY_FALLBACK_PIN_HASH]
        )
    }

    suspend fun setRequireBiometricOnLaunch(enabled: Boolean) {
        appContext.securityDataStore.edit { it[KEY_LOCK_ON_LAUNCH] = enabled }
    }

    suspend fun setRequireBiometricForPayments(enabled: Boolean) {
        appContext.securityDataStore.edit { it[KEY_BIOMETRIC_PAYMENTS] = enabled }
    }

    suspend fun setAutoLockOnBackground(enabled: Boolean) {
        appContext.securityDataStore.edit { it[KEY_AUTO_LOCK_BG] = enabled }
    }

    suspend fun saveFallbackPasscode(passcode: String, saltUid: String) {
        val hash = hashPasscode(passcode, saltUid)
        appContext.securityDataStore.edit { it[KEY_FALLBACK_PIN_HASH] = hash }
    }

    fun verifyFallbackPasscode(passcode: String, saltUid: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return false
        return MessageDigest.isEqual(
            hashPasscode(passcode, saltUid).toByteArray(),
            storedHash.toByteArray()
        )
    }

    private fun hashPasscode(passcode: String, saltUid: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("patron_vault_v1:$saltUid:$passcode".toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    companion object {
        private val KEY_LOCK_ON_LAUNCH = booleanPreferencesKey("require_biometric_on_launch")
        private val KEY_BIOMETRIC_PAYMENTS = booleanPreferencesKey("require_biometric_for_payments")
        private val KEY_AUTO_LOCK_BG = booleanPreferencesKey("auto_lock_on_background")
        private val KEY_FALLBACK_PIN_HASH = stringPreferencesKey("fallback_passcode_hash")
    }
}
