package com.poskelontong.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

// =============================================================
// Palet "Bakery POS" — terang, hangat, lembut.
// Cream background, aksen oranye terakota, teks cokelat gelap.
// =============================================================

// Warna inti
val Cream = Color(0xFFFBF6EE)          // background utama (krem hangat)
val CreamDeep = Color(0xFFF4ECDF)      // background section
val PaperWhite = Color(0xFFFFFFFF)     // permukaan kartu
val Sand = Color(0xFFF1E7D6)           // surface variant / chip
val Terracotta = Color(0xFFE07A3F)     // primary (oranye terakota)
val TerracottaDeep = Color(0xFFC9632B) // primary tekan
val PeachSoft = Color(0xFFFFE7D3)      // primary container
val Cocoa = Color(0xFF8B6F47)          // secondary (cokelat)
val CocoaSoft = Color(0xFFEADFCB)
val Espresso = Color(0xFF2E2620)       // teks utama (cokelat espresso)
val Mocha = Color(0xFF7A6A58)          // teks sekunder
val OutlineWarm = Color(0xFFE7DBC8)    // garis tepi kartu
val BerryRed = Color(0xFFC0392B)       // error / stok menipis
val LeafGreen = Color(0xFF4C8C4A)      // sukses / stok aman

// Skema terang (dipakai utama)
private val BakeryLightScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = PeachSoft,
    onPrimaryContainer = TerracottaDeep,
    secondary = Cocoa,
    onSecondary = Color.White,
    secondaryContainer = CocoaSoft,
    onSecondaryContainer = Espresso,
    tertiary = LeafGreen,
    onTertiary = Color.White,
    background = Cream,
    onBackground = Espresso,
    surface = PaperWhite,
    onSurface = Espresso,
    surfaceVariant = Sand,
    onSurfaceVariant = Mocha,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Cream,
    surfaceContainer = CreamDeep,
    surfaceContainerHigh = Sand,
    surfaceContainerHighest = CocoaSoft,
    outline = OutlineWarm,
    outlineVariant = OutlineWarm,
    error = BerryRed,
    onError = Color.White,
    errorContainer = Color(0xFFFFE1DC),
    onErrorContainer = BerryRed,
)

// Skema gelap (opsional, tetap disediakan bila perangkat gelap)
private val BakeryDarkScheme = darkColorScheme(
    primary = Color(0xFFF0915A),
    onPrimary = Color(0xFF2E2620),
    primaryContainer = Color(0xFF5A3A22),
    onPrimaryContainer = Color(0xFFFFD9C0),
    secondary = Color(0xFFCDB08A),
    onSecondary = Color(0xFF2E2620),
    secondaryContainer = Color(0xFF4A3B2A),
    onSecondaryContainer = Color(0xFFEADFCB),
    tertiary = Color(0xFF8FBF8E),
    background = Color(0xFF1C1814),
    onBackground = Color(0xFFF1E7D6),
    surface = Color(0xFF26211B),
    onSurface = Color(0xFFF1E7D6),
    surfaceVariant = Color(0xFF352E26),
    onSurfaceVariant = Color(0xFFCDBFA8),
    outline = Color(0xFF4A4036),
    outlineVariant = Color(0xFF4A4036),
    error = Color(0xFFFFB4A6),
    onError = Color(0xFF2E2620),
)

fun bakeryLightColorScheme(): ColorScheme = BakeryLightScheme
fun bakeryDarkColorScheme(): ColorScheme = BakeryDarkScheme