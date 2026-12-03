package com.poskelontong.app.ui.screen.cash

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.poskelontong.app.data.local.entity.CashSession
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.repository.PosResult
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.RupiahVisualTransformation
import com.poskelontong.app.ui.util.rupiahDigits
import com.poskelontong.app.ui.util.formatDate
import com.poskelontong.app.ui.util.formatRp
import com.poskelontong.app.ui.util.formatRupiahInput
import com.poskelontong.app.ui.util.parseRupiah
import com.poskelontong.app.ui.util.rememberAdaptiveLayout
import kotlinx.coroutines.launch

@Composable
fun CashSessionScreen(navController: NavHostController) {
    val context = LocalContext.current
    val repo = remember { AppModule.pos(context) }
    val session = remember { AppModule.session(context) }
    val scope = rememberCoroutineScope()
    val layout = rememberAdaptiveLayout()

    val sessions by remember(repo) { repo.getCashSessions() }.collectAsState(initial = emptyList())
    val transactions by remember(repo) { repo.getTransactions() }.collectAsState(initial = emptyList())
    val cashierName by session.cashierName.collectAsState(initial = null)
    val operatorName = cashierName?.takeIf { it.isNotBlank() } ?: "Kasir"

    var openingAmount by remember { mutableStateOf("") }
    var physicalAmount by remember { mutableStateOf("") }
    var showOpenDialog by remember { mutableStateOf(false) }
    var showCloseDialog by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var successMessage by remember { mutableStateOf("") }

    val openSession = sessions.firstOrNull { it.status == "OPEN" }

    // Hanya penjualan tunai COMPLETED sejak sesi dibuka yang masuk laci kas.
    val cashSalesDuringSession = remember(openSession, transactions) {
        if (openSession != null) {
            transactions.filter {
                it.createdAt >= openSession.openedAt &&
                    it.paymentMethod == "CASH" &&
                    it.status == "COMPLETED"
            }.sumOf { it.total }
        } else 0L
    }
    val expectedCash = (openSession?.openingAmount ?: 0L) + cashSalesDuringSession

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(
                text = "Sesi Kas Kasir",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Petugas: $operatorName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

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

        if (layout.twoPane) {
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())
                ) {
                    SessionPanel(
                        openSession = openSession,
                        cashSales = cashSalesDuringSession,
                        expectedCash = expectedCash,
                        onOpen = { showOpenDialog = true },
                        onClose = { showCloseDialog = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Riwayat Sesi Kasir", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    SessionHistoryList(
                        sessions = sessions,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        } else {
            SessionPanel(
                openSession = openSession,
                cashSales = cashSalesDuringSession,
                expectedCash = expectedCash,
                onOpen = { showOpenDialog = true },
                onClose = { showCloseDialog = true },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Text("Riwayat Sesi Kasir", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(6.dp))
            SessionHistoryList(
                sessions = sessions,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
        }
    }

    // Buka kas: modal awal + petugas dari sesi login, cegah dua sesi OPEN.
    if (showOpenDialog) {
        AlertDialog(
            onDismissRequest = { showOpenDialog = false },
            title = { Text("Buka Kas Baru") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(
                        "Dibuka oleh: $operatorName",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = openingAmount,
                        onValueChange = {
                            openingAmount = if (it.isEmpty()) "" else rupiahDigits(it)
                        },
                        label = { Text("Modal Awal Laci Kasir (Rp)") },
                        singleLine = true,
                        keyboardOptions = NumericKeyboard,
                visualTransformation = RupiahVisualTransformation,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            // Dua sesi OPEN dicegah dengan pengecekan sebelum menyimpan.
                            val existing = repo.getOpenSession()
                            if (existing != null) {
                                errorMessage = "Masih ada sesi kas yang aktif (dibuka ${formatDate(existing.openedAt)}). Tutup sesi tersebut terlebih dahulu."
                                successMessage = ""
                                showOpenDialog = false
                                return@launch
                            }
                            repo.saveSession(
                                CashSession(
                                    openingAmount = parseRupiah(openingAmount),
                                    status = "OPEN",
                                    openedBy = operatorName,
                                    openedAt = System.currentTimeMillis(),
                                    storeId = Store.DEFAULT_ID
                                )
                            )
                            successMessage = "Kas dibuka oleh $operatorName dengan modal ${formatRp(parseRupiah(openingAmount))}."
                            errorMessage = ""
                            openingAmount = ""
                            showOpenDialog = false
                        }
                    },
                    enabled = openingAmount.isNotBlank()
                ) { Text("Buka Kas") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showOpenDialog = false }) { Text("Batal") }
            }
        )
    }

    // Tutup kas: saldo fisik -> panggil repo.closeSession, hasil PosResult ditampilkan.
    if (showCloseDialog && openSession != null) {
        val activeSession = openSession
        AlertDialog(
            onDismissRequest = { showCloseDialog = false },
            title = { Text("Tutup Kas") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text("Dibuka: ${formatDate(activeSession.openedAt)}", style = MaterialTheme.typography.bodySmall)
                    Text("Oleh: ${activeSession.openedBy ?: "-"}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(8.dp))
                    Text("Modal Awal: ${formatRp(activeSession.openingAmount)}", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "Penjualan Tunai Sesi Ini: ${formatRp(cashSalesDuringSession)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text("Ekspektasi Kas Tunai: ${formatRp(expectedCash)}", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = physicalAmount,
                        onValueChange = {
                            physicalAmount = if (it.isEmpty()) "" else rupiahDigits(it)
                        },
                        label = { Text("Saldo Fisik di Laci (Rp)") },
                        singleLine = true,
                        keyboardOptions = NumericKeyboard,
                visualTransformation = RupiahVisualTransformation,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val physical = parseRupiah(physicalAmount)
                            when (val result = repo.closeSession(activeSession, physical, operatorName)) {
                                is PosResult.Success -> {
                                    val saved = result.data
                                    successMessage = "Kas ditutup oleh ${saved.closedBy ?: operatorName}. " +
                                        "Ekspektasi ${formatRp(saved.expectedAmount)}, fisik ${formatRp(saved.closingAmount)}, " +
                                        "selisih ${formatRp(saved.difference)}."
                                    errorMessage = ""
                                    physicalAmount = ""
                                    showCloseDialog = false
                                }
                                is PosResult.Error -> {
                                    errorMessage = result.message
                                    successMessage = ""
                                }
                            }
                        }
                    },
                    enabled = physicalAmount.isNotBlank()
                ) { Text("Tutup Kas & Simpan") }
            },
            dismissButton = {
                OutlinedButton(onClick = { showCloseDialog = false }) { Text("Batal") }
            }
        )
    }
}

@Composable
private fun SessionPanel(
    openSession: CashSession?,
    cashSales: Long,
    expectedCash: Long,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (openSession == null) {
        GlassCard(modifier = modifier) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Buka Kasir", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Belum ada sesi aktif. Buka kasir dengan modal awal untuk mulai mencatat penjualan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Button(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
                    Text("Buka Kasir")
                }
            }
        }
    } else {
        GlassCard(modifier = modifier) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Sesi Kasir Aktif", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Dibuka pada: ${formatDate(openSession.openedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Dibuka oleh: ${openSession.openedBy ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Text("Modal Awal: ${formatRp(openSession.openingAmount)}", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Penjualan Tunai Sesi Ini: ${formatRp(cashSales)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("Ekspektasi Kas Tunai: ${formatRp(expectedCash)}", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
                    Text("Tutup Kasir & Simpan Rekap")
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryList(sessions: List<CashSession>, modifier: Modifier = Modifier) {
    if (sessions.isEmpty()) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                "Belum ada riwayat sesi kasir.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    } else {
        LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(sessions, key = { it.id }) { session ->
                SessionHistoryItem(session = session, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun SessionHistoryItem(session: CashSession, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (session.status == "OPEN") "Aktif (Buka)" else "Ditutup",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (session.status == "OPEN") MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Buka: ${formatDate(session.openedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Oleh: ${session.openedBy ?: "-"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (session.closedAt != null) {
                    Text(
                        "Tutup: ${formatDate(session.closedAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Oleh: ${session.closedBy ?: "-"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text("Modal: ${formatRp(session.openingAmount)}", style = MaterialTheme.typography.bodySmall)
                if (session.status == "CLOSED") {
                    Text("Fisik: ${formatRp(session.closingAmount)}", style = MaterialTheme.typography.bodySmall)
                    Text("Ekspektasi: ${formatRp(session.expectedAmount)}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "Selisih: ${formatRp(session.difference)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (session.difference < 0) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
