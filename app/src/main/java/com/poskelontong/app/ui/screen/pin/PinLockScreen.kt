package com.poskelontong.app.ui.screen.pin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.platform.LocalContext
import com.poskelontong.app.data.PinHasher
import com.poskelontong.app.data.SessionManager
import com.poskelontong.app.data.UserRole
import com.poskelontong.app.data.repository.StoreRepository
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.nav.NavRoute
import com.poskelontong.app.ui.theme.GlassCard
import com.poskelontong.app.ui.theme.SimpleSegmentedButtons
import com.poskelontong.app.ui.util.NumericKeyboard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PinLockScreen(navController: NavHostController) {
    val context = LocalContext.current
    val storeRepo = remember { AppModule.store(context) }
    val session = remember { AppModule.session(context) }
    var pin by remember { mutableStateOf("") }
    var pinVisible by remember { mutableStateOf(false) }
    var role by remember { mutableStateOf("OWNER") }
    var attempts by remember { mutableIntStateOf(session.failedAttempts) }
    var lockedUntil by remember { mutableStateOf(session.lockedUntil) }
    var message by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val locked = lockedUntil > System.currentTimeMillis()

    // Hitung mundur kunci dari waktu tersimpan (tetap berlaku setelah aplikasi dibuka ulang).
    LaunchedEffect(lockedUntil) {
        if (lockedUntil <= 0L) return@LaunchedEffect
        val remaining = lockedUntil - System.currentTimeMillis()
        if (remaining > 0) delay(remaining)
        session.clearFailedAttempts()
        attempts = 0
        lockedUntil = 0L
        message = ""
    }

    // Migrasi diam-diam: PIN plaintext dari versi lama diubah menjadi hash.
    LaunchedEffect(Unit) {
        val store = storeRepo.getStore() ?: return@LaunchedEffect
        if (!PinHasher.isHashed(store.pinOwner) || !PinHasher.isHashed(store.pinCashier)) {
            runCatching {
                storeRepo.updateStore(
                    store.copy(
                        pinOwner = if (PinHasher.isHashed(store.pinOwner)) store.pinOwner else PinHasher.hash(store.pinOwner),
                        pinCashier = if (PinHasher.isHashed(store.pinCashier)) store.pinCashier else PinHasher.hash(store.pinCashier)
                    )
                )
            }
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "Masukkan PIN", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(16.dp))

            SimpleSegmentedButtons(
                options = listOf("OWNER" to "Owner", "CASHIER" to "Kasir"),
                selected = role,
                onSelectedChange = { role = it },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = pin,
                onValueChange = { if (it.length <= 6 && it.all { c -> c.isDigit() }) pin = it },
                label = { Text("PIN (4-6 digit)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
                visualTransformation = if (pinVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { pinVisible = !pinVisible }) {
                        Icon(
                            if (pinVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (pinVisible) "Sembunyikan PIN" else "Tampilkan PIN"
                        )
                    }
                },
                keyboardOptions = NumericKeyboard
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    scope.launch {
                        attemptLogin(
                            storeRepo, session, navController, pin, role,
                            { attempts = it },
                            { lockedUntil = it }, { message = it }
                        )
                    }
                },
                enabled = pin.length >= 4 && !locked,
                modifier = Modifier.fillMaxWidth()
            ) { Text("MASUK") }

            if (message.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = message,
                    color = if (locked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            if (locked) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Kunci 30 detik. Salah $attempts kali.",
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private suspend fun attemptLogin(
    storeRepo: StoreRepository,
    session: SessionManager,
    navController: NavHostController,
    pin: String,
    role: String,
    setAttempts: (Int) -> Unit,
    setLockedUntil: (Long) -> Unit,
    setMessage: (String) -> Unit
) {
    val store = storeRepo.getStore()
    val expectedPin = if (role == "OWNER") {
        store?.pinOwner ?: PinHasher.hash("1234")
    } else {
        store?.pinCashier ?: PinHasher.hash("0000")
    }

    val isValid = PinHasher.matches(pin, expectedPin)
    if (isValid) {
        session.clearFailedAttempts()
        setAttempts(0)
        setLockedUntil(0L)
        setMessage("")
        val userRole = if (role == "OWNER") UserRole.OWNER else UserRole.CASHIER
        session.login(userRole, if (userRole == UserRole.OWNER) store?.ownerName.orEmpty() else "Kasir")
        navController.navigate(NavRoute.dashboard) {
            popUpTo(NavRoute.pin) { inclusive = true }
        }
    } else {
        val newAttempts = session.recordFailedAttempt()
        setAttempts(newAttempts)
        if (newAttempts >= SessionManager.MAX_ATTEMPTS) {
            setLockedUntil(session.lockedUntil)
            setMessage("Salah ${SessionManager.MAX_ATTEMPTS} kali. Kunci 30 detik.")
        } else {
            setMessage("PIN salah. ${SessionManager.MAX_ATTEMPTS - newAttempts} percobaan tersisa.")
        }
    }
}