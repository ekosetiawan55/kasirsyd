package com.poskelontong.app.ui.screen.customers

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.poskelontong.app.data.local.entity.Customer
import com.poskelontong.app.data.local.entity.DebtPayment
import com.poskelontong.app.data.local.entity.Transaction
import com.poskelontong.app.data.repository.PosResult
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.RupiahVisualTransformation
import com.poskelontong.app.ui.util.rupiahDigits
import com.poskelontong.app.ui.util.UppercaseKeyboard
import com.poskelontong.app.ui.util.formatDate
import com.poskelontong.app.ui.util.formatRp
import com.poskelontong.app.ui.util.formatRupiahInput
import com.poskelontong.app.ui.util.parseRupiah
import com.poskelontong.app.ui.util.rememberAdaptiveLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Composable
fun CustomersScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { AppModule.pos(context) }
    val scope = rememberCoroutineScope()
    val layout = rememberAdaptiveLayout()

    val customers by remember(repo) { repo.getCustomers() }.collectAsState(initial = emptyList())

    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") }

    var selectedCustomerId by remember { mutableStateOf<Int?>(null) }
    var showDetailDialog by remember { mutableStateOf(false) }

    var showForm by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<Customer?>(null) }
    var payingCustomer by remember { mutableStateOf<Customer?>(null) }
    var pendingDelete by remember { mutableStateOf<Customer?>(null) }

    var payments by remember { mutableStateOf<List<DebtPayment>>(emptyList()) }
    var customerTransactions by remember { mutableStateOf<List<Transaction>>(emptyList()) }
    var detailRefresh by remember { mutableStateOf(0) }

    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }

    val filteredCustomers = remember(customers, search, filter) {
        val query = search.trim()
        customers.filter { c ->
            val matchQuery = query.isBlank() ||
                c.name.contains(query, ignoreCase = true) ||
                (c.phone ?: "").contains(query, ignoreCase = true)
            val matchFilter = when (filter) {
                "DEBT" -> c.debt > 0
                "PAID" -> c.debt <= 0
                else -> true
            }
            matchQuery && matchFilter
        }
    }

    val selectedCustomer = customers.firstOrNull { it.id == selectedCustomerId }
    val detailCustomer = if (layout.twoPane) (selectedCustomer ?: filteredCustomers.firstOrNull()) else selectedCustomer

    // Riwayat detail dimuat ulang setiap pelanggan berubah dan setelah pembayaran bon.
    LaunchedEffect(detailCustomer?.id, detailRefresh) {
        val current = detailCustomer
        if (current != null) {
            payments = repo.getDebtPaymentsByCustomer(current.id)
            customerTransactions = repo.getTransactionsByCustomer(current.id)
        } else {
            payments = emptyList()
            customerTransactions = emptyList()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                text = "Pelanggan & Bon",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            Button(onClick = { editingCustomer = null; showForm = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Tambah")
            }
        }

        Spacer(Modifier.height(12.dp))

        if (errorMessage.isNotBlank() || successMessage.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (errorMessage.isNotBlank()) errorMessage else successMessage,
                    color = if (errorMessage.isNotBlank()) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { errorMessage = ""; successMessage = "" }) {
                    Text("Tutup")
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            label = { Text("Cari nama atau no. HP") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(
                selected = filter == "ALL",
                onClick = { filter = "ALL" },
                label = { Text("Semua") }
            )
            FilterChip(
                selected = filter == "DEBT",
                onClick = { filter = "DEBT" },
                label = { Text("Berkutang") }
            )
            FilterChip(
                selected = filter == "PAID",
                onClick = { filter = "PAID" },
                label = { Text("Lunas") }
            )
        }
        Spacer(Modifier.height(10.dp))

        if (filteredCustomers.isEmpty()) {
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (customers.isEmpty()) "Belum ada data pelanggan"
                        else "Tidak ada pelanggan yang cocok dengan pencarian/filter",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { editingCustomer = null; showForm = true }) {
                        Text("Tambah Pelanggan")
                    }
                }
            }
        } else if (layout.twoPane) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCustomers, key = { it.id }) { customer ->
                        CustomerListItem(
                            customer = customer,
                            selected = detailCustomer?.id == customer.id,
                            onClick = { selectedCustomerId = customer.id },
                            onPay = { payingCustomer = customer },
                            onWa = { openWhatsApp(context, customer) { errorMessage = it } },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Column(modifier = Modifier.weight(1.15f).fillMaxHeight()) {
                    Text("Detail Pelanggan", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    if (detailCustomer != null) {
                        CustomerDetailPanel(
                            customer = detailCustomer,
                            payments = payments,
                            transactions = customerTransactions,
                            onPay = { payingCustomer = detailCustomer },
                            onWa = { openWhatsApp(context, detailCustomer) { errorMessage = it } },
                            onEdit = { editingCustomer = detailCustomer; showForm = true },
                            onDelete = {
                                requestDelete(
                                    detailCustomer, repo, scope,
                                    onAllowed = { pendingDelete = it },
                                    onError = { errorMessage = it; successMessage = "" }
                                )
                            },
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                    } else {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Pilih pelanggan untuk melihat detail bon dan riwayat",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredCustomers, key = { it.id }) { customer ->
                    CustomerListItem(
                        customer = customer,
                        selected = false,
                        onClick = { selectedCustomerId = customer.id; showDetailDialog = true },
                        onPay = { payingCustomer = customer },
                        onWa = { openWhatsApp(context, customer) { errorMessage = it } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Detail pelanggan pada layar sempit dibuka sebagai dialog.
    selectedCustomer?.let { customer ->
        if (showDetailDialog) {
            AlertDialog(
                onDismissRequest = { showDetailDialog = false },
                title = { Text("Detail Pelanggan") },
                text = {
                    CustomerDetailPanel(
                        customer = customer,
                        payments = payments,
                        transactions = customerTransactions,
                        onPay = { showDetailDialog = false; payingCustomer = customer },
                        onWa = { openWhatsApp(context, customer) { errorMessage = it } },
                        onEdit = { showDetailDialog = false; editingCustomer = customer; showForm = true },
                        onDelete = {
                            showDetailDialog = false
                            requestDelete(
                                customer, repo, scope,
                                onAllowed = { pendingDelete = it },
                                onError = { errorMessage = it; successMessage = "" }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showDetailDialog = false }) { Text("Tutup") }
                }
            )
        }
    }

    // Form tambah / ubah pelanggan.
    if (showForm) {
        key(editingCustomer?.id ?: -1) {
            CustomerFormDialog(
                customer = editingCustomer,
                onDismiss = { showForm = false; editingCustomer = null },
                onSave = { name, phone, address, initialDebt ->
                    scope.launch {
                        val current = editingCustomer
                        if (current != null) {
                            repo.updateCustomer(
                                current.copy(
                                    name = name,
                                    phone = phone.ifBlank { null },
                                    address = address.ifBlank { null }
                                )
                            )
                            successMessage = "Data pelanggan diperbarui."
                        } else {
                            repo.addCustomerWithDebt(
                                Customer(
                                    name = name,
                                    phone = phone.ifBlank { null },
                                    address = address.ifBlank { null },
                                    storeId = 1,
                                    createdAt = System.currentTimeMillis()
                                ),
                                initialDebt
                            )
                            successMessage = "Pelanggan baru ditambahkan."
                        }
                        showForm = false
                        editingCustomer = null
                    }
                }
            )
        }
    }

    // Dialog bayar bon.
    payingCustomer?.let { customer ->
        key(customer.id) {
            PayDebtDialog(
                customer = customer,
                onDismiss = { payingCustomer = null },
                onSubmit = { amount, note ->
                    scope.launch {
                        when (val result = repo.payDebt(customer.id, amount, note.trim().ifBlank { null })) {
                            is PosResult.Success -> {
                                successMessage = "Pembayaran ${formatRp(amount)} berhasil. Sisa bon ${formatRp(result.data)}."
                                errorMessage = ""
                                payingCustomer = null
                                detailRefresh++
                            }
                            is PosResult.Error -> {
                                errorMessage = result.message
                            }
                        }
                    }
                }
            )
        }
    }

    // Konfirmasi hapus pelanggan (hanya dipanggil setelah lolos validasi bon/transaksi).
    pendingDelete?.let { customer ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Pelanggan") },
            text = { Text("Yakin ingin menghapus pelanggan ${customer.name}? Data yang sudah dihapus tidak dapat dikembalikan.") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        repo.deleteCustomer(customer)
                        if (selectedCustomerId == customer.id) selectedCustomerId = null
                        pendingDelete = null
                        showDetailDialog = false
                        successMessage = "Pelanggan ${customer.name} dihapus."
                    }
                }) { Text("Hapus") }
            },
            dismissButton = {
                OutlinedButton(onClick = { pendingDelete = null }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun CustomerListItem(
    customer: Customer,
    selected: Boolean,
    onClick: () -> Unit,
    onPay: () -> Unit,
    onWa: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.clickable(onClick = onClick),
        onClick = null
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    customer.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "No HP: ${customer.phone?.takeIf { it.isNotBlank() } ?: "-"} | ${customer.address ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Bon: ${formatRp(customer.debt)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (customer.debt > 0) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (customer.debt > 0) {
                OutlinedButton(onClick = onPay) {
                    Icon(Icons.Default.Payment, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Bayar")
                }
                Spacer(Modifier.width(6.dp))
            }
            if (customer.debt > 0 && !customer.phone.isNullOrBlank()) {
                Button(onClick = onWa) { Text("Tagih WA") }
            }
        }
    }
}

@Composable
private fun CustomerDetailPanel(
    customer: Customer,
    payments: List<DebtPayment>,
    transactions: List<Transaction>,
    onPay: () -> Unit,
    onWa: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(customer.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "No HP: ${customer.phone?.takeIf { it.isNotBlank() } ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Alamat: ${customer.address?.takeIf { it.isNotBlank() } ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Sisa Bon", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        formatRp(customer.debt),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (customer.debt > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (customer.debt > 0) {
                            Button(onClick = onPay) { Text("Bayar Bon") }
                        }
                        if (customer.debt > 0 && !customer.phone.isNullOrBlank()) {
                            OutlinedButton(onClick = onWa) { Text("Tagih WA") }
                        }
                        OutlinedButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Ubah")
                        }
                        OutlinedButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Hapus")
                        }
                    }
                }
            }
        }
        item {
            Text("Riwayat Pembayaran Bon", style = MaterialTheme.typography.titleSmall)
        }
        if (payments.isEmpty()) {
            item {
                Text(
                    "Belum ada pembayaran bon.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(payments, key = { it.id }) { payment ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                payment.note?.takeIf { it.isNotBlank() } ?: "Pembayaran bon",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                formatDate(payment.createdAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            formatRp(payment.amount),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (payment.amount < 0) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Text("Riwayat Transaksi", style = MaterialTheme.typography.titleSmall)
        }
        if (transactions.isEmpty()) {
            item {
                Text(
                    "Belum ada transaksi untuk pelanggan ini.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(transactions, key = { it.id }) { tx ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.transactionNo, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${formatDate(tx.createdAt)} • ${tx.paymentMethod} • ${tx.status}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(formatRp(tx.total), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerFormDialog(
    customer: Customer?,
    onDismiss: () -> Unit,
    onSave: (name: String, phone: String, address: String, initialDebt: Long) -> Unit
) {
    var name by remember { mutableStateOf(customer?.name ?: "") }
    var phone by remember { mutableStateOf(customer?.phone ?: "") }
    var address by remember { mutableStateOf(customer?.address ?: "") }
    var initialDebt by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (customer == null) "Tambah Pelanggan Baru" else "Ubah Pelanggan") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.uppercase() },
                    label = { Text("Nama Pelanggan *") },
                    singleLine = true,
                    keyboardOptions = UppercaseKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("No WhatsApp (mis. 08123...)") },
                    singleLine = true,
                    keyboardOptions = NumericKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.uppercase() },
                    label = { Text("Alamat") },
                    singleLine = true,
                    keyboardOptions = UppercaseKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                if (customer == null) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = initialDebt,
                        onValueChange = { initialDebt = if (it.isEmpty()) "" else rupiahDigits(it) },
                        label = { Text("Bon Awal (jika ada)") },
                        singleLine = true,
                        keyboardOptions = NumericKeyboard,
                visualTransformation = RupiahVisualTransformation,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Bon saat ini: ${formatRp(customer?.debt ?: 0L)}. Gunakan tombol Bayar Bon untuk mengurangi bon.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), phone.trim(), address.trim(), parseRupiah(initialDebt)) },
                enabled = name.isNotBlank()
            ) { Text(if (customer == null) "Simpan" else "Perbarui") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

@Composable
private fun PayDebtDialog(
    customer: Customer,
    onDismiss: () -> Unit,
    onSubmit: (amount: Long, note: String) -> Unit
) {
    var amountText by remember { mutableStateOf(customer.debt.toString()) }
    var note by remember { mutableStateOf("Pembayaran Bon") }
    val amount = parseRupiah(amountText)
    val valid = amount > 0 && amount <= customer.debt

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bayar Bon: ${customer.name}") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            ) {
                Text("Sisa bon: ${formatRp(customer.debt)}", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = if (it.isEmpty()) "" else rupiahDigits(it) },
                    label = { Text("Jumlah Pembayaran *") },
                    singleLine = true,
                    keyboardOptions = NumericKeyboard,
                visualTransformation = RupiahVisualTransformation,
                    modifier = Modifier.fillMaxWidth()
                )
                if (amount > customer.debt) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Nominal tidak boleh melebihi sisa bon.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (amountText.isNotBlank() && amount <= 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Nominal harus lebih dari nol.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.uppercase() },
                    label = { Text("Catatan") },
                    singleLine = true,
                    keyboardOptions = UppercaseKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(amount, note) }, enabled = valid) {
                Text("Konfirmasi Bayar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Batal") }
        }
    )
}

/** Buka WhatsApp untuk tagih bon; nomor 08xx dinormalisasi ke 62xx. */
private fun openWhatsApp(context: Context, customer: Customer, onError: (String) -> Unit) {
    val phone = customer.phone?.trim().orEmpty()
    if (phone.isBlank()) {
        onError("Nomor WhatsApp ${customer.name} belum diisi.")
        return
    }
    try {
        var clean = phone.replace("-", "").replace(" ", "").replace("+", "")
        if (clean.startsWith("0")) clean = "62" + clean.substring(1)
        val msg = "Halo ${customer.name}, ini pengingat pembayaran bon belanja senilai ${formatRp(customer.debt)} di toko kami. Terima kasih."
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$clean?text=${Uri.encode(msg)}"))
        )
    } catch (e: Exception) {
        onError("Gagal membuka WhatsApp: ${e.message ?: "tidak ada aplikasi yang tersedia"}")
    }
}

private fun requestDelete(
    customer: Customer,
    repo: PosRepository,
    scope: CoroutineScope,
    onAllowed: (Customer) -> Unit,
    onError: (String) -> Unit
) {
    scope.launch {
        when {
            customer.debt > 0 -> onError(
                "Pelanggan ${customer.name} masih memiliki bon ${formatRp(customer.debt)}. Bayar bon terlebih dahulu sebelum menghapus."
            )
            else -> {
                val transactions = repo.getTransactionsByCustomer(customer.id)
                if (transactions.isNotEmpty()) {
                    onError("Pelanggan ${customer.name} memiliki ${transactions.size} transaksi dan tidak dapat dihapus.")
                } else {
                    onAllowed(customer)
                }
            }
        }
    }
}
