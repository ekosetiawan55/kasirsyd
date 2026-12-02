package com.poskelontong.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.poskelontong.app.data.local.dao.*
import com.poskelontong.app.data.local.entity.*
import com.poskelontong.app.data.local.typeconverters.Converters

@Database(
    entities = [
        Store::class, Product::class, Customer::class, Transaction::class,
        TransactionItem::class, StockMovement::class, CashSession::class,
        Expense::class, DebtPayment::class, License::class
    ],
    version = 4,
    exportSchema = true
)
abstract class PosDatabase : RoomDatabase() {
    abstract fun storeDao(): StoreDao
    abstract fun productDao(): ProductDao
    abstract fun customerDao(): CustomerDao
    abstract fun transactionDao(): TransactionDao
    abstract fun transactionItemDao(): TransactionItemDao
    abstract fun stockMovementDao(): StockMovementDao
    abstract fun cashSessionDao(): CashSessionDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun debtPaymentDao(): DebtPaymentDao
    abstract fun licenseDao(): LicenseDao

    companion object {
        @Volatile private var INSTANCE: PosDatabase? = null

        fun getDatabase(context: Context): PosDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    PosDatabase::class.java, "pos_kelontong_db"
                )
                    // TIDAK ada destructive migration: data pengguna harus selamat.
                    .addMigrations(*Migrations.ALL)
                    .fallbackToDestructiveMigrationOnDowngrade()
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /** Tutup koneksi & hapus singleton (dipakai saat restore database). */
        fun closeAndReset() {
            INSTANCE?.close()
            INSTANCE = null
        }
    }
}