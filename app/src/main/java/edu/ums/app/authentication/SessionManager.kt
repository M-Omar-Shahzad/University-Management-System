package edu.ums.app.authentication

import android.content.Context
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.utils.Constants

/**
 * Lightweight session cache for UI display convenience ONLY.
 * Authorization is ALWAYS verified against Firestore `users/{uid}` and
 * enforced server-side by Firebase Security Rules.
 */
object SessionManager {

    @Volatile
    var currentUser: User? = null
        private set

    fun setUser(context: Context, user: User) {
        currentUser = user
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(Constants.KEY_CACHED_UID, user.uid)
            .putString(Constants.KEY_CACHED_ROLE, user.role)
            .apply()
    }

    fun clear(context: Context) {
        currentUser = null
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(Constants.KEY_CACHED_UID)
            .remove(Constants.KEY_CACHED_ROLE)
            .apply()
    }

    fun currentRole(): UserRole? = currentUser?.roleEnum()

    fun currentUid(): String? = currentUser?.uid

    fun hasRole(vararg roles: UserRole): Boolean {
        val role = currentRole() ?: return false
        return roles.contains(role)
    }

    fun isNotificationsEnabled(context: Context): Boolean =
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(Constants.KEY_NOTIFICATIONS_ENABLED, true)

    fun setNotificationsEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(Constants.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(Constants.KEY_NOTIFICATIONS_ENABLED, enabled)
            .apply()
    }
}
