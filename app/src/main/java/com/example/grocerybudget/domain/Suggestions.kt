package com.example.grocerybudget.domain

import com.example.grocerybudget.data.ProductMemory
import com.example.grocerybudget.data.SampleProducts
import java.util.Locale

object ProductKeys {
    fun of(name: String): String = name.trim().lowercase(Locale.ROOT)
}

/** One suggestion chip. memoryId is set for the shopper's own items (they can be removed). */
data class SuggestedProduct(
    val name: String,
    val priceCents: Long,
    val byWeight: Boolean,
    val defaultWeightGrams: Int,
    val memoryId: Long?
)

object Suggestions {

    /** The 5 sample products (priced at your last paid price when known) plus your own items. */
    fun build(memory: List<ProductMemory>): List<SuggestedProduct> {
        val byKey = memory.associateBy { it.nameKey }

        val samples = SampleProducts.all.map { product ->
            val remembered = byKey[ProductKeys.of(product.name)]
            SuggestedProduct(
                name = product.name,
                priceCents = remembered?.priceCents ?: product.priceCents,
                byWeight = product.byWeight,
                defaultWeightGrams = product.defaultWeightGrams,
                memoryId = null
            )
        }

        val sampleKeys = SampleProducts.all.map { ProductKeys.of(it.name) }.toSet()
        val own = memory
            .filter { it.suggested && it.nameKey !in sampleKeys }
            .sortedByDescending { it.lastPaidAt }
            .map {
                SuggestedProduct(
                    name = it.name,
                    priceCents = it.priceCents,
                    byWeight = it.byWeight,
                    defaultWeightGrams = if (it.byWeight) 1000 else 0,
                    memoryId = it.id
                )
            }

        return samples + own
    }
}