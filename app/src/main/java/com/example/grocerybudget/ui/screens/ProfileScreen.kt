package com.example.grocerybudget.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grocerybudget.data.User
import com.example.grocerybudget.ui.components.AppTextField
import com.example.grocerybudget.ui.components.ErrorBanner
import com.example.grocerybudget.ui.components.PrimaryButton
import com.example.grocerybudget.ui.components.UserAvatar
import com.example.grocerybudget.viewmodel.ProfileUiState
import com.example.grocerybudget.viewmodel.ProfileViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class ProfileSheet { NAME, EMAIL, PASSWORD }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    user: User?,
    onOpenHistory: () -> Unit,
    viewModel: ProfileViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var sheet by remember { mutableStateOf<ProfileSheet?>(null) }

    fun openSheet(target: ProfileSheet) {
        viewModel.clearErrors()
        sheet = target
    }

    fun finish(message: String) {
        scope.launch { sheetState.hide() }.invokeOnCompletion { sheet = null }
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    val memberSince = user?.let {
        SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(it.createdAt))
    }.orEmpty()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            UserAvatar(name = user?.fullName.orEmpty(), size = 96.dp)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = user?.fullName.orEmpty(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = user?.email.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            ) {
                Column {
                    ProfileRow(Icons.Filled.Person, "Full name", user?.fullName.orEmpty()) {
                        openSheet(ProfileSheet.NAME)
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    ProfileRow(Icons.Filled.Email, "Email", user?.email.orEmpty()) {
                        openSheet(ProfileSheet.EMAIL)
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    ProfileRow(Icons.Filled.Lock, "Password", "Change your password") {
                        openSheet(ProfileSheet.PASSWORD)
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    ProfileRow(Icons.Filled.History, "Trip history", "View your finished trips") {
                        onOpenHistory()
                    }
                }
            }

            if (memberSince.isNotEmpty()) {
                Text(
                    text = "Member since $memberSince",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp)
        )
    }

    sheet?.let { current ->
        ModalBottomSheet(
            onDismissRequest = {
                sheet = null
                viewModel.clearErrors()
            },
            sheetState = sheetState
        ) {
            when (current) {
                ProfileSheet.NAME -> NameForm(
                    currentName = user?.fullName.orEmpty(),
                    state = state,
                    onEdit = viewModel::clearErrors,
                    onSave = { name ->
                        viewModel.saveName(name) { finish("Name updated") }
                    }
                )

                ProfileSheet.EMAIL -> EmailForm(
                    state = state,
                    onEdit = viewModel::clearErrors,
                    onSave = { email, password ->
                        viewModel.changeEmail(email, password) { finish("Email updated") }
                    }
                )

                ProfileSheet.PASSWORD -> PasswordForm(
                    state = state,
                    onEdit = viewModel::clearErrors,
                    onSave = { current, new, confirm ->
                        viewModel.changePassword(current, new, confirm) {
                            finish("Password changed")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ProfileRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
        supportingContent = { Text(subtitle) },
        leadingContent = {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        trailingContent = {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick)
    )
}

@Composable
private fun SheetColumn(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        content()
    }
}

@Composable
private fun NameForm(
    currentName: String,
    state: ProfileUiState,
    onEdit: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by rememberSaveable { mutableStateOf(currentName) }

    SheetColumn("Edit name") {
        ErrorBanner(state.generalError)
        AppTextField(
            value = name,
            onValueChange = { name = it; onEdit() },
            label = "Full name",
            leadingIcon = Icons.Filled.Person,
            error = state.nameError,
            imeAction = ImeAction.Done,
            onImeAction = { onSave(name) },
            enabled = !state.isLoading
        )
        PrimaryButton(
            text = "Save name",
            onClick = { onSave(name) },
            isLoading = state.isLoading
        )
    }
}

@Composable
private fun EmailForm(
    state: ProfileUiState,
    onEdit: () -> Unit,
    onSave: (email: String, password: String) -> Unit
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    SheetColumn("Change email") {
        ErrorBanner(state.generalError)
        AppTextField(
            value = email,
            onValueChange = { email = it; onEdit() },
            label = "New email",
            leadingIcon = Icons.Filled.Email,
            error = state.emailError,
            keyboardType = KeyboardType.Email,
            enabled = !state.isLoading
        )
        AppTextField(
            value = password,
            onValueChange = { password = it; onEdit() },
            label = "Current password",
            leadingIcon = Icons.Filled.Lock,
            error = state.currentPasswordError,
            hint = "Enter your password to confirm this change",
            isPassword = true,
            imeAction = ImeAction.Done,
            onImeAction = { onSave(email, password) },
            enabled = !state.isLoading
        )
        PrimaryButton(
            text = "Update email",
            onClick = { onSave(email, password) },
            isLoading = state.isLoading
        )
    }
}

@Composable
private fun PasswordForm(
    state: ProfileUiState,
    onEdit: () -> Unit,
    onSave: (current: String, new: String, confirm: String) -> Unit
) {
    var current by rememberSaveable { mutableStateOf("") }
    var new by rememberSaveable { mutableStateOf("") }
    var confirm by rememberSaveable { mutableStateOf("") }

    SheetColumn("Change password") {
        ErrorBanner(state.generalError)
        AppTextField(
            value = current,
            onValueChange = { current = it; onEdit() },
            label = "Current password",
            leadingIcon = Icons.Filled.Lock,
            error = state.currentPasswordError,
            isPassword = true,
            enabled = !state.isLoading
        )
        AppTextField(
            value = new,
            onValueChange = { new = it; onEdit() },
            label = "New password",
            leadingIcon = Icons.Filled.Lock,
            error = state.newPasswordError,
            hint = "At least 8 characters, with a letter and a number",
            isPassword = true,
            enabled = !state.isLoading
        )
        AppTextField(
            value = confirm,
            onValueChange = { confirm = it; onEdit() },
            label = "Confirm new password",
            leadingIcon = Icons.Filled.Lock,
            error = state.confirmError,
            isPassword = true,
            imeAction = ImeAction.Done,
            onImeAction = { onSave(current, new, confirm) },
            enabled = !state.isLoading
        )
        PrimaryButton(
            text = "Change password",
            onClick = { onSave(current, new, confirm) },
            isLoading = state.isLoading
        )
    }
}