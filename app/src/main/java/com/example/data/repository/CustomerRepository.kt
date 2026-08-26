package com.example.data.repository

import com.example.data.local.dao.CustomerDao
import com.example.data.local.dao.SaleDao
import com.example.data.local.dao.SyncQueueDao
import com.example.data.local.entity.CustomerEntity
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.model.SyncActionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class CustomerRepository(
    private val customerDao: CustomerDao,
    private val saleDao: SaleDao,
    private val syncQueueDao: SyncQueueDao
) {
    val allCustomers: Flow<List<CustomerEntity>> = customerDao.getAllCustomers()

    fun searchCustomers(query: String): Flow<List<CustomerEntity>> = customerDao.searchCustomers(query)

    fun getCustomerPurchaseHistory(customerId: String): Flow<List<SaleEntity>> =
        saleDao.getSalesForCustomer(customerId)

    suspend fun saveCustomer(
        id: String?,
        name: String,
        phone: String,
        email: String,
        address: String,
        notes: String
    ): Result<CustomerEntity> = withContext(Dispatchers.IO) {
        try {
            val isNew = id.isNullOrBlank()
            val customerId = id ?: UUID.randomUUID().toString()

            val customer = CustomerEntity(
                id = customerId,
                name = name,
                phone = phone,
                email = email,
                address = address,
                notes = notes,
                updatedAt = System.currentTimeMillis()
            )

            customerDao.insertCustomer(customer)

            syncQueueDao.enqueue(
                SyncQueueEntity(
                    actionType = if (isNew) SyncActionType.CREATE_CUSTOMER else SyncActionType.UPDATE_CUSTOMER,
                    entityId = customerId,
                    payloadJson = "{\"name\":\"$name\",\"phone\":\"$phone\"}"
                )
            )

            Result.success(customer)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
