package com.poskelontong.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val AppTypography = Typography(
    headlineLarge = Typography().headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = Typography().headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = Typography().headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = Typography().titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = Typography().titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = Typography().titleSmall.copy(fontWeight = FontWeight.SemiBold),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Tema utama aplikasi.
 * Default TERANG (gaya bakery). Bisa dipaksa gelap via parameter.
 * Semua warna berasal dari MaterialTheme.colorScheme sehingga teks & permukaan
 * selalu kontras — tidak lagi ada teks tumpang tindih saat mode device berbeda.
 */
@Composable
fun PosKelontongTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) bakeryDarkColorScheme() else bakeryLightColorScheme()

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}

/**
 * Kartu standar aplikasi. Warna mengikuti tema (surface/onSurface) sehingga
 * aman di terang maupun gelap. Border tipis hangat + sudut membulat.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val cardColors = CardDefaults.cardColors(
        containerColor = cs.surface,
        contentColor = cs.onSurface
    )
    val shape = RoundedCornerShape(16.dp)
    if (onClick != null) {
        Card(
            modifier = modifier,
            colors = cardColors,
            shape = shape,
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            border = BorderStroke(1.dp, cs.outlineVariant),
            onClick = onClick,
            content = content
        )
    } else {
        Card(
            modifier = modifier,
            colors = cardColors,
            shape = shape,
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            border = BorderStroke(1.dp, cs.outlineVariant),
            content = content
        )
    }
}

@Composable
fun GlassSurfaceContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(16.dp),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        content = content
    )
}

/** Tombol segmen sederhana (terisi saat aktif, outline saat tidak). */
@Composable
fun SimpleSegmentedButtons(
    options: List<Pair<String, String>>,
    selected: String,
    onSelectedChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Row(modifier = modifier) {
        options.forEach { (value, label) ->
            val isSelected = selected == value
            OutlinedButton(
                onClick = { onSelectedChange(value) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isSelected) cs.primary else Color.Transparent,
                    contentColor = if (isSelected) cs.onPrimary else cs.onSurface
                )
            ) { androidx.compose.material3.Text(label) }
        }
    }
}