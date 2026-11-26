package com.example.grocerybudget.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TripDao {

    @Insert
    suspend fun insertTrip(trip: Trip): Long

    @Query("SELECT * FROM trips WHERE userId = :userId AND status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    fun observeActiveTrip(userId: Long): Flow<Trip?>

    @Query("SELECT * FROM trip_items WHERE tripId = :tripId ORDER BY position ASC, id ASC")
    fun observeItems(tripId: Long): Flow<List<TripItem>>

    @Query("UPDATE trips SET budgetCents = :budgetCents, store = :store, alertPercent = :alertPercent WHERE id = :tripId")
    suspend fun updateTripSettings(tripId: Long, budgetCents: Long, store: String, alertPercent: Int)

    @Query("UPDATE trips SET status = 'FINISHED', finishedAt = :finishedAt WHERE id = :tripId")
    suspend fun finishTrip(tripId: Long, finishedAt: Long)

    @Query("DELETE FROM trip_items WHERE tripId = :tripId")
    suspend fun deleteItemsOfTrip(tripId: Long)

    @Query("DELETE FROM trips WHERE id = :tripId")
    suspend fun deleteTrip(tripId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertItem(item: TripItem): Long

    @Insert
    suspend fun insertItems(items: List<TripItem>)

    @Delete
    suspend fun deleteItem(item: TripItem)

    @Query("UPDATE trip_items SET quantity = quantity + :delta WHERE id = :itemId AND quantity + :delta BETWEEN 1 AND 99")
    suspend fun adjustQuantity(itemId: Long, delta: Int)

    @Query("SELECT COALESCE(MAX(position), -1) FROM trip_items WHERE tripId = :tripId")
    suspend fun maxPosition(tripId: Long): Int

    @Query("UPDATE trip_items SET position = :position WHERE id = :itemId")
    suspend fun updatePosition(itemId: Long, position: Int)

    @Query("SELECT id FROM trips WHERE userId = :userId AND status = 'ACTIVE'")
    suspend fun activeTripIds(userId: Long): List<Long>

    @Query("SELECT * FROM trips WHERE userId = :userId AND status = 'FINISHED' ORDER BY finishedAt DESC, id DESC LIMIT 50")
    fun observeFinishedTrips(userId: Long): Flow<List<Trip>>

    @Query("SELECT * FROM trip_items WHERE tripId IN (SELECT id FROM trips WHERE userId = :userId AND status = 'FINISHED' ORDER BY finishedAt DESC, id DESC LIMIT 50) ORDER BY position ASC, id ASC")
    fun observeItemsOfFinishedTrips(userId: Long): Flow<List<TripItem>>
}