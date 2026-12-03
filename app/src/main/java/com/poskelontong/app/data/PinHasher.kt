package com.poskelontong.app.data

import java.security.MessageDigest

/**
 * Menyimpan PIN dalam bentuk hash SHA-256, bukan teks polos.
 * Nilai lama yang masih plaintext tetap dapat diverifikasi (kompatibilitas
 * naik-versi), lalu akan otomatis menjadi hash saat PIN diubah.
 */
object PinHasher {
    private const val PREFIX = "sha256:"

    fun hash(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(pin.toByteArray(Charsets.UTF_8))
        return PREFIX + digest.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }

    fun isHashed(value: String?): Boolean = value?.startsWith(PREFIX) == true

    /** Cocokkan PIN yang diketik dengan nilai tersimpan (hash baru atau plaintext lama). */
    fun matches(pin: String, stored: String?): Boolean {
        if (stored.isNullOrBlank()) return false
        return if (isHashed(stored)) stored == hash(pin) else stored == pin
    }
}
