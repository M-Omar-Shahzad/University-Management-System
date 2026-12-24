package edu.ums.app.authentication

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import edu.ums.app.utils.Constants
import kotlinx.coroutines.tasks.await

/**
 * Provides a secondary FirebaseAuth instance so Finance Admins can create
 * Student, Teacher, and HOD authentication accounts without terminating
 * their own active admin session.
 */
object AuthManager {

    suspend fun createSecondaryAuthAccount(
        context: Context,
        email: String,
        password: String
    ): String {
        val appContext = context.applicationContext
        val primaryApp = FirebaseApp.getInstance()
        val secondaryApp = try {
            FirebaseApp.getInstance(Constants.SECONDARY_AUTH_APP_NAME)
        } catch (_: IllegalStateException) {
            FirebaseApp.initializeApp(
                appContext,
                primaryApp.options,
                Constants.SECONDARY_AUTH_APP_NAME
            )
        }
        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)
        return try {
            val result = secondaryAuth
                .createUserWithEmailAndPassword(email.trim(), password)
                .await()
            val uid = result.user?.uid
                ?: throw IllegalStateException("Failed to obtain UID for created account.")
            secondaryAuth.signOut()
            uid
        } catch (e: Exception) {
            secondaryAuth.signOut()
            throw e
        }
    }
}
