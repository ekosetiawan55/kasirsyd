package com.poskelontong.app.ui.screen.cashier

import androidx.compose.foundation.clickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.poskelontong.app.data.local.entity.Product
import com.poskelontong.app.data.local.entity.StockMovement
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.local.entity.TransactionItem
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.data.repository.StoreRepository
import com.poskelontong.app.ui.theme.GlassCard
import kotlinx.coroutines.launch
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

    var search by remember { mutableStateOf("") }
    val cart = remember { mutableStateListOf<CartItem>() }
    var discountInput by remember { mutableStateOf("") }
    var cashTenderedInput by remember { mutableStateOf("") }

    // Dialog status
    var successDialogTx by remember { mutableStateOf<Transaction?>(null) }
    var successDialogItems by remember { mutableStateOf<List<TransactionItem>>(emptyList()) }
    var storeInfo by remember { mutableStateOf<Store?>(null) }

    val filtered = products.filter {
        search.isEmpty() ||
            it.name.contains(search, ignoreCase = true) ||
            (it.barcode?.contains(search, ignoreCase = true) == true)
    }

    val rawSubtotal = cart.sumOf { (it.product.sellPrice * it.qty).toLong() }
    val discountVal = remember(discountInput, rawSubtotal) {
        val trimmed = discountInput.trim()
        if (trimmed.endsWith("%")) {
            val pct = trimmed.removeSuffix("%").toDoubleOrNull() ?: 0.0
            (rawSubtotal * (pct / 100.0)).toLong()
        } else {
            trimmed.toLongOrNull() ?: 0L
        }.coerceIn(0L, rawSubtotal)
    }

    val total = (rawSubtotal - discountVal).coerceAtLeast(0L)
    val tendered = cashTenderedInput.toLongOrNull() ?: total
    val change = (tendered - total).coerceAtLeast(0L)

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

        Row(modifier = Modifier.fillMaxSize()) {
            // Kiri: Katalog Produk (60%)
            Column(modifier = Modifier.weight(0.6f).padding(end = 8.dp)) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    label = { Text("Cari produk atau barcode...") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Search, null) },
                    trailingIcon = {
                        if (search.isNotEmpty()) {
                            IconButton(onClick = { search = "" }) {
                                Icon(Icons.Default.Close, null)
                            }
                        }
                    },
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(8.dp))

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Tidak ada produk", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(130.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { p ->
                            GlassCard(
                                modifier = Modifier
                                    .padding(4.dp)
                                    .clickable { addToCart(cart, p) }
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
            }

            // Kanan: Keranjang & Pembayaran (40%)
            Column(modifier = Modifier.weight(0.4f).padding(start = 8.dp)) {
                Text("Keranjang Belanja (${cart.size})", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))

                LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    items(cart, key = { it.product.id }) { item ->
                        CartRow(
                            item = item,
                            onQtyChange = { newQty -> updateCartQty(cart, item, newQty) },
                            onRemove = { cart.remove(item) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Input Diskon
                OutlinedTextField(
                    value = discountInput,
                    onValueChange = { discountInput = it },
                    label = { Text("Diskon (misal: 10% atau 5000)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(4.dp))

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
                            onClick = { cashTenderedInput = amount.toString() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("${amount / 1000}k", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    OutlinedButton(
                        onClick = { cashTenderedInput = total.toString() },
                        modifier = Modifier.weight(1.2f)
                    ) {
                        Text("Pas", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Tombol Pembayaran
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Button(
                        onClick = {
                            scope.launch {
                                storeInfo = storeRepo.getStore()
                                performCheckout(
                                    repo = repo,
                                    cart = cart,
                                    rawSubtotal = rawSubtotal,
                                    discount = discountVal,
                                    total = total,
                                    tendered = tendered,
                                    change = change,
                                    method = "CASH",
                                    onSuccess = { tx, items ->
                                        successDialogTx = tx
                                        successDialogItems = items
                                        cart.clear()
                                        discountInput = ""
                                        cashTenderedInput = ""
                                    }
                                )
                            }
                        },
                        enabled = cart.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Tunai")
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                storeInfo = storeRepo.getStore()
                                performCheckout(
                                    repo = repo,
                                    cart = cart,
                                    rawSubtotal = rawSubtotal,
                                    discount = discountVal,
                                    total = total,
                                    tendered = total,
                                    change = 0L,
                                    method = "QRIS",
                                    onSuccess = { tx, items ->
                                        successDialogTx = tx
                                        successDialogItems = items
                                        cart.clear()
                                        discountInput = ""
                                        cashTenderedInput = ""
                                    }
                                )
                            }
                        },
                        enabled = cart.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("QRIS")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = {
                            scope.launch {
                                storeInfo = storeRepo.getStore()
                                performCheckout(
                                    repo = repo,
                                    cart = cart,
                                    rawSubtotal = rawSubtotal,
                                    discount = discountVal,
                                    total = total,
                                    tendered = total,
                                    change = 0L,
                                    method = "TRANSFER",
                                    onSuccess = { tx, items ->
                                        successDialogTx = tx
                                        successDialogItems = items
                                        cart.clear()
                                        discountInput = ""
                                        cashTenderedInput = ""
                                    }
                                )
                            }
                        },
                        enabled = cart.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Transfer")
                    }

                    Button(
                        onClick = {
                            scope.launch {
                                storeInfo = storeRepo.getStore()
                                performCheckout(
                                    repo = repo,
                                    cart = cart,
                                    rawSubtotal = rawSubtotal,
                                    discount = discountVal,
                                    total = total,
                                    tendered = 0L,
                                    change = 0L,
                                    method = "BON",
                                    onSuccess = { tx, items ->
                                        successDialogTx = tx
                                        successDialogItems = items
                                        cart.clear()
                                        discountInput = ""
                                        cashTenderedInput = ""
                                    }
                                )
                            }
                        },
                        enabled = cart.isNotEmpty(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("BON / Hutang")
                    }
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
}

@Composable
fun CartRow(item: CartItem, onQtyChange: (Double) -> Unit, onRemove: () -> Unit) {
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
        Text(
            if (item.qty % 1.0 == 0.0) "${item.qty.toInt()}" else String.format(Locale.US, "%.1f", item.qty),
            style = MaterialTheme.typography.bodyMedium
        )
        IconButton(onClick = { onQtyChange(item.qty + 1.0) }) {
            Icon(Icons.Default.Add, contentDescription = "Tambah")
        }
        IconButton(onClick = onRemove) {
            Icon(Icons.Default.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Hapus")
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
            cart[index] = cart[index].copy(qty = newQty)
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
        val updatedStock = (item.product.stock - item.qty.toInt()).coerceAtLeast(0)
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
