package com.example.data.remote.firebase

import android.util.Log
import com.example.data.local.entity.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class FirebasePosService {

    private val auth: FirebaseAuth? by lazy {
        try { FirebaseAuth.getInstance() } catch (e: Exception) {
            Log.w("FirebasePosService", "FirebaseAuth not available: ${e.message}")
            null
        }
    }

    private val firestore: FirebaseFirestore? by lazy {
        try {
            val db = FirebaseFirestore.getInstance()
            // Enable offline persistence in Firestore
            db
        } catch (e: Exception) {
            Log.w("FirebasePosService", "Firestore not available: ${e.message}")
            null
        }
    }

    val isOnlineAvailable: Boolean
        get() = firestore != null

    suspend fun syncSaleToCloud(sale: SaleEntity, items: List<SaleItemEntity>): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val db = firestore ?: return@withContext Result.failure(Exception("Firestore not initialized"))
                val saleData = hashMapOf(
                    "id" to sale.id,
                    "receiptNumber" to sale.receiptNumber,
                    "timestamp" to sale.timestamp,
                    "cashierId" to sale.cashierId,
                    "cashierName" to sale.cashierName,
                    "customerId" to (sale.customerId ?: ""),
                    "customerName" to (sale.customerName ?: ""),
                    "subtotal" to sale.subtotal,
                    "discountAmount" to sale.discountAmount,
                    "taxAmount" to sale.taxAmount,
                    "totalAmount" to sale.totalAmount,
                    "paymentMethod" to sale.paymentMethod.name,
                    "status" to sale.status.name,
                    "shiftId" to sale.shiftId,
                    "items" to items.map {
                        hashMapOf(
                            "productId" to it.productId,
                            "productName" to it.productName,
                            "sku" to it.sku,
                            "unitPrice" to it.unitPrice,
                            "quantity" to it.quantity,
                            "lineTotal" to it.lineTotal
                        )
                    }
                )

                db.collection("sales").document(sale.id).set(saleData, SetOptions.merge()).await()
                Result.success(Unit)
            } catch (e: Exception) {
                Log.e("FirebasePosService", "Error syncing sale: ${e.message}")
                Result.failure(e)
            }
        }
    }

    suspend fun syncProductToCloud(product: ProductEntity): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val db = firestore ?: return@withContext Result.failure(Exception("Firestore not initialized"))
                val data = hashMapOf(
                    "id" to product.id,
                    "name" to product.name,
                    "sku" to product.sku,
                    "barcode" to product.barcode,
                    "price" to product.price,
                    "costPrice" to product.costPrice,
                    "categoryId" to product.categoryId,
                    "categoryName" to product.categoryName,
                    "taxRate" to product.taxRate,
                    "stockQuantity" to product.stockQuantity,
                    "minStockThreshold" to product.minStockThreshold,
                    "imageUrl" to product.imageUrl,
                    "isArchived" to product.isArchived,
                    "updatedAt" to product.updatedAt
                )
                db.collection("products").document(product.id).set(data, SetOptions.merge()).await()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun syncCustomerToCloud(customer: CustomerEntity): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val db = firestore ?: return@withContext Result.failure(Exception("Firestore not initialized"))
                val data = hashMapOf(
                    "id" to customer.id,
                    "name" to customer.name,
                    "phone" to customer.phone,
                    "email" to customer.email,
                    "address" to customer.address,
                    "loyaltyPoints" to customer.loyaltyPoints,
                    "totalSpent" to customer.totalSpent,
                    "updatedAt" to customer.updatedAt
                )
                db.collection("customers").document(customer.id).set(data, SetOptions.merge()).await()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun syncShiftToCloud(shift: ShiftEntity): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val db = firestore ?: return@withContext Result.failure(Exception("Firestore not initialized"))
                val data = hashMapOf(
                    "id" to shift.id,
                    "cashierId" to shift.cashierId,
                    "cashierName" to shift.cashierName,
                    "startTime" to shift.startTime,
                    "endTime" to (shift.endTime ?: 0L),
                    "startingCash" to shift.startingCash,
                    "expectedCash" to shift.expectedCash,
                    "actualCash" to (shift.actualCash ?: 0.0),
                    "cashDifference" to (shift.cashDifference ?: 0.0),
                    "totalSalesAmount" to shift.totalSalesAmount,
                    "totalTransactions" to shift.totalTransactions,
                    "isOpen" to shift.isOpen
                )
                db.collection("shifts").document(shift.id).set(data, SetOptions.merge()).await()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun syncStockMovementToCloud(movement: StockMovementEntity): Result<Unit> {
        return withContext(Dispatchers.IO) {
            try {
                val db = firestore ?: return@withContext Result.failure(Exception("Firestore not initialized"))
                val data = hashMapOf(
                    "productId" to movement.productId,
                    "productName" to movement.productName,
                    "changeAmount" to movement.changeAmount,
                    "previousStock" to movement.previousStock,
                    "newStock" to movement.newStock,
                    "reason" to movement.reason.name,
                    "referenceId" to movement.referenceId,
                    "staffName" to movement.staffName,
                    "timestamp" to movement.timestamp
                )
                db.collection("inventory_movements").add(data).await()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun fetchRemoteProducts(): Result<List<ProductEntity>> {
        return withContext(Dispatchers.IO) {
            try {
                val db = firestore ?: return@withContext Result.failure(Exception("Firestore not initialized"))
                val snapshot = db.collection("products").whereEqualTo("isArchived", false).get().await()
                val list = snapshot.documents.mapNotNull { doc ->
                    try {
                        ProductEntity(
                            id = doc.getString("id") ?: doc.id,
                            name = doc.getString("name") ?: "",
                            sku = doc.getString("sku") ?: "",
                            barcode = doc.getString("barcode") ?: "",
                            price = doc.getDouble("price") ?: 0.0,
                            costPrice = doc.getDouble("costPrice") ?: 0.0,
                            categoryId = doc.getString("categoryId") ?: "",
                            categoryName = doc.getString("categoryName") ?: "",
                            taxRate = doc.getDouble("taxRate") ?: 0.0,
                            stockQuantity = (doc.getLong("stockQuantity") ?: 0L).toInt(),
                            minStockThreshold = (doc.getLong("minStockThreshold") ?: 5L).toInt(),
                            imageUrl = doc.getString("imageUrl") ?: "",
                            isArchived = doc.getBoolean("isArchived") ?: false,
                            updatedAt = doc.getLong("updatedAt") ?: System.currentTimeMillis()
                        )
                    } catch (e: Exception) {
                        null
                    }
                }
                Result.success(list)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
