package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CastDeckColorScheme = darkColorScheme(
    primary = SignalCyan,
    onPrimary = DeckBackground,
    primaryContainer = SignalCyanContainer,
    onPrimaryContainer = SignalCyan,
    secondary = ConnectedEmerald,
    onSecondary = DeckBackground,
    secondaryContainer = ConnectedEmeraldContainer,
    onSecondaryContainer = ConnectedEmerald,
    tertiary = WarningAmber,
    onTertiary = DeckBackground,
    tertiaryContainer = WarningAmberContainer,
    onTertiaryContainer = WarningAmber,
    error = CleanupRose,
    onError = DeckBackground,
    errorContainer = CleanupRoseContainer,
    onErrorContainer = CleanupRose,
    background = DeckBackground,
    onBackground = DeckTextPrimary,
    surface = DeckSurface,
    onSurface = DeckTextPrimary,
    surfaceVariant = DeckSurfaceElevated,
    onSurfaceVariant = DeckTextSecondary,
    surfaceContainerLowest = DeckBackground,
    surfaceContainerLow = DeckSurface,
    surfaceContainer = DeckSurfaceElevated,
    surfaceContainerHigh = DeckSurfaceHigh,
    surfaceContainerHighest = DeckSurfaceBorder,
    outline = DeckSurfaceBorder,
    outlineVariant = DeckSurfaceHigh
)

private val CastDeckShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun CastDeckTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CastDeckColorScheme,
        typography = Typography,
        shapes = CastDeckShapes,
        content = content
    )
}
