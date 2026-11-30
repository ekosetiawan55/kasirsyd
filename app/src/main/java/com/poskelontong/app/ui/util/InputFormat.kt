package com.poskelontong.app.ui.util

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import java.text.NumberFormat
import java.util.Locale

/** Keyboard untuk input angka (qty, stok, nominal). */
val NumericKeyboard = KeyboardOptions(keyboardType = KeyboardType.Number)

/** Keyboard angka desimal (untuk qty yang bisa pecahan). */
val DecimalKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal)

/** Keyboard teks dengan kapitalisasi otomatis setiap karakter. */
val UppercaseKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)

/** Keyboard teks dengan kapitalisasi tiap awal kata (nama toko/brand, alamat, footer). */
val WordsKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Words)

/**
 * Format angka menjadi "Rp 1.234.567" saat diketik.
 * Menerima input bebas (digit/dot/spasi/"Rp"), mengembalikan digit yang sudah
 * dikelompokkan dengan titik ribuan.
 */
fun formatRupiahInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.trimStart('0')
    if (digits.isEmpty()) return ""
    return "Rp " + NumberFormat.getNumberInstance(Locale("in", "ID")).format(digits.toLongOrNull() ?: 0L)
}

/** Parse balik hasil formatRupiahInput menjadi Long. */
fun parseRupiah(formatted: String): Long =
    formatted.filter { it.isDigit() }.toLongOrNull() ?: 0L

/** Format angka polos (tanpa "Rp ") dengan titik ribuan, untuk field stok/qty. */
fun formatNumberInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.trimStart('0')
    if (digits.isEmpty()) return ""
    return NumberFormat.getNumberInstance(Locale("in", "ID")).format(digits.toLongOrNull() ?: 0L)
}

fun parseNumber(formatted: String): Long =
    formatted.filter { it.isDigit() }.toLongOrNull() ?: 0L
