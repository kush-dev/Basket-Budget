package com.example.grocerybudget.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.grocerybudget.data.Trip
import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.domain.BasketSummary
import com.example.grocerybudget.domain.DashboardStatsCalculator
import com.example.grocerybudget.domain.Money
import com.example.grocerybudget.domain.TripResult
import com.example.grocerybudget.ui.components.BudgetStatus
import com.example.grocerybudget.ui.components.TillPanel
import com.example.grocerybudget.ui.components.TillPill
import com.example.grocerybudget.ui.history.TripRow
import com.example.grocerybudget.ui.theme.LedOk
import com.example.grocerybudget.ui.theme.LedOver
import com.example.grocerybudget.ui.theme.LedWarn
import com.example.grocerybudget.ui.theme.OverBudgetRed
import com.example.grocerybudget.ui.theme.TillDim
import com.example.grocerybudget.viewmodel.HistoryViewModel
import com.example.grocerybudget.viewmodel.ShopViewModel
import java.util.Calendar
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun DashboardScreen(
    userName: String,
    onOpenList: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenTrip: (Long) -> Unit,
    shopViewModel: ShopViewModel = viewModel(),
    historyViewModel: HistoryViewModel = viewModel()
) {
    val shopState by shopViewModel.uiState.collectAsState()
    val historyState by historyViewModel.uiState.collectAsState()

    val firstName = userName.substringBefore(" ")
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }

    val stats = remember(historyState.entries) {
        DashboardStatsCalculator.calculate(
            trips = historyState.entries.map {
                TripResult(
                    dateMillis = it.trip.finishedAt ?: it.trip.startedAt,
                    totalCents = it.summary.totalCents,
                    budgetCents = it.summary.budgetCents
                )
            },
            nowMillis = System.currentTimeMillis()
        )
    }

    val trip = shopState.trip
    val summary = shopState.summary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Column {
            Text(
                text = "$greeting,",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = firstName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }

        // ---- Active trip (live) ----
        when {
            shopState.isLoading -> LoadingCard()
            trip != null && summary != null ->
                ActiveTripCard(trip, shopState.items, summary, onContinue = onOpenShop)

            else -> StartTripCard(onStart = onOpenList)
        }

        // ---- At a glance ----
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                label = "Spent this month",
                value = Money.format(stats.monthSpentCents),
                caption = "${stats.monthTripCount} trip${if (stats.monthTripCount == 1) "" else "s"}",
                modifier = Modifier.weight(1f)
            )

            val within = stats.recentWithinBudgetCount
            val total = stats.recentCount
            StatCard(
                label = "Within budget",
                value = if (total == 0) "—" else "$within of $total",
                caption = if (total == 0) "no trips yet" else "last $total trip${if (total == 1) "" else "s"}",
                modifier = Modifier.weight(1f),
                valueColor = when {
                    total == 0 -> MaterialTheme.colorScheme.onSurface
                    within == total -> MaterialTheme.colorScheme.primary
                    within * 2 < total -> OverBudgetRed
                    else -> MaterialTheme.colorScheme.onSurface
                }
            )
        }

        // ---- Recent trips ----
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Recent trips",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (historyState.entries.isNotEmpty()) {
                TextButton(onClick = onOpenHistory) { Text("See all") }
            }
        }

        if (historyState.entries.isEmpty()) {
            if (!historyState.isLoading) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("No trips yet", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = "Finish your first shop and it will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                historyState.entries.take(3).forEach { entry ->
                    TripRow(entry, onClick = { onOpenTrip(entry.trip.id) })
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }
}

// ---------------------------------------------------------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveTripCard(
    trip: Trip,
    items: List<TripItem>,
    summary: BasketSummary,
    onContinue: () -> Unit
) {
    val animatedTotal by animateFloatAsState(
        targetValue = summary.totalCents.toFloat(),
        animationSpec = tween(500),
        label = "dashboardTotal"
    )
    val percent = (summary.percentUsed * 100).roundToInt()
    val toBuy = items.count { !it.inBasket }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onContinue)
        ) {
            TillPanel(
                label = "Active trip" + if (trip.store.isNotBlank()) " · ${trip.store}" else "",
                amount = Money.format(animatedTotal.roundToLong()),
                statusText = if (summary.remainingCents >= 0) {
                    "${Money.format(summary.remainingCents)} left of ${Money.format(summary.budgetCents)}"
                } else {
                    "${Money.format(-summary.remainingCents)} over budget"
                },
                status = summary.status,
                progress = summary.percentUsed,
                thresholdPercent = trip.alertPercent,
                footerContent = {
                    when (summary.status) {
                        BudgetStatus.OK -> TillPill("On track", LedOk)
                        BudgetStatus.WARN -> TillPill("Close to budget", LedWarn)
                        BudgetStatus.OVER -> TillPill("Over budget", LedOver)
                    }
                    Text(
                        text = "$percent% used · ${summary.basketCount} in basket · $toBuy to buy",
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
        }

        Button(
            onClick = onContinue,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp)
        ) { Text("Continue shopping", style = MaterialTheme.typography.titleMedium) }
    }
}

@Composable
private fun StartTripCard(onStart: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ShoppingCart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "No trip in progress",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = "Set a budget and plan your list. Your total updates live as you shop.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
            )
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Start a trip", style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun LoadingCard() {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Box(contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                fontSize = 20.sp,
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}