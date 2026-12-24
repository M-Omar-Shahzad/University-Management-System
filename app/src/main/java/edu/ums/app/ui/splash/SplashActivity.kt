package edu.ums.app.ui.splash

import android.annotation.SuppressLint
import android.os.Bundle
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import edu.ums.app.authentication.SessionManager
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivitySplashBinding
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.utils.DialogHelper
import edu.ums.app.viewmodels.AuthViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@SuppressLint("CustomSplashScreen")
class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        observeAuth()
        lifecycleScope.launch {
            delay(650)
            try {
                viewModel.checkExistingSession()
            } catch (e: Exception) {
                DialogHelper.info(
                    this@SplashActivity,
                    "Firebase Not Configured",
                    "Please add your Firebase Spark-plan google-services.json file to app/ before signing in."
                )
                AppNavigator.openLoginClearTask(this@SplashActivity)
                finish()
            }
        }
    }

    private fun observeAuth() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.authState.collect { state ->
                    when (state) {
                        is Resource.Success -> {
                            val role = state.data.roleEnum()
                            if (role != null) {
                                SessionManager.setUser(this@SplashActivity, state.data)
                                AppNavigator.openDashboardForRole(this@SplashActivity, role)
                                finish()
                            } else {
                                viewModel.logout()
                                SessionManager.clear(this@SplashActivity)
                                AppNavigator.openLoginClearTask(this@SplashActivity)
                                finish()
                            }
                        }
                        is Resource.Error -> {
                            SessionManager.clear(this@SplashActivity)
                            AppNavigator.openLoginClearTask(this@SplashActivity)
                            finish()
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
