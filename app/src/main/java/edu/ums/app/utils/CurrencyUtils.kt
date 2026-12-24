package edu.ums.app.utils

import java.text.NumberFormat
import java.util.Locale

object CurrencyUtils {

    fun formatPkr(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 2
        }
        return "PKR ${formatter.format(amount)}"
    }

    fun formatCompactPkr(amount: Double): String = when {
        amount >= 1_000_000 -> String.format(Locale.US, "PKR %.1fM", amount / 1_000_000.0)
        amount >= 1_000 -> String.format(Locale.US, "PKR %.1fK", amount / 1_000.0)
        else -> formatPkr(amount)
    }
}
