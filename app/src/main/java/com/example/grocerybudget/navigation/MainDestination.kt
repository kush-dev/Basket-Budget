package com.example.grocerybudget.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.ui.graphics.vector.ImageVector

enum class MainDestination(val route: String, val label: String, val icon: ImageVector) {
    DASHBOARD("dashboard", "Dashboard", Icons.Filled.Dashboard),
    LIST("list", "My List", Icons.Filled.Checklist),
    SHOP("shop", "Shop", Icons.Filled.ShoppingCart),
    HISTORY("history", "History", Icons.Filled.History),
    PROFILE("profile", "Profile", Icons.Filled.Person)
}