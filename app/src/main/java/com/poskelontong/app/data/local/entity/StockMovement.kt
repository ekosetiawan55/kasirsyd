package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "stock_movements",
    foreignKeys = [ForeignKey(entity = Store::class, parentColumns = ["id"], childColumns = ["storeId"], onDelete = ForeignKey.CASCADE)],
    indices = [
        Index(value = ["productId"]),
        Index(value = ["createdAt"]),
        Index(value = ["storeId"])
    ]
)
data class StockMovement(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: Int = 0,
    val type: String = "IN",
    val qty: Double = 0.0,
    val reason: String? = null,
    val referenceId: Int? = null,
    val storeId: Int = Store.DEFAULT_ID,
    val createdAt: Long = System.currentTimeMillis()
)