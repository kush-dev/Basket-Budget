package com.example.grocerybudget.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductMemoryDao {

    @Query("SELECT * FROM product_memory WHERE userId = :userId AND nameKey = :nameKey LIMIT 1")
    suspend fun find(userId: Long, nameKey: String): ProductMemory?

    @Query("SELECT * FROM product_memory WHERE userId = :userId")
    suspend fun getAll(userId: Long): List<ProductMemory>

    @Query("SELECT * FROM product_memory WHERE userId = :userId")
    fun observeAll(userId: Long): Flow<List<ProductMemory>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(memory: ProductMemory): Long

    @Query("UPDATE product_memory SET suggested = 0 WHERE id = :id")
    suspend fun hideSuggestion(id: Long)
}