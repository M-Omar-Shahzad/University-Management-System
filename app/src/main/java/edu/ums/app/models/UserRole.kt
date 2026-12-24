package edu.ums.app.models

enum class UserRole(val key: String, val displayName: String) {
    FINANCE_ADMIN("FINANCE_ADMIN", "Finance Admin"),
    HOD("HOD", "Head of Department"),
    TEACHER("TEACHER", "Teacher"),
    STUDENT("STUDENT", "Student");

    companion object {
        fun fromKey(key: String?): UserRole? =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) }
    }
}
