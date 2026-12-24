package edu.ums.app.ui.auth

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityForgotPasswordBinding
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DialogHelper
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.AuthViewModel
import kotlinx.coroutines.launch

class ForgotPasswordActivity : BaseActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar(binding.toolbar, "Reset Password")

        binding.btnSendReset.setOnClickListener {
            binding.tilEmail.error = null
            val email = binding.etEmail.text?.toString().orEmpty().trim()
            if (!Validators.isValidEmail(email)) {
                binding.tilEmail.error = "Please enter a valid email address."
                return@setOnClickListener
            }
            viewModel.sendPasswordReset(email)
        }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.resetState.collect { state ->
                    when (state) {
                        is Resource.Loading -> {
                            binding.progressBar.visibility = View.VISIBLE
                            binding.btnSendReset.isEnabled = false
                        }
                        is Resource.Success -> {
                            binding.progressBar.visibility = View.GONE
                            binding.btnSendReset.isEnabled = true
                            DialogHelper.info(
                                this@ForgotPasswordActivity,
                                "Reset Email Sent",
                                "If an account exists for that email, a password reset link has been sent."
                            )
                            viewModel.clearResetState()
                        }
                        is Resource.Error -> {
                            binding.progressBar.visibility = View.GONE
                            binding.btnSendReset.isEnabled = true
                            showMessage(state.message, binding.root)
                            viewModel.clearResetState()
                        }
                        null -> Unit
                    }
                }
            }
        }
    }
}
