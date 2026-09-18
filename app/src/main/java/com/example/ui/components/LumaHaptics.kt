package com.example.ui.components

import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView

/**
 * Tactical haptic feedback controller tailored for Luma's minimalist, tactile aesthetic.
 * Employs subtle mechanical clicks, confirmation pulses, and soft selection ticks.
 */
class LumaHapticFeedback(
    private val composeHaptics: HapticFeedback,
    private val view: View?
) {
    /**
     * Crisp, ultra-light mechanical tick for discrete selection, tab switches, and lens shifts.
     */
    fun tick() {
        try {
            if (view != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } catch (_: Exception) {
            // Graceful silent fallback if device lacks motor or permission
        }
    }

    /**
     * Soft toggle click for switching toggles and checkmarks.
     */
    fun toggle() {
        try {
            if (view != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O_MR1) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } catch (_: Exception) {}
    }

    /**
     * Firm, reassuring confirmation pulse for record creation (Thought/Expense/Goal logged),
     * action acceptance, or pattern insight synthesis.
     */
    fun confirm() {
        try {
            if (view != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (_: Exception) {}
    }

    /**
     * Subtle rejection or warning buzz for validation error or dismissal.
     */
    fun reject() {
        try {
            if (view != null && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.REJECT)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (_: Exception) {}
    }
}

/**
 * Remembers a [LumaHapticFeedback] instance bound to the current Compose hierarchy and host View.
 */
@Composable
fun rememberLumaHaptics(): LumaHapticFeedback {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    return remember(haptic, view) {
        LumaHapticFeedback(haptic, view)
    }
}
