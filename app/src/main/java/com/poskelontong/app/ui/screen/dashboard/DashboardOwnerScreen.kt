package com.poskelontong.app.ui.screen.dashboard

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.data.UserRole
import com.poskelontong.app.data.local.entity.CashSession
import com.poskelontong.app.data.local.entity.Customer
import com.poskelontong.app.data.local.entity.Product
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.data.repository.TopProduct
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.components.MoneyText
import com.poskelontong.app.ui.nav.NavRoute
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.KasirStatus
import com.poskelontong.app.ui.util.PdfExporter
import com.poskelontong.app.ui.util.formatDate
import com.poskelontong.app.ui.util.formatRp
import com.poskelontong.app.ui.util.formatQty
import com.poskelontong.app.ui.util.rememberAdaptiveLayout
import kotlinx.coroutines.launch
import java.util.Calendar

private const val DAY_MS = 24L * 60L * 60L * 1000L

private data class NavItem(val title: String, val icon: ImageVector, val route: String)
private data class CashFlow(val id: Long, val title: String, val subtitle: String, val amount: Long, val isIncome: Boolean)
private data class DashboardStats(
    val count: Int = 0,
    val average: Long = 0,
    val revenue: Long = 0,
    val expenses: Long = 0,
    val grossProfit: Long = 0,
    val netProfit: Long = 0,
    val topProducts: List<TopProduct> = emptyList()
)

@Composable
fun DashboardOwnerScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { AppModule.pos(context) }
    val storeRepo = remember { AppModule.store(context) }
    val session = remember { AppModule.session(context) }
    val scope = rememberCoroutineScope()
    val adaptive = rememberAdaptiveLayout()
    val role by session.role.collectAsStateWithLifecycle()
    val isOwner = role == UserRole.OWNER

    var store by remember { mutableStateOf<Store?>(null) }
    var stats by remember { mutableStateOf(DashboardStats()) }
    val transactions by remember(repo) { repo.getTransactions() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val expenses by remember(repo) { repo.getExpenses() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val products by remember(repo) { repo.getProducts() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val customers by remember(repo) { repo.getCustomers() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val sessions by remember(repo) { repo.getCashSessions() }.collectAsStateWithLifecycle(initialValue = emptyList())

    val startOfDay = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    LaunchedEffect(Unit) { store = storeRepo.getStore() }

    val todayTransactions = transactions.filter { it.createdAt >= startOfDay && it.status == "COMPLETED" }
    val totalToday = todayTransactions.sumOf { it.total }
    val todayExpenses = expenses.filter { it.createdAt >= startOfDay }
    val totalExpense = todayExpenses.sumOf { it.amount }
    val openSession: CashSession? = sessions.firstOrNull { it.status == "OPEN" }
    val lowStock = products.filter { it.stock <= it.minStock }
    val totalDebt = customers.sumOf { it.debt }
    val weekRevenue = remember(transactions, startOfDay) {
        (6 downTo 0).map { offset ->
            val start = startOfDay - offset * DAY_MS
            val end = start + DAY_MS
            transactions.filter { it.status == "COMPLETED" && it.createdAt >= start && it.createdAt < end }
                .sumOf { it.total }
        }
    }
    val yesterdayRevenue = weekRevenue.getOrNull(5) ?: 0L
    val dayDeltaPercent = if (yesterdayRevenue > 0) {
        ((totalToday - yesterdayRevenue) * 100.0 / yesterdayRevenue).toInt()
    } else {
        0
    }
    val hasYesterday = yesterdayRevenue > 0

    LaunchedEffect(transactions, expenses) {
        val cost = repo.totalCostRange(startOfDay, System.currentTimeMillis())
        val revenue = repo.totalRange(startOfDay, System.currentTimeMillis())
        val gross = (revenue - cost).coerceAtLeast(0)
        stats = DashboardStats(
            count = todayTransactions.size,
            average = if (todayTransactions.isNotEmpty()) totalToday / todayTransactions.size else 0,
            revenue = repo.totalRange(0L, System.currentTimeMillis()),
            expenses = expenses.sumOf { it.amount },
            grossProfit = gross,
            netProfit = gross - totalExpense,
            topProducts = repo.topProducts(startOfDay)
        )
    }

    val cashFlows = remember(todayTransactions, todayExpenses) {
        (todayTransactions.map { tx ->
            CashFlow(tx.createdAt + tx.id, tx.transactionNo, "Penjualan • ${tx.paymentMethod}", tx.total, true)
        } + todayExpenses.map { e ->
            CashFlow(e.createdAt + e.id + 1_000_000L, e.category, e.note?.takeIf { it.isNotBlank() }?.let { "Pengeluaran • $it" } ?: "Pengeluaran", e.amount, false)
        }).sortedByDescending { it.id }.take(20)
    }

    val menus = buildList {
        add(NavItem("Kasir", Icons.Default.PointOfSale, NavRoute.cashier))
        add(NavItem("Riwayat", Icons.Default.ReceiptLong, NavRoute.transactions))
        if (isOwner) {
            add(NavItem("Produk & Stok", Icons.Default.Inventory, NavRoute.products))
            add(NavItem("Pelanggan & Bon", Icons.Default.People, NavRoute.customers))
            add(NavItem("Sesi Kas", Icons.Default.AccountBalanceWallet, NavRoute.cash))
            add(NavItem("Laporan", Icons.Default.Assessment, NavRoute.reports))
            add(NavItem("Printer", Icons.Default.Print, NavRoute.printer))
            add(NavItem("Pengaturan", Icons.Default.Settings, NavRoute.settings))
        } else {
            add(NavItem("Sesi Kas", Icons.Default.AccountBalanceWallet, NavRoute.cash))
            add(NavItem("Printer", Icons.Default.Print, NavRoute.printer))
        }
    }

    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxSize()
                .padding(16.dp)
                .verticalScroll(rememberScrollState())
        ) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Selamat berjualan 👋", style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(store?.name?.takeIf { it.isNotBlank() } ?: "Toko Saya",
                            style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                        Text(if (isOwner) "Dashboard Owner" else "Dashboard Kasir",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = {
                        session.logout()
                        navController.navigate(NavRoute.pin) { popUpTo(NavRoute.dashboard) { inclusive = true } }
                    }) { Icon(Icons.Default.Lock, "Kunci Layar", tint = MaterialTheme.colorScheme.primary) }
                }
            }
            Spacer(Modifier.height(12.dp))

            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Omzet 7 Hari",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MoneyText(
                                amount = weekRevenue.sum(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                mono = true
                            )
                        }
                        if (hasYesterday) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (dayDeltaPercent >= 0) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (dayDeltaPercent >= 0) KasirStatus.success else MaterialTheme.colorScheme.error
                                )
                                Text(
                                    "${if (dayDeltaPercent >= 0) "+" else ""}$dayDeltaPercent%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (dayDeltaPercent >= 0) KasirStatus.success else MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            Text(
                                "Belum ada pembanding",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SalesSparkline(
                        values = weekRevenue,
                        modifier = Modifier.fillMaxWidth().height(62.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        weekRevenue.indices.forEach { index ->
                            Text(
                                formatDate(startOfDay - (6 - index) * DAY_MS, "EEE"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { navController.navigate(NavRoute.cashier) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PointOfSale, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Buka Kasir")
                        }
                        OutlinedButton(onClick = { navController.navigate(NavRoute.transactions) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.ReceiptLong, null, Modifier.size(18.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Riwayat")
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            // Statistik utama — grid non-scroll agar tidak bersarang di dalam scroll halaman.
            val statCards = buildList {
                add("Omzet Hari Ini" to formatRp(totalToday))
                add("Transaksi Hari Ini" to "${stats.count} transaksi")
                add("Rata-rata Hari Ini" to formatRp(stats.average))
                if (isOwner) {
                    add("Pengeluaran Hari Ini" to formatRp(totalExpense))
                    add("Laba Kotor Hari Ini" to formatRp(stats.grossProfit))
                    add("Laba Bersih Hari Ini" to formatRp(stats.netProfit))
                    add("Total Omzet (Semua)" to formatRp(stats.revenue))
                    add("Total Pengeluaran (Semua)" to formatRp(stats.expenses))
                    add("Total Piutang" to formatRp(totalDebt))
                }
            }
            val statColumns = if (adaptive.isCompact) 2 else 3
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                statCards.chunked(statColumns).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { (label, value) ->
                            GlassCard(modifier = Modifier.weight(1f)) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        repeat(statColumns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))

            if (isOwner) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { navController.navigate(NavRoute.reports) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Assessment, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp)); Text("Laporan")
                    }
                    OutlinedButton(onClick = {
                        scope.launch {
                            val file = PdfExporter.exportReport(context, store ?: Store(), transactions, expenses, "Laporan Keseluruhan")
                            val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                            context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                type = "application/pdf"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }, "Bagikan Laporan PDF"))
                        }
                    }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.FileDownload, null, Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp)); Text("Export PDF")
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            if (adaptive.twoPane) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) { MenuGrid(menus, navController, columns = 3) }
                    Column(Modifier.weight(1f)) {
                        InfoPanels(lowStock, stats.topProducts, openSession, cashFlows)
                    }
                }
            } else {
                MenuGrid(menus, navController, columns = if (adaptive.isCompact) 3 else 4)
                Spacer(Modifier.height(12.dp))
                InfoPanels(lowStock, stats.topProducts, openSession, cashFlows)
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (adaptive.twoPane) {
        content()
    } else {
        Box(Modifier.fillMaxSize()) { content() }
    }
}

@Composable
private fun MenuGrid(menus: List<NavItem>, navController: NavHostController, columns: Int) {
    Text("Menu Navigasi", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        menus.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { item ->
                    GlassCard(Modifier.weight(1f).clickable { navController.navigate(item.route) }) {
                        Column(
                            Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(item.icon, null, Modifier.size(30.dp), tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.height(6.dp))
                            Text(item.title, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun SalesSparkline(values: List<Long>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val fillColor = lineColor.copy(alpha = 0.14f)
    Canvas(modifier) {
        if (values.size < 2) return@Canvas
        val maxValue = values.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        val stepX = size.width / (values.size - 1)
        val topPadding = size.height * 0.08f
        val usableHeight = size.height - topPadding
        val points = values.mapIndexed { index, value ->
            Offset(
                x = index * stepX,
                y = topPadding + usableHeight - (value.toFloat() / maxValue) * usableHeight
            )
        }
        val path = Path().apply {
            moveTo(points.first().x, points.first().y)
            points.drop(1).forEach { lineTo(it.x, it.y) }
        }
        val fillPath = Path().apply {
            addPath(path)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }
        drawPath(fillPath, fillColor)
        drawPath(
            path,
            lineColor,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        drawCircle(lineColor, radius = 3.5.dp.toPx(), center = points.last())
    }
}

@Composable
private fun InfoPanels(
    lowStock: List<Product>,
    topProducts: List<TopProduct>,
    openSession: CashSession?,
    cashFlows: List<CashFlow>
) {
    if (lowStock.isNotEmpty()) {
        GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(12.dp)) {
                Text("Stok Menipis (${lowStock.size})", style = MaterialTheme.typography.titleSmall, color = KasirStatus.warning)
                lowStock.take(4).forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text("${formatQty(p.stock.toDouble())} ${p.unit}", style = MaterialTheme.typography.bodySmall, color = KasirStatus.warning)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text("Produk Terlaris Hari Ini", style = MaterialTheme.typography.titleSmall)
            if (topProducts.isEmpty()) {
                Text("Belum ada penjualan hari ini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                topProducts.forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(p.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text("${formatQty(p.qty)} • ${formatRp(p.revenue)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
    Spacer(Modifier.height(8.dp))
    GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Column(Modifier.padding(12.dp)) {
            Text("Status Sesi Kas", style = MaterialTheme.typography.titleSmall)
            Text(
                if (openSession != null) "AKTIF sejak ${formatDate(openSession.openedAt)}" else "Belum ada sesi dibuka",
                style = MaterialTheme.typography.bodyMedium,
                color = if (openSession != null) KasirStatus.success else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    GlassCard(Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 220.dp)) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Arus Kas Hari Ini", style = MaterialTheme.typography.titleSmall)
                Text("${cashFlows.size} transaksi", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(6.dp))
            if (cashFlows.isEmpty()) {
                Text("Belum ada arus kas hari ini", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Column {
                    cashFlows.take(10).forEach { flow ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (flow.isIncome) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                                null, Modifier.size(18.dp),
                                tint = if (flow.isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                            )
                            Spacer(Modifier.size(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(flow.title, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                Text(flow.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Text((if (flow.isIncome) "+" else "-") + formatRp(flow.amount),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (flow.isIncome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
