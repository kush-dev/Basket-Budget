package com.example.grocerybudget.ui.shop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grocerybudget.data.Trip
import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.domain.BasketCalculator
import com.example.grocerybudget.domain.BasketSummary
import com.example.grocerybudget.domain.Money
import com.example.grocerybudget.ui.components.BudgetStatus
import com.example.grocerybudget.ui.components.TillPanel
import com.example.grocerybudget.ui.components.TillPill
import com.example.grocerybudget.ui.theme.LedOk
import com.example.grocerybudget.ui.theme.LedOver
import com.example.grocerybudget.ui.theme.LedWarn
import com.example.grocerybudget.ui.theme.OverBudgetRed
import com.example.grocerybudget.ui.theme.TillDim
import com.example.grocerybudget.ui.theme.TillInk
import com.example.grocerybudget.ui.theme.WarningAmber
import com.example.grocerybudget.util.Haptics
import com.example.grocerybudget.viewmodel.ShopViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.math.roundToLong
import com.example.grocerybudget.domain.Suggestions

@Composable
fun ShopScreen(viewModel: ShopViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()
    val trip = state.trip
    val summary = state.summary

    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        trip == null || summary == null -> StartTripView(onStart = viewModel::startTrip)

        else -> ActiveTripView(trip, summary, state.items, viewModel)
    }
}

// ---------------------------------------------------------------------------
// Start a trip
// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun StartTripView(onStart: (budgetCents: Long, store: String, useSuggested: Boolean) -> Unit) {
    var budgetText by rememberSaveable { mutableStateOf("") }
    var store by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val budget = Money.parseCents(budgetText)

    fun start(useSuggested: Boolean) {
        val cents = Money.parseCents(budgetText)
        if (cents == null) {
            error = "Enter a budget greater than 0"
        } else {
            onStart(cents, store, useSuggested)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TillPanel(
            label = "New trip",
            amount = Money.format(budget ?: 0L),
            statusText = if (budget == null) "Set your budget to begin" else "Your spending limit",
            status = BudgetStatus.OK,
            progress = 0f
        )

        Text(
            text = "How much do you want to spend?",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = budgetText,
            onValueChange = { budgetText = it; error = null },
            label = { Text("Trip budget") },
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
                    selected = budget == amount,
                    onClick = { budgetText = Money.toInput(amount); error = null },
                    label = { Text(Money.format(amount)) }
                )
            }
        }

        OutlinedTextField(
            value = store,
            onValueChange = { store = it },
            label = { Text("Store (optional)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(4.dp))

        Button(
            onClick = { start(true) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text("Start with a suggested list", style = MaterialTheme.typography.titleMedium) }

        OutlinedButton(
            onClick = { start(false) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text("Start with an empty list", style = MaterialTheme.typography.titleMedium) }

        Text(
            text = "The suggested list has milk, bread, eggs, chicken breast and bananas with estimated prices. Edit or remove anything.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------------------------------------------------------------------------
// Active trip
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActiveTripView(
    trip: Trip,
    summary: BasketSummary,
    items: List<TripItem>,
    viewModel: ShopViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val memory by viewModel.memory.collectAsState()
    val suggestions = remember(memory) { Suggestions.build(memory) }

    var tab by rememberSaveable { mutableStateOf(0) } // 0 = To buy, 1 = In basket
    var sheet by remember { mutableStateOf<ItemSheetMode?>(null) }
    var showBudget by remember { mutableStateOf(false) }
    var showFinish by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }

    val toBuy = items.filter { !it.inBasket }
    val inBasket = items.filter { it.inBasket }.sortedByDescending { it.addedAt }
    val percent = (summary.percentUsed * 100).roundToInt()

    // --- Vibrate + notify when the status gets worse (not on first load) ---
    var lastStatus by remember(trip.id) { mutableStateOf<BudgetStatus?>(null) }
    LaunchedEffect(trip.id, summary.status) {
        val previous = lastStatus
        lastStatus = summary.status
        if (previous != null && summary.status.ordinal > previous.ordinal) {
            when (summary.status) {
                BudgetStatus.WARN -> {
                    Haptics.nearBudget(context)
                    snackbar.showSnackbar("Heads up: you've used $percent% of your budget")
                }

                BudgetStatus.OVER -> {
                    Haptics.overBudget(context)
                    snackbar.showSnackbar("Over budget by ${Money.format(-summary.remainingCents)}")
                }

                BudgetStatus.OK -> Unit
            }
        }
    }

    fun showUndo(message: String, item: TripItem) {
        scope.launch {
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) viewModel.restoreItem(item)
        }
    }

    val onDecrement: (TripItem) -> Unit = { item ->
        if (item.quantity > 1) {
            viewModel.changeQuantity(item.id, -1)
        } else {
            viewModel.moveBackToList(item)
            showUndo("${item.name} moved back to your list", item)
        }
    }

    val animatedTotal by animateFloatAsState(
        targetValue = summary.totalCents.toFloat(),
        animationSpec = tween(500),
        label = "animatedTotal"
    )

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {

            // ---- Pinned trip counter ----
            TillPanel(
                label = "In basket · confirmed",
                amount = Money.format(animatedTotal.roundToLong()),
                statusText = if (summary.remainingCents >= 0) {
                    "${Money.format(summary.remainingCents)} left"
                } else {
                    "${Money.format(-summary.remainingCents)} over budget"
                },
                status = summary.status,
                progress = summary.percentUsed,
                thresholdPercent = trip.alertPercent,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
                headerContent = {
                    Text(
                        text = "Budget ${Money.format(trip.budgetCents)} · Edit",
                        color = TillInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, TillDim.copy(alpha = 0.45f), RoundedCornerShape(50))
                            .clickable { showBudget = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                    Text(
                        text = trip.store.ifBlank { "No store set" },
                        color = TillDim,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                },
                footerContent = {
                    when (summary.status) {
                        BudgetStatus.OK -> TillPill("On track", LedOk)
                        BudgetStatus.WARN -> TillPill("Close to budget", LedWarn)
                        BudgetStatus.OVER -> TillPill("Over budget", LedOver)
                    }
                    Text(
                        text = "$percent% of budget",
                        color = TillDim,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    if (summary.missingPriceCount > 0) {
                        TillPill(
                            "${summary.missingPriceCount} price${if (summary.missingPriceCount > 1) "s" else ""} missing",
                            LedWarn
                        )
                    }
                }
            )

            // ---- Scrollable content ----
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (summary.status == BudgetStatus.OVER) {
                    item {
                        AlertCard(
                            title = "${Money.format(-summary.remainingCents)} over your ${Money.format(summary.budgetCents)} budget",
                            message = "Items past the budget line are highlighted. Remove items or lower quantities to get back under.",
                            accent = OverBudgetRed,
                            icon = Icons.Filled.Warning
                        )
                    }
                } else if (summary.status == BudgetStatus.WARN) {
                    item {
                        AlertCard(
                            title = "You're at $percent% of your budget",
                            message = "${Money.format(summary.remainingCents)} left before you reach ${Money.format(summary.budgetCents)}.",
                            accent = WarningAmber,
                            icon = Icons.Filled.Warning
                        )
                    }
                }

                if (summary.missingPriceCount > 0) {
                    item {
                        AlertCard(
                            title = "${summary.missingPriceCount} item${if (summary.missingPriceCount > 1) "s have" else " has"} no price",
                            message = "Not counted in the total above. Tap the item to add its price.",
                            accent = MaterialTheme.colorScheme.onSurfaceVariant,
                            icon = Icons.Filled.Info
                        )
                    }
                }

                if (summary.restCount > 0) {
                    item { ProjectionCard(summary) }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SegmentButton("To buy · ${toBuy.size}", tab == 0, Modifier.weight(1f)) { tab = 0 }
                        SegmentButton("In basket · ${inBasket.size}", tab == 1, Modifier.weight(1f)) { tab = 1 }
                    }
                }

                if (tab == 0) {
                    if (toBuy.isEmpty()) {
                        item {
                            EmptyCard(
                                "Nothing left to buy",
                                "Everything is in your basket, or your list is empty. Tap “Add to list” to add more."
                            )
                        }
                    } else {
                        items(toBuy, key = { it.id }) { item ->
                            ToBuyRow(item, onPick = { sheet = ItemSheetMode.AddToBasket(item) })
                        }
                    }
                } else {
                    if (inBasket.isEmpty()) {
                        item {
                            EmptyCard(
                                "Your basket is empty",
                                "Add items from the To buy tab, or record something that wasn't on your list."
                            )
                        }
                    } else {
                        items(inBasket, key = { it.id }) { item ->
                            BasketRow(
                                item = item,
                                overBudget = item.id in summary.overBudgetItemIds,
                                onEdit = { sheet = ItemSheetMode.EditBasket(item) },
                                onIncrement = { viewModel.changeQuantity(item.id, 1) },
                                onDecrement = { onDecrement(item) }
                            )
                        }
                    }
                }
            }

            // ---- Bottom actions ----
            Surface(tonalElevation = 3.dp, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            sheet = if (tab == 0) ItemSheetMode.NewListItem else ItemSheetMode.NewUnplanned
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (tab == 0) "Add to list" else "Unplanned item")
                    }
                    Button(
                        onClick = { showFinish = true },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) { Text("Finish shop") }
                }
            }
        }

        SnackbarHost(
            hostState = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 88.dp)
        )
    }

    // ---- Item sheet ----
    sheet?.let { mode ->
        val submit: (com.example.grocerybudget.viewmodel.ItemDraft) -> Unit = { draft ->
            when (mode) {
                ItemSheetMode.NewListItem -> viewModel.addListItem(draft)
                ItemSheetMode.NewUnplanned -> {
                    viewModel.addUnplannedItem(draft)
                    if (draft.priceCents != null) {
                        scope.launch {
                            snackbar.showSnackbar("${draft.name} saved to your suggestions")
                        }
                    }
                }
                is ItemSheetMode.AddToBasket -> viewModel.commitToBasket(mode.item, draft)
                is ItemSheetMode.EditBasket -> viewModel.commitToBasket(mode.item, draft)
            }
        }
        ItemSheet(
            mode = mode,
            memory = memory,
            suggestions = suggestions,
            onDismiss = { sheet = null },
            onSubmit = submit,
            onSubmitWithoutPrice = { submit(it.copy(priceCents = null)) },
            onMoveBack = {
                if (mode is ItemSheetMode.EditBasket) {
                    viewModel.moveBackToList(mode.item)
                    showUndo("${mode.item.name} moved back to your list", mode.item)
                }
            },
            onDelete = {
                val target = when (mode) {
                    is ItemSheetMode.AddToBasket -> mode.item
                    is ItemSheetMode.EditBasket -> mode.item
                    else -> null
                }
                if (target != null) {
                    viewModel.deleteItem(target)
                    showUndo("${target.name} deleted", target)
                }
            }
        )
    }

    // ---- Budget sheet ----
    if (showBudget) {
        BudgetSheet(
            budgetCents = trip.budgetCents,
            store = trip.store,
            alertPercent = trip.alertPercent,
            onSave = { cents, store, alert -> viewModel.updateTripSettings(cents, store, alert) },
            onDiscard = { showDiscard = true },
            onDismiss = { showBudget = false }
        )
    }

    // ---- Finish dialog ----
    if (showFinish) {
        val variance = summary.remainingCents
        AlertDialog(
            onDismissRequest = { showFinish = false },
            title = { Text("Finish this shop?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryLine("Recorded total", Money.format(summary.totalCents))
                    SummaryLine("Budget", Money.format(summary.budgetCents))
                    Text(
                        text = if (variance >= 0) "${Money.format(variance)} under budget"
                        else "${Money.format(-variance)} over budget",
                        color = if (variance >= 0) MaterialTheme.colorScheme.primary else OverBudgetRed,
                        fontWeight = FontWeight.Bold
                    )
                    if (summary.missingPriceCount > 0) {
                        Text(
                            text = "${summary.missingPriceCount} item(s) have no price, so your real total will be higher.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarningAmber
                        )
                    }
                    if (toBuy.isNotEmpty()) {
                        Text(
                            text = "${toBuy.size} item(s) are still on your list.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showFinish = false
                    viewModel.finishTrip()
                }) { Text("Save trip") }
            },
            dismissButton = {
                TextButton(onClick = { showFinish = false }) { Text("Keep shopping") }
            }
        )
    }

    // ---- Discard dialog ----
    if (showDiscard) {
        AlertDialog(
            onDismissRequest = { showDiscard = false },
            title = { Text("Discard this trip?") },
            text = { Text("The list and everything in your basket will be deleted. This can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscard = false
                    viewModel.discardTrip()
                }) { Text("Discard", color = OverBudgetRed) }
            },
            dismissButton = {
                TextButton(onClick = { showDiscard = false }) { Text("Cancel") }
            }
        )
    }
}

// ---------------------------------------------------------------------------
// Pieces
// ---------------------------------------------------------------------------

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun AlertCard(title: String, message: String, accent: Color, icon: ImageVector) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.4f), shape)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.Bold, color = accent)
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ProjectionCard(summary: BasketSummary) {
    val over = summary.projectedCents > summary.budgetCents
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    "Rest of list (${summary.restCount} item${if (summary.restCount > 1) "s" else ""}, estimated)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    Money.format(summary.restEstimateCents),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Projected if you buy it all", fontWeight = FontWeight.SemiBold)
                Text(
                    Money.format(summary.projectedCents),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    color = if (over) OverBudgetRed else MaterialTheme.colorScheme.onSurface
                )
            }
            if (summary.restUnestimatedCount > 0) {
                Text(
                    "${summary.restUnestimatedCount} item(s) have no estimate and aren't included.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (over) {
                Text(
                    "That would be ${Money.format(summary.projectedCents - summary.budgetCents)} over budget.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OverBudgetRed
                )
            }
        }
    }
}

@Composable
private fun SegmentButton(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val container by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        label = "segment"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(11.dp))
            .background(container)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyCard(title: String, message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun listMeta(item: TripItem): String {
    val qty = if (item.byWeight) Money.formatKg(item.weightGrams) else "×${item.quantity}"
    val estimate = item.estimateCents
    val est = if (estimate == null) "no estimate"
    else "est. ${Money.format(estimate)}${if (item.byWeight) "/kg" else ""}"
    return "$qty · $est"
}

@Composable
private fun ToBuyRow(item: TripItem, onPick: () -> Unit) {
    val lineEstimate = BasketCalculator.lineTotal(item, item.estimateCents)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onPick)
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    listMeta(item),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                lineEstimate?.let { Money.format(it) } ?: "—",
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(onClick = onPick, contentPadding = PaddingValues(horizontal = 14.dp)) {
                Text("Add")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BasketRow(
    item: TripItem,
    overBudget: Boolean,
    onEdit: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val price = item.priceCents
    val line = BasketCalculator.lineTotal(item, price)
    val detail = when {
        price == null -> ""
        item.byWeight -> "${Money.formatKg(item.weightGrams)} × ${Money.format(price)}/kg"
        else -> "${item.quantity} × ${Money.format(price)}"
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (overBudget) OverBudgetRed.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surface,
        tonalElevation = if (overBudget) 0.dp else 1.dp,
        border = BorderStroke(
            1.dp,
            if (overBudget) OverBudgetRed.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(start = 16.dp, top = 10.dp, bottom = 10.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    item.name,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (line == null) {
                        Tag(if (item.byWeight && price != null) "Weight missing" else "Price missing", WarningAmber)
                    } else {
                        Text(
                            detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                    if (!item.planned) Tag("Unplanned", MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.onSpecial) Tag("Special", MaterialTheme.colorScheme.primary)
                    if (overBudget) Tag("Over budget", OverBudgetRed)
                }
            }
            if (!item.byWeight) {
                QuantityStepper(item.quantity, onDecrement, onIncrement)
            }
            Text(
                text = line?.let { Money.format(it) } ?: "—",
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                color = if (line == null) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun QuantityStepper(quantity: Int, onDecrement: () -> Unit, onIncrement: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onDecrement, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Remove, contentDescription = "One less", modifier = Modifier.size(18.dp))
        }
        Text(
            text = quantity.toString(),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(24.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        IconButton(onClick = onIncrement, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Filled.Add, contentDescription = "One more", modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Tag(text: String, color: Color) {
    Text(
        text = text.uppercase(),
        color = color,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.5.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    )
}