package com.example.grocerybudget.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.grocerybudget.data.AppDatabase
import com.example.grocerybudget.data.ProductMemory
import com.example.grocerybudget.data.SessionManager
import com.example.grocerybudget.data.Trip
import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.domain.BasketCalculator
import com.example.grocerybudget.domain.BasketSummary
import com.example.grocerybudget.domain.ProductKeys
import com.example.grocerybudget.domain.Suggestions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ItemDraft(
    val name: String,
    val byWeight: Boolean,
    val quantity: Int,
    val weightGrams: Int,
    val priceCents: Long?,
    val onSpecial: Boolean
)

data class ShopUiState(
    val isLoading: Boolean = true,
    val trip: Trip? = null,
    val items: List<TripItem> = emptyList(),
    val summary: BasketSummary? = null
)

class ShopViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.get(application)
    private val sessionManager = SessionManager(application)
    private val dao = database.tripDao()
    private val memoryDao = database.productMemoryDao()

    /** Recalculated automatically every time the trip or any item changes. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ShopUiState> = sessionManager.session
        .flatMapLatest { session ->
            if (session == null) {
                flowOf(ShopUiState(isLoading = false))
            } else {
                dao.observeActiveTrip(session.userId).flatMapLatest { trip ->
                    if (trip == null) {
                        flowOf(ShopUiState(isLoading = false))
                    } else {
                        dao.observeItems(trip.id).map { items ->
                            ShopUiState(
                                isLoading = false,
                                trip = trip,
                                items = items,
                                summary = BasketCalculator.calculate(
                                    items, trip.budgetCents, trip.alertPercent
                                )
                            )
                        }
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShopUiState())

    /** Last paid prices + the shopper's own suggested items. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val memory: StateFlow<List<ProductMemory>> = sessionManager.session
        .flatMapLatest { session ->
            if (session == null) flowOf(emptyList<ProductMemory>())
            else memoryDao.observeAll(session.userId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun activeTripId(): Long? = uiState.value.trip?.id

    // ---- Trip ----

    fun startTrip(budgetCents: Long, store: String, useSuggestedList: Boolean) {
        viewModelScope.launch {
            val userId = sessionManager.session.first()?.userId ?: return@launch
            val tripId = dao.insertTrip(
                Trip(userId = userId, budgetCents = budgetCents, store = store.trim())
            )
            if (useSuggestedList) {
                val suggestions = Suggestions.build(memoryDao.getAll(userId))
                dao.insertItems(
                    suggestions.mapIndexed { index, suggestion ->
                        TripItem(
                            tripId = tripId,
                            name = suggestion.name,
                            estimateCents = suggestion.priceCents,
                            byWeight = suggestion.byWeight,
                            weightGrams = suggestion.defaultWeightGrams,
                            position = index
                        )
                    }
                )
            }
        }
    }

    fun updateTripSettings(budgetCents: Long, store: String, alertPercent: Int) {
        val tripId = activeTripId() ?: return
        viewModelScope.launch {
            dao.updateTripSettings(tripId, budgetCents, store.trim(), alertPercent)
        }
    }

    fun finishTrip() {
        val tripId = activeTripId() ?: return
        viewModelScope.launch { dao.finishTrip(tripId, System.currentTimeMillis()) }
    }

    fun discardTrip() {
        val tripId = activeTripId() ?: return
        viewModelScope.launch {
            dao.deleteItemsOfTrip(tripId)
            dao.deleteTrip(tripId)
        }
    }

    // ---- Items ----

    /** New item on the shopping list. onAdded receives the new item's id. */
    fun addListItem(draft: ItemDraft, onAdded: (Long) -> Unit = {}) =
        addItem(draft, inBasket = false, planned = true, onAdded = onAdded)

    /** Something picked up that wasn't on the list. Goes straight into the basket. */
    fun addUnplannedItem(draft: ItemDraft) = addItem(draft, inBasket = true, planned = false)

    private fun addItem(
        draft: ItemDraft,
        inBasket: Boolean,
        planned: Boolean,
        onAdded: (Long) -> Unit = {}
    ) {
        val tripId = activeTripId() ?: return
        val store = uiState.value.trip?.store.orEmpty()
        viewModelScope.launch {
            val userId = sessionManager.session.first()?.userId

            // A list item with no estimate typed falls back to the last price paid.
            var effective = draft
            if (!inBasket && draft.priceCents == null && userId != null) {
                val remembered = memoryDao.find(userId, ProductKeys.of(draft.name))
                if (remembered != null) {
                    effective = draft.copy(
                        priceCents = remembered.priceCents,
                        byWeight = remembered.byWeight,
                        weightGrams = if (remembered.byWeight) {
                            if (draft.weightGrams > 0) draft.weightGrams else 1000
                        } else 0
                    )
                }
            }

            val id = dao.upsertItem(
                TripItem(
                    tripId = tripId,
                    name = effective.name.trim(),
                    priceCents = if (inBasket) effective.priceCents else null,
                    estimateCents = if (inBasket) null else effective.priceCents,
                    byWeight = effective.byWeight,
                    quantity = effective.quantity,
                    weightGrams = if (effective.byWeight) effective.weightGrams else 0,
                    inBasket = inBasket,
                    planned = planned,
                    onSpecial = effective.onSpecial,
                    addedAt = if (inBasket) System.currentTimeMillis() else 0,
                    position = dao.maxPosition(tripId) + 1
                )
            )

            // Unplanned item with a price: remember it and add it to the suggestions.
            if (inBasket && !planned && userId != null) {
                remember(userId, effective, store, suggested = true)
            }
            onAdded(id)
        }
    }

    /** Put a list item in the basket, or save edits to an item already in it. */
    fun commitToBasket(item: TripItem, draft: ItemDraft) {
        val store = uiState.value.trip?.store.orEmpty()
        viewModelScope.launch {
            dao.upsertItem(
                item.copy(
                    name = draft.name.trim(),
                    byWeight = draft.byWeight,
                    quantity = draft.quantity,
                    weightGrams = if (draft.byWeight) draft.weightGrams else 0,
                    priceCents = draft.priceCents,
                    onSpecial = draft.onSpecial,
                    inBasket = true,
                    addedAt = if (item.inBasket) item.addedAt else System.currentTimeMillis()
                )
            )
            val userId = sessionManager.session.first()?.userId
            if (userId != null) remember(userId, draft, store, suggested = !item.planned)
        }
    }

    /** Edit a list item's name, estimate, quantity or weight. */
    fun saveListItem(item: TripItem, draft: ItemDraft) {
        viewModelScope.launch {
            dao.upsertItem(
                item.copy(
                    name = draft.name.trim(),
                    byWeight = draft.byWeight,
                    quantity = draft.quantity,
                    weightGrams = if (draft.byWeight) draft.weightGrams else 0,
                    estimateCents = draft.priceCents
                )
            )
        }
    }

    fun moveBackToList(item: TripItem) {
        viewModelScope.launch {
            dao.upsertItem(
                item.copy(
                    inBasket = false,
                    addedAt = 0,
                    estimateCents = item.estimateCents ?: item.priceCents
                )
            )
        }
    }

    fun changeQuantity(itemId: Long, delta: Int) {
        viewModelScope.launch { dao.adjustQuantity(itemId, delta) }
    }

    fun deleteItem(item: TripItem) {
        viewModelScope.launch { dao.deleteItem(item) }
    }

    /** Used by Undo: writes the item back exactly as it was. */
    fun restoreItem(item: TripItem) {
        viewModelScope.launch { dao.upsertItem(item) }
    }

    /** Move an item one place up or down the list. */
    fun moveItem(itemId: Long, up: Boolean) {
        val ordered = uiState.value.items
        val index = ordered.indexOfFirst { it.id == itemId }
        val target = if (up) index - 1 else index + 1
        if (index < 0 || target !in ordered.indices) return

        val reordered = ordered.toMutableList().apply { add(target, removeAt(index)) }
        viewModelScope.launch {
            database.withTransaction {
                reordered.forEachIndexed { position, item ->
                    if (item.position != position) dao.updatePosition(item.id, position)
                }
            }
        }
    }

    // ---- Product memory ----

    /** Removes one of the shopper's own items from the suggestions (its last paid price stays). */
    fun hideSuggestion(memoryId: Long) {
        viewModelScope.launch { memoryDao.hideSuggestion(memoryId) }
    }

    private suspend fun remember(userId: Long, draft: ItemDraft, store: String, suggested: Boolean) {
        val price = draft.priceCents ?: return
        val key = ProductKeys.of(draft.name)
        if (key.isEmpty()) return

        val existing = memoryDao.find(userId, key)
        memoryDao.upsert(
            ProductMemory(
                id = existing?.id ?: 0,
                userId = userId,
                nameKey = key,
                name = draft.name.trim(),
                priceCents = price,
                byWeight = draft.byWeight,
                lastPaidAt = System.currentTimeMillis(),
                store = store,
                suggested = suggested || existing?.suggested == true
            )
        )
    }
}