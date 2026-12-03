package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "customers",
    foreignKeys = [ForeignKey(entity = Store::class, parentColumns = ["id"], childColumns = ["storeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["storeId"])]
)
data class Customer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String = "",
    val phone: String? = null,
    val address: String? = null,
    val debt: Long = 0,
    val storeId: Int = Store.DEFAULT_ID,
    val createdAt: Long = System.currentTimeMillis()
)