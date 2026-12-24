package edu.ums.app.utils

object Constants {
    const val PREFS_NAME = "ums_preferences"
    const val KEY_THEME_MODE = "theme_mode"
    const val KEY_NOTIFICATIONS_ENABLED = "notifications_enabled"
    const val KEY_CACHED_ROLE = "cached_role"
    const val KEY_CACHED_UID = "cached_uid"

    const val UNIVERSITY_NAME = "National University of Technology & Sciences"
    const val UNIVERSITY_SUBTITLE = "University Management System"
    const val BANK_NAME = "University Allied Bank Branch"
    const val BANK_ACCOUNT = "PK00UNIV0001234567890"

    const val MAX_MIDTERM_MARKS = 30.0
    const val MAX_ASSIGNMENT_MARKS = 20.0
    const val MAX_FINAL_MARKS = 50.0
    const val MAX_TOTAL_MARKS = 100.0

    const val SECONDARY_AUTH_APP_NAME = "ums-secondary-user-creator"

    val PAYMENT_METHODS = listOf(
        "Bank Transfer",
        "Bank Challan",
        "Online Portal",
        "Cash Deposit",
        "JazzCash / EasyPaisa"
    )

    val DESIGNATIONS = listOf(
        "Professor",
        "Associate Professor",
        "Assistant Professor",
        "Lecturer",
        "Senior Lecturer",
        "Lab Engineer"
    )
}
