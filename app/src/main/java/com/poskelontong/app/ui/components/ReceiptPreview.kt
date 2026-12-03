package com.poskelontong.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.local.entity.TransactionItem
import com.poskelontong.app.ui.util.formatDate
import com.poskelontong.app.ui.util.formatQty
import com.poskelontong.app.ui.util.formatRp

/**
 * Pratinjau nota bergaya kertas, bukan sekadar teks mentah.
 * Sengaja memakai warna kertas tetap agar terasa seperti struk thermal.
 */
@Composable
fun ReceiptPreview(
    store: Store?,
    tx: Transaction,
    items: List<TransactionItem>,
    modifier: Modifier = Modifier
) {
    val ink = Color(0xFF2E2620)
    val muted = Color(0xFF7A6A58)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFFFFDF8),
        contentColor = ink,
        shadowElevation = 2.dp,
        border = BorderStroke(1.dp, Color(0x1A2E2620))
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                "NOTA",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 4.sp,
                color = muted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Text(
                store?.name?.takeIf { it.isNotBlank() } ?: "Toko Saya",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            store?.address?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            store?.phone?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = muted,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }

            DashedRule(Modifier.padding(vertical = 10.dp), ink.copy(alpha = 0.28f))

            ReceiptMeta("No", tx.transactionNo)
            ReceiptMeta("Tanggal", formatDate(tx.createdAt))
            ReceiptMeta("Metode", tx.paymentMethod)
            ReceiptMeta("Kasir", tx.cashierName?.takeIf { it.isNotBlank() } ?: "-")
            tx.customerName?.takeIf { it.isNotBlank() }?.let { ReceiptMeta("Pelanggan", it) }

            DashedRule(Modifier.padding(vertical = 10.dp), ink.copy(alpha = 0.28f))

            items.forEach { item ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text(
                        item.productName,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.padding(horizontal = 4.dp))
                    Text(
                        formatRp(item.total),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Text(
                    "${formatQty(item.qty)} ${item.unit} x ${formatRp(item.price)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = muted
                )
            }

            DashedRule(Modifier.padding(vertical = 10.dp), ink.copy(alpha = 0.28f))

            ReceiptTotalRow("Subtotal", formatRp(tx.subtotal))
            if (tx.discount > 0) ReceiptTotalRow("Diskon", "-${formatRp(tx.discount)}")
            if (tx.tax > 0) ReceiptTotalRow("Pajak", formatRp(tx.tax))
            ReceiptTotalRow("TOTAL", formatRp(tx.total), bold = true)
            if (tx.paymentMethod == "CASH") {
                ReceiptTotalRow("Tunai", formatRp(tx.cashTendered))
                ReceiptTotalRow("Kembalian", formatRp(tx.change))
            }

            DashedRule(Modifier.padding(vertical = 10.dp), ink.copy(alpha = 0.28f))

            Text(
                store?.footer?.takeIf { it.isNotBlank() } ?: "Terima kasih telah berbelanja",
                style = MaterialTheme.typography.labelSmall,
                color = muted,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ReceiptMeta(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFF7A6A58))
        Text(
            value,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 12.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ReceiptTotalRow(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun DashedRule(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            color = color,
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
        )
    }
}
