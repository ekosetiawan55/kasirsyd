package com.poskelontong.app.ui.screen.store

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.data.repository.StoreRepository
import com.poskelontong.app.ui.theme.GlassCard
import kotlinx.coroutines.launch

@Composable
fun StoreSettingsScreen(navController: NavHostController) {
    val context = LocalContext.current
    val storeRepo = remember { StoreRepository(context) }
    val scope = rememberCoroutineScope()
    var currentStore by remember { mutableStateOf<Store?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var infoMessage by remember { mutableStateOf("") }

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
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = pinCashier,
                        onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pinCashier = it },
                        label = { Text("PIN Kasir (4-6 digit) *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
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
}
