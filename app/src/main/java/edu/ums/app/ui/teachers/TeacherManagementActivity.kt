package edu.ums.app.ui.teachers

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
import edu.ums.app.databinding.DialogTeacherFormBinding
import edu.ums.app.models.Teacher
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.Constants
import edu.ums.app.utils.DialogHelper
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.TeacherViewModel
import kotlinx.coroutines.launch

class TeacherManagementActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: TeacherViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private var allTeachers: List<Teacher> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.FINANCE_ADMIN, UserRole.HOD) ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_teachers))

        val isAdmin = user.roleEnum() == UserRole.FINANCE_ADMIN
        adapter = EntityRowAdapter(
            onClick = { item ->
                val teacher = allTeachers.firstOrNull { it.id == item.id } ?: return@EntityRowAdapter
                if (isAdmin) {
                    showTeacherDialog(teacher)
                } else {
                    DialogHelper.info(
                        this,
                        teacher.fullName,
                        "Employee ID: ${teacher.employeeId}\nDesignation: ${teacher.designation}\nQualification: ${teacher.qualification.ifBlank { "—" }}\nEmail: ${teacher.email}\nPhone: ${teacher.phone}"
                    )
                }
            },
            onLongClick = if (isAdmin) { item ->
                val teacher = allTeachers.firstOrNull { it.id == item.id } ?: return@EntityRowAdapter
                DialogHelper.confirm(
                    this,
                    "Remove Faculty Member",
                    "Remove ${teacher.fullName} and deactivate their account?",
                    positiveLabel = "Remove"
                ) { viewModel.deleteTeacher(teacher) }
            } else null
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        if (isAdmin) {
            binding.fabAdd.visibility = View.VISIBLE
            binding.fabAdd.setOnClickListener { showTeacherDialog(null) }
        }

        binding.etSearch.doAfterTextChanged { renderList(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { reload(user) }

        observeState()
        viewModel.loadDepartments()
        reload(user)
    }

    private fun reload(user: User) {
        if (user.roleEnum() == UserRole.HOD) {
            viewModel.loadDepartmentTeachers(user.departmentId)
        } else {
            viewModel.loadAllTeachers()
        }
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.teachersState.collect { state ->
                        binding.swipeRefresh.isRefreshing = state is Resource.Loading
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> {
                                allTeachers = state.data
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
        val filtered = if (q.isEmpty()) allTeachers else allTeachers.filter {
            it.fullName.lowercase().contains(q) ||
                it.employeeId.lowercase().contains(q) ||
                it.departmentName.lowercase().contains(q)
        }
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { t ->
                EntityRowItem(
                    id = t.id,
                    primary = t.fullName,
                    secondary = "${t.designation} • ${t.departmentName}",
                    tertiary = "${t.employeeId} • ${t.email}",
                    badge = if (t.isHod) "HOD" else "FACULTY",
                    badgeTone = if (t.isHod) BadgeTone.WARNING else BadgeTone.INFO
                )
            }
        )
    }

    private fun showTeacherDialog(existing: Teacher?) {
        val departments = viewModel.departments.value
        if (departments.isEmpty()) {
            showMessage("Please create a Department first.", binding.root)
            return
        }
        val d = DialogTeacherFormBinding.inflate(LayoutInflater.from(this))
        d.actvDesignation.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, Constants.DESIGNATIONS)
        )
        d.actvDepartment.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, departments.map { it.name })
        )

        var selectedDept = departments.firstOrNull { it.id == existing?.departmentId } ?: departments.first()
        d.actvDepartment.setText(selectedDept.name, false)
        d.actvDepartment.setOnItemClickListener { _, _, pos, _ -> selectedDept = departments[pos] }

        if (existing != null) {
            d.etFullName.setText(existing.fullName)
            d.etEmployeeId.setText(existing.employeeId)
            d.etEmployeeId.isEnabled = false
            d.etEmail.setText(existing.email)
            d.etEmail.isEnabled = false
            d.tilPassword.visibility = View.GONE
            d.etPhone.setText(existing.phone)
            d.actvDesignation.setText(existing.designation, false)
            d.etQualification.setText(existing.qualification)
            d.switchIsHod.isChecked = existing.isHod
        } else {
            d.actvDesignation.setText("Lecturer", false)
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) "Add Teacher / HOD" else "Edit Teacher")
            .setView(d.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val name = d.etFullName.text?.toString().orEmpty().trim()
                val empId = d.etEmployeeId.text?.toString().orEmpty().trim().uppercase()
                val email = d.etEmail.text?.toString().orEmpty().trim()
                val password = d.etPassword.text?.toString().orEmpty()
                val phone = d.etPhone.text?.toString().orEmpty().trim()
                val designation = d.actvDesignation.text?.toString().orEmpty().ifBlank { "Lecturer" }
                val qualification = d.etQualification.text?.toString().orEmpty().trim()
                val isHod = d.switchIsHod.isChecked

                when {
                    name.length < 3 -> d.etFullName.error = "Enter full name"
                    empId.length < 3 -> d.etEmployeeId.error = "Enter employee ID"
                    existing == null && !Validators.isValidEmail(email) -> d.etEmail.error = "Enter valid email"
                    existing == null && !Validators.isValidPassword(password) -> d.etPassword.error = "Min 6 characters"
                    !Validators.isValidPhone(phone) -> d.etPhone.error = "Enter valid phone"
                    else -> {
                        if (existing == null) {
                            viewModel.registerTeacher(
                                this,
                                Teacher(
                                    employeeId = empId,
                                    fullName = name,
                                    email = email,
                                    phone = phone,
                                    designation = designation,
                                    qualification = qualification,
                                    departmentId = selectedDept.id,
                                    departmentName = selectedDept.name,
                                    isHod = isHod
                                ),
                                password
                            )
                        } else {
                            viewModel.updateTeacher(
                                existing.copy(
                                    fullName = name,
                                    phone = phone,
                                    designation = designation,
                                    qualification = qualification,
                                    departmentId = selectedDept.id,
                                    departmentName = selectedDept.name,
                                    isHod = isHod
                                )
                            )
                        }
                        dialog.dismiss()
                    }
                }
            }
        }
        dialog.show()
    }
}
