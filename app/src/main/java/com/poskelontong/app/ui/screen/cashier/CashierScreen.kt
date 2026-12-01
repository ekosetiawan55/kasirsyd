package com.poskelontong.app.ui.screen.cashier

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.data.local.entity.Product
import com.poskelontong.app.data.local.entity.StockMovement
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.local.entity.TransactionItem
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.data.repository.StoreRepository
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.util.ReceiptUtil
import com.poskelontong.app.ui.util.formatRupiahInput
import com.poskelontong.app.ui.util.parseRupiah
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.DecimalKeyboard
import com.poskelontong.app.ui.util.RupiahVisualTransformation
import com.poskelontong.app.ui.util.rememberWindowWidth
import com.poskelontong.app.ui.util.isCompact
import com.poskelontong.app.ui.util.supportsTwoPane
import kotlinx.coroutines.launch
import kotlin.math.roundToLong
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CartItem(
    val product: Product,
    val qty: Double = 1.0,
    val discount: Long = 0,
    val unit: String = "pcs"
)

@Composable
fun CashierScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { PosRepository(context) }
    val storeRepo = remember { StoreRepository(context) }
    val scope = rememberCoroutineScope()
    val products by repo.getProducts().collectAsState(initial = emptyList())
    val windowWidth = rememberWindowWidth()

    var search by remember { mutableStateOf("") }
    val cart = remember { mutableStateListOf<CartItem>() }
    var discountInput by remember { mutableStateOf("") }
    var cashTenderedInput by remember { mutableStateOf("") }
    // Tab aktif untuk mode HP (compact): 0 = Katalog, 1 = Keranjang
    var selectedTab by remember { mutableStateOf(0) }

    // Dialog status
    var successDialogTx by remember { mutableStateOf<Transaction?>(null) }
    var successDialogItems by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }
    var storeInfo by remember { mutableStateOf<Store?>(null) }
    // Konfirmasi checkout BON / Hutang
    var bonConfirm by remember { mutableStateOf(false) }

    val filtered = products.filter {
        search.isEmpty() ||
            it.name.contains(search, ignoreCase = true) ||
            (it.barcode?.contains(search, ignoreCase = true) == true)
    }

    val rawSubtotal = cart.sumOf { (it.product.sellPrice * it.qty).toLong() }
    val discountVal = remember(discountInput, rawSubtotal) {
        val trimmed = discountInput.trim()
        if (trimmed.endsWith("%")) {
            val pct = trimmed.removeSuffix("%").filter { it.isDigit() || it == '.' }.toDoubleOrNull() ?: 0.0
            (rawSubtotal * (pct / 100.0)).toLong()
        } else {
            parseRupiah(trimmed)
        }.coerceIn(0L, rawSubtotal)
    }

    val total = (rawSubtotal - discountVal).coerceAtLeast(0L)
    val tendered = parseRupiah(cashTenderedInput).takeIf { it > 0 } ?: total
    val change = (tendered - total).coerceAtLeast(0L)

    // Aksi checkout (dipakai tombol Tunai/QRIS/Transfer/BON)
    fun checkout(method: String, tender: Long, chg: Long) {
        scope.launch {
            storeInfo = storeRepo.getStore()
            performCheckout(
                repo = repo,
                cart = cart,
                rawSubtotal = rawSubtotal,
                discount = discountVal,
                total = total,
                tendered = tender,
                change = chg,
                method = method,
                onSuccess = { tx, items ->
                    successDialogTx = tx
                    successDialogItems = items
                    cart.clear()
                    discountInput = ""
                    cashTenderedInput = ""
                }
            )
        }
    }

    val catalogPanel: @Composable () -> Unit = {
        CatalogPanel(
            search = search,
            onSearch = { search = it },
            filtered = filtered,
            onAdd = { addToCart(cart, it) },
            cartCount = cart.size,
            onOpenCart = if (windowWidth.supportsTwoPane) null else { { selectedTab = 1 } }
        )
    }

    val cartPanel: @Composable () -> Unit = {
        CartPanel(
            cart = cart,
            onQtyChange = { item, newQty -> updateCartQty(cart, item, newQty) },
            onRemove = { cart.remove(it) },
            discountInput = discountInput,
            onDiscount = { raw ->
                discountInput = when {
                    raw.isEmpty() -> ""
                    raw.trim().endsWith("%") -> raw.filter { it.isDigit() || it == '%' }
                    else -> formatRupiahInput(raw)
                }
            },
            rawSubtotal = rawSubtotal,
            discountVal = discountVal,
            total = total,
            cashTenderedInput = cashTenderedInput,
            onCashTendered = { raw -> cashTenderedInput = raw.filter { it.isDigit() }.trimStart('0') },
            onQuickCash = { cashTenderedInput = it.toString() },
            onPas = { cashTenderedInput = total.toString() },
            onCheckout = { method ->
                if (method == "BON") bonConfirm = true
                else checkout(method, if (method == "CASH") tendered else total, if (method == "CASH") change else 0L)
            },
            isCompact = windowWidth.isCompact
        )
    }

    Column(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        // Top navigation bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text("Kasir / Transaksi", style = MaterialTheme.typography.titleLarge)
        }

        if (windowWidth.supportsTwoPane) {
            // Tablet / layar lebar: 2 panel berdampingan
            Row(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.weight(0.6f).padding(end = 8.dp)) { catalogPanel() }
                Column(modifier = Modifier.weight(0.4f).padding(start = 8.dp)) { cartPanel() }
            }
        } else {
            // HP / layar sempit: Tab Katalog | Keranjang
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Katalog (${filtered.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Keranjang (${cart.size})") }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxSize()) {
                when (selectedTab) {
                    0 -> catalogPanel()
                    1 -> cartPanel()
                }
            }
        }
    }

    // Success Checkout Dialog
    successDialogTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { successDialogTx = null },
            title = { Text("Transaksi Berhasil!") },
            text = {
                Column {
                    Text("No: ${tx.transactionNo}")
                    Text("Metode: ${tx.paymentMethod}")
                    Text("Total: ${formatRp(tx.total)}")
                    if (tx.paymentMethod == "CASH") {
                        Text("Diterima: ${formatRp(tx.cashTendered)}")
                        Text("Kembalian: ${formatRp(tx.change)}")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = {
                        val text = ReceiptUtil.buildReceiptText(
                            storeInfo ?: com.poskelontong.app.data.local.entity.Store(),
                            tx,
                            successDialogItems
                        )
                        val file = ReceiptUtil.renderPng(context, text)
                        val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            putExtra(Intent.EXTRA_TEXT, "Nota transaksi ${tx.transactionNo}")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "Bagikan nota ke WhatsApp"))
                    }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Bagikan Nota (PNG) ke WhatsApp")
                    }
                }
            },
            confirmButton = {
                Button(onClick = { successDialogTx = null }) {
                    Text("Selesai")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    navController.navigate("printer")
                }) {
                    Icon(Icons.Default.Print, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Cetak Struk")
                }
            }
        )
    }

    // Konfirmasi checkout BON / Hutang
    if (bonConfirm) {
        AlertDialog(
            onDismissRequest = { bonConfirm = false },
            title = { Text("Checkout BON / Hutang?") },
            text = {
                Column {
                    Text("Transaksi ini akan dicatat sebagai BON dan menambah hutang pelanggan.")
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Pastikan keranjang dan data sudah sesuai sebelum melanjutkan.", style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    bonConfirm = false
                    checkout("BON", total, 0L)
                }) { Text("Ya, Buat BON") }
            },
            dismissButton = {
                OutlinedButton(onClick = { bonConfirm = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun CatalogPanel(
    search: String,
    onSearch: (String) -> Unit,
    filtered: List<Product>,
    onAdd: (Product) -> Unit,
    cartCount: Int = 0,
    onOpenCart: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = onSearch,
            label = { Text("Cari produk atau barcode...") },
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Search, null) },
            trailingIcon = {
                if (search.isNotEmpty()) {
                    IconButton(onClick = { onSearch("") }) {
                        Icon(Icons.Default.Close, null)
                    }
                }
            },
            singleLine = true
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                val msg = if (search.isNotBlank()) "Produk/barcode \"$search\" tidak ditemukan" else "Tidak ada produk"
                Text(msg, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(130.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(filtered, key = { it.id }) { p ->
                    GlassCard(
                        modifier = Modifier
                            .padding(4.dp)
                            .clickable { onAdd(p) }
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                p.name,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                formatRp(p.sellPrice),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                "Stok: ${p.stock} ${p.unit}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (p.stock <= p.minStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (onOpenCart != null && cartCount > 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onOpenCart, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.ShoppingCart, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Lihat Keranjang ($cartCount item)")
            }
        }
    }
}

@Composable
private fun CartPanel(
    cart: SnapshotStateList<CartItem>,
    onQtyChange: (CartItem, Double) -> Unit,
    onRemove: (CartItem) -> Unit,
    discountInput: String,
    onDiscount: (String) -> Unit,
    rawSubtotal: Long,
    discountVal: Long,
    total: Long,
    cashTenderedInput: String,
    onCashTendered: (String) -> Unit,
    onQuickCash: (Long) -> Unit,
    onPas: () -> Unit,
    onCheckout: (String) -> Unit,
    isCompact: Boolean = false
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text("Keranjang Belanja (${cart.size})", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))

        if (cart.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(8.dp))
                    Text("Keranjang kosong", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(cart, key = { it.product.id }) { item ->
                    CartRow(
                        item = item,
                        onQtyChange = { newQty -> onQtyChange(item, newQty) },
                        onRemove = { onRemove(item) },
                        isCompact = isCompact
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Input Diskon
        OutlinedTextField(
            value = discountInput,
            onValueChange = onDiscount,
            label = { Text("Diskon (misal: 10% atau  Rp 5.000)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(4.dp))

        // Pembayaran tunai — kartu agar lebih lega & jelas
        GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("Uang Diterima", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = cashTenderedInput,
                    onValueChange = onCashTendered,
                    label = { Text("Nominal (Rp)") },
                    placeholder = { Text("0") },
                    singleLine = true,
                    keyboardOptions = NumericKeyboard,
                    visualTransformation = RupiahVisualTransformation,
                    trailingIcon = {
                        if (cashTenderedInput.isNotEmpty()) {
                            IconButton(onClick = { onCashTendered("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickCashButtons.forEach { amount ->
                        OutlinedButton(
                            onClick = { onQuickCash(parseRupiah(cashTenderedInput) + amount) },
                            modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
                        ) {
                            Text("+${amount / 1000}k", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    OutlinedButton(
                        onClick = onPas,
                        modifier = Modifier.weight(1.2f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp)
                    ) {
                        Text("Pas", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kembalian", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        formatRp((parseRupiah(cashTenderedInput).takeIf { it > 0 } ?: total) - total),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Subtotal:", style = MaterialTheme.typography.bodyMedium)
            Text(formatRp(rawSubtotal), style = MaterialTheme.typography.bodyMedium)
        }
        if (discountVal > 0) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Diskon:", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                Text("-${formatRp(discountVal)}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TOTAL:", style = MaterialTheme.typography.headlineSmall)
            Text(
                formatRp(total),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Tombol uang cepat
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            quickCashButtons.forEach { amount ->
                OutlinedButton(
                    onClick = { onQuickCash(amount) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("${amount / 1000}k", style = MaterialTheme.typography.labelSmall)
                }
            }
            OutlinedButton(
                onClick = onPas,
                modifier = Modifier.weight(1.2f)
            ) {
                Text("Pas", style = MaterialTheme.typography.labelSmall)
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Tombol Pembayaran (baris 1)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Button(
                onClick = { onCheckout("CASH") },
                enabled = cart.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("Tunai") }

            Button(
                onClick = { onCheckout("QRIS") },
                enabled = cart.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("QRIS") }
        }

        // Tombol Pembayaran (baris 2)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Button(
                onClick = { onCheckout("TRANSFER") },
                enabled = cart.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("Transfer") }

            Button(
                onClick = { onCheckout("BON") },
                enabled = cart.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) { Text("BON / Hutang") }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CartRow(item: CartItem, onQtyChange: (Double) -> Unit, onRemove: () -> Unit, isCompact: Boolean = false) {
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()

    var qtyText by remember { mutableStateOf(if (item.qty % 1.0 == 0.0) item.qty.toInt().toString() else String.format(Locale.US, "%.1f", item.qty)) }
    // Sync qty dari tombol +/-; jangan pakai remember(item.qty) karena setiap
    // perubahan qty (termasuk dari ketikan manual) akan reset state field -> input hilang/ketutup.
    LaunchedEffect(item.qty) {
        val normalized = if (item.qty % 1.0 == 0.0) item.qty.toInt().toString() else String.format(Locale.US, "%.1f", item.qty)
        if (qtyText != normalized) qtyText = normalized
    }

    val qtyField: @Composable (Modifier) -> Unit = { modifier ->
        OutlinedTextField(
            value = qtyText,
            onValueChange = { raw ->
                val cleaned = raw.filter { it.isDigit() || it == '.' }
                qtyText = cleaned
                // Input manual: minimal qty 1, jangan sampai ke 0 (bisa hapus item dari keranjang).
                // Jangan push nilai sementara (mis. "2." / draft) ke keranjang, karena LaunchedEffect
                // sync akan men-reset field -> input manual tidak kenaikan / terlihat macet.
                val parsed = cleaned.toDoubleOrNull()
                if (!cleaned.endsWith(".") && parsed != null) {
                    parsed.takeIf { it > 0.0 }?.let { onQtyChange(it) }
                }
            },
            singleLine = true,
            keyboardOptions = DecimalKeyboard,
            modifier = modifier
                .bringIntoViewRequester(bringIntoViewRequester)
                .onFocusEvent { if (it.isFocused) scope.launch { bringIntoViewRequester.bringIntoView() } }
                .focusTarget(),
            textStyle = androidx.compose.ui.text.TextStyle(textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        )
    }

    if (isCompact) {
        // Smartphone: 2 baris agar field qty lebar & tidak ketutup/terjepit
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.product.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(formatRp(item.product.sellPrice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Hapus")
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                IconButton(onClick = { onQtyChange(item.qty - 1.0) }) {
                    Icon(Icons.Default.Close, contentDescription = "Kurang")
                }
                qtyField(Modifier.width(96.dp))
                IconButton(onClick = { onQtyChange(item.qty + 1.0) }) {
                    Icon(Icons.Default.Add, contentDescription = "Tambah")
                }
            }
        }
    } else {
        // Tablet/lebar: 1 baris
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(item.product.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(formatRp(item.product.sellPrice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = { onQtyChange(item.qty - 1.0) }) {
                Icon(Icons.Default.Close, contentDescription = "Kurang")
            }
            qtyField(Modifier.width(72.dp))
            IconButton(onClick = { onQtyChange(item.qty + 1.0) }) {
                Icon(Icons.Default.Add, contentDescription = "Tambah")
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Hapus")
            }
        }
    }
}

private val quickCashButtons = listOf(10000L, 20000L, 50000L, 100000L)

fun addToCart(cart: SnapshotStateList<CartItem>, p: Product) {
    val index = cart.indexOfFirst { it.product.id == p.id }
    if (index >= 0) {
        val existing = cart[index]
        cart[index] = existing.copy(qty = existing.qty + 1.0)
    } else {
        cart.add(CartItem(product = p, qty = 1.0, unit = p.unit))
    }
}

fun updateCartQty(cart: SnapshotStateList<CartItem>, item: CartItem, newQty: Double) {
    val index = cart.indexOfFirst { it.product.id == item.product.id }
    if (index >= 0) {
        if (newQty <= 0.0) {
            cart.removeAt(index)
        } else {
            // Bugfix: qty manual tidak boleh melebihi stok tersedia
            val maxQty = item.product.stock.toDouble().coerceAtLeast(1.0)
            cart[index] = cart[index].copy(qty = newQty.coerceIn(1.0, maxQty))
        }
    }
}

suspend fun performCheckout(
    repo: PosRepository,
    cart: List<CartItem>,
    rawSubtotal: Long,
    discount: Long,
    total: Long,
    tendered: Long,
    change: Long,
    method: String,
    onSuccess: (Transaction, List<TransactionItem>) -> Unit
) {
    if (cart.isEmpty()) return

    val timeStamp = SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault()).format(Date())
    val randomSuffix = (100..999).random()
    val txNo = "TRX-$timeStamp-$randomSuffix"

    val tx = Transaction(
        id = 0,
        transactionNo = txNo,
        type = "SALE",
        paymentMethod = method,
        subtotal = rawSubtotal,
        discount = discount,
        tax = 0L,
        total = total,
        cashTendered = tendered,
        change = change,
        status = "COMPLETED",
        storeId = 1,
        createdAt = System.currentTimeMillis()
    )

    val txId = repo.saveTransaction(tx).toInt()
    val savedItems = mutableListOf<TransactionItem>()

    for (item in cart) {
        val lineTotal = (item.product.sellPrice * item.qty - item.discount).toLong().coerceAtLeast(0L)
        val txItem = TransactionItem(
            id = 0,
            transactionId = txId,
            productId = item.product.id,
            productName = item.product.name,
            barcode = item.product.barcode,
            unit = item.unit,
            qty = item.qty,
            price = item.product.sellPrice,
            discount = item.discount,
            total = lineTotal
        )
        repo.saveItem(txItem)
        savedItems.add(txItem)

        // Potong stok produk
        val updatedStock = (item.product.stock - item.qty.roundToLong().toInt()).coerceAtLeast(0)
        repo.updateProduct(item.product.copy(stock = updatedStock))

        // Catat mutasi stok keluar
        repo.saveStockMovement(
            StockMovement(
                id = 0,
                productId = item.product.id,
                type = "OUT",
                qty = item.qty,
                reason = "Penjualan $txNo",
                referenceId = txId,
                storeId = 1,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    onSuccess(tx.copy(id = txId), savedItems)
}

fun formatRp(value: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("in", "ID"))
    return "Rp " + formatter.format(value)
}