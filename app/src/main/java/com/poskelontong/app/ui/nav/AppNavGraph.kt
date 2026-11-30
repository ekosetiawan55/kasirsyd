package com.poskelontong.app.ui.nav

import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.screen.cashier.CashierScreen
import com.poskelontong.app.ui.screen.customers.CustomersScreen
import com.poskelontong.app.ui.screen.dashboard.DashboardOwnerScreen
import com.poskelontong.app.ui.screen.expenses.ExpensesScreen
import com.poskelontong.app.ui.screen.license.LicenseScreen
import com.poskelontong.app.ui.screen.pin.PinLockScreen
import com.poskelontong.app.ui.screen.products.ProductsScreen
import com.poskelontong.app.ui.screen.reports.ReportsScreen
import com.poskelontong.app.ui.screen.setup.SetupWizardScreen
import com.poskelontong.app.ui.screen.splash.SplashScreen
import com.poskelontong.app.ui.screen.store.StoreSettingsScreen
import com.poskelontong.app.ui.screen.printer.PrinterSettingsScreen
import com.poskelontong.app.ui.screen.cash.CashSessionScreen
import com.poskelontong.app.ui.screen.scanner.BarcodeScannerScreen

object NavRoute {
    const val splash = "splash"
    const val license = "license"
    const val setup = "setup"
    const val pin = "pin"
    const val dashboard = "dashboard"
    const val cashier = "cashier"
    const val products = "products"
    const val customers = "customers"
    const val cash = "cash"
    const val expenses = "expenses"
    const val reports = "reports"
    const val printer = "printer"
    const val settings = "settings"
    const val scanner = "scanner"
}

@Composable
fun AppNavGraph() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val licenseRepo = AppModule.license(context)

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            // Saat keyboard muncul, konten ikut naik sehingga field tidak tertutup.
            .imePadding()
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoute.splash,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavRoute.splash) { SplashScreen(navController, licenseRepo) }
            composable(NavRoute.license) { LicenseScreen(navController, licenseRepo) }
            composable(NavRoute.setup) { SetupWizardScreen(navController) }
            composable(NavRoute.pin) { PinLockScreen(navController) }
            composable(NavRoute.dashboard) { DashboardOwnerScreen(navController) }
            composable(NavRoute.cashier) { CashierScreen(navController) }
            composable(NavRoute.products) { ProductsScreen(navController) }
            composable(NavRoute.customers) { CustomersScreen(navController) }
            composable(NavRoute.cash) { CashSessionScreen(navController) }
            composable(NavRoute.expenses) { ExpensesScreen(navController) }
            composable(NavRoute.reports) { ReportsScreen(navController) }
            composable(NavRoute.printer) { PrinterSettingsScreen(navController) }
            composable(NavRoute.settings) { StoreSettingsScreen(navController) }
            composable(NavRoute.scanner) { BarcodeScannerScreen(navController) }
        }
    }
}