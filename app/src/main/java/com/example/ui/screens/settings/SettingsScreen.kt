package com.example.ui.screens.settings

import android.bluetooth.BluetoothDevice
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.BusinessProfileEntity
import com.example.data.local.entity.TaxRateEntity
import com.example.data.local.entity.UserEntity
import com.example.data.model.UserRole
import com.example.ui.theme.PosSuccessGreen
import com.example.ui.viewmodel.SettingsViewModel

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel
) {
    val businessProfile by viewModel.businessProfile.collectAsStateWithLifecycle(initialValue = null)
    val allTaxRates by viewModel.allTaxRates.collectAsStateWithLifecycle(initialValue = emptyList())
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle(initialValue = emptyList())
    val pairedPrinters by viewModel.pairedPrinters.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()
    val pendingCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle(initialValue = 0)
    val message by viewModel.message.collectAsStateWithLifecycle()

    var activeTab by remember { mutableStateOf(0) } // 0: Business, 1: Hardware & Printer, 2: Sync, 3: Staff

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                text = "Settings & Hardware",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Store configuration, Bluetooth thermal printers, tax rates & offline sync",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Navigation Tabs
            ScrollableTabRow(
                selectedTabIndex = activeTab,
                edgePadding = 0.dp
            ) {
                Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Store Profile") })
                Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Thermal Printer") })
                Tab(selected = activeTab == 2, onClick = { activeTab = 2 }, text = { Text("Cloud Sync") })
                Tab(selected = activeTab == 3, onClick = { activeTab = 3 }, text = { Text("Staff & PINs") })
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (activeTab) {
                0 -> BusinessProfileSettings(
                    profile = businessProfile ?: BusinessProfileEntity(),
                    onSave = { viewModel.saveBusinessProfile(it) }
                )
                1 -> HardwarePrinterSettings(
                    pairedPrinters = pairedPrinters,
                    profile = businessProfile ?: BusinessProfileEntity(),
                    onRefresh = { viewModel.refreshPrinters() },
                    onTestPrint = { viewModel.testPrinterConnection(it) },
                    onTestDrawer = { viewModel.testCashDrawer(it) },
                    onUpdateProfile = { viewModel.saveBusinessProfile(it) }
                )
                2 -> CloudSyncDashboard(
                    isOnline = isOnline,
                    isSyncing = isSyncing,
                    pendingCount = pendingCount,
                    onTriggerSync = { viewModel.triggerManualSync() }
                )
                3 -> StaffUsersSettings(
                    users = allUsers,
                    onAddUser = { name, email, role, pin -> viewModel.createStaffUser(name, email, role, pin) }
                )
            }
        }
    }
}

@Composable
fun BusinessProfileSettings(
    profile: BusinessProfileEntity,
    onSave: (BusinessProfileEntity) -> Unit
) {
    var businessName by remember(profile) { mutableStateOf(profile.businessName) }
    var address by remember(profile) { mutableStateOf(profile.address) }
    var phone by remember(profile) { mutableStateOf(profile.phone) }
    var email by remember(profile) { mutableStateOf(profile.email) }
    var taxId by remember(profile) { mutableStateOf(profile.taxId) }
    var currencySymbol by remember(profile) { mutableStateOf(profile.currencySymbol) }
    var receiptHeader by remember(profile) { mutableStateOf(profile.receiptHeader) }
    var receiptFooter by remember(profile) { mutableStateOf(profile.receiptFooter) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = businessName,
            onValueChange = { businessName = it },
            label = { Text("Store / Business Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Phone Number") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = taxId,
                onValueChange = { taxId = it },
                label = { Text("Tax Registration ID") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Store Address") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = currencySymbol,
            onValueChange = { currencySymbol = it },
            label = { Text("Currency Symbol (e.g. $, €, £, ¥)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = receiptHeader,
            onValueChange = { receiptHeader = it },
            label = { Text("Receipt Custom Header Note") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = receiptFooter,
            onValueChange = { receiptFooter = it },
            label = { Text("Receipt Footer Note (e.g. Return Policy)") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Button(
            onClick = {
                onSave(
                    profile.copy(
                        businessName = businessName,
                        address = address,
                        phone = phone,
                        email = email,
                        taxId = taxId,
                        currencySymbol = currencySymbol,
                        receiptHeader = receiptHeader,
                        receiptFooter = receiptFooter
                    )
                )
            },
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Save Store Settings", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun HardwarePrinterSettings(
    pairedPrinters: List<BluetoothDevice>,
    profile: BusinessProfileEntity,
    onRefresh: () -> Unit,
    onTestPrint: (BluetoothDevice) -> Unit,
    onTestDrawer: (BluetoothDevice) -> Unit,
    onUpdateProfile: (BusinessProfileEntity) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Printer Specs
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Thermal Printer Specifications", fontWeight = FontWeight.Bold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Paper Roll Width")
                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(
                            selected = profile.paperSizeMm == 58,
                            onClick = { onUpdateProfile(profile.copy(paperSizeMm = 58)) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                        ) {
                            Text("58mm")
                        }
                        SegmentedButton(
                            selected = profile.paperSizeMm == 80,
                            onClick = { onUpdateProfile(profile.copy(paperSizeMm = 80)) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                        ) {
                            Text("80mm")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Auto Cut Paper after print")
                    Switch(
                        checked = profile.autoCutPaper,
                        onCheckedChange = { onUpdateProfile(profile.copy(autoCutPaper = it)) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Kick Cash Drawer via RJ11")
                    Switch(
                        checked = profile.cashDrawerKick,
                        onCheckedChange = { onUpdateProfile(profile.copy(cashDrawerKick = it)) }
                    )
                }
            }
        }

        // Bluetooth Paired Devices
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Paired Bluetooth Thermal Printers", fontWeight = FontWeight.Bold)
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Scan Bluetooth")
                    }
                }

                if (pairedPrinters.isEmpty()) {
                    Text(
                        text = "No paired Bluetooth printers found. Pair your ESC/POS thermal printer in Android Settings first, then tap Refresh.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    pairedPrinters.forEach { device ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(device.name ?: "Thermal Printer", fontWeight = FontWeight.Bold)
                                    Text(device.address, style = MaterialTheme.typography.labelSmall)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(onClick = { onTestPrint(device) }) {
                                        Text("Test Print")
                                    }
                                    Button(onClick = { onTestDrawer(device) }) {
                                        Text("Open Drawer")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CloudSyncDashboard(
    isOnline: Boolean,
    isSyncing: Boolean,
    pendingCount: Int,
    onTriggerSync: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Card(
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Cloud Firestore Sync Status", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isOnline) "Connected to Cloud Backend" else "Offline Mode (Local Room Cache)",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isOnline) PosSuccessGreen else MaterialTheme.colorScheme.error
                        )
                    }

                    Icon(
                        imageVector = if (isOnline) Icons.Default.CloudDone else Icons.Default.CloudOff,
                        contentDescription = null,
                        tint = if (isOnline) PosSuccessGreen else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text("Pending Offline Changes: $pendingCount items waiting to sync")

                Button(
                    onClick = onTriggerSync,
                    enabled = !isSyncing,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSyncing) "Syncing with Cloud..." else "Force Sync Now")
                }
            }
        }
    }
}

@Composable
fun StaffUsersSettings(
    users: List<UserEntity>,
    onAddUser: (name: String, email: String, role: UserRole, pin: String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Cashier & Staff Accounts", fontWeight = FontWeight.Bold)
            Button(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Staff")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(users, key = { it.id }) { u ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(u.name, fontWeight = FontWeight.Bold)
                            Text("${u.role.name} • ${u.email}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text("PIN: ${u.pinCode}", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var name by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var pin by remember { mutableStateOf("1234") }
        var role by remember { mutableStateOf(UserRole.CASHIER) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Staff User") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Staff Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = pin, onValueChange = { pin = it }, label = { Text("Quick PIN Code") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank() && pin.isNotBlank()) {
                        onAddUser(name, email, role, pin)
                        showAddDialog = false
                    }
                }) {
                    Text("Add User")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}
