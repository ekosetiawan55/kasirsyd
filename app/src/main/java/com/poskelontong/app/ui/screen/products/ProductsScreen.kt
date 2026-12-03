package com.poskelontong.app.ui.screen.products

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.poskelontong.app.data.UserRole
import com.poskelontong.app.data.local.entity.Product
import com.poskelontong.app.data.local.entity.StockMovement
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.repository.PosResult
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.components.ExpandableSearchField
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.util.DecimalKeyboard
import com.poskelontong.app.ui.util.ImageStore
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.RupiahVisualTransformation
import com.poskelontong.app.ui.util.rupiahDigits
import com.poskelontong.app.ui.util.UppercaseKeyboard
import com.poskelontong.app.ui.util.formatDate
import com.poskelontong.app.ui.util.formatQty
import com.poskelontong.app.ui.util.formatRp
import com.poskelontong.app.ui.util.formatRupiahInput
import com.poskelontong.app.ui.util.parseNumber
import com.poskelontong.app.ui.util.parseRupiah
import com.poskelontong.app.ui.util.rememberAdaptiveLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private val PRODUCT_CATEGORY_SUGGESTIONS = listOf("Makanan", "Minuman", "Rokok", "Sembako", "Lainnya")
private const val FILTER_ALL = "Semua"
private const val FILTER_LOW_STOCK = "Stok Menipis"

@Composable
fun ProductsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { AppModule.pos(context) }
    val session = remember { AppModule.session(context) }
    val scope = rememberCoroutineScope()
    val layout = rememberAdaptiveLayout()

    val products by remember(repo) { repo.getProducts() }.collectAsStateWithLifecycle(initialValue = emptyList())
    val role by session.role.collectAsStateWithLifecycle()
    val isOwner = role == UserRole.OWNER

    var search by rememberSaveable { mutableStateOf("") }
    var categoryFilter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    var selectedProductId by rememberSaveable { mutableIntStateOf(0) }

    // Form state disimpan dengan rememberSaveable agar tidak hilang saat
    // composable dibuka ulang setelah navigasi ke layar scanner.
    var formOpen by rememberSaveable { mutableStateOf(false) }
    var formProductId by rememberSaveable { mutableIntStateOf(0) } // 0 = produk baru
    var formName by rememberSaveable { mutableStateOf("") }
    var formBarcode by rememberSaveable { mutableStateOf("") }
    var formCategory by rememberSaveable { mutableStateOf("") }
    var formUnit by rememberSaveable { mutableStateOf("pcs") }
    var formCost by rememberSaveable { mutableStateOf("") }
    var formSell by rememberSaveable { mutableStateOf("") }
    var formMinStock by rememberSaveable { mutableStateOf("0") }
    var formInitialStock by rememberSaveable { mutableStateOf("") }
    var formPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var scanFromForm by rememberSaveable { mutableStateOf(false) }

    var adjustProduct by remember { mutableStateOf<Product?>(null) }
    var historyProduct by remember { mutableStateOf<Product?>(null) }
    var deleteTarget by remember { mutableStateOf<Product?>(null) }
    var feedback by remember { mutableStateOf("") }
    var feedbackVersion by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }

    fun notify(message: String) {
        feedback = message
        feedbackVersion++
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) {
                    ImageStore.saveFromUri(context, uri, "product_${System.currentTimeMillis()}")
                }
                if (path != null) {
                    formPhotoPath = path
                    notify("Foto produk dipilih.")
                } else {
                    notify("Gagal menyimpan foto produk.")
                }
            }
        }
    }

    fun openForm(product: Product?, barcodeOverride: String? = null) {
        scanFromForm = false
        formProductId = product?.id ?: 0
        formName = product?.name ?: ""
        formBarcode = barcodeOverride ?: product?.barcode ?: ""
        formCategory = product?.category ?: ""
        formUnit = product?.unit?.takeIf { it.isNotBlank() } ?: "pcs"
        formCost = product?.takeIf { it.costPrice > 0 }?.let { it.costPrice.toString() } ?: ""
        formSell = product?.takeIf { it.sellPrice > 0 }?.let { it.sellPrice.toString() } ?: ""
        formMinStock = product?.minStock?.toString() ?: "0"
        formInitialStock = ""
        formPhotoPath = product?.photoPath
        formOpen = true
    }

    fun saveForm() {
        scope.launch {
            try {
                if (formProductId == 0) {
                    val product = Product(
                        name = formName.trim(),
                        barcode = formBarcode.trim().takeIf { it.isNotBlank() },
                        category = formCategory.trim().takeIf { it.isNotBlank() },
                        unit = formUnit.trim().ifBlank { "pcs" },
                        costPrice = parseRupiah(formCost),
                        sellPrice = parseRupiah(formSell),
                        stock = 0, // stok awal dicatat lewat mutasi oleh createProductWithStock
                        minStock = parseNumber(formMinStock).toInt(),
                        photoPath = formPhotoPath?.takeIf { it.isNotBlank() },
                        storeId = Store.DEFAULT_ID
                    )
                    repo.createProductWithStock(product, parseNumber(formInitialStock).toInt())
                    notify("Produk ${product.name} ditambahkan.")
                } else {
                    val current = products.firstOrNull { it.id == formProductId }
                    if (current == null) {
                        notify("Produk tidak ditemukan.")
                    } else {
                        // updateProductDetails menjaga stok tetap dari database.
                        repo.updateProductDetails(
                            current.copy(
                                name = formName.trim(),
                                barcode = formBarcode.trim().takeIf { it.isNotBlank() },
                                category = formCategory.trim().takeIf { it.isNotBlank() },
                                unit = formUnit.trim().ifBlank { "pcs" },
                                costPrice = parseRupiah(formCost),
                                sellPrice = parseRupiah(formSell),
                                minStock = parseNumber(formMinStock).toInt(),
                                photoPath = formPhotoPath?.takeIf { it.isNotBlank() }
                            )
                        )
                        notify("Data produk disimpan.")
                    }
                }
                formOpen = false
            } catch (e: Exception) {
                notify("Gagal menyimpan produk: ${e.message ?: "kesalahan database"}")
            }
        }
    }

    fun deleteProduct(product: Product) {
        scope.launch {
            try {
                when (val result = repo.deleteProductSafely(product)) {
                    is PosResult.Success -> {
                        notify("Produk ${product.name} dihapus.")
                        if (selectedProductId == product.id) selectedProductId = 0
                        if (formProductId == product.id) formOpen = false
                    }
                    is PosResult.Error -> notify(result.message)
                }
            } catch (e: Exception) {
                notify("Gagal menghapus produk: ${e.message ?: "kesalahan database"}")
            }
        }
    }

    val categoryOptions = remember(products) {
        listOf(FILTER_ALL, FILTER_LOW_STOCK) +
            products.mapNotNull { it.category?.trim()?.takeIf { c -> c.isNotBlank() } }
                .distinct()
                .sorted()
    }
    val activeFilter = if (categoryFilter in categoryOptions) categoryFilter else FILTER_ALL
    val filtered = remember(products, search, activeFilter) {
        val query = search.trim()
        products.filter { p ->
            val matchesSearch = query.isBlank() ||
                p.name.contains(query, ignoreCase = true) ||
                (p.barcode?.contains(query, ignoreCase = true) == true) ||
                (p.category?.contains(query, ignoreCase = true) == true)
            val matchesCategory = when (activeFilter) {
                FILTER_ALL -> true
                FILTER_LOW_STOCK -> p.stock <= p.minStock
                else -> p.category == activeFilter
            }
            matchesSearch && matchesCategory
        }
    }
    val selectedProduct = remember(filtered, selectedProductId) {
        filtered.firstOrNull { it.id == selectedProductId } ?: filtered.firstOrNull()
    }
    val formProduct = remember(products, formProductId) {
        if (formProductId == 0) null else products.firstOrNull { it.id == formProductId }
    }
    val lowStockCount = products.count { it.stock <= it.minStock }

    // Hasil scan barcode/QR dari kamera (dikembalikan lewat savedStateHandle).
    val currentEntry = navController.currentBackStackEntry
    val savedStateHandle = currentEntry?.savedStateHandle
    LaunchedEffect(currentEntry) {
        val scanned = savedStateHandle?.get<String>("barcode")
        if (!scanned.isNullOrBlank()) {
            search = scanned
            if (scanFromForm) {
                formBarcode = scanned
            } else {
                val existing = repo.getProductByBarcode(scanned)
                if (existing != null) {
                    selectedProductId = existing.id
                    if (layout.isCompact) openForm(existing)
                } else {
                    openForm(null, barcodeOverride = scanned)
                }
            }
            savedStateHandle?.remove<String>("barcode")
            scanFromForm = false
        }
    }

    LaunchedEffect(feedbackVersion) {
        if (feedback.isNotBlank()) snackbarHostState.showSnackbar(feedback)
    }

    val listPane: @Composable ColumnScope.() -> Unit = {
        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    text = if (products.isEmpty())
                        "Belum ada produk. Tekan Tambah untuk membuat produk baru."
                    else "Tidak ada produk yang cocok dengan pencarian/filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items(filtered, key = { it.id }) { product ->
                    val isLow = product.stock <= product.minStock
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ProductThumb(product, Modifier.size(44.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(
                                modifier = Modifier.weight(1f).clickable {
                                    if (layout.twoPane) selectedProductId = product.id else openForm(product)
                                }
                            ) {
                                Text(
                                    product.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${product.category?.takeIf { it.isNotBlank() } ?: "Tanpa kategori"} • " +
                                        "Stok ${formatQty(product.stock.toDouble())} ${product.unit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isLow) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "Barcode: ${product.barcode ?: "-"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    formatRp(product.sellPrice),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Modal ${formatRp(product.costPrice)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { openForm(product) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = { deleteTarget = product },
                                    enabled = isOwner
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = "Hapus",
                                        tint = if (isOwner) MaterialTheme.colorScheme.error
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (!isOwner) {
                                    Text(
                                        "Hanya Owner",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val detailPane: @Composable ColumnScope.(Product?) -> Unit = { product ->
        if (product == null) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    "Pilih produk untuk melihat detail dan stok.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            val isLow = product.stock <= product.minStock
            GlassCard(modifier = Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)
                ) {
                    ProductThumb(product, Modifier.size(72.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(product.name, style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${product.category?.takeIf { it.isNotBlank() } ?: "Tanpa kategori"} • ${product.unit}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Barcode: ${product.barcode ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Harga Jual", style = MaterialTheme.typography.labelSmall)
                            Text(
                                formatRp(product.sellPrice),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Harga Modal", style = MaterialTheme.typography.labelSmall)
                            Text(formatRp(product.costPrice), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Stok: ${formatQty(product.stock.toDouble())} ${product.unit}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isLow) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Min. stok: ${product.minStock} ${product.unit}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isLow) {
                        Text(
                            "Peringatan: stok sudah menipis / habis.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(onClick = { openForm(product) }, modifier = Modifier.weight(1f)) {
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = { historyProduct = product },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Riwayat Stok")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { adjustProduct = product },
                        enabled = isOwner,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Penyesuaian Stok")
                    }
                    if (!isOwner) {
                        Text(
                            "Hanya Owner yang dapat menyesuaikan stok.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { deleteTarget = product },
                        enabled = isOwner,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Hapus Produk")
                    }
                    if (!isOwner) {
                        Text(
                            "Hanya Owner yang dapat menghapus produk.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }

    val deleteConfirmDialog: @Composable () -> Unit = {
        val target = deleteTarget
        if (target != null) {
            AlertDialog(
                onDismissRequest = { deleteTarget = null },
                title = { Text("Hapus produk?") },
                text = {
                    Text(
                        "Produk \"${target.name}\" akan dihapus permanen. " +
                            "Riwayat transaksi lama tetap tersimpan, tetapi produk tidak bisa dipakai lagi."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            deleteProduct(target)
                            deleteTarget = null
                        },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) { Text("Hapus") }
                },
                dismissButton = {
                    OutlinedButton(onClick = { deleteTarget = null }) { Text("Batal") }
                }
            )
        }
    }

    val formDialog: @Composable () -> Unit = {
        if (formOpen) {
            val isEdit = formProductId != 0
            AlertDialog(
                onDismissRequest = { formOpen = false },
                title = { Text(if (isEdit) "Edit Produk" else "Tambah Produk Baru") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    ) {
                        OutlinedTextField(
                            value = formName,
                            onValueChange = { formName = it.uppercase() },
                            label = { Text("Nama Produk *") },
                            singleLine = true,
                            keyboardOptions = UppercaseKeyboard,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = formBarcode,
                            onValueChange = { formBarcode = it },
                            label = { Text("Barcode (opsional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            trailingIcon = {
                                IconButton(onClick = {
                                    scanFromForm = true
                                    navController.navigate("scanner")
                                }) {
                                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Barcode")
                                }
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val path = formPhotoPath
                            if (!path.isNullOrBlank()) {
                                val model: Any = if (path.startsWith("/")) File(path) else path
                                AsyncImage(
                                    model = model,
                                    contentDescription = "Foto produk",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier.size(56.dp).clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Foto", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                OutlinedButton(onClick = { photoPicker.launch("image/*") }) {
                                    Text(if (path.isNullOrBlank()) "Pilih Foto" else "Ganti Foto")
                                }
                                if (!path.isNullOrBlank()) {
                                    TextButton(onClick = { formPhotoPath = null }) { Text("Hapus Foto") }
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("Kategori", style = MaterialTheme.typography.labelMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(PRODUCT_CATEGORY_SUGGESTIONS) { suggestion ->
                                AssistChip(
                                    onClick = { formCategory = suggestion },
                                    label = { Text(suggestion) }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        OutlinedTextField(
                            value = formCategory,
                            onValueChange = { formCategory = it.uppercase() },
                            label = { Text("Kategori (boleh diketik)") },
                            singleLine = true,
                            keyboardOptions = UppercaseKeyboard,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = formUnit,
                                onValueChange = { formUnit = it.uppercase() },
                                label = { Text("Satuan") },
                                singleLine = true,
                                keyboardOptions = UppercaseKeyboard,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = formMinStock,
                                onValueChange = { formMinStock = it.filter { c -> c.isDigit() } },
                                label = { Text("Min Stok") },
                                singleLine = true,
                                keyboardOptions = NumericKeyboard,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = formCost,
                                onValueChange = { formCost = if (it.isEmpty()) "" else rupiahDigits(it) },
                                label = { Text("Harga Modal") },
                                singleLine = true,
                                keyboardOptions = NumericKeyboard,
                visualTransformation = RupiahVisualTransformation,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = formSell,
                                onValueChange = { formSell = if (it.isEmpty()) "" else rupiahDigits(it) },
                                label = { Text("Harga Jual *") },
                                singleLine = true,
                                keyboardOptions = NumericKeyboard,
                visualTransformation = RupiahVisualTransformation,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        if (isEdit) {
                            val currentStock = formProduct?.stock ?: 0
                            val currentUnit = formProduct?.unit?.takeIf { it.isNotBlank() } ?: formUnit
                            OutlinedTextField(
                                value = "${formatQty(currentStock.toDouble())} $currentUnit",
                                onValueChange = {},
                                label = { Text("Stok Saat Ini (read-only)") },
                                readOnly = true,
                                enabled = false,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Untuk mengubah stok, gunakan Penyesuaian Stok.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        formProduct?.let { historyProduct = it; formOpen = false }
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Riwayat Stok")
                                }
                                Button(
                                    onClick = {
                                        formProduct?.let { adjustProduct = it; formOpen = false }
                                    },
                                    enabled = isOwner,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Penyesuaian Stok")
                                }
                            }
                            if (!isOwner) {
                                Text(
                                    "Hanya Owner yang dapat menyesuaikan stok.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        } else {
                            OutlinedTextField(
                                value = formInitialStock,
                                onValueChange = { formInitialStock = it.filter { c -> c.isDigit() } },
                                label = { Text("Stok Awal") },
                                singleLine = true,
                                keyboardOptions = NumericKeyboard,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = { saveForm() },
                        enabled = formName.isNotBlank() && parseRupiah(formSell) > 0
                    ) {
                        Text("Simpan")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { formOpen = false }) { Text("Batal") }
                }
            )
        }
    }

    val adjustDialog: @Composable () -> Unit = {
        val target = adjustProduct
        if (target != null) {
            // Ambil data terbaru agar stok yang ditampilkan tidak basi.
            val product = products.firstOrNull { it.id == target.id } ?: target
            var sign by remember { mutableIntStateOf(1) }
            var amountText by remember { mutableStateOf("") }
            var reason by remember { mutableStateOf("") }
            val amount = amountText.filter { c -> c.isDigit() || c == '.' }.toDoubleOrNull() ?: 0.0
            val projection = product.stock + sign * amount

            AlertDialog(
                onDismissRequest = { adjustProduct = null },
                title = { Text("Penyesuaian Stok") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    ) {
                        Text(product.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Stok saat ini: ${formatQty(product.stock.toDouble())} ${product.unit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = sign > 0,
                                onClick = { sign = 1 },
                                label = { Text("Tambah (+)") }
                            )
                            FilterChip(
                                selected = sign < 0,
                                onClick = { sign = -1 },
                                label = { Text("Kurangi (−)") }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Jumlah (${product.unit}) *") },
                            singleLine = true,
                            keyboardOptions = DecimalKeyboard,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = reason,
                            onValueChange = { reason = it.uppercase() },
                            label = { Text("Alasan (wajib) *") },
                            singleLine = true,
                            keyboardOptions = UppercaseKeyboard,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Stok setelah penyesuaian: ${formatQty(projection)} ${product.unit}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (projection < 0) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface
                        )
                        if (!isOwner) {
                            Text(
                                "Hanya Owner yang dapat menyesuaikan stok.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            scope.launch {
                                try {
                                    when (val result = repo.adjustStock(product.id, sign * amount, reason.trim())) {
                                        is PosResult.Success -> notify(
                                            "Stok ${product.name} menjadi " +
                                                "${formatQty(result.data.stock.toDouble())} ${product.unit}."
                                        )
                                        is PosResult.Error -> notify(result.message)
                                    }
                                    adjustProduct = null
                                } catch (e: Exception) {
                                    notify("Gagal menyesuaikan stok: ${e.message ?: "kesalahan database"}")
                                }
                            }
                        },
                        enabled = isOwner && amount > 0 && reason.isNotBlank() && projection >= 0
                    ) {
                        Text("Simpan Penyesuaian")
                    }
                },
                dismissButton = {
                    OutlinedButton(onClick = { adjustProduct = null }) { Text("Batal") }
                }
            )
        }
    }

    val historyDialog: @Composable () -> Unit = {
        val product = historyProduct
        if (product != null) {
            var movements by remember { mutableStateOf<List<StockMovement>>(emptyList()) }
            var loading by remember { mutableStateOf(true) }
            LaunchedEffect(product.id) {
                loading = true
                try {
                    movements = repo.getStockMovementsByProduct(product.id)
                        .sortedByDescending { it.createdAt }
                } catch (e: Exception) {
                    notify("Gagal memuat riwayat stok: ${e.message ?: "kesalahan database"}")
                }
                loading = false
            }

            AlertDialog(
                onDismissRequest = { historyProduct = null },
                title = { Text("Riwayat Stok: ${product.name}") },
                text = {
                    Column(
                        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                    ) {
                        when {
                            loading -> Text(
                                "Memuat riwayat...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                            movements.isEmpty() -> Text(
                                "Belum ada riwayat stok untuk produk ini.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                            else -> movements.forEach { movement ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${if (movement.type == "IN") "+" else "-"} " +
                                                "${formatQty(movement.qty)} ${product.unit}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (movement.type == "IN")
                                                MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            movement.reason?.takeIf { it.isNotBlank() } ?: "Tanpa keterangan",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            formatDate(movement.createdAt),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { historyProduct = null }) { Text("Tutup") }
                }
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
                }
                Text(
                    "Produk & Stok",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Button(onClick = { openForm(null) }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Tambah")
                }
                IconButton(onClick = {
                    scanFromForm = false
                    navController.navigate("scanner")
                }) {
                    Icon(Icons.Default.QrCodeScanner, contentDescription = "Scan Barcode")
                }
            }

            Spacer(Modifier.height(8.dp))

            ExpandableSearchField(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Cari nama / barcode / kategori...",
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(categoryOptions) { category ->
                    FilterChip(
                        selected = activeFilter == category,
                        onClick = { categoryFilter = category },
                        label = { Text(category) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (lowStockCount > 0) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    onClick = { categoryFilter = FILTER_LOW_STOCK }
                ) {
                    Text(
                        "Peringatan: ada $lowStockCount produk dengan stok menipis / habis. Ketuk untuk melihat.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!isOwner) {
                GlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Text(
                        "Hanya Owner yang dapat menghapus produk dan menyesuaikan stok.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (feedback.isNotBlank()) {
                GlassCard(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            feedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { feedback = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Tutup pesan")
                        }
                    }
                }
            }

            if (layout.twoPane) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Column(
                        modifier = Modifier.weight(0.55f).fillMaxHeight().padding(end = 6.dp)
                    ) {
                        listPane()
                    }
                    Column(
                        modifier = Modifier.weight(0.45f).fillMaxHeight().padding(start = 6.dp)
                    ) {
                        detailPane(selectedProduct)
                    }
                }
            } else {
                Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    listPane()
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
        )
    }

    formDialog()
    adjustDialog()
    historyDialog()
    deleteConfirmDialog()
}

@Composable
private fun ProductThumb(product: Product, modifier: Modifier = Modifier) {
    val path = product.photoPath
    val shape = RoundedCornerShape(8.dp)
    if (!path.isNullOrBlank()) {
        val model: Any = if (path.startsWith("/")) File(path) else path
        AsyncImage(
            model = model,
            contentDescription = "Foto ${product.name}",
            modifier = modifier.clip(shape),
            contentScale = ContentScale.Crop
        )
    } else {
        Box(
            modifier = modifier.clip(shape).background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text(
                product.name.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
