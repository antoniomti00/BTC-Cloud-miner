package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val HashPulseColorScheme = darkColorScheme(
    primary = BitcoinAmber,
    onPrimary = ObsidianCanvas,
    primaryContainer = BitcoinDeep,
    onPrimaryContainer = BitcoinGold,
    secondary = QuantumCyan,
    onSecondary = ObsidianCanvas,
    secondaryContainer = QuantumCyanDeep,
    onSecondaryContainer = QuantumCyanSoft,
    tertiary = EmeraldActive,
    onTertiary = ObsidianCanvas,
    background = ObsidianCanvas,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianCanvas,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceElevated,
    surfaceContainerHigh = ObsidianSurfaceBright,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF1C273D),
    error = CoralError,
    onError = Color.White,
    errorContainer = Color(0xFF3F1317),
    onErrorContainer = CoralSoft
)

val HashPulseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun HashPulseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HashPulseColorScheme,
        typography = AppTypography,
        shapes = HashPulseShapes,
        content = content
    )
}
