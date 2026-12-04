package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ObsidianColorScheme = darkColorScheme(
    primary = ElectricAzure,
    onPrimary = TextPrimary,
    secondary = EmeraldShield,
    onSecondary = TextPrimary,
    tertiary = AmberBeacon,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = SlateElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = SlateElevated,
    surfaceContainerHigh = SlateContainer,
    outline = SlateBorder,
    error = DangerRose,
    onError = ObsidianVoid,
)

@Composable
fun IsolatedBrowserTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ObsidianColorScheme,
        typography = Typography,
        content = content,
    )
}
