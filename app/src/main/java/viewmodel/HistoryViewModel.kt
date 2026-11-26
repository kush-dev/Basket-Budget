package com.example.grocerybudget.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.grocerybudget.data.AppDatabase
import com.example.grocerybudget.data.SessionManager
import com.example.grocerybudget.data.Trip
import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.domain.BasketCalculator
import com.example.grocerybudget.domain.BasketSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryEntry(
    val trip: Trip,
    val boughtItems: List<TripItem>,   // what was in the basket, in the order added
    val leftOnList: List<TripItem>,    // never made it into the basket
    val allItems: List<TripItem>,      // the whole list, in list order
    val summary: BasketSummary
)

data class HistoryUiState(
    val isLoading: Boolean = true,
    val entries: List<HistoryEntry> = emptyList(),
    val hasActiveTrip: Boolean = false
)

class HistoryViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.get(application)
    private val dao = database.tripDao()
    private val sessionManager = SessionManager(application)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<HistoryUiState> = sessionManager.session
        .flatMapLatest { session ->
            if (session == null) {
                flowOf(HistoryUiState(isLoading = false))
            } else {
                combine(
                    dao.observeFinishedTrips(session.userId),
                    dao.observeItemsOfFinishedTrips(session.userId),
                    dao.observeActiveTrip(session.userId)
                ) { trips, items, active ->
                    val itemsByTrip = items.groupBy { it.tripId }
                    val entries = trips.map { trip ->
                        val tripItems = itemsByTrip[trip.id].orEmpty()
                        HistoryEntry(
                            trip = trip,
                            boughtItems = tripItems
                                .filter { it.inBasket }
                                .sortedWith(compareBy<TripItem>({ it.addedAt }, { it.id })),
                            leftOnList = tripItems.filter { !it.inBasket },
                            allItems = tripItems,
                            summary = BasketCalculator.calculate(
                                tripItems, trip.budgetCents, trip.alertPercent
                            )
                        )
                    }
                        // No shopping recorded = nothing worth keeping in history.
                        .filter { it.boughtItems.isNotEmpty() }

                    HistoryUiState(
                        isLoading = false,
                        entries = entries,
                        hasActiveTrip = active != null
                    )
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    /**
     * Starts a fresh list from a finished trip. The price you paid becomes the new
     * estimate. Any trip currently in progress is replaced.
     */
    fun reuseTrip(entry: HistoryEntry, onDone: () -> Unit) {
        viewModelScope.launch {
            val userId = sessionManager.session.first()?.userId ?: return@launch
            database.withTransaction {
                dao.activeTripIds(userId).forEach { id ->
                    dao.deleteItemsOfTrip(id)
                    dao.deleteTrip(id)
                }
                val newTripId = dao.insertTrip(
                    Trip(
                        userId = userId,
                        budgetCents = entry.trip.budgetCents,
                        alertPercent = entry.trip.alertPercent,
                        store = entry.trip.store
                    )
                )
                dao.insertItems(
                    entry.allItems.mapIndexed { index, item ->
                        TripItem(
                            tripId = newTripId,
                            name = item.name,
                            estimateCents = item.priceCents ?: item.estimateCents,
                            byWeight = item.byWeight,
                            quantity = item.quantity,
                            weightGrams = item.weightGrams,
                            position = index
                        )
                    }
                )
            }
            onDone()
        }
    }

    fun deleteTrip(entry: HistoryEntry) {
        viewModelScope.launch {
            database.withTransaction {
                dao.deleteItemsOfTrip(entry.trip.id)
                dao.deleteTrip(entry.trip.id)
            }
        }
    }
}