package com.poskelontong.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.CardColors
import androidx.compose.ui.graphics.Color

// Spotify-ish green + Nothing OS white accent on matte black
val SpotifyGreen = Color(0xFF1DB954)
val SpotifyBlack = Color(0xFF0A0A0A)
val MatteSurface = Color(0xFF121212)
val ThinGlassBorder = Color(0xFF2A2A2A)
val GlassSurface = Color(0xFF1A1A1A)
val TextOnGlass = Color(0xFFFFFFFF)

val GlassCardColors = CardColors(
    containerColor = GlassSurface,
    contentColor = TextOnGlass,
    disabledContainerColor = GlassSurface.copy(alpha = 0.5f),
    disabledContentColor = TextOnGlass.copy(alpha = 0.5f)
)

private val DarkColorScheme = darkColorScheme(
    background = SpotifyBlack,
    surface = MatteSurface,
    surfaceVariant = GlassSurface,
    primary = SpotifyGreen,
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1DB954).copy(alpha = 0.15f),
    onPrimaryContainer = SpotifyGreen,
    secondary = Color(0xFF8E8E8E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2A2A2A),
    onSecondaryContainer = Color(0xFFFFFFFF),
    tertiary = Color(0xFFBB86FC),
    onTertiary = Color(0xFF000000),
    error = Color(0xFFCF6679),
    onError = Color(0xFF000000),
    inverseSurface = Color(0xFF1A1A1A),
    inverseOnSurface = Color(0xFFE6E6E6),
    inversePrimary = SpotifyGreen,
    surfaceDim = Color(0xFF0C0C0C),
    surfaceBright = Color(0xFF2A2A2A),
    surfaceContainerLowest = Color(0xFF0A0A0A),
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF1A1A1A),
    surfaceContainerHigh = Color(0xFF242424),
    surfaceContainerHighest = Color(0xFF2E2E2E),
)

private val LightColorScheme = lightColorScheme(
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF2F2F2),
    primary = SpotifyGreen,
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF1DB954).copy(alpha = 0.15f),
    onPrimaryContainer = SpotifyGreen,
    secondary = Color(0xFF6E6E6E),
    onSecondary = Color(0xFF000000),
    secondaryContainer = Color(0xFFE6E6E6),
    onSecondaryContainer = Color(0xFF000000),
    tertiary = Color(0xFFBB86FC),
    onTertiary = Color(0xFF000000),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    inverseSurface = Color(0xFF1A1A1A),
    inverseOnSurface = Color(0xFFE6E6E6),
    inversePrimary = SpotifyGreen,
)

fun dynamicDarkColorScheme(): ColorScheme = DarkColorScheme
fun dynamicLightColorScheme(): ColorScheme = LightColorScheme