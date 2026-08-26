package com.example.ui.viewmodel

import android.bluetooth.BluetoothDevice
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.hardware.ThermalPrinterManager
import com.example.data.local.dao.BusinessProfileDao
import com.example.data.local.dao.TaxRateDao
import com.example.data.local.entity.BusinessProfileEntity
import com.example.data.local.entity.TaxRateEntity
import com.example.data.local.entity.UserEntity
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import com.example.data.sync.SyncManager
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val businessProfileDao: BusinessProfileDao,
    private val taxRateDao: TaxRateDao,
    private val authRepository: AuthRepository,
    val syncManager: SyncManager,
    val printerManager: ThermalPrinterManager
) : ViewModel() {

    val businessProfile: Flow<BusinessProfileEntity?> = businessProfileDao.getProfileFlow()
    val allTaxRates: Flow<List<TaxRateEntity>> = taxRateDao.getAllTaxRates()
    val allUsers: Flow<List<UserEntity>> = authRepository.allUsers
    val isOnline: StateFlow<Boolean> = syncManager.isOnline
    val isSyncing: StateFlow<Boolean> = syncManager.isSyncing
    val pendingSyncCount: Flow<Int> = syncManager.pendingSyncCount

    private val _pairedPrinters = MutableStateFlow<List<BluetoothDevice>>(emptyList())
    val pairedPrinters: StateFlow<List<BluetoothDevice>> = _pairedPrinters.asStateFlow()

    private val _selectedPrinter = MutableStateFlow<BluetoothDevice?>(null)
    val selectedPrinter: StateFlow<BluetoothDevice?> = _selectedPrinter.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        refreshPrinters()
    }

    fun refreshPrinters() {
        _pairedPrinters.value = printerManager.getPairedBluetoothDevices()
    }

    fun selectPrinter(device: BluetoothDevice) {
        _selectedPrinter.value = device
    }

    fun triggerManualSync() {
        syncManager.triggerSync()
        _message.value = "Sync process initiated"
    }

    fun testPrinterConnection(device: BluetoothDevice) {
        viewModelScope.launch {
            val dummyBytes = "==== TEST PRINT ====\nApex POS System Ready\n\n\n".toByteArray()
            val result = printerManager.printViaBluetooth(device, dummyBytes)
            if (result.isSuccess) {
                _message.value = "Test print sent to ${device.name}"
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Test print failed"
            }
        }
    }

    fun testCashDrawer(device: BluetoothDevice) {
        viewModelScope.launch {
            val result = printerManager.openCashDrawer(device)
            if (result.isSuccess) {
                _message.value = "Drawer kick command sent"
            } else {
                _message.value = result.exceptionOrNull()?.message ?: "Failed to open drawer"
            }
        }
    }

    fun saveBusinessProfile(profile: BusinessProfileEntity) {
        viewModelScope.launch {
            businessProfileDao.saveProfile(profile)
            _message.value = "Business settings saved"
        }
    }

    fun saveTaxRate(taxRate: TaxRateEntity) {
        viewModelScope.launch {
            taxRateDao.insertTaxRate(taxRate)
            _message.value = "Tax rate saved"
        }
    }

    fun deleteTaxRate(taxRate: TaxRateEntity) {
        viewModelScope.launch {
            taxRateDao.deleteTaxRate(taxRate)
            _message.value = "Tax rate removed"
        }
    }

    fun createStaffUser(name: String, email: String, role: UserRole, pin: String) {
        viewModelScope.launch {
            val result = authRepository.createOrUpdateUser(null, name, email, role, pin)
            if (result.isSuccess) {
                _message.value = "Staff user '$name' added"
            } else {
                _message.value = "Failed to add user"
            }
        }
    }

    fun clearMessage() {
        _message.value = null
    }

    class Factory(
        private val businessProfileDao: BusinessProfileDao,
        private val taxRateDao: TaxRateDao,
        private val authRepository: AuthRepository,
        private val syncManager: SyncManager,
        private val printerManager: ThermalPrinterManager
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(businessProfileDao, taxRateDao, authRepository, syncManager, printerManager) as T
        }
    }
}
