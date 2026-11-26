package com.example.grocerybudget.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateLabels {
    /** e.g. "18 Nov" */
    fun short(millis: Long): String =
        SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(millis))
}