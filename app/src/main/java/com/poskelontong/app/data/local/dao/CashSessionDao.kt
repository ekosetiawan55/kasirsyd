package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.CashSession
import kotlinx.coroutines.flow.Flow

@Dao
interface CashSessionDao {
    @Query("SELECT * FROM cash_sessions WHERE storeId = 1 ORDER BY openedAt DESC")
    fun getAll(): Flow<List<CashSession>>

    @Query("SELECT * FROM cash_sessions WHERE status = 'OPEN' AND storeId = 1 LIMIT 1")
    suspend fun getOpen(): CashSession?

    @Query("SELECT * FROM cash_sessions WHERE id = :id")
    suspend fun getById(id: Int): CashSession?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(s: CashSession): Long

    @Update
    suspend fun update(s: CashSession): Int
}