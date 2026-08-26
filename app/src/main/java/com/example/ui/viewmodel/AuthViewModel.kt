package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.UserEntity
import com.example.data.model.UserRole
import com.example.data.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val allUsers: Flow<List<UserEntity>> = authRepository.allUsers
    val currentUser: StateFlow<UserEntity?> = authRepository.currentUser
    val isLocked: StateFlow<Boolean> = authRepository.isLocked

    private val _pinInput = MutableStateFlow("")
    val pinInput: StateFlow<String> = _pinInput.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun appendPinDigit(digit: String) {
        if (_pinInput.value.length < 6) {
            _pinInput.value = _pinInput.value + digit
        }
    }

    fun deletePinDigit() {
        if (_pinInput.value.isNotEmpty()) {
            _pinInput.value = _pinInput.value.dropLast(1)
        }
    }

    fun clearPin() {
        _pinInput.value = ""
        _errorMessage.value = null
    }

    fun submitPin() {
        viewModelScope.launch {
            val pin = _pinInput.value
            if (pin.isBlank()) return@launch

            val success = authRepository.unlockWithPin(pin)
            if (success) {
                clearPin()
            } else {
                _errorMessage.value = "Incorrect PIN code"
                _pinInput.value = ""
            }
        }
    }

    fun switchUser(user: UserEntity) {
        authRepository.setCurrentUser(user)
    }

    fun lockScreen() {
        authRepository.lockTerminal()
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
