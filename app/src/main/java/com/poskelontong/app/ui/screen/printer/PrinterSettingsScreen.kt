package com.poskelontong.app.ui.screen.printer

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import com.poskelontong.app.ui.util.EscPosPrinter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun PrinterSettingsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var paperSize by remember { mutableStateOf("58mm") }
    var statusMessage by remember { mutableStateOf("") }
    var isPrinting by remember { mutableStateOf(false) }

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
                    onSelectedChange = { paperSize = it },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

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
                                for (device in pairedDevices) {
                                    val socket = printer.connect(device)
                                    if (socket != null) {
                                        printer.testPrint(socket, "POS KELONTONG")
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
}
