package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "stores")
data class Store(
    @PrimaryKey val id: Int = DEFAULT_ID,
    val name: String = "",
    val logoPath: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val footer: String? = null,
    val qrisImagePath: String? = null,
    val ownerName: String = "",
    val pinOwner: String = "1234",
    val pinCashier: String = "0000",
    val createdAt: Long = System.currentTimeMillis()
) {
    companion object {
        /** Aplikasi ini single-store; konstanta ini menggantikan angka ajaib `1`. */
        const val DEFAULT_ID = 1
    }
}