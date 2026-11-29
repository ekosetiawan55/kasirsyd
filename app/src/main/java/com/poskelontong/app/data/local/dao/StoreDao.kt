package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.Store

@Dao
interface StoreDao {
    @Query("SELECT * FROM stores LIMIT 1")
    suspend fun getStore(): Store?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(store: Store): Long

    @Update
    suspend fun update(store: Store): Int

    @Query("DELETE FROM stores")
    suspend fun deleteAll()
}