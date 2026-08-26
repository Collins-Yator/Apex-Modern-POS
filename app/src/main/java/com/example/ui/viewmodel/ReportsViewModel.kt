package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.data.local.entity.SaleEntity
import com.example.data.repository.InventoryRepository
import com.example.data.repository.PosDashboardMetrics
import com.example.data.repository.ReportsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ReportsViewModel(
    private val reportsRepository: ReportsRepository,
    private val inventoryRepository: InventoryRepository
) : ViewModel() {

    val dashboardMetrics: Flow<PosDashboardMetrics> = reportsRepository.getDashboardMetrics()
    val allSales: Flow<List<SaleEntity>> = reportsRepository.allSales

    private val _selectedTimeRange = MutableStateFlow("Today") // Today, 7 Days, 30 Days
    val selectedTimeRange: StateFlow<String> = _selectedTimeRange.asStateFlow()

    fun setTimeRange(range: String) {
        _selectedTimeRange.value = range
    }

    class Factory(
        private val reportsRepository: ReportsRepository,
        private val inventoryRepository: InventoryRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ReportsViewModel(reportsRepository, inventoryRepository) as T
        }
    }
}
