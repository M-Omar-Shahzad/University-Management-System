package edu.ums.app.ui.base

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.snackbar.Snackbar
import edu.ums.app.authentication.SessionManager
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator

abstract class BaseActivity : AppCompatActivity() {

    protected val currentUser: User?
        get() = SessionManager.currentUser

    protected fun setupToolbar(toolbar: MaterialToolbar, title: String, showBack: Boolean = true) {
        toolbar.title = title
        if (showBack) {
            toolbar.setNavigationOnClickListener { onBackPressedDispatcher.onBackPressed() }
        }
    }

    /**
     * Client-side defense-in-depth role check. Server-side authorization is ALWAYS
     * enforced by Firestore Security Rules.
     */
    protected fun requireRoles(vararg allowed: UserRole): User? {
        val user = SessionManager.currentUser
        val role = user?.roleEnum()
        if (user == null || !user.isActive() || role == null) {
            AppNavigator.openLoginClearTask(this)
            finish()
            return null
        }
        if (allowed.isNotEmpty() && !allowed.contains(role)) {
            showMessage("Access denied for role ${role.displayName}.")
            AppNavigator.openDashboardForRole(this, role)
            finish()
            return null
        }
        return user
    }

    protected fun showMessage(message: String, root: View = findViewById(android.R.id.content)) {
        Snackbar.make(root, message, Snackbar.LENGTH_LONG).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
    }
}
