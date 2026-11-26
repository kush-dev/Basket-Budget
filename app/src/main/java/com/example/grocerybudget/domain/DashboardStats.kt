package com.example.grocerybudget.domain

import java.util.Calendar
import java.util.TimeZone

data class TripResult(
    val dateMillis: Long,
    val totalCents: Long,
    val budgetCents: Long
)

data class DashboardStats(
    val monthSpentCents: Long,
    val monthTripCount: Int,
    val recentWithinBudgetCount: Int,
    val recentCount: Int
)

object DashboardStatsCalculator {

    private const val RECENT_TRIPS = 5

    fun calculate(
        trips: List<TripResult>,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): DashboardStats {
        val now = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }

        val thisMonth = trips.filter { trip ->
            val date = Calendar.getInstance(timeZone).apply { timeInMillis = trip.dateMillis }
            date.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
                    date.get(Calendar.MONTH) == now.get(Calendar.MONTH)
        }

        val recent = trips.sortedByDescending { it.dateMillis }.take(RECENT_TRIPS)

        return DashboardStats(
            monthSpentCents = thisMonth.sumOf { it.totalCents },
            monthTripCount = thisMonth.size,
            recentWithinBudgetCount = recent.count { it.totalCents <= it.budgetCents },
            recentCount = recent.size
        )
    }
}