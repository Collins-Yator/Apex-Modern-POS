package com.example.ui.screens.pos

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.hardware.ThermalPrinterManager
import com.example.data.local.entity.BusinessProfileEntity
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.ui.theme.PosSuccessGreen
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun ReceiptDialog(
    sale: SaleEntity,
    items: List<SaleItemEntity>,
    profile: BusinessProfileEntity,
    printerManager: ThermalPrinterManager,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val sym = profile.currencySymbol
    val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f)
                .padding(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Receipt Preview",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Realistic Paper Receipt View
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFAFAFA),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE0E0E0), RoundedCornerShape(8.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Store Header
                        Text(
                            text = profile.businessName,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Color.Black,
                            textAlign = TextAlign.Center
                        )
                        if (profile.address.isNotBlank()) {
                            Text(
                                text = profile.address,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.DarkGray,
                                textAlign = TextAlign.Center
                            )
                        }
                        if (profile.phone.isNotBlank()) {
                            Text(
                                text = "Tel: ${profile.phone}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.DarkGray
                            )
                        }
                        if (profile.taxId.isNotBlank()) {
                            Text(
                                text = "Tax ID: ${profile.taxId}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.DarkGray
                            )
                        }

                        ReceiptDashedDivider()

                        // Transaction Info
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            ReceiptMonoRow("Receipt #:", sale.receiptNumber)
                            ReceiptMonoRow("Date:", dateFormat.format(Date(sale.timestamp)))
                            ReceiptMonoRow("Cashier:", sale.cashierName)
                            if (!sale.customerName.isNullOrBlank()) {
                                ReceiptMonoRow("Customer:", sale.customerName)
                            }
                            ReceiptMonoRow("Payment:", sale.paymentMethod.name)
                        }

                        ReceiptDashedDivider()

                        // Items Table
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("QTY  ITEM", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                            Text("TOTAL", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                        }
                        Spacer(modifier = Modifier.height(4.dp))

                        for (item in items) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${item.quantity}x ${item.productName.take(18)}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = Color.Black,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "$sym${String.format(Locale.US, "%.2f", item.lineTotal)}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = Color.Black,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (item.discountPercent > 0) {
                                Text(
                                    text = "   (Disc ${item.discountPercent.toInt()}%)",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    color = Color.DarkGray
                                )
                            }
                        }

                        ReceiptDashedDivider()

                        // Totals
                        ReceiptMonoRow("Subtotal:", "$sym${String.format(Locale.US, "%.2f", sale.subtotal)}")
                        if (sale.discountAmount > 0) {
                            ReceiptMonoRow("Discount:", "-$sym${String.format(Locale.US, "%.2f", sale.discountAmount)}")
                        }
                        if (sale.taxAmount > 0) {
                            ReceiptMonoRow("Tax:", "$sym${String.format(Locale.US, "%.2f", sale.taxAmount)}")
                        }
                        if (sale.tipAmount > 0) {
                            ReceiptMonoRow("Tip:", "$sym${String.format(Locale.US, "%.2f", sale.tipAmount)}")
                        }

                        ReceiptDashedDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("TOTAL:", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.Black)
                            Text("$sym${String.format(Locale.US, "%.2f", sale.totalAmount)}", fontFamily = FontFamily.Monospace, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.Black)
                        }

                        if (sale.amountTendered > 0) {
                            ReceiptMonoRow("Tendered:", "$sym${String.format(Locale.US, "%.2f", sale.amountTendered)}")
                            ReceiptMonoRow("Change Due:", "$sym${String.format(Locale.US, "%.2f", sale.changeDue)}")
                        }

                        ReceiptDashedDivider()

                        if (profile.receiptFooter.isNotBlank()) {
                            Text(
                                text = profile.receiptFooter,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = Color.DarkGray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom Actions: Bluetooth ESC/POS Print, System Print, Share, Drawer
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val paired = printerManager.getPairedBluetoothDevices()
                            if (paired.isNotEmpty()) {
                                coroutineScope.launch {
                                    val bytes = printerManager.buildEscPosReceipt(sale, items, profile)
                                    val result = printerManager.printViaBluetooth(paired.first(), bytes)
                                    Toast.makeText(context, result.getOrNull() ?: "Print failed", Toast.LENGTH_SHORT).show()
                                }
                            } else {
                                // Fallback to system print dialog
                                printerManager.printUsingSystemPrintService(context, sale, items, profile)
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("print_receipt_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = PosSuccessGreen)
                    ) {
                        Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Print")
                    }

                    OutlinedButton(
                        onClick = {
                            printerManager.printUsingSystemPrintService(context, sale, items, profile)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("PDF")
                    }

                    FilledTonalIconButton(
                        onClick = {
                            val text = printerManager.generatePlainTextReceipt(sale, items, profile)
                            printerManager.shareReceipt(context, text)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = "Share Receipt")
                    }
                }
            }
        }
    }
}

@Composable
fun ReceiptDashedDivider() {
    Text(
        text = "- - - - - - - - - - - - - - - - - - - - - - - -",
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        color = Color.LightGray,
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
fun ReceiptMonoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color.DarkGray)
        Text(text = value, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = Color.Black, fontWeight = FontWeight.Medium)
    }
}
