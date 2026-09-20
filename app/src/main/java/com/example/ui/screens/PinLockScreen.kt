package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.PinSecurityManager
import com.example.ui.components.rememberLumaHaptics
import com.example.ui.theme.EditorialMonoFontFamily
import com.example.ui.theme.EditorialSerifFontFamily
import com.example.ui.theme.LocalRisoTheme
import com.example.ui.theme.LumaCoral
import com.example.ui.theme.LumaCyan
import com.example.ui.theme.LumaMint
import com.example.ui.theme.LumaSurface
import com.example.ui.theme.LumaSurfaceElevated
import com.example.ui.theme.LumaTextMuted
import com.example.ui.theme.LumaTextPrimary
import com.example.ui.theme.LumaTextSecondary
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class PinMode {
    AUTHENTICATE,
    CREATE_STEP_1,
    CREATE_STEP_2
}

/**
 * Sovereign 4-Digit PIN Lock Screen.
 * Provides PBKDF2 with SHA-256 encrypted authentication, tactile key response,
 * shake-on-error animation, and setup/authentication states.
 */
@Composable
fun PinLockScreen(
    pinManager: PinSecurityManager,
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberLumaHaptics()
    val risoTheme = LocalRisoTheme.current
    val isSetupRequired = remember { !pinManager.isPinSet() }

    var pinMode by remember {
        mutableStateOf(if (isSetupRequired) PinMode.CREATE_STEP_1 else PinMode.AUTHENTICATE)
    }

    var enteredPin by remember { mutableStateOf("") }
    var tempPinForConfirmation by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val shakeOffset = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()

    fun triggerError(msg: String) {
        errorMessage = msg
        haptics.reject()
        enteredPin = ""
        coroutineScope.launch {
            shakeOffset.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 400
                    0f at 0
                    (-20f) at 50
                    20f at 100
                    (-15f) at 150
                    15f at 200
                    (-8f) at 250
                    8f at 300
                    0f at 400
                }
            )
        }
    }

    fun handlePinComplete(pin: String) {
        when (pinMode) {
            PinMode.AUTHENTICATE -> {
                if (pinManager.verifyPin(pin)) {
                    haptics.celebrate()
                    onUnlocked()
                } else {
                    triggerError("Incorrect PIN. Please try again.")
                }
            }
            PinMode.CREATE_STEP_1 -> {
                tempPinForConfirmation = pin
                enteredPin = ""
                pinMode = PinMode.CREATE_STEP_2
                errorMessage = null
                haptics.confirm()
            }
            PinMode.CREATE_STEP_2 -> {
                if (pin == tempPinForConfirmation) {
                    pinManager.setPin(pin)
                    haptics.celebrate()
                    onUnlocked()
                } else {
                    tempPinForConfirmation = ""
                    pinMode = PinMode.CREATE_STEP_1
                    triggerError("PINs did not match. Let's try again.")
                }
            }
        }
    }

    LaunchedEffect(enteredPin) {
        if (enteredPin.length == 4) {
            handlePinComplete(enteredPin)
        }
    }

    val title = when (pinMode) {
        PinMode.AUTHENTICATE -> "Unlock Personal OS"
        PinMode.CREATE_STEP_1 -> "Set 4-Digit Sovereign PIN"
        PinMode.CREATE_STEP_2 -> "Confirm Sovereign PIN"
    }

    val subtitle = when (pinMode) {
        PinMode.AUTHENTICATE -> "Local encrypted session with PBKDF2-SHA256"
        PinMode.CREATE_STEP_1 -> "Choose a 4-digit code to protect your local vault"
        PinMode.CREATE_STEP_2 -> "Re-enter your 4-digit code to confirm"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(LumaSurface)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .testTag("pin_lock_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
        ) {
            // Icon Pill
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(LumaMint.copy(alpha = 0.12f))
                    .border(1.5.dp, LumaMint.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Sovereign Vault Lock",
                    tint = LumaMint,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "SOVEREIGN ENCRYPTION",
                style = TextStyle(
                    fontFamily = EditorialMonoFontFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.2.sp,
                    color = LumaTextMuted
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = title,
                style = TextStyle(
                    fontFamily = EditorialSerifFontFamily,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = LumaTextPrimary
                )
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                style = TextStyle(
                    fontFamily = MaterialTheme.typography.bodySmall.fontFamily,
                    fontSize = 13.sp,
                    color = LumaTextSecondary
                )
            )

            Spacer(modifier = Modifier.height(32.dp))

            // PIN Dots Indicator (4 Dots)
            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until 4) {
                    val isFilled = i < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFilled) LumaMint else Color.Transparent
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isFilled) LumaMint else LumaTextMuted.copy(alpha = 0.5f),
                                shape = CircleShape
                            )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Error Message Box
            AnimatedVisibility(visible = errorMessage != null) {
                errorMessage?.let { msg ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(LumaCoral.copy(alpha = 0.12f))
                            .border(1.dp, LumaCoral.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = msg,
                            color = LumaCoral,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Numeric Keypad
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val keypadRows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "DEL")
                )

                for (row in keypadRows) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (key in row) {
                            when (key) {
                                "" -> {
                                    Spacer(modifier = Modifier.size(68.dp))
                                }
                                "DEL" -> {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(LumaSurfaceElevated)
                                            .border(1.dp, LumaTextMuted.copy(alpha = 0.2f), CircleShape)
                                            .clickable(role = Role.Button) {
                                                haptics.tick()
                                                if (enteredPin.isNotEmpty()) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                    errorMessage = null
                                                }
                                            }
                                            .testTag("pin_keypad_delete"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = "Backspace",
                                            tint = LumaTextPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                else -> {
                                    Box(
                                        modifier = Modifier
                                            .size(68.dp)
                                            .clip(CircleShape)
                                            .background(LumaSurfaceElevated)
                                            .border(1.dp, LumaTextMuted.copy(alpha = 0.25f), CircleShape)
                                            .clickable(role = Role.Button) {
                                                haptics.tick()
                                                if (enteredPin.length < 4) {
                                                    enteredPin += key
                                                    errorMessage = null
                                                }
                                            }
                                            .testTag("pin_keypad_$key"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = key,
                                            style = TextStyle(
                                                fontFamily = EditorialMonoFontFamily,
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = LumaTextPrimary
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Zero-Knowledge Note & Optional Skip during first-time setup
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = LumaTextMuted,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Hardware-backed zero-knowledge derivation",
                    fontSize = 11.sp,
                    fontFamily = EditorialMonoFontFamily,
                    color = LumaTextMuted
                )
            }

            if (isSetupRequired) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "SKIP PIN SETUP FOR NOW",
                    style = TextStyle(
                        fontFamily = EditorialMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.8.sp,
                        color = LumaCyan
                    ),
                    modifier = Modifier
                        .clickable(role = Role.Button) {
                            haptics.tick()
                            onUnlocked()
                        }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("pin_skip_setup_button")
                )
            }
        }
    }
}
