package com.poskelontong.app.ui.screen.printer

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.local.entity.TransactionItem
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import com.poskelontong.app.ui.util.EscPosPrinter
import com.poskelontong.app.ui.util.ReceiptUtil
import com.poskelontong.app.ui.util.formatRp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PrinterSettingsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val posRepo = remember { AppModule.pos(context) }
    val storeRepo = remember { AppModule.store(context) }
    val settings = remember { AppModule.settings(context) }
    val transactions by remember(posRepo) { posRepo.getTransactions() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val paperSize by settings.paperSize.collectAsStateWithLifecycle()

    val requestedTxId = navController.currentBackStackEntry?.savedStateHandle?.get<Int>("print_tx_id")
    var selectedTxId by remember { mutableStateOf(requestedTxId) }
    LaunchedEffect(requestedTxId) {
        if (requestedTxId != null) {
            selectedTxId = requestedTxId
            navController.currentBackStackEntry?.savedStateHandle?.remove<Int>("print_tx_id")
        }
    }
    var statusMessage by remember { mutableStateOf("") }
    var isPrinting by remember { mutableStateOf(false) }
    var store by remember { mutableStateOf<Store?>(null) }
    var showPreview by remember { mutableStateOf(false) }
    var previewItems by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }
    var pairedPrinters by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    fun loadPairedPrinters() {
        pairedPrinters = runCatching {
            val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
            val adapter = manager?.adapter ?: @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter()
            adapter?.bondedDevices?.map { it.address to (it.name ?: it.address) } ?: emptyList()
        }.getOrDefault(emptyList())
    }

    val bluetoothPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            loadPairedPrinters()
        } else {
            statusMessage = "Izin Bluetooth diperlukan untuk memilih printer."
        }
    }

    LaunchedEffect(Unit) {
        store = storeRepo.getStore()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            bluetoothPermission.launch(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            loadPairedPrinters()
        }
    }

    val cols = if (paperSize == "80mm") 48 else 32
    val selectedTx: Transaction = transactions.firstOrNull { it.id == selectedTxId }
        ?: transactions.firstOrNull() ?: Transaction()
    val hasTransaction = selectedTx.id != 0

    // Ambil item transaksi yang dipilih (atau terakhir) supaya nama barang muncul di nota
    LaunchedEffect(selectedTx.id) {
        previewItems = if (hasTransaction) posRepo.getItemsByTransaction(selectedTx.id) else emptyList()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(text = "Pengaturan Printer", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(modifier = Modifier.height(12.dp))

        GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Lebar Kertas ESC/POS", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                SimpleSegmentedButtons(
                    options = listOf("58mm" to "58mm (Thermal Standar)", "80mm" to "80mm (Lebar)"),
                    selected = paperSize,
                    onSelectedChange = { settings.setPaperSize(it) },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    if (selectedTx.id != 0) "Struk dipilih: ${selectedTx.transactionNo} (${formatRp(selectedTx.total)})"
                    else "Belum ada transaksi — cetak ulang tersedia dari Riwayat Transaksi.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Printer Terpilih",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { loadPairedPrinters() }) { Text("Muat ulang") }
                }
                Text(
                    settings.printerName ?: "Belum dipilih — cetak akan mencoba printer yang tersedia.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (pairedPrinters.isEmpty()) {
                    Text(
                        "Belum ada perangkat Bluetooth yang dipairing. Gunakan tombol di bawah untuk pairing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    pairedPrinters.forEach { (address, name) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    settings.printerAddress = address
                                    settings.printerName = name
                                    statusMessage = "Printer dipilih: $name"
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = settings.printerAddress == address,
                                onClick = {
                                    settings.printerAddress = address
                                    settings.printerName = name
                                    statusMessage = "Printer dipilih: $name"
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.bodyMedium)
                                Text(address, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = { showPreview = true },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text("Lihat Preview Nota")
        }

        Button(
            onClick = {
                try {
                    val intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
                    context.startActivity(intent)
                } catch (e: Exception) {
                    statusMessage = "Gagal membuka pengaturan Bluetooth: ${e.message}"
                }
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text("Buka Pengaturan Bluetooth (Pairing)")
        }

        Button(
            onClick = {
                scope.launch {
                    if (!hasTransaction || previewItems.isEmpty()) {
                        statusMessage = "Belum ada transaksi/struk untuk dicetak."
                        return@launch
                    }
                    isPrinting = true
                    statusMessage = "Mencari printer Bluetooth untuk cetak struk..."
                    withContext(Dispatchers.IO) {
                        try {
                            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
                            val adapter = bluetoothManager?.adapter ?: @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter()
                            if (adapter == null || !adapter.isEnabled) {
                                statusMessage = "Bluetooth tidak aktif atau perangkat tidak didukung"
                                return@withContext
                            }
                            val pairedDevices: Set<BluetoothDevice>? = try { adapter.bondedDevices } catch (_: SecurityException) { statusMessage = "Izin Bluetooth belum diberikan"; null }
                            if (pairedDevices.isNullOrEmpty()) {
                                statusMessage = "Tidak ditemukan printer Bluetooth yang sudah dipairing. Silakan pair terlebih dahulu."
                            } else {
                                val printer = EscPosPrinter(context)
                                printer.paperWidth = if (paperSize == "80mm") EscPosPrinter.PaperWidth.MM80 else EscPosPrinter.PaperWidth.MM58
                                var printed = false
                                val currentStore = store ?: Store()
                                val data = printer.buildReceipt(currentStore, selectedTx, previewItems)
                                for (device in pairedDevices.sortedByDescending { it.address == settings.printerAddress }) {
                                    val socket = printer.connect(device)
                                    if (socket != null) {
                                        printer.printRaw(socket, data)
                                        try { socket.close() } catch (_: Exception) {}
                                        printed = true
                                        statusMessage = "Struk berhasil dicetak ke ${device.name ?: "Printer"}"
                                        break
                                    }
                                }
                                if (!printed) statusMessage = "Gagal terhubung ke printer. Pastikan printer menyala."
                            }
                        } catch (e: Exception) {
                            statusMessage = "Error cetak struk: ${e.message}"
                        }
                    }
                    isPrinting = false
                }
            },
            enabled = !isPrinting,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text(if (isPrinting) "Sedang Mencetak..." else "Cetak Struk Terakhir")
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    isPrinting = true
                    statusMessage = "Mencari printer Bluetooth yang terpasang..."
                    withContext(Dispatchers.IO) {
                        try {
                            val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
                            val adapter = bluetoothManager?.adapter ?: @Suppress("DEPRECATION") BluetoothAdapter.getDefaultAdapter()
                            if (adapter == null || !adapter.isEnabled) {
                                statusMessage = "Bluetooth tidak aktif atau perangkat tidak didukung"
                                return@withContext
                            }

                            val pairedDevices: Set<BluetoothDevice>? = try {
                                adapter.bondedDevices
                            } catch (_: SecurityException) {
                                statusMessage = "Izin Bluetooth belum diberikan di sistem"
                                null
                            }

                            if (pairedDevices.isNullOrEmpty()) {
                                statusMessage = "Tidak ditemukan printer Bluetooth yang sudah dipairing. Silakan pair terlebih dahulu."
                            } else {
                                val printer = EscPosPrinter(context)
                                printer.paperWidth = if (paperSize == "80mm") EscPosPrinter.PaperWidth.MM80 else EscPosPrinter.PaperWidth.MM58
                                var printed = false
                                for (device in pairedDevices.sortedByDescending { it.address == settings.printerAddress }) {
                                    val socket = printer.connect(device)
                                    if (socket != null) {
                                        printer.testPrint(socket, store?.name ?: "POS KELONTONG")
                                        try { socket.close() } catch (_: Exception) {}
                                        printed = true
                                        statusMessage = "Test print berhasil dikirim ke ${device.name ?: "Printer"}"
                                        break
                                    }
                                }
                                if (!printed) {
                                    statusMessage = "Gagal terhubung ke printer. Pastikan printer menyala."
                                }
                            }
                        } catch (e: Exception) {
                            statusMessage = "Error test print: ${e.message}"
                        }
                    }
                    isPrinting = false
                }
            },
            enabled = !isPrinting,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text(if (isPrinting) "Sedang Mencoba Cetak..." else "Test Print ke Printer Terdekat")
        }

        if (statusMessage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(statusMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
    }

    // Preview nota sesuai format ESC/POS yang sebenarnya
    if (showPreview) {
        val currentStore = store ?: Store()
        val receiptText = ReceiptUtil.buildReceiptText(currentStore, selectedTx, previewItems, cols)
        AlertDialog(
            onDismissRequest = { showPreview = false },
            title = { Text("Preview Nota (${paperSize})") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = receiptText,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val file = ReceiptUtil.renderPng(context, receiptText, cols, currentStore.logoPath)
                            val uri = FileProvider.getUriForFile(
                                context,
                                "${BuildConfig.APPLICATION_ID}.fileprovider",
                                file
                            )
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_TEXT, "Nota transaksi ${selectedTx.transactionNo}")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(intent, "Bagikan nota ke WhatsApp"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bagikan Nota (PNG) ke WhatsApp")
                    }
                }
            },
            confirmButton = { Button(onClick = { showPreview = false }) { Text("Tutup") } }
        )
    }
}