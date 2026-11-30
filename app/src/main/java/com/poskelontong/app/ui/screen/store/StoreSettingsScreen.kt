package com.poskelontong.app.ui.screen.store

import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.data.local.PosDatabase
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.repository.StoreRepository
import com.poskelontong.app.data.repository.UpdateRepository
import com.poskelontong.app.data.repository.UpdateResult
import com.poskelontong.app.data.repository.DownloadResult
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import com.poskelontong.app.ui.theme.ThemeController
import com.poskelontong.app.ui.theme.ThemeMode
import com.poskelontong.app.ui.theme.ThemeStyle
import com.poskelontong.app.ui.util.UppercaseKeyboard
import com.poskelontong.app.ui.util.NumericKeyboard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun StoreSettingsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val themeSettings by ThemeController.settings.collectAsState()
    val storeRepo = remember { StoreRepository(context) }
    val scope = rememberCoroutineScope()
    var currentStore by remember { mutableStateOf<Store?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf("") }

    // State cek update
    val updateRepo = remember { UpdateRepository(context) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<UpdateResult?>(null) }
    var downloadState by remember { mutableStateOf<DownloadResult?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                try {
                    PosDatabase.closeAndReset()
                    val dbFile = context.getDatabasePath("pos_kelontong_db")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        dbFile.outputStream().use { out -> input.copyTo(out) }
                    }
                    withContext(Dispatchers.Main) {
                        infoMessage = "Database berhasil dipulihkan. Silakan restart aplikasi."
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        infoMessage = "Gagal memulihkan database: ${e.message}"
                    }
                }
            }
        }
    }

    fun backupDatabase() {
        scope.launch(Dispatchers.IO) {
            try {
                val dbFile = context.getDatabasePath("pos_kelontong_db")
                val dir = File(context.getExternalFilesDir("backup"), "db").apply { mkdirs() }
                val out = File(dir, "pos_kelontong_${System.currentTimeMillis()}.db")
                dbFile.copyTo(out, overwrite = true)
                File(dbFile.path + "-wal").takeIf { it.exists() }?.copyTo(File(out.path + "-wal"), true)
                File(dbFile.path + "-shm").takeIf { it.exists() }?.copyTo(File(out.path + "-shm"), true)
                val uri = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", out)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/octet-stream"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                withContext(Dispatchers.Main) {
                    context.startActivity(Intent.createChooser(intent, "Bagikan Backup Database"))
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) { infoMessage = "Gagal backup: ${e.message}" }
            }
        }
    }

    LaunchedEffect(Unit) {
        currentStore = storeRepo.getStore()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Top Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { navController.popBackStack() }) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali")
            }
            Text(text = "Pengaturan Toko", style = MaterialTheme.typography.headlineSmall)
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Tampilan / Tema
        GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Tampilan", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))

                Text("Gaya", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
                SimpleSegmentedButtons(
                    options = listOf(
                        ThemeStyle.BAKERY.name to "Bakery",
                        ThemeStyle.GRADIENT_GLASS.name to "Gradient Glass"
                    ),
                    selected = themeSettings.style.name,
                    onSelectedChange = { value ->
                        runCatching { ThemeStyle.valueOf(value) }
                            .getOrNull()
                            ?.let { ThemeController.setStyle(context, it) }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("Mode", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(4.dp))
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
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Info Toko Card
        GlassCard(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Profil Toko", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Nama: ${currentStore?.name ?: "-"}", style = MaterialTheme.typography.bodyMedium)
                Text("Alamat: ${currentStore?.address ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("No HP / WA: ${currentStore?.phone ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Footer Struk: ${currentStore?.footer ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Nama Owner: ${currentStore?.ownerName ?: "-"}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Action Buttons
        Button(
            onClick = { showEditDialog = true },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text("Edit Identitas Toko")
        }

        Button(
            onClick = { showPinDialog = true },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text("Ubah PIN Owner & Kasir")
        }

        Button(
            onClick = { navController.navigate("printer") },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text("Pengaturan Printer")
        }

        OutlinedButton(
            onClick = { backupDatabase() },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text("Backup Database")
        }

        OutlinedButton(
            onClick = { restoreLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text("Pulihkan Database")
        }

        OutlinedButton(
            onClick = {},
            enabled = false,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text("Sync ke Google (Segera Hadir)")
        }

        OutlinedButton(
            onClick = {
                try {
                    val encoded = Uri.encode("Halo Admin POS Kelontong, saya membutuhkan bantuan terkait aplikasi.")
                    val url = "https://wa.me/${BuildConfig.ADMIN_WA}?text=$encoded"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                } catch (e: Exception) {
                    infoMessage = "Gagal membuka WhatsApp: ${e.message}"
                }
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
        ) {
            Text("Hubungi Admin Support (WhatsApp)")
        }

        Button(
            onClick = {
                isCheckingUpdate = true
                updateResult = null
                downloadState = null
                showUpdateDialog = true
                scope.launch {
                    updateResult = updateRepo.checkForUpdate()
                    isCheckingUpdate = false
                }
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            enabled = !isCheckingUpdate
        ) {
            Text(if (isCheckingUpdate) "Mengecek update..." else "Cek Update Aplikasi")
        }
        Text(
            "Versi saat ini: ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        if (infoMessage.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(infoMessage, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium)
        }
    }

    // Dialog Edit Toko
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
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Nama Toko *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Alamat") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("No HP / WA") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = footer, onValueChange = { footer = it }, label = { Text("Footer Struk") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = ownerName, onValueChange = { ownerName = it }, label = { Text("Nama Owner") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val existing = currentStore ?: Store()
                            val updated = existing.copy(
                                name = name.trim(),
                                address = address.trim().takeIf { it.isNotBlank() },
                                phone = phone.trim().takeIf { it.isNotBlank() },
                                footer = footer.trim().takeIf { it.isNotBlank() },
                                ownerName = ownerName.trim()
                            )
                            storeRepo.updateStore(updated)
                            currentStore = updated
                            showEditDialog = false
                            infoMessage = "Data toko berhasil diperbarui"
                        }
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showEditDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Ubah PIN
    if (showPinDialog) {
        var pinOwner by remember { mutableStateOf(currentStore?.pinOwner ?: "") }
        var pinCashier by remember { mutableStateOf(currentStore?.pinCashier ?: "") }
        var pinVisible by remember { mutableStateOf(false) }
        val pinTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation()
        val pinEye: @Composable () -> Unit = {
            IconButton(onClick = { pinVisible = !pinVisible }) {
                Icon(
                    if (pinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (pinVisible) "Sembunyikan PIN" else "Tampilkan PIN"
                )
            }
        }

        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Ubah PIN Keamanan") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    OutlinedTextField(
                        value = pinOwner,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinOwner = it },
                        label = { Text("PIN Owner (4-6 digit) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = pinTransformation,
                        trailingIcon = pinEye,
                        keyboardOptions = NumericKeyboard
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = pinCashier,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinCashier = it },
                        label = { Text("PIN Kasir (4-6 digit) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = pinTransformation,
                        trailingIcon = pinEye,
                        keyboardOptions = NumericKeyboard
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val existing = currentStore ?: Store()
                            val updated = existing.copy(
                                pinOwner = pinOwner,
                                pinCashier = pinCashier
                            )
                            storeRepo.updateStore(updated)
                            currentStore = updated
                            showPinDialog = false
                            infoMessage = "PIN berhasil diperbarui"
                        }
                    },
                    enabled = pinOwner.length in 4..6 && pinCashier.length in 4..6
                ) {
                    Text("Simpan PIN")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showPinDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    // Dialog Cek Update
    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { if (downloadState !is DownloadResult.Progress) showUpdateDialog = false },
            title = { Text("Update Aplikasi") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    when {
                        isCheckingUpdate -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                Spacer(Modifier.width(12.dp))
                                Text("Mengecek rilis terbaru...")
                            }
                        }
                        updateResult is UpdateResult.Error -> {
                            Text((updateResult as UpdateResult.Error).message, color = MaterialTheme.colorScheme.error)
                        }
                        updateResult is UpdateResult.UpToDate -> {
                            Text("Aplikasi sudah menggunakan versi terbaru (${BuildConfig.VERSION_NAME}).")
                        }
                        updateResult is UpdateResult.Available -> {
                            val rel = (updateResult as UpdateResult.Available).release
                            Text("Versi terbaru: ${rel.version}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Versi Anda: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Data toko, produk, transaksi, dan pelanggan Anda aman — pembaruan hanya mengganti aplikasi, bukan database.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.height(8.dp))
                            Text("Catatan rilis:", style = MaterialTheme.typography.labelMedium)
                            Text(rel.notes.take(500), style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(12.dp))
                            when (val d = downloadState) {
                                is DownloadResult.Progress -> {
                                    LinearProgressIndicator(progress = { d.percent / 100f }, modifier = Modifier.fillMaxWidth())
                                    Spacer(Modifier.height(4.dp))
                                    Text("Mengunduh... ${d.percent}%", style = MaterialTheme.typography.bodySmall)
                                }
                                is DownloadResult.Error -> Text(d.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                is DownloadResult.Success -> Text("Unduhan selesai. Siap dipasang.", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodySmall)
                                null -> {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                updateRepo.downloadApk(rel) { result ->
                                                    downloadState = result
                                                    if (result is DownloadResult.Success) updateRepo.installApk(result.file)
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Unduh & Pasang") }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                OutlinedButton(onClick = { showUpdateDialog = false }) { Text("Tutup") }
            }
        )
    }
}
