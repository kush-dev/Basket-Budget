package com.example.grocerybudget.ui.list

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grocerybudget.data.ProductMemory
import com.example.grocerybudget.data.Trip
import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.domain.BasketCalculator
import com.example.grocerybudget.domain.Money
import com.example.grocerybudget.domain.ProductKeys
import com.example.grocerybudget.domain.Suggestions
import com.example.grocerybudget.ui.components.TillPanel
import com.example.grocerybudget.ui.components.TillPill
import com.example.grocerybudget.ui.shop.BudgetSheet
import com.example.grocerybudget.ui.shop.StartTripView
import com.example.grocerybudget.ui.theme.LedWarn
import com.example.grocerybudget.ui.theme.OverBudgetRed
import com.example.grocerybudget.ui.theme.TillDim
import com.example.grocerybudget.ui.theme.TillInk
import com.example.grocerybudget.util.DateLabels
import com.example.grocerybudget.viewmodel.ItemDraft
import com.example.grocerybudget.viewmodel.ShopViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@Composable
fun ListScreen(
    onStartShopping: () -> Unit,
    viewModel: ShopViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val memory by viewModel.memory.collectAsState()
    val trip = state.trip

    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        trip == null -> StartTripView(onStart = viewModel::startTrip)

        else -> ActiveList(trip, state.items, memory, onStartShopping, viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ActiveList(
    trip: Trip,
    items: List<TripItem>,
    memory: List<ProductMemory>,
    onStartShopping: () -> Unit,
    viewModel: ShopViewModel
) {
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    val plan = remember(items, trip.budgetCents, trip.alertPercent) {
        BasketCalculator.planSummary(items, trip.budgetCents, trip.alertPercent)
    }
    val suggestions = remember(memory) { Suggestions.build(memory) }
    val memoryByKey = remember(memory) { memory.associateBy { it.nameKey } }

    var name by rememberSaveable { mutableStateOf("") }
    var estimate by rememberSaveable { mutableStateOf("") }
    var nameError by remember { mutableStateOf(false) }
    var estimateError by remember { mutableStateOf(false) }
    var highlightId by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<TripItem?>(null) }
    var showBudget by remember { mutableStateOf(false) }
    var showDiscard by remember { mutableStateOf(false) }

    // Called once an item has been saved: highlight it, tell the user, show it.
    fun onAdded(label: String, id: Long) {
        highlightId = id
        scope.launch {
            delay(4_000)
            if (highlightId == id) highlightId = null
        }
        scope.launch { snackbar.showSnackbar("$label added to your list") }
    }

    fun addTyped() {
        val trimmed = name.trim()
        val cents = Money.parseCents(estimate)
        nameError = trimmed.isEmpty()
        estimateError = estimate.isNotBlank() && cents == null
        if (nameError || estimateError) return

        // If the estimate is the remembered price, keep the remembered unit (item or per kg).
        val remembered = memoryByKey[ProductKeys.of(trimmed)]
        val byWeight = remembered != null && remembered.byWeight && cents == remembered.priceCents

        viewModel.addListItem(
            ItemDraft(
                name = trimmed,
                byWeight = byWeight,
                quantity = 1,
                weightGrams = if (byWeight) 1000 else 0,
                priceCents = cents,
                onSpecial = false
            )
        ) { id -> onAdded(trimmed, id) }
        name = ""
        estimate = ""
    }

    // Scroll to the new item once it shows up in the list.
    LaunchedEffect(highlightId, items.size) {
        val id = highlightId ?: return@LaunchedEffect
        val index = items.indexOfFirst { it.id == id }
        if (index >= 0) listState.animateScrollToItem(index + 1) // +1 = the add-item header
    }

    val animatedEstimate by animateFloatAsState(
        targetValue = plan.estimateCents.toFloat(),
        animationSpec = tween(500),
        label = "estimate"
    )
    val overBy = plan.estimateCents - plan.budgetCents

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {

            // ---- Pinned budget counter ----
            TillPanel(
                label = "Estimated list cost",
                amount = Money.format(animatedEstimate.roundToLong()),
                statusText = if (overBy > 0) "Estimate is ${Money.format(overBy)} over budget"
                else "${Money.format(-overBy)} headroom against budget",
                status = plan.status,
                progress = plan.percentUsed,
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
                    Text(
                        text = "${plan.plannedCount - plan.unestimatedCount} of ${plan.plannedCount} items estimated",
                        color = TillDim,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    if (plan.unestimatedCount > 0) {
                        TillPill("${plan.unestimatedCount} no estimate", LedWarn)
                    }
                }
            )

            // ---- Add form + list ----
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it; nameError = false },
                                label = { Text("Add an item") },
                                isError = nameError,
                                supportingText = if (nameError) {
                                    { Text("Give the item a name") }
                                } else null,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Next
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = estimate,
                                onValueChange = { estimate = it; estimateError = false },
                                label = { Text("Est.") },
                                prefix = { Text(Money.SYMBOL) },
                                isError = estimateError,
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Decimal,
                                    imeAction = ImeAction.Done
                                ),
                                keyboardActions = KeyboardActions(onDone = { addTyped() }),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.width(112.dp)
                            )
                        }

                        // Last paid price for the item being typed
                        val remembered = if (estimate.isBlank()) memoryByKey[ProductKeys.of(name)] else null
                        if (remembered != null) {
                            AssistChip(
                                onClick = { estimate = Money.toInput(remembered.priceCents) },
                                label = {
                                    Text(
                                        "Last paid ${Money.format(remembered.priceCents)}" +
                                                (if (remembered.byWeight) "/kg" else "") +
                                                " · ${DateLabels.short(remembered.lastPaidAt)} · tap to use"
                                    )
                                }
                            )
                        }

                        Button(
                            onClick = { addTyped() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Add to list", style = MaterialTheme.typography.titleMedium) }

                        Text(
                            "The estimate is optional. Leave it blank and the price you last paid is used when known. It never counts toward your basket total.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        val visibleSuggestions = suggestions.filter { suggestion ->
                            items.none { it.name.equals(suggestion.name, ignoreCase = true) }
                        }
                        if (visibleSuggestions.isNotEmpty()) {
                            Text(
                                "Suggestions",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (visibleSuggestions.any { it.memoryId != null }) {
                                Text(
                                    "Items you add as unplanned appear here too. Tap × to remove one.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                visibleSuggestions.forEach { suggestion ->
                                    SuggestionPill(
                                        label = "${suggestion.name} · ${Money.format(suggestion.priceCents)}" +
                                                if (suggestion.byWeight) "/kg" else "",
                                        onAdd = {
                                            viewModel.addListItem(
                                                ItemDraft(
                                                    name = suggestion.name,
                                                    byWeight = suggestion.byWeight,
                                                    quantity = 1,
                                                    weightGrams = if (suggestion.byWeight) suggestion.defaultWeightGrams else 0,
                                                    priceCents = suggestion.priceCents,
                                                    onSpecial = false
                                                )
                                            ) { id -> onAdded(suggestion.name, id) }
                                        },
                                        onRemove = suggestion.memoryId?.let { id ->
                                            { viewModel.hideSuggestion(id) }
                                        }
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            Text(
                                "This trip's list",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${items.size} item${if (items.size == 1) "" else "s"}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (items.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                        ) {
                            Text(
                                text = "Your list is empty. Add your first item above, tap a suggestion, or reuse a past trip from History.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp)
                            )
                        }
                    }
                } else {
                    itemsIndexed(items, key = { _, item -> item.id }) { index, item ->
                        val remembered = memoryByKey[ProductKeys.of(item.name)]
                        val lastPaid = remembered
                            ?.takeIf { it.priceCents == item.estimateCents }
                            ?.let { DateLabels.short(it.lastPaidAt) }

                        ListItemRow(
                            item = item,
                            lastPaid = lastPaid,
                            canMoveUp = index > 0,
                            canMoveDown = index < items.lastIndex,
                            highlighted = item.id == highlightId,
                            onEdit = { editing = item },
                            onMoveUp = { viewModel.moveItem(item.id, up = true) },
                            onMoveDown = { viewModel.moveItem(item.id, up = false) }
                        )
                    }
                }
            }

            // ---- Bottom action ----
            Surface(tonalElevation = 3.dp, shadowElevation = 6.dp) {
                Button(
                    onClick = onStartShopping,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        if (items.any { it.inBasket }) "Back to shopping" else "Start shopping",
                        style = MaterialTheme.typography.titleMedium
                    )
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

    editing?.let { item ->
        ListItemSheet(
            item = item,
            onSave = { draft -> viewModel.saveListItem(item, draft) },
            onDelete = {
                viewModel.deleteItem(item)
                scope.launch {
                    val result = snackbar.showSnackbar(
                        message = "${item.name} deleted",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) viewModel.restoreItem(item)
                }
            },
            onDismiss = { editing = null }
        )
    }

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

private fun listMeta(item: TripItem): String {
    val qty = if (item.byWeight) Money.formatKg(item.weightGrams) else "×${item.quantity}"
    val estimate = item.estimateCents
    val est = if (estimate == null) "no estimate"
    else "est. ${Money.format(estimate)}${if (item.byWeight) "/kg" else ""}"
    return "$qty · $est"
}

/** Suggestion chip. Items the shopper added themselves also get a small × to remove them. */
@Composable
private fun SuggestionPill(label: String, onAdd: () -> Unit, onRemove: (() -> Unit)?) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier
                    .clickable(onClick = onAdd)
                    .padding(
                        start = 12.dp,
                        top = 8.dp,
                        bottom = 8.dp,
                        end = if (onRemove == null) 12.dp else 4.dp
                    )
            )
            if (onRemove != null) {
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove from suggestions",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ListItemRow(
    item: TripItem,
    lastPaid: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    highlighted: Boolean,
    onEdit: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    val container by animateColorAsState(
        targetValue = if (highlighted) primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(400),
        label = "rowHighlight"
    )
    val line = BasketCalculator.lineTotal(item, item.estimateCents)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = container,
        tonalElevation = 1.dp,
        border = BorderStroke(
            1.dp,
            if (highlighted) primary.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 6.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column {
                MoveButton(Icons.Filled.KeyboardArrowUp, "Move ${item.name} up", canMoveUp, onMoveUp)
                MoveButton(Icons.Filled.KeyboardArrowDown, "Move ${item.name} down", canMoveDown, onMoveDown)
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onEdit)
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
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
                    Text(
                        listMeta(item),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                    if (highlighted) Tag("Just added", primary)
                    if (lastPaid != null) Tag("Last paid · $lastPaid", MaterialTheme.colorScheme.onSurfaceVariant)
                    if (!item.planned) Tag("Unplanned", MaterialTheme.colorScheme.onSurfaceVariant)
                    if (item.inBasket) Tag("In basket", primary)
                }
            }

            Text(
                text = line?.let { Money.format(it) } ?: "no estimate",
                fontFamily = FontFamily.Monospace,
                fontWeight = if (line != null) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = if (line != null) 15.sp else 12.sp,
                color = if (line != null) MaterialTheme.colorScheme.onSurface
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MoveButton(icon: ImageVector, description: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(30.dp)) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(20.dp))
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