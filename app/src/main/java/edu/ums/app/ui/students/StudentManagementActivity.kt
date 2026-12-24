package edu.ums.app.ui.students

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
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
import edu.ums.app.repositories.StudentRepository
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DialogHelper
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.StudentViewModel
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Calendar

class StudentManagementActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: StudentViewModel by viewModels()
    private val studentRepo = StudentRepository()
    private lateinit var adapter: EntityRowAdapter
    private var allStudents: List<Student> = emptyList()
    private var statusFilter = "ALL"

    private val csvPickerLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) importCsvStudents(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.FINANCE_ADMIN, UserRole.HOD) ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar(binding.toolbar, getString(R.string.title_students))

        val isAdmin = user.roleEnum() == UserRole.FINANCE_ADMIN
        adapter = EntityRowAdapter(
            onClick = { item ->
                AppNavigator.openStudentProfile(this, item.id)
            },
            onLongClick = if (isAdmin) { item ->
                val student = allStudents.firstOrNull { it.id == item.id } ?: return@EntityRowAdapter
                if (student.status == "PENDING") {
                    DialogHelper.confirm(
                        this,
                        "Approve Student",
                        "Approve & activate ${student.fullName} (${student.registrationNumber})?",
                        positiveLabel = "Approve"
                    ) {
                        lifecycleScope.launch {
                            when (val res = studentRepo.approveStudent(student.id)) {
                                is Resource.Success -> {
                                    showMessage("${student.fullName} approved!")
                                    reloadForRole(user)
                                }
                                is Resource.Error -> showMessage(res.message)
                                Resource.Loading -> Unit
                            }
                        }
                    }
                }
            } else null
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        setupStatusFilters()

        // Only Finance Admin can register/import students
        if (isAdmin) {
            binding.fabAdd.visibility = View.VISIBLE
            binding.fabAdd.setOnClickListener { showRegisterStudentDialog() }
            binding.actionBar.visibility = View.VISIBLE
            binding.btnActionPrimary.text = "Import CSV"
            binding.btnActionSecondary.text = "CSV Format"
            binding.btnActionPrimary.setOnClickListener {
                csvPickerLauncher.launch(arrayOf("text/*", "text/csv", "application/csv", "application/octet-stream"))
            }
            binding.btnActionSecondary.setOnClickListener {
                DialogHelper.info(
                    this,
                    "CSV Bulk Import Format",
                    "Header row (optional) followed by comma-separated columns:\n\n" +
                        "fullName,cnic,dateOfBirth,registrationNumber,email,password,phone,departmentCode,semesterCode\n\n" +
                        "Example:\nAli Khan,35202-1234567-1,2004-05-19,CS-2026-001,ali@uni.edu,Pass1234,+923001234567,CS,F2026"
                )
            }
        }

        binding.etSearch.doAfterTextChanged { renderList(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { reloadForRole(user) }

        observeState()
        viewModel.loadLookups()
        reloadForRole(user)
    }

    private fun setupStatusFilters() {
        val statuses = listOf("ALL", "PENDING", "ACTIVE", "SUSPENDED")
        binding.filterScroll.visibility = View.VISIBLE
        binding.chipGroupFilters.removeAllViews()
        statuses.forEach { st ->
            val chip = Chip(this).apply {
                text = st
                isCheckable = true
                isChecked = st == statusFilter
                setOnClickListener {
                    statusFilter = st
                    renderList(binding.etSearch.text?.toString().orEmpty())
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun importCsvStudents(uri: Uri) {
        val departments = viewModel.departments.value
        val semesters = viewModel.semesters.value
        if (departments.isEmpty() || semesters.isEmpty()) {
            showMessage("Create at least one Department and Semester before CSV import.")
            return
        }
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            var imported = 0
            var failed = 0
            val firstError = StringBuilder()
            try {
                val input = contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("Could not open selected CSV file.")
                val lines = BufferedReader(InputStreamReader(input)).use { it.readLines() }
                    .map { it.trim() }
                    .filter { it.isNotBlank() }

                for (line in lines) {
                    if (line.lowercase().startsWith("fullname,")) continue
                    val cols = line.split(",").map { it.trim().trim('"') }
                    if (cols.size < 9) {
                        failed++
                        if (firstError.isEmpty()) firstError.append("Expected 9 columns in row: $line")
                        continue
                    }
                    val dept = departments.firstOrNull {
                        it.code.equals(cols[7], ignoreCase = true) || it.name.equals(cols[7], ignoreCase = true)
                    } ?: departments.first()
                    val sem = semesters.firstOrNull {
                        it.code.equals(cols[8], ignoreCase = true) || it.name.equals(cols[8], ignoreCase = true)
                    } ?: semesters.first()

                    val student = Student(
                        fullName = cols[0],
                        cnic = cols[1],
                        dateOfBirth = cols[2],
                        registrationNumber = cols[3].uppercase(),
                        email = cols[4],
                        phone = cols[6],
                        departmentId = dept.id,
                        departmentName = dept.name,
                        semesterId = sem.id,
                        semesterName = sem.name,
                        semesterNumber = sem.termNumber,
                        admissionYear = Calendar.getInstance().get(Calendar.YEAR),
                        identityLocked = true
                    )
                    when (val res = studentRepo.registerStudent(this@StudentManagementActivity, student, cols[5])) {
                        is Resource.Success -> imported++
                        is Resource.Error -> {
                            failed++
                            if (firstError.isEmpty()) firstError.append(res.message)
                        }
                        Resource.Loading -> Unit
                    }
                }
            } catch (e: Exception) {
                failed++
                firstError.append(e.localizedMessage ?: "CSV parse error")
            }
            binding.progressBar.visibility = View.GONE
            val detail = if (firstError.isNotEmpty()) "\nFirst error: $firstError" else ""
            DialogHelper.info(
                this@StudentManagementActivity,
                "CSV Import Complete",
                "Imported: $imported student(s)\nSkipped/Failed: $failed$detail"
            )
            viewModel.loadAllStudents()
        }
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
        val filtered = allStudents.filter { s ->
            val matchesStatus = statusFilter == "ALL" || s.status == statusFilter
            val matchesQuery = q.isEmpty() ||
                s.fullName.lowercase().contains(q) ||
                s.registrationNumber.lowercase().contains(q) ||
                s.departmentName.lowercase().contains(q) ||
                s.email.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
        val pendingCount = allStudents.count { it.status == "PENDING" }
        binding.tvSummaryBanner.visibility = View.VISIBLE
        binding.tvSummaryBanner.text =
            "Showing ${filtered.size} student(s) • $pendingCount pending approval"
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { s ->
                val tone = when (s.status) {
                    "ACTIVE" -> BadgeTone.SUCCESS
                    "PENDING" -> BadgeTone.WARNING
                    else -> BadgeTone.ERROR
                }
                EntityRowItem(
                    id = s.id,
                    primary = s.fullName,
                    secondary = "${s.registrationNumber} • ${s.departmentName}",
                    tertiary = "${s.semesterName} • ${s.email}" + if (s.status == "PENDING") " (Long-press to approve)" else "",
                    badge = s.status,
                    badgeTone = tone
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
