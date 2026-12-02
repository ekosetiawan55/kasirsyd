package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.StockMovement
import kotlinx.coroutines.flow.Flow

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements WHERE storeId = 1 ORDER BY createdAt DESC")
    fun getAll(): Flow<List<StockMovement>>

    @Query("SELECT * FROM stock_movements WHERE productId = :productId ORDER BY createdAt DESC")
    suspend fun getByProduct(productId: Int): List<StockMovement>

    @Query("SELECT COALESCE(SUM(qty), 0) FROM stock_movements WHERE productId = :productId AND type = 'OUT' AND referenceId = :referenceId")
    suspend fun totalOutForReference(productId: Int, referenceId: Int): Double

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(m: StockMovement): Long

    @Query("DELETE FROM stock_movements")
    suspend fun deleteAll()
}