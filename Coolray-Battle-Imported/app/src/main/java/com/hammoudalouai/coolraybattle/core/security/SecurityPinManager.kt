package com.hammoudalouai.coolraybattle.core.security

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local security & privacy policy manager (Section 25).
 * - Protects sensitive actions (Mode 04 DTC clear, backup import/delete, protected settings) behind optional local PIN.
 * - Enforces PBKDF2WithHmacSHA256 hashing (falling back to salted SHA-256 on constrained JVMs) and lockout rate-limiting.
 * - Controls cloud upload opt-ins without blocking any local functionality.
 */
class SecurityPinManager(private val context: Context) {

    private val prefs by lazy {
        context.getSharedPreferences("coolray_security_prefs", Context.MODE_PRIVATE)
    }

    fun isPinConfigured(): Boolean = !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty()

    fun isCloudPrivacyAllowed(): Boolean = prefs.getBoolean(KEY_ALLOW_CLOUD_AI, true)

    fun setCloudPrivacyAllowed(allowed: Boolean) {
        prefs.edit().putBoolean(KEY_ALLOW_CLOUD_AI, allowed).apply()
    }

    fun setPin(rawPin: String): Boolean {
        val clean = rawPin.trim()
        if (clean.length !in 4..8 || !clean.all { it.isDigit() }) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        val digest = hashPin(clean, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, digest)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
            .apply()
        return true
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL_MS, 0L)
            .apply()
    }

    fun verifyPin(rawPin: String, nowMs: Long = System.currentTimeMillis()): PinVerifyResult {
        if (!isPinConfigured()) return PinVerifyResult.Verified
        val lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL_MS, 0L)
        if (nowMs < lockoutUntil) {
            val secs = ((lockoutUntil - nowMs) / 1000L).coerceAtLeast(1L)
            return PinVerifyResult.LockedOut(secs)
        }
        val salt = prefs.getString(KEY_PIN_SALT, "") ?: ""
        val expected = prefs.getString(KEY_PIN_HASH, "") ?: ""
        val actual = hashPin(rawPin.trim(), salt)
        return if (MessageDigest.isEqual(actual.toByteArray(), expected.toByteArray())) {
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, 0).putLong(KEY_LOCKOUT_UNTIL_MS, 0L).apply()
            PinVerifyResult.Verified
        } else {
            val attempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            val lockUntil = if (attempts >= 5) nowMs + 30_000L else 0L
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, attempts)
                .putLong(KEY_LOCKOUT_UNTIL_MS, lockUntil)
                .apply()
            PinVerifyResult.Invalid(attemptsRemaining = (5 - attempts).coerceAtLeast(0))
        }
    }

    companion object {
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKOUT_UNTIL_MS = "lockout_until_ms"
        private const val KEY_ALLOW_CLOUD_AI = "allow_cloud_ai"

        fun hashPin(pin: String, saltHex: String): String {
            return runCatching {
                val spec = PBEKeySpec(pin.toCharArray(), saltHex.toByteArray(), 10_000, 256)
                SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded.toHex()
            }.getOrElse {
                MessageDigest.getInstance("SHA-256")
                    .digest("$saltHex:$pin".toByteArray(Charsets.UTF_8))
                    .toHex()
            }
        }

        private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
    }
}

sealed interface PinVerifyResult {
    data object Verified : PinVerifyResult
    data class Invalid(val attemptsRemaining: Int) : PinVerifyResult
    data class LockedOut(val secondsRemaining: Long) : PinVerifyResult
}
