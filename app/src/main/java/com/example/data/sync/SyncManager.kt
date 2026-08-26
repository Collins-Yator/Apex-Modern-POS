package com.example.data.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import com.example.data.local.dao.*
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.model.SyncActionType
import com.example.data.model.SyncStatus
import com.example.data.remote.firebase.FirebasePosService
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SyncManager(
    private val context: Context,
    private val syncQueueDao: SyncQueueDao,
    private val saleDao: SaleDao,
    private val productDao: ProductDao,
    private val customerDao: CustomerDao,
    private val shiftDao: ShiftDao,
    private val firebaseService: FirebasePosService
) {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    private val _isOnline = MutableStateFlow(false)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    private val _lastSyncTimestamp = MutableStateFlow(System.currentTimeMillis())
    val lastSyncTimestamp: StateFlow<Long> = _lastSyncTimestamp.asStateFlow()

    val pendingSyncCount: Flow<Int> = syncQueueDao.getPendingCountFlow()
    val recentQueue: Flow<List<SyncQueueEntity>> = syncQueueDao.getRecentSyncQueue()

    init {
        monitorNetwork()
    }

    private fun monitorNetwork() {
        val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        if (connectivityManager == null) {
            _isOnline.value = false
            return
        }

        // Check current status
        val activeNet = connectivityManager.activeNetwork
        val caps = connectivityManager.getNetworkCapabilities(activeNet)
        val online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        _isOnline.value = online

        val builder = NetworkRequest.Builder()
        connectivityManager.registerNetworkCallback(
            builder.build(),
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    _isOnline.value = true
                    triggerSync()
                }

                override fun onLost(network: Network) {
                    _isOnline.value = false
                }
            }
        )
    }

    fun triggerSync() {
        scope.launch {
            if (_isSyncing.value) return@launch
            _isSyncing.value = true
            try {
                processPendingQueue()
                _lastSyncTimestamp.value = System.currentTimeMillis()
            } catch (e: Exception) {
                Log.e("SyncManager", "Sync failed: ${e.message}")
            } finally {
                _isSyncing.value = false
            }
        }
    }

    private suspend fun processPendingQueue() {
        val pendingItems = syncQueueDao.getPendingSyncItems(SyncStatus.PENDING)
        for (item in pendingItems) {
            try {
                syncQueueDao.updateQueueItem(item.copy(status = SyncStatus.IN_PROGRESS, lastAttemptAt = System.currentTimeMillis()))
                val success = when (item.actionType) {
                    SyncActionType.CREATE_SALE -> {
                        val sale = saleDao.getSaleById(item.entityId)
                        if (sale != null) {
                            val items = saleDao.getItemsForSale(sale.id)
                            val res = firebaseService.syncSaleToCloud(sale, items)
                            if (res.isSuccess) {
                                saleDao.markSaleSynced(sale.id)
                                true
                            } else false
                        } else true
                    }
                    SyncActionType.UPDATE_STOCK, SyncActionType.CREATE_PRODUCT, SyncActionType.UPDATE_PRODUCT -> {
                        val product = productDao.getProductById(item.entityId)
                        if (product != null) {
                            val res = firebaseService.syncProductToCloud(product)
                            res.isSuccess
                        } else true
                    }
                    SyncActionType.CREATE_CUSTOMER, SyncActionType.UPDATE_CUSTOMER -> {
                        val customer = customerDao.getCustomerById(item.entityId)
                        if (customer != null) {
                            val res = firebaseService.syncCustomerToCloud(customer)
                            res.isSuccess
                        } else true
                    }
                    SyncActionType.START_SHIFT, SyncActionType.CLOSE_SHIFT -> {
                        val shift = shiftDao.getShiftById(item.entityId)
                        if (shift != null) {
                            val res = firebaseService.syncShiftToCloud(shift)
                            res.isSuccess
                        } else true
                    }
                    else -> true
                }

                if (success) {
                    syncQueueDao.updateQueueItem(item.copy(status = SyncStatus.SYNCED))
                } else {
                    syncQueueDao.updateQueueItem(item.copy(status = SyncStatus.FAILED, retryCount = item.retryCount + 1))
                }
            } catch (e: Exception) {
                syncQueueDao.updateQueueItem(item.copy(status = SyncStatus.FAILED, retryCount = item.retryCount + 1, errorMessage = e.message))
            }
        }

        // Clean up old synced queue items
        syncQueueDao.purgeSynced(System.currentTimeMillis() - 86400000L * 7)
    }
}
