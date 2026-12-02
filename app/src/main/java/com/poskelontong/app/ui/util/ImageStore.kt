
package com.poskelontong.app.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File

/**
 * Menyalin gambar pilihan pengguna (logo toko / QRIS) ke penyimpanan internal aplikasi.
 * Gambar diperkecil agar hemat memori & cepat dimuat. Mengembalikan path absolut, atau null jika gagal.
 */
object ImageStore {

    fun saveFromUri(
        context: Context,
        uri: Uri,
        name: String,
        maxSide: Int = 1024
    ): String? {
        return try {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }

            resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }

            var sample = 1
            val longest = maxOf(bounds.outWidth, bounds.outHeight)

            while (longest / sample > maxSide * 2) {
                sample *= 2
            }

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
            }

            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return null

            val scale = maxSide.toFloat() / maxOf(decoded.width, decoded.height)

            val bitmap = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                decoded
            }

            val dir = File(context.filesDir, "images").apply {
                mkdirs()
            }

            // Nama unik supaya Coil tidak memakai cache gambar lama.
            dir.listFiles { f -> f.name.startsWith("$name-") }
                ?.forEach { it.delete() }

            val file = File(
                dir,
                "$name-${System.currentTimeMillis()}.png"
            )

            file.outputStream().use {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
            }

            file.absolutePath
        } catch (e: Exception) {
            null
        }
    }
}
