package com.moryjin.moriyumi.core.database

import com.moryjin.moriyumi.core.model.tr

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine.hexToBytes
import com.moryjin.moriyumi.core.security.MoriyumiSecurityEngine.toHex
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore root + PIN composite key manager for SEC-03.
 *
 * Security hierarchy:
 * 1. Root Key: 256-bit AES/GCM key generated inside AndroidKeyStore (`moriyumi_secret_root_v1`).
 * 2. Root Secret: 256-bit random secret wrapped by the Keystore key (`KS1:<iv>:<ct>`).
 * 3. Vault DEK: 256-bit random Data Encryption Key used to encrypt secret note payloads (`SEC1`).
 *    - When a vault PIN is configured, DEK is wrapped by `deriveCompositeSecretKey(rootSecret, pbkdf2(PIN))`
 *      so neither offline PIN brute-force (without Keystore) nor Keystore access alone (without PIN) suffices.
 *    - Before a PIN is set, DEK is wrapped by Keystore-backed device root so zero plaintext ever touches SQLite/WAL,
 *      and seamlessly upgraded to Keystore+PIN wrapping the moment a PIN is configured.
 *    - Optional Recovery Key wraps an independent copy of DEK when the user opts in.
 */
class AndroidSecretKeyManager(
    private val dataStore: DataStore<Preferences>,
) {
    private val lock = Mutex()
    @Volatile
    private var activeDek: ByteArray? = null

    fun isUnlocked(): Boolean = activeDek != null

    fun getActiveDekCopy(): ByteArray? = activeDek?.copyOf()

    fun wipeActiveDek() {
        val current = activeDek
        activeDek = null
        MoriyumiSecurityEngine.wipe(current)
    }

    /**
     * Ensures a DEK is available for encrypting newly locked secret notes.
     * If PIN-protected DEK is already configured and locked, returns null (caller must authenticate first).
     * If no PIN-protected DEK exists yet, uses/initializes Keystore-backed device DEK so plaintext never hits disk.
     */
    suspend fun getOrProvisionActiveDekForWrite(): ByteArray? = lock.withLock {
        activeDek?.let { return it.copyOf() }
        val prefs = dataStore.data.first()
        if (!prefs[KEY_DEK_PIN_WRAPPED].isNullOrBlank()) {
            // PIN-protected DEK exists; must unlock with PIN/biometric first
            return null
        }
        val rootSecret = getOrCreateRootSecretLocked(prefs)
        try {
            val deviceKek = MoriyumiSecurityEngine.deriveCompositeSecretKey(
                rootSecret,
                DEVICE_ONLY_FACTOR.toByteArray(Charsets.UTF_8),
            )
            try {
                val existingDeviceWrapped = prefs[KEY_DEK_DEVICE_WRAPPED]
                val dek = if (!existingDeviceWrapped.isNullOrBlank()) {
                    MoriyumiSecurityEngine.unwrapKey(deviceKek, existingDeviceWrapped, AAD_DEVICE_DEK)
                        .getOrElse { MoriyumiSecurityEngine.generateRandomKeyBytes(32) }
                } else {
                    val freshDek = MoriyumiSecurityEngine.generateRandomKeyBytes(32)
                    val wrapped = MoriyumiSecurityEngine.wrapKey(deviceKek, freshDek, AAD_DEVICE_DEK)
                    dataStore.edit { p -> p[KEY_DEK_DEVICE_WRAPPED] = wrapped }
                    freshDek
                }
                activeDek = dek.copyOf()
                return dek
            } finally {
                MoriyumiSecurityEngine.wipe(deviceKek)
            }
        } finally {
            MoriyumiSecurityEngine.wipe(rootSecret)
        }
    }

    /**
     * Configures or rotates the PIN factor protecting the vault DEK.
     * Preserves any existing DEK (so already-encrypted secret notes remain 100% readable)
     * and deletes any device-only wrapper once PIN wrapping succeeds.
     */
    suspend fun configurePinProtection(newPin: String) = lock.withLock {
        val prefs = dataStore.data.first()
        val rootSecret = getOrCreateRootSecretLocked(prefs)
        try {
            val existingDek = activeDek?.copyOf() ?: run {
                val devWrapped = prefs[KEY_DEK_DEVICE_WRAPPED]
                if (!devWrapped.isNullOrBlank()) {
                    val devKek = MoriyumiSecurityEngine.deriveCompositeSecretKey(
                        rootSecret,
                        DEVICE_ONLY_FACTOR.toByteArray(Charsets.UTF_8),
                    )
                    try {
                        MoriyumiSecurityEngine.unwrapKey(devKek, devWrapped, AAD_DEVICE_DEK).getOrNull()
                    } finally {
                        MoriyumiSecurityEngine.wipe(devKek)
                    }
                } else {
                    null
                }
            } ?: MoriyumiSecurityEngine.generateRandomKeyBytes(32)

            val dekSalt = MoriyumiSecurityEngine.generateSaltHex(16)
            val pinFactor = MoriyumiSecurityEngine.derivePinFactorBytes(newPin, dekSalt)
            val compositeKek = MoriyumiSecurityEngine.deriveCompositeSecretKey(rootSecret, pinFactor)
            try {
                val pinWrapped = MoriyumiSecurityEngine.wrapKey(compositeKek, existingDek, AAD_PIN_DEK)
                dataStore.edit { p ->
                    p[KEY_DEK_PIN_WRAPPED] = pinWrapped
                    p[KEY_DEK_SALT] = dekSalt
                    p.remove(KEY_DEK_DEVICE_WRAPPED)
                }
                MoriyumiSecurityEngine.wipe(activeDek)
                activeDek = existingDek.copyOf()
            } finally {
                MoriyumiSecurityEngine.wipe(pinFactor)
                MoriyumiSecurityEngine.wipe(compositeKek)
                MoriyumiSecurityEngine.wipe(existingDek)
            }
        } finally {
            MoriyumiSecurityEngine.wipe(rootSecret)
        }
    }

    /** Unlocks the vault DEK using Keystore root + user PIN composite key. */
    suspend fun unlockWithPin(pin: String): Boolean = lock.withLock {
        val prefs = dataStore.data.first()
        val pinWrapped = prefs[KEY_DEK_PIN_WRAPPED]
        val dekSalt = prefs[KEY_DEK_SALT]
        if (pinWrapped.isNullOrBlank() || dekSalt.isNullOrBlank()) {
            // Upgrade from device-only DEK to PIN-protected composite DEK seamlessly
            val rootSecret = getOrCreateRootSecretLocked(prefs)
            try {
                val devWrapped = prefs[KEY_DEK_DEVICE_WRAPPED]
                val dek = if (!devWrapped.isNullOrBlank()) {
                    val devKek = MoriyumiSecurityEngine.deriveCompositeSecretKey(
                        rootSecret,
                        DEVICE_ONLY_FACTOR.toByteArray(Charsets.UTF_8),
                    )
                    try {
                        MoriyumiSecurityEngine.unwrapKey(devKek, devWrapped, AAD_DEVICE_DEK)
                            .getOrElse { MoriyumiSecurityEngine.generateRandomKeyBytes(32) }
                    } finally {
                        MoriyumiSecurityEngine.wipe(devKek)
                    }
                } else {
                    MoriyumiSecurityEngine.generateRandomKeyBytes(32)
                }
                val newSalt = MoriyumiSecurityEngine.generateSaltHex(16)
                val pinFactor = MoriyumiSecurityEngine.derivePinFactorBytes(pin, newSalt)
                val compositeKek = MoriyumiSecurityEngine.deriveCompositeSecretKey(rootSecret, pinFactor)
                try {
                    val wrapped = MoriyumiSecurityEngine.wrapKey(compositeKek, dek, AAD_PIN_DEK)
                    dataStore.edit { p ->
                        p[KEY_DEK_PIN_WRAPPED] = wrapped
                        p[KEY_DEK_SALT] = newSalt
                        p.remove(KEY_DEK_DEVICE_WRAPPED)
                    }
                    MoriyumiSecurityEngine.wipe(activeDek)
                    activeDek = dek.copyOf()
                    return true
                } finally {
                    MoriyumiSecurityEngine.wipe(pinFactor)
                    MoriyumiSecurityEngine.wipe(compositeKek)
                    MoriyumiSecurityEngine.wipe(dek)
                }
            } finally {
                MoriyumiSecurityEngine.wipe(rootSecret)
            }
        }

        val rootSecret = getOrCreateRootSecretLocked(prefs)
        val pinFactor = MoriyumiSecurityEngine.derivePinFactorBytes(pin, dekSalt)
        val compositeKek = MoriyumiSecurityEngine.deriveCompositeSecretKey(rootSecret, pinFactor)
        return try {
            val unwrapped = MoriyumiSecurityEngine.unwrapKey(compositeKek, pinWrapped, AAD_PIN_DEK).getOrNull()
                ?: return false
            MoriyumiSecurityEngine.wipe(activeDek)
            activeDek = unwrapped
            true
        } finally {
            MoriyumiSecurityEngine.wipe(rootSecret)
            MoriyumiSecurityEngine.wipe(pinFactor)
            MoriyumiSecurityEngine.wipe(compositeKek)
        }
    }

    /**
     * When disabling vault PIN lock, re-wraps the DEK under device Keystore root
     * so secret notes remain encrypted at rest on disk without losing access.
     */
    suspend fun downgradePinToDeviceKeystore() {
        lock.withLock {
            val dek = activeDek?.copyOf() ?: return@withLock
        val prefs = dataStore.data.first()
        val rootSecret = getOrCreateRootSecretLocked(prefs)
        val devKek = MoriyumiSecurityEngine.deriveCompositeSecretKey(
            rootSecret,
            DEVICE_ONLY_FACTOR.toByteArray(Charsets.UTF_8),
        )
        try {
            val wrapped = MoriyumiSecurityEngine.wrapKey(devKek, dek, AAD_DEVICE_DEK)
            dataStore.edit { p ->
                p[KEY_DEK_DEVICE_WRAPPED] = wrapped
                p.remove(KEY_DEK_PIN_WRAPPED)
                p.remove(KEY_DEK_SALT)
            }
        } finally {
            MoriyumiSecurityEngine.wipe(dek)
            MoriyumiSecurityEngine.wipe(rootSecret)
            MoriyumiSecurityEngine.wipe(devKek)
        }
        }
    }

    /** Enables optional Recovery Key wrapping for the currently unlocked DEK. */
    suspend fun enableOptionalRecoveryKey(): Result<String> = lock.withLock {
        runCatching {
            val dek = activeDek?.copyOf()
                ?: error(tr("يجب فتح القفل أولاً لتوليد مفتاح الاسترداد"))
            val recoveryKey = MoriyumiSecurityEngine.generateRecoveryKey()
            val salt = MoriyumiSecurityEngine.generateSaltHex(16)
            val recKek = MoriyumiSecurityEngine.deriveRecoveryKek(recoveryKey, salt)
            try {
                val wrapped = MoriyumiSecurityEngine.wrapKey(recKek, dek, AAD_RECOVERY_DEK)
                dataStore.edit { p ->
                    p[KEY_DEK_RECOVERY_WRAPPED] = wrapped
                    p[KEY_RECOVERY_SALT] = salt
                }
                recoveryKey
            } finally {
                MoriyumiSecurityEngine.wipe(dek)
                MoriyumiSecurityEngine.wipe(recKek)
            }
        }
    }

    /** Recovers the DEK using the user's optional recovery key and re-wraps under a new PIN. */
    suspend fun recoverWithRecoveryKey(recoveryKey: String, newPin: String): Result<Unit> = lock.withLock {
        runCatching {
            require(MoriyumiSecurityEngine.validateNewPin(newPin)) { tr("الرمز الجديد يجب أن يكون 6 خانات على الأقل") }
            val prefs = dataStore.data.first()
            val wrapped = prefs[KEY_DEK_RECOVERY_WRAPPED]
                ?: error(tr("لم يتم تفعيل مفتاح استرداد سابقاً"))
            val salt = prefs[KEY_RECOVERY_SALT]
                ?: error(tr("بيانات مفتاح الاسترداد غير مكتملة"))
            val recKek = MoriyumiSecurityEngine.deriveRecoveryKek(recoveryKey, salt)
            val dek = try {
                MoriyumiSecurityEngine.unwrapKey(recKek, wrapped, AAD_RECOVERY_DEK).getOrThrow()
            } finally {
                MoriyumiSecurityEngine.wipe(recKek)
            }
            val rootSecret = getOrCreateRootSecretLocked(prefs)
            val newDekSalt = MoriyumiSecurityEngine.generateSaltHex(16)
            val pinFactor = MoriyumiSecurityEngine.derivePinFactorBytes(newPin, newDekSalt)
            val compositeKek = MoriyumiSecurityEngine.deriveCompositeSecretKey(rootSecret, pinFactor)
            try {
                val pinWrapped = MoriyumiSecurityEngine.wrapKey(compositeKek, dek, AAD_PIN_DEK)
                dataStore.edit { p ->
                    p[KEY_DEK_PIN_WRAPPED] = pinWrapped
                    p[KEY_DEK_SALT] = newDekSalt
                    p.remove(KEY_DEK_DEVICE_WRAPPED)
                }
                MoriyumiSecurityEngine.wipe(activeDek)
                activeDek = dek.copyOf()
            } finally {
                MoriyumiSecurityEngine.wipe(dek)
                MoriyumiSecurityEngine.wipe(rootSecret)
                MoriyumiSecurityEngine.wipe(pinFactor)
                MoriyumiSecurityEngine.wipe(compositeKek)
            }
        }
    }

    /**
     * Enables biometric-assisted DEK unwrapping using a second AndroidKeyStore key.
     * Note: Biometric key wraps the DEK directly under hardware Keystore protection.
     */
    suspend fun syncBiometricWrappedDek() {
        lock.withLock {
            val dek = activeDek?.copyOf() ?: return@withLock
        try {
            val bioKey = getOrCreateKeystoreKey(KEYSTORE_BIO_ALIAS)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, bioKey)
            val ct = cipher.doFinal(dek)
            val envelope = "KS1:${cipher.iv.toHex()}:${ct.toHex()}"
            dataStore.edit { p -> p[KEY_DEK_BIO_WRAPPED] = envelope }
        } catch (_: Throwable) {
            // Gracefully skip if device lacks biometric keystore capability
        } finally {
            MoriyumiSecurityEngine.wipe(dek)
        }
        }
    }

    suspend fun hasBiometricWrappedDek(): Boolean = lock.withLock {
        !dataStore.data.first()[KEY_DEK_BIO_WRAPPED].isNullOrBlank()
    }

    suspend fun prepareBiometricDecryptCipher(): Cipher? = lock.withLock {
        val prefs = dataStore.data.first()
        val envelope = prefs[KEY_DEK_BIO_WRAPPED] ?: return null
        val parts = envelope.split(":")
        if (parts.size != 3 || parts[0] != "KS1") return null
        return runCatching {
            val iv = parts[1].hexToBytes()
            val bioKey = getOrCreateKeystoreKey(KEYSTORE_BIO_ALIAS)
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.DECRYPT_MODE, bioKey, GCMParameterSpec(128, iv))
            }
        }.getOrNull()
    }

    suspend fun unlockWithBiometricCipher(authenticatedCipher: Cipher?): Boolean = lock.withLock {
        val prefs = dataStore.data.first()
        val envelope = prefs[KEY_DEK_BIO_WRAPPED] ?: return false
        val parts = envelope.split(":")
        if (parts.size != 3 || parts[0] != "KS1") return false
        val cipher = authenticatedCipher ?: return false
        return runCatching {
            val ct = parts[2].hexToBytes()
            val dek = cipher.doFinal(ct)
            MoriyumiSecurityEngine.wipe(activeDek)
            activeDek = dek
            true
        }.getOrDefault(false)
    }

    private suspend fun getOrCreateRootSecretLocked(prefs: Preferences): ByteArray {
        val wrapped = prefs[KEY_ROOT_SECRET_WRAPPED]
        val ksKey = getOrCreateKeystoreKey(KEYSTORE_ROOT_ALIAS)
        if (!wrapped.isNullOrBlank()) {
            val parts = wrapped.split(":")
            if (parts.size == 3 && parts[0] == "KS1") {
                val decrypted = runCatching {
                    val iv = parts[1].hexToBytes()
                    val ct = parts[2].hexToBytes()
                    val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                    cipher.init(Cipher.DECRYPT_MODE, ksKey, GCMParameterSpec(128, iv))
                    cipher.doFinal(ct)
                }.getOrNull()
                if (decrypted != null && decrypted.size == 32) return decrypted
            }
        }
        val freshRoot = MoriyumiSecurityEngine.generateRandomKeyBytes(32)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, ksKey)
        val ct = cipher.doFinal(freshRoot)
        val newWrapped = "KS1:${cipher.iv.toHex()}:${ct.toHex()}"
        dataStore.edit { p -> p[KEY_ROOT_SECRET_WRAPPED] = newWrapped }
        return freshRoot
    }

    private fun getOrCreateKeystoreKey(alias: String): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (ks.getKey(alias, null) as? SecretKey)?.let { return it }
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_ROOT_ALIAS = "moriyumi_secret_root_v1"
        private const val KEYSTORE_BIO_ALIAS = "moriyumi_secret_bio_v1"
        private const val DEVICE_ONLY_FACTOR = "VAELITH-DEVICE-KEYSTORE-ONLY-V1"
        private const val AAD_PIN_DEK = "VAELITH-PIN-DEK-V1"
        private const val AAD_DEVICE_DEK = "VAELITH-DEVICE-DEK-V1"
        private const val AAD_RECOVERY_DEK = "VAELITH-RECOVERY-DEK-V1"

        private val KEY_ROOT_SECRET_WRAPPED = stringPreferencesKey("sec_root_wrapped_ks1")
        private val KEY_DEK_PIN_WRAPPED = stringPreferencesKey("sec_dek_pin_wrapped")
        private val KEY_DEK_DEVICE_WRAPPED = stringPreferencesKey("sec_dek_device_wrapped")
        private val KEY_DEK_BIO_WRAPPED = stringPreferencesKey("sec_dek_bio_wrapped")
        private val KEY_DEK_RECOVERY_WRAPPED = stringPreferencesKey("sec_dek_recovery_wrapped")
        private val KEY_DEK_SALT = stringPreferencesKey("sec_dek_salt_hex")
        private val KEY_RECOVERY_SALT = stringPreferencesKey("sec_recovery_salt_hex")
    }
}
