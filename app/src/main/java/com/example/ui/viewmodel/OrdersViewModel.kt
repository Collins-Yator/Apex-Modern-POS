package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.SaleItemEntity
import com.example.data.local.entity.UserEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.PosRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class OrdersViewModel(
    private val posRepository: PosRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    // Orders list
    val allSales: Flow<List<SaleEntity>> = posRepository.allSales

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedSale = MutableStateFlow<SaleEntity?>(null)
    val selectedSale: StateFlow<SaleEntity?> = _selectedSale.asStateFlow()

    private val _selectedSaleItems = MutableStateFlow<List<SaleItemEntity>>(emptyList())
    val selectedSaleItems: StateFlow<List<SaleItemEntity>> = _selectedSaleItems.asStateFlow()

    private val _showRefundDialog = MutableStateFlow(false)
    val showRefundDialog: StateFlow<Boolean> = _showRefundDialog.asStateFlow()

    private val _showReceiptModal = MutableStateFlow(false)
    val showReceiptModal: StateFlow<Boolean> = _showReceiptModal.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectSale(sale: SaleEntity) {
        _selectedSale.value = sale
        viewModelScope.launch {
            val (_, items) = posRepository.getSaleDetails(sale.id)
            _selectedSaleItems.value = items
        }
    }

    fun clearSelectedSale() {
        _selectedSale.value = null
        _selectedSaleItems.value = emptyList()
    }

    fun openRefundDialog() {
        _showRefundDialog.value = true
    }

    fun closeRefundDialog() {
        _showRefundDialog.value = false
    }

    fun openReceiptModal() {
        _showReceiptModal.value = true
    }

    fun closeReceiptModal() {
        _showReceiptModal.value = false
    }

    fun clearMessage() {
        _message.value = null
    }

    fun processRefund(
        saleId: String,
        reason: String,
        restock: Boolean,
        managerPin: String
    ) {
        viewModelScope.launch {
            val manager = authRepository.verifyManagerPin(managerPin)
            if (manager == null) {
                _message.value = "Invalid Manager PIN. Refund authorization failed."
                return@launch
            }

            val result = posRepository.processRefund(saleId, reason, restock, manager)
            if (result.isSuccess) {
                _message.value = "Refund processed successfully. Inventory restocked."
                _showRefundDialog.value = false
                _selectedSale.value = null
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Failed to process refund"
            }
        }
    }

    class Factory(
        private val posRepository: PosRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return OrdersViewModel(posRepository, authRepository) as T
        }
    }
}
