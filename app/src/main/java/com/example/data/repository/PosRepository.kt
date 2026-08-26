package com.example.data.repository

import com.example.data.local.dao.*
import com.example.data.local.entity.*
import com.example.data.model.*
import com.example.data.remote.firebase.FirebasePosService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

class PosRepository(
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val customerDao: CustomerDao,
    private val saleDao: SaleDao,
    private val shiftDao: ShiftDao,
    private val stockMovementDao: StockMovementDao,
    private val syncQueueDao: SyncQueueDao,
    private val taxRateDao: TaxRateDao,
    private val businessProfileDao: BusinessProfileDao,
    private val holdCartDao: HoldCartDao,
    private val firebaseService: FirebasePosService
) {
    // Current In-Memory Cart State
    private val _cartItems = MutableStateFlow<List<CartItem>>(emptyList())
    val cartItems: StateFlow<List<CartItem>> = _cartItems.asStateFlow()

    private val _selectedCustomer = MutableStateFlow<CustomerEntity?>(null)
    val selectedCustomer: StateFlow<CustomerEntity?> = _selectedCustomer.asStateFlow()

    private val _orderDiscountPercent = MutableStateFlow(0.0)
    val orderDiscountPercent: StateFlow<Double> = _orderDiscountPercent.asStateFlow()

    private val _orderNotes = MutableStateFlow("")
    val orderNotes: StateFlow<String> = _orderNotes.asStateFlow()

    val businessProfile: Flow<BusinessProfileEntity?> = businessProfileDao.getProfileFlow()
    val activeTaxRates: Flow<List<TaxRateEntity>> = taxRateDao.getActiveTaxRates()
    val holdCarts: Flow<List<HoldCartEntity>> = holdCartDao.getAllHoldCarts()
    val allSales: Flow<List<SaleEntity>> = saleDao.getAllSales()

    val cartSummary: StateFlow<CartSummary> = combine(
        _cartItems,
        _orderDiscountPercent
    ) { items, discountPercent ->
        val rawSubtotal = items.sumOf { it.lineTotal }
        val discountAmount = rawSubtotal * (discountPercent / 100.0)
        val discountedSubtotal = (rawSubtotal - discountAmount).coerceAtLeast(0.0)
        val totalTax = items.sumOf { it.lineTax }
        val totalAmount = discountedSubtotal + totalTax
        val totalItemsCount = items.sumOf { it.quantity }
        val totalCost = items.sumOf { it.lineCost }
        val totalProfit = totalAmount - totalTax - totalCost

        CartSummary(
            subtotal = rawSubtotal,
            orderDiscountPercent = discountPercent,
            orderDiscountAmount = discountAmount,
            discountedSubtotal = discountedSubtotal,
            totalTax = totalTax,
            totalAmount = totalAmount,
            totalItemsCount = totalItemsCount,
            totalEstimatedCost = totalCost,
            totalEstimatedProfit = totalProfit
        )
    }.stateIn(
        scope = kotlinx.coroutines.CoroutineScope(Dispatchers.Default),
        started = SharingStarted.Eagerly,
        initialValue = CartSummary()
    )

    fun addToCart(product: ProductEntity, quantity: Int = 1, variant: String? = null) {
        val current = _cartItems.value.toMutableList()
        val existingIndex = current.indexOfFirst {
            it.productId == product.id && it.selectedVariant == variant
        }

        if (existingIndex >= 0) {
            val existing = current[existingIndex]
            current[existingIndex] = existing.copy(quantity = existing.quantity + quantity)
        } else {
            current.add(
                CartItem(
                    productId = product.id,
                    productName = product.name,
                    sku = product.sku,
                    barcode = product.barcode,
                    unitPrice = product.price,
                    unitCost = product.costPrice,
                    quantity = quantity,
                    taxRate = product.taxRate,
                    selectedVariant = variant
                )
            )
        }
        _cartItems.value = current
    }

    fun updateCartItemQuantity(productId: String, variant: String?, newQuantity: Int) {
        if (newQuantity <= 0) {
            removeFromCart(productId, variant)
            return
        }
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.productId == productId && it.selectedVariant == variant }
        if (index >= 0) {
            current[index] = current[index].copy(quantity = newQuantity)
            _cartItems.value = current
        }
    }

    fun updateCartItemDiscount(productId: String, variant: String?, discountPercent: Double) {
        val current = _cartItems.value.toMutableList()
        val index = current.indexOfFirst { it.productId == productId && it.selectedVariant == variant }
        if (index >= 0) {
            current[index] = current[index].copy(discountPercent = discountPercent.coerceIn(0.0, 100.0))
            _cartItems.value = current
        }
    }

    fun removeFromCart(productId: String, variant: String?) {
        val current = _cartItems.value.toMutableList()
        current.removeAll { it.productId == productId && it.selectedVariant == variant }
        _cartItems.value = current
    }

    fun clearCart() {
        _cartItems.value = emptyList()
        _selectedCustomer.value = null
        _orderDiscountPercent.value = 0.0
        _orderNotes.value = ""
    }

    fun setCustomer(customer: CustomerEntity?) {
        _selectedCustomer.value = customer
    }

    fun setOrderDiscount(percent: Double) {
        _orderDiscountPercent.value = percent.coerceIn(0.0, 100.0)
    }

    fun setOrderNotes(notes: String) {
        _orderNotes.value = notes
    }

    /**
     * Executes the sale checkout transaction atomically:
     * 1. Generates unique sequential receipt #
     * 2. Persists SaleEntity and SaleItemEntities into Room
     * 3. Decrements inventory for each product & creates audit log
     * 4. Updates Customer loyalty points & spend total
     * 5. Updates Active Shift stats
     * 6. Queues for background sync to Firebase
     */
    suspend fun completeCheckout(
        paymentMethod: PaymentMethod,
        amountTendered: Double,
        activeCashier: UserEntity,
        pointsRedeemed: Int = 0,
        tipAmount: Double = 0.0
    ): Result<SaleEntity> {
        return withContext(Dispatchers.IO) {
            try {
                val items = _cartItems.value
                if (items.isEmpty()) {
                    return@withContext Result.failure(Exception("Cart is empty"))
                }

                val summary = cartSummary.value
                val profile = businessProfileDao.getProfile() ?: BusinessProfileEntity()
                val activeShift = shiftDao.getActiveShift()
                val shiftId = activeShift?.id ?: "unassigned_shift"

                val totalCount = saleDao.getTotalSalesCount()
                val timestamp = System.currentTimeMillis()
                val datePrefix = SimpleDateFormat("yyMMdd", Locale.US).format(Date(timestamp))
                val receiptNumber = "REC-$datePrefix-${String.format(Locale.US, "%04d", (totalCount + 1) % 10000)}"
                val saleId = UUID.randomUUID().toString()

                val customer = _selectedCustomer.value
                val changeDue = if (paymentMethod == PaymentMethod.CASH && amountTendered > summary.totalAmount + tipAmount) {
                    amountTendered - (summary.totalAmount + tipAmount)
                } else {
                    0.0
                }

                val saleEntity = SaleEntity(
                    id = saleId,
                    receiptNumber = receiptNumber,
                    timestamp = timestamp,
                    cashierId = activeCashier.id,
                    cashierName = activeCashier.name,
                    customerId = customer?.id,
                    customerName = customer?.name,
                    subtotal = summary.subtotal,
                    discountPercent = summary.orderDiscountPercent,
                    discountAmount = summary.orderDiscountAmount,
                    discountNote = if (pointsRedeemed > 0) "Redeemed $pointsRedeemed pts" else "",
                    taxAmount = summary.totalTax,
                    tipAmount = tipAmount,
                    totalAmount = summary.totalAmount + tipAmount,
                    totalCost = summary.totalEstimatedCost,
                    paymentMethod = paymentMethod,
                    paymentDetailsJson = "{}",
                    amountTendered = amountTendered,
                    changeDue = changeDue,
                    status = OrderStatus.COMPLETED,
                    shiftId = shiftId,
                    isSynced = false,
                    notes = _orderNotes.value
                )

                val saleItemEntities = items.map { item ->
                    SaleItemEntity(
                        saleId = saleId,
                        productId = item.productId,
                        productName = item.productName,
                        sku = item.sku,
                        barcode = item.barcode,
                        unitPrice = item.unitPrice,
                        unitCost = item.unitCost,
                        quantity = item.quantity,
                        discountPercent = item.discountPercent,
                        taxRate = item.taxRate,
                        lineTotal = item.lineTotal,
                        notes = item.notes,
                        variantInfo = item.selectedVariant ?: ""
                    )
                }

                // 1. Insert sale & items
                saleDao.insertSale(saleEntity)
                saleDao.insertSaleItems(saleItemEntities)

                // 2. Adjust inventory and record stock movements
                for (item in items) {
                    val product = productDao.getProductById(item.productId)
                    val prevStock = product?.stockQuantity ?: 0
                    val newStock = prevStock - item.quantity
                    productDao.adjustStock(item.productId, -item.quantity)

                    stockMovementDao.insertMovement(
                        StockMovementEntity(
                            productId = item.productId,
                            productName = item.productName,
                            changeAmount = -item.quantity,
                            previousStock = prevStock,
                            newStock = newStock,
                            reason = StockMovementReason.SALE,
                            referenceId = receiptNumber,
                            staffName = activeCashier.name,
                            timestamp = timestamp
                        )
                    )
                }

                // 3. Update customer loyalty & spend
                if (customer != null) {
                    val pointsEarned = (summary.totalAmount * profile.loyaltyPointsPerDollar).toInt()
                    val netPointsDelta = pointsEarned - pointsRedeemed
                    customerDao.updateLoyaltyAndSpend(customer.id, netPointsDelta, summary.totalAmount)
                }

                // 4. Update Shift stats if active
                if (activeShift != null) {
                    val isCash = paymentMethod == PaymentMethod.CASH
                    val isCard = paymentMethod == PaymentMethod.CARD
                    val isMobile = paymentMethod == PaymentMethod.MOBILE_MONEY

                    val updatedShift = activeShift.copy(
                        cashSalesTotal = activeShift.cashSalesTotal + (if (isCash) saleEntity.totalAmount else 0.0),
                        cardSalesTotal = activeShift.cardSalesTotal + (if (isCard) saleEntity.totalAmount else 0.0),
                        mobileSalesTotal = activeShift.mobileSalesTotal + (if (isMobile) saleEntity.totalAmount else 0.0),
                        totalSalesAmount = activeShift.totalSalesAmount + saleEntity.totalAmount,
                        expectedCash = activeShift.expectedCash + (if (isCash) (saleEntity.totalAmount - changeDue) else 0.0),
                        totalTransactions = activeShift.totalTransactions + 1
                    )
                    shiftDao.updateShift(updatedShift)
                }

                // 5. Enqueue for Cloud Sync
                syncQueueDao.enqueue(
                    SyncQueueEntity(
                        actionType = SyncActionType.CREATE_SALE,
                        entityId = saleId,
                        payloadJson = "{\"receipt\":\"$receiptNumber\",\"total\":${saleEntity.totalAmount}}"
                    )
                )

                // Clear cart state
                clearCart()

                Result.success(saleEntity)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun holdCurrentCart(note: String, staffName: String): Result<Unit> {
        return withContext(Dispatchers.IO) {
            val items = _cartItems.value
            if (items.isEmpty()) return@withContext Result.failure(Exception("Cart is empty"))

            val summary = cartSummary.value
            val holdId = UUID.randomUUID().toString()
            val customer = _selectedCustomer.value

            // Simple serialization of items
            val jsonBuilder = StringBuilder("[")
            items.forEachIndexed { idx, it ->
                if (idx > 0) jsonBuilder.append(",")
                jsonBuilder.append("{\"id\":\"${it.productId}\",\"name\":\"${it.productName}\",\"sku\":\"${it.sku}\",\"barcode\":\"${it.barcode}\",\"price\":${it.unitPrice},\"cost\":${it.unitCost},\"qty\":${it.quantity},\"variant\":\"${it.selectedVariant ?: ""}\"}")
            }
            jsonBuilder.append("]")

            holdCartDao.insertHoldCart(
                HoldCartEntity(
                    id = holdId,
                    customerName = customer?.name ?: "Walk-in",
                    customerId = customer?.id,
                    note = note,
                    itemsJson = jsonBuilder.toString(),
                    totalAmount = summary.totalAmount,
                    staffName = staffName
                )
            )

            clearCart()
            Result.success(Unit)
        }
    }

    suspend fun retrieveHoldCart(holdCart: HoldCartEntity) {
        withContext(Dispatchers.IO) {
            // Restore customer if any
            if (!holdCart.customerId.isNullOrBlank()) {
                val cust = customerDao.getCustomerById(holdCart.customerId)
                _selectedCustomer.value = cust
            }

            // Restore items by looking up products
            // Or parse basic json
            val items = mutableListOf<CartItem>()
            // Query products
            val all = productDao.getProductCount()
            if (all > 0) {
                // Parse simple regex or pull product
                val pattern = Regex("\\{\"id\":\"(.*?)\",\"name\":\"(.*?)\",\"sku\":\"(.*?)\",\"barcode\":\"(.*?)\",\"price\":([0-9.]+),\"cost\":([0-9.]+),\"qty\":([0-9]+),\"variant\":\"(.*?)\"\\}")
                val matches = pattern.findAll(holdCart.itemsJson)
                for (m in matches) {
                    val pId = m.groupValues[1]
                    val name = m.groupValues[2]
                    val sku = m.groupValues[3]
                    val barcode = m.groupValues[4]
                    val price = m.groupValues[5].toDoubleOrNull() ?: 0.0
                    val cost = m.groupValues[6].toDoubleOrNull() ?: 0.0
                    val qty = m.groupValues[7].toIntOrNull() ?: 1
                    val variant = m.groupValues[8].ifBlank { null }
                    items.add(
                        CartItem(
                            productId = pId,
                            productName = name,
                            sku = sku,
                            barcode = barcode,
                            unitPrice = price,
                            unitCost = cost,
                            quantity = qty,
                            selectedVariant = variant
                        )
                    )
                }
            }
            _cartItems.value = items
            _orderNotes.value = holdCart.note

            holdCartDao.deleteHoldCart(holdCart.id)
        }
    }

    suspend fun getSaleDetails(saleId: String): Pair<SaleEntity?, List<SaleItemEntity>> {
        return withContext(Dispatchers.IO) {
            val sale = saleDao.getSaleById(saleId)
            val items = saleDao.getItemsForSale(saleId)
            Pair(sale, items)
        }
    }

    suspend fun processRefund(
        saleId: String,
        reason: String,
        restockInventory: Boolean,
        managerStaff: UserEntity
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val sale = saleDao.getSaleById(saleId) ?: return@withContext Result.failure(Exception("Sale not found"))
                if (sale.status == OrderStatus.REFUNDED) {
                    return@withContext Result.failure(Exception("Sale already refunded"))
                }

                saleDao.updateSaleStatus(saleId, OrderStatus.REFUNDED, reason)

                if (restockInventory) {
                    val items = saleDao.getItemsForSale(saleId)
                    for (item in items) {
                        val product = productDao.getProductById(item.productId)
                        val prevStock = product?.stockQuantity ?: 0
                        val newStock = prevStock + item.quantity
                        productDao.adjustStock(item.productId, item.quantity)

                        stockMovementDao.insertMovement(
                            StockMovementEntity(
                                productId = item.productId,
                                productName = item.productName,
                                changeAmount = item.quantity,
                                previousStock = prevStock,
                                newStock = newStock,
                                reason = StockMovementReason.RETURN,
                                referenceId = "REFUND-${sale.receiptNumber}",
                                staffName = managerStaff.name,
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                }

                syncQueueDao.enqueue(
                    SyncQueueEntity(
                        actionType = SyncActionType.REFUND_SALE,
                        entityId = saleId,
                        payloadJson = "{\"reason\":\"$reason\",\"manager\":\"${managerStaff.name}\"}"
                    )
                )

                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
