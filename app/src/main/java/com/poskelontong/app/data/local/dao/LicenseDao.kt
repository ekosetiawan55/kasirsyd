package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.License

@Dao
interface LicenseDao {
    @Query("SELECT * FROM licenses WHERE id = 1 LIMIT 1")
    suspend fun get(): License?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(l: License): Long

    @Update
    suspend fun update(l: License): Int
}