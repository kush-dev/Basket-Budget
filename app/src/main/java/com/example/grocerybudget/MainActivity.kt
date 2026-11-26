package com.example.grocerybudget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.grocerybudget.navigation.AppNavHost
import com.example.grocerybudget.ui.theme.GroceryBudgetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GroceryBudgetTheme {
                AppNavHost()
            }
        }
    }
}