package com.example.grocerybudget.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sessionStore by preferencesDataStore(name = "session")

data class Session(val userId: Long, val fullName: String)

class SessionManager(private val context: Context) {

    private val userIdKey = longPreferencesKey("user_id")
    private val userNameKey = stringPreferencesKey("user_name")

    val session: Flow<Session?> = context.sessionStore.data.map { prefs ->
        val id = prefs[userIdKey]
        if (id == null) null else Session(id, prefs[userNameKey] ?: "")
    }

    suspend fun save(userId: Long, fullName: String) {
        context.sessionStore.edit {
            it[userIdKey] = userId
            it[userNameKey] = fullName
        }
    }

    suspend fun clear() {
        context.sessionStore.edit { it.clear() }
    }
}