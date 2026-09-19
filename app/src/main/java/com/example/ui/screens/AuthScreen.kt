package com.example.ui.screens

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.example.service.PinSecurityManager
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.AuthManager
import com.example.service.AuthUiState
import com.example.ui.components.LumaButton
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalRisoTheme
import com.example.ui.theme.LumaAmber
import com.example.ui.theme.LumaBorderGlowing
import com.example.ui.theme.LumaBorderSubtle
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import com.example.ui.theme.RisoBlue
import com.example.ui.theme.RisoCard
import com.example.ui.theme.RisoInk
import com.example.ui.theme.RisoInkSoft
import com.example.ui.theme.RisoPaper
import kotlinx.coroutines.launch

/**
 * Sovereign Data Privacy & Authentication Screen
 * Provides Google Sign-In (Credential Manager), Email/Password, and Local Sovereign Vault modes
 * with full transparency into user privacy, encryption, and local-first data storage.
 */
@Composable
fun AuthScreen(
    authManager: AuthManager,
    onNavigateBack: () -> Unit,
    onNavigateToModule: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser by authManager.currentUser.collectAsState()
    val authUiState by authManager.authUiState.collectAsState()

    var isSignUpMode by remember { mutableStateOf(false) }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var actionMessage by remember { mutableStateOf<String?>(null) }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LumaSurface)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .verticalScroll(scrollState)
            .testTag("auth_screen")
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Top App Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("auth_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = LumaTextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column {
                    Text(
                        text = "SOVEREIGN DATA PRIVACY",
                        style = TextStyle(
                            fontFamily = EditorialMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 1.1.sp,
                            color = LumaTextMuted
                        )
                    )
                    Text(
                        text = "User Vault & Access",
                        style = TextStyle(
                            fontFamily = EditorialSerifFontFamily,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = LumaTextPrimary
                        )
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(LumaMint.copy(alpha = 0.15f))
                    .border(1.dp, LumaMint.copy(alpha = 0.4f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = LumaMint,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Zero-Leak",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = LumaMint
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Sovereign PIN & Hardware Keypad Status Card
        val pinManager = remember { PinSecurityManager(context) }
        var isPinConfigured by remember { mutableStateOf(pinManager.isPinSet()) }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(LumaSurfaceElevated)
                .border(1.dp, LumaBorderSubtle, RoundedCornerShape(14.dp))
                .padding(18.dp)
                .testTag("auth_pin_status_card")
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = if (isPinConfigured) LumaMint else LumaTextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Sovereign 4-Digit PIN Protection",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = LumaTextPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isPinConfigured) LumaMint.copy(alpha = 0.15f) else LumaTextMuted.copy(alpha = 0.15f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isPinConfigured) "ACTIVE" else "NOT SET",
                            fontSize = 10.sp,
                            fontFamily = EditorialMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = if (isPinConfigured) LumaMint else LumaTextMuted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Protects your entire Personal OS with PBKDF2 with HMAC-SHA256 (10,000 iterations and random salt). Required whenever opening the application.",
                    style = MaterialTheme.typography.bodySmall,
                    color = LumaTextSecondary,
                    lineHeight = 18.sp
                )

                if (isPinConfigured) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(LumaCoral.copy(alpha = 0.1f))
                            .clickable {
                                pinManager.clearPin()
                                isPinConfigured = false
                                actionMessage = "Sovereign PIN lock removed. App will prompt to set a new PIN upon next launch."
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Reset / Remove PIN",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = LumaCoral
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Status / Error Messages
        authUiState.let { state ->
            if (state is AuthUiState.Error) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(LumaCoral.copy(alpha = 0.12f))
                        .border(1.dp, LumaCoral.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = state.message,
                        color = LumaCoral,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        errorMessage?.let { err ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LumaCoral.copy(alpha = 0.12f))
                    .border(1.dp, LumaCoral.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = err,
                    color = LumaCoral,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        actionMessage?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LumaMint.copy(alpha = 0.12f))
                    .border(1.dp, LumaMint.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(12.dp)
            ) {
                Text(
                    text = msg,
                    color = LumaMint,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        if (currentUser != null) {
            // AUTHENTICATED VAULT VIEW
            val user = currentUser!!
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(LumaSurfaceElevated)
                    .border(1.dp, LumaBorderGlowing, RoundedCornerShape(14.dp))
                    .padding(20.dp)
                    .testTag("user_profile_card")
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(LumaCyan.copy(alpha = 0.2f))
                                    .border(1.5.dp, LumaCyan, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (user.displayName?.take(1) ?: user.email?.take(1) ?: "V").uppercase(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp,
                                    color = LumaCyan
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = user.displayName ?: "Sovereign User",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = LumaTextPrimary
                                )
                                Text(
                                    text = user.email ?: if (user.isLocalOnly) "Local Device Vault" else "Anonymous Session",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LumaTextSecondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "Active",
                            tint = LumaMint,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaSurface)
                                .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("STORAGE", fontSize = 9.sp, fontFamily = EditorialMonoFontFamily, color = LumaTextMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Room SQLite", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LumaTextPrimary)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(LumaSurface)
                                .border(1.dp, LumaBorderSubtle, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Column {
                                Text("ENCRYPTION", fontSize = 9.sp, fontFamily = EditorialMonoFontFamily, color = LumaTextMuted)
                                Spacer(modifier = Modifier.height(2.dp))
                                Text("Active (AES-256)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = LumaMint)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    LumaButton(
                        text = "Sign Out from Vault",
                        onClick = {
                            authManager.signOut()
                            actionMessage = "Signed out of sovereign session."
                        },
                        accentColor = LumaCoral,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Quick Switch to Modules
            Text(
                text = "SWITCH TO MODULES",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.1.sp,
                    color = LumaTextMuted
                )
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModuleQuickCard(
                    title = "Money",
                    subtitle = "Expenses & Goals",
                    icon = Icons.Default.AccountBalanceWallet,
                    tint = LumaMint,
                    onClick = { onNavigateToModule("money") },
                    modifier = Modifier.weight(1f)
                )

                ModuleQuickCard(
                    title = "Time",
                    subtitle = "Streams & Focus",
                    icon = Icons.Default.Schedule,
                    tint = LumaAmber,
                    onClick = { onNavigateToModule("time") },
                    modifier = Modifier.weight(1f)
                )

                ModuleQuickCard(
                    title = "Thoughts",
                    subtitle = "Mind & Decisions",
                    icon = Icons.Default.Psychology,
                    tint = LumaCyan,
                    onClick = { onNavigateToModule("thoughts") },
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            // UNAUTHENTICATED SIGN-IN FLOW
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. Google Sign-In with Credential Manager
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(LumaSurfaceElevated)
                        .border(1.5.dp, LumaCyan, RoundedCornerShape(10.dp))
                        .clickable {
                            errorMessage = null
                            actionMessage = null
                            scope.launch {
                                authManager.signInWithGoogle(context).onSuccess {
                                    actionMessage = "Signed in as ${it.displayName ?: it.email}"
                                }.onFailure { err ->
                                    errorMessage = "Google Sign-In: ${err.message ?: "Authentication cancelled or unavailable."}"
                                }
                            }
                        }
                        .padding(vertical = 14.dp, horizontal = 16.dp)
                        .testTag("google_sign_in_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = LumaCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Sign In with Google (Credential Manager)",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = LumaTextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Divider
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(LumaBorderSubtle))
                    Text(
                        text = "  OR USE EMAIL  ",
                        fontSize = 10.sp,
                        fontFamily = EditorialMonoFontFamily,
                        color = LumaTextMuted
                    )
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(LumaBorderSubtle))
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Email & Password Fields
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (!isSignUpMode) LumaCyan.copy(alpha = 0.2f) else LumaSurfaceElevated)
                            .border(1.dp, if (!isSignUpMode) LumaCyan else LumaBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable { isSignUpMode = false }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sign In",
                            fontSize = 13.sp,
                            fontWeight = if (!isSignUpMode) FontWeight.Bold else FontWeight.Normal,
                            color = if (!isSignUpMode) LumaCyan else LumaTextSecondary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSignUpMode) LumaCyan.copy(alpha = 0.2f) else LumaSurfaceElevated)
                            .border(1.dp, if (isSignUpMode) LumaCyan else LumaBorderSubtle, RoundedCornerShape(6.dp))
                            .clickable { isSignUpMode = true }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Create Account",
                            fontSize = 13.sp,
                            fontWeight = if (isSignUpMode) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSignUpMode) LumaCyan else LumaTextSecondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Email Address") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Email, contentDescription = null, tint = LumaTextMuted)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_email_input"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumaCyan,
                        unfocusedBorderColor = LumaBorderSubtle,
                        focusedTextColor = LumaTextPrimary,
                        unfocusedTextColor = LumaTextPrimary
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("Password (min 6 characters)") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.VpnKey, contentDescription = null, tint = LumaTextMuted)
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_password_input"),
                    shape = RoundedCornerShape(8.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LumaCyan,
                        unfocusedBorderColor = LumaBorderSubtle,
                        focusedTextColor = LumaTextPrimary,
                        unfocusedTextColor = LumaTextPrimary
                    ),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(14.dp))

                val isLoading = authUiState is AuthUiState.Loading

                LumaButton(
                    text = if (isLoading) "Processing..." else if (isSignUpMode) "Create Sovereign Account" else "Sign In with Email",
                    onClick = {
                        errorMessage = null
                        actionMessage = null
                        if (isSignUpMode) {
                            authManager.signUpWithEmail(emailInput, passwordInput) { res ->
                                res.onSuccess { actionMessage = "Account created and vault ready!" }
                                    .onFailure { errorMessage = it.message }
                            }
                        } else {
                            authManager.signInWithEmail(emailInput, passwordInput) { res ->
                                res.onSuccess { actionMessage = "Signed in successfully!" }
                                    .onFailure { errorMessage = it.message }
                            }
                        }
                    },
                    accentColor = LumaCyan,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth_submit_button")
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Divider
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(LumaBorderSubtle))
                    Text(
                        text = "  LOCAL PRIVACY  ",
                        fontSize = 10.sp,
                        fontFamily = EditorialMonoFontFamily,
                        color = LumaTextMuted
                    )
                    Box(modifier = Modifier.weight(1f).height(1.dp).background(LumaBorderSubtle))
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Continue with Local Sovereign Vault (Zero-cloud)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(LumaSurfaceElevated)
                        .border(1.dp, LumaMint.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                        .clickable {
                            authManager.continueWithLocalVault()
                            actionMessage = "Local Sovereign Vault activated. 100% on-device SQLite mode."
                        }
                        .padding(vertical = 14.dp, horizontal = 16.dp)
                        .testTag("continue_local_vault_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Continue with Local Sovereign Vault",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = LumaMint
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "No account needed. Instant private offline database.",
                            fontSize = 11.sp,
                            color = LumaTextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Navigation Options
            Text(
                text = "EXPLORE MODULES DIRECTLY",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.1.sp,
                    color = LumaTextMuted
                )
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ModuleQuickCard(
                    title = "Money",
                    subtitle = "Expenses",
                    icon = Icons.Default.AccountBalanceWallet,
                    tint = LumaMint,
                    onClick = { onNavigateToModule("money") },
                    modifier = Modifier.weight(1f)
                )

                ModuleQuickCard(
                    title = "Time",
                    subtitle = "Streams",
                    icon = Icons.Default.Schedule,
                    tint = LumaAmber,
                    onClick = { onNavigateToModule("time") },
                    modifier = Modifier.weight(1f)
                )

                ModuleQuickCard(
                    title = "Thoughts",
                    subtitle = "Mind",
                    icon = Icons.Default.Psychology,
                    tint = LumaCyan,
                    onClick = { onNavigateToModule("thoughts") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun ModuleQuickCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(LumaSurfaceElevated)
            .border(1.dp, LumaBorderSubtle, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = LumaTextPrimary
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = LumaTextMuted
            )
        }
    }
}
