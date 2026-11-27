package com.loopguy.privatespace

import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.ByteBuffer
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import java.security.SecureRandom

internal sealed interface PinCheckResult {
    data object Success : PinCheckResult
    data object Incorrect : PinCheckResult
    data class Locked(val remainingMs: Long) : PinCheckResult
    data object NotConfigured : PinCheckResult
    data object KeyUnavailable : PinCheckResult
    data object InvalidNewPin : PinCheckResult
}

internal class PinLockRepository(context: Context) {
    private val preferencesContext = context.applicationContext
    private val preferences = preferencesContext
        .getSharedPreferences("private_space_lock", Context.MODE_PRIVATE)

    fun isConfigured(): Boolean =
        preferences.contains(KEY_SALT) && preferences.contains(KEY_VERIFIER)

    @Synchronized
    fun setPin(pin: String): Boolean {
        if (!PinLockPolicy.isValidPin(pin)) return false
        return try {
            val salt = ByteArray(32).also(SecureRandom()::nextBytes)
            val verifier = calculateVerifier(salt, pin)
            preferences.edit()
                .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
                .putString(KEY_VERIFIER, Base64.encodeToString(verifier, Base64.NO_WRAP))
                .putInt(KEY_FAILURES, 0)
                .remove(KEY_LOCKOUT_DEADLINE)
                .remove(KEY_LOCKOUT_DURATION)
                .remove(KEY_LOCKOUT_BOOT_COUNT)
                .commit()
        } catch (_: Exception) {
            false
        }
    }

    @Synchronized
    fun changePin(
        currentPin: String,
        newPin: String,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): PinCheckResult {
        if (!PinLockPolicy.isValidPin(newPin)) return PinCheckResult.InvalidNewPin
        val currentResult = verify(currentPin, nowElapsedMs)
        if (currentResult != PinCheckResult.Success) return currentResult
        return if (setPin(newPin)) PinCheckResult.Success else PinCheckResult.KeyUnavailable
    }

    fun isBiometricEnabled(): Boolean = preferences.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    @Synchronized
    fun setBiometricEnabled(pin: String, enabled: Boolean): PinCheckResult {
        val result = verify(pin)
        if (result != PinCheckResult.Success) return result
        return try {
            if (enabled) loadOrCreateBiometricKey() else deleteBiometricKey()
            val saved = preferences.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).commit()
            if (saved) PinCheckResult.Success else PinCheckResult.KeyUnavailable
        } catch (_: Exception) {
            PinCheckResult.KeyUnavailable
        }
    }

    @Synchronized
    fun createBiometricCipher(): Cipher? {
        return try {
            val key = loadBiometricKey() ?: return null
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, key)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun completeBiometricAuthentication(cipher: Cipher): Boolean = try {
        val challenge = ByteArray(32).also(SecureRandom()::nextBytes)
        cipher.doFinal(challenge).isNotEmpty()
    } catch (_: Exception) {
        false
    }

    @Synchronized
    fun disableBiometricAfterKeyFailure() {
        preferences.edit().putBoolean(KEY_BIOMETRIC_ENABLED, false).commit()
        deleteBiometricKey()
    }

    private fun loadBiometricKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(BIOMETRIC_KEY_ALIAS, null) as? SecretKey
    }

    private fun loadOrCreateBiometricKey(): SecretKey {
        loadBiometricKey()?.let { return it }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                BIOMETRIC_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setUserAuthenticationRequired(true)
                .setUserAuthenticationParameters(0, KeyProperties.AUTH_BIOMETRIC_STRONG)
                .setInvalidatedByBiometricEnrollment(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun deleteBiometricKey() {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        if (keyStore.containsAlias(BIOMETRIC_KEY_ALIAS)) keyStore.deleteEntry(BIOMETRIC_KEY_ALIAS)
    }

    @Synchronized
    fun verify(
        pin: String,
        nowElapsedMs: Long = SystemClock.elapsedRealtime()
    ): PinCheckResult {
        if (!isConfigured()) return PinCheckResult.NotConfigured
        val bootCount = Settings.Global.getInt(
            preferencesContext.contentResolver,
            Settings.Global.BOOT_COUNT,
            0
        )
        val storedDuration = preferences.getLong(KEY_LOCKOUT_DURATION, 0L)
        val storedBootCount = preferences.getInt(KEY_LOCKOUT_BOOT_COUNT, bootCount)
        val remainingMs = PinLockPolicy.lockoutRemainingMs(
            storedDeadlineElapsedMs = preferences.getLong(KEY_LOCKOUT_DEADLINE, 0L),
            storedDurationMs = storedDuration,
            storedBootCount = storedBootCount,
            currentElapsedMs = nowElapsedMs,
            currentBootCount = bootCount
        )
        if (remainingMs > 0L) {
            if (storedBootCount != bootCount) {
                preferences.edit()
                    .putInt(KEY_LOCKOUT_BOOT_COUNT, bootCount)
                    .putLong(KEY_LOCKOUT_DEADLINE, nowElapsedMs + remainingMs)
                    .commit()
            }
            return PinCheckResult.Locked(remainingMs)
        }
        if (!PinLockPolicy.isValidPin(pin)) return recordFailure(nowElapsedMs, bootCount)

        return try {
            val salt = Base64.decode(preferences.getString(KEY_SALT, null), Base64.NO_WRAP)
            val expected = Base64.decode(preferences.getString(KEY_VERIFIER, null), Base64.NO_WRAP)
            val actual = calculateVerifier(salt, pin)
            if (MessageDigest.isEqual(expected, actual)) {
                preferences.edit()
                    .putInt(KEY_FAILURES, 0)
                    .remove(KEY_LOCKOUT_DEADLINE)
                    .remove(KEY_LOCKOUT_DURATION)
                    .remove(KEY_LOCKOUT_BOOT_COUNT)
                    .commit()
                PinCheckResult.Success
            } else {
                recordFailure(nowElapsedMs, bootCount)
            }
        } catch (_: Exception) {
            PinCheckResult.KeyUnavailable
        }
    }

    private fun recordFailure(nowElapsedMs: Long, bootCount: Int): PinCheckResult {
        val failures = preferences.getInt(KEY_FAILURES, 0) + 1
        val duration = PinLockPolicy.lockoutDurationMs(failures)
        val editor = preferences.edit().putInt(KEY_FAILURES, failures)
        if (duration > 0L) {
            editor.putLong(KEY_LOCKOUT_DEADLINE, nowElapsedMs + duration)
                .putLong(KEY_LOCKOUT_DURATION, duration)
                .putInt(KEY_LOCKOUT_BOOT_COUNT, bootCount)
        }
        editor.commit()
        return if (duration > 0L) PinCheckResult.Locked(duration) else PinCheckResult.Incorrect
    }

    private fun calculateVerifier(salt: ByteArray, pin: String): ByteArray {
        val key = loadOrCreateKey()
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(key)
        val pinBytes = pin.toByteArray(Charsets.UTF_8)
        val input = ByteBuffer.allocate(salt.size + pinBytes.size)
            .put(salt)
            .put(pinBytes)
            .array()
        return mac.doFinal(input)
    }

    private fun loadOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_HMAC_SHA256,
            ANDROID_KEYSTORE
        )
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY
            ).setDigests(KeyProperties.DIGEST_SHA256).build()
        )
        return generator.generateKey()
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "private_space_pin_hmac_v1"
        private const val BIOMETRIC_KEY_ALIAS = "private_space_biometric_aes_v2"
        private const val KEY_SALT = "pin_salt"
        private const val KEY_VERIFIER = "pin_verifier"
        private const val KEY_FAILURES = "failed_attempts"
        private const val KEY_LOCKOUT_DEADLINE = "lockout_deadline_elapsed"
        private const val KEY_LOCKOUT_DURATION = "lockout_duration"
        private const val KEY_LOCKOUT_BOOT_COUNT = "lockout_boot_count"
        private const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
    }
}
