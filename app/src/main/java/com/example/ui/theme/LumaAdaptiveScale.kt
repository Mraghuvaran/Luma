package com.example.ui.theme

import androidx.compose.material3.windowsizeclass.WindowHeightSizeClass
import androidx.compose.material3.windowsizeclass.WindowSizeClass
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Responsive editorial spacing token scale for Luma Personal OS.
 * Automatically adapts across standard phones, tall aspect ratio flagships
 * (such as Samsung Galaxy S24 Ultra with ~19.5:9 screen ratio), foldables, and tablets.
 */
@Immutable
data class LumaAdaptiveSpacing(
    val horizontalScreenPadding: Dp,
    val sectionSpacing: Dp,
    val cardContentPadding: Dp,
    val itemSpacing: Dp,
    val statGap: Dp,
    val bottomDockClearance: Dp,
    val maxContentWidth: Dp,
    val isLongFormDevice: Boolean
)

/**
 * Dynamic typography scale ensuring headline & numeric legibility without clipping
 * on high-DPI and varied density displays.
 */
@Immutable
data class LumaAdaptiveTypography(
    val displayHero: TextUnit,
    val displayHeadline: TextUnit,
    val cardTitle: TextUnit,
    val statFigure: TextUnit,
    val statFigureCompact: TextUnit,
    val statLabel: TextUnit,
    val bodyRegular: TextUnit,
    val captionMuted: TextUnit,
    val chipText: TextUnit
)

@Immutable
data class LumaAdaptiveScale(
    val windowSizeClass: WindowSizeClass?,
    val spacing: LumaAdaptiveSpacing,
    val typography: LumaAdaptiveTypography,
    val isCompactWidth: Boolean,
    val isExpandedWidth: Boolean,
    val isTallScreen: Boolean
)

val LocalLumaAdaptiveScale: ProvidableCompositionLocal<LumaAdaptiveScale> = staticCompositionLocalOf {
    // Default fallback
    LumaAdaptiveScale(
        windowSizeClass = null,
        spacing = LumaAdaptiveSpacing(
            horizontalScreenPadding = 18.dp,
            sectionSpacing = 16.dp,
            cardContentPadding = 16.dp,
            itemSpacing = 12.dp,
            statGap = 8.dp,
            // Dock body ~68dp + nav bar inset (~24dp) + ~20dp breathing room.
            bottomDockClearance = 112.dp,
            maxContentWidth = 680.dp,
            isLongFormDevice = false
        ),
        typography = LumaAdaptiveTypography(
            displayHero = 30.sp,
            displayHeadline = 22.sp,
            cardTitle = 18.sp,
            statFigure = 26.sp,
            statFigureCompact = 18.sp,
            statLabel = 11.sp,
            bodyRegular = 14.sp,
            captionMuted = 12.sp,
            chipText = 11.sp
        ),
        isCompactWidth = true,
        isExpandedWidth = false,
        isTallScreen = false
    )
}

/**
 * Calculates adaptive metrics based on WindowSizeClass, screen width, height, and density.
 */
@Composable
fun rememberLumaAdaptiveScale(windowSizeClass: WindowSizeClass? = null): LumaAdaptiveScale {
    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val screenHeightDp = configuration.screenHeightDp.dp
    val fontScale = configuration.fontScale

    // Computed scale is remembered so callers get a referentially stable
    // instance across recompositions with unchanged inputs.
    return remember(windowSizeClass, screenWidthDp, screenHeightDp, fontScale) {
    val widthSizeClass = windowSizeClass?.widthSizeClass ?: when {
        screenWidthDp < 600.dp -> WindowWidthSizeClass.Compact
        screenWidthDp < 840.dp -> WindowWidthSizeClass.Medium
        else -> WindowWidthSizeClass.Expanded
    }

    val heightSizeClass = windowSizeClass?.heightSizeClass ?: when {
        screenHeightDp < 480.dp -> WindowHeightSizeClass.Compact
        screenHeightDp < 900.dp -> WindowHeightSizeClass.Medium
        else -> WindowHeightSizeClass.Expanded
    }

    // Samsung Galaxy S24 Ultra has height ~915dp, width ~412dp (aspect ratio > 2.1)
    val aspectRatio = if (screenWidthDp.value > 0) screenHeightDp.value / screenWidthDp.value else 1.8f
    val isLongFormDevice = aspectRatio >= 2.05f || screenHeightDp >= 880.dp
    val isCompact = widthSizeClass == WindowWidthSizeClass.Compact
    val isExpanded = widthSizeClass == WindowWidthSizeClass.Expanded

    // Dynamically scale text down slightly if the user has system large font scale enabled (> 1.15)
    // to prevent clipping and wrapping distortion
    val textDampener = if (fontScale > 1.15f) 0.90f else 1.0f

    val spacing = when {
        isExpanded -> LumaAdaptiveSpacing(
            horizontalScreenPadding = 32.dp,
            sectionSpacing = 24.dp,
            cardContentPadding = 20.dp,
            itemSpacing = 16.dp,
            statGap = 16.dp,
            bottomDockClearance = 120.dp,
            maxContentWidth = 720.dp,
            isLongFormDevice = false
        )
        isLongFormDevice -> LumaAdaptiveSpacing(
            horizontalScreenPadding = 18.dp,
            sectionSpacing = 18.dp,
            cardContentPadding = 18.dp,
            itemSpacing = 14.dp,
            statGap = 10.dp,
            bottomDockClearance = 116.dp,
            maxContentWidth = 640.dp,
            isLongFormDevice = true
        )
        else -> LumaAdaptiveSpacing(
            horizontalScreenPadding = if (screenWidthDp < 360.dp) 14.dp else 16.dp,
            sectionSpacing = 14.dp,
            cardContentPadding = 16.dp,
            itemSpacing = 12.dp,
            statGap = 8.dp,
            bottomDockClearance = 112.dp,
            maxContentWidth = 600.dp,
            isLongFormDevice = false
        )
    }

    val typography = when {
        isExpanded -> LumaAdaptiveTypography(
            displayHero = (34 * textDampener).sp,
            displayHeadline = (26 * textDampener).sp,
            cardTitle = (20 * textDampener).sp,
            statFigure = (30 * textDampener).sp,
            statFigureCompact = (20 * textDampener).sp,
            statLabel = 12.sp,
            bodyRegular = 15.sp,
            captionMuted = 13.sp,
            chipText = 12.sp
        )
        isLongFormDevice -> LumaAdaptiveTypography(
            displayHero = (30 * textDampener).sp,
            displayHeadline = (23 * textDampener).sp,
            cardTitle = (18 * textDampener).sp,
            statFigure = (26 * textDampener).sp,
            statFigureCompact = (18 * textDampener).sp,
            statLabel = 11.sp,
            bodyRegular = 14.sp,
            captionMuted = 12.sp,
            chipText = 11.sp
        )
        else -> LumaAdaptiveTypography(
            displayHero = (26 * textDampener).sp,
            displayHeadline = (21 * textDampener).sp,
            cardTitle = (17 * textDampener).sp,
            statFigure = (23 * textDampener).sp,
            statFigureCompact = (16 * textDampener).sp,
            statLabel = 10.sp,
            bodyRegular = 13.5.sp,
            captionMuted = 11.5.sp,
            chipText = 10.5.sp
        )
    }

    LumaAdaptiveScale(
        windowSizeClass = windowSizeClass,
        spacing = spacing,
        typography = typography,
        isCompactWidth = isCompact,
        isExpandedWidth = isExpanded,
        isTallScreen = isLongFormDevice
    )
    }
}
