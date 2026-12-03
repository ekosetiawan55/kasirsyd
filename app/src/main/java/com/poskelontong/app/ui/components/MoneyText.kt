package com.poskelontong.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import com.poskelontong.app.ui.util.formatRp

/**
 * Nominal uang dengan angka monospace opsional agar total tidak "bergetar"
 * saat nilai berubah. Dipakai untuk angka utama, bukan semua teks.
 */
@Composable
fun MoneyText(
    amount: Long,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.titleLarge,
    color: Color = Color.Unspecified,
    weight: FontWeight? = null,
    mono: Boolean = false,
    maxLines: Int = 1
) {
    Text(
        text = formatRp(amount),
        modifier = modifier,
        style = style.copy(
            fontWeight = weight ?: style.fontWeight,
            fontFamily = if (mono) FontFamily.Monospace else style.fontFamily
        ),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}
