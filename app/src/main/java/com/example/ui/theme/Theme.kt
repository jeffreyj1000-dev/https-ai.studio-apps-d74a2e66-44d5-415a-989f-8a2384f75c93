package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ArcadeDarkColorScheme = darkColorScheme(
    primary = ArcadeCyan,
    onPrimary = CockpitBlack,
    primaryContainer = ArcadeBlue,
    onPrimaryContainer = TextPrimary,
    secondary = AfterburnerGold,
    onSecondary = CockpitBlack,
    tertiary = AlertCrimson,
    onTertiary = TextPrimary,
    background = CockpitBlack,
    onBackground = TextPrimary,
    surface = CockpitSurface,
    onSurface = TextPrimary,
    surfaceVariant = CockpitCard,
    onSurfaceVariant = TextSecondary,
    outline = CockpitBorder,
    error = AlertCrimson,
    onError = TextPrimary,
)

@Composable
fun SkyStrikerTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ArcadeDarkColorScheme,
        typography = SkyStrikerTypography,
        content = content,
    )
}
