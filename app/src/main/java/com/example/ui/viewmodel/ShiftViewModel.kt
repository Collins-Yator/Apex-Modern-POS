package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.ShiftEntity
import com.example.data.local.entity.UserEntity
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import com.example.data.repository.ShiftRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ShiftViewModel(
    private val shiftRepository: ShiftRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val activeShift: Flow<ShiftEntity?> = shiftRepository.activeShiftFlow
    val allShifts: Flow<List<ShiftEntity>> = shiftRepository.allShifts

    val activeShiftSales: Flow<List<SaleEntity>> = activeShift.flatMapLatest { shift ->
        if (shift != null) {
            shiftRepository.getSalesForShift(shift.id)
        } else {
            flowOf(emptyList())
        }
    }

    private val _showStartShiftDialog = MutableStateFlow(false)
    val showStartShiftDialog: StateFlow<Boolean> = _showStartShiftDialog.asStateFlow()

    private val _showCloseShiftDialog = MutableStateFlow(false)
    val showCloseShiftDialog: StateFlow<Boolean> = _showCloseShiftDialog.asStateFlow()

    private val _showCashDropDialog = MutableStateFlow(false)
    val showCashDropDialog: StateFlow<Boolean> = _showCashDropDialog.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun openStartShift() {
        _showStartShiftDialog.value = true
    }

    fun closeStartShift() {
        _showStartShiftDialog.value = false
    }

    fun openCloseShift() {
        _showCloseShiftDialog.value = true
    }

    fun closeCloseShift() {
        _showCloseShiftDialog.value = false
    }

    fun openCashDrop() {
        _showCashDropDialog.value = true
    }

    fun closeCashDrop() {
        _showCashDropDialog.value = false
    }

    fun clearMessage() {
        _message.value = null
    }

    fun startShift(startingCash: Double, notes: String) {
        viewModelScope.launch {
            val user = authRepository.currentUser.value ?: UserEntity("default", "Cashier", "staff@store.com", UserRole.CASHIER)
            val result = shiftRepository.startShift(user, startingCash, notes)
            if (result.isSuccess) {
                _message.value = "Shift opened with $$startingCash starting float"
                _showStartShiftDialog.value = false
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Failed to open shift"
            }
        }
    }

    fun closeShift(shiftId: String, countedCash: Double, notes: String) {
        viewModelScope.launch {
            val result = shiftRepository.closeShift(shiftId, countedCash, notes)
            if (result.isSuccess) {
                val shift = result.getOrNull()
                val diff = shift?.cashDifference ?: 0.0
                val diffStr = if (diff == 0.0) "Balanced" else if (diff > 0) "Over by +$$diff" else "Short by -$$diff"
                _message.value = "Shift closed successfully. Cash drawer: $diffStr"
                _showCloseShiftDialog.value = false
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Failed to close shift"
            }
        }
    }

    fun recordCashMovement(shiftId: String, amount: Double, isAdd: Boolean, reason: String) {
        viewModelScope.launch {
            val result = shiftRepository.recordCashDropOrAdd(shiftId, amount, isAdd, reason)
            if (result.isSuccess) {
                _message.value = if (isAdd) "Added $$amount cash to drawer" else "Removed $$amount cash from drawer"
                _showCashDropDialog.value = false
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Failed to record cash drop"
            }
        }
    }

    class Factory(
        private val shiftRepository: ShiftRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ShiftViewModel(shiftRepository, authRepository) as T
        }
    }
}
