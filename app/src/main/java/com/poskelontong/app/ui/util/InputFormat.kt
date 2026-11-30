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

/**
 * VisualTransformation untuk field uang: teks asli tetap digit polos,
 * tapi tampilannya jadi "Rp 1.234.567". Cursor tidak lompat saat diketik.
 */
object RupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text.filter { it.isDigit() }
        val formatted = if (digits.isEmpty()) "" else
            "Rp " + NumberFormat.getNumberInstance(Locale("in", "ID")).format(digits.toLongOrNull() ?: 0L)

        // Mapping offset: setiap digit asli -> posisi digit tersebut di teks tampilan
        val prefixLen = if (digits.isEmpty()) 0 else 3 // "Rp "
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (digits.isEmpty()) return 0
                val before = digits.take(offset)
                val grouped = NumberFormat.getNumberInstance(Locale("in", "ID")).format(before.toLongOrNull() ?: 0L)
                return prefixLen + grouped.length
            }
            override fun transformedToOriginal(offset: Int): Int {
                if (digits.isEmpty()) return 0
                val raw = (offset - prefixLen).coerceAtLeast(0)
                val visible = formatted.drop(prefixLen)
                return visible.take(raw).count { it.isDigit() }.coerceAtMost(digits.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}
