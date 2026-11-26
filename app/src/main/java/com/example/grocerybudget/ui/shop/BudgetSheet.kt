package com.example.grocerybudget.ui.shop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.grocerybudget.domain.Money
import com.example.grocerybudget.ui.theme.OverBudgetRed
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BudgetSheet(
    budgetCents: Long,
    store: String,
    alertPercent: Int,
    onSave: (budgetCents: Long, store: String, alertPercent: Int) -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    var budgetText by rememberSaveable { mutableStateOf(Money.toInput(budgetCents)) }
    var storeText by rememberSaveable { mutableStateOf(store) }
    var percent by rememberSaveable { mutableStateOf(alertPercent) }
    var error by remember { mutableStateOf<String?>(null) }
    val parsed = Money.parseCents(budgetText)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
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
            Text("Trip budget", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            OutlinedTextField(
                value = budgetText,
                onValueChange = { budgetText = it; error = null },
                label = { Text("Spending limit for this shop") },
                prefix = { Text(Money.SYMBOL) },
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(5_000L, 10_000L, 12_000L, 15_000L, 20_000L).forEach { amount ->
                    FilterChip(
                        selected = parsed == amount,
                        onClick = { budgetText = Money.toInput(amount); error = null },
                        label = { Text(Money.format(amount)) }
                    )
                }
            }

            OutlinedTextField(
                value = storeText,
                onValueChange = { storeText = it },
                label = { Text("Store (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Column {
                Text(
                    "Warn me at $percent% of budget",
                    style = MaterialTheme.typography.titleSmall
                )
                Slider(
                    value = percent.toFloat(),
                    onValueChange = { percent = (it / 5).roundToInt() * 5 },
                    valueRange = 50f..100f,
                    steps = 9
                )
                Text(
                    "Your phone vibrates and the panel turns amber when you reach this level.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = {
                    if (parsed == null) {
                        error = "Enter a budget greater than 0"
                    } else {
                        onSave(parsed, storeText, percent)
                        close()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save budget", style = MaterialTheme.typography.titleMedium) }

            TextButton(
                onClick = { close(); onDiscard() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Discard this trip", color = OverBudgetRed) }
        }
    }
}