package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SituationRoomColorScheme = darkColorScheme(
    primary = CyanTactical,
    onPrimary = OceanVoid,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanTactical,
    secondary = AmberAlert,
    onSecondary = OceanVoid,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberAlert,
    tertiary = EmeraldStrong,
    onTertiary = OceanVoid,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = EmeraldStrong,
    error = RedCrisis,
    onError = TextPrimary,
    errorContainer = RedContainer,
    onErrorContainer = RedCrisis,
    background = OceanVoid,
    onBackground = TextPrimary,
    surface = SurfaceBase,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = OceanVoid,
    surfaceContainerLow = SurfaceBase,
    surfaceContainer = SurfaceElevated,
    surfaceContainerHigh = SurfaceCard,
    surfaceContainerHighest = SurfaceCard,
    outline = SurfaceBorder,
    outlineVariant = OceanGrid
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun WorldOrderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SituationRoomColorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
