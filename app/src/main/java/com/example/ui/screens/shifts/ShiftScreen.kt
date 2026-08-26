package com.example.ui.screens.shifts

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ShiftEntity
import com.example.ui.theme.PosErrorRed
import com.example.ui.theme.PosSuccessGreen
import com.example.ui.theme.PosWarningAmber
import com.example.ui.viewmodel.ShiftViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ShiftScreen(
    viewModel: ShiftViewModel
) {
    val activeShift by viewModel.activeShift.collectAsStateWithLifecycle(initialValue = null)
    val allShifts by viewModel.allShifts.collectAsStateWithLifecycle(initialValue = emptyList())
    val showStartShift by viewModel.showStartShiftDialog.collectAsStateWithLifecycle()
    val showCloseShift by viewModel.showCloseShiftDialog.collectAsStateWithLifecycle()
    val showCashDrop by viewModel.showCashDropDialog.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    val dateFormat = SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.getDefault())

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
                text = "Cash Drawer & Shifts",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Shift lifecycle, opening float, cash drops, and drawer reconciliation",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Active Shift Card
            if (activeShift == null) {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.LockClock,
                            contentDescription = null,
                            tint = PosWarningAmber,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "No Active Shift Open",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Start a new shift with an opening cash float to begin taking transactions",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { viewModel.openStartShift() },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("open_shift_button")
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open New Shift")
                        }
                    }
                }
            } else {
                val shift = activeShift!!
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = PosSuccessGreen.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = "ACTIVE SHIFT",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = PosSuccessGreen,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text("Cashier: ${shift.cashierName}", fontWeight = FontWeight.Bold)
                            }
                            Text(
                                text = "Started: ${dateFormat.format(Date(shift.startTime))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Financial Reconciliation Breakdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Starting Float", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$${String.format(Locale.US, "%.2f", shift.startingCash)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Column {
                                Text("Cash Sales", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$${String.format(Locale.US, "%.2f", shift.cashSalesTotal)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PosSuccessGreen)
                            }
                            Column {
                                Text("Expected in Drawer", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text("$${String.format(Locale.US, "%.2f", shift.expectedCash)}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.openCashDrop() },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Cash In / Out")
                            }

                            Button(
                                onClick = { viewModel.openCloseShift() },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PosErrorRed),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("close_shift_button")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Close Shift")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Shift History List
            Text(
                text = "Past Shift Audit Logs",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(allShifts.filter { !it.isOpen }, key = { it.id }) { s ->
                    PastShiftRow(shift = s, dateFormat = dateFormat)
                }
            }
        }
    }

    if (showStartShift) {
        StartShiftDialog(
            onDismiss = { viewModel.closeStartShift() },
            onConfirm = { float, notes -> viewModel.startShift(float, notes) }
        )
    }

    if (showCloseShift && activeShift != null) {
        CloseShiftDialog(
            shift = activeShift!!,
            onDismiss = { viewModel.closeCloseShift() },
            onConfirm = { counted, notes -> viewModel.closeShift(activeShift!!.id, counted, notes) }
        )
    }

    if (showCashDrop && activeShift != null) {
        CashDropDialog(
            onDismiss = { viewModel.closeCashDrop() },
            onConfirm = { amount, isAdd, reason -> viewModel.recordCashMovement(activeShift!!.id, amount, isAdd, reason) }
        )
    }
}

@Composable
fun PastShiftRow(shift: ShiftEntity, dateFormat: SimpleDateFormat) {
    val diff = shift.cashDifference ?: 0.0
    val isBalanced = diff == 0.0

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
                Text(shift.cashierName, fontWeight = FontWeight.Bold)
                Text(
                    text = "${dateFormat.format(Date(shift.startTime))} • ${shift.totalTransactions} orders",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$${String.format(Locale.US, "%.2f", shift.totalSalesAmount)} Total",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isBalanced) "Balanced ($0.00)" else if (diff > 0) "+$${String.format(Locale.US, "%.2f", diff)} Over" else "-$${String.format(Locale.US, "%.2f", kotlin.math.abs(diff))} Short",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isBalanced) PosSuccessGreen else PosErrorRed,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun StartShiftDialog(
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var floatStr by remember { mutableStateOf("100.00") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Open Shift & Set Starting Cash") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Count the physical cash in the drawer before opening the register.")
                OutlinedTextField(
                    value = floatStr,
                    onValueChange = { floatStr = it },
                    label = { Text("Starting Cash Float ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Shift Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                val f = floatStr.toDoubleOrNull() ?: 0.0
                onConfirm(f, notes)
            }) {
                Text("Open Register")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CloseShiftDialog(
    shift: ShiftEntity,
    onDismiss: () -> Unit,
    onConfirm: (Double, String) -> Unit
) {
    var countedCashStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", shift.expectedCash)) }
    var notes by remember { mutableStateOf("") }

    val counted = countedCashStr.toDoubleOrNull() ?: 0.0
    val diff = counted - shift.expectedCash

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Close Shift & Drawer Reconciliation") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Expected Drawer Cash: $${String.format(Locale.US, "%.2f", shift.expectedCash)}", fontWeight = FontWeight.Bold)
                        Text("Transactions: ${shift.totalTransactions} • Sales: $${String.format(Locale.US, "%.2f", shift.totalSalesAmount)}", style = MaterialTheme.typography.bodySmall)
                    }
                }

                OutlinedTextField(
                    value = countedCashStr,
                    onValueChange = { countedCashStr = it },
                    label = { Text("Actual Cash Counted ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (diff == 0.0) "Drawer is Balanced" else if (diff > 0) "Cash Drawer is OVER by +$${String.format(Locale.US, "%.2f", diff)}" else "Cash Drawer is SHORT by -$${String.format(Locale.US, "%.2f", kotlin.math.abs(diff))}",
                    fontWeight = FontWeight.Bold,
                    color = if (diff == 0.0) PosSuccessGreen else PosErrorRed
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Closing Notes / Discrepancy explanation") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(counted, notes) },
                colors = ButtonDefaults.buttonColors(containerColor = PosErrorRed)
            ) {
                Text("Confirm & Close Shift")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CashDropDialog(
    onDismiss: () -> Unit,
    onConfirm: (Double, Boolean, String) -> Unit
) {
    var amountStr by remember { mutableStateOf("") }
    var isAdd by remember { mutableStateOf(false) }
    var reason by remember { mutableStateOf("Safe Drop / Float adjustment") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Cash In / Cash Drop") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = !isAdd,
                        onClick = { isAdd = false },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("Cash Drop (Out)")
                    }
                    SegmentedButton(
                        selected = isAdd,
                        onClick = { isAdd = true },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("Float Add (In)")
                    }
                }

                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text("Amount ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Reason / Staff Signature") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val a = amountStr.toDoubleOrNull() ?: 0.0
                    if (a > 0) onConfirm(a, isAdd, reason)
                },
                enabled = (amountStr.toDoubleOrNull() ?: 0.0) > 0
            ) {
                Text("Record Cash Movement")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
