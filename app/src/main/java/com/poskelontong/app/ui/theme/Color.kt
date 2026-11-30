package com.poskelontong.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// =============================================================
// Palet "Bakery POS" — terang, hangat, lembut.
// Cream background, aksen oranye terakota, teks cokelat gelap.
// =============================================================

val Cream = Color(0xFFFBF6EE)
val CreamDeep = Color(0xFFF4ECDF)
val PaperWhite = Color(0xFFFFFFFF)
val Sand = Color(0xFFF1E7D6)
val Terracotta = Color(0xFFE07A3F)
val TerracottaDeep = Color(0xFFC9632B)
val PeachSoft = Color(0xFFFFE7D3)
val Cocoa = Color(0xFF8B6F47)
val CocoaSoft = Color(0xFFEADFCB)
val Espresso = Color(0xFF2E2620)
val Mocha = Color(0xFF7A6A58)
val OutlineWarm = Color(0xFFE7DBC8)
val BerryRed = Color(0xFFC0392B)
val LeafGreen = Color(0xFF4C8C4A)

private val BakeryLightScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = PeachSoft,
    onPrimaryContainer = TerracottaDeep,
    secondary = Cocoa,
    onSecondary = Color.White,
    secondaryContainer = CocoaSoft,
    onSecondaryContainer = Espresso,
    background = Cream,
    onBackground = Espresso,
    surface = PaperWhite,
    onSurface = Espresso,
    surfaceVariant = Sand,
    onSurfaceVariant = Mocha,
    outline = OutlineWarm,
    error = BerryRed,
    onError = Color.White,
)

private val BakeryDarkScheme = darkColorScheme(
    primary = Color(0xFFF0915A),
    onPrimary = Color(0xFF2E2620),
    primaryContainer = Color(0xFF5A3A22),
    onPrimaryContainer = Color(0xFFFFD9C0),
    secondary = Color(0xFFCDB08A),
    onSecondary = Color(0xFF2E2620),
    background = Color(0xFF1C1814),
    onBackground = Color(0xFFF1E7D6),
    surface = Color(0xFF26211B),
    onSurface = Color(0xFFF1E7D6),
    surfaceVariant = Color(0xFF352E26),
    onSurfaceVariant = Color(0xFFCDBFA8),
    outline = Color(0xFF4A4036),
    error = Color(0xFFFFB4A6),
    onError = Color(0xFF2E2620),
)

fun bakeryLightColorScheme(): ColorScheme = BakeryLightScheme
fun bakeryDarkColorScheme(): ColorScheme = BakeryDarkScheme

// =============================================================
// Palet "Gradient Glass" — kaca gradien ala iOS 26.
// Terang: mist putih kebiruan, aksen biru/aqua.
// Gelap: ink biru tua, aksen biru cerah & mint.
// =============================================================

val GlassBlue = Color(0xFF0A84FF)
val GlassBlueDeep = Color(0xFF0062CC)
val GlassMint = Color(0xFF30C7A5)
val GlassLavender = Color(0xFF8E7BFF)
val GlassInk = Color(0xFFE9F1FF)

private val GradientGlassLightScheme = lightColorScheme(
    primary = GlassBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFF),
    onPrimaryContainer = Color(0xFF002B5C),
    secondary = GlassMint,
    onSecondary = Color(0xFF00382E),
    secondaryContainer = Color(0xFFD6F5EC),
    onSecondaryContainer = Color(0xFF0B3B2F),
    background = Color(0xFFF5F9FF),
    onBackground = Color(0xFF162238),
    surface = Color(0xE6FFFFFF),
    onSurface = Color(0xFF162238),
    surfaceVariant = Color(0xFFE4ECFB),
    onSurfaceVariant = Color(0xFF52627D),
    outline = Color(0xFFB9C8E0),
    error = Color(0xFFD9342B),
    onError = Color.White,
)

private val GradientGlassDarkScheme = darkColorScheme(
    primary = Color(0xFF6EA8FF),
    onPrimary = Color(0xFF061733),
    primaryContainer = Color(0xFF163A6B),
    onPrimaryContainer = Color(0xFFD9E8FF),
    secondary = Color(0xFF6FE0C1),
    onSecondary = Color(0xFF053027),
    secondaryContainer = Color(0xFF114B3E),
    onSecondaryContainer = Color(0xFFD2F5EA),
    background = Color(0xFF070B18),
    onBackground = GlassInk,
    surface = Color(0x40263347),
    onSurface = GlassInk,
    surfaceVariant = Color(0xFF1E2A44),
    onSurfaceVariant = Color(0xFFBAC8E0),
    outline = Color(0xFF3B4B68),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF3B0008),
)

fun gradientGlassLightColorScheme(): ColorScheme = GradientGlassLightScheme
fun gradientGlassDarkColorScheme(): ColorScheme = GradientGlassDarkScheme