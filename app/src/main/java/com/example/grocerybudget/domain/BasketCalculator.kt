package com.example.grocerybudget.domain

import com.example.grocerybudget.data.TripItem
import com.example.grocerybudget.ui.components.BudgetStatus

data class BasketSummary(
    val budgetCents: Long,
    val totalCents: Long,
    val remainingCents: Long,
    val percentUsed: Float,
    val status: BudgetStatus,
    val basketCount: Int,
    val missingPriceCount: Int,
    val overBudgetItemIds: Set<Long>,
    val restCount: Int,
    val restEstimateCents: Long,
    val restUnestimatedCount: Int,
    val projectedCents: Long
)

data class PlanSummary(
    val budgetCents: Long,
    val estimateCents: Long,
    val plannedCount: Int,
    val unestimatedCount: Int,
    val percentUsed: Float,
    val status: BudgetStatus
)

object BasketCalculator {

    /** Line total in cents, or null when the price (or weight) is missing. Never 0 for "unknown". */
    fun lineTotal(item: TripItem, unitPriceCents: Long?): Long? {
        if (unitPriceCents == null) return null
        return if (item.byWeight) {
            if (item.weightGrams <= 0) null
            else (unitPriceCents * item.weightGrams + 500) / 1000
        } else {
            if (item.quantity < 1) null else unitPriceCents * item.quantity
        }
    }

    fun calculate(items: List<TripItem>, budgetCents: Long, alertPercent: Int): BasketSummary {
        var total = 0L
        var missing = 0
        val priced = mutableListOf<Pair<TripItem, Long>>()

        val basket = items.filter { it.inBasket }
        basket.forEach { item ->
            val line = lineTotal(item, item.priceCents)
            if (line == null) {
                missing++
            } else {
                total += line
                priced += item to line
            }
        }

        // Items that push the running total past the budget, in the order they were added.
        val overIds = mutableSetOf<Long>()
        var running = 0L
        priced
            .sortedWith(compareBy<Pair<TripItem, Long>>({ it.first.addedAt }, { it.first.id }))
            .forEach { (item, line) ->
                running += line
                if (running > budgetCents) overIds += item.id
            }

        val rest = items.filter { !it.inBasket }
        var restEstimate = 0L
        var unestimated = 0
        rest.forEach { item ->
            val line = lineTotal(item, item.estimateCents)
            if (line == null) unestimated++ else restEstimate += line
        }

        val status = when {
            total > budgetCents -> BudgetStatus.OVER
            budgetCents > 0 && total * 100 >= alertPercent.toLong() * budgetCents -> BudgetStatus.WARN
            else -> BudgetStatus.OK
        }

        return BasketSummary(
            budgetCents = budgetCents,
            totalCents = total,
            remainingCents = budgetCents - total,
            percentUsed = if (budgetCents > 0) total.toFloat() / budgetCents else 0f,
            status = status,
            basketCount = basket.size,
            missingPriceCount = missing,
            overBudgetItemIds = overIds,
            restCount = rest.size,
            restEstimateCents = restEstimate,
            restUnestimatedCount = unestimated,
            projectedCents = total + restEstimate
        )
    }

    fun planSummary(items: List<TripItem>, budgetCents: Long, alertPercent: Int): PlanSummary {
        val planned = items.filter { it.planned }
        var estimate = 0L
        var unestimated = 0
        planned.forEach { item ->
            val line = lineTotal(item, item.estimateCents)
            if (line == null) unestimated++ else estimate += line
        }
        val status = when {
            estimate > budgetCents -> BudgetStatus.OVER
            budgetCents > 0 && estimate * 100 >= alertPercent.toLong() * budgetCents -> BudgetStatus.WARN
            else -> BudgetStatus.OK
        }
        return PlanSummary(
            budgetCents = budgetCents,
            estimateCents = estimate,
            plannedCount = planned.size,
            unestimatedCount = unestimated,
            percentUsed = if (budgetCents > 0) estimate.toFloat() / budgetCents else 0f,
            status = status
        )
    }
}