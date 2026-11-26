package com.example.grocerybudget.data

import android.util.Patterns

object Validators {

    fun name(value: String): String? = when {
        value.isBlank() -> "Enter your full name"
        value.trim().length < 2 -> "Name is too short"
        else -> null
    }

    fun email(value: String): String? = when {
        value.isBlank() -> "Enter your email"
        !Patterns.EMAIL_ADDRESS.matcher(value.trim()).matches() -> "Enter a valid email address"
        else -> null
    }

    fun password(value: String): String? = when {
        value.length < 8 -> "Use at least 8 characters"
        value.none { it.isLetter() } || value.none { it.isDigit() } ->
            "Include at least one letter and one number"
        else -> null
    }

    fun confirmPassword(password: String, confirm: String): String? = when {
        confirm.isEmpty() -> "Confirm your password"
        password != confirm -> "Passwords do not match"
        else -> null
    }
}