package com.example.grocerybudget.ui.list

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.domain.BasketCalculator
import com.example.grocerybudget.domain.Money
import com.example.grocerybudget.ui.theme.OverBudgetRed
import com.example.grocerybudget.viewmodel.ItemDraft
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListItemSheet(
    item: TripItem,
    onSave: (ItemDraft) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    var name by rememberSaveable { mutableStateOf(item.name) }
    var byWeight by rememberSaveable { mutableStateOf(item.byWeight) }
    var quantity by rememberSaveable { mutableStateOf(item.quantity) }
    var weightText by rememberSaveable {
        mutableStateOf(
            if (item.byWeight && item.weightGrams > 0) Money.gramsToKgInput(item.weightGrams) else ""
        )
    }
    var priceText by rememberSaveable {
        mutableStateOf(item.estimateCents?.let { Money.toInput(it) } ?: "")
    }
    var nameError by remember { mutableStateOf(false) }

    val price = Money.parseCents(priceText)
    val grams = if (byWeight) Money.parseGrams(weightText) else null
    val preview = BasketCalculator.lineTotal(
        TripItem(tripId = 0, name = "", byWeight = byWeight, quantity = quantity, weightGrams = grams ?: 0),
        price
    )
    val canSave = !byWeight || grams != null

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
            Text("Edit list item", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            if (item.inBasket) {
                Text(
                    "This item is already in your basket. Changing the quantity or weight here also changes your basket total. Edit its confirmed price in Shop.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it; nameError = false },
                label = { Text("Item name") },
                isError = nameError,
                supportingText = if (nameError) {
                    { Text("Give the item a name") }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !byWeight,
                    onClick = { byWeight = false },
                    label = { Text("By the item") }
                )
                FilterChip(
                    selected = byWeight,
                    onClick = {
                        byWeight = true
                        if (weightText.isBlank()) weightText = "1"
                    },
                    label = { Text("Per kg") }
                )
            }

            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it },
                label = { Text(if (byWeight) "Estimated price per kg (optional)" else "Estimated price each (optional)") },
                prefix = { Text(Money.SYMBOL) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (byWeight) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Weight") },
                    suffix = { Text("kg") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Quantity", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.border(
                            1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)
                        ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { if (quantity > 1) quantity-- }, enabled = quantity > 1) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
                        }
                        Text(
                            text = quantity.toString(),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(44.dp)
                        )
                        IconButton(onClick = { if (quantity < 99) quantity++ }) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Estimated line")
                Text(
                    text = preview?.let { Money.format(it) } ?: "No estimate",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (preview != null) 22.sp else 14.sp,
                    color = if (preview != null) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                    } else {
                        onSave(
                            ItemDraft(
                                name = name.trim(),
                                byWeight = byWeight,
                                quantity = quantity,
                                weightGrams = if (byWeight) grams ?: 0 else 0,
                                priceCents = price,
                                onSpecial = item.onSpecial
                            )
                        )
                        close()
                    }
                },
                enabled = canSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Save changes", style = MaterialTheme.typography.titleMedium) }

            TextButton(
                onClick = { onDelete(); close() },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Delete from list", color = OverBudgetRed) }
        }
    }
}