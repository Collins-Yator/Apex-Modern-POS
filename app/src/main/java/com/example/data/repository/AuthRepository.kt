package com.example.data.repository

import com.example.data.local.dao.UserDao
import com.example.data.local.entity.UserEntity
import com.example.data.model.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.util.UUID

class AuthRepository(
    private val userDao: UserDao
) {
    val allUsers: Flow<List<UserEntity>> = userDao.getAllUsers()

    private val _currentUser = MutableStateFlow<UserEntity?>(null)
    val currentUser: StateFlow<UserEntity?> = _currentUser.asStateFlow()

    private val _isLocked = MutableStateFlow(false)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    fun setCurrentUser(user: UserEntity) {
        _currentUser.value = user
        _isLocked.value = false
    }

    fun lockTerminal() {
        _isLocked.value = true
    }

    suspend fun unlockWithPin(pin: String): Boolean = withContext(Dispatchers.IO) {
        val user = userDao.getUserByPin(pin)
        if (user != null) {
            _currentUser.value = user
            _isLocked.value = false
            true
        } else {
            false
        }
    }

    suspend fun verifyManagerPin(pin: String): UserEntity? = withContext(Dispatchers.IO) {
        val user = userDao.getUserByPin(pin)
        if (user != null && (user.role == UserRole.ADMIN || user.role == UserRole.MANAGER)) {
            user
        } else {
            null
        }
    }

    suspend fun createOrUpdateUser(
        id: String?,
        name: String,
        email: String,
        role: UserRole,
        pinCode: String
    ): Result<UserEntity> = withContext(Dispatchers.IO) {
        try {
            val userId = id ?: UUID.randomUUID().toString()
            val user = UserEntity(
                id = userId,
                name = name,
                email = email,
                role = role,
                pinCode = pinCode,
                isActive = true
            )
            userDao.insertUser(user)
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
