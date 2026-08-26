package com.example.ui.screens.orders

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.SaleEntity
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.ui.theme.PosErrorRed
import com.example.ui.theme.PosSuccessGreen
import com.example.ui.theme.PosWarningAmber
import com.example.ui.viewmodel.OrdersViewModel
import com.example.ui.viewmodel.PosViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun OrdersHistoryScreen(
    ordersViewModel: OrdersViewModel,
    posViewModel: PosViewModel
) {
    val allCompletedSales by ordersViewModel.allSales.collectAsStateWithLifecycle(initialValue = emptyList())
    val selectedSale by ordersViewModel.selectedSale.collectAsStateWithLifecycle()
    val selectedSaleItems by ordersViewModel.selectedSaleItems.collectAsStateWithLifecycle()
    val showRefundDialog by ordersViewModel.showRefundDialog.collectAsStateWithLifecycle()
    val message by ordersViewModel.message.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            ordersViewModel.clearMessage()
        }
    }

    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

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
                text = "Orders & Transactions",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Reprint receipts, view order details, and process manager-authorized refunds",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Order History Content
            if (selectedSale != null) {
                // Sale Details Panel
                val sale = selectedSale!!
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Receipt #${sale.receiptNumber}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(dateFormat.format(Date(sale.timestamp)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconButton(onClick = { ordersViewModel.clearSelectedSale() }) {
                                Icon(Icons.Default.Close, contentDescription = "Close")
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Cashier: ${sale.cashierName} • Payment: ${sale.paymentMethod.name}")
                        if (!sale.customerName.isNullOrBlank()) Text("Customer: ${sale.customerName}")

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Items Purchased:", fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(4.dp))

                        for (item in selectedSaleItems) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${item.quantity}x ${item.productName}")
                                Text("$${String.format(Locale.US, "%.2f", item.lineTotal)}", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Paid:", fontWeight = FontWeight.Bold)
                            Text("$${String.format(Locale.US, "%.2f", sale.totalAmount)}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        if (sale.status == OrderStatus.COMPLETED) {
                            Button(
                                onClick = { ordersViewModel.openRefundDialog() },
                                colors = ButtonDefaults.buttonColors(containerColor = PosErrorRed),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Undo, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Process Refund / Return")
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = PosErrorRed.copy(alpha = 0.15f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Order has been REFUNDED",
                                    color = PosErrorRed,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            } else if (allCompletedSales.isNotEmpty()) {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(allCompletedSales, key = { it.id }) { sale ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { ordersViewModel.selectSale(sale) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("#${sale.receiptNumber}", fontWeight = FontWeight.Bold)
                                    Text("${sale.cashierName} • ${dateFormat.format(Date(sale.timestamp))}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("$${String.format(Locale.US, "%.2f", sale.totalAmount)}", fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                    Text(sale.paymentMethod.name, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Transactions will appear here after checkout", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    if (showRefundDialog && selectedSale != null) {
        RefundDialog(
            sale = selectedSale!!,
            onDismiss = { ordersViewModel.closeRefundDialog() },
            onConfirmRefund = { reason, restock, pin ->
                ordersViewModel.processRefund(selectedSale!!.id, reason, restock, pin)
            }
        )
    }
}

@Composable
fun RefundDialog(
    sale: SaleEntity,
    onDismiss: () -> Unit,
    onConfirmRefund: (reason: String, restock: Boolean, managerPin: String) -> Unit
) {
    var reason by remember { mutableStateOf("Customer Return / Defective") }
    var restockInventory by remember { mutableStateOf(true) }
    var managerPin by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Manager Authorized Refund") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Refund amount: $${String.format(Locale.US, "%.2f", sale.totalAmount)} for Receipt #${sale.receiptNumber}")

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Refund Reason") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = restockInventory,
                        onCheckedChange = { restockInventory = it }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Return items back to inventory stock")
                }

                OutlinedTextField(
                    value = managerPin,
                    onValueChange = { managerPin = it },
                    label = { Text("Manager PIN (e.g. 1234) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmRefund(reason, restockInventory, managerPin) },
                enabled = managerPin.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PosErrorRed)
            ) {
                Text("Authorize Refund")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
