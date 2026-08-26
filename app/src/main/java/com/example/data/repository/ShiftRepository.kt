package com.example.data.repository

import com.example.data.local.dao.SaleDao
import com.example.data.local.dao.ShiftDao
import com.example.data.local.dao.SyncQueueDao
import com.example.data.local.entity.SaleEntity
import com.example.data.local.entity.ShiftEntity
import com.example.data.local.entity.SyncQueueEntity
import com.example.data.local.entity.UserEntity
import com.example.data.model.SyncActionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

class ShiftRepository(
    private val shiftDao: ShiftDao,
    private val saleDao: SaleDao,
    private val syncQueueDao: SyncQueueDao
) {
    val activeShiftFlow: Flow<ShiftEntity?> = shiftDao.getActiveShiftFlow()
    val allShifts: Flow<List<ShiftEntity>> = shiftDao.getAllShifts()

    fun getSalesForShift(shiftId: String): Flow<List<SaleEntity>> = saleDao.getSalesForShift(shiftId)

    suspend fun startShift(cashier: UserEntity, startingCash: Double, notes: String = ""): Result<ShiftEntity> = withContext(Dispatchers.IO) {
        try {
            val existing = shiftDao.getActiveShift()
            if (existing != null) {
                return@withContext Result.failure(Exception("A shift is already open. Please close it first."))
            }

            val shiftId = UUID.randomUUID().toString()
            val shift = ShiftEntity(
                id = shiftId,
                cashierId = cashier.id,
                cashierName = cashier.name,
                startTime = System.currentTimeMillis(),
                startingCash = startingCash,
                expectedCash = startingCash,
                notes = notes,
                isOpen = true
            )

            shiftDao.insertShift(shift)

            syncQueueDao.enqueue(
                SyncQueueEntity(
                    actionType = SyncActionType.START_SHIFT,
                    entityId = shiftId,
                    payloadJson = "{\"cashier\":\"${cashier.name}\",\"startingCash\":$startingCash}"
                )
            )

            Result.success(shift)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun closeShift(shiftId: String, countedCash: Double, closingNotes: String): Result<ShiftEntity> = withContext(Dispatchers.IO) {
        try {
            val shift = shiftDao.getShiftById(shiftId) ?: return@withContext Result.failure(Exception("Shift not found"))
            if (!shift.isOpen) {
                return@withContext Result.failure(Exception("Shift is already closed"))
            }

            val cashDifference = countedCash - shift.expectedCash
            val updated = shift.copy(
                endTime = System.currentTimeMillis(),
                actualCash = countedCash,
                cashDifference = cashDifference,
                notes = if (closingNotes.isNotBlank()) "${shift.notes} | Closing Note: $closingNotes" else shift.notes,
                isOpen = false
            )

            shiftDao.updateShift(updated)

            syncQueueDao.enqueue(
                SyncQueueEntity(
                    actionType = SyncActionType.CLOSE_SHIFT,
                    entityId = shiftId,
                    payloadJson = "{\"expected\":${shift.expectedCash},\"actual\":$countedCash,\"diff\":$cashDifference}"
                )
            )

            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordCashDropOrAdd(shiftId: String, amount: Double, isAdd: Boolean, reason: String): Result<ShiftEntity> = withContext(Dispatchers.IO) {
        try {
            val shift = shiftDao.getShiftById(shiftId) ?: return@withContext Result.failure(Exception("Shift not found"))
            val delta = if (isAdd) amount else -amount
            val updated = shift.copy(
                expectedCash = shift.expectedCash + delta,
                notes = "${shift.notes}\n[${if (isAdd) "CASH IN" else "CASH DROP"}] $amount: $reason"
            )
            shiftDao.updateShift(updated)
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
