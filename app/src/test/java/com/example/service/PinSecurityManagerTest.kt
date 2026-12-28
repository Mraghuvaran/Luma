package com.example.service

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Lockout / exponential-backoff behaviour of [PinSecurityManager].
 *
 * [PinSecurityManager.setPin] and [PinSecurityManager.verifyPin] are `suspend`
 * because the PBKDF2 derivation runs on `Dispatchers.Default`, so the tests
 * drive them through [runBlocking].
 *
 * The clock and PBKDF2 work factor are injected through constructor defaults so
 * the backoff schedule can be exercised deterministically and quickly; shipping
 * call sites keep using `PinSecurityManager(context)` with the 600k default.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PinSecurityManagerTest {

    private lateinit var context: Context
    private var now = 1_700_000_000_000L
    private lateinit var pin: PinSecurityManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        now = 1_700_000_000_000L
        // Prefs may be shared between tests in the same sandbox; start clean.
        context.getSharedPreferences(LUMA_SECURITY_PREFS_FILE, Context.MODE_PRIVATE)
            .edit().clear().commit()
        pin = PinSecurityManager(context, clock = { now }, pbkdf2Iterations = 10_000)
    }

    @Test
    fun `shipping default PBKDF2 work factor is 600k iterations`() {
        assertEquals(600_000, LUMA_PBKDF2_ITERATIONS)
    }

    @Test
    fun `setPin and verifyPin round trip`() = runBlocking {
        assertTrue(pin.setPin("1234"))
        assertTrue(pin.isPinSet())
        assertTrue(pin.isPinConfigured())
        assertFalse(pin.verifyPin("9999"))
        assertTrue(pin.verifyPin("1234"))
        // A successful verification clears the failure counter.
        assertEquals(0L, pin.lockoutRemainingMs())
    }

    @Test
    fun `PIN set on one instance verifies on a fresh instance`() = runBlocking {
        assertTrue(pin.setPin("1234"))

        // A brand-new manager (fresh process) reads the same persisted material.
        val reopened = PinSecurityManager(context, clock = { now }, pbkdf2Iterations = 10_000)
        assertTrue(reopened.isPinSet())
        assertFalse(reopened.verifyPin("4321"))
        assertTrue(reopened.verifyPin("1234"))
        assertEquals(0L, reopened.lockoutRemainingMs())
    }

    @Test
    fun `five failures trigger 30s lockout that doubles and caps at five minutes`() = runBlocking {
        pin.setPin("1234")

        repeat(5) { assertFalse(pin.verifyPin("0000")) }
        assertEquals(30_000L, pin.lockoutRemainingMs())
        // Locked: any attempt is refused and does not extend the lockout.
        now += 10_000L
        assertFalse(pin.verifyPin("1234"))
        assertEquals(20_000L, pin.lockoutRemainingMs())

        now += 20_000L // lockout expired -> 6th failure arms 60s
        assertFalse(pin.verifyPin("0000"))
        assertEquals(60_000L, pin.lockoutRemainingMs())

        now += 60_000L
        assertFalse(pin.verifyPin("0000"))
        assertEquals(120_000L, pin.lockoutRemainingMs())

        now += 120_000L
        assertFalse(pin.verifyPin("0000"))
        assertEquals(240_000L, pin.lockoutRemainingMs())

        now += 240_000L
        assertFalse(pin.verifyPin("0000"))
        assertEquals(300_000L, pin.lockoutRemainingMs())

        now += 300_000L
        assertFalse(pin.verifyPin("0000"))
        // Cap holds: no further growth beyond 5 minutes.
        assertEquals(300_000L, pin.lockoutRemainingMs())
    }

    @Test
    fun `correct PIN after lockout resets the backoff`() = runBlocking {
        pin.setPin("1234")
        repeat(5) { assertFalse(pin.verifyPin("0000")) }
        assertEquals(30_000L, pin.lockoutRemainingMs())

        now += 30_000L
        assertTrue(pin.verifyPin("1234"))
        assertEquals(0L, pin.lockoutRemainingMs())

        // Counter reset: four fresh failures are not yet enough to lock.
        repeat(4) { assertFalse(pin.verifyPin("0000")) }
        assertEquals(0L, pin.lockoutRemainingMs())
        assertFalse(pin.verifyPin("0000"))
        assertEquals(30_000L, pin.lockoutRemainingMs())
    }

    @Test
    fun `malformed PIN attempts count as failures`() = runBlocking {
        pin.setPin("1234")
        repeat(4) { assertFalse(pin.verifyPin("12")) }
        assertEquals(0L, pin.lockoutRemainingMs())
        assertFalse(pin.verifyPin("12"))
        assertEquals(30_000L, pin.lockoutRemainingMs())
    }

    @Test
    fun `lockout survives process death through persisted prefs`() = runBlocking {
        pin.setPin("1234")
        repeat(5) { pin.recordFailure() }
        // A brand-new instance (fresh process) reads the persisted deadline.
        val reopened = PinSecurityManager(context, clock = { now }, pbkdf2Iterations = 10_000)
        assertEquals(30_000L, reopened.lockoutRemainingMs())

        reopened.resetFailures()
        assertEquals(0L, reopened.lockoutRemainingMs())
        assertEquals(0L, pin.lockoutRemainingMs())
    }

    @Test
    fun `clearPin removes material and throttle state`() = runBlocking {
        pin.setPin("1234")
        repeat(5) { pin.recordFailure() }
        pin.clearPin()
        assertFalse(pin.isPinSet())
        assertEquals(0L, pin.lockoutRemainingMs())
        assertFalse(pin.verifyPin("1234"))
    }
}
