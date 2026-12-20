package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MyPdfLightColorScheme = lightColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = SoftPeach,
    onPrimaryContainer = OnIndigoContainer,
    secondary = RoseSecondary,
    onSecondary = Color.White,
    secondaryContainer = LavenderSoft,
    onSecondaryContainer = PlumDark,
    tertiary = PlumDeep,
    onTertiary = Color.White,
    background = WarmIvory,
    onBackground = TextCharcoal,
    surface = SurfaceWhite,
    onSurface = TextCharcoal,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = TextSlate,
    outline = BorderSubtle,
    outlineVariant = BorderSubtle,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorRed
)

private val MyPdfDarkColorScheme = darkColorScheme(
    primary = CoralPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF4A2535),
    onPrimaryContainer = Color(0xFFFFE9DF),
    secondary = RoseSecondary,
    onSecondary = Color.White,
    tertiary = Color(0xFFB57EDC),
    onTertiary = Color.White,
    background = Color(0xFF18131E),
    onBackground = Color(0xFFFDF8F5),
    surface = Color(0xFF241D2C),
    onSurface = Color(0xFFFDF8F5),
    surfaceVariant = Color(0xFF33293E),
    onSurfaceVariant = Color(0xFFD6C9DC),
    outline = Color(0xFF493B57),
    error = ErrorRed,
    onError = Color.White
)

val MyPdfShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun MyPDFTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) MyPdfDarkColorScheme else MyPdfLightColorScheme,
        typography = Typography,
        shapes = MyPdfShapes,
        content = content
    )
}
