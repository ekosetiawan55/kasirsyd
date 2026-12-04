package com.poskelontong.app.ui.screen.transactions

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.data.UserRole
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.local.entity.TransactionItem
import com.poskelontong.app.data.repository.PosResult
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import com.poskelontong.app.ui.util.ReceiptUtil
import com.poskelontong.app.ui.components.ExpandableSearchField
import com.poskelontong.app.ui.components.ReceiptPreview
import com.poskelontong.app.ui.util.formatDate
import com.poskelontong.app.ui.util.formatDateDigits
import com.poskelontong.app.ui.util.formatQty
import com.poskelontong.app.ui.util.formatRp
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.rememberAdaptiveLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val DAY_MS = 24L * 60 * 60 * 1000

private val paymentFilterOptions = listOf(
    "ALL" to "Semua",
    "CASH" to "Tunai",
    "QRIS" to "QRIS",
    "TRANSFER" to "Transfer",
    "BON" to "Bon"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { AppModule.pos(context) }
    val session = remember { AppModule.session(context) }
    val storeRepo = remember { AppModule.store(context) }
    val scope = rememberCoroutineScope()
    val adaptive = rememberAdaptiveLayout()
    val detailSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    var loadError by remember { mutableStateOf("") }
    val txFlow = remember {
        repo.getTransactions().catch { e ->
            loadError = e.message ?: "Gagal memuat riwayat transaksi."
        }
    }
    val transactions by txFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val role by session.role.collectAsStateWithLifecycle()
    val isOwner = role == UserRole.OWNER

    var search by remember { mutableStateOf("") }
    var datePreset by remember { mutableStateOf("30") }
    var customStart by remember { mutableStateOf("") }
    var customEnd by remember { mutableStateOf("") }
    var methodFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("active") }
    var cashierFilter by remember { mutableStateOf("ALL") }

    var selectedId by remember { mutableStateOf<Int?>(null) }
    var detailItems by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }
    var detailError by remember { mutableStateOf("") }
    var itemsByTx by remember { mutableStateOf<Map<Int, List<TransactionItem>>>(emptyMap()) }
    var loaded by remember { mutableStateOf(false) }
    var store by remember { mutableStateOf<Store?>(null) }

    var showCancelDialog by remember { mutableStateOf(false) }
    var cancelReason by remember { mutableStateOf("") }
    var isCancelling by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf("") }
    var actionMessage by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { store = storeRepo.getStore() }

    // Item diambil sekali per perubahan daftar transaksi: dipakai untuk pencarian barcode
    // sekaligus panel detail, jadi tidak perlu memuat ulang saat row dipilih.
    LaunchedEffect(transactions) {
        loaded = true
        val result = mutableMapOf<Int, List<TransactionItem>>()
        for (tx in transactions) {
            runCatching { repo.getItemsByTransaction(tx.id) }
                .onSuccess { result[tx.id] = it }
        }
        itemsByTx = result
    }

    // Detail dimuat saat transaksi dipilih. Gagal baca DB tidak boleh membuat app force close.
    LaunchedEffect(selectedId) {
        detailItems = emptyList()
        detailError = ""
        val id = selectedId ?: return@LaunchedEffect
        runCatching { repo.getItemsByTransaction(id) }
            .onSuccess { detailItems = it }
            .onFailure { e -> detailError = "Gagal memuat item transaksi: ${e.message ?: "kesalahan tak dikenal"}" }
    }

    val startOfToday = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val now = remember { System.currentTimeMillis() }
    val customRange = remember(customStart, customEnd) {
        val start = parseDateOnly(customStart)
        val end = parseDateEnd(customEnd)
        if (start != null && end != null && start <= end) start to end else null
    }
    val (rangeStart, rangeEnd) = when (datePreset) {
        "today" -> startOfToday to now
        "7" -> (startOfToday - 6 * DAY_MS) to now
        "custom" -> customRange ?: (startOfToday to now)
        "all" -> 0L to Long.MAX_VALUE
        else -> (startOfToday - 29 * DAY_MS) to now
    }

    val query = search.trim()
    val cashiers = remember(transactions) {
        transactions.mapNotNull { it.cashierName?.takeIf { n -> n.isNotBlank() } }
            .distinct()
            .sorted()
    }
    val filtered = transactions.filter { tx ->
        val matchDate = tx.createdAt >= rangeStart && tx.createdAt <= rangeEnd
        val matchMethod = methodFilter == "ALL" || tx.paymentMethod == methodFilter
        val matchStatus = when (statusFilter) {
            "active" -> tx.status == "COMPLETED"
            "cancelled" -> tx.status == "CANCELLED"
            else -> true
        }
        val matchCashier = cashierFilter == "ALL" || tx.cashierName == cashierFilter
        val matchSearch = query.isBlank() ||
            tx.transactionNo.contains(query, true) ||
            (tx.customerName?.contains(query, true) == true) ||
            (tx.cashierName?.contains(query, true) == true) ||
            itemsByTx[tx.id].orEmpty().any { item ->
                (item.barcode?.contains(query, true) == true) || item.productName.contains(query, true)
            }
        matchDate && matchMethod && matchStatus && matchCashier && matchSearch
    }
    val selectedTx = transactions.firstOrNull { it.id == selectedId }
    val selectedItems = detailItems

    fun reprint(tx: Transaction) {
        navController.currentBackStackEntry?.savedStateHandle?.set("print_tx_id", tx.id)
        navController.navigate("printer")
    }

    fun shareReceipt(tx: Transaction, items: List<TransactionItem>) {
        scope.launch {
            try {
                val cols = ReceiptUtil.colsFor(AppModule.settings(context).paperSize.value)
                val text = ReceiptUtil.buildReceiptText(store ?: Store(), tx, items, cols)
                val file = withContext(Dispatchers.IO) { ReceiptUtil.renderPng(context, text, cols, store?.logoPath) }
                val uri = FileProvider.getUriForFile(
                    context,
                    "${BuildConfig.APPLICATION_ID}.fileprovider",
                    file
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "Nota ${tx.transactionNo}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Bagikan nota"))
            } catch (e: Exception) {
                actionError = "Gagal membagikan nota: ${e.message ?: "kesalahan tak dikenal"}"
            }
        }
    }

    fun cancelSelected(tx: Transaction) {
        isCancelling = true
        actionError = ""
        scope.launch {
            when (val result = repo.cancelTransaction(tx.id, cancelReason)) {
                is PosResult.Success -> {
                    showCancelDialog = false
                    cancelReason = ""
                    actionMessage = "Transaksi ${tx.transactionNo} berhasil dibatalkan."
                }
                is PosResult.Error -> actionError = result.message
            }
            isCancelling = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 8.dp)) {
        if (adaptive.isCompactHeight) {
            // Landscape: tinggi layar sempit. Semua filter digabung dalam satu
            // baris yang bisa digeser agar daftar tidak tertutup header.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                Text("Riwayat", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${filtered.size}/${transactions.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                ExpandableSearchField(
                    query = search,
                    onQueryChange = { search = it },
                    placeholder = "Cari transaksi...",
                    modifier = Modifier.width(190.dp)
                )
                listOf(
                    "today" to "Hari Ini",
                    "7" to "7 Hari",
                    "30" to "30 Hari",
                    "all" to "Semua",
                    "custom" to "Kustom"
                ).forEach { (code, label) ->
                    FilterChip(
                        selected = datePreset == code,
                        onClick = { datePreset = code },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                if (datePreset == "custom") {
                    OutlinedTextField(
                        value = customStart,
                        onValueChange = { customStart = formatDateDigits(it) },
                        placeholder = { Text("Mulai") },
                        singleLine = true,
                        keyboardOptions = NumericKeyboard,
                        modifier = Modifier.width(130.dp)
                    )
                    OutlinedTextField(
                        value = customEnd,
                        onValueChange = { customEnd = formatDateDigits(it) },
                        placeholder = { Text("Sampai") },
                        singleLine = true,
                        keyboardOptions = NumericKeyboard,
                        modifier = Modifier.width(130.dp)
                    )
                }
                paymentFilterOptions.forEach { (code, label) ->
                    FilterChip(
                        selected = methodFilter == code,
                        onClick = { methodFilter = code },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                listOf("active" to "Aktif", "cancelled" to "Batal", "all" to "Semua").forEach { (code, label) ->
                    FilterChip(
                        selected = statusFilter == code,
                        onClick = { statusFilter = code },
                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
                if (isOwner && cashiers.isNotEmpty()) {
                    FilterChip(
                        selected = cashierFilter == "ALL",
                        onClick = { cashierFilter = "ALL" },
                        label = { Text("Semua Kasir", style = MaterialTheme.typography.labelSmall) }
                    )
                    cashiers.forEach { name ->
                        FilterChip(
                            selected = cashierFilter == name,
                            onClick = { cashierFilter = name },
                            label = { Text(name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                if (actionMessage.isNotBlank()) {
                    Text(
                        actionMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 220.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
        } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                "Riwayat Transaksi",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${filtered.size} / ${transactions.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }

        ExpandableSearchField(
            query = search,
            onQueryChange = { search = it },
            placeholder = "Cari no. transaksi, barcode, atau pelanggan...",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))

        SimpleSegmentedButtons(
            options = listOf("today" to "Hari Ini", "7" to "7 Hari", "30" to "30 Hari", "all" to "Semua"),
            selected = datePreset,
            onSelectedChange = { datePreset = it },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = datePreset == "custom",
                onClick = { datePreset = if (datePreset == "custom") "30" else "custom" },
                label = { Text("Rentang Kustom", style = MaterialTheme.typography.labelSmall) }
            )
            Text(
                when (datePreset) {
                    "today" -> "Hari ini"
                    "7" -> "7 hari terakhir"
                    "30" -> "30 hari terakhir"
                    "all" -> "Semua waktu"
                    else -> customRange?.let { "${formatDate(it.first, "dd-MM-yyyy")} - ${formatDate(it.second, "dd-MM-yyyy")}" }
                        ?: "Tanggal belum valid"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (datePreset == "custom") {
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = customStart,
                    onValueChange = { customStart = formatDateDigits(it) },
                    label = { Text("Mulai (dd-MM-yyyy)") },
                    placeholder = { Text("31-12-2026") },
                    singleLine = true,
                    keyboardOptions = NumericKeyboard,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customEnd,
                    onValueChange = { customEnd = formatDateDigits(it) },
                    label = { Text("Sampai (dd-MM-yyyy)") },
                    placeholder = { Text("31-12-2026") },
                    singleLine = true,
                    keyboardOptions = NumericKeyboard,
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
        Spacer(Modifier.height(6.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth().height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(paymentFilterOptions) { (code, label) ->
                FilterChip(
                    selected = methodFilter == code,
                    onClick = { methodFilter = code },
                    label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        SimpleSegmentedButtons(
            options = listOf("active" to "Aktif", "cancelled" to "Dibatalkan", "all" to "Semua"),
            selected = statusFilter,
            onSelectedChange = { statusFilter = it },
            modifier = Modifier.fillMaxWidth()
        )
        if (isOwner && cashiers.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            LazyRow(
                modifier = Modifier.fillMaxWidth().height(42.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    FilterChip(
                        selected = cashierFilter == "ALL",
                        onClick = { cashierFilter = "ALL" },
                        label = { Text("Semua Kasir", style = MaterialTheme.typography.labelSmall) }
                    )
                }
                items(cashiers) { name ->
                    FilterChip(
                        selected = cashierFilter == name,
                        onClick = { cashierFilter = name },
                        label = { Text(name, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))

        if (actionMessage.isNotBlank()) {
            Text(
                actionMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(4.dp))
        }
        }
        when {
            loadError.isNotBlank() -> Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Text(loadError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }
            !loaded -> Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(8.dp))
                    Text("Memuat transaksi...", style = MaterialTheme.typography.bodySmall)
                }
            }
            filtered.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Text(
                    if (transactions.isEmpty()) "Belum ada transaksi tersimpan."
                    else "Tidak ada transaksi yang cocok dengan filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            adaptive.twoPane -> Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Column(modifier = Modifier.weight(0.5f).fillMaxHeight()) {
                    Text("Daftar Transaksi", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    TransactionList(
                        transactions = filtered,
                        itemsByTx = itemsByTx,
                        selectedId = selectedId,
                        onSelect = { selectedId = it }
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(0.5f).fillMaxHeight()) {
                    Text("Detail Transaksi", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    if (selectedTx == null) {
                        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                            Text(
                                "Pilih transaksi untuk melihat detail.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Box(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                            if (detailError.isNotBlank()) {
                                Text(
                                    detailError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            TransactionDetail(
                                tx = selectedTx,
                                items = selectedItems,
                                store = store,
                                isOwner = isOwner,
                                actionError = actionError,
                                isCancelling = isCancelling,
                                onPrint = { reprint(selectedTx) },
                                onShare = { shareReceipt(selectedTx, selectedItems) },
                                onCancel = { cancelReason = ""; actionError = ""; showCancelDialog = true }
                            )
                        }
                    }
                }
            }
            else -> {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    TransactionList(
                        transactions = filtered,
                        itemsByTx = itemsByTx,
                        selectedId = selectedId,
                        onSelect = { selectedId = it }
                    )
                }
                if (selectedTx != null && !showCancelDialog) {
                    ModalBottomSheet(
                        onDismissRequest = { selectedId = null; detailError = "" },
                        sheetState = detailSheetState
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp)
                                .padding(bottom = 24.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Detail Transaksi",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { selectedId = null; detailError = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                                }
                            }
                            if (detailError.isNotBlank()) {
                                Text(
                                    detailError,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(6.dp))
                            }
                            TransactionDetail(
                                tx = selectedTx,
                                items = selectedItems,
                                store = store,
                                isOwner = isOwner,
                                actionError = actionError,
                                isCancelling = isCancelling,
                                onPrint = { reprint(selectedTx) },
                                onShare = { shareReceipt(selectedTx, selectedItems) },
                                onCancel = { cancelReason = ""; actionError = ""; showCancelDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    val txToCancel = selectedTx
    if (showCancelDialog && txToCancel != null && isOwner && txToCancel.status == "COMPLETED") {
        AlertDialog(
            onDismissRequest = { if (!isCancelling) { showCancelDialog = false; cancelReason = "" } },
            title = { Text("Batalkan Transaksi") },
            text = {
                Column {
                    Text(
                        "Transaksi ${txToCancel.transactionNo} akan dibatalkan. Stok dan piutang akan dikembalikan.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = cancelReason,
                        onValueChange = { cancelReason = it },
                        label = { Text("Alasan pembatalan (wajib)") },
                        minLines = 3,
                        enabled = !isCancelling,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (actionError.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(actionError, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    if (isCancelling) {
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { cancelSelected(txToCancel) },
                    enabled = cancelReason.isNotBlank() && !isCancelling,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text(if (isCancelling) "Memproses..." else "Batalkan") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false; cancelReason = "" }, enabled = !isCancelling) {
                    Text("Tidak")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionList(
    transactions: List<Transaction>,
    itemsByTx: Map<Int, List<TransactionItem>>,
    selectedId: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier.fillMaxWidth()) {
        items(transactions, key = { it.id }) { tx ->
            val isSelected = selectedId == tx.id
            GlassCard(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    .clickable { onSelect(tx.id) }
            ) {
                Column(Modifier.padding(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            tx.transactionNo,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        StatusBadge(tx.status)
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        formatDate(tx.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${paymentLabel(tx.paymentMethod)} • ${tx.cashierName?.takeIf { it.isNotBlank() } ?: "-"}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            formatRp(tx.total),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (!tx.customerName.isNullOrBlank()) {
                        Text(
                            "Pelanggan: ${tx.customerName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val itemCount = itemsByTx[tx.id]?.size ?: 0
                    if (itemCount > 0) {
                        Text("$itemCount item", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun TransactionDetail(
    tx: Transaction,
    items: List<TransactionItem>,
    store: Store?,
    isOwner: Boolean,
    actionError: String,
    isCancelling: Boolean,
    onPrint: () -> Unit,
    onShare: () -> Unit,
    onCancel: () -> Unit
) {
    var receiptExpanded by remember(tx.id) { mutableStateOf(false) }
    // Tidak menambahkan verticalScroll di sini: pemanggil yang mengatur area scroll.
    // Nested verticalScroll di dalam dialog/sheet memicu crash pada beberapa perangkat.
    Column(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tx.transactionNo,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            StatusBadge(tx.status)
        }
        Text(
            formatDate(tx.createdAt),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        Text("Item (${items.size})", style = MaterialTheme.typography.labelLarge)
        if (items.isEmpty()) {
            Text(
                "Item transaksi tidak tersedia.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            items.forEach { item ->
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(item.productName, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${formatQty(item.qty)} ${item.unit} x ${formatRp(item.price)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.discount > 0) {
                            Text(
                                "Diskon -${formatRp(item.discount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                    Text(formatRp(item.total), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 8.dp))

        SummaryRow("Subtotal", formatRp(tx.subtotal))
        if (tx.discount > 0) SummaryRow("Diskon", "-${formatRp(tx.discount)}")
        if (tx.tax > 0) SummaryRow("Pajak", formatRp(tx.tax))
        SummaryRow("TOTAL", formatRp(tx.total), emphasized = true)
        Spacer(Modifier.height(6.dp))
        SummaryRow("Metode", paymentLabel(tx.paymentMethod))
        SummaryRow("Uang diterima", formatRp(tx.cashTendered))
        SummaryRow("Kembalian", formatRp(tx.change))
        SummaryRow("Pelanggan", tx.customerName?.takeIf { it.isNotBlank() } ?: "-")
        SummaryRow("Kasir", tx.cashierName?.takeIf { it.isNotBlank() } ?: "-")

        if (tx.status == "CANCELLED") {
            Spacer(Modifier.height(6.dp))
            Text(
                "Alasan pembatalan: ${tx.cancelReason?.takeIf { it.isNotBlank() } ?: "-"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            tx.cancelledAt?.let {
                Text(
                    "Dibatalkan: ${formatDate(it)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionError.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(actionError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(10.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = onPrint, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Print, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Cetak Ulang", style = MaterialTheme.typography.labelSmall)
            }
            OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                Icon(Icons.Default.Share, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Bagikan Nota", style = MaterialTheme.typography.labelSmall)
            }
        }
        TextButton(onClick = { receiptExpanded = !receiptExpanded }, modifier = Modifier.fillMaxWidth()) {
            Text(if (receiptExpanded) "Sembunyikan Pratinjau Nota" else "Lihat Pratinjau Nota")
        }
        if (receiptExpanded) {
            ReceiptPreview(store = store, tx = tx, items = items)
            Spacer(Modifier.height(6.dp))
        }
        if (isOwner && tx.status == "COMPLETED") {
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onCancel,
                enabled = !isCancelling,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isCancelling) "Membatalkan..." else "Batalkan Transaksi")
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, emphasized: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodySmall
        )
        Text(
            value,
            style = if (emphasized) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (emphasized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 8.dp)
        )
    }
}

@Composable
private fun StatusBadge(status: String) {
    val cancelled = status == "CANCELLED"
    val (container, content) = if (cancelled) {
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.small) {
        Text(
            if (cancelled) "DIBATALKAN" else "SELESAI",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

private fun paymentLabel(method: String): String = when (method) {
    "CASH" -> "Tunai"
    "QRIS" -> "QRIS"
    "TRANSFER" -> "Transfer"
    "BON" -> "Bon / Hutang"
    else -> method
}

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
