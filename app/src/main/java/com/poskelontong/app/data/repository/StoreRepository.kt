package com.poskelontong.app.data.repository

import android.content.Context
import androidx.lifecycle.LiveData
import com.poskelontong.app.data.local.PosDatabase
import com.poskelontong.app.data.local.dao.StoreDao
import com.poskelontong.app.data.local.entity.Store
import kotlinx.coroutines.withContext

class StoreRepository(private val context: Context) {
    private val db: PosDatabase = PosDatabase.getDatabase(context)
    private val dao: StoreDao = db.storeDao()

    suspend fun getStore(): Store? = dao.getStore()

    suspend fun saveStore(store: Store) = dao.insert(store)

    suspend fun updateStore(store: Store) = dao.update(store)
}