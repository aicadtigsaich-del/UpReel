package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val UpReelDarkColorScheme = darkColorScheme(
    primary = CrimsonRed,
    onPrimary = CrispWhite,
    primaryContainer = CrimsonRed.copy(alpha = 0.18f),
    onPrimaryContainer = CrimsonSoft,
    secondary = ElectricPurple,
    onSecondary = CrispWhite,
    secondaryContainer = ElectricPurple.copy(alpha = 0.2f),
    onSecondaryContainer = ElectricPurpleSoft,
    tertiary = CrispWhite,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = CrispWhite,
    surface = ObsidianSurface,
    onSurface = CrispWhite,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = SlateText,
    surfaceContainerHigh = ObsidianElevated,
    outline = SubtleBorder,
    outlineVariant = SubtleBorder
)

private val UpReelLightColorScheme = lightColorScheme(
    primary = CrimsonRed,
    onPrimary = CrispWhite,
    primaryContainer = CrimsonRed.copy(alpha = 0.12f),
    onPrimaryContainer = CrimsonRed,
    secondary = ElectricPurple,
    onSecondary = CrispWhite,
    secondaryContainer = ElectricPurple.copy(alpha = 0.14f),
    onSecondaryContainer = ElectricPurple,
    tertiary = LightTextPrimary,
    onTertiary = LightSurface,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerHigh = LightSurfaceVariant,
    outline = LightBorder,
    outlineVariant = LightBorder
)

val UpReelShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun UpReelTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) UpReelDarkColorScheme else UpReelLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = UpReelShapes,
        content = content
    )
}
