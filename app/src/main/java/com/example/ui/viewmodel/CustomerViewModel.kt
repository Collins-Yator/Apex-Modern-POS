package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.SaleEntity
import com.example.data.repository.CustomerRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class CustomerViewModel(
    private val customerRepository: CustomerRepository
) : ViewModel() {

    val allCustomers: Flow<List<CustomerEntity>> = customerRepository.allCustomers

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredCustomers: Flow<List<CustomerEntity>> = combine(
        allCustomers,
        _searchQuery
    ) { customers, query ->
        if (query.isBlank()) {
            customers
        } else {
            customers.filter {
                it.name.contains(query, ignoreCase = true) ||
                        it.phone.contains(query, ignoreCase = true) ||
                        it.email.contains(query, ignoreCase = true)
            }
        }
    }

    private val _selectedCustomer = MutableStateFlow<CustomerEntity?>(null)
    val selectedCustomer: StateFlow<CustomerEntity?> = _selectedCustomer.asStateFlow()

    val customerSalesHistory: Flow<List<SaleEntity>> = _selectedCustomer.flatMapLatest { customer ->
        if (customer != null) {
            customerRepository.getCustomerPurchaseHistory(customer.id)
        } else {
            flowOf(emptyList())
        }
    }

    private val _showAddEditDialog = MutableStateFlow(false)
    val showAddEditDialog: StateFlow<Boolean> = _showAddEditDialog.asStateFlow()

    private val _editingCustomer = MutableStateFlow<CustomerEntity?>(null)
    val editingCustomer: StateFlow<CustomerEntity?> = _editingCustomer.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCustomer(customer: CustomerEntity?) {
        _selectedCustomer.value = customer
    }

    fun openAddCustomer() {
        _editingCustomer.value = null
        _showAddEditDialog.value = true
    }

    fun openEditCustomer(customer: CustomerEntity) {
        _editingCustomer.value = customer
        _showAddEditDialog.value = true
    }

    fun closeAddEditDialog() {
        _showAddEditDialog.value = false
        _editingCustomer.value = null
    }

    fun clearMessage() {
        _message.value = null
    }

    fun saveCustomer(
        id: String?,
        name: String,
        phone: String,
        email: String,
        address: String,
        notes: String
    ) {
        viewModelScope.launch {
            val result = customerRepository.saveCustomer(id, name, phone, email, address, notes)
            if (result.isSuccess) {
                _message.value = "Customer '$name' saved"
                _showAddEditDialog.value = false
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Failed to save customer"
            }
        }
    }

    class Factory(private val customerRepository: CustomerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CustomerViewModel(customerRepository) as T
        }
    }
}
