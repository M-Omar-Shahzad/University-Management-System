package edu.ums.app.utils

import android.util.Patterns
import java.text.SimpleDateFormat
import java.util.Locale

object Validators {

    private val CNIC_REGEX = Regex("^\\d{5}-\\d{7}-\\d$")
    private val PHONE_REGEX = Regex("^\\+?\\d{10,15}$")
    private val REG_NUMBER_REGEX = Regex("^[A-Za-z0-9\\-/]{4,30}$")
    private val COURSE_CODE_REGEX = Regex("^[A-Za-z]{2,5}[-\\s]?\\d{2,4}$")
    private val DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")

    fun isValidEmail(email: String): Boolean =
        email.isNotBlank() && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

    fun isValidPassword(password: String): Boolean =
        password.length >= 6

    fun isValidCnic(cnic: String): Boolean =
        CNIC_REGEX.matches(cnic.trim())

    fun isValidPhone(phone: String): Boolean {
        val cleaned = phone.replace(" ", "").replace("-", "")
        return PHONE_REGEX.matches(cleaned)
    }

    fun isValidRegistrationNumber(regNumber: String): Boolean =
        REG_NUMBER_REGEX.matches(regNumber.trim())

    fun isValidCourseCode(code: String): Boolean =
        COURSE_CODE_REGEX.matches(code.trim())

    fun isValidDate(date: String): Boolean {
        val trimmed = date.trim()
        if (!DATE_REGEX.matches(trimmed)) return false
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.isLenient = false
            sdf.parse(trimmed) != null
        } catch (_: Exception) {
            false
        }
    }

    fun isValidAmount(amountText: String): Boolean {
        val amount = amountText.trim().toDoubleOrNull() ?: return false
        return amount >= 0.0 && amount.isFinite()
    }

    fun isValidMarks(value: Double, max: Double): Boolean =
        value.isFinite() && value >= 0.0 && value <= max
}
