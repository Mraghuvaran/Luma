package com.example.service

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.security.SecureRandom
import java.security.spec.InvalidKeySpecException
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Shared PBKDF2 work factor for every Luma secret (PIN and local account
 * passwords). 600,000 iterations of PBKDF2WithHmacSHA256 matches current
 * OWASP guidance. Kept in one place so both security managers stay in sync.
 */
internal const val LUMA_PBKDF2_ITERATIONS = 600_000

/** Shared preferences file holding the PIN material and local account verifiers. */
internal const val LUMA_SECURITY_PREFS_FILE = "luma_sovereign_security_prefs"

private const val PBKDF2_KEY_BITS = 256

/**
 * Derives a PBKDF2-HMAC-SHA256 key for [secret] using [salt] and [iterations].
 * Returns null when the platform crypto provider cannot produce the algorithm.
 */
internal fun derivePbkdf2Key(secret: String, salt: ByteArray, iterations: Int): ByteArray? {
    return try {
        val spec = PBEKeySpec(secret.toCharArray(), salt, iterations, PBKDF2_KEY_BITS)
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    } catch (e: NoSuchAlgorithmException) {
        null
    } catch (e: InvalidKeySpecException) {
        null
    }
}

/**
 * Sovereign PIN Security Manager.
 *
 * Stores only a PBKDF2-HMAC-SHA256 hash of the 4-digit PIN with a 16-byte
 * random salt. Verification is constant-time ([MessageDigest.isEqual]) and
 * rate-limited: after 5 consecutive failures the PIN is locked for 30 seconds,
 * the delay doubles with each further failure and is capped at 5 minutes.
 *
 * Lockout state (failed attempt count + unlock deadline) is persisted in the
 * same preferences file so it survives process death. The deadline uses wall
 * clock time ([System.currentTimeMillis]) rather than elapsed-realtime because
 * it must keep counting across reboots; setting the clock back can only extend
 * a lockout, never shorten it.
 *
 * The platform keystore is not used here; callers must not assume the
 * preferences file itself is encrypted at rest (it is excluded from backups).
 *
 * PBKDF2 key derivation is CPU-bound (600k iterations), so [setPin] and
 * [verifyPin] are `suspend` functions that run the derivation on
 * [Dispatchers.Default]. Cheap preference reads ([isPinSet],
 * [lockoutRemainingMs]) stay synchronous.
 *
 * @param clock time source, overridable for tests. Defaults to wall clock.
 * @param pbkdf2Iterations PBKDF2 work factor, overridable for tests.
 */
class PinSecurityManager @JvmOverloads constructor(
    context: Context,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val pbkdf2Iterations: Int = LUMA_PBKDF2_ITERATIONS
) {

    private val prefs = context.getSharedPreferences(LUMA_SECURITY_PREFS_FILE, Context.MODE_PRIVATE)

    companion object {
        private const val KEY_PIN_HASH = "luma_pin_hash_v1"
        private const val KEY_PIN_SALT = "luma_pin_salt_v1"
        private const val KEY_PIN_ENABLED = "luma_pin_enabled_v1"
        private const val KEY_FAILED_ATTEMPTS = "luma_pin_failed_attempts_v1"
        private const val KEY_LOCKOUT_UNTIL = "luma_pin_lockout_until_v1"
        private const val KEY_LENGTH = 256

        /** Consecutive failures before the first lockout. */
        private const val FAILURE_THRESHOLD = 5

        /** Lockout after the threshold is reached; doubles per extra failure. */
        private const val BASE_LOCKOUT_MS = 30_000L

        /** Upper bound for the exponential backoff. */
        private const val MAX_LOCKOUT_MS = 300_000L

        /**
         * Lockout duration for [failures] consecutive failures:
         * 0 below the threshold, then 30s, 60s, 120s, 240s… capped at 5 minutes.
         */
        internal fun lockoutDurationMs(failures: Int): Long {
            if (failures < FAILURE_THRESHOLD) return 0L
            val shift = (failures - FAILURE_THRESHOLD).coerceAtMost(10)
            return minOf(BASE_LOCKOUT_MS * (1L shl shift), MAX_LOCKOUT_MS)
        }
    }

    /**
     * Checks if a PIN has been configured and is currently enabled.
     */
    fun isPinSet(): Boolean {
        val hasHash = prefs.getString(KEY_PIN_HASH, null) != null
        val isEnabled = prefs.getBoolean(KEY_PIN_ENABLED, true)
        return hasHash && isEnabled
    }

    /** Alias of [isPinSet] for UI call sites. */
    fun isPinConfigured(): Boolean = isPinSet()

    /**
     * Stores a new 4-digit PIN with a fresh random salt and PBKDF2 hash,
     * resetting any failure counter or lockout from the previous PIN.
     *
     * Suspend: the PBKDF2 derivation runs on [Dispatchers.Default] so this
     * never blocks a caller on the main thread.
     */
    suspend fun setPin(pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            return false
        }

        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)

        val hash = withContext(Dispatchers.Default) {
            derivePbkdf2Key(pin, salt, pbkdf2Iterations)
        } ?: return false

        val saltEncoded = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashEncoded = Base64.encodeToString(hash, Base64.NO_WRAP)

        prefs.edit()
            .putString(KEY_PIN_HASH, hashEncoded)
            .putString(KEY_PIN_SALT, saltEncoded)
            .putBoolean(KEY_PIN_ENABLED, true)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()

        return true
    }

    /**
     * Verifies an entered PIN against the stored PBKDF2 hash and salt.
     *
     * Suspend: the PBKDF2 derivation runs on [Dispatchers.Default] so this
     * never blocks a caller on the main thread.
     *
     * While a lockout is active this returns false immediately and the attempt
     * does not extend the lockout. Every other rejected attempt is recorded and
     * feeds the exponential backoff; a successful verification resets it.
     */
    suspend fun verifyPin(enteredPin: String): Boolean {
        if (lockoutRemainingMs() > 0L) return false

        val storedHashEncoded = prefs.getString(KEY_PIN_HASH, null) ?: return false
        val storedSaltEncoded = prefs.getString(KEY_PIN_SALT, null) ?: return false

        val computedHash: ByteArray?
        val storedHash: ByteArray?
        try {
            val storedSalt = Base64.decode(storedSaltEncoded, Base64.NO_WRAP)
            storedHash = Base64.decode(storedHashEncoded, Base64.NO_WRAP)
            computedHash = if (enteredPin.length == 4) {
                withContext(Dispatchers.Default) {
                    derivePbkdf2Key(enteredPin, storedSalt, pbkdf2Iterations)
                }
            } else {
                null
            }
        } catch (e: CancellationException) {
            // Cancellation is not a failed attempt; let it propagate.
            throw e
        } catch (e: Exception) {
            recordFailure()
            return false
        }

        // Constant-time comparison so response time does not leak hash prefix.
        val matches = computedHash != null && MessageDigest.isEqual(computedHash, storedHash)
        if (matches) {
            resetFailures()
            return true
        }
        recordFailure()
        return false
    }

    /**
     * Milliseconds until an active lockout expires, or 0 when not locked out.
     * Suitable for driving a countdown in the UI.
     */
    fun lockoutRemainingMs(): Long {
        val until = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)
        return (until - clock()).coerceAtLeast(0L)
    }

    /**
     * Records a failed PIN attempt, arming or extending the exponential
     * lockout once the failure threshold is reached.
     */
    fun recordFailure() {
        val failures = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
        val editor = prefs.edit().putInt(KEY_FAILED_ATTEMPTS, failures)
        val lockout = lockoutDurationMs(failures)
        if (lockout > 0L) {
            editor.putLong(KEY_LOCKOUT_UNTIL, clock() + lockout)
        }
        editor.apply()
    }

    /** Clears the failure counter and any active lockout. */
    fun resetFailures() {
        prefs.edit()
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .apply()
    }

    /**
     * Disables or clears the stored PIN along with its throttle state.
     */
    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .remove(KEY_FAILED_ATTEMPTS)
            .remove(KEY_LOCKOUT_UNTIL)
            .putBoolean(KEY_PIN_ENABLED, false)
            .apply()
    }
}
