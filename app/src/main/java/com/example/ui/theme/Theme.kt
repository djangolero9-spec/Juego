package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val FrecuenciaColorScheme = darkColorScheme(
    primary = NixieAmber,
    onPrimary = PureInk,
    primaryContainer = NixieAmberContainer,
    onPrimaryContainer = NixieAmber,
    secondary = PhosphorMint,
    onSecondary = PureInk,
    secondaryContainer = PhosphorMintContainer,
    onSecondaryContainer = PhosphorMint,
    tertiary = RadOchre,
    onTertiary = PureInk,
    tertiaryContainer = RadOchreContainer,
    onTertiaryContainer = RadOchre,
    error = NeonCoral,
    onError = PureInk,
    errorContainer = NeonCoralContainer,
    onErrorContainer = NeonCoral,
    background = CrtVoid,
    onBackground = ParchmentText,
    surface = CrtSurface,
    onSurface = ParchmentText,
    surfaceVariant = CrtSurfaceElevated,
    onSurfaceVariant = MutedAshText,
    outline = CrtBorder,
    outlineVariant = CrtSurfaceHigh
)

private val FrecuenciaShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun FrecuenciaCeroTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FrecuenciaColorScheme,
        typography = AppTypography,
        shapes = FrecuenciaShapes,
        content = content
    )
}
