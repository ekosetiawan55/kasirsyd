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
        val formatted = if (digits.isEmpty()) "" else ID_FORMAT.format(digits.toLongOrNull() ?: 0L)

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0 || digits.isEmpty()) return 0
                val before = digits.take(offset)
                return ID_FORMAT.format(before.toLongOrNull() ?: 0L).length
            }

            override fun transformedToOriginal(offset: Int): Int {
                if (digits.isEmpty()) return 0
                return formatted.take(offset.coerceAtMost(formatted.length)).count { it.isDigit() }
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}