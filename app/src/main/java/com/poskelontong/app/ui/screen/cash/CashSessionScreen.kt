package com.poskelontong.app.ui.screen.cash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import com.poskelontong.app.data.local.entity.CashSession
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.formatRupiahInput
import com.poskelontong.app.ui.util.parseRupiah
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CashSessionScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { PosRepository(context) }
    val scope = rememberCoroutineScope()
    val sessions by repo.getCashSessions().collectAsState(initial = emptyList())
    val transactions by repo.getTransactions().collectAsState(initial = emptyList())

    var openingAmount by remember { mutableStateOf("") }
    var closingAmount by remember { mutableStateOf("") }

    val openSession = sessions.firstOrNull { it.status == "OPEN" }

    // Hitung total penjualan tunai selama sesi aktif
    val cashSalesDuringSession = remember(openSession, transactions) {
        if (openSession != null) {
            transactions.filter {
                it.createdAt >= openSession.openedAt &&
                    it.paymentMethod == "CASH" &&
                    it.status == "COMPLETED"
            }.sumOf { it.total }
        } else 0L
    }

    val expectedCash = (openSession?.openingAmount ?: 0L) + cashSalesDuringSession

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(text = "Sesi Kas Kasir", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (openSession == null) {
            // Buka kasir
            GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Buka Kasir", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = openingAmount,
                        onValueChange = { openingAmount = if (it.isEmpty()) "" else formatRupiahInput(it) },
                        label = { Text("Modal Awal Laci Kasir (Rp)") },
                        singleLine = true,
                        keyboardOptions = NumericKeyboard,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                repo.saveSession(
                                    CashSession(
                                        id = 0,
                                        openingAmount = parseRupiah(openingAmount),
                                        status = "OPEN",
                                        openedAt = System.currentTimeMillis(),
                                        storeId = 1
                                    )
                                )
                                openingAmount = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Buka Kasir Sekarang")
                    }
                }
            }
        } else {
            // Rekap & tutup
            GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Sesi Kasir Aktif", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Dibuka pada: ${formatDateTime(openSession.openedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Modal Awal: ${formatRp(openSession.openingAmount)}", style = MaterialTheme.typography.bodyMedium)
                    Text("Penjualan Tunai Sesi Ini: ${formatRp(cashSalesDuringSession)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    Text("Ekspektasi Kas Fisik: ${formatRp(expectedCash)}", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = closingAmount,
                        onValueChange = { closingAmount = if (it.isEmpty()) "" else formatRupiahInput(it) },
                        label = { Text("Hitungan Fisik Uang Kasir (Rp)") },
                        singleLine = true,
                        keyboardOptions = NumericKeyboard,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            scope.launch {
                                val closing = parseRupiah(closingAmount).takeIf { it > 0 } ?: expectedCash
                                val diff = closing - expectedCash
                                repo.updateSession(
                                    openSession.copy(
                                        closingAmount = closing,
                                        expectedAmount = expectedCash,
                                        difference = diff,
                                        status = "CLOSED",
                                        closedAt = System.currentTimeMillis()
                                    )
                                )
                                closingAmount = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tutup Kasir & Simpan Rekap")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Riwayat Sesi Kasir", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))

        // Riwayat
        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            items(sessions, key = { it.id }) { s ->
                GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                if (s.status == "OPEN") "Status: Aktif (Buka)" else "Status: Ditutup",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (s.status == "OPEN") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text("Buka: ${formatDateTime(s.openedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (s.closedAt != null) {
                                Text("Tutup: ${formatDateTime(s.closedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Modal: ${formatRp(s.openingAmount)}", style = MaterialTheme.typography.bodySmall)
                            if (s.status == "CLOSED") {
                                Text("Fisik: ${formatRp(s.closingAmount)}", style = MaterialTheme.typography.bodySmall)
                                Text(
                                    "Selisih: ${formatRp(s.difference)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (s.difference < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDateTime(millis: Long): String {
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
}

fun formatRp(value: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("in", "ID"))
    return "Rp " + formatter.format(value)
}
