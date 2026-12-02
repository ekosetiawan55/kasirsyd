package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE storeId = 1 ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Int): Transaction?

    @Query("SELECT * FROM transactions WHERE transactionNo = :no LIMIT 1")
    suspend fun getByNo(no: String): Transaction?

    @Query("SELECT * FROM transactions WHERE customerId = :customerId ORDER BY createdAt DESC")
    suspend fun getByCustomer(customerId: Int): List<Transaction>

    @Query("SELECT * FROM transactions WHERE cashierName = :name ORDER BY createdAt DESC")
    suspend fun getByCashier(name: String): List<Transaction>

    @Query("SELECT COUNT(*) FROM transactions WHERE status = 'COMPLETED' AND date(createdAt / 1000, 'unixepoch', 'localtime') = date(:day / 1000, 'unixepoch', 'localtime')")
    suspend fun countToday(day: Long): Int

    /** Total harga modal (dari snapshot item) untuk menghitung laba kotor. */
    @Query("""
        SELECT COALESCE(SUM(ti.qty * p.costPrice), 0) FROM transaction_items ti
        INNER JOIN transactions t ON t.id = ti.transactionId
        INNER JOIN products p ON p.id = ti.productId
        WHERE t.storeId = 1 AND t.status = 'COMPLETED'
        AND t.createdAt >= :start AND t.createdAt <= :end
    """)
    suspend fun totalCostRange(start: Long, end: Long): Long

    @Query("""
        SELECT COALESCE(SUM(total), 0) FROM transactions
        WHERE storeId = 1 AND status = 'COMPLETED'
        AND date(createdAt / 1000, 'unixepoch', 'localtime') = date(:day / 1000, 'unixepoch', 'localtime')
    """)
    suspend fun totalToday(day: Long): Long

    @Query("""
        SELECT COALESCE(SUM(total), 0) FROM transactions
        WHERE storeId = 1 AND status = 'COMPLETED'
        AND date(createdAt / 1000, 'unixepoch', 'localtime') BETWEEN date(:start / 1000, 'unixepoch', 'localtime') AND date(:end / 1000, 'unixepoch', 'localtime')
    """)
    suspend fun totalRange(start: Long, end: Long): Long

    /** Total penjualan tunai (yang benar-benar masuk laci kas) pada rentang waktu. */
    @Query("""
        SELECT COALESCE(SUM(total), 0) FROM transactions
        WHERE storeId = 1 AND status = 'COMPLETED' AND paymentMethod = 'CASH'
        AND createdAt >= :start AND createdAt <= :end
    """)
    suspend fun totalCashRange(start: Long, end: Long): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: Transaction): Long

    @Update
    suspend fun update(tx: Transaction): Int

    @Delete
    suspend fun delete(tx: Transaction)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}