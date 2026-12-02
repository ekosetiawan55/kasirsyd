package com.poskelontong.app.data.local.dao

import androidx.room.*
import com.poskelontong.app.data.local.entity.Product
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Query("SELECT * FROM products WHERE storeId = 1 ORDER BY name")
    fun getAll(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getById(id: Int): Product?

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun getByBarcode(barcode: String): Product?

    @Query("SELECT * FROM products WHERE stock <= minStock AND storeId = 1")
    fun getLowStock(): Flow<List<Product>>

    /** Pengurangan stok atomik; gagal (0 row) bila stok tidak mencukupi. */
    @Query("UPDATE products SET stock = stock - :qty WHERE id = :id AND stock >= :qty")
    suspend fun deductStock(id: Int, qty: Double): Int

    /** Penambahan/pengurangan stok dengan batas bawah 0 (pembatalan transaksi). */
    @Query("UPDATE products SET stock = MAX(0, stock + :delta) WHERE id = :id")
    suspend fun adjustStock(id: Int, delta: Double): Int

    @Query("SELECT COUNT(*) FROM transaction_items WHERE productId = :productId")
    suspend fun usageCount(productId: Int): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(product: Product): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<Product>)

    @Update
    suspend fun update(product: Product): Int

    @Delete
    suspend fun delete(product: Product)

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}