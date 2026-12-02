package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.TransactionItem
import com.poskelontong.app.data.repository.TopProduct

@Dao
interface TransactionItemDao {
    @Query("SELECT * FROM transaction_items WHERE transactionId = :tid")
    suspend fun getByTransaction(tid: Int): List<TransactionItem>

    @Query("""
        SELECT ti.productName AS name, SUM(ti.qty) AS qty, SUM(ti.total) AS revenue
        FROM transaction_items ti
        INNER JOIN transactions t ON t.id = ti.transactionId
        WHERE t.status = 'COMPLETED' AND t.createdAt >= :start
        GROUP BY ti.productId
        ORDER BY qty DESC
        LIMIT :limit
    """)
    suspend fun topProducts(start: Long, limit: Int): List<TopProduct>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TransactionItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TransactionItem>)

    @Query("DELETE FROM transaction_items WHERE transactionId = :tid")
    suspend fun deleteByTransaction(tid: Int)

    @Query("DELETE FROM transaction_items")
    suspend fun deleteAll()
}