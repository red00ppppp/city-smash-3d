package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val CitySmashColorScheme = darkColorScheme(
    primary = SmashOrange,
    onPrimary = TextPrimary,
    secondary = NitroCyan,
    onSecondary = NightVoid,
    tertiary = CoinGold,
    onTertiary = NightVoid,
    background = NightVoid,
    onBackground = TextPrimary,
    surface = DeepSlate,
    onSurface = TextPrimary,
    surfaceVariant = GlassPanelSolid,
    onSurfaceVariant = TextMuted,
    error = SmashRed,
    onError = TextPrimary,
    outline = GlassBorder
)

@Composable
fun CitySmashTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CitySmashColorScheme,
        typography = Typography,
        content = content
    )
}
