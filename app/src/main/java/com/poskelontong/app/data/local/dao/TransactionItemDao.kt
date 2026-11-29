package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.TransactionItem

@Dao
interface TransactionItemDao {
    @Query("SELECT * FROM transaction_items WHERE transactionId = :tid")
    suspend fun getByTransaction(tid: Int): List<TransactionItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TransactionItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TransactionItem>)

    @Query("DELETE FROM transaction_items WHERE transactionId = :tid")
    suspend fun deleteByTransaction(tid: Int)

    @Query("DELETE FROM transaction_items")
    suspend fun deleteAll()
}