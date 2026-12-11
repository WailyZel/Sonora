package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SonoraDarkColorScheme = darkColorScheme(
    primary = SignalAccent,
    onPrimary = Color.White,
    primaryContainer = GraphiteElevated,
    onPrimaryContainer = TextPrimary,
    secondary = TextPrimary,
    onSecondary = OledBlack,
    secondaryContainer = GraphiteCard,
    onSecondaryContainer = TextPrimary,
    tertiary = SignalGold,
    onTertiary = OledBlack,
    background = OledBlack,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = OledBlack,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = GraphiteElevated,
    outline = HairlineBorder,
    outlineVariant = HairlineSubtle,
    error = SignalAccent,
    onError = Color.White
)

@Composable
fun SonoraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = SonoraDarkColorScheme,
        typography = SonoraTypography,
        content = content
    )
}
