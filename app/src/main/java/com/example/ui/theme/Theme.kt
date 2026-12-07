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

private val PrismDarkColorScheme = darkColorScheme(
    primary = PrismElectricCyan,
    onPrimary = Color(0xFF041C2C),
    primaryContainer = Color(0xFF0F3554),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = PrismCoralSpark,
    onSecondary = Color(0xFF2B070B),
    secondaryContainer = Color(0xFF4C1622),
    onSecondaryContainer = Color(0xFFFFD6D9),
    tertiary = PrismMintGlow,
    onTertiary = Color(0xFF05291D),
    background = PrismDeepObsidian,
    onBackground = PrismSoftInk,
    surface = PrismSlateSurface,
    onSurface = PrismSoftInk,
    surfaceVariant = PrismSlateContainer,
    onSurfaceVariant = PrismMutedInk,
    outline = Color(0xFF334155)
)

private val PrismLightColorScheme = lightColorScheme(
    primary = LightPrimaryIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = LightSecondaryCoral,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE4E6),
    onSecondaryContainer = Color(0xFF881337),
    tertiary = LightTertiaryTeal,
    onTertiary = Color.White,
    background = LightCanvas,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightMutedInk,
    outline = Color(0xFFCBD5E1)
)

val PrismShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PrismKeysTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PrismDarkColorScheme else PrismLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PrismTypography,
        shapes = PrismShapes,
        content = content
    )
}
