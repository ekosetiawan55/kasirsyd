package com.poskelontong.app.ui.screen.dashboard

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
import androidx.compose.material.icons.filled.Assessment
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
import androidx.navigation.NavHostController
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.data.repository.StoreRepository
import com.poskelontong.app.ui.nav.NavRoute
import com.poskelontong.app.ui.theme.GlassCard
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

private data class NavItem(val title: String, val icon: ImageVector, val route: String)

@Composable
fun DashboardOwnerScreen(navController: NavHostController) {
    val context = LocalContext.current
    val posRepo = remember { PosRepository(context) }
    val storeRepo = remember { StoreRepository(context) }
    val scope = rememberCoroutineScope()

    var storeName by remember { mutableStateOf("Toko Saya") }
    val transactions by posRepo.getTransactions().collectAsState(initial = emptyList())
    val expenses by posRepo.getExpenses().collectAsState(initial = emptyList())

    LaunchedEffect(Unit) {
        scope.launch {
            storeRepo.getStore()?.let {
                if (it.name.isNotBlank()) storeName = it.name
            }
        }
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
                    Text(text = storeName, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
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

        Spacer(modifier = Modifier.height(16.dp))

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

        // Transaksi Terbaru
        GlassCard(modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 180.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Transaksi Terbaru", style = MaterialTheme.typography.titleSmall)
                if (transactions.isEmpty()) {
                    Text("Belum ada transaksi hari ini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn {
                        items(transactions.take(5)) { tx ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${tx.transactionNo} (${tx.paymentMethod})", style = MaterialTheme.typography.bodySmall)
                                Text(formatRp(tx.total), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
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
