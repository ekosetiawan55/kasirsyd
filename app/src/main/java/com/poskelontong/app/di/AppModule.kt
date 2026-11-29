package com.poskelontong.app.di

import android.content.Context
import com.poskelontong.app.data.repository.LicenseRepository
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.data.repository.StoreRepository

object AppModule {
    private var licenseRepo: LicenseRepository? = null
    private var posRepo: PosRepository? = null
    private var storeRepo: StoreRepository? = null

    fun license(context: Context): LicenseRepository =
        licenseRepo ?: LicenseRepository(context.applicationContext).also { licenseRepo = it }

    fun pos(context: Context): PosRepository =
        posRepo ?: PosRepository(context.applicationContext).also { posRepo = it }

    fun store(context: Context): StoreRepository =
        storeRepo ?: StoreRepository(context.applicationContext).also { storeRepo = it }
}