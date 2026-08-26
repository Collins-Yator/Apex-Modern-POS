package com.example.data.model

enum class UserRole {
    ADMIN,
    MANAGER,
    CASHIER
}

enum class PaymentMethod {
    CASH,
    CARD,
    MOBILE_MONEY,
    SPLIT
}

enum class OrderStatus {
    COMPLETED,
    REFUNDED,
    VOIDED
}

enum class StockMovementReason {
    SALE,
    RESTOCK,
    RETURN,
    DAMAGE,
    AUDIT,
    ADJUSTMENT
}

enum class SyncActionType {
    CREATE_SALE,
    REFUND_SALE,
    UPDATE_STOCK,
    CREATE_PRODUCT,
    UPDATE_PRODUCT,
    DELETE_PRODUCT,
    CREATE_CUSTOMER,
    UPDATE_CUSTOMER,
    START_SHIFT,
    CLOSE_SHIFT
}

enum class SyncStatus {
    PENDING,
    IN_PROGRESS,
    SYNCED,
    FAILED
}

data class CartItem(
    val productId: String,
    val productName: String,
    val sku: String,
    val barcode: String,
    val unitPrice: Double,
    val unitCost: Double,
    var quantity: Int = 1,
    var discountPercent: Double = 0.0, // 0 to 100
    var taxRate: Double = 0.0, // e.g. 0.08 for 8%
    var notes: String = "",
    var selectedVariant: String? = null
) {
    val effectiveUnitPrice: Double
        get() = unitPrice * (1.0 - (discountPercent / 100.0))

    val lineTotal: Double
        get() = effectiveUnitPrice * quantity

    val lineTax: Double
        get() = lineTotal * taxRate

    val lineCost: Double
        get() = unitCost * quantity

    val lineProfit: Double
        get() = lineTotal - lineCost
}

data class SplitPaymentBreakdown(
    val method: PaymentMethod,
    val amount: Double,
    val reference: String = ""
)

data class CartSummary(
    val subtotal: Double = 0.0,
    val orderDiscountPercent: Double = 0.0,
    val orderDiscountAmount: Double = 0.0,
    val discountedSubtotal: Double = 0.0,
    val totalTax: Double = 0.0,
    val totalAmount: Double = 0.0,
    val totalItemsCount: Int = 0,
    val totalEstimatedCost: Double = 0.0,
    val totalEstimatedProfit: Double = 0.0
)

data class ProductVariant(
    val name: String, // e.g., "Size: Large", "Color: Blue"
    val priceModifier: Double = 0.0,
    val stockModifier: Int = 0
)

data class DailySalesReport(
    val dateString: String,
    val totalRevenue: Double,
    val totalOrders: Int,
    val totalItemsSold: Int,
    val totalTaxCollected: Double,
    val totalCost: Double,
    val grossProfit: Double,
    val averageTicket: Double
)
