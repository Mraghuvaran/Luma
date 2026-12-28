package com.example.ui.components

import android.content.Context
import android.os.Build
import android.provider.Settings
import android.util.Log
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView

/**
 * Tactical, rich haptic feedback engine crafted specifically for Luma Personal OS.
 * Combines hardware Vibrator waveforms, View-level haptic constants, and Compose haptics
 * to deliver physical, tactile feel for every interaction.
 *
 * All effects honor the system "Touch feedback" setting
 * (Settings.System.HAPTIC_FEEDBACK_ENABLED, default on) and amplitude-shaped
 * effects fall back to default amplitude when the hardware cannot control it.
 */
class LumaHapticFeedback(
    private val composeHaptics: HapticFeedback,
    private val view: View?,
    private val context: Context?
) {
    companion object {
        private const val TAG = "LumaHaptics"
    }

    private val vibrator: Vibrator? by lazy {
        try {
            if (context == null) null
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (e: Exception) {
            Log.w(TAG, "Vibrator unavailable: ${e.message}")
            null
        }
    }

    /**
     * Respects the system touch-vibration setting; when the user turned
     * haptic feedback off, no effect fires.
     */
    private fun feedbackEnabled(): Boolean {
        val resolver = context?.contentResolver ?: return true
        return try {
            Settings.System.getInt(resolver, Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
        } catch (e: Exception) {
            Log.w(TAG, "Could not read haptic setting, assuming enabled: ${e.message}")
            true
        }
    }

    /** True when the vibrator can shape amplitude; guards all amplitude effects. */
    private fun amplitudeControl(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator?.hasAmplitudeControl() == true

    private fun hasVibrator(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vibrator?.hasVibrator() == true

    /**
     * Crisp, ultra-light mechanical tick for discrete selection, chip toggles, and item taps.
     */
    fun tick() {
        if (!feedbackEnabled()) return
        try {
            if (hasVibrator()) {
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } catch (e: Exception) {
            Log.w(TAG, "tick() failed: ${e.message}")
        }
    }

    /**
     * Satisfying physical snap for FAB, primary actions, and sheet triggers.
     */
    fun pop() {
        if (!feedbackEnabled()) return
        try {
            if (hasVibrator()) {
                if (amplitudeControl()) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(14, 160))
                } else {
                    vibrator?.vibrate(VibrationEffect.createOneShot(14, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (e: Exception) {
            Log.w(TAG, "pop() failed: ${e.message}")
        }
    }

    /**
     * Distinct lens switch mechanical pulse when changing major OS domains.
     */
    fun lensSwitch() {
        if (!feedbackEnabled()) return
        try {
            if (hasVibrator()) {
                if (amplitudeControl()) {
                    vibrator?.vibrate(VibrationEffect.createOneShot(16, 140))
                } else {
                    vibrator?.vibrate(VibrationEffect.createOneShot(16, VibrationEffect.DEFAULT_AMPLITUDE))
                }
            } else if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } catch (e: Exception) {
            Log.w(TAG, "lensSwitch() failed: ${e.message}")
        }
    }

    /**
     * Soft toggle click for switching toggles, checkboxes, and filters.
     */
    fun toggle() {
        if (!feedbackEnabled()) return
        try {
            if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } catch (e: Exception) {
            Log.w(TAG, "toggle() failed: ${e.message}")
        }
    }

    /**
     * Firm, reassuring confirmation pulse for record creation (Expense/Thought/Goal logged).
     */
    fun confirm() {
        if (!feedbackEnabled()) return
        try {
            if (hasVibrator()) {
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (e: Exception) {
            Log.w(TAG, "confirm() failed: ${e.message}")
        }
    }

    /**
     * Resonant harmonic haptic wave when selecting nodes in Constellation or discovering patterns.
     */
    fun resonancePulse() {
        if (!feedbackEnabled()) return
        try {
            if (hasVibrator()) {
                val timings = longArrayOf(0, 18, 40, 24)
                if (amplitudeControl()) {
                    val amplitudes = intArrayOf(0, 140, 0, 200)
                    vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (e: Exception) {
            Log.w(TAG, "resonancePulse() failed: ${e.message}")
        }
    }

    /**
     * Dual rhythmic pulse when activating the Agent Council or Gemini reasoning engine.
     */
    fun agentPulse() {
        if (!feedbackEnabled()) return
        try {
            if (hasVibrator()) {
                val timings = longArrayOf(0, 12, 50, 18)
                if (amplitudeControl()) {
                    val amplitudes = intArrayOf(0, 120, 0, 180)
                    vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (e: Exception) {
            Log.w(TAG, "agentPulse() failed: ${e.message}")
        }
    }

    /**
     * Triumphant multi-step celebratory crescendo when completing a milestone or unlocking vault.
     */
    fun celebrate() {
        if (!feedbackEnabled()) return
        try {
            if (hasVibrator()) {
                val timings = longArrayOf(0, 20, 30, 25, 30, 40)
                if (amplitudeControl()) {
                    val amplitudes = intArrayOf(0, 90, 0, 160, 0, 255)
                    vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (e: Exception) {
            Log.w(TAG, "celebrate() failed: ${e.message}")
        }
    }

    /**
     * Subtle rejection or warning buzz for validation error, PIN mismatch, or dismissal.
     */
    fun reject() {
        if (!feedbackEnabled()) return
        try {
            if (hasVibrator()) {
                val timings = longArrayOf(0, 40, 40, 40)
                if (amplitudeControl()) {
                    val amplitudes = intArrayOf(0, 180, 0, 180)
                    vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                } else {
                    vibrator?.vibrate(VibrationEffect.createWaveform(timings, -1))
                }
            } else if (view != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                view.performHapticFeedback(HapticFeedbackConstants.REJECT)
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (e: Exception) {
            Log.w(TAG, "reject() failed: ${e.message}")
        }
    }
}

/**
 * Remembers a [LumaHapticFeedback] instance bound to the current Compose hierarchy, host View, and Context.
 */
@Composable
fun rememberLumaHaptics(): LumaHapticFeedback {
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val context = LocalContext.current
    return remember(haptic, view, context) {
        LumaHapticFeedback(haptic, view, context)
    }
}
