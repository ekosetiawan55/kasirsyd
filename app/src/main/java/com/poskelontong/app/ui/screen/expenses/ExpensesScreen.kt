package com.poskelontong.app.ui.screen.expenses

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.poskelontong.app.data.local.entity.Expense
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.util.UppercaseKeyboard
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.formatRupiahInput
import com.poskelontong.app.ui.util.parseRupiah
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExpensesScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { PosRepository(context) }
    val scope = rememberCoroutineScope()
    val expenses by repo.getExpenses().collectAsState(initial = emptyList())

    var category by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    val suggestedCategories = listOf("Operasional", "Listrik & Air", "Sewa Tempat", "Gaji Karyawan", "Belanja Barang", "Lainnya")

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(text = "Catat Pengeluaran", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(modifier = Modifier.height(8.dp))

        GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Tambah Pengeluaran", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))

                // Suggestion chips
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(suggestedCategories) { cat ->
                        AssistChip(
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.uppercase() },
                    label = { Text("Kategori Pengeluaran *") },
                    singleLine = true,
                    keyboardOptions = UppercaseKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = if (it.isEmpty()) "" else formatRupiahInput(it) },
                    label = { Text("Jumlah (Rp) *") },
                    singleLine = true,
                    keyboardOptions = NumericKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.uppercase() },
                    label = { Text("Catatan / Keterangan (opsional)") },
                    singleLine = true,
                    keyboardOptions = UppercaseKeyboard,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        scope.launch {
                            val parsedAmount = parseRupiah(amount)
                            if (category.isNotBlank() && parsedAmount > 0) {
                                repo.saveExpense(
                                    Expense(
                                        id = 0,
                                        category = category.trim(),
                                        amount = parsedAmount,
                                        note = note.trim().takeIf { it.isNotBlank() },
                                        storeId = 1,
                                        createdAt = System.currentTimeMillis()
                                    )
                                )
                                category = ""
                                amount = ""
                                note = ""
                            }
                        }
                    },
                    enabled = category.isNotBlank() && parseRupiah(amount) > 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Simpan Pengeluaran")
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Daftar Pengeluaran", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))

        if (expenses.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Belum ada pengeluaran dicatat", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                items(expenses, key = { it.id }) { e ->
                    GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(e.category, style = MaterialTheme.typography.titleMedium)
                                if (!e.note.isNullOrBlank()) {
                                    Text(e.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(formatDateTime(e.createdAt), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatRp(e.amount), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

private fun formatDateTime(millis: Long): String {
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
}

fun formatRp(value: Long): String {
    val formatter = NumberFormat.getNumberInstance(Locale("in", "ID"))
    return "Rp " + formatter.format(value)
}
