package com.example.data.repository

import com.example.data.local.dao.ProductDao
import com.example.data.local.dao.SaleDao
import com.example.data.local.dao.StockMovementDao
import com.example.data.local.entity.SaleEntity
import com.example.data.model.DailySalesReport
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

data class PosDashboardMetrics(
    val todaySales: Double = 0.0,
    val todayTransactions: Int = 0,
    val todayAverageTicket: Double = 0.0,
    val todayGrossProfit: Double = 0.0,
    val cashSales: Double = 0.0,
    val cardSales: Double = 0.0,
    val mobileSales: Double = 0.0,
    val totalInventoryValue: Double = 0.0,
    val totalInventoryCost: Double = 0.0
)

data class TopProductReport(
    val productId: String,
    val productName: String,
    val unitsSold: Int,
    val totalRevenue: Double
)

class ReportsRepository(
    private val saleDao: SaleDao,
    private val productDao: ProductDao,
    private val stockMovementDao: StockMovementDao
) {
    val allSales: Flow<List<SaleEntity>> = saleDao.getAllSales()

    fun getDashboardMetrics(): Flow<PosDashboardMetrics> {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfToday = calendar.timeInMillis
        val endOfToday = System.currentTimeMillis() + 86400000L

        return saleDao.getSalesBetween(startOfToday, endOfToday).map { sales ->
            val completed = sales.filter { it.status == OrderStatus.COMPLETED }
            val todayTotal = completed.sumOf { it.totalAmount }
            val count = completed.size
            val avg = if (count > 0) todayTotal / count else 0.0
            val profit = completed.sumOf { (it.totalAmount - it.taxAmount - it.totalCost) }
            val cash = completed.filter { it.paymentMethod == PaymentMethod.CASH }.sumOf { it.totalAmount }
            val card = completed.filter { it.paymentMethod == PaymentMethod.CARD }.sumOf { it.totalAmount }
            val mobile = completed.filter { it.paymentMethod == PaymentMethod.MOBILE_MONEY }.sumOf { it.totalAmount }

            PosDashboardMetrics(
                todaySales = todayTotal,
                todayTransactions = count,
                todayAverageTicket = avg,
                todayGrossProfit = profit,
                cashSales = cash,
                cardSales = card,
                mobileSales = mobile,
                totalInventoryValue = 0.0,
                totalInventoryCost = 0.0
            )
        }
    }

    suspend fun generateSalesCsv(startDate: Long, endDate: Long): String = withContext(Dispatchers.IO) {
        val sb = StringBuilder()
        sb.appendLine("Receipt Number,Date,Cashier,Customer,Payment Method,Subtotal,Discount,Tax,Total,Status")
        sb.toString()
    }
}
