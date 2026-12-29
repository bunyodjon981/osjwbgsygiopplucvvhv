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
    primary = EdaYellow,
    onPrimary = EdaInk,
    primaryContainer = EdaYellowSoft,
    onPrimaryContainer = EdaInk,
    secondary = EdaGreen,
    onSecondary = Color.White,
    secondaryContainer = EdaGreenSoft,
    onSecondaryContainer = EdaGreen,
    tertiary = EdaRed,
    onTertiary = Color.White,
    tertiaryContainer = EdaRedSoft,
    onTertiaryContainer = EdaRed,
    background = EdaCanvasLight,
    onBackground = EdaInk,
    surface = EdaSurfaceLight,
    onSurface = EdaInk,
    surfaceVariant = EdaSurfaceVariantLight,
    onSurfaceVariant = EdaInkSecondary,
    outline = EdaOutlineLight,
    outlineVariant = EdaSurfaceVariantLight,
    error = EdaRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = EdaYellow,
    onPrimary = EdaInk,
    primaryContainer = EdaYellowContainerDark,
    onPrimaryContainer = EdaYellow,
    secondary = EdaGreen,
    onSecondary = Color.White,
    secondaryContainer = EdaGreenSoftDark,
    onSecondaryContainer = Color(0xFF6FE2A3),
    tertiary = EdaRed,
    onTertiary = Color.White,
    tertiaryContainer = EdaRedSoftDark,
    onTertiaryContainer = Color(0xFFFF9B9B),
    background = EdaCanvasDark,
    onBackground = EdaInkLight,
    surface = EdaSurfaceDark,
    onSurface = EdaInkLight,
    surfaceVariant = EdaSurfaceVariantDark,
    onSurfaceVariant = EdaInkLightSecondary,
    outline = EdaOutlineDark,
    outlineVariant = EdaSurfaceVariantDark,
    error = Color(0xFFFF6B6B),
    onError = EdaInk
)

val TezEdaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TezEdaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TezEdaTypography,
        shapes = TezEdaShapes,
        content = content
    )
}
