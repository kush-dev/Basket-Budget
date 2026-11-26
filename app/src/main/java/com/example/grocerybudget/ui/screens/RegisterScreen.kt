package com.example.grocerybudget.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grocerybudget.ui.components.AppTextField
import com.example.grocerybudget.ui.components.AuthScaffold
import com.example.grocerybudget.ui.components.ErrorBanner
import com.example.grocerybudget.ui.components.PrimaryButton
import com.example.grocerybudget.viewmodel.AuthViewModel

@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onBack: () -> Unit,
    viewModel: AuthViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }

    val submit = {
        focusManager.clearFocus()
        viewModel.register(name, email, password, confirm, onRegistered)
    }

    AuthScaffold(
        title = "Create account",
        subtitle = "Plan smarter and shop without overspending",
        onBack = onBack
    ) {
        ErrorBanner(state.generalError)

        AppTextField(
            value = name,
            onValueChange = { name = it; viewModel.clearErrors() },
            label = "Full name",
            leadingIcon = Icons.Filled.Person,
            error = state.nameError,
            enabled = !state.isLoading
        )

        AppTextField(
            value = email,
            onValueChange = { email = it; viewModel.clearErrors() },
            label = "Email",
            leadingIcon = Icons.Filled.Email,
            error = state.emailError,
            keyboardType = KeyboardType.Email,
            enabled = !state.isLoading
        )

        AppTextField(
            value = password,
            onValueChange = { password = it; viewModel.clearErrors() },
            label = "Password",
            leadingIcon = Icons.Filled.Lock,
            error = state.passwordError,
            hint = "At least 8 characters, with a letter and a number",
            isPassword = true,
            enabled = !state.isLoading
        )

        AppTextField(
            value = confirm,
            onValueChange = { confirm = it; viewModel.clearErrors() },
            label = "Confirm password",
            leadingIcon = Icons.Filled.Lock,
            error = state.confirmError,
            isPassword = true,
            imeAction = ImeAction.Done,
            onImeAction = { submit() },
            enabled = !state.isLoading
        )

        PrimaryButton(
            text = "Create account",
            onClick = { submit() },
            isLoading = state.isLoading
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Already have an account?",
                style = MaterialTheme.typography.bodyMedium
            )
            TextButton(onClick = onBack, enabled = !state.isLoading) {
                Text("Log in")
            }
        }
    }
}