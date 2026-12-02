package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.DebtPayment

@Dao
interface DebtPaymentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(p: DebtPayment): Long

    @Query("SELECT COALESCE(SUM(amount), 0) FROM debt_payments WHERE storeId = :storeId")
    suspend fun totalPaid(storeId: Int): Long

    @Query("SELECT * FROM debt_payments WHERE customerId = :customerId ORDER BY createdAt DESC")
    suspend fun getByCustomer(customerId: Int): List<DebtPayment>

    @Query("SELECT COALESCE(SUM(amount), 0) FROM debt_payments WHERE customerId = :customerId")
    suspend fun totalPaidByCustomer(customerId: Int): Long
}