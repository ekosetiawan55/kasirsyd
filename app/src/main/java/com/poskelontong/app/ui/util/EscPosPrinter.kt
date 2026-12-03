package com.poskelontong.app.ui.util

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.local.entity.TransactionItem
import java.io.OutputStream
import java.util.UUID

/**
 * ESC/POS printer via Bluetooth SPP.
 * Format kertas 58mm / 80mm. Header struk memakai data Store.
 */
class EscPosPrinter(private val context: Context) {

    private val sppUuid = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    // ESC/POS commands
    companion object {
        val ESC = byteArrayOf(0x1B)
        val GS = byteArrayOf(0x1D)
        val CMD_INIT = byteArrayOf(0x1B, 0x40)
        val CMD_ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
        val CMD_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
        val CMD_ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 0x02)
        val CMD_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
        val CMD_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
        val CMD_DOUBLE_HEIGHT = byteArrayOf(0x1B, 0x21, 0x10)
        val CMD_NORMAL_SIZE = byteArrayOf(0x1B, 0x21, 0x00)
        val CMD_CUT = byteArrayOf(0x1D, 0x56, 0x42, 0x00)
        val CMD_NEWLINE = byteArrayOf(0x0A)
    }

    enum class PaperWidth(val columns: Int) { MM58(32), MM80(48) }

    var paperWidth: PaperWidth = PaperWidth.MM58

    // Pair & connect to Bluetooth printer
    fun connect(device: BluetoothDevice): BluetoothSocket? {
        return try {
            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
            val adapter = bluetoothManager?.adapter ?: @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter() ?: return null
            try { adapter.cancelDiscovery() } catch (_: SecurityException) {}
            val socket = device.createRfcommSocketToServiceRecord(sppUuid)
            socket.connect()
            socket
        } catch (e: Exception) {
            null
        }
    }

    fun printRaw(socket: BluetoothSocket, data: ByteArray): Boolean {
        return try {
            val out: OutputStream = socket.outputStream
            out.write(data)
            out.flush()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun buildReceipt(
        store: Store,
        tx: Transaction,
        items: List<TransactionItem>,
        width: PaperWidth = paperWidth
    ): ByteArray {
        val cols = width.columns
        val sb = ByteArrayBuilder()

        sb.write(CMD_INIT)
        // Header toko (nama/alamat/no HP/footer dari Store)
        sb.write(CMD_ALIGN_CENTER)
        sb.write(CMD_BOLD_ON)
        sb.write(CMD_DOUBLE_HEIGHT)
        // Tinggi ganda tetap selebar 1 karakter normal, jadi bungkus per `cols` penuh.
        wrapLines(store.name, cols).forEach { sb.write(it + "\n") }
        sb.write(CMD_NORMAL_SIZE)
        sb.write(CMD_BOLD_OFF)
        store.address?.let { a -> wrapLines(a, cols).forEach { sb.write(it + "\n") } }
        store.phone?.let { p -> wrapLines(p, cols).forEach { sb.write(it + "\n") } }
        sb.write(line('=', cols))
        sb.write("No: ${tx.transactionNo}\n")
        sb.write("${formatTime(tx.createdAt)}\n")
        sb.write("Metode: ${tx.paymentMethod}\n")
        sb.write(line('-', cols))

        // Items — nama barang tidak dipotong, dibungkus ke baris berikutnya
        sb.write(CMD_ALIGN_LEFT)
        items.forEach { item ->
            wrapText(item.productName, cols).forEach { line -> sb.write(line + "\n") }
            val qtyText = if (item.qty % 1.0 == 0.0) item.qty.toInt().toString()
                          else String.format(java.util.Locale.US, "%.1f", item.qty)
            val label = "  $qtyText x ${formatReceiptRp(item.price)}"
            val value = formatReceiptRp((item.price * item.qty).toLong())
            sb.write(padRight(label, cols - value.length) + value + "\n")
        }
        sb.write(line('-', cols))

        sb.write(padRight("Subtotal", cols - formatReceiptRp(tx.subtotal).length) + formatReceiptRp(tx.subtotal) + "\n")
        if (tx.discount > 0) sb.write(padRight("Diskon", cols - formatReceiptRp(tx.discount).length) + "-" + formatReceiptRp(tx.discount) + "\n")
        sb.write(line('=', cols))
        sb.write(CMD_BOLD_ON)
        sb.write(padRight("TOTAL", cols - formatReceiptRp(tx.total).length) + formatReceiptRp(tx.total) + "\n")
        sb.write(CMD_BOLD_OFF)
        if (tx.paymentMethod == "CASH") {
            sb.write(padRight("Tunai", cols - formatReceiptRp(tx.cashTendered).length) + formatReceiptRp(tx.cashTendered) + "\n")
            sb.write(padRight("Kembalian", cols - formatReceiptRp(tx.change).length) + formatReceiptRp(tx.change) + "\n")
        }

        // Footer
        sb.write(line('-', cols))
        sb.write(CMD_ALIGN_CENTER)
        // Footer multi-baris: tiap baris dibungkus sesuai lebar kertas, rata tengah.
        store.footer?.let { f -> wrapLines(f, cols).forEach { sb.write(it + "\n") } }
        sb.write("\n")
        sb.write(CMD_CUT)

        return sb.toByteArray()
    }

    fun testPrint(socket: BluetoothSocket, storeName: String = "POS Kelontong") {
        val sb = ByteArrayBuilder()
        sb.write(CMD_INIT)
        sb.write(CMD_ALIGN_CENTER)
        sb.write(CMD_BOLD_ON)
        sb.write(storeName + "\n")
        sb.write(CMD_BOLD_OFF)
        sb.write("Test Print ESC/POS\n")
        sb.write("Printer Bluetooth OK\n\n\n")
        sb.write(CMD_CUT)
        printRaw(socket, sb.toByteArray())
    }

    private class ByteArrayBuilder {
        val out = java.io.ByteArrayOutputStream()
        fun write(s: String) { out.write(s.toByteArray(Charsets.UTF_8)) }
        fun write(b: ByteArray) { out.write(b) }
        fun toByteArray(): ByteArray = out.toByteArray()
    }
}

private fun line(c: Char, count: Int): String = (1..count.coerceAtLeast(1)).joinToString("") { c.toString() } + "\n"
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
private fun padRight(s: String, len: Int): String {
    val safeLen = len.coerceAtLeast(0)
    return s.take(safeLen).padEnd(safeLen)
}
/** Format ringkas untuk kertas thermal (tanpa spasi agar hemat kolom). */
private fun formatReceiptRp(v: Long): String = formatRpCompact(v)
private fun wrapLines(text: String, cols: Int): List<String> =
    text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }.flatMap { wrapText(it, cols) }
private fun formatTime(ts: Long): String {
    val d = java.text.SimpleDateFormat("dd-MM-yyyy HH:mm", java.util.Locale.getDefault())
    return d.format(java.util.Date(ts))
}