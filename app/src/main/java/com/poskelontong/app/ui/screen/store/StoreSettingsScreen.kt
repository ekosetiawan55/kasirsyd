package com.poskelontong.app.ui.screen.store

import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.MainActivity
import com.poskelontong.app.data.PinHasher
import com.poskelontong.app.data.local.PosDatabase
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.repository.DownloadResult
import com.poskelontong.app.data.repository.UpdateRepository
import com.poskelontong.app.data.repository.UpdateResult
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.nav.NavRoute
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import com.poskelontong.app.ui.theme.ThemeController
import com.poskelontong.app.ui.theme.ThemeMode
import com.poskelontong.app.ui.theme.ThemeStyle
import com.poskelontong.app.ui.util.NumericKeyboard
import com.poskelontong.app.ui.util.formatDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun StoreSettingsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val themeSettings by ThemeController.settings.collectAsState()
    val storeRepo = remember { AppModule.store(context) }
    val settings = remember { AppModule.settings(context) }
    val session = remember { AppModule.session(context) }
    val updateRepo = remember { UpdateRepository(context) }
    val scope = rememberCoroutineScope()

    var currentStore by remember { mutableStateOf<Store?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var showBackupConfirm by remember { mutableStateOf(false) }

    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateResult?>(null) }
    var downloadState by remember { mutableStateOf<DownloadResult?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    var pendingRestore by remember { mutableStateOf<File?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    val paperSize by settings.paperSize.collectAsStateWithLifecycle()

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val temp = File(context.cacheDir, "restore_candidate.db")
                try {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        temp.outputStream().use { out -> input.copyTo(out) }
                    }
                    val problem = validateBackup(temp)
                    withContext(Dispatchers.Main) {
                        if (problem == null) {
                            pendingRestore = temp
                            showRestoreConfirm = true
                        } else {
                            errorMessage = "File backup tidak valid: $problem"
                        }
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) { errorMessage = "Gagal membaca file: ${e.message}" }
                }
            }
        }
    }

    fun backupDatabase() {
        scope.launch(Dispatchers.IO) {
            try {
                // Checkpoint WAL agar file DB konsisten sebelum disalin.
                val db = PosDatabase.getDatabase(context)
                db.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(TRUNCATE)").use { it.moveToFirst() }
                val source = context.getDatabasePath("pos_kelontong_db")
                val dir = File(context.getExternalFilesDir("backup"), "db").apply { mkdirs() }
                val out = File(dir, "pos_kelontong_${System.currentTimeMillis()}.db")
                source.copyTo(out, overwrite = true)
                val problem = validateBackup(out)
                if (problem != null) {
                    withContext(Dispatchers.Main) { errorMessage = "Backup gagal diverifikasi: $problem" }
                    return@launch
                }
                settings.lastBackupAt = System.currentTimeMillis()
                val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", out)
                withContext(Dispatchers.Main) {
                    infoMessage = "Backup valid dibuat (${formatDate(settings.lastBackupAt)})."
                    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                        type = "application/octet-stream"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "Backup database POS Kelontong")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }, "Bagikan Backup Database"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { errorMessage = "Gagal backup: ${e.message}" }
            }
        }
    }

    fun performRestore(file: File) {
        scope.launch(Dispatchers.IO) {
            try {
                PosDatabase.closeAndReset()
                AppModule.clearRepositories()
                val target = context.getDatabasePath("pos_kelontong_db")
                file.copyTo(target, overwrite = true)
                File(target.path + "-wal").delete()
                File(target.path + "-shm").delete()
                withContext(Dispatchers.Main) {
                    infoMessage = "Database berhasil dipulihkan. Aplikasi akan dimulai ulang."
                    val intent = Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    }
                    context.startActivity(intent)
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { errorMessage = "Gagal memulihkan database: ${e.message}" }
            }
        }
    }

    LaunchedEffect(Unit) { currentStore = storeRepo.getStore() }

    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Kembali")
            }
            Text("Pengaturan", style = MaterialTheme.typography.headlineSmall)
        }
        Spacer(Modifier.height(12.dp))

        // Tampilan / Tema — memakai ThemeController (satu sumber kebenaran tema)
        GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Tampilan", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))

                Text("Gaya", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        ThemeStyle.BAKERY.name to "Bakery",
                        ThemeStyle.GRADIENT_GLASS.name to "Glass",
                        ThemeStyle.MIDNIGHT_GLASS.name to "Midnight",
                        ThemeStyle.WARM_PAPER.name to "Warm Paper",
                        ThemeStyle.NEON_KASIR.name to "Neon"
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = themeSettings.style.name == value,
                            onClick = {
                                runCatching { ThemeStyle.valueOf(value) }
                                    .getOrNull()
                                    ?.let { ThemeController.setStyle(context, it) }
                            },
                            label = { Text(label) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Text("Mode Warna", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                SimpleSegmentedButtons(
                    options = listOf(
                        ThemeMode.LIGHT.name to "Terang",
                        ThemeMode.DARK.name to "Gelap",
                        ThemeMode.SYSTEM.name to "Sistem"
                    ),
                    selected = themeSettings.mode.name,
                    onSelectedChange = { value ->
                        runCatching { ThemeMode.valueOf(value) }
                            .getOrNull()
                            ?.let { ThemeController.setMode(context, it) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(12.dp))
                Text("Ukuran Kertas Printer", style = MaterialTheme.typography.labelMedium)
                SimpleSegmentedButtons(
                    options = listOf("58mm" to "58 mm", "80mm" to "80 mm"),
                    selected = paperSize,
                    onSelectedChange = { settings.setPaperSize(it) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Info Toko Card
        GlassCard(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text("Profil Toko", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("Nama: ${currentStore?.name ?: "-"}", style = MaterialTheme.typography.bodyMedium)
                Text("Alamat: ${currentStore?.address ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("No HP / WA: ${currentStore?.phone ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Footer Struk: ${currentStore?.footer ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Owner: ${currentStore?.ownerName ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))

        // Logo toko & gambar QRIS
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Logo & QRIS", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                com.poskelontong.app.ui.screen.setup.ImagePickerRow("Logo Toko", "logo", currentStore?.logoPath) { path ->
                    scope.launch {
                        val updated = (currentStore ?: Store()).copy(logoPath = path)
                        storeRepo.updateStore(updated); currentStore = updated
                        infoMessage = "Logo toko disimpan"
                    }
                }
                Spacer(Modifier.height(10.dp))
                com.poskelontong.app.ui.screen.setup.ImagePickerRow("Gambar QRIS", "qris", currentStore?.qrisImagePath) { path ->
                    scope.launch {
                        val updated = (currentStore ?: Store()).copy(qrisImagePath = path)
                        storeRepo.updateStore(updated); currentStore = updated
                        infoMessage = "Gambar QRIS disimpan"
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // Metode pembayaran & akun
        GlassCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Metode Pembayaran", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Tunai", Modifier.weight(1f))
                    Switch(settings.cashEnabled, { settings.cashEnabled = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("QRIS", Modifier.weight(1f))
                    Switch(settings.qrisEnabled, { settings.qrisEnabled = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Transfer Bank", Modifier.weight(1f))
                    Switch(settings.transferEnabled, { settings.transferEnabled = it })
                }
                if (settings.qrisEnabled) {
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = settings.qrisOwnerName,
                        onValueChange = { settings.qrisOwnerName = it },
                        label = { Text("Nama Pemilik QRIS") }, modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    Text("QRIS statis ditampilkan sebagai referensi; verifikasi pembayaran tetap dilakukan manual oleh kasir.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                val banks = settings.getBanks()
                if (banks.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Rekening Transfer:", style = MaterialTheme.typography.labelMedium)
                    banks.forEach { b -> Text("${b.name} • ${b.number} • ${b.holder}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        Button(onClick = { showEditDialog = true }, Modifier.fillMaxWidth()) { Text("Edit Identitas Toko") }
        OutlinedButton(onClick = { showPinDialog = true }, Modifier.fillMaxWidth()) { Text("Ubah PIN Owner & Kasir") }
        OutlinedButton(onClick = { navController.navigate("printer") }, Modifier.fillMaxWidth()) { Text("Pengaturan Printer") }
        OutlinedButton(onClick = { navController.navigate(NavRoute.transactions) }, Modifier.fillMaxWidth()) { Text("Riwayat Transaksi") }
        OutlinedButton(onClick = { navController.navigate(NavRoute.sync) }, Modifier.fillMaxWidth()) { Text("Google Sync — Coming Soon") }
        OutlinedButton(onClick = { showBackupConfirm = true }, Modifier.fillMaxWidth()) { Text("Backup Database") }
        OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("*/*")) }, Modifier.fillMaxWidth()) { Text("Pulihkan Database") }
        OutlinedButton(onClick = {
            session.logout()
            navController.navigate(NavRoute.pin) { popUpTo(NavRoute.dashboard) { inclusive = true } }
        }, Modifier.fillMaxWidth()) { Text("Kunci Layar / Ganti Pengguna") }
        OutlinedButton(onClick = {
            try {
                val msg = Uri.encode("Halo Admin POS Kelontong, saya membutuhkan bantuan terkait aplikasi.")
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/${BuildConfig.ADMIN_WA}?text=$msg")))
            } catch (e: Exception) { errorMessage = "Gagal membuka WhatsApp: ${e.message}" }
        }, Modifier.fillMaxWidth()) { Text("Hubungi Admin Support") }

        Button(onClick = {
            isCheckingUpdate = true; updateResult = null; downloadState = null; showUpdateDialog = true
            scope.launch { updateResult = updateRepo.checkForUpdate(); isCheckingUpdate = false }
        }, Modifier.fillMaxWidth(), enabled = !isCheckingUpdate) {
            Text(if (isCheckingUpdate) "Mengecek update..." else "Cek Update Aplikasi")
        }
        Text("Versi: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (settings.lastBackupAt > 0) {
            Text("Backup terakhir: ${formatDate(settings.lastBackupAt)}", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (infoMessage.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(infoMessage, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }
        if (errorMessage.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(currentStore?.name ?: "") }
        var address by remember { mutableStateOf(currentStore?.address ?: "") }
        var phone by remember { mutableStateOf(currentStore?.phone ?: "") }
        var footer by remember { mutableStateOf(currentStore?.footer ?: "") }
        var ownerName by remember { mutableStateOf(currentStore?.ownerName ?: "") }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Identitas Toko") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nama Toko *") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(address, { address = it }, label = { Text("Alamat") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(phone, { phone = it }, label = { Text("No HP / WA") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(footer, { footer = it }, label = { Text("Footer Struk (Enter = baris baru)") }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 5)
                    OutlinedTextField(ownerName, { ownerName = it }, label = { Text("Nama Owner") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val updated = (currentStore ?: Store()).copy(
                            name = name.trim(), address = address.trim().takeIf { it.isNotBlank() },
                            phone = phone.trim().takeIf { it.isNotBlank() }, footer = footer.lines().map { it.trim() }.filter { it.isNotEmpty() }.joinToString("\n").takeIf { it.isNotBlank() },
                            ownerName = ownerName.trim()
                        )
                        storeRepo.updateStore(updated); currentStore = updated; showEditDialog = false
                        infoMessage = "Data toko diperbarui"
                    }
                }, enabled = name.isNotBlank()) { Text("Simpan") }
            },
            dismissButton = { OutlinedButton(onClick = { showEditDialog = false }) { Text("Batal") } }
        )
    }

    if (showPinDialog) {
        // PIN lama tidak ditampilkan (sudah berupa hash). Kosongkan field bila tidak ingin diubah.
        var pinOwner by remember { mutableStateOf("") }
        var pinCashier by remember { mutableStateOf("") }
        var visible by remember { mutableStateOf(false) }
        val transformation = if (visible) VisualTransformation.None else PasswordVisualTransformation()
        val ownerValid = pinOwner.isBlank() || pinOwner.length in 4..6
        val cashierValid = pinCashier.isBlank() || pinCashier.length in 4..6
        val canSave = ownerValid && cashierValid && (pinOwner.isNotBlank() || pinCashier.isNotBlank())
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Ubah PIN") },
            text = {
                Column(Modifier.fillMaxWidth()) {
                    Text(
                        "Isi hanya PIN yang ingin diganti. PIN disimpan sebagai hash, bukan teks polos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(pinOwner, { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinOwner = it },
                        label = { Text("PIN Owner Baru (4-6 digit)") }, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = transformation,
                        trailingIcon = { IconButton(onClick = { visible = !visible }) { Icon(if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Tampilkan") } },
                        keyboardOptions = NumericKeyboard)
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(pinCashier, { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinCashier = it },
                        label = { Text("PIN Kasir Baru (4-6 digit)") }, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = transformation, keyboardOptions = NumericKeyboard)
                }
            },
            confirmButton = {
                Button(onClick = {
                    scope.launch {
                        val current = currentStore ?: Store()
                        val updated = current.copy(
                            pinOwner = if (pinOwner.isNotBlank()) PinHasher.hash(pinOwner) else current.pinOwner,
                            pinCashier = if (pinCashier.isNotBlank()) PinHasher.hash(pinCashier) else current.pinCashier
                        )
                        storeRepo.updateStore(updated); currentStore = updated; showPinDialog = false
                        infoMessage = "PIN berhasil diperbarui"
                    }
                }, enabled = canSave) { Text("Simpan") }
            },
            dismissButton = { OutlinedButton(onClick = { showPinDialog = false }) { Text("Batal") } }
        )
    }

    if (showBackupConfirm) {
        AlertDialog(
            onDismissRequest = { showBackupConfirm = false },
            title = { Text("Backup Database") },
            text = { Text("File backup berisi seluruh data toko, produk, transaksi, dan pelanggan. Simpan di tempat aman.") },
            confirmButton = { Button(onClick = { showBackupConfirm = false; backupDatabase() }) { Text("Buat & Bagikan") } },
            dismissButton = { OutlinedButton(onClick = { showBackupConfirm = false }) { Text("Batal") } }
        )
    }

    if (showRestoreConfirm && pendingRestore != null) {
        val file = pendingRestore!!
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false; pendingRestore = null },
            title = { Text("Pulihkan Database?") },
            text = { Text("PERINGATAN: seluruh data saat ini akan DIGANTI oleh isi file backup. Proses ini tidak dapat dibatalkan. Pastikan Anda sudah membuat backup data terkini.") },
            confirmButton = { Button(onClick = { showRestoreConfirm = false; performRestore(file) }) { Text("Ya, Pulihkan") } },
            dismissButton = { OutlinedButton(onClick = { showRestoreConfirm = false; pendingRestore = null }) { Text("Batal") } }
        )
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { if (downloadState !is DownloadResult.Progress) showUpdateDialog = false },
            title = { Text("Update Aplikasi") },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    when {
                        isCheckingUpdate -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(Modifier.size(24.dp)); Spacer(Modifier.width(12.dp)); Text("Mengecek rilis terbaru...")
                        }
                        updateResult is UpdateResult.Error -> Text((updateResult as UpdateResult.Error).message, color = MaterialTheme.colorScheme.error)
                        updateResult is UpdateResult.UpToDate -> Text("Aplikasi sudah menggunakan versi terbaru (${BuildConfig.VERSION_NAME}).")
                        updateResult is UpdateResult.Available -> {
                            val rel = (updateResult as UpdateResult.Available).release
                            Text("Versi terbaru: ${rel.version}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Catatan: ${rel.notes.take(400)}", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            when (val d = downloadState) {
                                is DownloadResult.Progress -> {
                                    LinearProgressIndicator({ d.percent / 100f }, Modifier.fillMaxWidth())
                                    Text("Mengunduh ${d.percent}%", style = MaterialTheme.typography.bodySmall)
                                }
                                is DownloadResult.Error -> Text(d.message, color = MaterialTheme.colorScheme.error)
                                is DownloadResult.Success -> Text("Unduhan selesai, siap dipasang.", color = MaterialTheme.colorScheme.primary)
                                null -> Button(onClick = {
                                    scope.launch {
                                        updateRepo.downloadApk(rel) { result ->
                                            downloadState = result
                                            if (result is DownloadResult.Success) updateRepo.installApk(result.file)
                                        }
                                    }
                                }, Modifier.fillMaxWidth()) { Text("Unduh & Pasang") }
                            }
                        }
                    }
                }
            },
            confirmButton = { OutlinedButton(onClick = { showUpdateDialog = false }) { Text("Tutup") } }
        )
    }
}

/** Validasi file backup: harus SQLite dengan integritas OK dan versi skema yang dikenal. */
private fun validateBackup(file: File): String? {
    if (!file.exists() || file.length() < 4096) return "file kosong atau terlalu kecil"
    return try {
        val db = SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
        db.use {
            val integrity = it.rawQuery("PRAGMA integrity_check", null).use { c ->
                if (c.moveToFirst()) c.getString(0) else "unknown"
            }
            if (!integrity.equals("ok", ignoreCase = true)) return "integrity_check: $integrity"
            val version = it.rawQuery("PRAGMA user_version", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else -1
            }
            if (version !in 1..4) return "versi skema tidak dikenal ($version)"
            val tables = it.rawQuery("SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='transactions'", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
            if (tables == 0) return "tabel transaksi tidak ditemukan"
        }
        null
    } catch (e: Exception) {
        "gagal dibaca sebagai SQLite (${e.message})"
    }
}
