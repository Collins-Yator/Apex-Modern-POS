package com.example

import android.app.Application
import com.example.data.hardware.ThermalPrinterManager
import com.example.data.local.db.AppDatabase
import com.example.data.remote.firebase.FirebasePosService
import com.example.data.repository.*
import com.example.data.seed.SeedData
import com.example.data.sync.SyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PosApplication : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var posRepository: PosRepository
        private set

    lateinit var inventoryRepository: InventoryRepository
        private set

    lateinit var customerRepository: CustomerRepository
        private set

    lateinit var shiftRepository: ShiftRepository
        private set

    lateinit var reportsRepository: ReportsRepository
        private set

    lateinit var authRepository: AuthRepository
        private set

    lateinit var printerManager: ThermalPrinterManager
        private set

    lateinit var syncManager: SyncManager
        private set

    lateinit var firebaseService: FirebasePosService
        private set

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getInstance(this)
        firebaseService = FirebasePosService()
        printerManager = ThermalPrinterManager(this)

        posRepository = PosRepository(
            productDao = database.productDao(),
            categoryDao = database.categoryDao(),
            customerDao = database.customerDao(),
            saleDao = database.saleDao(),
            shiftDao = database.shiftDao(),
            stockMovementDao = database.stockMovementDao(),
            syncQueueDao = database.syncQueueDao(),
            taxRateDao = database.taxRateDao(),
            businessProfileDao = database.businessProfileDao(),
            holdCartDao = database.holdCartDao(),
            firebaseService = firebaseService
        )

        inventoryRepository = InventoryRepository(
            productDao = database.productDao(),
            categoryDao = database.categoryDao(),
            stockMovementDao = database.stockMovementDao(),
            syncQueueDao = database.syncQueueDao()
        )

        customerRepository = CustomerRepository(
            customerDao = database.customerDao(),
            saleDao = database.saleDao(),
            syncQueueDao = database.syncQueueDao()
        )

        shiftRepository = ShiftRepository(
            shiftDao = database.shiftDao(),
            saleDao = database.saleDao(),
            syncQueueDao = database.syncQueueDao()
        )

        reportsRepository = ReportsRepository(
            saleDao = database.saleDao(),
            productDao = database.productDao(),
            stockMovementDao = database.stockMovementDao()
        )

        authRepository = AuthRepository(
            userDao = database.userDao()
        )

        syncManager = SyncManager(
            context = this,
            syncQueueDao = database.syncQueueDao(),
            saleDao = database.saleDao(),
            productDao = database.productDao(),
            customerDao = database.customerDao(),
            shiftDao = database.shiftDao(),
            firebaseService = firebaseService
        )

        // Seed sample database asynchronously
        CoroutineScope(Dispatchers.IO).launch {
            SeedData.populateInitialDataIfEmpty(database)
            val adminUser = database.userDao().getUserById("user_admin")
            if (adminUser != null && authRepository.currentUser.value == null) {
                authRepository.setCurrentUser(adminUser)
            }
        }
    }
}
