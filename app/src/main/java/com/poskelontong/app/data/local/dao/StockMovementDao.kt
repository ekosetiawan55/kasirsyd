package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.StockMovement
import kotlinx.coroutines.flow.Flow

@Dao
interface StockMovementDao {
    @Query("SELECT * FROM stock_movements WHERE storeId = 1 ORDER BY createdAt DESC")
    fun getAll(): Flow<List<StockMovement>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(m: StockMovement): Long

    @Query("DELETE FROM stock_movements")
    suspend fun deleteAll()
}