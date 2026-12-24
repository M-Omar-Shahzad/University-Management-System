package edu.ums.app.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityRegisterStudentBinding
import edu.ums.app.models.AccountStatus
import edu.ums.app.models.Department
import edu.ums.app.models.Semester
import edu.ums.app.models.Student
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DialogHelper
import edu.ums.app.utils.NetworkUtils
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.StudentViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

class RegisterStudentActivity : BaseActivity() {

    private lateinit var binding: ActivityRegisterStudentBinding
    private val viewModel: StudentViewModel by viewModels()
    private var selectedDept: Department? = null
    private var selectedSem: Semester? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterStudentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, "Student Registration")

        binding.btnSubmit.setOnClickListener { submit() }
        observe()
        viewModel.loadLookups()
    }

    private fun observe() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.departments.collect { list ->
                        if (list.isEmpty()) return@collect
                        binding.actvDepartment.setAdapter(
                            ArrayAdapter(
                                this@RegisterStudentActivity,
                                android.R.layout.simple_dropdown_item_1line,
                                list.map { "${it.code} — ${it.name}" }
                            )
                        )
                        if (selectedDept == null) {
                            selectedDept = list.first()
                            binding.actvDepartment.setText("${list.first().code} — ${list.first().name}", false)
                        }
                        binding.actvDepartment.setOnItemClickListener { _, _, pos, _ ->
                            selectedDept = list[pos]
                        }
                    }
                }
                launch {
                    viewModel.semesters.collect { list ->
                        if (list.isEmpty()) return@collect
                        binding.actvSemester.setAdapter(
                            ArrayAdapter(
                                this@RegisterStudentActivity,
                                android.R.layout.simple_dropdown_item_1line,
                                list.map { it.name }
                            )
                        )
                        if (selectedSem == null) {
                            selectedSem = list.first()
                            binding.actvSemester.setText(list.first().name, false)
                        }
                        binding.actvSemester.setOnItemClickListener { _, _, pos, _ ->
                            selectedSem = list[pos]
                        }
                    }
                }
                launch {
                    viewModel.actionState.collect { state ->
                        when (state) {
                            is Resource.Loading -> {
                                binding.progressBar.visibility = View.VISIBLE
                                binding.btnSubmit.isEnabled = false
                            }
                            is Resource.Success -> {
                                binding.progressBar.visibility = View.GONE
                                binding.btnSubmit.isEnabled = true
                                viewModel.clearActionState()
                                MaterialAlertDialogBuilder(this@RegisterStudentActivity)
                                    .setTitle("Registration Submitted")
                                    .setMessage(
                                        "Your student account has been created with status PENDING APPROVAL. " +
                                            "Once the Finance Admin approves your account, you can sign in using your email and password."
                                    )
                                    .setCancelable(false)
                                    .setPositiveButton("Back to Login") { _, _ -> finish() }
                                    .show()
                            }
                            is Resource.Error -> {
                                binding.progressBar.visibility = View.GONE
                                binding.btnSubmit.isEnabled = true
                                DialogHelper.info(this@RegisterStudentActivity, "Registration Failed", state.message)
                                viewModel.clearActionState()
                            }
                            null -> Unit
                        }
                    }
                }
            }
        }
    }

    private fun submit() {
        val name = binding.etFullName.text?.toString().orEmpty().trim()
        val cnic = binding.etCnic.text?.toString().orEmpty().trim()
        val dob = binding.etDob.text?.toString().orEmpty().trim()
        val reg = binding.etRegNumber.text?.toString().orEmpty().trim().uppercase()
        val email = binding.etEmail.text?.toString().orEmpty().trim()
        val password = binding.etPassword.text?.toString().orEmpty()
        val phone = binding.etPhone.text?.toString().orEmpty().trim()

        if (!NetworkUtils.isNetworkAvailable(this)) {
            showMessage("No internet connection. Please connect and try again.")
            return
        }
        val dept = selectedDept
        val sem = selectedSem
        when {
            name.length < 3 -> binding.etFullName.error = "Enter full name"
            !Validators.isValidCnic(cnic) -> binding.etCnic.error = "Format: #####-#######-#"
            !Validators.isValidDate(dob) -> binding.etDob.error = "Format: yyyy-MM-dd"
            !Validators.isValidRegistrationNumber(reg) -> binding.etRegNumber.error = "Invalid reg. number"
            !Validators.isValidEmail(email) -> binding.etEmail.error = "Enter valid email"
            !Validators.isValidPassword(password) -> binding.etPassword.error = "Min 6 characters"
            !Validators.isValidPhone(phone) -> binding.etPhone.error = "Enter valid phone"
            dept == null || sem == null -> showMessage("Departments/Semesters are not configured yet. Ask Finance Admin to add them first.")
            else -> {
                viewModel.selfRegisterStudent(
                    Student(
                        registrationNumber = reg,
                        fullName = name,
                        cnic = cnic,
                        dateOfBirth = dob,
                        email = email,
                        phone = phone,
                        departmentId = dept.id,
                        departmentName = dept.name,
                        semesterId = sem.id,
                        semesterName = sem.name,
                        semesterNumber = sem.termNumber,
                        admissionYear = Calendar.getInstance().get(Calendar.YEAR),
                        identityLocked = true,
                        status = AccountStatus.PENDING.key
                    ),
                    password
                )
            }
        }
    }
}
