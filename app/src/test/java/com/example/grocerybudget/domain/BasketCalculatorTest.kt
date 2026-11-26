package com.example.grocerybudget.domain

import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.ui.components.BudgetStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BasketCalculatorTest {

    private var nextId = 1L

    private fun item(
        name: String,
        price: Long? = null,
        qty: Int = 1,
        inBasket: Boolean = true,
        byWeight: Boolean = false,
        grams: Int = 0,
        estimate: Long? = null
    ): TripItem {
        val id = nextId++
        return TripItem(
            id = id, tripId = 1, name = name,
            priceCents = price, estimateCents = estimate,
            byWeight = byWeight, quantity = qty, weightGrams = grams,
            inBasket = inBasket, addedAt = id
        )
    }

    @Test
    fun scenarioA_everydayBasket() {
        val chicken = item("Chicken", 1400)
        val items = listOf(item("Milk", 450), item("Bread", 380), item("Eggs", 670), chicken)

        val s = BasketCalculator.calculate(items, 12000, 90)
        assertEquals(2900L, s.totalCents)
        assertEquals(9100L, s.remainingCents)
        assertEquals(BudgetStatus.OK, s.status)

        val without = BasketCalculator.calculate(items - chicken, 12000, 90)
        assertEquals(1500L, without.totalCents)
    }

    @Test
    fun scenarioB_unexpectedPurchaseGoesOverBudget() {
        val prices = listOf(450L, 380L, 670L, 1400L, 1200L, 1800L, 950L, 750L, 280L, 420L, 1500L)
        val items = prices.mapIndexed { i, p -> item("Item $i", p) }.toMutableList()
        items += item("Apples", 550, byWeight = true, grams = 1000)
        items += item("Tomatoes", 500, byWeight = true, grams = 1640)
        val cake = item("Birthday cake", 1250)
        items += cake

        val s = BasketCalculator.calculate(items, 12000, 90)
        assertEquals(12420L, s.totalCents)
        assertEquals(-420L, s.remainingCents)
        assertEquals(BudgetStatus.OVER, s.status)
        assertEquals(setOf(cake.id), s.overBudgetItemIds)
    }

    @Test
    fun scenarioC_quantitiesWeightAndMissingPrice() {
        val items = listOf(
            item("Yoghurt", 240, qty = 3),
            item("Bananas", 400, byWeight = true, grams = 1300),
            item("Avocados", price = null, qty = 2),
            item("Milk", 450)
        )
        val s = BasketCalculator.calculate(items, 12000, 90)
        assertEquals(1690L, s.totalCents)       // 7.20 + 5.20 + 4.50
        assertEquals(1, s.missingPriceCount)    // never treated as $0
    }

    @Test
    fun weightIsRoundedToTheNearestCent() {
        val line = BasketCalculator.lineTotal(
            item("Cheese", 399, byWeight = true, grams = 1250), 399
        )
        assertEquals(499L, line)
    }

    @Test
    fun warningStartsAtTheThreshold() {
        val atNinety = BasketCalculator.calculate(listOf(item("A", 9000)), 10000, 90)
        val justBelow = BasketCalculator.calculate(listOf(item("A", 8999)), 10000, 90)
        assertEquals(BudgetStatus.WARN, atNinety.status)
        assertEquals(BudgetStatus.OK, justBelow.status)
    }

    @Test
    fun projectionUsesEstimatesOfItemsNotYetInBasket() {
        val items = listOf(
            item("In basket", 1000),
            item("Planned", inBasket = false, qty = 2, estimate = 500),
            item("No estimate", inBasket = false)
        )
        val s = BasketCalculator.calculate(items, 12000, 90)
        assertEquals(2, s.restCount)
        assertEquals(1000L, s.restEstimateCents)
        assertEquals(1, s.restUnestimatedCount)
        assertEquals(2000L, s.projectedCents)
        assertTrue(s.overBudgetItemIds.isEmpty())
    }
}