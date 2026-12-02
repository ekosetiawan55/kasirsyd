package com.poskelontong.app.ui

import android.app.Application
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.poskelontong.app.data.local.entity.Product
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.screen.cashier.CartItem
import kotlinx.coroutines.launch

/**
 * State transaksi yang belum selesai. Berada di scope Activity/NavGraph,
 * sehingga selamat dari rotasi, perubahan ukuran jendela, dan (sebagian) process death.
 */
class CheckoutViewModel(
    application: Application,
    private val savedStateHandle: SavedStateHandle
) : AndroidViewModel(application) {

    private val repo = AppModule.pos(application)
    val cart: SnapshotStateList<CartItem> = mutableStateListOf()

    var search: String
        get() = savedStateHandle[KEY_SEARCH] ?: ""
        set(value) { savedStateHandle[KEY_SEARCH] = value }

    var selectedTab: Int
        get() = savedStateHandle[KEY_TAB] ?: 0
        set(value) { savedStateHandle[KEY_TAB] = value }

    var discountInput: String
        get() = savedStateHandle[KEY_DISCOUNT] ?: ""
        set(value) { savedStateHandle[KEY_DISCOUNT] = value }

    var tenderedInput: String
        get() = savedStateHandle[KEY_TENDERED] ?: ""
        set(value) { savedStateHandle[KEY_TENDERED] = value }

    var selectedCategory: String
        get() = savedStateHandle[KEY_CATEGORY] ?: ""
        set(value) { savedStateHandle[KEY_CATEGORY] = value }

    var customerId: Int?
        get() = savedStateHandle[KEY_CUSTOMER]
        set(value) { savedStateHandle[KEY_CUSTOMER] = value }

    var cashFlowInitialized = mutableStateOf(false)

    init {
        restoreCart()
    }

    private fun restoreCart() {
        val saved = savedStateHandle.get<List<String>>(KEY_CART) ?: return
        viewModelScope.launch {
            for (entry in saved) {
                val parts = entry.split(":")
                val id = parts.getOrNull(0)?.toIntOrNull() ?: continue
                val qty = parts.getOrNull(1)?.toDoubleOrNull() ?: continue
                repo.getProductById(id)?.let { product ->
                    val max = product.stock.toDouble().coerceAtLeast(1.0)
                    cart.add(CartItem(product = product, qty = qty.coerceIn(1.0, max), unit = product.unit))
                }
            }
            cashFlowInitialized.value = true
        }
    }

    private fun persistCart() {
        savedStateHandle[KEY_CART] = cart.map { "${it.product.id}:${it.qty}" }
    }

    fun add(product: Product) {
        val index = cart.indexOfFirst { it.product.id == product.id }
        val available = product.stock.toDouble().coerceAtLeast(0.0)
        if (index >= 0) {
            val existing = cart[index]
            if (existing.qty + 1 > available) return
            cart[index] = existing.copy(qty = existing.qty + 1)
        } else {
            if (available <= 0) return
            cart.add(CartItem(product = product, qty = 1.0, unit = product.unit))
        }
        persistCart()
    }

    fun setQty(productId: Int, qty: Double) {
        val index = cart.indexOfFirst { it.product.id == productId }
        if (index < 0) return
        if (qty <= 0) {
            cart.removeAt(index)
        } else {
            val max = cart[index].product.stock.toDouble().coerceAtLeast(1.0)
            cart[index] = cart[index].copy(qty = qty.coerceIn(1.0, max))
        }
        persistCart()
    }

    fun remove(item: CartItem) {
        cart.remove(item)
        persistCart()
    }

    fun clear() {
        cart.clear()
        discountInput = ""
        tenderedInput = ""
        selectedCategory = ""
        customerId = null
        persistCart()
    }

    companion object {
        private const val KEY_CART = "cart_entries"
        private const val KEY_SEARCH = "cashier_search"
        private const val KEY_TAB = "cashier_tab"
        private const val KEY_DISCOUNT = "cashier_discount"
        private const val KEY_TENDERED = "cashier_tendered"
        private const val KEY_CATEGORY = "cashier_category"
        private const val KEY_CUSTOMER = "cashier_customer"
    }
}
