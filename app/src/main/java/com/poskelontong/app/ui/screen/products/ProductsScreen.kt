package com.poskelontong.app.ui.screen.products

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.poskelontong.app.data.local.entity.Product
import com.poskelontong.app.data.local.entity.StockMovement
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.util.UppercaseKeyboard
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.formatRupiahInput
import com.poskelontong.app.ui.util.parseRupiah
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ProductsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { PosRepository(context) }
    val scope = rememberCoroutineScope()
    val products by repo.getProducts().collectAsState(initial = emptyList())
    var search by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Product?>(null) }

    // Hasil scan barcode/QR dari kamera
    val scannedBarcode = navController.currentBackStackEntry
        ?.savedStateHandle?.get<String>("barcode")
    LaunchedEffect(scannedBarcode) {
        if (!scannedBarcode.isNullOrBlank()) {
            search = scannedBarcode
            // Jika barcode sudah terdaftar, tampilkan data barang (nama langsung muncul)
            val existing = repo.getProductByBarcode(scannedBarcode)
            editing = existing ?: Product(barcode = scannedBarcode)
            navController.currentBackStackEntry?.savedStateHandle?.remove<String>("barcode")
        }
    }

    val filtered = products.filter {
        search.isEmpty() ||
            it.name.contains(search, ignoreCase = true) ||
            (it.barcode?.contains(search, ignoreCase = true) == true)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(text = "Produk & Stok", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Button(onClick = { editing = Product() }) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(4.dp))
                Text("Tambah")
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = { navController.navigate("scanner") }) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Barcode")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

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

        // Notif stok menipis
        val lowStock = products.filter { it.stock <= it.minStock }
        if (lowStock.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Text(
                    "Peringatan: Ada ${lowStock.size} produk dengan stok menipis / habis!",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Belum ada produk", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(filtered, key = { it.id }) { p ->
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { editing = p }) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Barcode: ${p.barcode ?: "-"} | Satuan: ${p.unit} | Stok: ${p.stock}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (p.stock <= p.minStock) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatRp(p.sellPrice), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Text("Modal: ${formatRp(p.costPrice)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { editing = p }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                            }
                            IconButton(onClick = { scope.launch { repo.deleteProduct(p) } }) {
                                Icon(Icons.Default.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = "Hapus")
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal Dialog Form Tambah / Edit Produk
    editing?.let { product ->
        var name by remember(product.id) { mutableStateOf(product.name) }
        var barcode by remember(product.id) { mutableStateOf(product.barcode ?: "") }
        var unit by remember(product.id) { mutableStateOf(product.unit) }
        var costPrice by remember(product.id) { mutableStateOf(if (product.costPrice > 0) formatRupiahInput(product.costPrice.toString()) else "") }
        var sellPrice by remember(product.id) { mutableStateOf(if (product.sellPrice > 0) formatRupiahInput(product.sellPrice.toString()) else "") }
        var stock by remember(product.id) { mutableStateOf(product.stock.toString()) }
        var minStock by remember(product.id) { mutableStateOf(product.minStock.toString()) }

        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(if (product.id == 0) "Tambah Produk Baru" else "Edit Produk") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = name, onValueChange = { name = it.uppercase() }, label = { Text("Nama Produk *") }, singleLine = true, keyboardOptions = UppercaseKeyboard, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("Barcode (opsional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(value = unit, onValueChange = { unit = it.uppercase() }, label = { Text("Satuan") }, singleLine = true, keyboardOptions = UppercaseKeyboard, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = stock, onValueChange = { stock = it.filter { c -> c.isDigit() } }, label = { Text("Stok") }, singleLine = true, keyboardOptions = NumericKeyboard, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(value = costPrice, onValueChange = { costPrice = if (it.isEmpty()) "" else formatRupiahInput(it) }, label = { Text("Harga Modal") }, singleLine = true, keyboardOptions = NumericKeyboard, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = sellPrice, onValueChange = { sellPrice = if (it.isEmpty()) "" else formatRupiahInput(it) }, label = { Text("Harga Jual *") }, singleLine = true, keyboardOptions = NumericKeyboard, modifier = Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(value = minStock, onValueChange = { minStock = it.filter { c -> c.isDigit() } }, label = { Text("Min Stok Peringatan") }, singleLine = true, keyboardOptions = NumericKeyboard, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val cPrice = parseRupiah(costPrice)
                            val sPrice = parseRupiah(sellPrice)
                            val stk = stock.toIntOrNull() ?: 0
                            val mStk = minStock.toIntOrNull() ?: 0
                            val updated = product.copy(
                                name = name.trim(),
                                barcode = barcode.trim().takeIf { it.isNotBlank() },
                                unit = if (unit.isNotBlank()) unit.trim() else "pcs",
                                costPrice = cPrice,
                                sellPrice = sPrice,
                                stock = stk,
                                minStock = mStk,
                                storeId = 1
                            )
                            if (product.id == 0) {
                                val newId = repo.saveProduct(updated).toInt()
                                if (stk > 0) {
                                    repo.saveStockMovement(
                                        StockMovement(
                                            id = 0,
                                            productId = newId,
                                            type = "IN",
                                            qty = stk.toDouble(),
                                            reason = "Stok Awal Produk",
                                            storeId = 1
                                        )
                                    )
                                }
                            } else {
                                repo.updateProduct(updated)
                            }
                            editing = null
                        }
                    },
                    enabled = name.isNotBlank() && sellPrice.isNotBlank()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { editing = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

fun formatRp(value: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("in", "ID"))
    return "Rp " + formatter.format(value)
}
