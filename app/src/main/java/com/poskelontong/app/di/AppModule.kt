package com.poskelontong.app.di

import android.content.Context
import com.poskelontong.app.data.SessionManager
import com.poskelontong.app.data.SettingsManager
import com.poskelontong.app.data.repository.LicenseRepository
import com.poskelontong.app.data.repository.PosRepository
import com.poskelontong.app.data.repository.StoreRepository

object AppModule {
    private var licenseRepo: LicenseRepository? = null
    private var posRepo: PosRepository? = null
    private var storeRepo: StoreRepository? = null
    private var settings: SettingsManager? = null
    private var session: SessionManager? = null

    fun license(context: Context): LicenseRepository =
        licenseRepo ?: LicenseRepository(context.applicationContext).also { licenseRepo = it }

    fun pos(context: Context): PosRepository =
        posRepo ?: PosRepository(context.applicationContext).also { posRepo = it }

    fun store(context: Context): StoreRepository =
        storeRepo ?: StoreRepository(context.applicationContext).also { storeRepo = it }

    fun settings(context: Context): SettingsManager =
        settings ?: SettingsManager(context.applicationContext).also { settings = it }

    fun session(context: Context): SessionManager =
        session ?: SessionManager(context.applicationContext).also { session = it }

    /** Dipanggil setelah restore database agar tidak ada DAO yang memegang koneksi lama. */
    fun clearRepositories() {
        licenseRepo = null
        posRepo = null
        storeRepo = null
    }
}
