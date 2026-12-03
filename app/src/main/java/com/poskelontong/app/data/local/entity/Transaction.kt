package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "transactions",
    foreignKeys = [ForeignKey(entity = Store::class, parentColumns = ["id"], childColumns = ["storeId"], onDelete = ForeignKey.CASCADE)],
    indices = [
        Index(value = ["transactionNo"], unique = true),
        Index(value = ["createdAt"]),
        Index(value = ["storeId"])
    ]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val transactionNo: String = "",
    val type: String = "SALE",
    val paymentMethod: String = "CASH",
    val subtotal: Long = 0,
    val discount: Long = 0,
    val tax: Long = 0,
    val total: Long = 0,
    val cashTendered: Long = 0,
    val change: Long = 0,
    val qrisProofPath: String? = null,
    val transferBank: String? = null,
    val transferRef: String? = null,
    val customerId: Int? = null,
    val cashierId: Int? = null,
    val cashierName: String? = null,
    val status: String = "COMPLETED",
    val storeId: Int = Store.DEFAULT_ID,
    val createdAt: Long = System.currentTimeMillis(),
    // v4 — audit pembatalan & kaitan sesi kas (migrasi additif, aman untuk data lama)
    val cancelReason: String? = null,
    val cancelledAt: Long? = null,
    val cashSessionId: Int? = null,
    val customerName: String? = null
)