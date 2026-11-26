package com.example.grocerybudget.data

data class SampleProduct(
    val name: String,
    val priceCents: Long,
    val byWeight: Boolean = false,
    val defaultWeightGrams: Int = 0
)

object SampleProducts {

    val all = listOf(
        SampleProduct("Milk 2L", 450),
        SampleProduct("Bread loaf", 380),
        SampleProduct("Eggs 12 pack", 670),
        SampleProduct("Chicken breast 500g", 1400),
        SampleProduct("Bananas", 400, byWeight = true, defaultWeightGrams = 1000)
    )

    /** The "suggested shopping list" a shopper can start from. */
    fun suggestedList(tripId: Long): List<TripItem> =
        all.mapIndexed { index, product ->
            TripItem(
                tripId = tripId,
                name = product.name,
                estimateCents = product.priceCents,
                byWeight = product.byWeight,
                weightGrams = product.defaultWeightGrams,
                position = index
            )
        }
}