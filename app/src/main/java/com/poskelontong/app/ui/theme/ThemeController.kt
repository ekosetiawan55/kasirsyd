package com.poskelontong.app.ui.theme

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Gaya tampilan aplikasi. Bakery adalah tema lama (default). */
enum class ThemeStyle {
    BAKERY,
    GRADIENT_GLASS,
    MIDNIGHT_GLASS,
    WARM_PAPER,
    NEON_KASIR
}

/** Mode warna: mengikuti sistem atau dipaksa terang/gelap. */
enum class ThemeMode { LIGHT, DARK, SYSTEM }

data class ThemeSettings(
    val style: ThemeStyle = ThemeStyle.BAKERY,
    val mode: ThemeMode = ThemeMode.LIGHT
)

/**
 * Pengaturan tema disimpan lokal via SharedPreferences (tanpa migrasi database).
 * StateFlow membuat perubahan langsung terlihat di seluruh aplikasi tanpa restart.
 */
object ThemeController {
    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_STYLE = "theme_style"
    private const val KEY_MODE = "theme_mode"

    private val _settings = MutableStateFlow(ThemeSettings())
    val settings: StateFlow<ThemeSettings> = _settings.asStateFlow()

    private var isInitialized = false

    fun init(context: Context) {
        if (isInitialized) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val style = parseStyle(prefs.getString(KEY_STYLE, ThemeStyle.BAKERY.name))
        val mode = parseMode(prefs.getString(KEY_MODE, ThemeMode.LIGHT.name))
        _settings.value = ThemeSettings(style, mode)
        isInitialized = true
    }

    fun setStyle(context: Context, style: ThemeStyle) {
        persist(context, KEY_STYLE, style.name)
        _settings.value = _settings.value.copy(style = style)
    }

    fun setMode(context: Context, mode: ThemeMode) {
        persist(context, KEY_MODE, mode.name)
        _settings.value = _settings.value.copy(mode = mode)
    }

    /** Resolve mode sistem ke nilai boolean dark yang dipakai MaterialTheme. */
    @Composable
    fun rememberIsDarkTheme(): Boolean {
        val current by settings.collectAsState()
        val systemDark = isSystemInDarkTheme()
        return when (current.mode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> systemDark
        }
    }

    private fun persist(context: Context, key: String, value: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(key, value)
            .apply()
    }

    private fun parseStyle(value: String?): ThemeStyle =
        runCatching { ThemeStyle.valueOf(value.orEmpty()) }.getOrDefault(ThemeStyle.BAKERY)

    private fun parseMode(value: String?): ThemeMode =
        runCatching { ThemeMode.valueOf(value.orEmpty()) }.getOrDefault(ThemeMode.LIGHT)
}
