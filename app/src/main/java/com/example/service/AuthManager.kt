package com.example.service

import android.content.Context
import android.util.Base64
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Sovereign User Profile representing either an authenticated cloud session
 * or a zero-leak local encrypted vault session.
 */
data class LumaUser(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val isAnonymous: Boolean = false,
    val isLocalOnly: Boolean = false
)

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Authenticated(val user: LumaUser) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

/**
 * Sovereign Auth Manager
 * Bridges Firebase Authentication and Android Credential Manager for secure,
 * privacy-first user sign-in.
 *
 * When Firebase is not configured (the default build ships without
 * google-services.json) this runs in honest local mode: accounts are real
 * PBKDF2 password verifiers stored on device, wrong passwords and duplicate
 * sign-ups are rejected, and no cloud session is ever fabricated.
 *
 * @param pbkdf2Iterations PBKDF2 work factor for local account verifiers,
 *   overridable for tests. Defaults to the shared [LUMA_PBKDF2_ITERATIONS].
 */
class AuthManager @JvmOverloads constructor(
    private val context: Context,
    private val pbkdf2Iterations: Int = LUMA_PBKDF2_ITERATIONS
) {

    private val tag = "LumaAuthManager"
    private val scope = CoroutineScope(Dispatchers.Main)

    companion object {
        // Local account material keyed by lowercased email in the shared
        // security prefs file; separate random salt per account.
        private const val KEY_LOCAL_HASH_PREFIX = "luma_local_auth_v1_"
        private const val KEY_LOCAL_SALT_PREFIX = "luma_local_auth_salt_v1_"
        private const val KEY_LOCAL_UID_PREFIX = "luma_local_auth_uid_v1_"
    }

    private val firebaseAuth: FirebaseAuth? = try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        FirebaseAuth.getInstance()
    } catch (e: Throwable) {
        Log.w(tag, "Firebase not initialized or missing google-services configuration: ${e.message}")
        null
    }

    private val _currentUser = MutableStateFlow<LumaUser?>(null)
    val currentUser: StateFlow<LumaUser?> = _currentUser.asStateFlow()

    private val _authUiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    /**
     * True only when Firebase Authentication is actually configured. The
     * default build has no google-services.json, so this is false and the UI
     * should label the mode honestly, e.g. "Local vault — cloud sign-in not
     * configured".
     */
    val isCloudAuthAvailable: Boolean
        get() = firebaseAuth != null

    private val localPrefs by lazy {
        context.getSharedPreferences(LUMA_SECURITY_PREFS_FILE, Context.MODE_PRIVATE)
    }

    init {
        // Observe existing session or initialize local vault
        firebaseAuth?.let { auth ->
            val user = auth.currentUser
            if (user != null) {
                val lumaUser = mapFirebaseUser(user)
                _currentUser.value = lumaUser
                _authUiState.value = AuthUiState.Authenticated(lumaUser)
            }
            auth.addAuthStateListener { updatedAuth ->
                val fbUser = updatedAuth.currentUser
                if (fbUser != null) {
                    val lumaUser = mapFirebaseUser(fbUser)
                    _currentUser.value = lumaUser
                    _authUiState.value = AuthUiState.Authenticated(lumaUser)
                } else if (_currentUser.value?.isLocalOnly != true) {
                    _currentUser.value = null
                    _authUiState.value = AuthUiState.Idle
                }
            }
        } ?: run {
            // Default to local sovereign vault session if Firebase is unavailable
            val localUser = LumaUser(
                uid = "sovereign_local_vault",
                email = "local.vault@device.internal",
                displayName = "Sovereign Local Vault",
                isAnonymous = true,
                isLocalOnly = true
            )
            _currentUser.value = localUser
            _authUiState.value = AuthUiState.Authenticated(localUser)
        }
    }

    /**
     * Sign In via Google using Android Credential Manager
     */
    suspend fun signInWithGoogle(activityContext: Context, serverClientId: String? = null): Result<LumaUser> {
        _authUiState.value = AuthUiState.Loading
        return try {
            val credentialManager = CredentialManager.create(activityContext)

            // Construct GoogleIdOption. If serverClientId is not set, use a fallback placeholder or web client ID
            val effectiveClientId = serverClientId?.takeIf { it.isNotBlank() } ?: "luma-personal-os-client"

            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(effectiveClientId)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(request = request, context = activityContext)
            val credential = result.credential

            if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                val idToken = googleIdTokenCredential.idToken

                if (firebaseAuth != null) {
                    val authCredential = GoogleAuthProvider.getCredential(idToken, null)
                    val authResult = firebaseAuth.signInWithCredential(authCredential).await()
                    val firebaseUser = authResult.user
                        ?: throw IllegalStateException("Firebase returned null user after Google sign-in")
                    val lumaUser = mapFirebaseUser(firebaseUser)
                    _currentUser.value = lumaUser
                    _authUiState.value = AuthUiState.Authenticated(lumaUser)
                    Result.success(lumaUser)
                } else {
                    // Firebase not active in this environment, authenticate locally with the retrieved identity
                    val localUser = LumaUser(
                        uid = googleIdTokenCredential.id,
                        email = googleIdTokenCredential.id,
                        displayName = googleIdTokenCredential.displayName ?: "Google User",
                        isAnonymous = false,
                        isLocalOnly = true
                    )
                    _currentUser.value = localUser
                    _authUiState.value = AuthUiState.Authenticated(localUser)
                    Result.success(localUser)
                }
            } else {
                throw IllegalStateException("Unexpected credential type received: ${credential.type}")
            }
        } catch (e: GetCredentialCancellationException) {
            _authUiState.value = AuthUiState.Idle
            Result.failure(e)
        } catch (e: Throwable) {
            Log.e(tag, "Google Sign-In failed", e)
            val msg = e.localizedMessage ?: "Google sign-in could not be completed."
            _authUiState.value = AuthUiState.Error(msg)
            Result.failure(e)
        }
    }

    /**
     * Sign In with Email & Password
     */
    fun signInWithEmail(email: String, pass: String, onResult: (Result<LumaUser>) -> Unit) {
        if (email.isBlank() || pass.length < 6) {
            val err = "Please provide a valid email and a password of at least 6 characters."
            _authUiState.value = AuthUiState.Error(err)
            onResult(Result.failure(IllegalArgumentException(err)))
            return
        }

        _authUiState.value = AuthUiState.Loading

        if (firebaseAuth == null) {
            // Honest local mode: verify against the stored PBKDF2 verifier.
            val normalizedEmail = email.trim().lowercase()
            val storedHash = localPrefs.getString(KEY_LOCAL_HASH_PREFIX + normalizedEmail, null)
            val storedSalt = localPrefs.getString(KEY_LOCAL_SALT_PREFIX + normalizedEmail, null)
            if (storedHash == null || storedSalt == null) {
                val err = "No local account found for that email. Create the account first."
                _authUiState.value = AuthUiState.Error(err)
                onResult(Result.failure(IllegalStateException(err)))
                return
            }
            val matches = try {
                val salt = Base64.decode(storedSalt, Base64.NO_WRAP)
                val expected = Base64.decode(storedHash, Base64.NO_WRAP)
                val actual = derivePbkdf2Key(pass, salt, pbkdf2Iterations)
                actual != null && MessageDigest.isEqual(actual, expected)
            } catch (e: Exception) {
                false
            }
            if (!matches) {
                val err = "Password doesn't match."
                _authUiState.value = AuthUiState.Error(err)
                onResult(Result.failure(IllegalStateException(err)))
                return
            }
            val uid = localPrefs.getString(KEY_LOCAL_UID_PREFIX + normalizedEmail, null)
                ?: "local_${normalizedEmail.hashCode()}"
            val localUser = LumaUser(
                uid = uid,
                email = email.trim(),
                displayName = email.trim().substringBefore('@'),
                isAnonymous = false,
                isLocalOnly = true
            )
            _currentUser.value = localUser
            _authUiState.value = AuthUiState.Authenticated(localUser)
            onResult(Result.success(localUser))
            return
        }

        scope.launch {
            try {
                val res = firebaseAuth.signInWithEmailAndPassword(email.trim(), pass).await()
                val user = res.user ?: throw IllegalStateException("User null after sign in")
                val lumaUser = mapFirebaseUser(user)
                _currentUser.value = lumaUser
                _authUiState.value = AuthUiState.Authenticated(lumaUser)
                onResult(Result.success(lumaUser))
            } catch (e: Throwable) {
                Log.e(tag, "Email sign-in failed", e)
                val msg = e.localizedMessage ?: "Sign in failed"
                _authUiState.value = AuthUiState.Error(msg)
                onResult(Result.failure(e))
            }
        }
    }

    /**
     * Sign Up / Register with Email & Password
     */
    fun signUpWithEmail(email: String, pass: String, onResult: (Result<LumaUser>) -> Unit) {
        if (email.isBlank() || pass.length < 6) {
            val err = "Please provide a valid email and a password of at least 6 characters."
            _authUiState.value = AuthUiState.Error(err)
            onResult(Result.failure(IllegalArgumentException(err)))
            return
        }

        _authUiState.value = AuthUiState.Loading

        if (firebaseAuth == null) {
            // Honest local mode: create a real PBKDF2 password verifier on device.
            val normalizedEmail = email.trim().lowercase()
            if (localPrefs.contains(KEY_LOCAL_HASH_PREFIX + normalizedEmail)) {
                val err = "A local account already exists for that email."
                _authUiState.value = AuthUiState.Error(err)
                onResult(Result.failure(IllegalStateException(err)))
                return
            }
            val salt = ByteArray(16)
            SecureRandom().nextBytes(salt)
            val hash = derivePbkdf2Key(pass, salt, pbkdf2Iterations)
            if (hash == null) {
                val err = "Could not secure the account on this device."
                _authUiState.value = AuthUiState.Error(err)
                onResult(Result.failure(IllegalStateException(err)))
                return
            }
            val uid = "local_${normalizedEmail.hashCode()}"
            localPrefs.edit()
                .putString(
                    KEY_LOCAL_HASH_PREFIX + normalizedEmail,
                    Base64.encodeToString(hash, Base64.NO_WRAP)
                )
                .putString(
                    KEY_LOCAL_SALT_PREFIX + normalizedEmail,
                    Base64.encodeToString(salt, Base64.NO_WRAP)
                )
                .putString(KEY_LOCAL_UID_PREFIX + normalizedEmail, uid)
                .apply()
            val localUser = LumaUser(
                uid = uid,
                email = email.trim(),
                displayName = email.trim().substringBefore('@'),
                isAnonymous = false,
                isLocalOnly = true
            )
            _currentUser.value = localUser
            _authUiState.value = AuthUiState.Authenticated(localUser)
            onResult(Result.success(localUser))
            return
        }

        scope.launch {
            try {
                val res = firebaseAuth.createUserWithEmailAndPassword(email.trim(), pass).await()
                val user = res.user ?: throw IllegalStateException("User null after sign up")
                val lumaUser = mapFirebaseUser(user)
                _currentUser.value = lumaUser
                _authUiState.value = AuthUiState.Authenticated(lumaUser)
                onResult(Result.success(lumaUser))
            } catch (e: Throwable) {
                Log.e(tag, "Email sign-up failed", e)
                val msg = e.localizedMessage ?: "Registration failed"
                _authUiState.value = AuthUiState.Error(msg)
                onResult(Result.failure(e))
            }
        }
    }

    /**
     * Sign in anonymously or activate Sovereign Local Vault
     */
    fun continueWithLocalVault() {
        val localUser = LumaUser(
            uid = "sovereign_local_vault",
            email = null,
            displayName = "Sovereign Local Vault",
            isAnonymous = true,
            isLocalOnly = true
        )
        _currentUser.value = localUser
        _authUiState.value = AuthUiState.Authenticated(localUser)
    }

    /**
     * Sign Out
     */
    fun signOut() {
        try {
            firebaseAuth?.signOut()
        } catch (e: Throwable) {
            Log.w(tag, "Sign out error", e)
        }
        _currentUser.value = null
        _authUiState.value = AuthUiState.Idle
    }

    private fun mapFirebaseUser(fbUser: FirebaseUser): LumaUser {
        return LumaUser(
            uid = fbUser.uid,
            email = fbUser.email,
            displayName = fbUser.displayName ?: fbUser.email?.substringBefore('@') ?: "Luma User",
            isAnonymous = fbUser.isAnonymous,
            isLocalOnly = false
        )
    }
}
