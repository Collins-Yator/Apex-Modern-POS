package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.hardware.ThermalPrinterManager
import com.example.data.local.entity.*
import com.example.data.model.*
import com.example.data.repository.AuthRepository
import com.example.data.repository.InventoryRepository
import com.example.data.repository.PosRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class PosViewModel(
    private val posRepository: PosRepository,
    private val inventoryRepository: InventoryRepository,
    private val authRepository: AuthRepository,
    val printerManager: ThermalPrinterManager
) : ViewModel() {

    val cartItems: StateFlow<List<CartItem>> = posRepository.cartItems
    val selectedCustomer: StateFlow<CustomerEntity?> = posRepository.selectedCustomer
    val cartSummary: StateFlow<CartSummary> = posRepository.cartSummary
    val orderDiscountPercent: StateFlow<Double> = posRepository.orderDiscountPercent
    val orderNotes: StateFlow<String> = posRepository.orderNotes
    val businessProfile: Flow<BusinessProfileEntity?> = posRepository.businessProfile
    val holdCarts: Flow<List<HoldCartEntity>> = posRepository.holdCarts

    val allCategories: Flow<List<CategoryEntity>> = inventoryRepository.allCategories

    private val _selectedCategoryId = MutableStateFlow<String?>(null)
    val selectedCategoryId: StateFlow<String?> = _selectedCategoryId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredProducts: Flow<List<ProductEntity>> = combine(
        _searchQuery,
        _selectedCategoryId,
        inventoryRepository.allProducts
    ) { query, catId, products ->
        products.filter { p ->
            val matchesQuery = query.isBlank() ||
                    p.name.contains(query, ignoreCase = true) ||
                    p.sku.contains(query, ignoreCase = true) ||
                    p.barcode.contains(query, ignoreCase = true)

            val matchesCategory = catId == null || p.categoryId == catId
            matchesQuery && matchesCategory
        }
    }

    // Dialog & Flow States
    private val _showCheckoutDialog = MutableStateFlow(false)
    val showCheckoutDialog: StateFlow<Boolean> = _showCheckoutDialog.asStateFlow()

    private val _showReceiptDialog = MutableStateFlow(false)
    val showReceiptDialog: StateFlow<Boolean> = _showReceiptDialog.asStateFlow()

    private val _lastCompletedSale = MutableStateFlow<SaleEntity?>(null)
    val lastCompletedSale: StateFlow<SaleEntity?> = _lastCompletedSale.asStateFlow()

    private val _lastSaleItems = MutableStateFlow<List<SaleItemEntity>>(emptyList())
    val lastSaleItems: StateFlow<List<SaleItemEntity>> = _lastSaleItems.asStateFlow()

    private val _showBarcodeScanner = MutableStateFlow(false)
    val showBarcodeScanner: StateFlow<Boolean> = _showBarcodeScanner.asStateFlow()

    private val _showHoldDialog = MutableStateFlow(false)
    val showHoldDialog: StateFlow<Boolean> = _showHoldDialog.asStateFlow()

    private val _showCustomerDialog = MutableStateFlow(false)
    val showCustomerDialog: StateFlow<Boolean> = _showCustomerDialog.asStateFlow()

    private val _messageSnackbar = MutableStateFlow<String?>(null)
    val messageSnackbar: StateFlow<String?> = _messageSnackbar.asStateFlow()

    fun selectCategory(categoryId: String?) {
        _selectedCategoryId.value = categoryId
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun addToCart(product: ProductEntity, variant: String? = null) {
        posRepository.addToCart(product, 1, variant)
    }

    fun updateQuantity(productId: String, variant: String?, qty: Int) {
        posRepository.updateCartItemQuantity(productId, variant, qty)
    }

    fun updateItemDiscount(productId: String, variant: String?, discount: Double) {
        posRepository.updateCartItemDiscount(productId, variant, discount)
    }

    fun removeItem(productId: String, variant: String?) {
        posRepository.removeFromCart(productId, variant)
    }

    fun clearCart() {
        posRepository.clearCart()
    }

    fun setCustomer(customer: CustomerEntity?) {
        posRepository.setCustomer(customer)
        _showCustomerDialog.value = false
    }

    fun setOrderDiscount(percent: Double) {
        posRepository.setOrderDiscount(percent)
    }

    fun setOrderNotes(notes: String) {
        posRepository.setOrderNotes(notes)
    }

    fun openCheckout() {
        if (cartItems.value.isEmpty()) {
            _messageSnackbar.value = "Cart is empty"
            return
        }
        _showCheckoutDialog.value = true
    }

    fun closeCheckout() {
        _showCheckoutDialog.value = false
    }

    fun openBarcodeScanner() {
        _showBarcodeScanner.value = true
    }

    fun closeBarcodeScanner() {
        _showBarcodeScanner.value = false
    }

    fun openHoldDialog() {
        if (cartItems.value.isEmpty()) {
            _messageSnackbar.value = "Cart is empty"
            return
        }
        _showHoldDialog.value = true
    }

    fun closeHoldDialog() {
        _showHoldDialog.value = false
    }

    fun openCustomerDialog() {
        _showCustomerDialog.value = true
    }

    fun closeCustomerDialog() {
        _showCustomerDialog.value = false
    }

    fun closeReceiptDialog() {
        _showReceiptDialog.value = false
    }

    fun clearSnackbar() {
        _messageSnackbar.value = null
    }

    fun onBarcodeScanned(barcode: String) {
        viewModelScope.launch {
            val product = inventoryRepository.findProductByBarcodeOrSku(barcode)
            if (product != null) {
                addToCart(product)
                _messageSnackbar.value = "Added ${product.name} to cart"
                _showBarcodeScanner.value = false
            } else {
                _messageSnackbar.value = "No product found with barcode: $barcode"
            }
        }
    }

    fun holdCart(note: String) {
        viewModelScope.launch {
            val user = authRepository.currentUser.value ?: UserEntity("default", "Staff", "staff@store.com", UserRole.CASHIER)
            val result = posRepository.holdCurrentCart(note, user.name)
            if (result.isSuccess) {
                _messageSnackbar.value = "Order placed on hold"
                _showHoldDialog.value = false
            } else {
                _messageSnackbar.value = result.exceptionOrNull()?.message ?: "Failed to hold order"
            }
        }
    }

    fun retrieveCart(holdCart: HoldCartEntity) {
        viewModelScope.launch {
            posRepository.retrieveHoldCart(holdCart)
            _messageSnackbar.value = "Order retrieved for ${holdCart.customerName}"
        }
    }

    fun processPayment(
        paymentMethod: PaymentMethod,
        amountTendered: Double,
        pointsRedeemed: Int = 0,
        tipAmount: Double = 0.0
    ) {
        viewModelScope.launch {
            val user = authRepository.currentUser.value ?: UserEntity("default", "Cashier", "cashier@store.com", UserRole.CASHIER)
            val currentItems = cartItems.value
            val result = posRepository.completeCheckout(
                paymentMethod = paymentMethod,
                amountTendered = amountTendered,
                activeCashier = user,
                pointsRedeemed = pointsRedeemed,
                tipAmount = tipAmount
            )

            if (result.isSuccess) {
                val sale = result.getOrNull()
                _lastCompletedSale.value = sale
                if (sale != null) {
                    val (_, items) = posRepository.getSaleDetails(sale.id)
                    _lastSaleItems.value = items
                }
                _showCheckoutDialog.value = false
                _showReceiptDialog.value = true
                _messageSnackbar.value = "Payment successful! Receipt #${sale?.receiptNumber}"
            } else {
                _messageSnackbar.value = result.exceptionOrNull()?.message ?: "Checkout failed"
            }
        }
    }

    class Factory(
        private val posRepository: PosRepository,
        private val inventoryRepository: InventoryRepository,
        private val authRepository: AuthRepository,
        private val printerManager: ThermalPrinterManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PosViewModel(posRepository, inventoryRepository, authRepository, printerManager) as T
        }
    }
}
