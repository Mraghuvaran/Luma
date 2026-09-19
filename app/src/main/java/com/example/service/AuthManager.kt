package com.example.service

import android.content.Context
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
 * privacy-first user sign-in and local-vault failover.
 */
class AuthManager(private val context: Context) {

    private val tag = "LumaAuthManager"
    private val scope = CoroutineScope(Dispatchers.Main)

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
            // Local fallback
            val localUser = LumaUser(
                uid = "local_${email.hashCode()}",
                email = email,
                displayName = email.substringBefore('@'),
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
            val localUser = LumaUser(
                uid = "local_${email.hashCode()}",
                email = email,
                displayName = email.substringBefore('@'),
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
