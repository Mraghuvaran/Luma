package com.example.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Riso Print Sharp Shapes
 * Disables rounded corners for sharp, print-like guillotine-cut edges.
 */
val RisoShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

enum class ThemeMode {
    LIGHT,
    DARK
}

/**
 * Interactive Dials State for Riso Print Design System
 */
class RisoThemeController(
    initialThemeMode: ThemeMode = ThemeMode.LIGHT,
    initialPaper: Color = RisoPaperLight,
    initialCard: Color = RisoCardLight,
    initialInk: Color = RisoInkLight,
    initialInkSoft: Color = RisoInkSoftLight,
    initialPrimaryAccent: Color = RisoPink,
    initialSecondaryAccent: Color = RisoBlue,
    initialTertiaryAccent: Color = RisoYellow,
    initialMisregisterOffset: Float = 4f,
    initialHalftoneDensity: Float = 5f,
    initialShadowOffset: Float = 4f
) {
    var themeMode by mutableStateOf(initialThemeMode)
    val isDark: Boolean get() = themeMode == ThemeMode.DARK

    var paperColor by mutableStateOf(initialPaper)
    var cardColor by mutableStateOf(initialCard)
    var inkColor by mutableStateOf(initialInk)
    val borderInkColor: Color get() = inkColor
    var inkSoftColor by mutableStateOf(initialInkSoft)
    var primaryAccent by mutableStateOf(initialPrimaryAccent)
    var secondaryAccent by mutableStateOf(initialSecondaryAccent)
    var tertiaryAccent by mutableStateOf(initialTertiaryAccent)
    var misregisterOffset by mutableFloatStateOf(initialMisregisterOffset)
    var halftoneDensity by mutableFloatStateOf(initialHalftoneDensity)
    var shadowOffset by mutableFloatStateOf(initialShadowOffset)

    fun setTheme(mode: ThemeMode) {
        themeMode = mode
        if (mode == ThemeMode.DARK) {
            paperColor = RisoPaperDark
            cardColor = RisoCardDark
            inkColor = RisoInkDark
            inkSoftColor = RisoInkSoftDark
        } else {
            paperColor = RisoPaperLight
            cardColor = RisoCardLight
            inkColor = RisoInkLight
            inkSoftColor = RisoInkSoftLight
        }
    }

    fun toggleTheme() {
        setTheme(if (isDark) ThemeMode.LIGHT else ThemeMode.DARK)
    }

    fun resetToDefaults() {
        themeMode = ThemeMode.LIGHT
        paperColor = RisoPaperLight
        cardColor = RisoCardLight
        inkColor = RisoInkLight
        inkSoftColor = RisoInkSoftLight
        primaryAccent = RisoPink
        secondaryAccent = RisoBlue
        tertiaryAccent = RisoYellow
        misregisterOffset = 4f
        halftoneDensity = 5f
        shadowOffset = 4f
    }
}

val LocalRisoTheme = compositionLocalOf { RisoThemeController() }

// ---------------------------------------------------------------------------
// Theme mode persistence: the first launch follows the system dark setting,
// and every subsequent toggle is written here so it survives process death.
// ---------------------------------------------------------------------------
private const val THEME_PREFS_FILE = "luma_theme_prefs"
private const val KEY_THEME_MODE = "theme_mode"

@Composable
private fun rememberDefaultRisoThemeController(): RisoThemeController {
    val context = LocalContext.current
    val systemDark = isSystemInDarkTheme()
    return remember {
        val prefs = context.getSharedPreferences(THEME_PREFS_FILE, Context.MODE_PRIVATE)
        val initialMode = when (prefs.getString(KEY_THEME_MODE, null)) {
            "dark" -> ThemeMode.DARK
            "light" -> ThemeMode.LIGHT
            else -> if (systemDark) ThemeMode.DARK else ThemeMode.LIGHT
        }
        RisoThemeController(initialThemeMode = initialMode).apply { setTheme(initialMode) }
    }
}

private fun createRisoColorScheme(controller: RisoThemeController) = if (controller.isDark) {
    darkColorScheme(
        primary = controller.secondaryAccent,
        onPrimary = controller.paperColor,
        primaryContainer = controller.cardColor,
        onPrimaryContainer = controller.inkColor,
        secondary = controller.primaryAccent,
        onSecondary = controller.paperColor,
        secondaryContainer = controller.cardColor,
        onSecondaryContainer = controller.inkColor,
        tertiary = controller.tertiaryAccent,
        onTertiary = controller.paperColor,
        background = controller.paperColor,
        onBackground = controller.inkColor,
        surface = controller.cardColor,
        onSurface = controller.inkColor,
        surfaceVariant = controller.cardColor,
        onSurfaceVariant = controller.inkSoftColor,
        outline = controller.inkColor
    )
} else {
    lightColorScheme(
        primary = controller.secondaryAccent,
        onPrimary = controller.cardColor,
        primaryContainer = controller.paperColor,
        onPrimaryContainer = controller.inkColor,
        secondary = controller.primaryAccent,
        onSecondary = controller.cardColor,
        secondaryContainer = controller.cardColor,
        onSecondaryContainer = controller.inkColor,
        tertiary = controller.tertiaryAccent,
        onTertiary = controller.inkColor,
        background = controller.paperColor,
        onBackground = controller.inkColor,
        surface = controller.cardColor,
        onSurface = controller.inkColor,
        surfaceVariant = controller.paperColor,
        onSurfaceVariant = controller.inkSoftColor,
        outline = controller.inkColor
    )
}

@Composable
fun LumaTheme(
    windowSizeClass: WindowSizeClass? = null,
    controller: RisoThemeController = rememberDefaultRisoThemeController(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    // Persist the observed mode so the user's toggle survives process death.
    LaunchedEffect(controller.themeMode) {
        context.getSharedPreferences(THEME_PREFS_FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_MODE, if (controller.isDark) "dark" else "light")
            .apply()
    }

    val adaptiveScale = rememberLumaAdaptiveScale(windowSizeClass = windowSizeClass)
    val colorScheme = remember(
        controller.paperColor,
        controller.cardColor,
        controller.inkColor,
        controller.inkSoftColor,
        controller.primaryAccent,
        controller.secondaryAccent,
        controller.tertiaryAccent
    ) {
        createRisoColorScheme(controller)
    }

    CompositionLocalProvider(
        LocalLumaAdaptiveScale provides adaptiveScale,
        LocalRisoTheme provides controller
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = RisoShapes,
            content = content
        )
    }
}
