package com.poskelontong.app.ui.nav

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.poskelontong.app.data.UserRole
import com.poskelontong.app.di.AppModule
import com.poskelontong.app.ui.CheckoutViewModel
import com.poskelontong.app.ui.screen.cash.CashSessionScreen
import com.poskelontong.app.ui.screen.cashier.CashierScreen
import com.poskelontong.app.ui.screen.customers.CustomersScreen
import com.poskelontong.app.ui.screen.dashboard.DashboardOwnerScreen
import com.poskelontong.app.ui.screen.expenses.ExpensesScreen
import com.poskelontong.app.ui.screen.license.LicenseScreen
import com.poskelontong.app.ui.screen.pin.PinLockScreen
import com.poskelontong.app.ui.screen.printer.PrinterSettingsScreen
import com.poskelontong.app.ui.screen.products.ProductsScreen
import com.poskelontong.app.ui.screen.reports.ReportsScreen
import com.poskelontong.app.ui.screen.scanner.BarcodeScannerScreen
import com.poskelontong.app.ui.screen.setup.SetupWizardScreen
import com.poskelontong.app.ui.screen.splash.SplashScreen
import com.poskelontong.app.ui.screen.store.StoreSettingsScreen
import com.poskelontong.app.ui.screen.sync.GoogleSyncScreen
import com.poskelontong.app.ui.screen.transactions.TransactionsScreen
import com.poskelontong.app.ui.util.rememberAdaptiveLayout
import androidx.compose.ui.unit.dp

object NavRoute {
    const val splash = "splash"
    const val license = "license"
    const val setup = "setup"
    const val pin = "pin"
    const val dashboard = "dashboard"
    const val cashier = "cashier"
    const val products = "products"
    const val customers = "customers"
    const val transactions = "transactions"
    const val cash = "cash"
    const val expenses = "expenses"
    const val reports = "reports"
    const val printer = "printer"
    const val settings = "settings"
    const val sync = "sync"
    const val scanner = "scanner"
}

private data class Destination(val route: String, val label: String, val icon: ImageVector, val ownerOnly: Boolean = false)

private val ownerDestinations = listOf(
    Destination(NavRoute.dashboard, "Beranda", Icons.Default.Home),
    Destination(NavRoute.cashier, "Kasir", Icons.Default.PointOfSale),
    Destination(NavRoute.transactions, "Riwayat", Icons.Default.ReceiptLong),
    Destination(NavRoute.products, "Produk", Icons.Default.Inventory2, true),
    Destination(NavRoute.customers, "Pelanggan", Icons.Default.People, true),
    Destination(NavRoute.reports, "Laporan", Icons.Default.Assessment, true),
    Destination(NavRoute.settings, "Pengaturan", Icons.Default.Settings, true)
)

private val cashierDestinations = listOf(
    Destination(NavRoute.dashboard, "Beranda", Icons.Default.Home),
    Destination(NavRoute.cashier, "Kasir", Icons.Default.PointOfSale),
    Destination(NavRoute.transactions, "Riwayat", Icons.Default.ReceiptLong),
    Destination(NavRoute.cash, "Kas", Icons.Default.AccountBalanceWallet),
    Destination(NavRoute.printer, "Printer", Icons.Default.Settings)
)

@Composable
fun AppNavGraph() {
    val context = LocalContext.current
    val navController = rememberNavController()
    val session = remember { AppModule.session(context) }
    val role by session.role.collectAsStateWithLifecycle()
    val checkoutVm: CheckoutViewModel = viewModel()
    val adaptive = rememberAdaptiveLayout()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val destinations = if (role == UserRole.OWNER) ownerDestinations else cashierDestinations

    NavHost(
        navController = navController,
        startDestination = NavRoute.splash,
        modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding()
    ) {
        composable(NavRoute.splash) { SplashScreen(navController) }
        composable(NavRoute.license) { LicenseScreen(navController, AppModule.license(context)) }
        composable(NavRoute.setup) { SetupWizardScreen(navController) }
        composable(NavRoute.pin) { PinLockScreen(navController) }
        composable(NavRoute.scanner) { BarcodeScannerScreen(navController) }

        composable(NavRoute.dashboard) {
            if (guard(role, false, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                DashboardOwnerScreen(navController)
            }
        }
        composable(NavRoute.cashier) {
            if (guard(role, false, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                CashierScreen(navController, checkoutVm)
            }
        }
        composable(NavRoute.transactions) {
            if (guard(role, false, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                TransactionsScreen(navController)
            }
        }
        composable(NavRoute.cash) {
            if (guard(role, false, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                CashSessionScreen(navController)
            }
        }
        composable(NavRoute.printer) {
            if (guard(role, false, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                PrinterSettingsScreen(navController)
            }
        }
        composable(NavRoute.products) {
            if (guard(role, true, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                ProductsScreen(navController)
            }
        }
        composable(NavRoute.customers) {
            if (guard(role, true, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                CustomersScreen(navController)
            }
        }
        composable(NavRoute.expenses) {
            if (guard(role, true, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                ExpensesScreen(navController)
            }
        }
        composable(NavRoute.reports) {
            if (guard(role, true, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                ReportsScreen(navController)
            }
        }
        composable(NavRoute.settings) {
            if (guard(role, true, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                StoreSettingsScreen(navController)
            }
        }
        composable(NavRoute.sync) {
            if (guard(role, true, navController)) Shell(navController, currentRoute, destinations, adaptive.showSideNavigation) {
                GoogleSyncScreen(navController)
            }
        }
    }
}

/** Proteksi hak akses: role divalidasi di sini, bukan hanya menyembunyikan tombol. */
@Composable
private fun guard(role: UserRole?, ownerOnly: Boolean, navController: NavHostController): Boolean {
    val allowed = role != null && (!ownerOnly || role == UserRole.OWNER)
    LaunchedEffect(allowed) {
        if (!allowed) {
            navController.navigate(NavRoute.pin) {
                popUpTo(NavRoute.dashboard) { inclusive = true }
                launchSingleTop = true
            }
        }
    }
    return allowed
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Shell(
    navController: NavHostController,
    currentRoute: String?,
    destinations: List<Destination>,
    sideNavigation: Boolean,
    content: @Composable () -> Unit
) {
    if (sideNavigation) {
        Row(modifier = Modifier.fillMaxSize()) {
            val scrollState = rememberScrollState()
            val cs = MaterialTheme.colorScheme
            Column(
                modifier = Modifier
                    .width(80.dp)
                    .verticalScroll(scrollState)
                    .padding(top = 16.dp, bottom = 16.dp)
            ) {
                destinations.forEach { dest ->
                    val isSelected = currentRoute == dest.route
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .clickable(
                                enabled = true,
                                onClick = {
                                    navController.navigate(dest.route) { launchSingleTop = true }
                                }
                            )
                            .background(
                                if (isSelected) cs.primaryContainer else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = dest.icon,
                                contentDescription = null,
                                tint = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant
                            )
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isSelected) cs.onPrimaryContainer else cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Box(Modifier.weight(1f)) { content() }
        }
    } else {
        // Material NavigationBar nyaman untuk maksimal 5 tujuan.
        // Sisa menu owner dipindahkan ke sheet "Lainnya" agar tidak berdesakan.
        val hasOverflow = destinations.size > 5
        val primary = if (hasOverflow) destinations.take(4) else destinations
        val overflow = if (hasOverflow) destinations.drop(4) else emptyList()
        var showMore by remember { mutableStateOf(false) }

        Scaffold(
            bottomBar = {
                NavigationBar {
                    primary.forEach { dest ->
                        NavigationBarItem(
                            selected = currentRoute == dest.route,
                            onClick = { navController.navigate(dest.route) { launchSingleTop = true } },
                            icon = { Icon(dest.icon, null) },
                            label = { Text(dest.label) }
                        )
                    }
                    if (overflow.isNotEmpty()) {
                        NavigationBarItem(
                            selected = overflow.any { it.route == currentRoute },
                            onClick = { showMore = true },
                            icon = { Icon(Icons.Default.MoreHoriz, null) },
                            label = { Text("Lainnya") }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding).fillMaxSize()) { content() }
        }

        if (showMore && overflow.isNotEmpty()) {
            ModalBottomSheet(onDismissRequest = { showMore = false }) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text(
                        "Menu Lainnya",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    overflow.forEach { dest ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    showMore = false
                                    navController.navigate(dest.route) { launchSingleTop = true }
                                }
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                dest.icon,
                                contentDescription = null,
                                tint = if (currentRoute == dest.route) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                dest.label,
                                modifier = Modifier.padding(start = 16.dp),
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (currentRoute == dest.route) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}
