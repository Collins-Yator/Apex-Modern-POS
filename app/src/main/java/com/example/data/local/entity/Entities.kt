package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.StockMovementReason
import com.example.data.model.SyncActionType
import com.example.data.model.SyncStatus
import com.example.data.model.UserRole

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val name: String,
    val sku: String,
    val barcode: String,
    val price: Double,
    val costPrice: Double,
    val categoryId: String,
    val categoryName: String,
    val taxRate: Double = 0.0, // e.g. 0.08
    val stockQuantity: Int = 0,
    val minStockThreshold: Int = 5,
    val imageUrl: String = "",
    val variantsJson: String = "[]",
    val isArchived: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: String = "#1E3A8A",
    val iconName: String = "category",
    val sortOrder: Int = 0
)

@Entity(tableName = "customers")
data class CustomerEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String = "",
    val email: String = "",
    val address: String = "",
    val notes: String = "",
    val loyaltyPoints: Int = 0,
    val totalSpent: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sales")
data class SaleEntity(
    @PrimaryKey val id: String,
    val receiptNumber: String,
    val timestamp: Long = System.currentTimeMillis(),
    val cashierId: String,
    val cashierName: String,
    val customerId: String? = null,
    val customerName: String? = null,
    val subtotal: Double,
    val discountPercent: Double = 0.0,
    val discountAmount: Double = 0.0,
    val discountNote: String = "",
    val taxAmount: Double = 0.0,
    val tipAmount: Double = 0.0,
    val totalAmount: Double,
    val totalCost: Double = 0.0,
    val paymentMethod: PaymentMethod,
    val paymentDetailsJson: String = "{}", // e.g. split breakdown or cash tendered
    val amountTendered: Double = 0.0,
    val changeDue: Double = 0.0,
    val status: OrderStatus = OrderStatus.COMPLETED,
    val refundReason: String = "",
    val shiftId: String = "",
    val isSynced: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "sale_items")
data class SaleItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val saleId: String,
    val productId: String,
    val productName: String,
    val sku: String,
    val barcode: String,
    val unitPrice: Double,
    val unitCost: Double,
    val quantity: Int,
    val discountPercent: Double = 0.0,
    val taxRate: Double = 0.0,
    val lineTotal: Double,
    val notes: String = "",
    val variantInfo: String = ""
)

@Entity(tableName = "shifts")
data class ShiftEntity(
    @PrimaryKey val id: String,
    val cashierId: String,
    val cashierName: String,
    val startTime: Long = System.currentTimeMillis(),
    val endTime: Long? = null,
    val startingCash: Double,
    val expectedCash: Double = startingCash,
    val actualCash: Double? = null,
    val cashDifference: Double? = null,
    val cashSalesTotal: Double = 0.0,
    val cardSalesTotal: Double = 0.0,
    val mobileSalesTotal: Double = 0.0,
    val totalSalesAmount: Double = 0.0,
    val totalTransactions: Int = 0,
    val notes: String = "",
    val isOpen: Boolean = true
)

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: String,
    val productName: String,
    val changeAmount: Int, // e.g. -2 for sale, +10 for restock
    val previousStock: Int,
    val newStock: Int,
    val reason: StockMovementReason,
    val referenceId: String = "", // saleId, restock po #, or adjustment note
    val staffName: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "sync_queue")
data class SyncQueueEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val actionType: SyncActionType,
    val entityId: String,
    val payloadJson: String,
    val status: SyncStatus = SyncStatus.PENDING,
    val retryCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val lastAttemptAt: Long? = null,
    val errorMessage: String? = null
)

@Entity(tableName = "tax_rates")
data class TaxRateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val percentage: Double, // e.g. 8.0 for 8%
    val isDefault: Boolean = false,
    val isEnabled: Boolean = true
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val name: String,
    val email: String,
    val role: UserRole,
    val pinCode: String = "1234",
    val activeShiftId: String? = null,
    val isActive: Boolean = true
)

@Entity(tableName = "business_profile")
data class BusinessProfileEntity(
    @PrimaryKey val id: String = "default_profile",
    val businessName: String = "Apex Retail POS",
    val logoUri: String = "",
    val address: String = "123 Commerce Way, Suite 100",
    val phone: String = "+1 (555) 019-2834",
    val email: String = "pos@apexstore.com",
    val taxId: String = "TAX-US-994821",
    val currencySymbol: String = "$",
    val receiptHeader: String = "Thank you for shopping with Apex!",
    val receiptFooter: String = "Goods once sold can be exchanged within 7 days with valid receipt.\nPowered by POS Terminal",
    val autoCutPaper: Boolean = true,
    val paperSizeMm: Int = 80, // 58 or 80
    val cashDrawerKick: Boolean = true,
    val loyaltyPointsPerDollar: Double = 1.0,
    val loyaltyPointRedemptionValue: Double = 0.05 // $0.05 per point
)

@Entity(tableName = "hold_carts")
data class HoldCartEntity(
    @PrimaryKey val id: String,
    val customerName: String = "Walk-in",
    val customerId: String? = null,
    val note: String = "",
    val itemsJson: String,
    val totalAmount: Double,
    val heldAt: Long = System.currentTimeMillis(),
    val staffName: String = ""
)
