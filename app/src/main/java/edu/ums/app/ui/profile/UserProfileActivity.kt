package edu.ums.app.ui.profile

import android.os.Bundle
import android.view.View
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import edu.ums.app.R
import edu.ums.app.authentication.SessionManager
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityUserProfileBinding
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.repositories.AuthRepository
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.LocalFileStorage
import edu.ums.app.utils.Validators
import kotlinx.coroutines.launch

class UserProfileActivity : BaseActivity() {

    private lateinit var binding: ActivityUserProfileBinding
    private val authRepo = AuthRepository()
    private var currentUid: String = ""

    private val pickPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null || currentUid.isBlank()) return@registerForActivityResult
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            when (val res = authRepo.saveLocalProfileAvatar(this@UserProfileActivity, currentUid, uri)) {
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    LocalFileStorage.loadAvatarBitmap(this@UserProfileActivity, currentUid)?.let {
                        binding.ivAvatar.setImageBitmap(it)
                    }
                    showMessage("Profile photo saved securely on this device.", binding.root)
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    showMessage(res.message, binding.root)
                }
                Resource.Loading -> Unit
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles() ?: return
        currentUid = user.uid

        binding = ActivityUserProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_user_profile))

        binding.tvFullName.text = user.fullName
        binding.tvRoleBadge.text = user.roleEnum()?.displayName ?: user.role
        binding.tvEmail.text = "Email: ${user.email}"
        binding.tvDepartment.text = "Department: ${user.departmentName.ifBlank { "Administration" }}"
        binding.tvStatus.text = "Account Status: ${user.status}"
        binding.etPhone.setText(user.phone)

        LocalFileStorage.loadAvatarBitmap(this, user.uid)?.let { bitmap ->
            binding.ivAvatar.setImageBitmap(bitmap)
        }

        binding.btnChangePhoto.setOnClickListener {
            pickPhotoLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        }

        binding.btnSavePhone.setOnClickListener {
            val phone = binding.etPhone.text?.toString().orEmpty().trim()
            if (!Validators.isValidPhone(phone)) {
                binding.etPhone.error = "Enter a valid phone number."
                return@setOnClickListener
            }
            binding.progressBar.visibility = View.VISIBLE
            lifecycleScope.launch {
                when (val res = authRepo.updateOwnPhone(user.uid, phone)) {
                    is Resource.Success -> {
                        binding.progressBar.visibility = View.GONE
                        SessionManager.setUser(this@UserProfileActivity, user.copy(phone = phone))
                        showMessage("Phone number updated.", binding.root)
                    }
                    is Resource.Error -> {
                        binding.progressBar.visibility = View.GONE
                        showMessage(res.message, binding.root)
                    }
                    Resource.Loading -> Unit
                }
            }
        }

        if (user.roleEnum() == UserRole.STUDENT) {
            binding.btnOpenStudentIdentity.visibility = View.VISIBLE
            binding.btnOpenStudentIdentity.setOnClickListener {
                AppNavigator.openStudentProfile(this, user.referenceId.ifBlank { user.uid })
            }
        }
    }
}
