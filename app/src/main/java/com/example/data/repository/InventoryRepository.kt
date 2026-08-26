package com.example.data.repository

import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.ProductDao
import com.example.data.local.dao.StockMovementDao
import com.example.data.local.dao.SyncQueueDao
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.model.StockMovementReason
import com.example.data.model.SyncActionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class InventoryRepository(
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val stockMovementDao: StockMovementDao,
    private val syncQueueDao: SyncQueueDao
) {
    val allProducts: Flow<List<ProductEntity>> = productDao.getAllProducts()
    val allCategories: Flow<List<CategoryEntity>> = categoryDao.getAllCategories()
    val lowStockProducts: Flow<List<ProductEntity>> = productDao.getLowStockProducts()
    val stockMovements: Flow<List<StockMovementEntity>> = stockMovementDao.getAllMovements()

    fun searchProducts(query: String): Flow<List<ProductEntity>> = productDao.searchProducts(query)

    fun getProductsByCategory(categoryId: String): Flow<List<ProductEntity>> =
        productDao.getProductsByCategory(categoryId)

    suspend fun findProductByBarcodeOrSku(code: String): ProductEntity? = withContext(Dispatchers.IO) {
        productDao.getProductByBarcode(code) ?: productDao.getProductBySku(code)
    }

    suspend fun saveProduct(
        id: String?,
        name: String,
        sku: String,
        barcode: String,
        price: Double,
        costPrice: Double,
        categoryId: String,
        categoryName: String,
        taxRate: Double,
        stockQuantity: Int,
        minStockThreshold: Int,
        imageUrl: String = "",
        staffName: String = "Staff"
    ): Result<ProductEntity> = withContext(Dispatchers.IO) {
        try {
            val isNew = id.isNullOrBlank()
            val productId = id ?: UUID.randomUUID().toString()
            val existing = if (!isNew) productDao.getProductById(productId) else null

            val product = ProductEntity(
                id = productId,
                name = name,
                sku = sku,
                barcode = barcode,
                price = price,
                costPrice = costPrice,
                categoryId = categoryId,
                categoryName = categoryName,
                taxRate = taxRate,
                stockQuantity = stockQuantity,
                minStockThreshold = minStockThreshold,
                imageUrl = imageUrl,
                updatedAt = System.currentTimeMillis()
            )

            productDao.insertProduct(product)

            // If new product or stock count changed manually, log audit movement
            val prevStock = existing?.stockQuantity ?: 0
            if (isNew || prevStock != stockQuantity) {
                val diff = stockQuantity - prevStock
                stockMovementDao.insertMovement(
                    StockMovementEntity(
                        productId = productId,
                        productName = name,
                        changeAmount = diff,
                        previousStock = prevStock,
                        newStock = stockQuantity,
                        reason = if (isNew) StockMovementReason.AUDIT else StockMovementReason.ADJUSTMENT,
                        referenceId = if (isNew) "INITIAL_STOCK" else "MANUAL_EDIT",
                        staffName = staffName,
                        timestamp = System.currentTimeMillis()
                    )
                )
            }

            syncQueueDao.enqueue(
                SyncQueueEntity(
                    actionType = if (isNew) SyncActionType.CREATE_PRODUCT else SyncActionType.UPDATE_PRODUCT,
                    entityId = productId,
                    payloadJson = "{\"name\":\"$name\",\"sku\":\"$sku\",\"price\":$price}"
                )
            )

            Result.success(product)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun adjustStockWithReason(
        productId: String,
        quantityChange: Int,
        reason: StockMovementReason,
        referenceNote: String,
        staffName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val product = productDao.getProductById(productId) ?: return@withContext Result.failure(Exception("Product not found"))
            val prevStock = product.stockQuantity
            val newStock = prevStock + quantityChange
            productDao.adjustStock(productId, quantityChange)

            stockMovementDao.insertMovement(
                StockMovementEntity(
                    productId = productId,
                    productName = product.name,
                    changeAmount = quantityChange,
                    previousStock = prevStock,
                    newStock = newStock,
                    reason = reason,
                    referenceId = referenceNote,
                    staffName = staffName,
                    timestamp = System.currentTimeMillis()
                )
            )

            syncQueueDao.enqueue(
                SyncQueueEntity(
                    actionType = SyncActionType.UPDATE_STOCK,
                    entityId = productId,
                    payloadJson = "{\"change\":$quantityChange,\"reason\":\"${reason.name}\"}"
                )
            )

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun archiveProduct(productId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            productDao.archiveProduct(productId)
            syncQueueDao.enqueue(
                SyncQueueEntity(
                    actionType = SyncActionType.DELETE_PRODUCT,
                    entityId = productId,
                    payloadJson = "{}"
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveCategory(name: String, colorHex: String, iconName: String): Result<CategoryEntity> = withContext(Dispatchers.IO) {
        try {
            val cat = CategoryEntity(
                id = UUID.randomUUID().toString(),
                name = name,
                colorHex = colorHex,
                iconName = iconName
            )
            categoryDao.insertCategory(cat)
            Result.success(cat)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
