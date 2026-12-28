package com.example.service

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Local (no-Firebase) account mode of [AuthManager].
 *
 * The default build ships without google-services.json, so these paths are the
 * production behaviour: sign-up must persist a real PBKDF2 verifier, sign-in
 * must reject unknown emails and wrong passwords, and no cloud session may be
 * fabricated.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AuthManagerLocalModeTest {

    private lateinit var context: Context
    private lateinit var auth: AuthManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(LUMA_SECURITY_PREFS_FILE, Context.MODE_PRIVATE)
            .edit().clear().commit()
        auth = AuthManager(context, pbkdf2Iterations = 10_000)
    }

    @Test
    fun `cloud auth is honestly unavailable without firebase config`() {
        assertFalse(auth.isCloudAuthAvailable)
    }

    @Test
    fun `sign up creates a local-only account`() {
        var result: Result<LumaUser>? = null
        auth.signUpWithEmail("Ada@example.com", "hunter2secret") { result = it }

        val user = result!!.getOrNull()
        assertNotNull(user)
        assertTrue(user!!.isLocalOnly)
        assertFalse(user.isAnonymous)
        assertEquals("local_${"ada@example.com".hashCode()}", user.uid)
        assertEquals(AuthUiState.Authenticated(user), auth.authUiState.value)
    }

    @Test
    fun `sign up rejects an existing email`() {
        var first: Result<LumaUser>? = null
        auth.signUpWithEmail("ada@example.com", "hunter2secret") { first = it }
        assertTrue(first!!.isSuccess)

        var second: Result<LumaUser>? = null
        auth.signUpWithEmail("ADA@example.com", "different-pass") { second = it }

        assertTrue(second!!.isFailure)
        assertTrue(second.exceptionOrNull()!!.message!!.contains("already exists"))
        assertTrue(auth.authUiState.value is AuthUiState.Error)
    }

    @Test
    fun `sign in rejects a wrong password`() {
        var signUp: Result<LumaUser>? = null
        auth.signUpWithEmail("ada@example.com", "hunter2secret") { signUp = it }
        assertTrue(signUp!!.isSuccess)

        auth.signOut()
        var signIn: Result<LumaUser>? = null
        auth.signInWithEmail("ada@example.com", "wrong-password") { signIn = it }

        assertTrue(signIn!!.isFailure)
        assertEquals("Password doesn't match.", signIn.exceptionOrNull()!!.message)
        assertTrue(auth.authUiState.value is AuthUiState.Error)
        // No session was fabricated for the rejected attempt.
        assertNull(auth.currentUser.value)
    }

    @Test
    fun `sign in rejects an unknown email`() {
        var result: Result<LumaUser>? = null
        auth.signInWithEmail("nobody@example.com", "whatever123") { result = it }

        assertTrue(result!!.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.contains("No local account"))
        assertTrue(auth.authUiState.value is AuthUiState.Error)
    }

    @Test
    fun `sign in accepts the correct password with a stable uid`() {
        var signUp: Result<LumaUser>? = null
        auth.signUpWithEmail("ada@example.com", "hunter2secret") { signUp = it }
        val createdUid = signUp!!.getOrNull()!!.uid

        auth.signOut()
        var signIn: Result<LumaUser>? = null
        auth.signInWithEmail("ada@example.com", "hunter2secret") { signIn = it }

        val user = signIn!!.getOrNull()
        assertNotNull(user)
        assertEquals(createdUid, user!!.uid)
        assertTrue(user.isLocalOnly)
        assertFalse(auth.isCloudAuthAvailable)
    }

    @Test
    fun `sign out clears the local session`() {
        var result: Result<LumaUser>? = null
        auth.signUpWithEmail("ada@example.com", "hunter2secret") { result = it }
        assertTrue(result!!.isSuccess)

        auth.signOut()
        assertNull(auth.currentUser.value)
        assertEquals(AuthUiState.Idle, auth.authUiState.value)
    }
}
