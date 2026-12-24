package edu.ums.app.ui.auth

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import edu.ums.app.authentication.SessionManager
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityLoginBinding
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.utils.DialogHelper
import edu.ums.app.utils.NetworkUtils
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.AuthViewModel
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.btnRegisterStudent.setOnClickListener { AppNavigator.openRegisterStudent(this) }
        binding.tvForgotPassword.setOnClickListener { AppNavigator.openForgotPassword(this) }

        observeAuth()
    }

    private fun attemptLogin() {
        binding.tilEmail.error = null
        binding.tilPassword.error = null

        val email = binding.etEmail.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()

        if (!Validators.isValidEmail(email)) {
            binding.tilEmail.error = "Enter a valid university email address."
            return
        }
        if (!Validators.isValidPassword(password)) {
            binding.tilPassword.error = "Password must be at least 6 characters."
            return
        }
        if (!NetworkUtils.isNetworkAvailable(this)) {
            DialogHelper.info(
                this,
                "No Internet Connection",
                "Please connect to the internet to verify your account with Firebase Authentication."
            )
            return
        }

        viewModel.login(email, password)
    }

    private fun observeAuth() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.authState.collect { state ->
                    when (state) {
                        is Resource.Loading -> {
                            binding.progressBar.visibility = View.VISIBLE
                            binding.btnLogin.isEnabled = false
                        }
                        is Resource.Success -> {
                            binding.progressBar.visibility = View.GONE
                            binding.btnLogin.isEnabled = true
                            val user = state.data
                            val role = user.roleEnum()
                            if (role != null) {
                                SessionManager.setUser(this@LoginActivity, user)
                                AppNavigator.openDashboardForRole(this@LoginActivity, role)
                                finish()
                            }
                        }
                        is Resource.Error -> {
                            binding.progressBar.visibility = View.GONE
                            binding.btnLogin.isEnabled = true
                            if (state.message != "NO_SESSION") {
                                DialogHelper.info(this@LoginActivity, "Sign In Failed", state.message)
                            }
                        }
                        null -> {
                            binding.progressBar.visibility = View.GONE
                            binding.btnLogin.isEnabled = true
                        }
                    }
                }
            }
        }
    }
}
