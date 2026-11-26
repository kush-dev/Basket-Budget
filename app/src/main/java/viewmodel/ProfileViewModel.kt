package com.example.grocerybudget.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.grocerybudget.data.AppDatabase
import com.example.grocerybudget.data.ProfileField
import com.example.grocerybudget.data.ProfileRepository
import com.example.grocerybudget.data.ProfileResult
import com.example.grocerybudget.data.SessionManager
import com.example.grocerybudget.data.Validators
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ProfileUiState(
    val isLoading: Boolean = false,
    val nameError: String? = null,
    val emailError: String? = null,
    val currentPasswordError: String? = null,
    val newPasswordError: String? = null,
    val confirmError: String? = null,
    val generalError: String? = null
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)
    private val repository = ProfileRepository(
        AppDatabase.get(application).userDao(),
        sessionManager
    )

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    fun clearErrors() {
        _uiState.update {
            it.copy(
                nameError = null,
                emailError = null,
                currentPasswordError = null,
                newPasswordError = null,
                confirmError = null,
                generalError = null
            )
        }
    }

    fun saveName(name: String, onSuccess: () -> Unit) {
        val error = Validators.name(name)
        if (error != null) {
            _uiState.update { it.copy(nameError = error) }
            return
        }
        execute(onSuccess) { userId -> repository.updateName(userId, name) }
    }

    fun changeEmail(newEmail: String, currentPassword: String, onSuccess: () -> Unit) {
        val emailError = Validators.email(newEmail)
        val passwordError = if (currentPassword.isEmpty()) "Enter your current password" else null
        if (emailError != null || passwordError != null) {
            _uiState.update {
                it.copy(emailError = emailError, currentPasswordError = passwordError)
            }
            return
        }
        execute(onSuccess) { userId ->
            repository.changeEmail(userId, currentPassword, newEmail)
        }
    }

    fun changePassword(
        current: String,
        new: String,
        confirm: String,
        onSuccess: () -> Unit
    ) {
        val currentError = if (current.isEmpty()) "Enter your current password" else null
        val newError = Validators.password(new)
        val confirmError = Validators.confirmPassword(new, confirm)
        if (currentError != null || newError != null || confirmError != null) {
            _uiState.update {
                it.copy(
                    currentPasswordError = currentError,
                    newPasswordError = newError,
                    confirmError = confirmError
                )
            }
            return
        }
        execute(onSuccess) { userId -> repository.changePassword(userId, current, new) }
    }

    private fun execute(
        onSuccess: () -> Unit,
        block: suspend (userId: Long) -> ProfileResult
    ) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, generalError = null) }
            delay(400)

            val userId = sessionManager.session.first()?.userId
            val result = if (userId == null) {
                ProfileResult.Error("Please log in again")
            } else {
                block(userId)
            }

            when (result) {
                is ProfileResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess()
                }
                is ProfileResult.Error -> _uiState.update { state ->
                    when (result.field) {
                        ProfileField.EMAIL ->
                            state.copy(isLoading = false, emailError = result.message)
                        ProfileField.CURRENT_PASSWORD ->
                            state.copy(isLoading = false, currentPasswordError = result.message)
                        ProfileField.NEW_PASSWORD ->
                            state.copy(isLoading = false, newPasswordError = result.message)
                        ProfileField.GENERAL ->
                            state.copy(isLoading = false, generalError = result.message)
                    }
                }
            }
        }
    }
}