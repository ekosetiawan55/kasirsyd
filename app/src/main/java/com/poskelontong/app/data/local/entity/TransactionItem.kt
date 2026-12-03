package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.ColumnInfo

@Entity(
    tableName = "transaction_items",
    foreignKeys = [
        ForeignKey(entity = Transaction::class, parentColumns = ["id"], childColumns = ["transactionId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["transactionId"]), Index(value = ["productId"])]
)
data class TransactionItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val transactionId: Int = 0,
    val productId: Int = 0,
    val productName: String = "",
    val barcode: String? = null,
    val unit: String = "pcs",
    val qty: Double = 0.0,
    val price: Long = 0,
    /** Snapshot harga modal saat transaksi; laba historis tidak terpengaruh perubahan harga modal. */
    @ColumnInfo(defaultValue = "0") val costPrice: Long = 0,
    val discount: Long = 0,
    val total: Long = 0
)