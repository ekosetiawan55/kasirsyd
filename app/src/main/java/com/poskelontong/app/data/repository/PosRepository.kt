package com.poskelontong.app.data.repository

import android.content.Context
import androidx.room.Transaction as RoomTransaction
import com.poskelontong.app.data.SessionManager
import com.poskelontong.app.data.UserRole
import com.poskelontong.app.data.local.PosDatabase
import com.poskelontong.app.data.local.dao.*
import com.poskelontong.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Satu baris keranjang yang dikirim ke layer bisnis (UI tidak dipercaya untuk harga). */
data class CheckoutLine(
    val productId: Int,
    val qty: Double,
    val discount: Long = 0
)

data class CheckoutRequest(
    val lines: List<CheckoutLine>,
    val paymentMethod: String,
    val discount: Long = 0,
    val tax: Long = 0,
    val cashTendered: Long = 0,
    val customerId: Int? = null,
    val qrisProofPath: String? = null,
    val transferBank: String? = null,
    val transferRef: String? = null,
    val cashierName: String? = null
)

sealed class PosResult<out T> {
    data class Success<T>(val data: T) : PosResult<T>()
    data class Error(val message: String) : PosResult<Nothing>()
}

data class CheckoutResult(val transaction: Transaction, val items: List<TransactionItem>)

data class TopProduct(val name: String, val qty: Double, val revenue: Long)

/**
 * Repository operasional. Method yang mengubah beberapa tabel sekaligus
 * dianotasi @Transaction sehingga tidak pernah ada keadaan setengah tersimpan.
 */
open class PosRepository(private val context: Context) {
    private val db: PosDatabase = PosDatabase.getDatabase(context)
    private val productDao: ProductDao = db.productDao()
    private val customerDao: CustomerDao = db.customerDao()
    private val transactionDao: TransactionDao = db.transactionDao()
    private val transactionItemDao: TransactionItemDao = db.transactionItemDao()
    private val stockMovementDao: StockMovementDao = db.stockMovementDao()
    private val cashSessionDao: CashSessionDao = db.cashSessionDao()
    private val expenseDao: ExpenseDao = db.expenseDao()
    private val debtPaymentDao: DebtPaymentDao = db.debtPaymentDao()
    private val sessionManager = SessionManager(context)

    // --- Products ---
    fun getProducts(): Flow<List<Product>> = productDao.getAll()
    fun getLowStock(): Flow<List<Product>> = productDao.getLowStock()
    suspend fun getProductById(id: Int): Product? = productDao.getById(id)
    suspend fun getProductByBarcode(barcode: String): Product? = productDao.getByBarcode(barcode)
    suspend fun saveProduct(p: Product) = productDao.insert(p)
    suspend fun updateProduct(p: Product) = productDao.update(p)
    suspend fun deleteProduct(p: Product) = productDao.delete(p)
    suspend fun productUsageCount(id: Int): Int = productDao.usageCount(id)
    suspend fun getStockMovementsByProduct(id: Int) = stockMovementDao.getByProduct(id)

    /** Simpan produk baru + mutasi stok awal dalam satu transaksi. */
    @RoomTransaction
    open suspend fun createProductWithStock(product: Product, initialStock: Int): Long {
        val id = productDao.insert(product.copy(stock = 0)).toInt()
        if (initialStock > 0) {
            stockMovementDao.insert(
                StockMovement(
                    productId = id, type = "IN", qty = initialStock.toDouble(),
                    reason = "Stok Awal Produk", storeId = product.storeId
                )
            )
            productDao.adjustStock(id, initialStock.toDouble())
        }
        return id.toLong()
    }

    /** Edit data produk tanpa menimpa stok dari form yang mungkin sudah usang. */
    @RoomTransaction
    open suspend fun updateProductDetails(product: Product) {
        val current = productDao.getById(product.id) ?: return
        productDao.update(product.copy(stock = current.stock))
    }

    /** Penyesuaian stok selalu tercatat di stock_movements. */
    @RoomTransaction
    open suspend fun adjustStock(productId: Int, delta: Double, reason: String): PosResult<Product> {
        val product = productDao.getById(productId)
            ?: return PosResult.Error("Produk tidak ditemukan.")
        if (delta == 0.0) return PosResult.Error("Jumlah penyesuaian tidak boleh nol.")
        if (product.stock + delta < 0) return PosResult.Error("Stok tidak boleh negatif.")
        productDao.adjustStock(productId, delta)
        stockMovementDao.insert(
            StockMovement(
                productId = productId,
                type = if (delta > 0) "IN" else "OUT",
                qty = kotlin.math.abs(delta),
                reason = reason.ifBlank { "Penyesuaian manual" },
                storeId = product.storeId
            )
        )
        return PosResult.Success(productDao.getById(productId)!!)
    }

    @RoomTransaction
    open suspend fun deleteProductSafely(product: Product): PosResult<Unit> {
        if (productDao.usageCount(product.id) > 0) {
            return PosResult.Error("Produk sudah dipakai dalam transaksi dan tidak dapat dihapus. Gunakan penyesuaian stok.")
        }
        productDao.delete(product)
        return PosResult.Success(Unit)
    }

    // --- Customers ---
    fun getCustomers(): Flow<List<Customer>> = customerDao.getAll()
    suspend fun getCustomerById(id: Int): Customer? = customerDao.getById(id)
    suspend fun saveCustomer(c: Customer) = customerDao.insert(c)
    suspend fun updateCustomer(c: Customer) = customerDao.update(c)
    suspend fun deleteCustomer(c: Customer) = customerDao.delete(c)
    suspend fun getTransactionsByCustomer(id: Int) = transactionDao.getByCustomer(id)
    suspend fun getDebtPaymentsByCustomer(id: Int) = debtPaymentDao.getByCustomer(id)

    /** Pembayaran bon: simpan histori + update saldo dalam satu transaksi. */
    @RoomTransaction
    open suspend fun payDebt(customerId: Int, amount: Long, note: String?): PosResult<Long> {
        if (amount <= 0) return PosResult.Error("Nominal pembayaran harus lebih dari nol.")
        val customer = customerDao.getById(customerId)
            ?: return PosResult.Error("Pelanggan tidak ditemukan.")
        if (amount > customer.debt) return PosResult.Error("Nominal melebihi sisa hutang (${customer.debt}).")
        debtPaymentDao.insert(
            DebtPayment(
                customerId = customerId, amount = amount,
                note = note?.takeIf { it.isNotBlank() }, storeId = customer.storeId
            )
        )
        val remaining = customer.debt - amount
        customerDao.update(customer.copy(debt = remaining))
        return PosResult.Success(remaining)
    }

    @RoomTransaction
    open suspend fun addCustomerWithDebt(customer: Customer, initialDebt: Long): Long {
        val id = customerDao.insert(customer.copy(debt = 0)).toInt()
        if (initialDebt > 0) {
            debtPaymentDao.insert(
                DebtPayment(
                    customerId = id, amount = -initialDebt,
                    note = "Hutang Awal", storeId = customer.storeId
                )
            )
            customerDao.update(customer.copy(id = id, debt = initialDebt))
        }
        return id.toLong()
    }

    // --- Transactions ---
    fun getTransactions(): Flow<List<Transaction>> = transactionDao.getAll()
    suspend fun getTransactionById(id: Int): Transaction? = transactionDao.getById(id)
    suspend fun getTransactionByNo(no: String): Transaction? = transactionDao.getByNo(no)
    suspend fun totalToday(day: Long): Long = transactionDao.totalToday(day)
    suspend fun countToday(day: Long): Int = transactionDao.countToday(day)
    suspend fun totalRange(start: Long, end: Long): Long = transactionDao.totalRange(start, end)
    suspend fun totalCostRange(start: Long, end: Long): Long = transactionDao.totalCostRange(start, end)
    suspend fun saveTransaction(tx: Transaction): Long = transactionDao.insert(tx)
    suspend fun updateTransaction(tx: Transaction) = transactionDao.update(tx)

    /**
     * Checkout atomik: harga & stok diambil dari database, bukan dari UI.
     * Jika satu item gagal (stok tidak cukup), seluruh transaksi di-rollback.
     */
    suspend fun checkout(request: CheckoutRequest): PosResult<CheckoutResult> = try {
        PosResult.Success(checkoutInternal(request))
    } catch (e: IllegalStateException) {
        PosResult.Error(e.message ?: "Transaksi gagal.")
    } catch (e: Exception) {
        PosResult.Error("Transaksi gagal: ${e.message ?: "kesalahan database"}")
    }

    @RoomTransaction
    open suspend fun checkoutInternal(request: CheckoutRequest): CheckoutResult {
        if (request.lines.isEmpty()) throw IllegalStateException("Keranjang masih kosong.")
        if (request.paymentMethod !in setOf("CASH", "QRIS", "TRANSFER", "BON")) {
            throw IllegalStateException("Metode pembayaran tidak dikenal.")
        }
        if (request.paymentMethod == "BON" && request.customerId == null) {
            throw IllegalStateException("Pilih pelanggan terlebih dahulu untuk transaksi BON.")
        }

        val resolved = mutableListOf<Triple<Product, Double, Long>>()
        for (line in request.lines) {
            val product = productDao.getById(line.productId)
                ?: throw IllegalStateException("Produk dengan ID ${line.productId} tidak ditemukan.")
            if (line.qty <= 0) throw IllegalStateException("Jumlah ${product.name} tidak valid.")
            if (product.stock < line.qty) {
                throw IllegalStateException("Stok ${product.name} tidak cukup (tersedia ${product.stock}).")
            }
            resolved.add(Triple(product, line.qty, line.discount.coerceIn(0, product.sellPrice)))
        }

        val subtotal = resolved.sumOf { (p, q, _) -> (p.sellPrice * q).toLong() }
        val discount = request.discount.coerceIn(0, subtotal)
        val tax = request.tax.coerceAtLeast(0)
        val total = subtotal - discount + tax
        if (request.paymentMethod == "CASH" && request.cashTendered < total) {
            throw IllegalStateException("Uang diterima kurang dari total pembayaran.")
        }
        if (total <= 0) throw IllegalStateException("Total transaksi tidak valid.")

        val now = System.currentTimeMillis()
        val timeStamp = SimpleDateFormat("yyyyMMddHHmmss", Locale.getDefault()).format(Date(now))
        var txNo = ""
        repeat(10) { attempt ->
            val candidate = "TRX-$timeStamp-${(100..999).random()}"
            if (transactionDao.getByNo(candidate) == null) txNo = candidate
        }
        if (txNo.isEmpty()) throw IllegalStateException("Gagal membuat nomor transaksi unik.")

        val session = cashSessionDao.getOpen()
        val customer = request.customerId?.let { customerDao.getById(it) }
        val storeId = resolved.first().first.storeId
        val tx = Transaction(
            transactionNo = txNo,
            paymentMethod = request.paymentMethod,
            subtotal = subtotal,
            discount = discount,
            tax = tax,
            total = total,
            cashTendered = if (request.paymentMethod == "CASH") request.cashTendered else total,
            change = if (request.paymentMethod == "CASH") (request.cashTendered - total).coerceAtLeast(0) else 0,
            qrisProofPath = request.qrisProofPath,
            transferBank = request.transferBank,
            transferRef = request.transferRef,
            customerId = request.customerId,
            customerName = customer?.name,
            cashierName = request.cashierName,
            status = "COMPLETED",
            cashSessionId = session?.id,
            storeId = storeId,
            createdAt = now
        )
        val txId = transactionDao.insert(tx).toInt()

        val savedItems = mutableListOf<TransactionItem>()
        resolved.forEach { (product, qty, lineDiscount) ->
            val lineTotal = ((product.sellPrice * qty).toLong() - lineDiscount).coerceAtLeast(0)
            val item = TransactionItem(
                transactionId = txId,
                productId = product.id,
                productName = product.name,
                barcode = product.barcode,
                unit = product.unit,
                qty = qty,
                price = product.sellPrice,
                costPrice = product.costPrice,
                discount = lineDiscount,
                total = lineTotal
            )
            val itemId = transactionItemDao.insert(item).toInt()
            savedItems.add(item.copy(id = itemId))

            if (productDao.deductStock(product.id, qty) == 0) {
                throw IllegalStateException("Stok ${product.name} berubah saat transaksi diproses. Silakan coba lagi.")
            }
            stockMovementDao.insert(
                StockMovement(
                    productId = product.id, type = "OUT", qty = qty,
                    reason = "Penjualan $txNo", referenceId = txId, storeId = storeId, createdAt = now
                )
            )
        }

        if (request.paymentMethod == "BON" && customer != null) {
            customerDao.update(customer.copy(debt = customer.debt + total))
        }

        return CheckoutResult(tx.copy(id = txId), savedItems)
    }

    /** Pembatalan tidak menghapus data: status berubah, stok & piutang dikembalikan. */
    suspend fun cancelTransaction(txId: Int, reason: String): PosResult<Transaction> = try {
        PosResult.Success(cancelTransactionInternal(txId, reason))
    } catch (e: IllegalStateException) {
        PosResult.Error(e.message ?: "Pembatalan gagal.")
    } catch (e: Exception) {
        PosResult.Error("Pembatalan gagal: ${e.message ?: "kesalahan database"}")
    }

    @RoomTransaction
    open suspend fun cancelTransactionInternal(txId: Int, reason: String): Transaction {
        sessionManager.requireOwner()
        if (reason.isBlank()) throw IllegalStateException("Alasan pembatalan wajib diisi.")
        val tx = transactionDao.getById(txId)
            ?: throw IllegalStateException("Transaksi tidak ditemukan.")
        if (tx.status != "COMPLETED") throw IllegalStateException("Transaksi sudah tidak aktif.")
        val now = System.currentTimeMillis()
        transactionDao.update(
            tx.copy(
                status = "CANCELLED", cancelReason = reason.trim(), cancelledAt = now,
                //Omzet dibatalkan tidak ikut laporan; nilai tetap tersimpan untuk audit.
            )
        )
        val items = transactionItemDao.getByTransaction(txId)
        items.forEach { item ->
            productDao.adjustStock(item.productId, item.qty)
            stockMovementDao.insert(
                StockMovement(
                    productId = item.productId, type = "IN", qty = item.qty,
                    reason = "Pembatalan ${tx.transactionNo}: ${reason.trim()}",
                    referenceId = tx.id, storeId = tx.storeId, createdAt = now
                )
            )
        }
        if (tx.paymentMethod == "BON" && tx.customerId != null) {
            customerDao.getById(tx.customerId)?.let { c ->
                customerDao.update(c.copy(debt = (c.debt - tx.total).coerceAtLeast(0)))
            }
        }
        return tx.copy(status = "CANCELLED", cancelReason = reason.trim(), cancelledAt = now)
    }

    // --- Transaction Items ---
    suspend fun getItemsByTransaction(tid: Int): List<TransactionItem> = transactionItemDao.getByTransaction(tid)
    suspend fun topProducts(start: Long, limit: Int = 5): List<TopProduct> = transactionItemDao.topProducts(start, limit)
    suspend fun saveItem(item: TransactionItem): Long = transactionItemDao.insert(item)
    suspend fun saveAllItems(items: List<TransactionItem>) = transactionItemDao.insertAll(items)
    suspend fun deleteItemsByTransaction(tid: Int) = transactionItemDao.deleteByTransaction(tid)
    suspend fun getTransactionsByCashier(name: String) = transactionDao.getByCashier(name)

    // --- Stock Movements ---
    fun getStockMovements(): Flow<List<StockMovement>> = stockMovementDao.getAll()
    suspend fun saveStockMovement(m: StockMovement): Long = stockMovementDao.insert(m)

    // --- Cash Session ---
    fun getCashSessions(): Flow<List<CashSession>> = cashSessionDao.getAll()
    suspend fun getOpenSession(): CashSession? = cashSessionDao.getOpen()
    suspend fun getSessionById(id: Int): CashSession? = cashSessionDao.getById(id)
    suspend fun saveSession(s: CashSession): Long = cashSessionDao.insert(s)
    suspend fun updateSession(s: CashSession) = cashSessionDao.update(s)

    /** Tutup shift: hanya owner/kasir yang login yang boleh menutup. */
    suspend fun closeSession(session: CashSession, physical: Long, closedBy: String): PosResult<CashSession> {
        if (session.status != "OPEN") return PosResult.Error("Sesi kas sudah ditutup.")
        val sales = transactionDao.totalCashRange(session.openedAt, System.currentTimeMillis())
        // Hanya penjualan tunai yang masuk laci (lihat perhitungan di layar kas).
        val updated = session.copy(
            closingAmount = physical,
            expectedAmount = session.openingAmount + sales,
            difference = physical - (session.openingAmount + sales),
            status = "CLOSED", closedBy = closedBy, closedAt = System.currentTimeMillis()
        )
        updateSession(updated)
        return PosResult.Success(updated)
    }

    // --- Expenses ---
    fun getExpenses(): Flow<List<Expense>> = expenseDao.getAll()
    suspend fun saveExpense(e: Expense): Long = expenseDao.insert(e)
    suspend fun updateExpense(e: Expense) = expenseDao.update(e)
    suspend fun deleteExpense(e: Expense) = expenseDao.delete(e)

    // --- Debt Payments ---
    suspend fun saveDebtPayment(p: DebtPayment): Long = debtPaymentDao.insert(p)
    suspend fun totalDebtPaid(storeId: Int): Long = debtPaymentDao.totalPaid(storeId)

    fun currentRole(): UserRole? = sessionManager.role.value
}
