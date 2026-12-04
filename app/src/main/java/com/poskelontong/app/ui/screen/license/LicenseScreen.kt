package com.poskelontong.app.ui.screen.license

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.poskelontong.app.BuildConfig
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.data.repository.LicenseRepository
import com.poskelontong.app.data.repository.LicenseResult
import com.poskelontong.app.ui.nav.NavRoute
import kotlinx.coroutines.launch

@Composable
fun LicenseScreen(
    navController: NavHostController,
    licenseRepo: LicenseRepository = AppModule.license(LocalContext.current)
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var code by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var messageType by remember { mutableStateOf("error") }

    val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID) ?: "unknown"

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = "Aktivasi Lisensi", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Masukkan kode lisensi untuk mengaktifkan aplikasi pada device ini.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = code,
            onValueChange = { code = it },
            label = { Text("Kode Lisensi") },
            placeholder = { Text("POS-XXXX-XXXX-XXXX") },
            keyboardOptions = KeyboardOptions.Default,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) }
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                scope.launch {
                    isLoading = true
                    val result = licenseRepo.activateLicense(code.trim(), deviceId)
                    isLoading = false
                    when (result) {
                        is LicenseResult.Success -> {
                            message = "Lisensi berhasil diaktivasi"
                            messageType = "success"
                            navController.navigate(NavRoute.setup) { popUpTo(NavRoute.splash) { inclusive = true } }
                        }
                        is LicenseResult.Error -> { message = result.message; messageType = "error" }
                        is LicenseResult.NoInternet -> { message = "Tidak ada internet. Aktivasi awal memerlukan koneksi."; messageType = "error" }
                    }
                }
            },
            enabled = !isLoading && code.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (isLoading) CircularProgressIndicator() else Text(text = "AKTIVASI")
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                try {
                    val encodedText = Uri.encode("Halo admin, saya ingin membeli lisensi POS Kelontong.")
                    val waUrl = "https://wa.me/${BuildConfig.ADMIN_WA}?text=$encodedText"
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(waUrl)))
                } catch (e: Exception) {
                    message = "Gagal membuka browser / WhatsApp: ${e.message}"
                    messageType = "error"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(text = "Beli Lisensi (WhatsApp Admin)") }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = {
                scope.launch {
                    isLoading = true
                    val result = licenseRepo.startTrial(deviceId)
                    isLoading = false
                    when (result) {
                        is LicenseResult.Success -> {
                            message = "Trial 7 hari aktif"; messageType = "success"
                            navController.navigate(NavRoute.setup) { popUpTo(NavRoute.splash) { inclusive = true } }
                        }
                        is LicenseResult.Error -> { message = result.message; messageType = "error" }
                        is LicenseResult.NoInternet -> { message = "Tidak ada internet. Klaim trial awal memerlukan koneksi."; messageType = "error" }
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(text = "Coba Gratis 7 Hari") }

        Spacer(modifier = Modifier.height(24.dp))

        if (message.isNotEmpty()) {
            val color = if (messageType == "success") Color(0xFF1DB954) else Color(0xFFCF6679)
            Text(text = message, color = color, style = MaterialTheme.typography.bodyLarge)
        }
    }
}