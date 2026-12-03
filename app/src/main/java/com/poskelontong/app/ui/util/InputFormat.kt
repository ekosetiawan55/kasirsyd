package com.poskelontong.app.ui.util

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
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

private val ID_FORMAT = NumberFormat.getNumberInstance(Locale("in", "ID"))

/**
 * Format angka menjadi "1.000" / "100.000" / "1.000.000".
 * Awalan "Rp" TIDAK ditaruh di dalam field — sudah ada di labelnya.
 */
fun formatRupiahInput(raw: String): String {
    val digits = raw.filter { it.isDigit() }.trimStart('0')
    if (digits.isEmpty()) return ""
    return ID_FORMAT.format(digits.toLongOrNull() ?: 0L)
}

/** Parse balik hasil format jadi Long. */
fun parseRupiah(formatted: String): Long =
    formatted.filter { it.isDigit() }.toLongOrNull() ?: 0L

/** Format angka polos dengan titik ribuan (stok/qty). */
fun formatNumberInput(raw: String): String = formatRupiahInput(raw)

fun parseNumber(formatted: String): Long = parseRupiah(formatted)

/**
 * VisualTransformation: teks asli tetap digit polos, tampilan jadi "1.000.000".
 * OffsetMapping dihitung per digit sehingga cursor tidak lompat / error.
 */
object RupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.filter { it.isDigit() }
        val n = digits.length
        val formatted = if (n == 0) "" else ID_FORMAT.format(digits.toLongOrNull() ?: 0L)

        // Teks asli = digit polos. Pemisah ribuan muncul sebelum digit ke-i bila (n - i) % 3 == 0.
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val k = offset.coerceIn(0, n)
                var seps = 0
                for (i in 1 until k) if ((n - i) % 3 == 0) seps++
                return k + seps
            }

            override fun transformedToOriginal(offset: Int): Int =
                formatted.take(offset.coerceIn(0, formatted.length)).count { it.isDigit() }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

/** Normalisasi input nominal: hanya digit, tanpa nol di depan. Dipakai bersama RupiahVisualTransformation. */
fun rupiahDigits(raw: String): String = raw.filter { it.isDigit() }.trimStart('0')

/**
 * Mengetik tanggal menjadi otomatis berformat dd-MM-yyyy.
 * Contoh: "03122026" -> "03-12-2026". Hanya 8 digit pertama yang dipakai.
 */
fun formatDateDigits(raw: String): String {
    val digits = raw.filter { it.isDigit() }.take(8)
    val out = StringBuilder()
    digits.forEachIndexed { index, ch ->
        if (index == 2 || index == 4) out.append('-')
        out.append(ch)
    }
    return out.toString()
}
