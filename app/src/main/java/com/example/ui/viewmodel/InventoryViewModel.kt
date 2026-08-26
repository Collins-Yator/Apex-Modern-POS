package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ProductEntity
import com.example.data.local.entity.StockMovementEntity
import com.example.data.model.StockMovementReason
import com.example.data.repository.InventoryRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class InventoryViewModel(
    private val inventoryRepository: InventoryRepository
) : ViewModel() {

    val allCategories: Flow<List<CategoryEntity>> = inventoryRepository.allCategories
    val allProducts: Flow<List<ProductEntity>> = inventoryRepository.allProducts
    val lowStockProducts: Flow<List<ProductEntity>> = inventoryRepository.lowStockProducts
    val stockMovements: Flow<List<StockMovementEntity>> = inventoryRepository.stockMovements

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _filterCategory = MutableStateFlow<String?>(null)
    val filterCategory: StateFlow<String?> = _filterCategory.asStateFlow()

    private val _onlyLowStock = MutableStateFlow(false)
    val onlyLowStock: StateFlow<Boolean> = _onlyLowStock.asStateFlow()

    val filteredProducts: Flow<List<ProductEntity>> = combine(
        allProducts,
        _searchQuery,
        _filterCategory,
        _onlyLowStock
    ) { products, query, catId, lowOnly ->
        products.filter { p ->
            val matchesQuery = query.isBlank() ||
                    p.name.contains(query, ignoreCase = true) ||
                    p.sku.contains(query, ignoreCase = true) ||
                    p.barcode.contains(query, ignoreCase = true)

            val matchesCat = catId == null || p.categoryId == catId
            val matchesLow = !lowOnly || (p.stockQuantity <= p.minStockThreshold)

            matchesQuery && matchesCat && matchesLow
        }
    }

    // Modal states
    private val _showAddEditDialog = MutableStateFlow(false)
    val showAddEditDialog: StateFlow<Boolean> = _showAddEditDialog.asStateFlow()

    private val _editingProduct = MutableStateFlow<ProductEntity?>(null)
    val editingProduct: StateFlow<ProductEntity?> = _editingProduct.asStateFlow()

    private val _showStockAdjustDialog = MutableStateFlow(false)
    val showStockAdjustDialog: StateFlow<Boolean> = _showStockAdjustDialog.asStateFlow()

    private val _stockAdjustProduct = MutableStateFlow<ProductEntity?>(null)
    val stockAdjustProduct: StateFlow<ProductEntity?> = _stockAdjustProduct.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterCategory(catId: String?) {
        _filterCategory.value = catId
    }

    fun toggleLowStockFilter() {
        _onlyLowStock.value = !_onlyLowStock.value
    }

    fun openAddProduct() {
        _editingProduct.value = null
        _showAddEditDialog.value = true
    }

    fun openEditProduct(product: ProductEntity) {
        _editingProduct.value = product
        _showAddEditDialog.value = true
    }

    fun closeAddEditDialog() {
        _showAddEditDialog.value = false
        _editingProduct.value = null
    }

    fun openStockAdjustment(product: ProductEntity) {
        _stockAdjustProduct.value = product
        _showStockAdjustDialog.value = true
    }

    fun closeStockAdjustDialog() {
        _showStockAdjustDialog.value = false
        _stockAdjustProduct.value = null
    }

    fun clearMessage() {
        _message.value = null
    }

    fun saveProduct(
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
        minStockThreshold: Int
    ) {
        viewModelScope.launch {
            val result = inventoryRepository.saveProduct(
                id = id,
                name = name,
                sku = sku,
                barcode = barcode,
                price = price,
                costPrice = costPrice,
                categoryId = categoryId,
                categoryName = categoryName,
                taxRate = taxRate,
                stockQuantity = stockQuantity,
                minStockThreshold = minStockThreshold
            )
            if (result.isSuccess) {
                _message.value = "Product '${name}' saved successfully"
                _showAddEditDialog.value = false
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Failed to save product"
            }
        }
    }

    fun adjustStock(
        productId: String,
        quantityChange: Int,
        reason: StockMovementReason,
        note: String
    ) {
        viewModelScope.launch {
            val result = inventoryRepository.adjustStockWithReason(
                productId = productId,
                quantityChange = quantityChange,
                reason = reason,
                referenceNote = note,
                staffName = "Manager"
            )
            if (result.isSuccess) {
                _message.value = "Stock adjusted by ${if (quantityChange > 0) "+$quantityChange" else "$quantityChange"}"
                _showStockAdjustDialog.value = false
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Failed to adjust stock"
            }
        }
    }

    fun archiveProduct(productId: String) {
        viewModelScope.launch {
            val result = inventoryRepository.archiveProduct(productId)
            if (result.isSuccess) {
                _message.value = "Product removed from catalog"
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Failed to delete product"
            }
        }
    }

    class Factory(private val inventoryRepository: InventoryRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InventoryViewModel(inventoryRepository) as T
        }
    }
}
