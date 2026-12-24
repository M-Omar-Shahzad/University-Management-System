package edu.ums.app.ui.settings

import android.os.Bundle
import android.view.View
import androidx.lifecycle.lifecycleScope
import edu.ums.app.R
import edu.ums.app.authentication.SessionManager
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivitySettingsBinding
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.repositories.AuthRepository
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DialogHelper
import edu.ums.app.utils.ThemePreferences
import kotlinx.coroutines.launch

class SettingsActivity : BaseActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val authRepository = AuthRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles() ?: return

        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_settings))

        binding.tvAccountInfo.text = "${user.fullName}\n${user.email}\nRole: ${user.roleEnum()?.displayName ?: user.role}"
        binding.btnMyProfile.setOnClickListener { AppNavigator.openUserProfile(this) }
        binding.btnResetPassword.setOnClickListener {
            lifecycleScope.launch {
                when (val res = authRepository.sendPasswordReset(user.email)) {
                    is Resource.Success -> DialogHelper.info(
                        this@SettingsActivity,
                        "Reset Email Sent",
                        "A password reset email was sent to ${user.email}."
                    )
                    is Resource.Error -> showMessage(res.message, binding.root)
                    Resource.Loading -> Unit
                }
            }
        }

        if (user.roleEnum() == UserRole.FINANCE_ADMIN) {
            binding.btnManageUsers.visibility = View.VISIBLE
            binding.btnManageUsers.setOnClickListener { AppNavigator.openUserAccountManagement(this) }
        }

        binding.switchNotifications.isChecked = SessionManager.isNotificationsEnabled(this)
        binding.switchNotifications.setOnCheckedChangeListener { _, checked ->
            SessionManager.setNotificationsEnabled(this, checked)
        }

        when (ThemePreferences.getSavedTheme(this)) {
            ThemePreferences.MODE_LIGHT -> binding.rbLight.isChecked = true
            ThemePreferences.MODE_DARK -> binding.rbDark.isChecked = true
            else -> binding.rbSystem.isChecked = true
        }
        binding.rgTheme.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                R.id.rbLight -> ThemePreferences.MODE_LIGHT
                R.id.rbDark -> ThemePreferences.MODE_DARK
                else -> ThemePreferences.MODE_SYSTEM
            }
            ThemePreferences.saveAndApplyTheme(this, mode)
        }

        binding.btnLogout.setOnClickListener {
            DialogHelper.confirm(
                this,
                getString(R.string.logout),
                getString(R.string.logout_confirm_msg),
                positiveLabel = getString(R.string.logout)
            ) {
                authRepository.logout()
                SessionManager.clear(this)
                AppNavigator.openLoginClearTask(this)
                finish()
            }
        }
    }
}
