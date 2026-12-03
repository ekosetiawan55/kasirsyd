package com.poskelontong.app.data

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

data class BankAccount(val name: String, val number: String, val holder: String)

/**
 * Pengaturan aplikasi yang tidak termasuk skema database (aman untuk upgrade).
 * Semua nilai tersimpan lokal — aplikasi tetap offline-first.
 */
class SettingsManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pos_settings", Context.MODE_PRIVATE)

    private val _paperSize = MutableStateFlow(prefs.getString(KEY_PAPER, "58mm") ?: "58mm")
    val paperSize: StateFlow<String> = _paperSize

    fun setPaperSize(size: String) {
        prefs.edit { putString(KEY_PAPER, size) }
        _paperSize.value = size
    }

    var cashEnabled: Boolean
        get() = prefs.getBoolean(KEY_CASH, true)
        set(value) = prefs.edit { putBoolean(KEY_CASH, value) }

    var qrisEnabled: Boolean
        get() = prefs.getBoolean(KEY_QRIS, true)
        set(value) = prefs.edit { putBoolean(KEY_QRIS, value) }

    var transferEnabled: Boolean
        get() = prefs.getBoolean(KEY_TRANSFER, true)
        set(value) = prefs.edit { putBoolean(KEY_TRANSFER, value) }

    var qrisOwnerName: String
        get() = prefs.getString(KEY_QRIS_OWNER, "") ?: ""
        set(value) = prefs.edit { putString(KEY_QRIS_OWNER, value) }

    /** Model grafik laporan yang dipilih owner: "BAR" (batang) atau "LINE" (garis). */
    var chartStyle: String
        get() = prefs.getString("chart_style", "BAR") ?: "BAR"
        set(value) = prefs.edit { putString("chart_style", value) }

    var logoPath: String?
        get() = prefs.getString(KEY_LOGO, null)
        set(value) = prefs.edit { putString(KEY_LOGO, value) }

    var qrisImagePath: String?
        get() = prefs.getString(KEY_QRIS_IMAGE, null)
        set(value) = prefs.edit { putString(KEY_QRIS_IMAGE, value) }

    var lastBackupAt: Long
        get() = prefs.getLong(KEY_LAST_BACKUP, 0L)
        set(value) = prefs.edit { putLong(KEY_LAST_BACKUP, value) }

    /** Alamat MAC printer Bluetooth yang terakhir dipilih. */
    var printerAddress: String?
        get() = prefs.getString(KEY_PRINTER_ADDRESS, null)
        set(value) = prefs.edit { putString(KEY_PRINTER_ADDRESS, value) }

    var printerName: String?
        get() = prefs.getString(KEY_PRINTER_NAME, null)
        set(value) = prefs.edit { putString(KEY_PRINTER_NAME, value) }

    fun getBanks(): List<BankAccount> {
        val raw = prefs.getString(KEY_BANKS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                BankAccount(o.optString("name"), o.optString("number"), o.optString("holder"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveBanks(banks: List<BankAccount>) {
        val arr = JSONArray()
        banks.forEach { b ->
            arr.put(JSONObject().apply {
                put("name", b.name); put("number", b.number); put("holder", b.holder)
            })
        }
        prefs.edit { putString(KEY_BANKS, arr.toString()) }
    }

    companion object {
        private const val KEY_PAPER = "paper_size"
        private const val KEY_CASH = "pay_cash"
        private const val KEY_QRIS = "pay_qris"
        private const val KEY_TRANSFER = "pay_transfer"
        private const val KEY_QRIS_OWNER = "qris_owner"
        private const val KEY_BANKS = "banks"
        private const val KEY_LOGO = "logo_path"
        private const val KEY_QRIS_IMAGE = "qris_image_path"
        private const val KEY_LAST_BACKUP = "last_backup_at"
        private const val KEY_PRINTER_ADDRESS = "printer_address"
        private const val KEY_PRINTER_NAME = "printer_name"
    }
}
