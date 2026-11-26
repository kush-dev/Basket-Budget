package com.example.grocerybudget.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.grocerybudget.data.Session
import com.example.grocerybudget.data.SessionManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SessionViewModel(application: Application) : AndroidViewModel(application) {

    private val sessionManager = SessionManager(application)

    val session: StateFlow<Session?> = sessionManager.session
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    suspend fun isLoggedIn(): Boolean = sessionManager.session.first() != null

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            sessionManager.clear()
            onDone()
        }
    }
}