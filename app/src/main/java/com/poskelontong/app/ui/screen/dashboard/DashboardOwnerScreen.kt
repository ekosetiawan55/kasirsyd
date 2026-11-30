package com.poskelontong.app.ui.screen.dashboard

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.data.repository.StoreRepository
import com.poskelontong.app.ui.nav.NavRoute
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.util.PdfExporter
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class NavItem(val title: String, val icon: ImageVector, val route: String)
private data class CashFlow(
    val id: Long,
    val title: String,
    val subtitle: String,
    val amount: Long,
    val isIncome: Boolean
)

@Composable
fun DashboardOwnerScreen(navController: NavHostController) {
    val context = LocalContext.current
    val posRepo = remember { PosRepository(context) }
    val storeRepo = remember { StoreRepository(context) }
    val scope = rememberCoroutineScope()

    var store by remember { mutableStateOf<Store?>(null) }
    val transactions by posRepo.getTransactions().collectAsState(initial = emptyList())
    val expenses by posRepo.getExpenses().collectAsState(initial = emptyList())

    LaunchedEffect(Unit) {
        store = storeRepo.getStore()
    }

    val startOfDay = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val todayTransactions = transactions.filter { it.createdAt >= startOfDay && it.status == "COMPLETED" }
    val totalToday = todayTransactions.sumOf { it.total }
    val todayExpenses = expenses.filter { it.createdAt >= startOfDay }
    val totalExpense = todayExpenses.sumOf { it.amount }
    val netToday = totalToday - totalExpense

    // Arus kas: gabungan transaksi (masuk) & pengeluaran (keluar), terbaru dulu
    val cashFlows = remember(todayTransactions, todayExpenses) {
        (todayTransactions.map { tx ->
            CashFlow(
                id = tx.createdAt + tx.id.toLong(),
                title = tx.transactionNo,
                subtitle = "Penjualan • ${tx.paymentMethod}",
                amount = tx.total,
                isIncome = true
            )
        } + todayExpenses.map { e ->
            CashFlow(
                id = e.createdAt + e.id.toLong() + 1_000_000L,
                title = e.category,
                subtitle = e.note?.takeIf { it.isNotBlank() }?.let { "Pengeluaran • $it" } ?: "Pengeluaran",
                amount = e.amount,
                isIncome = false
            )
        }).sortedByDescending { it.id }.take(20)
    }

    val navMenus = listOf(
        NavItem("Kasir", Icons.Default.PointOfSale, NavRoute.cashier),
        NavItem("Produk & Stok", Icons.Default.Inventory, NavRoute.products),
        NavItem("Pelanggan & Bon", Icons.Default.People, NavRoute.customers),
        NavItem("Sesi Kas", Icons.Default.AccountBalanceWallet, NavRoute.cash),
        NavItem("Pengeluaran", Icons.Default.MoneyOff, NavRoute.expenses),
        NavItem("Laporan", Icons.Default.Assessment, NavRoute.reports),
        NavItem("Printer", Icons.Default.Print, NavRoute.printer),
        NavItem("Pengaturan", Icons.Default.Settings, NavRoute.settings),
    )

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Header — sapaan hangat ala bakery
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Selamat berjualan 👋",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(text = store?.name?.takeIf { it.isNotBlank() } ?: "Toko Saya", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Dashboard Owner",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = {
                    navController.navigate(NavRoute.pin) {
                        popUpTo(NavRoute.dashboard) { inclusive = true }
                    }
                }) {
                    Icon(Icons.Default.Lock, contentDescription = "Kunci Layar", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Ringkasan Finansial Hari Ini
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlassCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Omzet Hari Ini", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatRp(totalToday), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            GlassCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Pengeluaran", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatRp(totalExpense), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                }
            }
            GlassCard(modifier = Modifier.weight(1f)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Uang Bersih", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatRp(netToday), style = MaterialTheme.typography.titleMedium)
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Aksi: Arus kas & Export PDF
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { navController.navigate(NavRoute.reports) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Laporan Lengkap")
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val file = PdfExporter.exportReport(
                            context = context,
                            store = store ?: Store(),
                            transactions = transactions,
                            expenses = expenses,
                            periodLabel = "Laporan Keseluruhan"
                        )
                        val uri = FileProvider.getUriForFile(
                            context,
                            "${BuildConfig.APPLICATION_ID}.fileprovider",
                            file
                        )
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "application/pdf"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_SUBJECT, "Laporan Keuangan POS Kelontong")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Bagikan Laporan PDF"))
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Export PDF")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text("Menu Navigasi", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        // Grid Menu
        LazyVerticalGrid(
            columns = GridCells.Adaptive(120.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(navMenus) { item ->
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { navController.navigate(item.route) }
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(item.icon, contentDescription = item.title, modifier = Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            item.title,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Arus Kas — apa saja yang masuk & keluar hari ini
        GlassCard(modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 220.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Arus Kas Hari Ini", style = MaterialTheme.typography.titleSmall)
                    Text("${cashFlows.size} transaksi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (cashFlows.isEmpty()) {
                    Text("Belum ada arus kas hari ini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn {
                        items(cashFlows, key = { it.id }) { flow ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (flow.isIncome) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (flow.isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.size(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(flow.title, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                    Text(flow.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                }
                                Text(
                                    (if (flow.isIncome) "+" else "-") + formatRp(flow.amount),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (flow.isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

fun formatRp(value: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("in", "ID"))
    return "Rp " + formatter.format(value)
}