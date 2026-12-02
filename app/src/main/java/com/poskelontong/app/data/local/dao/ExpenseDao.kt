package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.Expense
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE storeId = 1 ORDER BY createdAt DESC")
    fun getAll(): Flow<List<Expense>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(e: Expense): Long

    @Update
    suspend fun update(e: Expense): Int

    @Delete
    suspend fun delete(e: Expense)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}