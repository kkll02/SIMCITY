package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val PrairieDarkColorScheme = darkColorScheme(
    primary = ForestEmeraldLight,
    onPrimary = Color(0xFF062518),
    primaryContainer = ForestEmerald,
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = GoldTreasury,
    onSecondary = Color(0xFF2B1800),
    secondaryContainer = Color(0xFF47300A),
    onSecondaryContainer = GoldBright,
    tertiary = WaterCyan,
    onTertiary = Color(0xFF002538),
    background = DeepSlateBg,
    onBackground = TextPrimaryLight,
    surface = HudGlassSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = HudGlassElevated,
    onSurfaceVariant = TextSecondaryLight,
    outline = HudBorder,
    error = AlertCoral,
    onError = Color(0xFF3F0A0A)
)

@Composable
fun PrairieCityTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = PrairieDarkColorScheme,
        typography = PrairieTypography,
        content = content
    )
}
