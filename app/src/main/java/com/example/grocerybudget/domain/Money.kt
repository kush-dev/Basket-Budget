package com.example.grocerybudget.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale
import kotlin.math.abs

object Money {
    /** Change this one line to switch currency symbol everywhere. */
    const val SYMBOL = "\$"

    fun format(cents: Long): String {
        val sign = if (cents < 0) "−" else ""
        val absolute = abs(cents)
        val whole = String.format(Locale.US, "%,d", absolute / 100)
        val fraction = (absolute % 100).toString().padStart(2, '0')
        return sign + SYMBOL + whole + "." + fraction
    }

    /** Cents -> text for an input field, e.g. 450 -> "4.50". */
    fun toInput(cents: Long): String =
        (cents / 100).toString() + "." + (cents % 100).toString().padStart(2, '0')

    /** "4.50" or "4,50" -> 450. Null if empty, invalid or not above zero. */
    fun parseCents(input: String): Long? {
        val value = input.trim().replace(" ", "").replace(',', '.').toBigDecimalOrNull() ?: return null
        if (value.signum() <= 0) return null
        val cents = value.setScale(2, RoundingMode.HALF_UP).movePointRight(2)
        return if (cents.signum() > 0 && cents <= BigDecimal(1_000_000_000L)) cents.toLong() else null
    }

    /** "1.3" (kg) -> 1300 (grams). */
    fun parseGrams(kgInput: String): Int? {
        val value = kgInput.trim().replace(',', '.').toBigDecimalOrNull() ?: return null
        if (value.signum() <= 0) return null
        val grams = value.movePointRight(3).setScale(0, RoundingMode.HALF_UP)
        return if (grams.signum() > 0 && grams <= BigDecimal(100_000)) grams.toInt() else null
    }

    fun gramsToKgInput(grams: Int): String =
        BigDecimal(grams).movePointLeft(3).stripTrailingZeros().toPlainString()

    fun formatKg(grams: Int): String = gramsToKgInput(grams) + " kg"
}