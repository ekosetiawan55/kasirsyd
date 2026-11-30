package com.poskelontong.app.ui.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import com.poskelontong.app.data.local.entity.Expense
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Export laporan keuangan ke PDF dengan layout bersih & enak dibaca.
 * Memakai API PdfDocument bawaan Android (tanpa dependency tambahan).
 */
object PdfExporter {

    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40f
    private const val CONTENT_W = PAGE_W - MARGIN * 2

    private val Terracotta = Color.rgb(0xE0, 0x7A, 0x3F)
    private val Espresso = Color.rgb(0x2E, 0x26, 0x20)
    private val Mocha = Color.rgb(0x7A, 0x6A, 0x58)
    private val Soft = Color.rgb(0xFA, 0xF6, 0xEE)
    private val Line = Color.rgb(0xE7, 0xDB, 0xC8)
    private val Green = Color.rgb(0x4C, 0x8C, 0x4A)
    private val Red = Color.rgb(0xC0, 0x39, 0x2B)

    fun exportReport(
        context: Context,
        store: Store,
        transactions: List<Transaction>,
        expenses: List<Expense>,
        periodLabel: String
    ): File {
        val doc = PdfDocument()
        val painter = Painter()
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, 1).create())
        var canvas = page.canvas
        var y = 0f
        var pageNo = 1

        fun newPage() {
            doc.finishPage(page)
            pageNo++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNo).create())
            canvas = page.canvas
            y = MARGIN + 8f
        }
        fun ensure(space: Float) { if (y + space > PAGE_H - 56f) newPage() }

        // Header band
        val headerH = 96f
        canvas.drawRect(0f, 0f, PAGE_W.toFloat(), headerH, painter.fill(Terracotta))
        canvas.drawText(
            ellipsize(store.name.ifBlank { "Toko Saya" }, painter.bold(20f), CONTENT_W),
            MARGIN, 42f, painter.bold(20f, Color.WHITE)
        )
        canvas.drawText("LAPORAN KEUANGAN", MARGIN, 66f, painter.bold(12f, Color.WHITE))
        canvas.drawText(periodLabel, MARGIN, 84f, painter.normal(9f, Color.WHITE))
        y = headerH + 28f

        // Ringkasan
        val omzet = transactions.sumOf { it.total }
        val keluar = expenses.sumOf { it.amount }
        val bersih = omzet - keluar
        canvas.drawText("RINGKASAN", MARGIN, y, painter.bold(11f, Mocha))
        y += 14f

        val boxW = (CONTENT_W - 16f) / 3
        val boxH = 62f
        drawBox(canvas, painter, MARGIN, y, boxW, boxH, "Uang Masuk", rp(omzet), Green)
        drawBox(canvas, painter, MARGIN + boxW + 8f, y, boxW, boxH, "Uang Keluar", rp(keluar), Red)
        drawBox(canvas, painter, MARGIN + (boxW + 8f) * 2, y, boxW, boxH, "Laba Bersih", rp(bersih), Terracotta)
        y += boxH + 22f

        // Tabel transaksi
        canvas.drawText("TRANSAKSI (UANG MASUK)", MARGIN, y, painter.bold(11f, Mocha))
        y += 12f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, painter.line())
        y += 14f
        if (transactions.isEmpty()) {
            canvas.drawText("Tidak ada transaksi pada periode ini.", MARGIN, y, painter.normal(10f, Mocha))
            y += 18f
        } else {
            transactions.forEach { tx ->
                ensure(20f)
                val date = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(tx.createdAt))
                canvas.drawText(
                    ellipsize("${tx.transactionNo}  •  ${tx.paymentMethod}", painter.normal(9.5f), CONTENT_W - 110f),
                    MARGIN, y, painter.normal(9.5f, Espresso)
                )
                canvas.drawText(date, PAGE_W - MARGIN - 100f - painter.normal(8.5f, Mocha).measureText(date), y, painter.normal(8.5f, Mocha))
                val totalText = rp(tx.total)
                canvas.drawText(totalText, PAGE_W - MARGIN - painter.bold(9.5f, Green).measureText(totalText), y, painter.bold(9.5f, Green))
                y += 18f
            }
        }
        y += 12f

        // Tabel pengeluaran
        ensure(60f)
        canvas.drawText("PENGELUARAN (UANG KELUAR)", MARGIN, y, painter.bold(11f, Mocha))
        y += 12f
        canvas.drawLine(MARGIN, y, PAGE_W - MARGIN, y, painter.line())
        y += 14f
        if (expenses.isEmpty()) {
            canvas.drawText("Tidak ada pengeluaran pada periode ini.", MARGIN, y, painter.normal(10f, Mocha))
            y += 18f
        } else {
            expenses.forEach { e ->
                ensure(20f)
                val date = SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(e.createdAt))
                val label = e.note?.takeIf { it.isNotBlank() }?.let { "${e.category} - $it" } ?: e.category
                canvas.drawText(
                    ellipsize(label, painter.normal(9.5f), CONTENT_W - 110f),
                    MARGIN, y, painter.normal(9.5f, Espresso)
                )
                canvas.drawText(date, PAGE_W - MARGIN - 100f - painter.normal(8.5f, Mocha).measureText(date), y, painter.normal(8.5f, Mocha))
                val amountText = rp(e.amount)
                canvas.drawText(amountText, PAGE_W - MARGIN - painter.bold(9.5f, Red).measureText(amountText), y, painter.bold(9.5f, Red))
                y += 18f
            }
        }

        // Footer di halaman terakhir
        ensure(40f)
        canvas.drawLine(MARGIN, PAGE_H - 54f, PAGE_W - MARGIN, PAGE_H - 54f, painter.line())
        val stamp = "Dicetak " + SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        canvas.drawText(stamp, MARGIN, PAGE_H - 36f, painter.normal(8f, Mocha))
        val pageText = "Halaman $pageNo"
        canvas.drawText(pageText, PAGE_W - MARGIN - painter.normal(8f, Mocha).measureText(pageText), PAGE_H - 36f, painter.normal(8f, Mocha))
        canvas.drawText("POS Kelontong • Laporan Keuangan", MARGIN, PAGE_H - 22f, painter.normal(7.5f, Mocha))

        doc.finishPage(page)

        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val file = File(dir, "laporan_${System.currentTimeMillis()}.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()
        return file
    }

    private fun drawBox(
        canvas: Canvas, painter: Painter, x: Float, y: Float, w: Float, h: Float,
        label: String, value: String, accent: Int
    ) {
        canvas.drawRoundRect(RectF(x, y, x + w, y + h), 10f, 10f, painter.fill(Soft))
        canvas.drawRoundRect(RectF(x, y, x + 4f, y + h), 2f, 2f, painter.fill(accent))
        canvas.drawText(label, x + 12f, y + 20f, painter.normal(9f, Mocha))
        canvas.drawText(
            ellipsize(value, painter.bold(13f), w - 20f),
            x + 12f, y + 42f, painter.bold(13f, accent)
        )
    }

    private fun rp(v: Long): String = "Rp " + NumberFormat.getNumberInstance(Locale("in", "ID")).format(v)

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String =
        TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()

    private class Painter {
        private fun base(size: Float, color: Int, bold: Boolean): TextPaint =
            TextPaint().apply {
                isAntiAlias = true
                textSize = size
                this.color = color
                typeface = if (bold) Typeface.create(Typeface.DEFAULT, Typeface.BOLD) else Typeface.DEFAULT
            }
        fun normal(size: Float, color: Int = Espresso) = base(size, color, false)
        fun bold(size: Float, color: Int = Espresso) = base(size, color, true)
        fun fill(color: Int) = Paint().apply { isAntiAlias = true; style = Paint.Style.FILL; this.color = color }
        fun line() = Paint().apply { isAntiAlias = true; color = Line; strokeWidth = 1f }
    }
}