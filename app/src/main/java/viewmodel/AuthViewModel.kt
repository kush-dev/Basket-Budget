package com.example.grocerybudget.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.grocerybudget.data.AppDatabase
import com.example.grocerybudget.data.AuthField
import com.example.grocerybudget.data.AuthRepository
import com.example.grocerybudget.data.AuthResult
import com.example.grocerybudget.data.SessionManager
import com.example.grocerybudget.data.Validators
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmError: String? = null,
    val generalError: String? = null
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuthRepository(
        AppDatabase.get(application).userDao(),
        SessionManager(application)
    )

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun clearErrors() {
        _uiState.update {
            it.copy(
                nameError = null,
                emailError = null,
                passwordError = null,
                confirmError = null,
                generalError = null
            )
        }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        if (_uiState.value.isLoading) return

        val emailError = Validators.email(email)
        val passwordError = if (password.isEmpty()) "Enter your password" else null
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(emailError = emailError, passwordError = passwordError, generalError = null)
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            delay(500) // lets the loading animation be seen
            when (val result = repository.login(email, password)) {
                is AuthResult.Success -> onSuccess()
                is AuthResult.Error -> _uiState.update {
                    it.copy(isLoading = false, generalError = result.message)
                }
            }
        }
    }

    fun register(
        name: String,
        email: String,
        password: String,
        confirm: String,
        onSuccess: () -> Unit
    ) {
        if (_uiState.value.isLoading) return

        val nameError = Validators.name(name)
        val emailError = Validators.email(email)
        val passwordError = Validators.password(password)
        val confirmError = Validators.confirmPassword(password, confirm)

        if (listOf(nameError, emailError, passwordError, confirmError).any { it != null }) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmError = confirmError,
                    generalError = null
                )
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            delay(500)
            when (val result = repository.register(name, email, password)) {
                is AuthResult.Success -> onSuccess()
                is AuthResult.Error -> _uiState.update {
                    if (result.field == AuthField.EMAIL) {
                        it.copy(isLoading = false, emailError = result.message)
                    } else {
                        it.copy(isLoading = false, generalError = result.message)
                    }
                }
            }
        }
    }
}