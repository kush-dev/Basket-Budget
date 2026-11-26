package com.example.grocerybudget.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** What the shopper last paid for an item, plus whether it appears in their suggestions. */
@Entity(
    tableName = "product_memory",
    indices = [Index(value = ["userId", "nameKey"], unique = true)]
)
data class ProductMemory(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: Long,
    val nameKey: String,          // lowercase, trimmed name used for matching
    val name: String,             // how the name is displayed
    val priceCents: Long,         // per item, or per kg when byWeight
    val byWeight: Boolean = false,
    val lastPaidAt: Long = System.currentTimeMillis(),
    val store: String = "",
    val suggested: Boolean = false
)