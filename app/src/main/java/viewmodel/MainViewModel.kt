package com.example.grocerybudget.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.grocerybudget.data.AppDatabase
import com.example.grocerybudget.data.SessionManager
import com.example.grocerybudget.data.User
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)
    private val userDao = AppDatabase.get(application).userDao()

    @OptIn(ExperimentalCoroutinesApi::class)
    val user: StateFlow<User?> = sessionManager.session
        .flatMapLatest { session ->
            if (session == null) flowOf(null) else userDao.observeById(session.userId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            sessionManager.clear()
            onDone()
        }
    }
}