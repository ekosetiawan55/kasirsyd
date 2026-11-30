package com.poskelontong.app.ui.screen.customers

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.poskelontong.app.data.local.entity.Customer
import com.poskelontong.app.data.local.entity.DebtPayment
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
fun CustomersScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { PosRepository(context) }
    val scope = rememberCoroutineScope()
    val customers by repo.getCustomers().collectAsState(initial = emptyList())

    var showAddDialog by remember { mutableStateOf(false) }
    var payingCustomer by remember { mutableStateOf<Customer?>(null) }
    var errorMessage by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(text = "Pelanggan & Bon", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            Button(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, null)
                Spacer(Modifier.width(4.dp))
                Text("Tambah")
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (errorMessage.isNotEmpty()) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (customers.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Belum ada data pelanggan", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(customers, key = { it.id }) { c ->
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(c.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "No HP: ${c.phone ?: "-"} | ${c.address ?: ""}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    "Bon: ${formatRp(c.debt)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (c.debt > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            if (c.debt > 0) {
                                OutlinedButton(onClick = { payingCustomer = c }) {
                                    Icon(Icons.Default.Payment, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bayar")
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                            if (!c.phone.isNullOrBlank() && c.debt > 0) {
                                Button(onClick = {
                                    try {
                                        var cleanPhone = c.phone.trim().replace("-", "").replace(" ", "").replace("+", "")
                                        if (cleanPhone.startsWith("0")) {
                                            cleanPhone = "62" + cleanPhone.substring(1)
                                        }
                                        val msg = "Halo ${c.name}, ini pengingat pembayaran bon belanja senilai ${formatRp(c.debt)} di toko kami. Terima kasih."
                                        val url = "https://wa.me/$cleanPhone?text=${Uri.encode(msg)}"
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                    } catch (e: Exception) {
                                        errorMessage = "Gagal membuka WhatsApp: ${e.message}"
                                    }
                                }) {
                                    Text("Tagih WA")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialog Tambah Pelanggan
    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var phone by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var initialDebt by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Tambah Pelanggan Baru") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = name, onValueChange = { name = it.uppercase() }, label = { Text("Nama Pelanggan *") }, singleLine = true, keyboardOptions = UppercaseKeyboard, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("No WhatsApp (mis. 08123...)") }, singleLine = true, keyboardOptions = NumericKeyboard, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Alamat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = initialDebt, onValueChange = { initialDebt = if (it.isEmpty()) "" else formatRupiahInput(it) }, label = { Text("Hutang Awal (jika ada)") }, singleLine = true, keyboardOptions = NumericKeyboard, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val debtVal = parseRupiah(initialDebt)
                            repo.saveCustomer(
                                Customer(
                                    id = 0,
                                    name = name.trim(),
                                    phone = phone.trim().takeIf { it.isNotBlank() },
                                    address = address.trim().takeIf { it.isNotBlank() },
                                    debt = debtVal,
                                    storeId = 1,
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                            showAddDialog = false
                        }
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showAddDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Bayar Bon
    payingCustomer?.let { customer ->
        var payAmount by remember { mutableStateOf(formatRupiahInput(customer.debt.toString())) }
        var payNote by remember { mutableStateOf("Pembayaran Bon") }

        AlertDialog(
            onDismissRequest = { payingCustomer = null },
            title = { Text("Bayar Bon: ${customer.name}") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text("Total Hutang: ${formatRp(customer.debt)}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(value = payAmount, onValueChange = { payAmount = if (it.isEmpty()) "" else formatRupiahInput(it) }, label = { Text("Jumlah Pembayaran") }, singleLine = true, keyboardOptions = NumericKeyboard, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = payNote, onValueChange = { payNote = it.uppercase() }, label = { Text("Catatan") }, singleLine = true, keyboardOptions = UppercaseKeyboard, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val amount = parseRupiah(payAmount)
                            if (amount > 0) {
                                repo.saveDebtPayment(
                                    DebtPayment(
                                        id = 0,
                                        customerId = customer.id,
                                        amount = amount,
                                        note = payNote,
                                        storeId = 1,
                                        createdAt = System.currentTimeMillis()
                                    )
                                )
                                val newDebt = (customer.debt - amount).coerceAtLeast(0L)
                                repo.updateCustomer(customer.copy(debt = newDebt))
                            }
                            payingCustomer = null
                        }
                    },
                    enabled = parseRupiah(payAmount) > 0
                ) {
                    Text("Konfirmasi Bayar")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { payingCustomer = null }) {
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
