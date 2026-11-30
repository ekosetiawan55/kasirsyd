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