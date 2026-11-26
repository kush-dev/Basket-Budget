package com.example.grocerybudget.data

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class AuthField { EMAIL, GENERAL }

sealed class AuthResult {
    data class Success(val user: User) : AuthResult()
    data class Error(val message: String, val field: AuthField = AuthField.GENERAL) : AuthResult()
}

class AuthRepository(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) {

    suspend fun register(name: String, email: String, password: String): AuthResult =
        withContext(Dispatchers.Default) {
            val cleanEmail = email.trim().lowercase()

            if (userDao.findByEmail(cleanEmail) != null) {
                return@withContext AuthResult.Error(
                    "An account with this email already exists", AuthField.EMAIL
                )
            }

            val salt = PasswordHasher.newSalt()
            val hash = PasswordHasher.hash(password, salt)
            val user = User(
                fullName = name.trim(),
                email = cleanEmail,
                passwordHash = hash,
                salt = salt
            )

            try {
                val id = userDao.insert(user)
                sessionManager.save(id, user.fullName)
                AuthResult.Success(user.copy(id = id))
            } catch (e: SQLiteConstraintException) {
                AuthResult.Error("An account with this email already exists", AuthField.EMAIL)
            }
        }

    suspend fun login(email: String, password: String): AuthResult =
        withContext(Dispatchers.Default) {
            val user = userDao.findByEmail(email.trim().lowercase())

            if (user == null || !PasswordHasher.verify(password, user.salt, user.passwordHash)) {
                AuthResult.Error("Incorrect email or password")
            } else {
                sessionManager.save(user.id, user.fullName)
                AuthResult.Success(user)
            }
        }
}