package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "debt_payments",
    foreignKeys = [ForeignKey(entity = Store::class, parentColumns = ["id"], childColumns = ["storeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["storeId"])]
)
data class DebtPayment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val customerId: Int = 0,
    val amount: Long = 0,
    val note: String? = null,
    val storeId: Int = Store.DEFAULT_ID,
    val createdAt: Long = System.currentTimeMillis()
)