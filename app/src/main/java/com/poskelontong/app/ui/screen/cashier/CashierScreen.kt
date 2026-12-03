package com.poskelontong.app.ui.screen.cashier

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.data.UserRole
import com.poskelontong.app.data.local.entity.Customer
import com.poskelontong.app.data.local.entity.Product
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.local.entity.TransactionItem
import com.poskelontong.app.data.repository.CheckoutLine
import com.poskelontong.app.data.repository.CheckoutRequest
import com.poskelontong.app.data.repository.CheckoutResult
import com.poskelontong.app.data.repository.PosResult
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.CheckoutViewModel
import com.poskelontong.app.ui.components.ExpandableSearchField
import com.poskelontong.app.ui.components.ReceiptPreview
import com.poskelontong.app.ui.nav.NavRoute
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.KasirStatus
import com.poskelontong.app.ui.util.DecimalKeyboard
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.ReceiptUtil
import com.poskelontong.app.ui.util.RupiahVisualTransformation
import com.poskelontong.app.ui.util.formatQty
import com.poskelontong.app.ui.util.formatRp
import com.poskelontong.app.ui.util.formatRupiahInput
import com.poskelontong.app.ui.util.parseRupiah
import com.poskelontong.app.ui.util.rememberAdaptiveLayout
import kotlinx.coroutines.launch

data class CartItem(
    val product: Product,
    val qty: Double = 1.0,
    val discount: Long = 0,
    val unit: String = "pcs"
)

/** Saran nominal uang diterima: pembulatan ke atas ke pecahan umum (maks. 4, tanpa duplikat). */
private fun cashSuggestions(total: Long): List<Long> {
    if (total <= 0) return emptyList()
    return listOf(1000L, 5000L, 10000L, 20000L, 50000L, 100000L)
        .map { step -> ((total + step - 1) / step) * step }
        .filter { it > total }
        .distinct()
        .take(4)
}
private val paymentMethods = listOf(
    "CASH" to "Tunai", "QRIS" to "QRIS", "TRANSFER" to "Transfer", "BON" to "BON / Hutang"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashierScreen(navController: NavHostController, vm: CheckoutViewModel) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val repo = remember { AppModule.pos(context) }
    val settings = remember { AppModule.settings(context) }
    val session = remember { AppModule.session(context) }
    val storeRepo = remember { AppModule.store(context) }
    val scope = rememberCoroutineScope()

    val products by remember(repo) { repo.getProducts() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val customers by remember(repo) { repo.getCustomers() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val role by session.role.collectAsStateWithLifecycle()

    val adaptive = rememberAdaptiveLayout()
    var search by vm::search
    var selectedTab by vm::selectedTab
    var category by vm::selectedCategory

    var method by remember { mutableStateOf("CASH") }
    var discountInput by vm::discountInput
    var tenderedInput by vm::tenderedInput
    var transferBank by remember { mutableStateOf("") }
    var transferRef by remember { mutableStateOf("") }
    var customerExpanded by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var isProcessing by remember { mutableStateOf(false) }

    var success by remember { mutableStateOf<CheckoutResult?>(null) }
    var storeInfo by remember { mutableStateOf<Store?>(null) }
    var showBonConfirm by remember { mutableStateOf(false) }
    // Metode non-tunai (TRANSFER/QRIS): transaksi baru disimpan setelah kasir menekan "Pembayaran Sukses".
    var nonCashConfirm by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { storeInfo = storeRepo.getStore() }

    // Jika ada transaksi pending dari ViewModel (mis. setelah kembali dari layar lain), tampilkan review.
    val pending = vm.pendingTransaction
    LaunchedEffect(pending) {
        if (pending != null && success == null) success = pending
    }

    val categories = remember(products) {
        listOf("Semua") + products.mapNotNull { it.category?.takeIf { c -> c.isNotBlank() } }.distinct().sorted()
    }
    val filtered = remember(products, search, category) {
        val q = search.trim()
        products.filter { p ->
            val matchText = q.isEmpty() || p.name.contains(q, true) || (p.barcode?.contains(q, true) == true)
            val matchCategory = category.isBlank() || category == "Semua" || p.category == category
            matchText && matchCategory
        }
    }

    val rawSubtotal = vm.cart.sumOf { (it.product.sellPrice * it.qty).toLong() }
    val discountVal = remember(discountInput, rawSubtotal) {
        val trimmed = discountInput.trim()
        val value = if (trimmed.endsWith("%")) {
            val pct = trimmed.removeSuffix("%").filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 0.0
            (rawSubtotal * (pct / 100.0)).toLong()
        } else parseRupiah(trimmed)
        value.coerceIn(0L, rawSubtotal)
    }
    val total = (rawSubtotal - discountVal).coerceAtLeast(0L)
    val tendered = parseRupiah(tenderedInput).takeIf { it > 0 } ?: total
    val change = (tendered - total).coerceAtLeast(0L)
    val selectedCustomer: Customer? = customers.firstOrNull { it.id == vm.customerId }

    fun doCheckout(chosenMethod: String) {
        if (pending != null) { errorMessage = "Transaksi ini belum diselesaikan. Selesaikan dulu lewat menu Review."; return }
        if (vm.cart.isEmpty()) { errorMessage = "Keranjang masih kosong."; return }
        if (chosenMethod == "CASH" && tendered < total) {
            errorMessage = "Uang diterima kurang dari total (${formatRp(total)})."; return
        }
        if (chosenMethod == "BON" && selectedCustomer == null) {
            errorMessage = "Pilih pelanggan untuk transaksi BON."; return
        }
        errorMessage = ""
        isProcessing = true
        scope.launch {
            val result = repo.checkout(
                CheckoutRequest(
                    lines = vm.cart.map { CheckoutLine(it.product.id, it.qty, it.discount) },
                    paymentMethod = chosenMethod,
                    discount = discountVal,
                    cashTendered = if (chosenMethod == "CASH") tendered else total,
                    customerId = if (chosenMethod == "BON") selectedCustomer?.id else null,
                    transferBank = transferBank.takeIf { it.isNotBlank() },
                    transferRef = transferRef.takeIf { it.isNotBlank() },
                    cashierName = session.cashierName.value ?: role?.name
                )
            )
            isProcessing = false
            when (result) {
                is PosResult.Success -> {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    storeInfo = storeRepo.getStore()
                    // Simpan transaksi pending ke ViewModel, jangan clear keranjang dulu.
                    vm.stageTransaction(result.data)
                    success = result.data
                    transferBank = ""
                    transferRef = ""
                }
                is PosResult.Error -> errorMessage = result.message
            }
        }
    }

    val catalogPanel: @Composable () -> Unit = {
        CatalogPanel(
            search = search,
            onSearch = { search = it },
            categories = categories,
            category = category,
            onCategory = { category = it },
            filtered = filtered,
            onAdd = { vm.add(it) },
            cartCount = vm.cart.size,
            onOpenCart = if (adaptive.twoPane) null else { { selectedTab = 1 } },
            compact = adaptive.isCompact
        )
    }

    val cartPanel: @Composable () -> Unit = {
        CartPanel(
            cart = vm.cart,
            onQtyChange = { item, qty -> vm.setQty(item.product.id, qty) },
            onRemove = { vm.remove(it) },
            discountInput = discountInput,
            onDiscount = { raw ->
                discountInput = when {
                    raw.isEmpty() -> ""
                    raw.trim().endsWith("%") -> raw.filter { it.isDigit() || it == '%' }
                    else -> raw.filter { it.isDigit() }.trimStart('0')
                }
            },
            rawSubtotal = rawSubtotal,
            discountVal = discountVal,
            total = total,
            tenderedInput = tenderedInput,
            onTendered = { raw -> tenderedInput = raw.filter { it.isDigit() }.trimStart('0') },
            onQuickCash = { tenderedInput = it.toString() },
            onPas = { tenderedInput = total.toString() },
            method = method,
            onMethod = { method = it },
            enabledMethods = paymentMethods.filter { (code, _) ->
                when (code) {
                    "CASH" -> settings.cashEnabled
                    "QRIS" -> settings.qrisEnabled
                    "TRANSFER" -> settings.transferEnabled
                    else -> true
                }
            },
            customers = customers,
            selectedCustomer = selectedCustomer,
            onCustomer = { vm.customerId = it },
            customerExpanded = customerExpanded,
            onCustomerExpanded = { customerExpanded = it },
            transferBank = transferBank,
            onTransferBank = { transferBank = it },
            transferRef = transferRef,
            onTransferRef = { transferRef = it },
            change = change,
            onCheckout = { code ->
                when {
                    vm.cart.isEmpty() -> errorMessage = "Keranjang masih kosong."
                    code == "BON" -> showBonConfirm = true
                    code == "TRANSFER" || code == "QRIS" -> { errorMessage = ""; nonCashConfirm = code }
                    else -> doCheckout(code)
                }
            },
            isProcessing = isProcessing,
            compact = adaptive.isCompact
        )
    }

    Column(modifier = Modifier.fillMaxSize().imePadding().padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Kasir / Transaksi", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (pending != null) {
                TextButton(onClick = { success = pending }) { Text("Review") }
            }
            Text(
                if (role == UserRole.OWNER) "Owner" else "Kasir",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = {
                session.logout()
                navController.navigate(NavRoute.pin) { popUpTo(NavRoute.dashboard) { inclusive = true } }
            }) { Text("Kunci") }
        }

        if (errorMessage.isNotBlank()) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
        }

        if (adaptive.twoPane) {
            Row(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(0.58f).padding(end = 6.dp)) { catalogPanel() }
                Column(modifier = Modifier.weight(0.42f).padding(start = 6.dp)) { cartPanel() }
            }
        } else {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Katalog (${filtered.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Keranjang (${vm.cart.size})") })
            }
            Spacer(Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxSize()) {
                if (selectedTab == 0) catalogPanel() else cartPanel()
            }
        }
    }

    success?.let { result ->
        val tx = result.transaction
        val cols = ReceiptUtil.colsFor(settings.paperSize.value)
        val receiptText = ReceiptUtil.buildReceiptText(storeInfo ?: Store(), tx, result.items, cols)
        AlertDialog(
            onDismissRequest = {
                // Jangan hapus pendingTransaksi saat dialog ditutup; biarkan pengguna kembali ke review.
                success = null
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, null, tint = KasirStatus.success)
                    Spacer(Modifier.width(8.dp))
                    Text("Review Transaksi")
                }
            },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("No: ${tx.transactionNo}")
                    Text("Metode: ${tx.paymentMethod}")
                    Text("Total: ${formatRp(tx.total)}")
                    if (tx.paymentMethod == "CASH") {
                        Text("Diterima: ${formatRp(tx.cashTendered)}")
                        Text("Kembalian: ${formatRp(tx.change)}")
                    }
                    if (tx.paymentMethod == "BON") Text("Pelanggan: ${tx.customerName ?: "-"}")
                    Spacer(Modifier.height(8.dp))
                    Text("Preview Nota (${settings.paperSize.value})", style = MaterialTheme.typography.labelMedium)
                    Spacer(Modifier.height(6.dp))
                    ReceiptPreview(store = storeInfo, tx = tx, items = result.items)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = {
                        val file = ReceiptUtil.renderPng(context, receiptText, cols, storeInfo?.logoPath)
                        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_TEXT, "Nota ${tx.transactionNo}")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Bagikan nota"))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.ShoppingCart, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Bagikan Nota (PNG)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    // Finalisasi: simpan id transaksi untuk dicetak, bersihkan keranjang & pending, lalu buka printer.
                    navController.currentBackStackEntry?.savedStateHandle?.set("print_tx_id", tx.id)
                    vm.clear()
                    vm.clearPendingTransaction()
                    success = null
                    navController.navigate("printer")
                }) {
                    Icon(Icons.Default.Print, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Selesai & Cetak Struk")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    // Kembali: tutup review, data transaksi pending tetap tersimpan di ViewModel.
                    selectedTab = 1
                    success = null
                }) { Text("Kembali ke Keranjang") }
            }
        )
    }

    nonCashConfirm?.let { code ->
        val qrisPath = storeInfo?.qrisImagePath
        AlertDialog(
            onDismissRequest = { if (!isProcessing) nonCashConfirm = null },
            title = { Text(if (code == "QRIS") "Pembayaran QRIS" else "Pembayaran Transfer") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("Total: ${formatRp(total)}", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    if (code == "QRIS" && !qrisPath.isNullOrBlank() && java.io.File(qrisPath).exists()) {
                        AsyncImage(
                            model = java.io.File(qrisPath),
                            contentDescription = "QRIS",
                            modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    Text(
                        "Pastikan dana sudah masuk, lalu tekan \"Pembayaran Sukses\". Struk baru dibuat setelah itu.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { nonCashConfirm = null; doCheckout(code) },
                    enabled = !isProcessing
                ) { Text("Pembayaran Sukses") }
            },
            dismissButton = { TextButton(onClick = { nonCashConfirm = null }, enabled = !isProcessing) { Text("Batal") } }
        )
    }

    if (showBonConfirm) {
        AlertDialog(
            onDismissRequest = { showBonConfirm = false },
            title = { Text("Buat transaksi BON?") },
            text = { Text("Transaksi akan disimpan dan menambah hutang ${selectedCustomer?.name ?: "pelanggan"} sebesar ${formatRp(total)}.") },
            confirmButton = { Button(onClick = { showBonConfirm = false; doCheckout("BON") }) { Text("Ya, Buat BON") } },
            dismissButton = { TextButton(onClick = { showBonConfirm = false }) { Text("Batal") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CatalogPanel(
    search: String,
    onSearch: (String) -> Unit,
    categories: List<String>,
    category: String,
    onCategory: (String) -> Unit,
    filtered: List<Product>,
    onAdd: (Product) -> Unit,
    cartCount: Int,
    onOpenCart: (() -> Unit)?,
    compact: Boolean
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ExpandableSearchField(
            query = search,
            onQueryChange = onSearch,
            placeholder = "Cari produk atau barcode...",
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(categories, key = { it }) { cat ->
                FilterChip(
                    selected = (category.ifBlank { "Semua" }) == cat,
                    onClick = { onCategory(cat) },
                    label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
        Spacer(Modifier.height(6.dp))

        if (filtered.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                Text(
                    if (search.isNotBlank()) "Produk/barcode \"$search\" tidak ditemukan" else "Belum ada produk",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(if (compact) 120.dp else 140.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(filtered, key = { it.id }) { p ->
                    GlassCard(
                        modifier = Modifier.padding(4.dp).clickable { onAdd(p) }
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            if (p.photoPath != null) {
                                AsyncImage(
                                    model = p.photoPath,
                                    contentDescription = p.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(70.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                            }
                            Text(p.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(formatRp(p.sellPrice), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text(
                                "Stok: ${formatQty(p.stock.toDouble())} ${p.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (p.stock <= p.minStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        if (onOpenCart != null && cartCount > 0) {
            Spacer(Modifier.height(6.dp))
            Button(onClick = onOpenCart, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.ShoppingCart, null)
                Spacer(Modifier.width(8.dp))
                Text("Lihat Keranjang ($cartCount item)")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CartPanel(
    cart: List<CartItem>,
    onQtyChange: (CartItem, Double) -> Unit,
    onRemove: (CartItem) -> Unit,
    discountInput: String,
    onDiscount: (String) -> Unit,
    rawSubtotal: Long,
    discountVal: Long,
    total: Long,
    tenderedInput: String,
    onTendered: (String) -> Unit,
    onQuickCash: (Long) -> Unit,
    onPas: () -> Unit,
    method: String,
    onMethod: (String) -> Unit,
    enabledMethods: List<Pair<String, String>>,
    customers: List<Customer>,
    selectedCustomer: Customer?,
    onCustomer: (Int?) -> Unit,
    customerExpanded: Boolean,
    onCustomerExpanded: (Boolean) -> Unit,
    transferBank: String,
    onTransferBank: (String) -> Unit,
    transferRef: String,
    onTransferRef: (String) -> Unit,
    change: Long,
    onCheckout: (String) -> Unit,
    isProcessing: Boolean,
    compact: Boolean
) {
    Column(modifier = Modifier.fillMaxSize()) {
      Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("Keranjang (${cart.size})", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        if (cart.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), Alignment.Center) {
                Text("Keranjang kosong", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            cart.forEach { item ->
                androidx.compose.runtime.key(item.product.id) {
                    CartRow(item, { onQtyChange(item, it) }, { onRemove(item) }, compact)
                }
            }
        }

        Text("Metode Pembayaran", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            enabledMethods.forEach { (code, label) ->
                Button(
                    onClick = { onMethod(code) },
                    modifier = Modifier.weight(1f),
                    colors = if (method == code) ButtonDefaults.buttonColors() else ButtonDefaults.outlinedButtonColors(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp)
                ) { Text(label, style = MaterialTheme.typography.labelSmall) }
            }
        }
        Spacer(Modifier.height(4.dp))
        OutlinedTextField(
            value = discountInput, onValueChange = onDiscount,
            label = { Text("Diskon (nominal atau 10%)") },
            singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))

        if (method == "BON") {
            ExposedDropdownMenuBox(expanded = customerExpanded, onExpandedChange = onCustomerExpanded) {
                OutlinedTextField(
                    value = selectedCustomer?.name ?: "Pilih pelanggan",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Pelanggan BON") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(customerExpanded) },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )
                ExposedDropdownMenu(expanded = customerExpanded, onDismissRequest = { onCustomerExpanded(false) }) {
                    customers.forEach { c ->
                        DropdownMenuItem(
                            text = { Text("${c.name} — hutang ${formatRp(c.debt)}") },
                            onClick = { onCustomer(c.id); onCustomerExpanded(false) }
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }
        if (method == "TRANSFER") {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(value = transferBank, onValueChange = onTransferBank, label = { Text("Bank") }, modifier = Modifier.weight(1f), singleLine = true)
                OutlinedTextField(value = transferRef, onValueChange = onTransferRef, label = { Text("No. Ref") }, modifier = Modifier.weight(1f), singleLine = true)
            }
            Spacer(Modifier.height(4.dp))
        }
        if (method == "QRIS") {
            Text("Tampilkan QRIS statis toko kepada pelanggan. Pembayaran diverifikasi manual oleh kasir.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
        }

        if (method == "CASH") {
            val tenderedValue = parseRupiah(tenderedInput).takeIf { it > 0 } ?: total
            GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "UANG DITERIMA",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        formatRp(tenderedValue),
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = tenderedInput, onValueChange = onTendered,
                        label = { Text("Nominal (Rp)") }, singleLine = true,
                        keyboardOptions = NumericKeyboard, visualTransformation = RupiahVisualTransformation,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = onPas) { Text("Uang Pas") }
                        cashSuggestions(total).forEach { amount ->
                            OutlinedButton(onClick = { onQuickCash(amount) }) {
                                Text(formatRp(amount), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Kembalian", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                formatRp(change),
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

      }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
            Text(formatRp(rawSubtotal), style = MaterialTheme.typography.bodyMedium)
        }
        if (discountVal > 0) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Diskon", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                Text("-${formatRp(discountVal)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TOTAL", style = MaterialTheme.typography.headlineSmall)
            Text(
                formatRp(total),
                style = MaterialTheme.typography.headlineSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(6.dp))

        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { onCheckout(method) },
            enabled = cart.isNotEmpty() && !isProcessing,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(if (isProcessing) "Memproses..." else "Bayar ${formatRp(total)}")
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CartRow(item: CartItem, onQtyChange: (Double) -> Unit, onRemove: () -> Unit, compact: Boolean = false) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    var qtyText by remember { mutableStateOf(formatQty(item.qty)) }
    LaunchedEffect(item.qty) {
        val normalized = formatQty(item.qty)
        if (qtyText != normalized) qtyText = normalized
    }
    val qtyField: @Composable (Modifier) -> Unit = { modifier ->
        OutlinedTextField(
            value = qtyText,
            onValueChange = { raw ->
                val cleaned = raw.filter { it.isDigit() || it == '.' }
                qtyText = cleaned
                val parsed = cleaned.toDoubleOrNull()
                if (!cleaned.endsWith(".") && parsed != null && parsed > 0.0) onQtyChange(parsed)
            },
            singleLine = true, keyboardOptions = DecimalKeyboard,
            modifier = modifier
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusEvent {
                    if (it.isFocused) scope.launch {
                        kotlinx.coroutines.delay(350) // tunggu keyboard muncul & layout selesai
                        bringIntoViewRequester.bringIntoView()
                    }
                },
            textStyle = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        )
    }
    if (compact) {
        Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(item.product.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatRp(item.product.sellPrice), style = MaterialTheme.typography.bodySmall)
                }
                IconButton(onClick = onRemove) { Icon(Icons.Default.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Hapus") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onQtyChange(item.qty - 1.0) }) { Icon(Icons.Default.Close, contentDescription = "Kurang") }
                qtyField(Modifier.width(90.dp))
                IconButton(onClick = { onQtyChange(item.qty + 1.0) }) { Icon(Icons.Default.Add, contentDescription = "Tambah") }
            }
        }
    } else {
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.product.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatRp(item.product.sellPrice), style = MaterialTheme.typography.bodySmall)
            }
            IconButton(onClick = { onQtyChange(item.qty - 1.0) }) { Icon(Icons.Default.Close, contentDescription = "Kurang") }
            qtyField(Modifier.width(72.dp))
            IconButton(onClick = { onQtyChange(item.qty + 1.0) }) { Icon(Icons.Default.Add, contentDescription = "Tambah") }
            IconButton(onClick = onRemove) { Icon(Icons.Default.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Hapus") }
        }
    }
}
