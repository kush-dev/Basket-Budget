package com.example.grocerybudget.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import com.example.grocerybudget.ui.shop.ShopScreen
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.example.grocerybudget.ui.history.HistoryScreen
import com.example.grocerybudget.ui.list.ListScreen
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.grocerybudget.data.User
import com.example.grocerybudget.navigation.MainDestination
import com.example.grocerybudget.ui.components.UserAvatar
import com.example.grocerybudget.ui.screens.DashboardScreen
import com.example.grocerybudget.ui.screens.PlaceholderScreen
import com.example.grocerybudget.ui.screens.ProfileScreen
import com.example.grocerybudget.ui.theme.Green700
import com.example.grocerybudget.ui.theme.Green800
import com.example.grocerybudget.viewmodel.MainViewModel
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScaffold(
    onLogout: () -> Unit,
    viewModel: MainViewModel = viewModel()
) {
    val user by viewModel.user.collectAsState()
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    var showLogoutDialog by remember { mutableStateOf(false) }
    var openTripId by remember { mutableStateOf<Long?>(null) }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val current = MainDestination.entries.firstOrNull { it.route == currentRoute }
        ?: MainDestination.DASHBOARD

    fun navigateTo(destination: MainDestination) {
        scope.launch { drawerState.close() }
        navController.navigate(destination.route) {
            popUpTo(MainDestination.DASHBOARD.route)
            launchSingleTop = true
        }
    }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(windowInsets = WindowInsets(0, 0, 0, 0)) {
                DrawerHeader(user = user, onClick = { navigateTo(MainDestination.PROFILE) })
                Spacer(Modifier.padding(top = 8.dp))

                MainDestination.entries.forEach { destination ->
                    NavigationDrawerItem(
                        label = { Text(destination.label) },
                        icon = { Icon(destination.icon, contentDescription = null) },
                        selected = destination == current,
                        onClick = { navigateTo(destination) },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp))

                NavigationDrawerItem(
                    label = { Text("Log out") },
                    icon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                    selected = false,
                    onClick = {
                        scope.launch { drawerState.close() }
                        showLogoutDialog = true
                    },
                    modifier = Modifier
                        .padding(NavigationDrawerItemDefaults.ItemPadding)
                        .navigationBarsPadding()
                )
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (current == MainDestination.DASHBOARD) "TrolleyCap" else current.label,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Filled.Menu, contentDescription = "Open menu")
                        }
                    },
                    actions = {
                        UserAvatar(
                            name = user?.fullName.orEmpty(),
                            size = 36.dp,
                            onClick = { navigateTo(MainDestination.PROFILE) }
                        )
                        Spacer(Modifier.width(12.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    )
                )
            }
        ) { padding ->
            NavHost(
                navController = navController,
                startDestination = MainDestination.DASHBOARD.route,
                modifier = Modifier.padding(padding),
                enterTransition = { fadeIn(tween(250)) },
                exitTransition = { fadeOut(tween(250)) },
                popEnterTransition = { fadeIn(tween(250)) },
                popExitTransition = { fadeOut(tween(250)) }
            ) {
                composable(MainDestination.DASHBOARD.route) {
                    DashboardScreen(
                        userName = user?.fullName.orEmpty(),
                        onOpenList = { navigateTo(MainDestination.LIST) },
                        onOpenShop = { navigateTo(MainDestination.SHOP) },
                        onOpenHistory = { navigateTo(MainDestination.HISTORY) },
                        onOpenTrip = { tripId ->
                            openTripId = tripId
                            navigateTo(MainDestination.HISTORY)
                        }
                    )
                }
                composable(MainDestination.LIST.route) {
                    ListScreen(onStartShopping = { navigateTo(MainDestination.SHOP) })
                }

                composable(MainDestination.SHOP.route) {
                    ShopScreen()
                }

                composable(MainDestination.HISTORY.route) {
                    HistoryScreen(
                        onOpenList = { navigateTo(MainDestination.LIST) },
                        initialTripId = openTripId,
                        onInitialTripShown = { openTripId = null }
                    )
                }

                composable(MainDestination.PROFILE.route) {
                    ProfileScreen(
                        user = user,
                        onOpenHistory = { navigateTo(MainDestination.HISTORY) }
                    )
                }
            }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Log out?") },
            text = { Text("You'll need to log in again to access your lists.") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    viewModel.logout(onLogout)
                }) { Text("Log out") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun DrawerHeader(user: User?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Green700, Green800)))
            .clickable(onClick = onClick)
            .statusBarsPadding()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        UserAvatar(
            name = user?.fullName.orEmpty(),
            size = 64.dp,
            container = Color.White.copy(alpha = 0.2f),
            content = Color.White
        )
        Column {
            Text(
                text = user?.fullName.orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = user?.email.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )
        }
    }
}