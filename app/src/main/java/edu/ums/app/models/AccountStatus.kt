package edu.ums.app.models

enum class AccountStatus(val key: String, val displayName: String) {
    ACTIVE("ACTIVE", "Active"),
    SUSPENDED("SUSPENDED", "Suspended"),
    INACTIVE("INACTIVE", "Inactive");

    companion object {
        fun fromKey(key: String?): AccountStatus =
            entries.firstOrNull { it.key.equals(key?.trim(), ignoreCase = true) } ?: INACTIVE
    }
}
