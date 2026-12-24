package edu.ums.app.ui.students

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import edu.ums.app.R
import edu.ums.app.adapters.BadgeTone
import edu.ums.app.adapters.EntityRowAdapter
import edu.ums.app.adapters.EntityRowItem
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityListManagementBinding
import edu.ums.app.databinding.DialogStudentFormBinding
import edu.ums.app.models.Student
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.StudentViewModel
import kotlinx.coroutines.launch
import java.util.Calendar

class StudentManagementActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: StudentViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private var allStudents: List<Student> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.FINANCE_ADMIN, UserRole.HOD) ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar(binding.toolbar, getString(R.string.title_students))

        adapter = EntityRowAdapter(onClick = { item ->
            AppNavigator.openStudentProfile(this, item.id)
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        // Only Finance Admin can register new students
        if (user.roleEnum() == UserRole.FINANCE_ADMIN) {
            binding.fabAdd.visibility = View.VISIBLE
            binding.fabAdd.setOnClickListener { showRegisterStudentDialog() }
        }

        binding.etSearch.doAfterTextChanged { renderList(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { reloadForRole(user) }

        observeState()
        viewModel.loadLookups()
        reloadForRole(user)
    }

    private fun reloadForRole(user: User) {
        if (user.roleEnum() == UserRole.HOD) {
            viewModel.loadDepartmentStudents(user.departmentId)
        } else {
            viewModel.loadAllStudents()
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.studentsState.collect { state ->
                        binding.swipeRefresh.isRefreshing = state is Resource.Loading
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> {
                                allStudents = state.data
                                renderList(binding.etSearch.text?.toString().orEmpty())
                            }
                            is Resource.Error -> showMessage(state.message, binding.root)
                            Resource.Loading -> Unit
                        }
                    }
                }
                launch {
                    viewModel.actionState.collect { state ->
                        when (state) {
                            is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                            is Resource.Success -> {
                                binding.progressBar.visibility = View.GONE
                                showMessage(state.data, binding.root)
                                viewModel.clearActionState()
                            }
                            is Resource.Error -> {
                                binding.progressBar.visibility = View.GONE
                                showMessage(state.message, binding.root)
                                viewModel.clearActionState()
                            }
                            null -> Unit
                        }
                    }
                }
            }
        }
    }

    private fun renderList(query: String) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) allStudents else allStudents.filter {
            it.fullName.lowercase().contains(q) ||
                it.registrationNumber.lowercase().contains(q) ||
                it.departmentName.lowercase().contains(q) ||
                it.email.lowercase().contains(q)
        }
        binding.tvSummaryBanner.visibility = View.VISIBLE
        binding.tvSummaryBanner.text = "Showing ${filtered.size} student(s) • Search by name, reg. no, or department"
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { s ->
                EntityRowItem(
                    id = s.id,
                    primary = s.fullName,
                    secondary = "${s.registrationNumber} • ${s.departmentName}",
                    tertiary = "${s.semesterName} • ${s.email}",
                    badge = s.status,
                    badgeTone = if (s.status == "ACTIVE") BadgeTone.SUCCESS else BadgeTone.WARNING
                )
            }
        )
    }

    private fun showRegisterStudentDialog() {
        val departments = viewModel.departments.value
        val semesters = viewModel.semesters.value
        if (departments.isEmpty() || semesters.isEmpty()) {
            showMessage("Please create at least one Department and Semester first.", binding.root)
            return
        }

        val dialogBinding = DialogStudentFormBinding.inflate(LayoutInflater.from(this))
        dialogBinding.actvDepartment.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, departments.map { it.name })
        )
        dialogBinding.actvSemester.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, semesters.map { it.name })
        )

        var selectedDept = departments.first()
        var selectedSem = semesters.first()
        dialogBinding.actvDepartment.setText(selectedDept.name, false)
        dialogBinding.actvSemester.setText(selectedSem.name, false)

        dialogBinding.actvDepartment.setOnItemClickListener { _, _, position, _ ->
            selectedDept = departments[position]
        }
        dialogBinding.actvSemester.setOnItemClickListener { _, _, position, _ ->
            selectedSem = semesters[position]
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle("Register New Student")
            .setView(dialogBinding.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Register", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = dialogBinding.etFullName.text?.toString().orEmpty().trim()
                val cnic = dialogBinding.etCnic.text?.toString().orEmpty().trim()
                val dob = dialogBinding.etDob.text?.toString().orEmpty().trim()
                val reg = dialogBinding.etRegNumber.text?.toString().orEmpty().trim().uppercase()
                val email = dialogBinding.etEmail.text?.toString().orEmpty().trim()
                val password = dialogBinding.etPassword.text?.toString().orEmpty()
                val phone = dialogBinding.etPhone.text?.toString().orEmpty().trim()

                when {
                    name.length < 3 -> dialogBinding.etFullName.error = "Enter full name"
                    !Validators.isValidCnic(cnic) -> dialogBinding.etCnic.error = "Format: #####-#######-#"
                    !Validators.isValidDate(dob) -> dialogBinding.etDob.error = "Format: yyyy-MM-dd"
                    !Validators.isValidRegistrationNumber(reg) -> dialogBinding.etRegNumber.error = "Invalid reg. number"
                    !Validators.isValidEmail(email) -> dialogBinding.etEmail.error = "Enter valid email"
                    !Validators.isValidPassword(password) -> dialogBinding.etPassword.error = "Min 6 characters"
                    !Validators.isValidPhone(phone) -> dialogBinding.etPhone.error = "Enter valid phone"
                    else -> {
                        val student = Student(
                            registrationNumber = reg,
                            fullName = name,
                            cnic = cnic,
                            dateOfBirth = dob,
                            email = email,
                            phone = phone,
                            departmentId = selectedDept.id,
                            departmentName = selectedDept.name,
                            semesterId = selectedSem.id,
                            semesterName = selectedSem.name,
                            semesterNumber = selectedSem.termNumber,
                            admissionYear = Calendar.getInstance().get(Calendar.YEAR),
                            identityLocked = true
                        )
                        viewModel.registerStudent(this, student, password)
                        dialog.dismiss()
                    }
                }
            }
        }
        dialog.show()
    }
}
