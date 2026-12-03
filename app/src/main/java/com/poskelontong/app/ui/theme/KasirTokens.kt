package com.poskelontong.app.ui.theme

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * Warna semantik kecil di luar MaterialTheme supaya status stok, uang, dan
 * pembatalan punya arti yang konsisten di seluruh aplikasi.
 */
object KasirStatus {
    val success: Color
        @Composable get() = if (LocalAppDarkTheme.current) Color(0xFF7BE3A4) else Color(0xFF1F8A4C)

    val warning: Color
        @Composable get() = if (LocalAppDarkTheme.current) Color(0xFFFFC66D) else Color(0xFFB26A00)

    val danger: Color
        @Composable get() = if (LocalAppDarkTheme.current) Color(0xFFFFB4AB) else Color(0xFFC0392B)
}

/** Menghormati pengaturan "Hapus animasi" / animasi transisi 0 di perangkat. */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.TRANSITION_ANIMATION_SCALE,
                1f
            ) == 0f
        }.getOrDefault(false)
    }
}
