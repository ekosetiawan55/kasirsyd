package com.poskelontong.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "licenses")
data class License(
    @PrimaryKey val id: Int = 1,
    val licenseCode: String = "",
    val type: String = "TRIAL",
    val deviceId: String = "",
    val activatedAt: Long = 0,
    val expiredAt: Long? = null,
    val isActive: Boolean = false
)