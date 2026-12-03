package com.poskelontong.app.ui.screen.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.poskelontong.app.data.PinHasher
import com.poskelontong.app.data.local.entity.Store
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import com.poskelontong.app.ui.util.rememberWindowWidth
import com.poskelontong.app.ui.util.supportsTwoPane
import com.poskelontong.app.ui.util.UppercaseKeyboard
import com.poskelontong.app.ui.util.NumericKeyboard
import kotlinx.coroutines.launch

data class Bank(val name: String = "", val accountNo: String = "", val accountName: String = "")

@Composable
fun SetupWizardScreen(navController: NavHostController) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val storeRepo = AppModule.store(context)
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(1) }

    // Step 1
    var storeName by remember { mutableStateOf("") }
    var storeAddress by remember { mutableStateOf("") }
    var storePhone by remember { mutableStateOf("") }
    var storeFooter by remember { mutableStateOf("") }
    var logoPath by remember { mutableStateOf<String?>(null) }

    // Step 2
    var ownerName by remember { mutableStateOf("") }
    var pinOwner by remember { mutableStateOf("") }
    var pinOwnerConfirm by remember { mutableStateOf("") }
    var pinCashier by remember { mutableStateOf("") }

    // Step 3
    var cashEnabled by remember { mutableStateOf(true) }
    var qrisEnabled by remember { mutableStateOf(true) }
    var transferEnabled by remember { mutableStateOf(true) }
    var qrisOwnerName by remember { mutableStateOf("") }
    var qrisPath by remember { mutableStateOf<String?>(null) }
    val banks = remember { mutableStateListOf<Bank>() }
    var newBankName by remember { mutableStateOf("") }
    var newBankNo by remember { mutableStateOf("") }
    var newBankNameOwner by remember { mutableStateOf("") }

    // Step 4
    var paperSize by remember { mutableStateOf("58mm") }
    var printerPaired by remember { mutableStateOf(false) }

    val canProceed by remember(storeName, ownerName, pinOwner, pinOwnerConfirm, step) {
        derivedStateOf {
            when (step) {
                1 -> storeName.isNotBlank()
                2 -> ownerName.isNotBlank() && pinOwner.length in 4..6 && pinOwner == pinOwnerConfirm
                3 -> true
                4 -> true
                else -> false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())) {
        Text(text = "Setup Toko", style = MaterialTheme.typography.headlineSmall)
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(4.dp), progress = { (step - 1) / 3f })
        Spacer(modifier = Modifier.height(8.dp))

        when (step) {
            1 -> Step1(storeName, { storeName = it }, storeAddress, { storeAddress = it }, storePhone, { storePhone = it }, storeFooter, { storeFooter = it }, logoPath, { logoPath = it })
            2 -> Step2(ownerName, { ownerName = it }, pinOwner, { pinOwner = it }, pinOwnerConfirm, { pinOwnerConfirm = it }, pinCashier, { pinCashier = it })
            3 -> Step3(
                cashEnabled, { cashEnabled = it }, qrisEnabled, { qrisEnabled = it }, transferEnabled, { transferEnabled = it },
                qrisOwnerName, { qrisOwnerName = it }, qrisPath, { qrisPath = it }, banks,
                newBankName, { newBankName = it }, newBankNo, { newBankNo = it }, newBankNameOwner, { newBankNameOwner = it },
                { banks.add(Bank(newBankName, newBankNo, newBankNameOwner)); newBankName = ""; newBankNo = ""; newBankNameOwner = "" },
                { i -> banks.removeAt(i) }
            )
            4 -> Step4(paperSize, { paperSize = it }, printerPaired, { printerPaired = it })
        }

        Spacer(modifier = Modifier.weight(1f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            if (step > 1) {
                TextButton(onClick = { step = step - 1 }) { Text("Sebelumnya") }
            }
            if (step < 4) {
                Button(onClick = { if (canProceed) step = step + 1 }, enabled = canProceed) { Text("Selanjutnya") }
            } else {
                Button(
                    onClick = {
                        scope.launch {
                            storeRepo.saveStore(
                                Store(
                                    id = Store.DEFAULT_ID,
                                    name = storeName,
                                    address = storeAddress,
                                    phone = storePhone,
                                    footer = storeFooter,
                                    logoPath = logoPath,
                                    qrisImagePath = qrisPath,
                                    ownerName = ownerName,
                                    pinOwner = PinHasher.hash(pinOwner),
                                    pinCashier = PinHasher.hash(if (pinCashier.isNotBlank()) pinCashier else "0000"),
                                    createdAt = System.currentTimeMillis()
                                )
                            )
                            // Simpan konfigurasi wizard yang sebelumnya hanya berupa flag UI.
                            val prefs = AppModule.settings(context)
                            prefs.cashEnabled = cashEnabled
                            prefs.qrisEnabled = qrisEnabled
                            prefs.transferEnabled = transferEnabled
                            prefs.qrisOwnerName = qrisOwnerName
                            prefs.setPaperSize(paperSize)
                            prefs.saveBanks(banks.map { com.poskelontong.app.data.BankAccount(it.name, it.accountNo, it.accountName) })
                            navController.navigate("pin") { popUpTo("setup") { inclusive = true } }
                        }
                    },
                    enabled = canProceed,
                    modifier = Modifier.fillMaxWidth()
                ) { Text("MULAI JUALAN") }
            }
        }
    }
}

@Composable
fun Step1(
    storeName: String, onStoreName: (String) -> Unit,
    address: String, onAddress: (String) -> Unit,
    phone: String, onPhone: (String) -> Unit,
    footer: String, onFooter: (String) -> Unit,
    logoPath: String?, onLogoPath: (String?) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Langkah 1: Identitas Toko", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(value = storeName, onValueChange = onStoreName, label = { Text("Nama Toko / Brand *") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = address, onValueChange = onAddress, label = { Text("Alamat") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = phone, onValueChange = onPhone, label = { Text("No HP / WA Toko") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = footer, onValueChange = onFooter, label = { Text("Footer Struk (Enter = baris baru)") }, modifier = Modifier.fillMaxWidth(), minLines = 2, maxLines = 5)
            Spacer(modifier = Modifier.height(16.dp))
            ImagePickerRow("Logo Toko", "logo", logoPath, onLogoPath)
        }
    }
}

@Composable
fun Step2(
    ownerName: String, onOwnerName: (String) -> Unit,
    pinOwner: String, onPinOwner: (String) -> Unit,
    pinOwnerConfirm: String, onPinOwnerConfirm: (String) -> Unit,
    pinCashier: String, onPinCashier: (String) -> Unit
) {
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
    GlassCard(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Langkah 2: Owner & Keamanan", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(value = ownerName, onValueChange = { onOwnerName(it.uppercase()) }, label = { Text("Nama Owner *") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = UppercaseKeyboard)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = pinOwner, onValueChange = onPinOwner, label = { Text("PIN Owner (4-6 digit) *") }, modifier = Modifier.fillMaxWidth(), visualTransformation = pinTransformation, trailingIcon = pinEye, keyboardOptions = NumericKeyboard)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = pinOwnerConfirm, onValueChange = onPinOwnerConfirm, label = { Text("Konfirmasi PIN Owner *") }, modifier = Modifier.fillMaxWidth(), visualTransformation = pinTransformation, trailingIcon = pinEye, keyboardOptions = NumericKeyboard)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = pinCashier, onValueChange = onPinCashier, label = { Text("PIN Kasir Pertama (opsional)") }, modifier = Modifier.fillMaxWidth(), visualTransformation = pinTransformation, trailingIcon = pinEye, keyboardOptions = NumericKeyboard)
        }
    }
}

@Composable
fun Step3(
    cashEnabled: Boolean, onCashEnabled: (Boolean) -> Unit,
    qrisEnabled: Boolean, onQrisEnabled: (Boolean) -> Unit,
    transferEnabled: Boolean, onTransferEnabled: (Boolean) -> Unit,
    qrisOwnerName: String, onQrisOwnerName: (String) -> Unit,
    qrisPath: String?, onQrisPath: (String?) -> Unit,
    banks: List<Bank>,
    newBankName: String, onNewBankName: (String) -> Unit,
    newBankNo: String, onNewBankNo: (String) -> Unit,
    newBankNameOwner: String, onNewBankNameOwner: (String) -> Unit,
    onAddBank: () -> Unit,
    onRemoveBank: (Int) -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Langkah 3: Pembayaran", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            SwitchRow(cashEnabled, onCashEnabled, "Tunai")
            SwitchRow(qrisEnabled, onQrisEnabled, "QRIS")
            SwitchRow(transferEnabled, onTransferEnabled, "Transfer Bank")
            Spacer(modifier = Modifier.height(12.dp))
            if (qrisEnabled) {
                OutlinedTextField(value = qrisOwnerName, onValueChange = onQrisOwnerName, label = { Text("Nama Pemilik QRIS") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                ImagePickerRow("Gambar QRIS", "qris", qrisPath, onQrisPath)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text("Rekening Transfer", style = MaterialTheme.typography.labelLarge)
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 120.dp)) {
                items(banks.size) { i ->
                    val bank = banks[i]
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(bank.name, style = MaterialTheme.typography.bodyMedium)
                            Text("${bank.accountNo} - ${bank.accountName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onRemoveBank(i) }) { Icon(Icons.Default.Delete, tint = MaterialTheme.colorScheme.error, contentDescription = null) }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            // Input bank: di layar sempit (HP portrait) field ditumpuk vertikal,
            // di layar lebar cukup satu baris.
            val width = rememberWindowWidth()
            if (width.supportsTwoPane) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = newBankName, onValueChange = onNewBankName, label = { Text("Nama Bank") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newBankNo, onValueChange = onNewBankNo, label = { Text("No Rek") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = newBankNameOwner, onValueChange = onNewBankNameOwner, label = { Text("Atas Nama") }, modifier = Modifier.weight(1f))
                    Button(onClick = onAddBank) { Icon(Icons.Default.Add, contentDescription = null) }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(value = newBankName, onValueChange = onNewBankName, label = { Text("Nama Bank") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = newBankNo, onValueChange = onNewBankNo, label = { Text("No Rek") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(value = newBankNameOwner, onValueChange = onNewBankNameOwner, label = { Text("Atas Nama") }, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = onAddBank, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, contentDescription = null); Spacer(Modifier.width(6.dp)); Text("Tambah Rekening") }
                }
            }
        }
    }
}

@Composable
fun Step4(paperSize: String, onPaperSize: (String) -> Unit, printerPaired: Boolean, onPrinterPaired: (Boolean) -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Langkah 4: Perangkat", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            SimpleSegmentedButtons(
                options = listOf("58mm" to "58mm", "80mm" to "80mm"),
                selected = paperSize,
                onSelectedChange = { onPaperSize(it) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Printer Bluetooth: ${if (printerPaired) "Terpair" else "Belum dipair"}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Button(onClick = { onPrinterPaired(true) }) { Text("Pair & Test Print") }
            }
        }
    }
}

@Composable
fun SwitchRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Baris pemilih gambar (logo / QRIS): thumbnail + tombol pilih dari galeri. Gambar disalin ke penyimpanan app. */
@Composable
fun ImagePickerRow(label: String, fileKey: String, path: String?, onPath: (String?) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var failed by remember { mutableStateOf(false) }
    val launcher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.poskelontong.app.ui.util.ImageStore.saveFromUri(context, uri, fileKey)
                }
                failed = saved == null
                if (saved != null) onPath(saved)
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (!path.isNullOrBlank()) {
            coil.compose.AsyncImage(
                model = java.io.File(path),
                contentDescription = label,
                modifier = Modifier.size(64.dp),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit
            )
        } else {
            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(48.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label)
            Button(onClick = {
                launcher.launch(androidx.activity.result.PickVisualMediaRequest(
                    androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                ))
            }) { Text(if (path.isNullOrBlank()) "Pilih Gambar" else "Ganti Gambar") }
            if (failed) Text("Gagal membaca gambar", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
