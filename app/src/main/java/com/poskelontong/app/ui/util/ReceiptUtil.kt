package com.poskelontong.app.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.local.entity.TransactionItem
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Menyusun teks nota yang sama persis dengan format ESC/POS (EscPosPrinter),
 * dipakai untuk preview di layar dan untuk gambar PNG share ke WhatsApp.
 */
object ReceiptUtil {

    fun buildReceiptText(
        store: Store,
        tx: Transaction,
        items: List<TransactionItem>,
        cols: Int = 32
    ): String {
        val sb = StringBuilder()
        val separator = { c: Char -> c.toString().repeat(cols) }

        sb.appendLine(center(store.name, cols))
        store.address?.let { if (it.isNotBlank()) sb.appendLine(center(it, cols)) }
        store.phone?.let { if (it.isNotBlank()) sb.appendLine(center(it, cols)) }
        sb.appendLine(separator('='))
        sb.appendLine("No: ${tx.transactionNo}")
        sb.appendLine(SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(tx.createdAt)))
        sb.appendLine("Metode: ${tx.paymentMethod}")
        sb.appendLine(separator('-'))

        items.forEach { item ->
            // Nama barang tidak dipotong — dibungkus ke beberapa baris bila panjang
            wrapText(item.productName, cols).forEach { line -> sb.appendLine(line) }
            val qtyText = if (item.qty % 1.0 == 0.0) item.qty.toInt().toString()
                          else String.format(Locale.US, "%.1f", item.qty)
            val label = "  $qtyText x ${rp(item.price)}"
            appendRow(sb, label, rp((item.price * item.qty).toLong()), cols)
        }
        sb.appendLine(separator('-'))

        appendRow(sb, "Subtotal", rp(tx.subtotal), cols)
        if (tx.discount > 0) appendRow(sb, "Diskon", "-" + rp(tx.discount), cols)
        sb.appendLine(separator('='))
        appendRow(sb, "TOTAL", rp(tx.total), cols)
        if (tx.paymentMethod == "CASH") {
            appendRow(sb, "Tunai", rp(tx.cashTendered), cols)
            appendRow(sb, "Kembalian", rp(tx.change), cols)
        }
        sb.appendLine(separator('-'))
        store.footer?.let { if (it.isNotBlank()) sb.appendLine(center(it, cols)) }
        return sb.toString()
    }

    /** Render teks nota ke file PNG (hitam di atas putih, font monospace). */
    fun renderPng(context: Context, text: String, cols: Int = 32): File {
        val fontSize = 22f
        val lineHeight = 30f
        val pad = 28f
        val lines = text.lineSequence().toList()
        val width = (cols * 14f + pad * 2).toInt().coerceAtLeast(340)
        val height = (lines.size * lineHeight + pad * 2).toInt().coerceAtLeast(220)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint().apply {
            color = Color.rgb(46, 38, 32)
            textSize = fontSize
            typeface = Typeface.MONOSPACE
            isAntiAlias = true
        }
        var y = pad + fontSize
        for (line in lines) {
            canvas.drawText(line, pad, y, paint)
            y += lineHeight
        }

        val dir = File(context.cacheDir, "nota").apply { mkdirs() }
        val file = File(dir, "nota_${System.currentTimeMillis()}.png")
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return file
    }

    private fun appendRow(sb: StringBuilder, label: String, value: String, cols: Int) {
        val room = (cols - value.length).coerceAtLeast(1)
        sb.appendLine(label.take(room).padEnd(room) + value)
    }

    /** Bungkus teks panjang menjadi beberapa baris maksimal `cols` karakter (putus di spasi). */
    private fun wrapText(text: String, cols: Int): List<String> {
        if (text.length <= cols) return listOf(text)
        val result = mutableListOf<String>()
        var current = ""
        text.split(Regex("\\s+")).filter { it.isNotBlank() }.forEach { word ->
            when {
                word.length > cols -> {
                    if (current.isNotBlank()) { result.add(current); current = "" }
                    word.chunked(cols).forEach { result.add(it) }
                }
                current.isEmpty() -> current = word
                current.length + 1 + word.length <= cols -> current += " $word"
                else -> { result.add(current); current = word }
            }
        }
        if (current.isNotBlank()) result.add(current)
        return result.ifEmpty { listOf(text.take(cols)) }
    }

    private fun center(s: String, cols: Int): String {
        if (s.length >= cols) return s.take(cols)
        val left = (cols - s.length) / 2
        return " ".repeat(left) + s
    }

    private fun rp(v: Long): String = "Rp$v"
}