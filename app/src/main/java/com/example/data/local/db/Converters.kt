package com.example.data.local.db

import androidx.room.TypeConverter
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.StockMovementReason
import com.example.data.model.SyncActionType
import com.example.data.model.SyncStatus
import com.example.data.model.UserRole

class Converters {
    @TypeConverter
    fun fromUserRole(value: UserRole): String = value.name

    @TypeConverter
    fun toUserRole(value: String): UserRole = try {
        UserRole.valueOf(value)
    } catch (e: Exception) {
        UserRole.CASHIER
    }

    @TypeConverter
    fun fromPaymentMethod(value: PaymentMethod): String = value.name

    @TypeConverter
    fun toPaymentMethod(value: String): PaymentMethod = try {
        PaymentMethod.valueOf(value)
    } catch (e: Exception) {
        PaymentMethod.CASH
    }

    @TypeConverter
    fun fromOrderStatus(value: OrderStatus): String = value.name

    @TypeConverter
    fun toOrderStatus(value: String): OrderStatus = try {
        OrderStatus.valueOf(value)
    } catch (e: Exception) {
        OrderStatus.COMPLETED
    }

    @TypeConverter
    fun fromStockMovementReason(value: StockMovementReason): String = value.name

    @TypeConverter
    fun toStockMovementReason(value: String): StockMovementReason = try {
        StockMovementReason.valueOf(value)
    } catch (e: Exception) {
        StockMovementReason.ADJUSTMENT
    }

    @TypeConverter
    fun fromSyncActionType(value: SyncActionType): String = value.name

    @TypeConverter
    fun toSyncActionType(value: String): SyncActionType = try {
        SyncActionType.valueOf(value)
    } catch (e: Exception) {
        SyncActionType.CREATE_SALE
    }

    @TypeConverter
    fun fromSyncStatus(value: SyncStatus): String = value.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = try {
        SyncStatus.valueOf(value)
    } catch (e: Exception) {
        SyncStatus.PENDING
    }
}
