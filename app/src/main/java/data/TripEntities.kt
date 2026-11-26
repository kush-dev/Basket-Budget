package com.example.grocerybudget.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object TripStatus {
    const val ACTIVE = "ACTIVE"
    const val FINISHED = "FINISHED"
}

@Entity(tableName = "trips", indices = [Index(value = ["userId"])])
data class Trip(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val budgetCents: Long,
    val alertPercent: Int = 90,
    val store: String = "",
    val status: String = TripStatus.ACTIVE,
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null
)

@Entity(tableName = "trip_items", indices = [Index(value = ["tripId"])])
data class TripItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tripId: Long,
    val name: String,
    val priceCents: Long? = null,      // confirmed shelf price (null = missing)
    val estimateCents: Long? = null,   // planning estimate
    val byWeight: Boolean = false,
    val quantity: Int = 1,
    val weightGrams: Int = 0,
    val inBasket: Boolean = false,
    val planned: Boolean = true,
    val onSpecial: Boolean = false,
    val addedAt: Long = 0,
    val position: Int = 0
)