package com.poskelontong.app.data.repository

import android.content.Context
import com.poskelontong.app.data.local.PosDatabase
import com.poskelontong.app.data.local.dao.*
import com.poskelontong.app.data.local.entity.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class PosRepository(private val context: Context) {
    private val db: PosDatabase = PosDatabase.getDatabase(context)
    private val productDao: ProductDao = db.productDao()
    private val customerDao: CustomerDao = db.customerDao()
    private val transactionDao: TransactionDao = db.transactionDao()
    private val transactionItemDao: TransactionItemDao = db.transactionItemDao()
    private val stockMovementDao: StockMovementDao = db.stockMovementDao()
    private val cashSessionDao: CashSessionDao = db.cashSessionDao()
    private val expenseDao: ExpenseDao = db.expenseDao()
    private val debtPaymentDao: DebtPaymentDao = db.debtPaymentDao()

    // --- Products ---
    fun getProducts(): Flow<List<Product>> = productDao.getAll()
    fun getLowStock(): Flow<List<Product>> = productDao.getLowStock()
    suspend fun getProductById(id: Int): Product? = productDao.getById(id)
    suspend fun getProductByBarcode(barcode: String): Product? = productDao.getByBarcode(barcode)
    suspend fun saveProduct(p: Product) = productDao.insert(p)
    suspend fun updateProduct(p: Product) = productDao.update(p)
    suspend fun deleteProduct(p: Product) = productDao.delete(p)

    // --- Customers ---
    fun getCustomers(): Flow<List<Customer>> = customerDao.getAll()
    suspend fun getCustomerById(id: Int): Customer? = customerDao.getById(id)
    suspend fun saveCustomer(c: Customer) = customerDao.insert(c)
    suspend fun updateCustomer(c: Customer) = customerDao.update(c)
    suspend fun deleteCustomer(c: Customer) = customerDao.delete(c)

    // --- Transactions ---
    fun getTransactions(): Flow<List<Transaction>> = transactionDao.getAll()
    suspend fun getTransactionById(id: Int): Transaction? = transactionDao.getById(id)
    suspend fun getTransactionByNo(no: String): Transaction? = transactionDao.getByNo(no)
    suspend fun totalToday(day: Long): Long = transactionDao.totalToday(day)
    suspend fun totalRange(start: Long, end: Long): Long = transactionDao.totalRange(start, end)
    suspend fun saveTransaction(tx: Transaction): Long = transactionDao.insert(tx)
    suspend fun updateTransaction(tx: Transaction) = transactionDao.update(tx)

    // --- Transaction Items ---
    suspend fun getItemsByTransaction(tid: Int): List<TransactionItem> = transactionItemDao.getByTransaction(tid)
    suspend fun saveItem(item: TransactionItem): Long = transactionItemDao.insert(item)
    suspend fun saveAllItems(items: List<TransactionItem>) = transactionItemDao.insertAll(items)
    suspend fun deleteItemsByTransaction(tid: Int) = transactionItemDao.deleteByTransaction(tid)

    // --- Stock Movements ---
    fun getStockMovements(): Flow<List<StockMovement>> = stockMovementDao.getAll()
    suspend fun saveStockMovement(m: StockMovement): Long = stockMovementDao.insert(m)

    // --- Cash Session ---
    fun getCashSessions(): Flow<List<CashSession>> = cashSessionDao.getAll()
    suspend fun getOpenSession(): CashSession? = cashSessionDao.getOpen()
    suspend fun getSessionById(id: Int): CashSession? = cashSessionDao.getById(id)
    suspend fun saveSession(s: CashSession): Long = cashSessionDao.insert(s)
    suspend fun updateSession(s: CashSession) = cashSessionDao.update(s)

    // --- Expenses ---
    fun getExpenses(): Flow<List<Expense>> = expenseDao.getAll()
    suspend fun saveExpense(e: Expense): Long = expenseDao.insert(e)

    // --- Debt Payments ---
    suspend fun saveDebtPayment(p: DebtPayment): Long = debtPaymentDao.insert(p)
    suspend fun totalDebtPaid(storeId: Int): Long = debtPaymentDao.totalPaid(storeId)
}