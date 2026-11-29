package com.poskelontong.app.ui.screen.splash

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.data.repository.LicenseRepository
import com.poskelontong.app.ui.nav.NavRoute
import com.poskelontong.app.data.repository.StoreRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    navController: NavHostController,
    licenseRepo: LicenseRepository = AppModule.license(androidx.compose.ui.platform.LocalContext.current)
) {
    var loading by remember { mutableStateOf(true) }
    val storeRepo = StoreRepository(androidx.compose.ui.platform.LocalContext.current)

    LaunchedEffect(Unit) {
        try {
            val activated = licenseRepo.isActivated()
            if (!activated) {
                navController.navigate(NavRoute.license) {
                    popUpTo(NavRoute.splash) { inclusive = true }
                }
            } else {
                val store = storeRepo.getStore()
                if (store == null) {
                    navController.navigate(NavRoute.setup) {
                        popUpTo(NavRoute.splash) { inclusive = true }
                    }
                } else {
                    navController.navigate(NavRoute.pin) {
                        popUpTo(NavRoute.splash) { inclusive = true }
                    }
                }
            }
        } finally {
            loading = false
        }
    }

    androidx.compose.foundation.layout.Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = "POS Kelontong", style = androidx.compose.material3.MaterialTheme.typography.headlineMedium)
            Text(text = "Sistem Kasir Toko", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium)
            if (loading) CircularProgressIndicator()
        }
    }
}