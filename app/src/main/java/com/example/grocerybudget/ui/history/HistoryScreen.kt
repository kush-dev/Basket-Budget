package com.example.grocerybudget.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.domain.BasketCalculator
import com.example.grocerybudget.domain.Money
import com.example.grocerybudget.ui.theme.OverBudgetRed
import com.example.grocerybudget.ui.theme.WarningAmber
import com.example.grocerybudget.viewmodel.HistoryEntry
import com.example.grocerybudget.viewmodel.HistoryViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import androidx.compose.material.icons.filled.Delete


private fun dateLabel(millis: Long): String =
    SimpleDateFormat("EEE d MMM yyyy", Locale.getDefault()).format(Date(millis))

private fun tripDate(entry: HistoryEntry): Long = entry.trip.finishedAt ?: entry.trip.startedAt

@Composable
fun HistoryScreen(
    onOpenList: () -> Unit,
    initialTripId: Long? = null,
    onInitialTripShown: () -> Unit = {},
    viewModel: HistoryViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingReuse by remember { mutableStateOf<HistoryEntry?>(null) }
    var pendingDelete by remember { mutableStateOf<HistoryEntry?>(null) }
    val selected = state.entries.firstOrNull { it.trip.id == selectedId }

    // Opened from the dashboard: jump straight to that trip's receipt.
    LaunchedEffect(initialTripId) {
        if (initialTripId != null) {
            selectedId = initialTripId
            onInitialTripShown()
        }
    }

    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }

        state.entries.isEmpty() -> EmptyHistory(onOpenList)

        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(Modifier.padding(bottom = 6.dp)) {
                    Text(
                        "Recent trips",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "Saved on this device. Tap a trip to see its receipt.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(state.entries, key = { it.trip.id }) { entry ->
                TripRow(
                    entry = entry,
                    onClick = { selectedId = entry.trip.id },
                    onDelete = { pendingDelete = entry }
                )
            }
        }
    }

    if (selected != null) {
        TripReceiptSheet(
            entry = selected,
            onReuse = {
                if (state.hasActiveTrip) pendingReuse = selected
                else viewModel.reuseTrip(selected, onOpenList)
            },
            onDismiss = { selectedId = null },
            onDelete = { pendingDelete = selected },
        )
    }

    pendingReuse?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingReuse = null },
            title = { Text("Replace your current list?") },
            text = {
                Text("You have a trip in progress. Starting a new list from this trip will discard it.")
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingReuse = null
                    viewModel.reuseTrip(entry, onOpenList)
                }) { Text("Replace") }
            },
            dismissButton = {
                TextButton(onClick = { pendingReuse = null }) { Text("Cancel") }
            }
        )
    }

    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete this trip?") },
            text = {
                Text(
                    "${entry.trip.store.ifBlank { "Shopping trip" }} · ${Money.format(entry.summary.totalCents)} will be removed from your history. This can't be undone."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    if (selectedId == entry.trip.id) selectedId = null
                    viewModel.deleteTrip(entry)
                }) { Text("Delete", color = OverBudgetRed) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun EmptyHistory(onOpenList: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Icon(
            imageVector = Icons.Filled.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
        Text("No trips yet", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            text = "When you finish a shop it will be saved here, with its receipt. Plan a list, record your prices in Shop, then tap Finish shop.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Button(onClick = onOpenList) { Text("Plan a list") }
    }
}

@Composable
internal fun TripRow(
    entry: HistoryEntry,
    onClick: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val summary = entry.summary
    val variance = summary.remainingCents

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(
                    start = 16.dp,
                    top = 12.dp,
                    bottom = 12.dp,
                    end = if (onDelete == null) 16.dp else 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    entry.trip.store.ifBlank { "Shopping trip" },
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${dateLabel(tripDate(entry))} · ${summary.basketCount} item${if (summary.basketCount == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    Money.format(summary.totalCents),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = if (variance >= 0) "${Money.format(variance)} under"
                    else "${Money.format(-variance)} over",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (variance >= 0) MaterialTheme.colorScheme.primary else OverBudgetRed
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Delete trip",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Receipt
// ---------------------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripReceiptSheet(
    entry: HistoryEntry,
    onReuse: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    fun close() {
        scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
    }

    val summary = entry.summary
    val variance = summary.remainingCents
    val varianceColor = if (variance >= 0) MaterialTheme.colorScheme.primary else OverBudgetRed

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    entry.trip.store.ifBlank { "Shopping trip" },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    dateLabel(tripDate(entry)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                TextButton(
                    onClick = { close(); onDelete() },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Delete this trip", color = OverBudgetRed) }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Budget", Money.format(summary.budgetCents), Modifier.weight(1f))
                StatCard("Recorded total", Money.format(summary.totalCents), Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard(
                    label = if (variance >= 0) "Under budget by" else "Over budget by",
                    value = Money.format(abs(variance)),
                    modifier = Modifier.weight(1f),
                    valueColor = varianceColor
                )
                StatCard(
                    label = "Items · missing prices",
                    value = "${summary.basketCount} · ${summary.missingPriceCount}",
                    modifier = Modifier.weight(1f)
                )
            }

            // Receipt
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    entry.boughtItems.forEach { item ->
                        val line = BasketCalculator.lineTotal(item, item.priceCents)
                        ReceiptLine(
                            name = item.name,
                            amount = line?.let { Money.format(it) } ?: "no price",
                            muted = line == null
                        )
                        receiptDetail(item)?.let { ReceiptDetail(it) }
                    }

                    DashedLine(MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "RECORDED TOTAL",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            Money.format(summary.totalCents),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }

            if (summary.missingPriceCount > 0) {
                Text(
                    "${summary.missingPriceCount} item${if (summary.missingPriceCount > 1) "s were" else " was"} bought without a recorded price, so the real total will be higher.",
                    style = MaterialTheme.typography.bodySmall,
                    color = WarningAmber
                )
            }
            if (entry.leftOnList.isNotEmpty()) {
                Text(
                    "Left on the list: ${entry.leftOnList.joinToString(", ") { it.name }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = { onReuse(); close() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Start a new list from this trip", style = MaterialTheme.typography.titleMedium) }

            OutlinedButton(
                onClick = { close() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Close") }
        }
    }
}

private fun receiptDetail(item: TripItem): String? {
    val price = item.priceCents ?: return null
    return when {
        item.byWeight -> "${Money.formatKg(item.weightGrams)} @ ${Money.format(price)}/kg"
        item.quantity > 1 -> "${item.quantity} @ ${Money.format(price)}"
        else -> null
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = valueColor
            )
        }
    }
}

@Composable
private fun ReceiptLine(name: String, amount: String, muted: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = name,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = amount,
            fontFamily = FontFamily.Monospace,
            fontSize = 13.sp,
            color = if (muted) WarningAmber else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ReceiptDetail(text: String) {
    Text(
        text = text,
        fontFamily = FontFamily.Monospace,
        fontSize = 12.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 10.dp)
    )
}

@Composable
private fun DashedLine(color: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .padding(vertical = 4.dp)
    ) {
        drawLine(
            color = color,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
        )
    }
}