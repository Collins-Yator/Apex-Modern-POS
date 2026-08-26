package com.example.ui.screens.pos

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.CustomerEntity
import com.example.data.model.PaymentMethod
import com.example.data.model.CartSummary
import com.example.ui.theme.PosSuccessGreen
import java.util.Locale

@Composable
fun CheckoutDialog(
    cartSummary: CartSummary,
    selectedCustomer: CustomerEntity?,
    currency: String,
    onDismiss: () -> Unit,
    onConfirmPayment: (PaymentMethod, Double, Int, Double) -> Unit
) {
    var selectedMethod by remember { mutableStateOf(PaymentMethod.CASH) }
    var amountTenderedInput by remember { mutableStateOf(String.format(Locale.US, "%.2f", cartSummary.totalAmount)) }
    var tipPercent by remember { mutableStateOf(0) }
    var customTipInput by remember { mutableStateOf("") }
    var redeemPoints by remember { mutableStateOf(false) }

    val tipAmount = when (tipPercent) {
        10 -> cartSummary.totalAmount * 0.10
        15 -> cartSummary.totalAmount * 0.15
        20 -> cartSummary.totalAmount * 0.20
        -1 -> customTipInput.toDoubleOrNull() ?: 0.0
        else -> 0.0
    }

    val availablePoints = selectedCustomer?.loyaltyPoints ?: 0
    // Every 100 points = $5 discount
    val pointsDiscount = if (redeemPoints && availablePoints >= 20) (availablePoints / 20) * 1.0 else 0.0
    val pointsUsed = if (redeemPoints) (pointsDiscount * 20).toInt() else 0

    val finalTotal = (cartSummary.totalAmount + tipAmount - pointsDiscount).coerceAtLeast(0.0)
    val tendered = amountTenderedInput.toDoubleOrNull() ?: finalTotal
    val changeDue = (tendered - finalTotal).coerceAtLeast(0.0)

    val quickCashOptions = listOf(
        finalTotal,
        kotlin.math.ceil(finalTotal / 5.0) * 5.0,
        kotlin.math.ceil(finalTotal / 10.0) * 10.0,
        kotlin.math.ceil(finalTotal / 20.0) * 20.0,
        100.0
    ).distinct().filter { it >= finalTotal }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
                .padding(12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Checkout Payment",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Big Total Header Card
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "AMOUNT DUE",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "$currency${String.format(Locale.US, "%.2f", finalTotal)}",
                                style = MaterialTheme.typography.displaySmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (tipAmount > 0 || pointsDiscount > 0) {
                                Text(
                                    text = "Includes $currency${String.format(Locale.US, "%.2f", tipAmount)} tip" + if (pointsDiscount > 0) " (-$currency${String.format(Locale.US, "%.2f", pointsDiscount)} points)" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Payment Method Tabs
                    Text(
                        text = "Payment Method",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaymentMethodTab(
                            title = "Cash",
                            icon = Icons.Default.Payments,
                            isSelected = selectedMethod == PaymentMethod.CASH,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedMethod = PaymentMethod.CASH
                                amountTenderedInput = String.format(Locale.US, "%.2f", finalTotal)
                            }
                        )
                        PaymentMethodTab(
                            title = "Card",
                            icon = Icons.Default.CreditCard,
                            isSelected = selectedMethod == PaymentMethod.CARD,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedMethod = PaymentMethod.CARD
                                amountTenderedInput = String.format(Locale.US, "%.2f", finalTotal)
                            }
                        )
                        PaymentMethodTab(
                            title = "Mobile",
                            icon = Icons.Default.PhoneAndroid,
                            isSelected = selectedMethod == PaymentMethod.MOBILE_MONEY,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                selectedMethod = PaymentMethod.MOBILE_MONEY
                                amountTenderedInput = String.format(Locale.US, "%.2f", finalTotal)
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // CASH Options & Quick Tender
                    if (selectedMethod == PaymentMethod.CASH) {
                        Text(
                            text = "Tendered Cash & Change",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(quickCashOptions) { amount ->
                                SuggestionChip(
                                    onClick = { amountTenderedInput = String.format(Locale.US, "%.2f", amount) },
                                    label = { Text("$currency${String.format(Locale.US, "%.2f", amount)}") },
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = amountTenderedInput,
                                onValueChange = { amountTenderedInput = it },
                                label = { Text("Amount Tendered") },
                                prefix = { Text(currency) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f)
                            )

                            // Change Due Card
                            Card(
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (changeDue > 0) PosSuccessGreen.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text("Change Due", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        text = "$currency${String.format(Locale.US, "%.2f", changeDue)}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (changeDue > 0) PosSuccessGreen else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tip Selector
                    Text(
                        text = "Add Tip (Optional)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(0, 10, 15, 20).forEach { pct ->
                            FilterChip(
                                selected = tipPercent == pct,
                                onClick = { tipPercent = pct },
                                label = { Text(if (pct == 0) "No Tip" else "$pct%") },
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Customer Loyalty Redemption
                    if (selectedCustomer != null && availablePoints >= 20) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                .clickable { redeemPoints = !redeemPoints }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = redeemPoints,
                                onCheckedChange = { redeemPoints = it }
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text(
                                    text = "Redeem Loyalty Points (${availablePoints} available)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Save $currency${String.format(Locale.US, "%.2f", (availablePoints / 20) * 1.0)} on this order",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PosSuccessGreen
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Complete Order Button
                Button(
                    onClick = {
                        onConfirmPayment(selectedMethod, tendered, pointsUsed, tipAmount)
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("confirm_payment_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = PosSuccessGreen)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(22.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Complete Payment ($currency${String.format(Locale.US, "%.2f", finalTotal)})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun PaymentMethodTab(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .height(54.dp)
            .clickable { onClick() }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(title, fontWeight = FontWeight.Bold)
        }
    }
}
