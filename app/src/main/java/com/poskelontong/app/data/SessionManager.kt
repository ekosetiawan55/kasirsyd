package com.poskelontong.app.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class UserRole { OWNER, CASHIER }

/**
 * Sesi login lokal. Role disimpan agar navigasi dan business logic dapat
 * memvalidasi hak akses (bukan sekadar menyembunyikan tombol di UI).
 */
class SessionManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pos_session", Context.MODE_PRIVATE)

    private val _role = MutableStateFlow(loadRole())
    val role: StateFlow<UserRole?> = _role

    private val _cashierName = MutableStateFlow(prefs.getString(KEY_NAME, null))
    val cashierName: StateFlow<String?> = _cashierName

    private fun loadRole(): UserRole? = prefs.getString(KEY_ROLE, null)?.let {
        runCatching { UserRole.valueOf(it) }.getOrNull()
    }

    val isLoggedIn: Boolean get() = _role.value != null

    fun login(role: UserRole, name: String) {
        prefs.edit {
            putString(KEY_ROLE, role.name)
            putString(KEY_NAME, name)
            putLong(KEY_LOGIN_AT, System.currentTimeMillis())
        }
        _role.value = role
        _cashierName.value = name
    }

    fun logout() {
        prefs.edit { remove(KEY_ROLE); remove(KEY_NAME); remove(KEY_LOGIN_AT) }
        _role.value = null
        _cashierName.value = null
    }

    fun requireOwner() {
        check(_role.value == UserRole.OWNER) { "Aksi ini hanya tersedia untuk Owner." }
    }

    val loginAt: Long get() = prefs.getLong(KEY_LOGIN_AT, 0L)

    // --- Anti brute-force PIN (bertahan walau aplikasi ditutup) ---
    val failedAttempts: Int get() = prefs.getInt(KEY_FAILED_ATTEMPTS, 0)
    val lockedUntil: Long get() = prefs.getLong(KEY_LOCKED_UNTIL, 0L)

    fun isLocked(now: Long = System.currentTimeMillis()): Boolean = lockedUntil > now

    /** Catat percobaan PIN salah. Percobaan ke-3 mengunci selama 30 detik. */
    fun recordFailedAttempt(now: Long = System.currentTimeMillis()): Int {
        val attempts = failedAttempts + 1
        prefs.edit {
            putInt(KEY_FAILED_ATTEMPTS, attempts)
            if (attempts >= MAX_ATTEMPTS) putLong(KEY_LOCKED_UNTIL, now + LOCK_MILLIS)
        }
        return attempts
    }

    fun clearFailedAttempts() {
        prefs.edit {
            putInt(KEY_FAILED_ATTEMPTS, 0)
            putLong(KEY_LOCKED_UNTIL, 0L)
        }
    }

    companion object {
        private const val KEY_ROLE = "role"
        private const val KEY_NAME = "name"
        private const val KEY_LOGIN_AT = "login_at"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKED_UNTIL = "locked_until"
        const val MAX_ATTEMPTS = 3
        const val LOCK_MILLIS = 30_000L
    }
}
