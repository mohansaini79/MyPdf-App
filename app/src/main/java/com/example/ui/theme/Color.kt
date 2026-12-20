package com.example.ui.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// ============================================================================
// MyPDF Premium Visual Identity — Warm Peach, Soft Coral, Muted Rose & Deep Plum
// ============================================================================

val WarmPeach = Color(0xFFFFD3B5)
val CoralPrimary = Color(0xFFF47C68)
val RoseSecondary = Color(0xFFE98A9B)
val PlumDeep = Color(0xFF74416F)
val PlumDark = Color(0xFF522B4E)
val WarmIvory = Color(0xFFFFF8F1)
val SoftPeach = Color(0xFFFFEDE0)
val SoftPeachStrong = Color(0xFFFFD3B5)
val LavenderSoft = Color(0xFFF5EBF4)

// Soft Peach Header Gradient (Top of selected screens -> Warm Cream)
val WarmPeachHeaderGradientBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFD3B5),
        Color(0xFFFFE8D6),
        Color(0xFFFFF8F1)
    )
)

// Prominent Coral Gradient Action Button Brush
val CoralGradientButtonBrush = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFFF47C68),
        Color(0xFFE98A9B),
        Color(0xFF74416F)
    )
)

// Primary Brand Gradients (Soft Coral -> Muted Rose -> Deep Plum)
val CoralPlumGradientBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFF47C68),
        Color(0xFFE98A9B),
        Color(0xFF74416F)
    ),
    start = Offset(0f, 0f),
    end = Offset(1000f, 200f)
)

val CoralRoseGradientBrush = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFFF47C68),
        Color(0xFFE98A9B)
    )
)

// Semantic Aliases (mapped to the Warm Peach, Coral & Plum Design System — NO blue)
val IndigoPrimary = CoralPrimary
val IndigoDark = PlumDeep
val IndigoLight = SoftPeach
val IndigoContainer = SoftPeachStrong
val OnIndigoContainer = Color(0xFF29252D)

val VioletAccent = PlumDeep
val VioletSoft = LavenderSoft

// Neutral & Surface Palette — Cream, Pure White, Charcoal & Muted Gray
val BackgroundOffWhite = WarmIvory
val SurfaceWhite = Color(0xFFFFFFFF)
val SurfaceMuted = Color(0xFFF8EFE8)
val BorderSubtle = Color(0xFFEFE2D8)
val BorderFocused = CoralPrimary

val TextCharcoal = Color(0xFF29252D)
val TextSlate = Color(0xFF827C84)
val TextMuted = Color(0xFF9A939C)

// Semantic Status Colors
val SuccessGreen = Color(0xFF1E9B70)
val SuccessContainer = Color(0xFFE6F7F0)
val WarningAmber = Color(0xFFE58E26)
val WarningContainer = Color(0xFFFFF5E6)
val ErrorRed = Color(0xFFD9383A)
val ErrorContainer = Color(0xFFFDECEC)
