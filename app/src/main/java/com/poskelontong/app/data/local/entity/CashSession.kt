package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "cash_sessions",
    foreignKeys = [ForeignKey(entity = Store::class, parentColumns = ["id"], childColumns = ["storeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["storeId"])]
)
data class CashSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val openingAmount: Long = 0,
    val closingAmount: Long = 0,
    val expectedAmount: Long = 0,
    val difference: Long = 0,
    val status: String = "OPEN",
    val openedBy: String? = null,
    val closedBy: String? = null,
    val openedAt: Long = System.currentTimeMillis(),
    val closedAt: Long? = null,
    val storeId: Int = Store.DEFAULT_ID
)