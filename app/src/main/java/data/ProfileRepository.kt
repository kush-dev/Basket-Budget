package com.example.grocerybudget.data

import android.database.sqlite.SQLiteConstraintException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class ProfileField { CURRENT_PASSWORD, NEW_PASSWORD, EMAIL, GENERAL }

sealed class ProfileResult {
    data object Success : ProfileResult()
    data class Error(
        val message: String,
        val field: ProfileField = ProfileField.GENERAL
    ) : ProfileResult()
}

class ProfileRepository(
    private val userDao: UserDao,
    private val sessionManager: SessionManager
) {

    suspend fun updateName(userId: Long, name: String): ProfileResult {
        val clean = name.trim()
        userDao.updateName(userId, clean)
        sessionManager.save(userId, clean)
        return ProfileResult.Success
    }

    suspend fun changeEmail(
        userId: Long,
        currentPassword: String,
        newEmail: String
    ): ProfileResult = withContext(Dispatchers.Default) {
        val user = userDao.findById(userId)
            ?: return@withContext ProfileResult.Error("Account not found")

        if (!PasswordHasher.verify(currentPassword, user.salt, user.passwordHash)) {
            return@withContext ProfileResult.Error(
                "Current password is incorrect", ProfileField.CURRENT_PASSWORD
            )
        }

        val clean = newEmail.trim().lowercase()
        if (clean == user.email) {
            return@withContext ProfileResult.Error(
                "This is already your email", ProfileField.EMAIL
            )
        }
        if (userDao.findByEmail(clean) != null) {
            return@withContext ProfileResult.Error(
                "An account with this email already exists", ProfileField.EMAIL
            )
        }

        try {
            userDao.updateEmail(userId, clean)
            ProfileResult.Success
        } catch (e: SQLiteConstraintException) {
            ProfileResult.Error("An account with this email already exists", ProfileField.EMAIL)
        }
    }

    suspend fun changePassword(
        userId: Long,
        currentPassword: String,
        newPassword: String
    ): ProfileResult = withContext(Dispatchers.Default) {
        val user = userDao.findById(userId)
            ?: return@withContext ProfileResult.Error("Account not found")

        if (!PasswordHasher.verify(currentPassword, user.salt, user.passwordHash)) {
            return@withContext ProfileResult.Error(
                "Current password is incorrect", ProfileField.CURRENT_PASSWORD
            )
        }
        if (PasswordHasher.verify(newPassword, user.salt, user.passwordHash)) {
            return@withContext ProfileResult.Error(
                "New password must be different from the current one", ProfileField.NEW_PASSWORD
            )
        }

        val salt = PasswordHasher.newSalt()
        val hash = PasswordHasher.hash(newPassword, salt)
        userDao.updatePassword(userId, hash, salt)
        ProfileResult.Success
    }
}