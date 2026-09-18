package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * ============================================================================
 * RISO PRINT DESIGN SYSTEM TOKENS & SPECIFICATION
 * ============================================================================
 * Grounded in physical screen-printing and risograph reproduction traditions.
 * Strict mechanical constraints:
 * 1. No Gradients, Ever (Halftone screens only)
 * 2. Ink, Not Light (Solid 0-blur hard offset shadows)
 * 3. Flat Ink Overprint (One ink per plate, multiplying on overprint)
 * 4. 2px Solid Ink Borders & Sharp Zero-Radius Cut Edges
 * 5. Chunky Structural Typography (Uppercase 800-weight micro-labels, Tabular Numerals)
 * ============================================================================
 */

object RisoColorTokens {
    // Light Substrate & Stocks (Day Press)
    val PaperStock = Color(0xFFF5F1E8)        // Primary uncoated cream paper stock
    val PaperStockWarm = Color(0xFFFDFCF7)    // Warm light printing stock
    val PaperStockNewsprint = Color(0xFFECE6D8)// Raw recycled newsprint stock
    val CardStock = Color(0xFFFDFBF6)         // High-contrast crisp paper plate

    // Dark Substrate & Stocks (Night Press)
    val PaperStockDark = Color(0xFF141311)    // Matte carbon black paper substrate
    val CardStockDark = Color(0xFF1E1D19)     // Elevated charcoal print plate

    // Inks & Washes - Light
    val CarbonInk = Color(0xFF1C1A17)         // Deep dense carbon black ink
    val DilutedInk = Color(0xFF6B6459)        // Soft muted secondary ink wash
    val InkWash = Color(0xFFE5DFD3)           // Pale hairline wash substrate

    // Inks & Washes - Dark
    val CarbonInkDark = Color(0xFFF5F1E8)     // High-contrast cream surface ink
    val DilutedInkDark = Color(0xFFA8A296)    // Muted bone secondary ink wash

    // 8 Fluorescent & Spot Inks
    val FluorescentPink = Color(0xFFFF48B0)   // Spot Pink
    val FederalBlue = Color(0xFF2E5BFF)       // Primary Process Blue
    val SunflowerYellow = Color(0xFFFFC800)   // Fluorescent Yellow
    val KellyGreen = Color(0xFF00A95C)        // Spot Green
    val BrightOrange = Color(0xFFFF6B35)      // Fluorescent Orange
    val DeepViolet = Color(0xFF7B4DFF)        // Spot Violet
    val SeafoamTeal = Color(0xFF00B4A6)       // Medium Teal
    val WarmSlate = Color(0xFF8A8578)         // Neutral Press Slate

    // Semantic Ledger Inks
    val LedgerIncome = Color(0xFF00874A)      // Cash inflow green
    val LedgerExpense = Color(0xFFD63A1E)     // Cash outflow red
}

/**
 * Unified Theme Specification for Riso Print System
 * Explicitly defines Light (Day Press) and Dark (Night Press) variants.
 * Uses high-contrast ink-on-ink strategies rather than digital surface elevations.
 */
enum class RisoThemeVariant {
    LIGHT,
    DARK
}

data class RisoThemeSpec(
    val variant: RisoThemeVariant,
    val name: String,
    val paperColor: Color,
    val cardColor: Color,
    val inkColor: Color,
    val inkSoftColor: Color,
    val inkWashColor: Color,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val tertiaryAccent: Color,
    val halftoneDotColor: Color,
    val borderInkColor: Color,
    val isDark: Boolean = variant == RisoThemeVariant.DARK
)

object RisoThemes {
    val Light = RisoThemeSpec(
        variant = RisoThemeVariant.LIGHT,
        name = "Day Press (Uncoated Cream)",
        paperColor = RisoColorTokens.PaperStock,
        cardColor = RisoColorTokens.CardStock,
        inkColor = RisoColorTokens.CarbonInk,
        inkSoftColor = RisoColorTokens.DilutedInk,
        inkWashColor = RisoColorTokens.InkWash,
        primaryAccent = RisoColorTokens.FluorescentPink,
        secondaryAccent = RisoColorTokens.FederalBlue,
        tertiaryAccent = RisoColorTokens.SunflowerYellow,
        halftoneDotColor = RisoColorTokens.CarbonInk.copy(alpha = 0.20f),
        borderInkColor = RisoColorTokens.CarbonInk
    )

    val Dark = RisoThemeSpec(
        variant = RisoThemeVariant.DARK,
        name = "Night Press (Carbon Stock)",
        paperColor = RisoColorTokens.PaperStockDark,
        cardColor = RisoColorTokens.CardStockDark,
        inkColor = RisoColorTokens.CarbonInkDark,
        inkSoftColor = RisoColorTokens.DilutedInkDark,
        inkWashColor = Color(0xFF2E2C26),
        primaryAccent = RisoColorTokens.FluorescentPink,
        secondaryAccent = RisoColorTokens.FederalBlue,
        tertiaryAccent = RisoColorTokens.SunflowerYellow,
        halftoneDotColor = RisoColorTokens.CarbonInkDark.copy(alpha = 0.15f),
        borderInkColor = RisoColorTokens.CarbonInkDark
    )
}

object RisoDimensionTokens {
    val BorderInkWidth: Dp = 2.dp             // Strict 2px ink boundary rule
    val BorderFineWidth: Dp = 1.dp            // Internal hairline registration mark
    val CornerRadiusSharp: Dp = 0.dp          // Sharp print edge (Zero radius)
    val CornerRadiusTight: Dp = 2.dp          // Minimal corner press cut
    val CornerRadiusStandard: Dp = 4.dp       // Capped corner radius
    val HardShadowOffset: Dp = 4.dp           // 0-blur solid shadow depth
    val HalftoneDefaultSpacing: Float = 5.0f  // Default halftone grid density (dp)
    val HalftoneDotRadius: Float = 1.2f       // Base halftone dot size (dp)
    val MinTouchTarget: Dp = 48.dp            // Android accessibility standard
}

object RisoTypeTokens {
    // Micro-label: Uppercase 800-weight with wide letter spacing (0.14em tracking)
    val LabelMicro = TextStyle(
        fontFamily = EditorialSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 1.6.sp,
        color = RisoColorTokens.CarbonInk
    )

    val LabelStandard = TextStyle(
        fontFamily = EditorialSansFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.4.sp,
        color = RisoColorTokens.CarbonInk
    )

    // Tabular Figures: Aligned columns for currency and counts
    val TabularDisplay = TextStyle(
        fontFamily = EditorialMonoFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-1).sp,
        color = RisoColorTokens.CarbonInk
    )

    val TabularHeadline = TextStyle(
        fontFamily = EditorialMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.5).sp,
        color = RisoColorTokens.CarbonInk
    )

    val TabularBody = TextStyle(
        fontFamily = EditorialMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.sp,
        color = RisoColorTokens.CarbonInk
    )

    // Monograph & Headline Display
    val MonographHero = TextStyle(
        fontFamily = EditorialSerifFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
        color = RisoColorTokens.CarbonInk
    )

    val MonographTitle = TextStyle(
        fontFamily = EditorialSerifFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp,
        color = RisoColorTokens.CarbonInk
    )
}

/**
 * The 5 Non-Negotiable Riso Rules (Physical print manifesto)
 */
data class RisoPrinciple(
    val number: Int,
    val title: String,
    val rule: String,
    val rationale: String
)

object RisoDesignPrinciples {
    val Rules = listOf(
        RisoPrinciple(
            number = 1,
            title = "No Gradients, Ever",
            rule = "Shading is rendered exclusively via halftone dot screens, never linear or radial CSS gradients.",
            rationale = "Gradients read as generic digital templates. Halftone dots give mechanical texture and authentic ink distribution."
        ),
        RisoPrinciple(
            number = 2,
            title = "Ink, Not Light",
            rule = "Shadows are solid offset ink blocks (3-4dp offset, zero blur radius) using carbon ink.",
            rationale = "Physical print substrate does not emit light or glow. Elevation is represented by physical paper overlap."
        ),
        RisoPrinciple(
            number = 3,
            title = "Flat Ink Overprint",
            rule = "One ink per screen. When plates misregister, overlapping passes produce physical overprint multiplication.",
            rationale = "Captures the beauty of physical cylinder misalignments and ink transparency."
        ),
        RisoPrinciple(
            number = 4,
            title = "2px Ink Borders & Sharp Edges",
            rule = "All cards, badges, and surfaces have a crisp 2px solid ink border with sharp, zero-radius print cuts.",
            rationale = "Soft rounded pills read as generic smartphone software; sharp corners honor paper guillotine trimming."
        ),
        RisoPrinciple(
            number = 5,
            title = "Chunky Structural Type",
            rule = "Micro-labels are uppercase 800-weight at 0.14em tracking; figures are monospaced tabular numerals.",
            rationale = "Guarantees perfect column vertical alignment for ledger entries and instant visual scanning."
        )
    )

    val PhysicalTraditions = listOf(
        "Editorial Brutalist" to "From Swiss editorial design and financial print: typography is the interface, numbers are the hero.",
        "Riso Print (Selected)" to "From physical risograph screen-printing: flat spot inks, halftone dot screens, deliberate off-register passes.",
        "Modern Ledger" to "From the accountant's paper ledger: cream ruled paper, red and black ink, receipts with torn edges.",
        "Liquid Data" to "From generative data physicalisation: dynamic financial flows and behavioral feedback loops."
    )
}
