package edu.ums.app.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateTimeUtils {

    private val isoDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val displayDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd MMM yyyy", Locale.US)

    private val displayDateTimeFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)

    private val challanStampFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyyMMdd", Locale.US)

    fun todayIso(): String = isoDateFormat.format(Date())

    fun formatDate(date: Date?): String {
        if (date == null) return "—"
        return displayDateFormat.format(date)
    }

    fun formatDateTime(date: Date?): String {
        if (date == null) return "—"
        return displayDateTimeFormat.format(date)
    }

    fun formatIsoToDisplay(iso: String): String {
        if (iso.isBlank()) return "—"
        return try {
            val parsed = isoDateFormat.parse(iso)
            if (parsed != null) displayDateFormat.format(parsed) else iso
        } catch (_: Exception) {
            iso
        }
    }

    fun generateChallanNumber(seedSuffix: String): String {
        val cleanSuffix = seedSuffix.replace(Regex("[^A-Za-z0-9]"), "").takeLast(5).uppercase(Locale.US)
        return "CHL-${challanStampFormat.format(Date())}-$cleanSuffix-${(100..999).random()}"
    }

    fun generateReceiptNumber(): String {
        return "RCP-${challanStampFormat.format(Date())}-${(1000..9999).random()}"
    }
}
