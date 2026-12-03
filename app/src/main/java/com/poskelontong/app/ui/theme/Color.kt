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

// =============================================================
// Preset premium: Midnight Glass, Warm Paper, Neon Kasir.
// Semua diturunkan dari palet yang sudah ada agar kontras tetap aman.
// =============================================================

private val MidnightGlassLightScheme = GradientGlassLightScheme.copy(
    primary = Color(0xFF5B5BD6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E2FF),
    onPrimaryContainer = Color(0xFF1A1A5E),
    secondary = Color(0xFF8B5CF6),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0E7FF),
    onSecondaryContainer = Color(0xFF32155A),
    background = Color(0xFFF7F5FF),
    onBackground = Color(0xFF17142B),
    surface = Color(0xF2FFFFFF),
    onSurface = Color(0xFF17142B),
    surfaceVariant = Color(0xFFE9E4FA),
    onSurfaceVariant = Color(0xFF5B5473),
    outline = Color(0xFFC9C0E8)
)

private val MidnightGlassDarkScheme = GradientGlassDarkScheme.copy(
    primary = Color(0xFFA99BFF),
    onPrimary = Color(0xFF100A33),
    primaryContainer = Color(0xFF2E246B),
    onPrimaryContainer = Color(0xFFE6E0FF),
    secondary = Color(0xFFD0A8FF),
    onSecondary = Color(0xFF2A1140),
    secondaryContainer = Color(0xFF44245F),
    onSecondaryContainer = Color(0xFFF2E6FF),
    background = Color(0xFF080614),
    onBackground = Color(0xFFEDE8FF),
    surface = Color(0x4017102E),
    onSurface = Color(0xFFEDE8FF),
    surfaceVariant = Color(0xFF211A3D),
    onSurfaceVariant = Color(0xFFC8BDE6),
    outline = Color(0xFF483D68)
)

private val WarmPaperLightScheme = BakeryLightScheme.copy(
    primary = Color(0xFFB45309),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFDEBC8),
    onPrimaryContainer = Color(0xFF4A2800),
    secondary = Color(0xFF7C6A4D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF0E5D2),
    onSecondaryContainer = Color(0xFF2C2114),
    background = Color(0xFFFBF7EF),
    onBackground = Color(0xFF2A2118),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF2A2118),
    surfaceVariant = Color(0xFFF0E7D7),
    onSurfaceVariant = Color(0xFF6F6250),
    outline = Color(0xFFDCCDB6)
)

private val WarmPaperDarkScheme = BakeryDarkScheme.copy(
    primary = Color(0xFFE9B56B),
    onPrimary = Color(0xFF3A2400),
    primaryContainer = Color(0xFF5C3D12),
    onPrimaryContainer = Color(0xFFFFE2B4),
    secondary = Color(0xFFD6C09B),
    onSecondary = Color(0xFF2A2114),
    background = Color(0xFF1B1712),
    onBackground = Color(0xFFF3E9D8),
    surface = Color(0xFF241E17),
    onSurface = Color(0xFFF3E9D8),
    surfaceVariant = Color(0xFF332A20),
    onSurfaceVariant = Color(0xFFD0C1A9),
    outline = Color(0xFF4D4133)
)

private val NeonKasirLightScheme = GradientGlassLightScheme.copy(
    primary = Color(0xFFD1006B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E8),
    onPrimaryContainer = Color(0xFF4D0026),
    secondary = Color(0xFF00A88F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFBF2),
    onSecondaryContainer = Color(0xFF00382E),
    background = Color(0xFFF9F4FF),
    onBackground = Color(0xFF1D1029),
    surface = Color(0xF2FFFFFF),
    onSurface = Color(0xFF1D1029),
    surfaceVariant = Color(0xFFF1E2FA),
    onSurfaceVariant = Color(0xFF655570),
    outline = Color(0xFFD7BEE8)
)

private val NeonKasirDarkScheme = GradientGlassDarkScheme.copy(
    primary = Color(0xFFFF5DA2),
    onPrimary = Color(0xFF3D0020),
    primaryContainer = Color(0xFF6B0A3E),
    onPrimaryContainer = Color(0xFFFFD9E8),
    secondary = Color(0xFF52FFD0),
    onSecondary = Color(0xFF00382E),
    secondaryContainer = Color(0xFF0B4B3E),
    onSecondaryContainer = Color(0xFFCFFBF2),
    background = Color(0xFF05010C),
    onBackground = Color(0xFFF8ECFF),
    surface = Color(0x401B0B2B),
    onSurface = Color(0xFFF8ECFF),
    surfaceVariant = Color(0xFF251333),
    onSurfaceVariant = Color(0xFFD4BFE2),
    outline = Color(0xFF513A63)
)

fun midnightGlassLightColorScheme(): ColorScheme = MidnightGlassLightScheme
fun midnightGlassDarkColorScheme(): ColorScheme = MidnightGlassDarkScheme
fun warmPaperLightColorScheme(): ColorScheme = WarmPaperLightScheme
fun warmPaperDarkColorScheme(): ColorScheme = WarmPaperDarkScheme
fun neonKasirLightColorScheme(): ColorScheme = NeonKasirLightScheme
fun neonKasirDarkColorScheme(): ColorScheme = NeonKasirDarkScheme