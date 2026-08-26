package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.hardware.HardwareBarcodeScannerListener
import com.example.ui.components.PosTopBar
import com.example.ui.navigation.Screen
import com.example.ui.navigation.posNavigationItems
import com.example.ui.screens.auth.AuthScreen
import com.example.ui.screens.customers.CustomerScreen
import com.example.ui.screens.inventory.InventoryScreen
import com.example.ui.screens.orders.OrdersHistoryScreen
import com.example.ui.screens.pos.PosScreen
import com.example.ui.screens.reports.ReportsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.shifts.ShiftScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.*

class MainActivity : ComponentActivity() {

    private val posApp: PosApplication
        get() = application as PosApplication

    private val posViewModel: PosViewModel by viewModels {
        PosViewModel.Factory(
            posApp.posRepository,
            posApp.inventoryRepository,
            posApp.authRepository,
            posApp.printerManager
        )
    }

    private val inventoryViewModel: InventoryViewModel by viewModels {
        InventoryViewModel.Factory(posApp.inventoryRepository)
    }

    private val customerViewModel: CustomerViewModel by viewModels {
        CustomerViewModel.Factory(posApp.customerRepository)
    }

    private val shiftViewModel: ShiftViewModel by viewModels {
        ShiftViewModel.Factory(posApp.shiftRepository, posApp.authRepository)
    }

    private val reportsViewModel: ReportsViewModel by viewModels {
        ReportsViewModel.Factory(posApp.reportsRepository, posApp.inventoryRepository)
    }

    private val ordersViewModel: OrdersViewModel by viewModels {
        OrdersViewModel.Factory(posApp.posRepository, posApp.authRepository)
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        SettingsViewModel.Factory(
            posApp.database.businessProfileDao(),
            posApp.database.taxRateDao(),
            posApp.authRepository,
            posApp.syncManager,
            posApp.printerManager
        )
    }

    private val authViewModel: AuthViewModel by viewModels {
        AuthViewModel.Factory(posApp.authRepository)
    }

    // Hardware Laser Barcode Scanner listener
    private val barcodeScannerListener by lazy {
        HardwareBarcodeScannerListener { barcode ->
            posViewModel.onBarcodeScanned(barcode)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (barcodeScannerListener.onKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                val isLocked by authViewModel.isLocked.collectAsStateWithLifecycle()

                if (isLocked) {
                    AuthScreen(viewModel = authViewModel)
                } else {
                    PosMainScaffold(
                        posViewModel = posViewModel,
                        inventoryViewModel = inventoryViewModel,
                        customerViewModel = customerViewModel,
                        shiftViewModel = shiftViewModel,
                        reportsViewModel = reportsViewModel,
                        ordersViewModel = ordersViewModel,
                        settingsViewModel = settingsViewModel,
                        authViewModel = authViewModel
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosMainScaffold(
    posViewModel: PosViewModel,
    inventoryViewModel: InventoryViewModel,
    customerViewModel: CustomerViewModel,
    shiftViewModel: ShiftViewModel,
    reportsViewModel: ReportsViewModel,
    ordersViewModel: OrdersViewModel,
    settingsViewModel: SettingsViewModel,
    authViewModel: AuthViewModel
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Screen.Checkout.route

    val configuration = LocalConfiguration.current
    val isTabletLandscape = configuration.screenWidthDp >= 840

    val businessProfile by posViewModel.businessProfile.collectAsStateWithLifecycle(initialValue = null)
    val currentUser by authViewModel.currentUser.collectAsStateWithLifecycle()
    val activeShift by shiftViewModel.activeShift.collectAsStateWithLifecycle(initialValue = null)
    val isOnline by settingsViewModel.isOnline.collectAsStateWithLifecycle()
    val isSyncing by settingsViewModel.isSyncing.collectAsStateWithLifecycle()
    val pendingSyncCount by settingsViewModel.pendingSyncCount.collectAsStateWithLifecycle(initialValue = 0)

    Scaffold(
        topBar = {
            PosTopBar(
                businessProfile = businessProfile,
                currentUser = currentUser,
                activeShift = activeShift,
                isOnline = isOnline,
                isSyncing = isSyncing,
                pendingSyncCount = pendingSyncCount,
                onSyncClick = { settingsViewModel.triggerManualSync() },
                onLockClick = { authViewModel.lockScreen() },
                onShiftClick = { navController.navigate(Screen.Shifts.route) },
                onUserClick = { navController.navigate(Screen.Settings.route) }
            )
        },
        bottomBar = {
            if (!isTabletLandscape) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp,
                        modifier = Modifier.testTag("pos_bottom_navigation")
                    ) {
                        posNavigationItems.forEach { screen ->
                            val isSelected = currentRoute == screen.route
                            NavigationBarItem(
                                selected = isSelected,
                                onClick = {
                                    if (currentRoute != screen.route) {
                                        navController.navigate(screen.route) {
                                            popUpTo(Screen.Checkout.route) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (isSelected) screen.selectedIcon else screen.unselectedIcon,
                                        contentDescription = screen.title
                                    )
                                },
                                label = {
                                    Text(
                                        screen.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.testTag("nav_${screen.route}")
                            )
                        }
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
            // Wide Screen / Tablet Navigation Rail
            if (isTabletLandscape) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.height(8.dp))
                    posNavigationItems.forEach { screen ->
                        val isSelected = currentRoute == screen.route
                        NavigationRailItem(
                            selected = isSelected,
                            onClick = {
                                if (currentRoute != screen.route) {
                                    navController.navigate(screen.route) {
                                        popUpTo(Screen.Checkout.route) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (isSelected) screen.selectedIcon else screen.unselectedIcon,
                                    contentDescription = screen.title
                                )
                            },
                            label = { Text(screen.title) },
                            modifier = Modifier.testTag("nav_rail_${screen.route}")
                        )
                    }
                }
                VerticalDivider()
            }

            // Screen Destination Host
            NavHost(
                navController = navController,
                startDestination = Screen.Checkout.route,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                composable(Screen.Checkout.route) {
                    PosScreen(
                        viewModel = posViewModel,
                        onNavigateToCustomers = { navController.navigate(Screen.Customers.route) }
                    )
                }
                composable(Screen.Orders.route) {
                    OrdersHistoryScreen(
                        ordersViewModel = ordersViewModel,
                        posViewModel = posViewModel
                    )
                }
                composable(Screen.Inventory.route) {
                    InventoryScreen(viewModel = inventoryViewModel)
                }
                composable(Screen.Customers.route) {
                    CustomerScreen(viewModel = customerViewModel)
                }
                composable(Screen.Reports.route) {
                    ReportsScreen(viewModel = reportsViewModel)
                }
                composable(Screen.Shifts.route) {
                    ShiftScreen(viewModel = shiftViewModel)
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(viewModel = settingsViewModel)
                }
            }
        }
    }
}
