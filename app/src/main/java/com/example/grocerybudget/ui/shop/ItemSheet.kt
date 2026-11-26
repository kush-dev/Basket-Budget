package com.example.grocerybudget.ui.shop

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.grocerybudget.data.SampleProducts
import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.domain.BasketCalculator
import com.example.grocerybudget.domain.Money
import com.example.grocerybudget.ui.theme.OverBudgetRed
import com.example.grocerybudget.ui.theme.WarningAmber
import com.example.grocerybudget.viewmodel.ItemDraft
import kotlinx.coroutines.launch
import com.example.grocerybudget.data.ProductMemory
import com.example.grocerybudget.domain.ProductKeys
import com.example.grocerybudget.domain.SuggestedProduct
import com.example.grocerybudget.util.DateLabels

sealed interface ItemSheetMode {
    data object NewListItem : ItemSheetMode
    data object NewUnplanned : ItemSheetMode
    data class AddToBasket(val item: TripItem) : ItemSheetMode
    data class EditBasket(val item: TripItem) : ItemSheetMode
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ItemSheet(
    mode: ItemSheetMode,
    memory: List<ProductMemory> = emptyList(),
    suggestions: List<SuggestedProduct> = emptyList(),
    onDismiss: () -> Unit,
    onSubmit: (ItemDraft) -> Unit,
    onSubmitWithoutPrice: (ItemDraft) -> Unit,
    onMoveBack: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    val existing: TripItem? = when (mode) {
        is ItemSheetMode.AddToBasket -> mode.item
        is ItemSheetMode.EditBasket -> mode.item
        else -> null
    }
    val isListMode = mode is ItemSheetMode.NewListItem
    val isNew = existing == null
    val isEdit = mode is ItemSheetMode.EditBasket

    val initialPrice: Long? = when (mode) {
        is ItemSheetMode.AddToBasket -> mode.item.priceCents
            ?: mode.item.estimateCents
            ?: memory.firstOrNull { it.nameKey == ProductKeys.of(mode.item.name) }?.priceCents
        is ItemSheetMode.EditBasket -> mode.item.priceCents
        else -> null
    }

    var name by rememberSaveable { mutableStateOf(existing?.name ?: "") }
    var byWeight by rememberSaveable { mutableStateOf(existing?.byWeight ?: false) }
    var quantity by rememberSaveable { mutableStateOf(existing?.quantity ?: 1) }
    var weightText by rememberSaveable {
        mutableStateOf(
            existing?.takeIf { it.byWeight && it.weightGrams > 0 }
                ?.let { Money.gramsToKgInput(it.weightGrams) } ?: ""
        )
    }
    var priceText by rememberSaveable { mutableStateOf(initialPrice?.let { Money.toInput(it) } ?: "") }
    var special by rememberSaveable { mutableStateOf(existing?.onSpecial ?: false) }
    var nameError by remember { mutableStateOf(false) }

    val priceCents = Money.parseCents(priceText)
    val grams = if (byWeight) Money.parseGrams(weightText) else null
    val previewItem = TripItem(
        tripId = 0, name = "", byWeight = byWeight, quantity = quantity, weightGrams = grams ?: 0
    )
    val line = BasketCalculator.lineTotal(previewItem, priceCents)

    fun buildDraft() = ItemDraft(
        name = name.trim(),
        byWeight = byWeight,
        quantity = quantity,
        weightGrams = if (byWeight) (grams ?: if (isListMode) 1000 else 0) else 0,
        priceCents = priceCents,
        onSpecial = special
    )

    val weightOk = !byWeight || grams != null || isListMode
    val priceOk = isListMode || isEdit || priceCents != null
    val canSubmit = weightOk && priceOk

    val title = when (mode) {
        ItemSheetMode.NewListItem -> "Add to your list"
        ItemSheetMode.NewUnplanned -> "Add an unplanned item"
        is ItemSheetMode.AddToBasket -> "Add to basket"
        is ItemSheetMode.EditBasket -> "Edit basket item"
    }
    val primaryLabel = when {
        isListMode -> "Add to list"
        isEdit -> "Save changes"
        line != null -> "Add to basket · ${Money.format(line)}"
        else -> "Add to basket"
    }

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
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            if (isNew) {
                Text(
                    "Quick add",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    suggestions.forEach { product ->
                        AssistChip(
                            onClick = {
                                name = product.name
                                byWeight = product.byWeight
                                quantity = 1
                                priceText = Money.toInput(product.priceCents)
                                weightText = if (product.byWeight)
                                    Money.gramsToKgInput(product.defaultWeightGrams) else ""
                                nameError = false
                            },
                            label = {
                                Text(
                                    "${product.name} · ${Money.format(product.priceCents)}" +
                                            if (product.byWeight) "/kg" else ""
                                )
                            }
                        )
                    }
                }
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
                label = {
                    Text(
                        if (isListMode) "Estimated price (optional)"
                        else if (byWeight) "Price per kg" else "Price each"
                    )
                },
                prefix = { Text(Money.SYMBOL) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            val lastPaid = memory.firstOrNull { it.nameKey == ProductKeys.of(name) }
            if (lastPaid != null) {
                AssistChip(
                    onClick = {
                        priceText = Money.toInput(lastPaid.priceCents)
                        byWeight = lastPaid.byWeight
                        if (lastPaid.byWeight && weightText.isBlank()) weightText = "1"
                    },
                    label = {
                        Text(
                            "Last paid ${Money.format(lastPaid.priceCents)}" +
                                    (if (lastPaid.byWeight) "/kg" else "") +
                                    " · ${DateLabels.short(lastPaid.lastPaidAt)}"
                        )
                    }
                )
            }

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

            if (!isListMode) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = special, onCheckedChange = { special = it })
                    Column {
                        Text("Bought on special or discounted")
                        Text(
                            "Enter the price you'll actually pay.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Live line-total preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isListMode) "Estimated line" else "Line total")
                if (line != null) {
                    Text(
                        Money.format(line),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                } else {
                    Text(
                        text = when {
                            byWeight && grams == null && !isListMode -> "Enter the weight"
                            isListMode -> "No estimate"
                            else -> "Price missing, not counted"
                        },
                        color = WarningAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Button(
                onClick = {
                    if (name.isBlank()) {
                        nameError = true
                    } else {
                        onSubmit(buildDraft())
                        close()
                    }
                },
                enabled = canSubmit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text(primaryLabel, style = MaterialTheme.typography.titleMedium) }

            if (!isListMode && !isEdit) {
                OutlinedButton(
                    onClick = {
                        if (name.isBlank()) {
                            nameError = true
                        } else {
                            onSubmitWithoutPrice(buildDraft())
                            close()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text("Price unclear, add without price") }
            }

            if (isEdit) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onMoveBack(); close() },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Move back to list") }
                    TextButton(
                        onClick = { onDelete(); close() },
                        modifier = Modifier.height(50.dp)
                    ) { Text("Delete", color = OverBudgetRed) }
                }
            }

            if (mode is ItemSheetMode.AddToBasket) {
                TextButton(
                    onClick = { onDelete(); close() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Remove from list", color = OverBudgetRed) }
            }
        }
    }
}