package com.example.core.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic PIN verifier for Luma's two independent privacy locks:
 * 1. Whole App Lock
 * 2. Private Journal Lock
 *
 * Uses salted PBKDF2-HMAC-SHA256 (120,000 iterations) with constant-time comparison.
 * Never stores raw PINs and never exports PIN hashes in backups.
 */
object PrivacyLockCrypto {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class PinVerifier(val saltBase64: String, val hashBase64: String)

    fun createVerifier(pin: String): PinVerifier {
        require(pin.length in 4..12) { "PIN must be 4 to 12 characters." }
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = pbkdf2(pin.toCharArray(), salt)
        return PinVerifier(
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        )
    }

    fun verifyPin(pin: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (pin.isEmpty() || saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actual = pbkdf2(pin.toCharArray(), salt)
            MessageDigest.isEqual(actual, expected)
        } catch (_: Exception) {
            false
        }
    }

    /** Calculates cooldown milliseconds after failed attempts (rate limiting). */
    fun lockoutDurationMillis(failedAttempts: Int): Long {
        return when {
            failedAttempts < 3 -> 0L
            failedAttempts == 3 -> 15_000L
            failedAttempts == 4 -> 30_000L
            failedAttempts == 5 -> 60_000L
            else -> 300_000L
        }
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }
}
