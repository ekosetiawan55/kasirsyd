package com.poskelontong.app.data.repository

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.poskelontong.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Informasi rilis terbaru dari GitHub. */
data class ReleaseInfo(
    val version: String,       // mis. v1.0.1
    val notes: String,
    val apkUrl: String,
    val apkName: String,
    val publishedAt: String
)

sealed class UpdateResult {
    data class Available(val release: ReleaseInfo, val currentVersion: String) : UpdateResult()
    data class UpToDate(val currentVersion: String) : UpdateResult()
    data class Error(val message: String) : UpdateResult()
}

sealed class DownloadResult {
    data class Success(val file: File) : DownloadResult()
    data class Progress(val percent: Int) : DownloadResult()
    data class Error(val message: String) : DownloadResult()
}

class UpdateRepository(private val context: Context) {

    /** Ambil rilis terbaru lalu bandingkan dengan versi aplikasi saat ini. */
    suspend fun checkForUpdate(): UpdateResult = withContext(Dispatchers.IO) {
        try {
            val connection = URL(BuildConfig.UPDATE_API).openConnection() as HttpURLConnection
            connection.apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "POSKelontong-App")
            }
            val code = connection.responseCode
            if (code != 200) {
                return@withContext UpdateResult.Error("Gagal terhubung ke GitHub (kode $code)")
            }
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            connection.disconnect()

            val json = JSONObject(body)
            val tag = json.optString("tag_name", "").ifBlank { return@withContext UpdateResult.Error("Rilis tidak ditemukan") }
            val apk = findApkAsset(json)
                ?: return@withContext UpdateResult.Error("Rilis terbaru tidak memiliki file APK")

            val release = ReleaseInfo(
                version = tag,
                notes = json.optString("body", "").ifBlank { "Perbaikan dan peningkatan performa." },
                apkUrl = apk.first,
                apkName = apk.second,
                publishedAt = json.optString("published_at", "")
            )

            val newest = parseVersion(tag)
            val current = parseVersion(BuildConfig.VERSION_NAME)
            if (isNewer(newest, current)) {
                UpdateResult.Available(release, BuildConfig.VERSION_NAME)
            } else {
                UpdateResult.UpToDate(BuildConfig.VERSION_NAME)
            }
        } catch (e: Exception) {
            UpdateResult.Error("Gagal cek update: ${e.message ?: "unknown error"}")
        }
    }

    /** Download APK. Emits Progress saat berjalan, lalu Success/Error. */
    suspend fun downloadApk(
        release: ReleaseInfo,
        onProgress: (DownloadResult) -> Unit
    ) = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.getExternalFilesDir("apk"), "updates").apply { mkdirs() }
            val file = File(dir, release.apkName.ifBlank { "app-release.apk" })

            val connection = URL(release.apkUrl).openConnection() as HttpURLConnection
            connection.apply {
                connectTimeout = 20000
                readTimeout = 30000
                setRequestProperty("User-Agent", "POSKelontong-App")
                instanceFollowRedirects = true
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                onProgress(DownloadResult.Error("Gagal mengunduh APK (kode $code)"))
                return@withContext
            }

            val total = connection.contentLength
            val input = connection.inputStream
            val output = file.outputStream()
            val buffer = ByteArray(8192)
            var read: Int
            var downloaded = 0L
            var lastPercent = -1

            input.use { inp ->
                output.use { out ->
                    while (inp.read(buffer).also { read = it } != -1) {
                        out.write(buffer, 0, read)
                        downloaded += read
                        if (total > 0) {
                            val percent = (downloaded * 100 / total).toInt().coerceIn(0, 100)
                            if (percent != lastPercent && percent % 5 == 0) {
                                lastPercent = percent
                                onProgress(DownloadResult.Progress(percent))
                            }
                        }
                    }
                }
            }
            connection.disconnect()
            onProgress(DownloadResult.Success(file))
        } catch (e: Exception) {
            onProgress(DownloadResult.Error("Gagal mengunduh: ${e.message ?: "unknown error"}"))
        }
    }

    /** Membuka prompt instalasi APK via FileProvider. */
    fun installApk(file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${BuildConfig.APPLICATION_ID}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private fun findApkAsset(json: JSONObject): Pair<String, String>? {
        val assets = json.optJSONArray("assets") ?: return null
        for (i in 0 until assets.length()) {
            val asset = assets.getJSONObject(i)
            val name = asset.optString("name", "")
            if (name.endsWith(".apk", ignoreCase = true)) {
                val url = asset.optString("browser_download_url", "")
                if (url.isNotBlank()) return url to name
            }
        }
        return null
    }

    /** Parse versi sederhana "v1.2.3" -> [1,2,3]; mengabaikan suffix non-angka. */
    private fun parseVersion(raw: String): List<Int> =
        raw.trim().removePrefix("v").removePrefix("V")
            .split(".").mapNotNull { it.takeWhile { c -> c.isDigit() }.toIntOrNull() }

    private fun isNewer(new: List<Int>, current: List<Int>): Boolean {
        val len = maxOf(new.size, current.size)
        for (i in 0 until len) {
            val a = new.getOrElse(i) { 0 }
            val b = current.getOrElse(i) { 0 }
            if (a > b) return true
            if (a < b) return false
        }
        return false
    }
}