package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val LumaDarkColorScheme = darkColorScheme(
    primary = LumaCyan,
    onPrimary = LumaObsidian,
    primaryContainer = LumaSurfaceElevated,
    onPrimaryContainer = LumaCyan,
    secondary = LumaViolet,
    onSecondary = Color.White,
    secondaryContainer = LumaSurfaceHighlight,
    onSecondaryContainer = LumaViolet,
    tertiary = LumaMint,
    onTertiary = LumaObsidian,
    background = LumaObsidian,
    onBackground = LumaTextPrimary,
    surface = LumaDeepNavy,
    onSurface = LumaTextPrimary,
    surfaceVariant = LumaSurface,
    onSurfaceVariant = LumaTextSecondary,
    outline = LumaBorderSubtle
)

@Composable
fun LumaTheme(
    windowSizeClass: WindowSizeClass? = null,
    content: @Composable () -> Unit
) {
    val adaptiveScale = rememberLumaAdaptiveScale(windowSizeClass = windowSizeClass)

    CompositionLocalProvider(
        LocalLumaAdaptiveScale provides adaptiveScale
    ) {
        MaterialTheme(
            colorScheme = LumaDarkColorScheme,
            typography = Typography,
            content = content
        )
    }
}

// Keep MyApplicationTheme alias so preview or existing references don't break
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    LumaTheme(content = content)
}
