package com.example.service

import android.content.Context
import android.util.Base64
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.security.spec.InvalidKeySpecException
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Sovereign PIN Security Manager.
 * Derives a cryptographically strong hash using PBKDF2 with HMAC-SHA256,
 * 10,000 iterations, and a 16-byte random salt.
 */
class PinSecurityManager(context: Context) {

    private val prefs = context.getSharedPreferences("luma_sovereign_security_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_PIN_HASH = "luma_pin_hash_v1"
        private const val KEY_PIN_SALT = "luma_pin_salt_v1"
        private const val KEY_PIN_ENABLED = "luma_pin_enabled_v1"
        private const val ITERATION_COUNT = 10000
        private const val KEY_LENGTH = 256
    }

    /**
     * Checks if a PIN has been configured and is currently enabled.
     */
    fun isPinSet(): Boolean {
        val hasHash = prefs.getString(KEY_PIN_HASH, null) != null
        val isEnabled = prefs.getBoolean(KEY_PIN_ENABLED, true)
        return hasHash && isEnabled
    }

    /**
     * Stores a new 4-digit PIN with a fresh random salt and PBKDF2 hash.
     */
    fun setPin(pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            return false
        }

        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)

        val hash = hashPin(pin, salt) ?: return false

        val saltEncoded = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashEncoded = Base64.encodeToString(hash, Base64.NO_WRAP)

        prefs.edit()
            .putString(KEY_PIN_HASH, hashEncoded)
            .putString(KEY_PIN_SALT, saltEncoded)
            .putBoolean(KEY_PIN_ENABLED, true)
            .apply()

        return true
    }

    /**
     * Verifies an entered PIN against the stored PBKDF2 hash and salt.
     */
    fun verifyPin(enteredPin: String): Boolean {
        if (enteredPin.length != 4) return false

        val storedHashEncoded = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val storedSaltEncoded = prefs.getString(KEY_PIN_SALT, null) ?: return false

        return try {
            val storedSalt = Base64.decode(storedSaltEncoded, Base64.NO_WRAP)
            val storedHash = Base64.decode(storedHashEncoded, Base64.NO_WRAP)

            val computedHash = hashPin(enteredPin, storedSalt) ?: return false
            computedHash.contentEquals(storedHash)
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Disables or clears the stored PIN.
     */
    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .putBoolean(KEY_PIN_ENABLED, false)
            .apply()
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray? {
        return try {
            val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATION_COUNT, KEY_LENGTH)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            factory.generateSecret(spec).encoded
        } catch (e: NoSuchAlgorithmException) {
            null
        } catch (e: InvalidKeySpecException) {
            null
        }
    }
}
