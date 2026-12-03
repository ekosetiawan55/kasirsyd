package com.poskelontong.app.ui.screen.reports

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.formatDateDigits
import com.poskelontong.app.ui.util.formatQty
import com.poskelontong.app.ui.util.formatRp
import com.poskelontong.app.ui.util.rememberAdaptiveLayout
import kotlinx.coroutines.flow.catch
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val DAY_MS = 24L * 60 * 60 * 1000

private val dateInputFormat = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
private val dayKeyFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
private val dayLabelFormat = SimpleDateFormat("dd/MM", Locale.getDefault())

private data class ReportRange(val start: Long, val end: Long, val label: String)
private data class ProductStat(val name: String, val qty: Double, val revenue: Long)
private data class NameStat(val name: String, val total: Long, val count: Int)
private data class DayTotal(val label: String, val total: Long)
private data class DerivedData(
    val totalCost: Long = 0L,
    val bonPayments: Long = 0L,
    val topProducts: List<ProductStat> = emptyList()
)

private enum class MetricTone { NORMAL, PRIMARY, ERROR }
private data class Metric(val title: String, val value: String, val subtitle: String = "", val tone: MetricTone = MetricTone.NORMAL)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { AppModule.pos(context) }
    val adaptive = rememberAdaptiveLayout()

    var loadError by remember { mutableStateOf("") }
    val txFlow = remember {
        repo.getTransactions().catch { e ->
            loadError = e.message ?: "Gagal memuat transaksi."
        }
    }
    val transactions by txFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val expenses by remember(repo) { repo.getExpenses() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val customers by remember(repo) { repo.getCustomers() }.collectAsStateWithLifecycle(initialValue = emptyList())

    var period by remember { mutableStateOf("today") }
    var customStart by remember { mutableStateOf("") }
    var customEnd by remember { mutableStateOf("") }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    var derived by remember { mutableStateOf(DerivedData()) }
    var isCalculating by remember { mutableStateOf(true) }
    var isLoaded by remember { mutableStateOf(false) }

    val startOfToday = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val now = remember { System.currentTimeMillis() }
    val effectiveNow = if (now < startOfToday) startOfToday else now

    val customRange = remember(customStart, customEnd) {
        val start = parseDateOnly(customStart)
        val end = parseDateEnd(customEnd)
        if (start != null && end != null && start <= end) start to end else null
    }
    val range = when (period) {
        "7" -> ReportRange(startOfToday - 6 * DAY_MS, effectiveNow, "7 Hari Terakhir")
        "30" -> ReportRange(startOfToday - 29 * DAY_MS, effectiveNow, "30 Hari Terakhir")
        "custom" -> customRange?.let { ReportRange(it.first, it.second, "$customStart s/d $customEnd") }
            ?: ReportRange(startOfToday, effectiveNow, "Hari Ini")
        "all" -> ReportRange(0L, Long.MAX_VALUE, "Semua Waktu")
        else -> ReportRange(startOfToday, effectiveNow, "Hari Ini")
    }

    val pickerStartState = rememberDatePickerState(initialSelectedDateMillis = parseDateOnly(customStart) ?: startOfToday)
    val pickerEndState = rememberDatePickerState(initialSelectedDateMillis = parseDateOnly(customEnd) ?: effectiveNow)

    // Agregat yang butuh pembacaan item/pembayaran per entitas dihitung sekali per periode.
    LaunchedEffect(range.start, range.end, transactions, customers) {
        isCalculating = true
        val completed = transactions.filter {
            it.status == "COMPLETED" && it.createdAt >= range.start && it.createdAt <= range.end
        }
        val cost = try {
            repo.totalCostRange(range.start, range.end)
        } catch (_: Exception) {
            0L
        }
        var bonPayments = 0L
        for (customer in customers) {
            val payments = try {
                repo.getDebtPaymentsByCustomer(customer.id)
            } catch (_: Exception) {
                emptyList()
            }
            bonPayments += payments.filter {
                it.amount > 0 && it.createdAt >= range.start && it.createdAt <= range.end
            }.sumOf { it.amount }
        }
        val productMap = LinkedHashMap<String, ProductStat>()
        for (tx in completed) {
            val items = try {
                repo.getItemsByTransaction(tx.id)
            } catch (_: Exception) {
                emptyList()
            }
            for (item in items) {
                val previous = productMap[item.productName] ?: ProductStat(item.productName, 0.0, 0L)
                productMap[item.productName] = previous.copy(
                    qty = previous.qty + item.qty,
                    revenue = previous.revenue + item.total
                )
            }
        }
        derived = DerivedData(
            totalCost = cost,
            bonPayments = bonPayments,
            topProducts = productMap.values.sortedByDescending { it.qty }.take(5)
        )
        isCalculating = false
        isLoaded = true
    }

    val completed = transactions.filter {
        it.status == "COMPLETED" && it.createdAt >= range.start && it.createdAt <= range.end
    }
    val filteredExpenses = expenses.filter { it.createdAt >= range.start && it.createdAt <= range.end }
    val omzet = completed.sumOf { it.total }
    val transactionCount = completed.size
    val average = if (transactionCount > 0) omzet / transactionCount else 0L
    val expenseTotal = filteredExpenses.sumOf { it.amount }
    val grossProfit = (omzet - derived.totalCost).coerceAtLeast(0L)
    val netProfit = grossProfit - expenseTotal
    val cashFlow = completed.filter { it.paymentMethod == "CASH" }.sumOf { it.total } - expenseTotal
    val totalDebt = customers.sumOf { it.debt }

    val hasPrevious = range.start > 0L && range.end != Long.MAX_VALUE
    val windowLength = if (hasPrevious) range.end - range.start + 1 else 0L
    val previousStart = range.start - windowLength
    val previousEnd = range.start - 1
    val previous = if (hasPrevious) transactions.filter {
        it.status == "COMPLETED" && it.createdAt >= previousStart && it.createdAt <= previousEnd
    } else emptyList()
    val previousOmzet = previous.sumOf { it.total }
    val previousCount = previous.size

    val cashierStats = completed.groupBy { it.cashierName?.takeIf { n -> n.isNotBlank() } ?: "Tanpa Nama" }
        .map { (name, list) -> NameStat(name, list.sumOf { it.total }, list.size) }
        .sortedByDescending { it.total }
    val paymentStats = completed.groupBy { methodLabel(it.paymentMethod) }
        .map { (name, list) -> NameStat(name, list.sumOf { it.total }, list.size) }
        .sortedByDescending { it.total }

    // Grafik harian: kunci per tanggal lokal, dibatasi maksimal 14 batang terakhir.
    val dailyTotals = completed.groupBy { dayKeyFormat.format(Date(it.createdAt)) }
        .mapValues { (_, list) -> list.sumOf { it.total } }
    val chartAnchor = if (range.end == Long.MAX_VALUE) effectiveNow else range.end
    val chartStart = Calendar.getInstance().apply {
        timeInMillis = chartAnchor
        add(Calendar.DAY_OF_YEAR, -13)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis.coerceAtLeast(range.start)
    val chartEnd = Calendar.getInstance().apply {
        timeInMillis = chartAnchor
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis.coerceAtMost(range.end)
    val chartDays = mutableListOf<DayTotal>()
    val cursor = Calendar.getInstance().apply { timeInMillis = chartStart }
    var guard = 0
    while (cursor.timeInMillis <= chartEnd && guard < 14) {
        val key = dayKeyFormat.format(Date(cursor.timeInMillis))
        chartDays.add(DayTotal(dayLabelFormat.format(Date(cursor.timeInMillis)), dailyTotals[key] ?: 0L))
        cursor.add(Calendar.DAY_OF_YEAR, 1)
        guard++
    }

    val metrics = listOf(
        Metric("Omzet", formatRp(omzet), "$transactionCount transaksi", MetricTone.PRIMARY),
        Metric("Jumlah Transaksi", "$transactionCount", range.label),
        Metric("Rata-rata Transaksi", formatRp(average), "per transaksi"),
        Metric("Total Pengeluaran", formatRp(expenseTotal), "${filteredExpenses.size} catatan", MetricTone.ERROR),
        Metric("Laba Kotor", formatRp(grossProfit), "omzet - modal"),
        Metric("Laba Bersih", formatRp(netProfit), "laba kotor - pengeluaran"),
        Metric("Arus Kas Tunai", formatRp(cashFlow), "penjualan tunai - pengeluaran"),
        Metric("Total Piutang", formatRp(totalDebt), "${customers.count { it.debt > 0 }} pelanggan berhutang"),
        Metric("Pembayaran Bon Diterima", formatRp(derived.bonPayments), "pada periode ini")
    )

    val gridColumns = when {
        adaptive.isExpanded -> 3
        adaptive.twoPane -> 2
        else -> 1
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Laporan Keuangan", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text(range.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(8.dp))

        SimpleSegmentedButtons(
            options = listOf("today" to "Hari Ini", "7" to "7 Hari", "30" to "30 Hari", "all" to "Semua"),
            selected = period,
            onSelectedChange = { period = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        FilterChip(
            selected = period == "custom",
            onClick = { period = if (period == "custom") "today" else "custom" },
            label = { Text("Rentang Kustom", style = MaterialTheme.typography.labelSmall) }
        )
        if (period == "custom") {
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = customStart,
                    onValueChange = { customStart = formatDateDigits(it) },
                    label = { Text("Dari (dd-MM-yyyy)") },
                    placeholder = { Text("31-12-2026") },
                    singleLine = true,
                    keyboardOptions = NumericKeyboard,
                    trailingIcon = {
                        IconButton(onClick = { showStartPicker = true }) {
                            Icon(Icons.Default.DateRange, contentDescription = "Pilih tanggal awal")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customEnd,
                    onValueChange = { customEnd = formatDateDigits(it) },
                    label = { Text("Sampai (dd-MM-yyyy)") },
                    placeholder = { Text("31-12-2026") },
                    singleLine = true,
                    keyboardOptions = NumericKeyboard,
                    trailingIcon = {
                        IconButton(onClick = { showEndPicker = true }) {
                            Icon(Icons.Default.DateRange, contentDescription = "Pilih tanggal akhir")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (customRange == null) {
                Text(
                    "Tanggal otomatis berformat dd-MM-yyyy; pastikan tanggal akhir >= tanggal awal.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
        Spacer(Modifier.height(8.dp))

        if (isCalculating) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        if (loadError.isNotBlank()) {
            Text(loadError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(gridColumns),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(span = { GridItemSpan(gridColumns) }) {
                SalesChartCard(chartDays, range.label)
            }
            items(metrics) { metric -> MetricCard(metric) }
            item(span = { GridItemSpan(gridColumns) }) {
                ComparisonCard(
                    omzet = omzet,
                    previousOmzet = previousOmzet,
                    count = transactionCount,
                    previousCount = previousCount,
                    hasPrevious = hasPrevious,
                    label = range.label
                )
            }
            item { TopProductsCard(derived.topProducts) }
            item { CashierCard(cashierStats) }
            item { PaymentCard(paymentStats, omzet) }
            item(span = { GridItemSpan(gridColumns) }) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("Catatan Perhitungan", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Transaksi dibatalkan tidak dihitung dalam omzet, laba, grafik, maupun peringkat produk. " +
                                "Laba kotor = omzet - modal; laba bersih = laba kotor - pengeluaran (dibatasinya tidak negatif untuk laba kotor).",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (!isLoaded && loadError.isBlank()) {
                item(span = { GridItemSpan(gridColumns) }) {
                    Box(Modifier.fillMaxWidth().padding(24.dp), Alignment.Center) {
                        Text("Memuat data laporan...", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    if (showStartPicker) {
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerStartState.selectedDateMillis?.let { customStart = toDateInputText(it) }
                    period = "custom"
                    showStartPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showStartPicker = false }) { Text("Batal") } }
        ) {
            DatePicker(state = pickerStartState)
        }
    }
    if (showEndPicker) {
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerEndState.selectedDateMillis?.let { customEnd = toDateInputText(it) }
                    period = "custom"
                    showEndPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showEndPicker = false }) { Text("Batal") } }
        ) {
            DatePicker(state = pickerEndState)
        }
    }
}

@Composable
private fun MetricCard(metric: Metric) {
    val valueColor = when (metric.tone) {
        MetricTone.PRIMARY -> MaterialTheme.colorScheme.primary
        MetricTone.ERROR -> MaterialTheme.colorScheme.error
        MetricTone.NORMAL -> MaterialTheme.colorScheme.onSurface
    }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text(metric.title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                metric.value,
                style = MaterialTheme.typography.titleMedium,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (metric.subtitle.isNotBlank()) {
                Text(
                    metric.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SalesChartCard(days: List<DayTotal>, label: String) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val settings = remember { com.poskelontong.app.di.AppModule.settings(context) }
    var chartStyle by remember { mutableStateOf(settings.chartStyle) }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp).fillMaxWidth()) {
            Text("Grafik Penjualan Harian", style = MaterialTheme.typography.titleMedium)
            Text(
                "$label • maksimal 14 hari terakhir",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
            com.poskelontong.app.ui.theme.SimpleSegmentedButtons(
                options = listOf("BAR" to "Batang", "LINE" to "Garis"),
                selected = chartStyle,
                onSelectedChange = { chartStyle = it; settings.chartStyle = it },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            if (days.isEmpty() || days.all { it.total == 0L }) {
                Box(Modifier.fillMaxWidth().height(150.dp), Alignment.Center) {
                    Text(
                        "Belum ada penjualan pada rentang ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                SalesChart(days, chartStyle)
            }
        }
    }
}

@Composable
private fun SalesChart(days: List<DayTotal>, style: String = "BAR") {
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    val maxValue = days.maxOf { it.total }.coerceAtLeast(1L).toFloat()

    if (style == "LINE") {
        val lineColor = barColor
        val gridColor = trackColor
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val slot = size.width / days.size
            val h = size.height
            val padTop = 8.dp.toPx()
            val usable = h - padTop - 4.dp.toPx()
            // garis bantu horizontal
            for (i in 0..2) {
                val y = padTop + usable * i / 2f
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            }
            val pts = days.mapIndexed { i, d ->
                Offset(slot * i + slot / 2f, padTop + usable * (1f - d.total.toFloat() / maxValue))
            }
            val path = androidx.compose.ui.graphics.Path()
            pts.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
            drawPath(path, lineColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            pts.forEach { p -> drawCircle(lineColor, radius = 4.dp.toPx(), center = p) }
        }
    } else Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
        val slot = size.width / days.size
        val barWidth = (slot * 0.55f).coerceAtLeast(4f)
        val trackHeight = size.height
        days.forEachIndexed { index, day ->
            val left = slot * index + (slot - barWidth) / 2
            val barHeight = (day.total.toFloat() / maxValue) * trackHeight
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(left, 0f),
                size = Size(barWidth, trackHeight),
                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
            )
            if (day.total > 0) {
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, trackHeight - barHeight),
                    size = Size(barWidth, barHeight.coerceAtLeast(4.dp.toPx())),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }
    }
    Row(modifier = Modifier.fillMaxWidth()) {
        days.forEach { day ->
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(shortMoney(day.total), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                Text(day.label, style = MaterialTheme.typography.labelSmall, color = labelColor)
            }
        }
    }
}

@Composable
private fun ComparisonCard(
    omzet: Long,
    previousOmzet: Long,
    count: Int,
    previousCount: Int,
    hasPrevious: Boolean,
    label: String
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Perbandingan Periode Sebelumnya", style = MaterialTheme.typography.titleMedium)
            Text(
                "Periode berjalan: $label",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            if (!hasPrevious) {
                Text(
                    "Periode sebelumnya tidak tersedia untuk rentang penuh.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                ComparisonRow("Omzet", omzet, previousOmzet, formatRp(omzet), formatRp(previousOmzet))
                ComparisonRow("Jumlah transaksi", count.toLong(), previousCount.toLong(), "$count", "$previousCount")
            }
        }
    }
}

@Composable
private fun ComparisonRow(
    title: String,
    current: Long,
    previous: Long,
    currentText: String,
    previousText: String
) {
    val change = changePercent(current, previous)
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(
                "$currentText vs $previousText sebelumnya",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            "${if (change >= 0) "▲ +" else "▼ "}${String.format(Locale.getDefault(), "%.1f", kotlin.math.abs(change))}%",
            style = MaterialTheme.typography.titleSmall,
            color = if (change >= 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
        )
    }
}

@Composable
private fun TopProductsCard(stats: List<ProductStat>) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Produk Terlaris (Top 5)", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            if (stats.isEmpty()) {
                Text(
                    "Belum ada item terjual pada periode ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                stats.forEachIndexed { index, stat ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${index + 1}. ${stat.name}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "${formatQty(stat.qty)} terjual",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(formatRp(stat.revenue), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun CashierCard(stats: List<NameStat>) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Kinerja Kasir", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            if (stats.isEmpty()) {
                Text(
                    "Belum ada transaksi pada periode ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                stats.forEach { stat ->
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stat.name,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${stat.count} tx", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(formatRp(stat.total), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentCard(stats: List<NameStat>, omzet: Long) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("Metode Pembayaran", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(4.dp))
            if (stats.isEmpty()) {
                Text(
                    "Belum ada transaksi pada periode ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                stats.forEach { stat ->
                    val percent = if (omzet > 0) stat.total * 100 / omzet else 0L
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stat.name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Text("$percent%", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text(formatRp(stat.total), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

private fun changePercent(current: Long, previous: Long): Double = when {
    previous > 0 -> (current - previous).toDouble() * 100.0 / previous.toDouble()
    current > 0 -> 100.0
    else -> 0.0
}

private fun shortMoney(value: Long): String = when {
    value >= 1_000_000_000L -> "${value / 1_000_000_000L}B"
    value >= 1_000_000L -> "${value / 1_000_000L}jt"
    value >= 1_000L -> "${value / 1_000L}rb"
    else -> "$value"
}

private fun methodLabel(method: String): String = when (method) {
    "CASH" -> "Tunai"
    "QRIS" -> "QRIS"
    "TRANSFER" -> "Transfer"
    "BON" -> "Bon / Hutang"
    else -> method
}

private fun toDateInputText(millis: Long): String = dateInputFormat.format(Date(millis))

private fun parseDateOnly(text: String): Long? {
    val trimmed = text.trim()
    if (!Regex("\\d{2}-\\d{2}-\\d{4}").matches(trimmed)) return null
    val format = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).apply { isLenient = false }
    val position = ParsePosition(0)
    val date = format.parse(trimmed, position) ?: return null
    return if (position.index == trimmed.length) date.time else null
}

private fun parseDateEnd(text: String): Long? {
    val start = parseDateOnly(text) ?: return null
    return Calendar.getInstance().apply {
        timeInMillis = start
        add(Calendar.DAY_OF_YEAR, 1)
        add(Calendar.MILLISECOND, -1)
    }.timeInMillis
}
