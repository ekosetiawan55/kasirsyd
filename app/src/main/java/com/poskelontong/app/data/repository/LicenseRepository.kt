package com.poskelontong.app.data.repository

import android.content.Context
import com.poskelontong.app.data.local.PosDatabase
import com.poskelontong.app.data.local.dao.LicenseDao
import com.poskelontong.app.data.local.entity.License
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.URL

sealed class LicenseResult {
    data class Success(val license: License) : LicenseResult()
    data class Error(val message: String) : LicenseResult()
    object NoInternet : LicenseResult()
}

class LicenseRepository(private val context: Context) {
    private val db: PosDatabase = PosDatabase.getDatabase(context)
    private val dao: LicenseDao = db.licenseDao()
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO

    suspend fun getLicense(): License? = withContext(dispatcher) { dao.get() }

    suspend fun saveLicense(license: License) = withContext(dispatcher) { dao.insert(license) }

    suspend fun updateLicense(license: License) = withContext(dispatcher) { dao.update(license) }

    suspend fun isActivated(): Boolean = withContext(dispatcher) {
        val l = dao.get() ?: return@withContext false
        // Lisensi kedaluwarsa tidak lagi dianggap aktif (Offline-first: cek lokal).
        val notExpired = l.expiredAt == null || System.currentTimeMillis() <= l.expiredAt
        l.isActive && notExpired
    }

    suspend fun isExpired(): Boolean = withContext(dispatcher) {
        val l = dao.get() ?: return@withContext true
        val exp = l.expiredAt
        exp != null && System.currentTimeMillis() > exp
    }

    // Validasi lisensi saat aktivasi (wajib internet)
    suspend fun activateLicense(licenseCode: String, deviceId: String): LicenseResult {
        return withContext(dispatcher) {
            if (!isNetworkAvailable()) {
                LicenseResult.Error("Tidak ada internet. Aktivasi awal memerlukan koneksi.")
            } else {
                val fetched = fetchLicenseList()
                val matched = fetched?.find { it.code.equals(licenseCode, ignoreCase = true) }

                if (matched == null) {
                    LicenseResult.Error("Kode tidak valid.")
                } else if (matched.isUsed && matched.boundDeviceId != deviceId) {
                    LicenseResult.Error("Kode sudah dipakai di device lain.")
                } else if (matched.expiredAt != null && System.currentTimeMillis() > matched.expiredAt) {
                    LicenseResult.Error("Kode kadaluarsa.")
                } else {
                    // Binding lisensi ke perangkat saat aktivasi pertama kali
                    // (server statis tidak dapat menulis status pemakaian).
                    val boundDevice = matched.boundDeviceId?.takeIf { it.isNotBlank() } ?: deviceId
                    val license = License(
                        id = 1,
                        licenseCode = licenseCode,
                        type = matched.type,
                        deviceId = boundDevice,
                        activatedAt = System.currentTimeMillis(),
                        expiredAt = matched.expiredAt,
                        isActive = true
                    )
                    dao.insert(license)
                    LicenseResult.Success(license)
                }
            }
        }
    }

    // Coba gratis 7 hari (hanya 1x per device)
    suspend fun startTrial(deviceId: String): LicenseResult {
        return withContext(dispatcher) {
            val existing = dao.get()
            if (existing != null && existing.isActive) {
                LicenseResult.Error("Device ini sudah terdaftar.")
            } else {
                val expiredAt = System.currentTimeMillis() + (7L * 24 * 60 * 60 * 1000)
                val license = License(
                    id = 1,
                    licenseCode = "TRIAL-$deviceId",
                    type = "TRIAL",
                    deviceId = deviceId,
                    activatedAt = System.currentTimeMillis(),
                    expiredAt = expiredAt,
                    isActive = true
                )
                dao.insert(license)
                LicenseResult.Success(license)
            }
        }
    }

    private suspend fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager ?: return false
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            val network = cm.activeNetwork ?: return false
            val cap = cm.getNetworkCapabilities(network) ?: return false
            return cap.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } else {
            @Suppress("DEPRECATION")
            return cm.activeNetworkInfo?.isConnected == true
        }
    }

    private data class RemoteLicense(
        val code: String,
        val type: String,
        val isUsed: Boolean,
        val boundDeviceId: String?,
        val expiredAt: Long?
    )

    private suspend fun fetchLicenseList(): List<RemoteLicense>? {
        return try {
            val url = URL(com.poskelontong.app.BuildConfig.LICENSE_URL)
            val connection = url.openConnection() as java.net.HttpURLConnection
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            val code = connection.responseCode
            if (code != 200) null else {
                val body = connection.inputStream.bufferedReader().readText()
                connection.disconnect()
                parseLicenseList(body)
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun parseLicenseList(json: String): List<RemoteLicense> {
        val result = mutableListOf<RemoteLicense>()
        try {
            val arr = org.json.JSONArray(json)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val bound = if (o.isNull("boundDeviceId")) null else o.optString("boundDeviceId").takeIf { it.isNotBlank() }
                result.add(RemoteLicense(
                    code = o.optString("code", ""),
                    type = o.optString("type", "TRIAL"),
                    isUsed = o.optBoolean("isUsed", false),
                    boundDeviceId = bound,
                    expiredAt = o.optLong("expiredAt", 0L).takeIf { it > 0 }
                ))
            }
        } catch (e: Exception) {
            // ignore parse errors
        }
        return result
    }
}