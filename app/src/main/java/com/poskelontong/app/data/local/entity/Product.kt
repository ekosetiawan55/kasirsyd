package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "products",
    foreignKeys = [ForeignKey(entity = Store::class, parentColumns = ["id"], childColumns = ["storeId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index(value = ["barcode"], unique = true), Index(value = ["storeId"])]
)
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val barcode: String? = null,
    val name: String = "",
    val category: String? = null,
    val unit: String = "pcs",
    val costPrice: Long = 0,
    val sellPrice: Long = 0,
    val stock: Int = 0,
    val minStock: Int = 0,
    val photoPath: String? = null,
    val storeId: Int = Store.DEFAULT_ID,
    val createdAt: Long = System.currentTimeMillis()
)