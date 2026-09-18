package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// =========================================================================
// Luma Editorial Personal OS Color System
// Inspired by high-end publication monographs, architectural studios, and
// precision timepieces. Moves away from generic Material saturated pastels
// into a warm, grounded, monastic dark palette.
// =========================================================================

// Foundational Obsidian & Architectural Stone Surfaces
val LumaObsidian = Color(0xFF0E0F13)           // Warm Noir Canvas (non-clipping deep background)
val LumaDeepNavy = Color(0xFF14151B)           // Recessed Base Tile / Card Underlay
val LumaSurface = Color(0xFF1A1C24)            // Primary Architectural Tile Surface
val LumaSurfaceElevated = Color(0xFF22242F)    // Elevated Surface for Active Panels & Sheets
val LumaSurfaceHighlight = Color(0xFF2A2D3A)   // Interactive Hover & Focused Container Fill
val LumaSurfaceGlow = Color(0xFF333747)        // Subtle Structural Rim Accent

// Editorial Typography Tones (Warm print-ink & archival parchment)
val LumaTextPrimary = Color(0xFFF5F4F0)        // Editorial Warm Parchment (High legibility, zero eye fatigue)
val LumaTextSecondary = Color(0xFFA3A6B4)      // Cool Zinc Muted Body
val LumaTextMuted = Color(0xFF6E7282)          // Subdued Caption & Timestamp Slate
val LumaChampagne = Color(0xFFEDE3D2)          // Warm Editorial Cream Accent

// Architectural Hairlines & Structural Dividers
val LumaBorderSubtle = Color(0xFF252834)       // Precision 1px Hairline Frame
val LumaBorderGlowing = Color(0xFF383C4D)      // Focused / Selected Contour
val LumaGlassFill = Color(0xCC1A1C24)          // Monastic semi-translucent backdrop

// Restrained Editorial Domain Accents (Natural, deliberate, non-neon)
val LumaCyan = Color(0xFF4F6BF5)               // French Ultramarine / Lapis — Synthesis & Overview
val LumaCyanSoft = Color(0xFF3B56E0)
val LumaViolet = Color(0xFF9676ED)             // Heather Iris — Introspection & Cognitive Garden
val LumaVioletSoft = Color(0xFF825CE0)
val LumaMint = Color(0xFF28B485)               // Nordic Spruce & Sage — Financial Vitality & Resilience
val LumaMintSoft = Color(0xFF209A70)
val LumaAmber = Color(0xFFE5A138)              // Solar Ochre & Honey — Natural Rhythm & Time Flow
val LumaAmberSoft = Color(0xFFCC8C2D)
val LumaCoral = Color(0xFFE8586E)              // Persian Rose & Terracotta — Calibrated Decisions & Alerts

// Material 3 Fallback tokens
val Purple80 = LumaViolet
val PurpleGrey80 = LumaTextSecondary
val Pink80 = LumaCoral
val Purple40 = LumaVioletSoft
val PurpleGrey40 = LumaTextMuted
val Pink40 = LumaCoral

