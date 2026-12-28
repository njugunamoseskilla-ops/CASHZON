package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = RoyalPurple,
    onPrimary = CrispWhite,
    primaryContainer = LavenderSurface,
    onPrimaryContainer = RoyalPurple,
    secondary = MidnightNavy,
    onSecondary = CrispWhite,
    secondaryContainer = Color(0xFFE6E9F6),
    onSecondaryContainer = MidnightNavy,
    tertiary = EmeraldSuccess,
    onTertiary = CrispWhite,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldSuccess,
    background = SoftOffWhite,
    onBackground = InkPrimary,
    surface = CrispWhite,
    onSurface = InkPrimary,
    surfaceVariant = LavenderMist,
    onSurfaceVariant = InkSecondary,
    outline = CoolBorder,
    outlineVariant = Color(0xFFECEEF6),
    error = RoseError,
    onError = CrispWhite,
    errorContainer = RoseContainer,
    onErrorContainer = RoseError,
)

private val DarkColorScheme = darkColorScheme(
    primary = SoftViolet,
    onPrimary = MidnightNavy,
    primaryContainer = Color(0xFF33206B),
    onPrimaryContainer = LavenderSurface,
    secondary = Color(0xFFC5CCF5),
    onSecondary = MidnightNavy,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = DarkInkPrimary,
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF003824),
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = EmeraldContainer,
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkBorder,
    outlineVariant = Color(0xFF212652),
    error = Color(0xFFFCA5A5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = RoseContainer,
)

private val CashZoneShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun CashZoneTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = CashZoneTypography,
        shapes = CashZoneShapes,
        content = content
    )
}
