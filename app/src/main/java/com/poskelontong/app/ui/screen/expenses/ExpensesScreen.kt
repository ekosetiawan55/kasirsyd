package com.poskelontong.app.ui.screen.expenses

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import com.poskelontong.app.data.UserRole
import com.poskelontong.app.data.local.entity.Expense
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.RupiahVisualTransformation
import com.poskelontong.app.ui.util.rupiahDigits
import com.poskelontong.app.ui.util.UppercaseKeyboard
import com.poskelontong.app.ui.util.formatDate
import com.poskelontong.app.ui.util.formatRp
import com.poskelontong.app.ui.util.formatRupiahInput
import com.poskelontong.app.ui.util.parseRupiah
import com.poskelontong.app.ui.util.rememberAdaptiveLayout
import kotlinx.coroutines.launch
import java.util.Calendar

private val SUGGESTED_CATEGORIES = listOf(
    "Operasional", "Listrik & Air", "Sewa Tempat", "Gaji Karyawan", "Belanja Barang", "Lainnya"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { AppModule.pos(context) }
    val session = remember { AppModule.session(context) }
    val scope = rememberCoroutineScope()
    val layout = rememberAdaptiveLayout()

    val expenses by remember(repo) { repo.getExpenses() }.collectAsState(initial = emptyList())
    val role by session.role.collectAsState(initial = null)
    val isOwner = role == UserRole.OWNER

    var category by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var createdAt by remember { mutableStateOf(System.currentTimeMillis()) }
    var editingId by remember { mutableStateOf<Int?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<Expense?>(null) }

    var filterCategory by remember { mutableStateOf("Semua") }
    var datePreset by remember { mutableStateOf("all") }

    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }

    fun resetForm() {
        editingId = null
        category = ""
        amount = ""
        note = ""
        createdAt = System.currentTimeMillis()
    }

    val now = System.currentTimeMillis()
    val rangeStart = when (datePreset) {
        "today" -> {
            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        }
        "7d" -> now - 7L * 24 * 60 * 60 * 1000
        "30d" -> now - 30L * 24 * 60 * 60 * 1000
        else -> 0L
    }

    val categories = remember(expenses) {
        listOf("Semua") + expenses.map { it.category }.distinct().sorted()
    }
    val filteredExpenses = remember(expenses, filterCategory, rangeStart) {
        expenses.filter { expense ->
            (filterCategory == "Semua" || expense.category == filterCategory) &&
                expense.createdAt >= rangeStart
        }
    }
    val totalFiltered = filteredExpenses.sumOf { it.amount }

    fun startEdit(expense: Expense) {
        if (!isOwner) {
            errorMessage = "Ubah pengeluaran hanya tersedia untuk Owner."
            successMessage = ""
            return
        }
        editingId = expense.id
        category = expense.category
        amount = expense.amount.toString()
        note = expense.note ?: ""
        createdAt = expense.createdAt
        errorMessage = ""
    }

    fun requestDelete(expense: Expense) {
        if (!isOwner) {
            errorMessage = "Hapus pengeluaran hanya tersedia untuk Owner."
            successMessage = ""
            return
        }
        errorMessage = ""
        pendingDelete = expense
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                text = "Catat Pengeluaran",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (isOwner) "Owner" else "Kasir",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(8.dp))

        if (errorMessage.isNotBlank() || successMessage.isNotBlank()) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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

        val formCard: @Composable () -> Unit = {
            ExpenseFormCard(
                category = category,
                amount = amount,
                note = note,
                dateMillis = createdAt,
                isEditing = editingId != null,
                isOwner = isOwner,
                onCategoryChange = { category = it },
                onAmountChange = { amount = rupiahDigits(it) },
                onNoteChange = { note = it.uppercase() },
                onPickDate = { showDatePicker = true },
                onToday = { createdAt = System.currentTimeMillis() },
                onSave = {
                    scope.launch {
                        val parsed = parseRupiah(amount)
                        if (category.isBlank() || parsed <= 0) {
                            errorMessage = "Kategori dan jumlah pengeluaran wajib diisi dengan benar."
                            successMessage = ""
                            return@launch
                        }
                        val id = editingId
                        if (id != null && !isOwner) {
                            errorMessage = "Ubah pengeluaran hanya tersedia untuk Owner."
                            return@launch
                        }
                        if (id != null) {
                            repo.updateExpense(
                                Expense(
                                    id = id,
                                    category = category.trim(),
                                    amount = parsed,
                                    note = note.trim().ifBlank { null },
                                    storeId = Store.DEFAULT_ID,
                                    createdAt = createdAt
                                )
                            )
                            successMessage = "Pengeluaran diperbarui."
                        } else {
                            repo.saveExpense(
                                Expense(
                                    category = category.trim(),
                                    amount = parsed,
                                    note = note.trim().ifBlank { null },
                                    storeId = Store.DEFAULT_ID,
                                    createdAt = createdAt
                                )
                            )
                            successMessage = "Pengeluaran berhasil dicatat."
                        }
                        errorMessage = ""
                        resetForm()
                    }
                },
                onCancel = { resetForm() },
                modifier = Modifier.fillMaxWidth()
            )
        }

        val filterSection: @Composable () -> Unit = {
            ExpenseFilterSection(
                categories = categories,
                selectedCategory = filterCategory,
                datePreset = datePreset,
                total = totalFiltered,
                count = filteredExpenses.size,
                onCategoryChange = { filterCategory = it },
                onPresetChange = { datePreset = it },
                modifier = Modifier.fillMaxWidth()
            )
        }

        val emptyListState: @Composable () -> Unit = {
            Box(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (expenses.isEmpty()) "Belum ada pengeluaran dicatat"
                    else "Tidak ada pengeluaran untuk filter ini",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (layout.twoPane) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                ) {
                    formCard()
                }
                Column(modifier = Modifier.weight(1f)) {
                    filterSection()
                    Spacer(Modifier.height(8.dp))
                    if (filteredExpenses.isEmpty()) {
                        emptyListState()
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredExpenses, key = { it.id }) { expense ->
                                ExpenseItem(
                                    expense = expense,
                                    isOwner = isOwner,
                                    onEdit = { startEdit(expense) },
                                    onDelete = { requestDelete(expense) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { formCard() }
                item { filterSection() }
                if (filteredExpenses.isEmpty()) {
                    item { emptyListState() }
                } else {
                    items(filteredExpenses, key = { it.id }) { expense ->
                        ExpenseItem(
                            expense = expense,
                            isOwner = isOwner,
                            onEdit = { startEdit(expense) },
                            onDelete = { requestDelete(expense) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    // DatePicker: tanggal yang dipilih disimpan sebagai createdAt (bukan selalu "now").
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = createdAt)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { createdAt = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    pendingDelete?.let { expense ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Hapus Pengeluaran") },
            text = { Text("Yakin ingin menghapus pengeluaran ${expense.category} (${formatRp(expense.amount)})?") },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        if (!isOwner) {
                            errorMessage = "Hapus pengeluaran hanya tersedia untuk Owner."
                            pendingDelete = null
                            return@launch
                        }
                        repo.deleteExpense(expense)
                        if (editingId == expense.id) resetForm()
                        pendingDelete = null
                        successMessage = "Pengeluaran dihapus."
                        errorMessage = ""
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
private fun ExpenseFormCard(
    category: String,
    amount: String,
    note: String,
    dateMillis: Long,
    isEditing: Boolean,
    isOwner: Boolean,
    onCategoryChange: (String) -> Unit,
    onAmountChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onPickDate: () -> Unit,
    onToday: () -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = if (isEditing) "Ubah Pengeluaran" else "Tambah Pengeluaran",
                style = MaterialTheme.typography.titleMedium
            )
            if (!isOwner) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Sebagai kasir Anda hanya dapat mencatat pengeluaran. Ubah dan hapus hanya tersedia untuk Owner.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))

            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(SUGGESTED_CATEGORIES) { cat ->
                    AssistChip(
                        onClick = { onCategoryChange(cat) },
                        label = { Text(cat) }
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = category,
                onValueChange = { onCategoryChange(it.uppercase()) },
                label = { Text("Kategori Pengeluaran *") },
                singleLine = true,
                keyboardOptions = UppercaseKeyboard,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = amount,
                onValueChange = onAmountChange,
                label = { Text("Jumlah (Rp) *") },
                singleLine = true,
                keyboardOptions = NumericKeyboard,
                visualTransformation = RupiahVisualTransformation,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = note,
                onValueChange = onNoteChange,
                label = { Text("Catatan / Keterangan (opsional)") },
                singleLine = true,
                keyboardOptions = UppercaseKeyboard,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = formatDate(dateMillis, "dd-MM-yyyy HH:mm"),
                    onValueChange = {},
                    label = { Text("Tanggal Pengeluaran") },
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = onPickDate) {
                            Icon(Icons.Default.DateRange, contentDescription = "Pilih tanggal")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(6.dp))
                OutlinedButton(onClick = onToday) { Text("Hari Ini") }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = onSave,
                enabled = isOwner || !isEditing,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isEditing) "Simpan Perubahan" else "Simpan Pengeluaran")
            }
            if (isEditing) {
                Spacer(Modifier.height(6.dp))
                OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                    Text("Batal Ubah")
                }
            }
        }
    }
}

@Composable
private fun ExpenseFilterSection(
    categories: List<String>,
    selectedCategory: String,
    datePreset: String,
    total: Long,
    count: Int,
    onCategoryChange: (String) -> Unit,
    onPresetChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "Total Pengeluaran (filter)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    formatRp(total),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.error
                )
                Text(
                    "$count pengeluaran",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        SimpleSegmentedButtons(
            options = listOf(
                "all" to "Semua",
                "today" to "Hari Ini",
                "7d" to "7 Hari",
                "30d" to "30 Hari"
            ),
            selected = datePreset,
            onSelectedChange = onPresetChange,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(categories) { cat ->
                FilterChip(
                    selected = cat == selectedCategory,
                    onClick = { onCategoryChange(cat) },
                    label = { Text(cat) }
                )
            }
        }
    }
}

@Composable
private fun ExpenseItem(
    expense: Expense,
    isOwner: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.category, style = MaterialTheme.typography.titleMedium)
                if (!expense.note.isNullOrBlank()) {
                    Text(
                        expense.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    formatDate(expense.createdAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                formatRp(expense.amount),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = onEdit, enabled = isOwner) {
                Icon(Icons.Default.Edit, contentDescription = "Ubah pengeluaran")
            }
            OutlinedButton(onClick = onDelete, enabled = isOwner) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Hapus")
            }
        }
    }
}
