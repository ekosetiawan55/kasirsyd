package com.poskelontong.app.ui.screen.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun ReportsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { PosRepository(context) }
    val transactions by repo.getTransactions().collectAsState(initial = emptyList())
    val expenses by repo.getExpenses().collectAsState(initial = emptyList())

    var period by remember { mutableStateOf("daily") } // daily | weekly | monthly | all

    // Hitung batasan waktu awal berdasarkan periode
    val startTime = remember(period) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        when (period) {
            "daily" -> cal.timeInMillis
            "weekly" -> {
                cal.add(Calendar.DAY_OF_YEAR, -7)
                cal.timeInMillis
            }
            "monthly" -> {
                cal.add(Calendar.DAY_OF_YEAR, -30)
                cal.timeInMillis
            }
            else -> 0L
        }
    }

    val filteredTransactions = transactions.filter {
        it.status == "COMPLETED" && (startTime == 0L || it.createdAt >= startTime)
    }
    val filteredExpenses = expenses.filter {
        startTime == 0L || it.createdAt >= startTime
    }

    val totalOmzet = filteredTransactions.sumOf { it.total }
    val totalExpense = filteredExpenses.sumOf { it.amount }
    val net = totalOmzet - totalExpense
    val cashSales = filteredTransactions.filter { it.paymentMethod == "CASH" }.sumOf { it.total }
    val qrisSales = filteredTransactions.filter { it.paymentMethod == "QRIS" }.sumOf { it.total }
    val transferSales = filteredTransactions.filter { it.paymentMethod == "TRANSFER" }.sumOf { it.total }
    val debtSales = filteredTransactions.filter { it.paymentMethod == "BON" }.sumOf { it.total }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(text = "Laporan Keuangan", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(modifier = Modifier.height(8.dp))

        SimpleSegmentedButtons(
            options = listOf(
                "daily" to "Hari Ini",
                "weekly" to "7 Hari",
                "monthly" to "30 Hari",
                "all" to "Semua"
            ),
            selected = period,
            onSelectedChange = { period = it },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Total Omzet", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                            Text(formatRp(totalOmzet), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                            Text("${filteredTransactions.size} Transaksi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Column(Modifier.padding(14.dp)) {
                            Text("Total Pengeluaran", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                            Text(formatRp(totalExpense), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.error)
                            Text("${filteredExpenses.size} Catatan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Keuntungan Bersih (Net)", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
                        Text(formatRp(net), style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Rincian Berdasarkan Metode Bayar", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        PaymentRow("Tunai (Cash)", cashSales)
                        PaymentRow("QRIS", qrisSales)
                        PaymentRow("Transfer Bank", transferSales)
                        PaymentRow("Bon / Hutang", debtSales)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentRow(method: String, amount: Long) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(method, style = MaterialTheme.typography.bodyMedium)
        Text(formatRp(amount), style = MaterialTheme.typography.bodyMedium)
    }
}

fun formatRp(value: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("in", "ID"))
    return "Rp " + formatter.format(value)
}
