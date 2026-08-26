package com.example.ui.screens.inventory

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.ProductEntity
import com.example.data.model.StockMovementReason

@Composable
fun StockAdjustmentDialog(
    product: ProductEntity,
    onDismiss: () -> Unit,
    onConfirm: (changeAmount: Int, reason: StockMovementReason, note: String) -> Unit
) {
    var quantityChangeStr by remember { mutableStateOf("") }
    var isAddition by remember { mutableStateOf(true) }
    var selectedReason by remember { mutableStateOf(StockMovementReason.RESTOCK) }
    var note by remember { mutableStateOf("") }

    val qty = quantityChangeStr.toIntOrNull() ?: 0
    val effectiveDelta = if (isAddition) qty else -qty
    val newTotalStock = product.stockQuantity + effectiveDelta

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Adjust Stock",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                // Current vs Result Stock Box
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Current Stock", style = MaterialTheme.typography.labelSmall)
                            Text("${product.stockQuantity}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("New Stock", style = MaterialTheme.typography.labelSmall)
                            Text("$newTotalStock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                // Add / Deduct Segmented
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = isAddition,
                        onClick = {
                            isAddition = true
                            selectedReason = StockMovementReason.RESTOCK
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text("+ Add Stock")
                    }
                    SegmentedButton(
                        selected = !isAddition,
                        onClick = {
                            isAddition = false
                            selectedReason = StockMovementReason.DAMAGE
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text("- Deduct Stock")
                    }
                }

                OutlinedTextField(
                    value = quantityChangeStr,
                    onValueChange = { quantityChangeStr = it },
                    label = { Text("Quantity to ${if (isAddition) "Add" else "Deduct"}") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Reason for adjustment", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isAddition) {
                        listOf(StockMovementReason.RESTOCK, StockMovementReason.RETURN, StockMovementReason.AUDIT).forEach { r ->
                            FilterChip(
                                selected = selectedReason == r,
                                onClick = { selectedReason = r },
                                label = { Text(r.name) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        listOf(StockMovementReason.DAMAGE, StockMovementReason.ADJUSTMENT, StockMovementReason.AUDIT).forEach { r ->
                            FilterChip(
                                selected = selectedReason == r,
                                onClick = { selectedReason = r },
                                label = { Text(r.name) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Audit Note / PO # (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (qty > 0) {
                            onConfirm(effectiveDelta, selectedReason, note)
                        }
                    },
                    enabled = qty > 0,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Confirm Stock Adjustment", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
