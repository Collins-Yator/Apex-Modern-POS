package com.example.ui.screens.reports

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.PaymentMethod
import com.example.data.repository.PosDashboardMetrics
import com.example.ui.theme.PosSuccessGreen
import com.example.ui.viewmodel.ReportsViewModel
import java.util.Locale

@Composable
fun ReportsScreen(
    viewModel: ReportsViewModel
) {
    val context = LocalContext.current
    val metrics by viewModel.dashboardMetrics.collectAsStateWithLifecycle(initialValue = PosDashboardMetrics())
    val selectedRange by viewModel.selectedTimeRange.collectAsStateWithLifecycle()
    val allSales by viewModel.allSales.collectAsStateWithLifecycle(initialValue = emptyList())

    val totalPaymentVolume = (metrics.cashSales + metrics.cardSales + metrics.mobileSales).coerceAtLeast(0.01)
    val cashRatio = (metrics.cashSales / totalPaymentVolume).toFloat()
    val cardRatio = (metrics.cardSales / totalPaymentVolume).toFloat()
    val mobileRatio = (metrics.mobileSales / totalPaymentVolume).toFloat()

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    val csvText = buildCsv(metrics, allSales)
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, csvText)
                        putExtra(Intent.EXTRA_SUBJECT, "Apex POS Sales Report")
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Export Sales Report"))
                },
                icon = { Icon(Icons.Default.Download, contentDescription = null) },
                text = { Text("Export CSV") },
                containerColor = MaterialTheme.colorScheme.primary
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Analytics & Reports",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Real-time sales performance & financial metrics",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Time range selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Today", "Last 7 Days", "Last 30 Days").forEach { range ->
                    FilterChip(
                        selected = selectedRange == range,
                        onClick = { viewModel.setTimeRange(range) },
                        label = { Text(range) },
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // KPI Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(200.dp)
            ) {
                item {
                    KpiCard(
                        title = "Gross Revenue",
                        value = "$${String.format(Locale.US, "%.2f", metrics.todaySales)}",
                        subtitle = "${metrics.todayTransactions} transactions",
                        icon = Icons.Default.AttachMoney,
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                }
                item {
                    KpiCard(
                        title = "Gross Profit",
                        value = "$${String.format(Locale.US, "%.2f", metrics.todayGrossProfit)}",
                        subtitle = "Net of COGS & Tax",
                        icon = Icons.Default.TrendingUp,
                        containerColor = PosSuccessGreen.copy(alpha = 0.15f)
                    )
                }
                item {
                    KpiCard(
                        title = "Average Ticket",
                        value = "$${String.format(Locale.US, "%.2f", metrics.todayAverageTicket)}",
                        subtitle = "Per transaction",
                        icon = Icons.Default.Receipt,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                }
                item {
                    KpiCard(
                        title = "Orders Completed",
                        value = "${metrics.todayTransactions}",
                        subtitle = "100% fulfill rate",
                        icon = Icons.Default.ShoppingCartCheckout,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Payment Methods Breakdown
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    Text(
                        text = "Payment Method Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Progress bar distribution
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                    ) {
                        if (cashRatio > 0) {
                            Box(modifier = Modifier.weight(cashRatio).fillMaxHeight().background(PosSuccessGreen))
                        }
                        if (cardRatio > 0) {
                            Box(modifier = Modifier.weight(cardRatio).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                        }
                        if (mobileRatio > 0) {
                            Box(modifier = Modifier.weight(mobileRatio).fillMaxHeight().background(MaterialTheme.colorScheme.tertiary))
                        }
                        if (cashRatio == 0f && cardRatio == 0f && mobileRatio == 0f) {
                            Box(modifier = Modifier.fillMaxSize().background(Color.LightGray))
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        PaymentRow(label = "Cash", amount = metrics.cashSales, color = PosSuccessGreen)
                        PaymentRow(label = "Card", amount = metrics.cardSales, color = MaterialTheme.colorScheme.primary)
                        PaymentRow(label = "Mobile", amount = metrics.mobileSales, color = MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
    }
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    containerColor: Color
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            Column {
                Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun PaymentRow(label: String, amount: Double, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text("$label: $${String.format(Locale.US, "%.2f", amount)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

fun buildCsv(metrics: PosDashboardMetrics, sales: List<com.example.data.local.entity.SaleEntity>): String {
    val sb = StringBuilder()
    sb.appendLine("APEX POS SALES REPORT")
    sb.appendLine("Gross Revenue,$${String.format(Locale.US, "%.2f", metrics.todaySales)}")
    sb.appendLine("Gross Profit,$${String.format(Locale.US, "%.2f", metrics.todayGrossProfit)}")
    sb.appendLine("Transactions,${metrics.todayTransactions}")
    sb.appendLine("Cash Sales,$${String.format(Locale.US, "%.2f", metrics.cashSales)}")
    sb.appendLine("Card Sales,$${String.format(Locale.US, "%.2f", metrics.cardSales)}")
    sb.appendLine("Mobile Sales,$${String.format(Locale.US, "%.2f", metrics.mobileSales)}")
    sb.appendLine("")
    sb.appendLine("Receipt#,Date,Cashier,Total,PaymentMethod,Status")
    sales.forEach { s ->
        sb.appendLine("${s.receiptNumber},${s.timestamp},${s.cashierName},${s.totalAmount},${s.paymentMethod},${s.status}")
    }
    return sb.toString()
}
