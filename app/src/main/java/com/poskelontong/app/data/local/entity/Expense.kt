package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "expenses",
    foreignKeys = [ForeignKey(entity = Store::class, parentColumns = ["id"], childColumns = ["storeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["storeId"])]
)
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val category: String = "",
    val amount: Long = 0,
    val note: String? = null,
    val receiptPath: String? = null,
    val storeId: Int = Store.DEFAULT_ID,
    val createdAt: Long = System.currentTimeMillis()
)