package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

// =========================================================================
// Riso Print Design System Tokens
// Anchored in physical risograph screen-printing traditions:
// 1. Flat fluorescent inks (no gradients, ever)
// 2. Physical stock & paper tones (Paper #F5F1E8, Card #FDFBF6)
// 3. Deep print ink & soft ink (Ink #1C1A17, Ink Soft #6B6459)
// 4. Solid offset shadows, halftone dot shading, and misregistered overprints
// =========================================================================

// Stock & Ink - Light Theme (Day Press / Uncoated Cream Stock)
val RisoPaperLight = Color(0xFFF5F1E8)         // Warm Uncoated Print Stock
val RisoCardLight = Color(0xFFFDFBF6)          // Bright Cardstock
val RisoInkLight = Color(0xFF1C1A17)           // Pure Deep Carbon Ink
val RisoInkSoftLight = Color(0xFF6B6459)       // Diluted / Half-Tone Soft Ink

// Stock & Ink - Dark Theme (Night Press / Matte Carbon Board & Inverted Opaque Inks)
val RisoPaperDark = Color(0xFF141311)          // Deep Matte Carbon Paper Board
val RisoCardDark = Color(0xFF1E1D19)           // Elevated Charcoal Print Plate
val RisoInkDark = Color(0xFFF5F1E8)            // Cream Opaque Surface Ink
val RisoInkSoftDark = Color(0xFFA8A296)        // Muted Bone Sub-Ink Wash

// Default References for non-composable fallbacks
val RisoPaperDefault = RisoPaperLight
val RisoCardDefault = RisoCardLight
val RisoInkDefault = RisoInkLight
val RisoInkSoftDefault = RisoInkSoftLight
val RisoPaperWarm = Color(0xFFFAF7F0)     // Warm Vanilla Stock
val RisoPaperNewsprint = Color(0xFFEAE5D9) // Heavy Tooth Newsprint Stock

// 8 Fluorescent Inks
val RisoPink = Color(0xFFFF48B0)          // Fluorescent Pink
val RisoBlue = Color(0xFF2E5BFF)          // Federal / Process Blue
val RisoYellow = Color(0xFFFFC800)        // Sunflower / Process Yellow
val RisoGreen = Color(0xFF00A95C)         // Vibrant Kelly Green
val RisoOrange = Color(0xFFFF6B35)        // Bright Orange
val RisoViolet = Color(0xFF7B4DFF)        // Fluorescent Violet
val RisoTeal = Color(0xFF00B4A6)          // Medium Teal / Seafoam
val RisoSlate = Color(0xFF8A8578)         // Muted Slate

// Semantic Inks
val RisoIncome = Color(0xFF00874A)        // Semantic Ledger Positive
val RisoExpense = Color(0xFFD63A1E)       // Semantic Ledger Debit

// -------------------------------------------------------------------------
// Theme Compatibility Reactive Tokens (Seamless Day / Night Adaptability)
// -------------------------------------------------------------------------
val RisoPaper: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.paperColor

val RisoCard: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.cardColor

val RisoInk: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.inkColor

val RisoInkSoft: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.inkSoftColor

val LumaObsidian: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.paperColor

val LumaDeepNavy: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.cardColor

val LumaSurface: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.cardColor

val LumaSurfaceElevated: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalRisoTheme.current.isDark) Color(0xFF24221E) else Color(0xFFFAF7F0)

val LumaSurfaceHighlight: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalRisoTheme.current.isDark) Color(0xFF2E2C26) else Color(0xFFEFE9DC)

val LumaSurfaceGlow: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.inkColor

val LumaTextPrimary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.inkColor

val LumaTextSecondary: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.inkSoftColor

val LumaTextMuted: Color
    @Composable
    @ReadOnlyComposable
    // Light: #6E6759 clears 4.5:1 on paper #F5F1E8 (old #8E877B was 3.16:1).
    get() = if (LocalRisoTheme.current.isDark) Color(0xFFA8A296) else Color(0xFF6E6759)

val LumaChampagne: Color
    @Composable
    @ReadOnlyComposable
    get() = if (LocalRisoTheme.current.isDark) Color(0xFFFFD95A) else RisoYellow

val LumaBorderSubtle: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.inkColor

val LumaBorderGlowing: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.primaryAccent

val LumaGlassFill: Color
    @Composable
    @ReadOnlyComposable
    get() = LocalRisoTheme.current.cardColor

val LumaCyan = RisoBlue                   // Blueprint / Snapshot domain
val LumaCyanSoft = Color(0xFF1F44D4)
val LumaViolet = RisoViolet               // Cognitive / Mind domain
val LumaVioletSoft = Color(0xFF6536E4)
val LumaMint = RisoIncome                 // Money domain
val LumaMintSoft = Color(0xFF006B3A)
val LumaAmber = RisoOrange                // Time domain
val LumaAmberSoft = Color(0xFFDE531E)
val LumaCoral = RisoExpense               // Decision domain

// Material 3 Fallback tokens
val Purple80 = RisoViolet
val PurpleGrey80 = RisoInkSoftLight
val Pink80 = RisoPink
val Purple40 = RisoViolet
val PurpleGrey40 = RisoInkSoftLight
val Pink40 = RisoPink



