package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.BillSavedSuccessDialog
import com.example.ui.components.StockInventorySheet
import com.example.ui.components.UdharKhataDirectorySheet
import com.example.ui.screens.BarcodeScannerScreen
import com.example.ui.screens.BillLookScreen
import com.example.ui.screens.CollectPaymentScreen
import com.example.ui.screens.FastBillingScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.ReportsSummaryScreen
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.DeepTealContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SlateMuted

object KhataRoutes {
    const val HOME = "home_dashboard"
    const val BILLING = "fast_billing"
    const val BARCODE_SCANNER = "barcode_scanner"
    const val COLLECT_PAYMENT = "collect_payment"
    const val BILL_LOOK = "bill_look"
    const val REPORTS = "reports_summary"
}

private data class TopDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun KhataProApp(
    viewModel: KhataViewModel = viewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val products by viewModel.products.collectAsStateWithLifecycle()
    val customers by viewModel.customers.collectAsStateWithLifecycle()
    val bills by viewModel.bills.collectAsStateWithLifecycle()
    val settings by viewModel.shopSettings.collectAsStateWithLifecycle()
    val cartTotals by viewModel.cartTotals.collectAsStateWithLifecycle()
    val todayStats by viewModel.todayStats.collectAsStateWithLifecycle()
    val lastCompletedBill by viewModel.lastCompletedBill.collectAsStateWithLifecycle()
    val scanFeedback by viewModel.scanFeedback.collectAsStateWithLifecycle()
    val unknownBarcodeDraft by viewModel.unknownBarcodeDraft.collectAsStateWithLifecycle()
    val isLookingUpBarcode by viewModel.isLookingUpBarcode.collectAsStateWithLifecycle()

    var showStockSheet by remember { mutableStateOf(false) }
    var showUdharSheet by remember { mutableStateOf(false) }

    val topDestinations = remember {
        listOf(
            TopDestination(KhataRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
            TopDestination(KhataRoutes.BILLING, "Billing", Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong),
            TopDestination(KhataRoutes.BILL_LOOK, "Bill Look", Icons.Filled.Palette, Icons.Outlined.Palette),
            TopDestination(KhataRoutes.REPORTS, "Reports", Icons.Filled.Assessment, Icons.Outlined.Assessment)
        )
    }

    val isFullScreenFlow = currentDestination?.route == KhataRoutes.COLLECT_PAYMENT ||
        currentDestination?.route == KhataRoutes.BARCODE_SCANNER

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp && !isFullScreenFlow

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!isFullScreenFlow && !useNavRail) {
                    NavigationBar(containerColor = Color.White) {
                        topDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DeepTeal,
                                    selectedTextColor = DeepTeal,
                                    indicatorColor = DeepTealContainer,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = Color.White,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = { Text(dest.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = KhataRoutes.HOME
                    ) {
                        composable(KhataRoutes.HOME) {
                            HomeDashboardScreen(
                                settings = settings,
                                todayStats = todayStats,
                                products = products,
                                customers = customers,
                                bills = bills,
                                onNewBillClick = { navigateTop(KhataRoutes.BILLING) },
                                onScanBillClick = { navController.navigate(KhataRoutes.BARCODE_SCANNER) },
                                onEditShopName = viewModel::updateShopName,
                                onOpenStockSheet = { showStockSheet = true },
                                onOpenUdharSheet = { showUdharSheet = true },
                                onOpenReports = { navigateTop(KhataRoutes.REPORTS) },
                                onMarkBillWhatsapp = viewModel::markBillSentOnWhatsapp
                            )
                        }
                        composable(KhataRoutes.BILLING) {
                            FastBillingScreen(
                                products = products,
                                cartTotals = cartTotals,
                                onAddToCart = viewModel::addToCart,
                                onDecrementFromCart = viewModel::decrementFromCart,
                                onRemoveFromCart = viewModel::removeFromCart,
                                onClearCart = viewModel::clearCart,
                                onAddNewProduct = viewModel::addProduct,
                                onScanBarcode = { navController.navigate(KhataRoutes.BARCODE_SCANNER) },
                                onProceedToPayment = {
                                    navController.navigate(KhataRoutes.COLLECT_PAYMENT)
                                }
                            )
                        }
                        composable(KhataRoutes.BARCODE_SCANNER) {
                            BarcodeScannerScreen(
                                cartTotals = cartTotals,
                                products = products,
                                scanFeedback = scanFeedback,
                                isLookingUp = isLookingUpBarcode,
                                unknownBarcodeDraft = unknownBarcodeDraft,
                                onBarcodeDetected = viewModel::onBarcodeScanned,
                                onClearFeedback = viewModel::clearScanFeedback,
                                onDismissUnknownBarcode = viewModel::dismissUnknownBarcode,
                                onSaveUnknownProduct = viewModel::addProductFromScan,
                                onIncrementProduct = viewModel::addToCart,
                                onDecrementProduct = viewModel::decrementFromCart,
                                onRemoveProduct = viewModel::removeFromCart,
                                onUpdateProduct = viewModel::updateProduct,
                                onUpdateProductPrice = viewModel::updateProductPrice,
                                onCheckout = { navController.navigate(KhataRoutes.COLLECT_PAYMENT) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(KhataRoutes.COLLECT_PAYMENT) {
                            CollectPaymentScreen(
                                cartTotals = cartTotals,
                                settings = settings,
                                customers = customers,
                                onBack = { navController.popBackStack() },
                                onConfirmUpi = {
                                    viewModel.completeUpiPayment {
                                        navController.popBackStack()
                                    }
                                },
                                onConfirmCash = {
                                    viewModel.completeCashPayment {
                                        navController.popBackStack()
                                    }
                                },
                                onConfirmCard = {
                                    viewModel.completeCardPayment {
                                        navController.popBackStack()
                                    }
                                },
                                onConfirmUdhar = { customer ->
                                    viewModel.completeUdharPayment(customer) {
                                        navController.popBackStack()
                                    }
                                },
                                onConfirmSplit = { cashPortion, upiPortion ->
                                    viewModel.completeSplitPayment(cashPortion, upiPortion) {
                                        navController.popBackStack()
                                    }
                                },
                                onAddCustomer = viewModel::addCustomer
                            )
                        }
                        composable(KhataRoutes.BILL_LOOK) {
                            BillLookScreen(
                                settings = settings,
                                latestBill = bills.firstOrNull(),
                                onSelectTemplate = viewModel::updateBillTemplate,
                                onSelectAccentColor = viewModel::updateAccentColor,
                                onSelectPaperSize = viewModel::updatePaperSize,
                                onSaveShopDetails = viewModel::updateShopDetails,
                                onUpdateLogoPath = viewModel::updateLogoPath,
                                onWhatsappShared = viewModel::incrementTemplateWhatsappShare
                            )
                        }
                        composable(KhataRoutes.REPORTS) {
                            ReportsSummaryScreen(
                                settings = settings,
                                todayStats = todayStats,
                                bills = bills,
                                onMarkBillWhatsapp = viewModel::markBillSentOnWhatsapp
                            )
                        }
                    }
                }
            }
        }
    }

    lastCompletedBill?.let { savedBill ->
        BillSavedSuccessDialog(
            bill = savedBill,
            settings = settings,
            onShareWhatsapp = {
                viewModel.markBillSentOnWhatsapp(savedBill.id)
                viewModel.dismissLastCompletedBill()
            },
            onDismiss = viewModel::dismissLastCompletedBill
        )
    }

    if (showStockSheet) {
        StockInventorySheet(
            products = products,
            onRestock = viewModel::restockProduct,
            onUpdateProduct = viewModel::updateProduct,
            onAddNewItem = {
                showStockSheet = false
                navigateTop(KhataRoutes.BILLING)
            },
            onDismiss = { showStockSheet = false }
        )
    }

    if (showUdharSheet) {
        UdharKhataDirectorySheet(
            customers = customers,
            settings = settings,
            onRecordPayment = viewModel::recordUdharPayment,
            onAddCustomer = { name, phone, limit -> viewModel.addCustomer(name, phone, limit) },
            onDismiss = { showUdharSheet = false }
        )
    }
}
