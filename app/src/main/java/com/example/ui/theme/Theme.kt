package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MidnightDarkColorScheme = darkColorScheme(
    primary = MintSafe,
    onPrimary = OnMintSafe,
    primaryContainer = MidnightSurface2,
    onPrimaryContainer = MintSafe,
    secondary = GoldWarn,
    onSecondary = OnGoldWarn,
    secondaryContainer = MidnightSurface2,
    onSecondaryContainer = GoldWarn,
    tertiary = BlueInfo,
    onTertiary = OnBlueInfo,
    error = CrimsonDanger,
    onError = OnCrimsonDanger,
    background = MidnightBg,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = MidnightSurface2,
    onSurfaceVariant = TextMuted,
    outline = MidnightBorderStrong,
    outlineVariant = MidnightBorder
)

private val DaylightColorScheme = lightColorScheme(
    primary = Color(0xFF009B6B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F7EB),
    onPrimaryContainer = Color(0xFF043B29),
    secondary = Color(0xFFD99400),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF0C7),
    onSecondaryContainer = Color(0xFF472F00),
    tertiary = Color(0xFF1A6FD9),
    onTertiary = Color.White,
    error = Color(0xFFD92344),
    onError = Color.White,
    background = Color(0xFFF3F6FB),
    onBackground = Color(0xFF0F1A33),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1A33),
    surfaceVariant = Color(0xFFE7EDF7),
    onSurfaceVariant = Color(0xFF526280),
    outline = Color(0xFFCBD5E8),
    outlineVariant = Color(0xFFE0E7F2)
)

@Composable
fun SafeRouteTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) MidnightDarkColorScheme else DaylightColorScheme,
        typography = SafeRouteTypography,
        content = content
    )
}
