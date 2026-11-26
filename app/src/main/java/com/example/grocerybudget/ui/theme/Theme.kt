package com.example.grocerybudget.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Green700,
    onPrimary = Color.White,
    primaryContainer = Green100,
    onPrimaryContainer = Green800,
    background = Surface50,
    onBackground = Ink900,
    surface = Color.White,
    onSurface = Ink900,
    error = OverBudgetRed
)

private val DarkColors = darkColorScheme(
    primary = Green200,
    onPrimary = Green800,
    primaryContainer = Green800,
    onPrimaryContainer = Green100,
    background = Color(0xFF0F1512),
    onBackground = Color(0xFFE3EAE6),
    surface = Color(0xFF16201B),
    onSurface = Color(0xFFE3EAE6),
    error = Color(0xFFFF8A80)
)

@Composable
fun GroceryBudgetTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content
    )
}