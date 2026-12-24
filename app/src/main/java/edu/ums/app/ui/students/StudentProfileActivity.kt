package edu.ums.app.ui.students

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.LinearLayout
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import edu.ums.app.R
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityStudentProfileBinding
import edu.ums.app.models.Student
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.IntentExtras
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DateTimeUtils
import edu.ums.app.utils.DialogHelper
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.StudentViewModel
import kotlinx.coroutines.launch

class StudentProfileActivity : BaseActivity() {

    private lateinit var binding: ActivityStudentProfileBinding
    private val viewModel: StudentViewModel by viewModels()
    private var loadedStudent: Student? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(
            UserRole.FINANCE_ADMIN,
            UserRole.HOD,
            UserRole.TEACHER,
            UserRole.STUDENT
        ) ?: return

        binding = ActivityStudentProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_student_profile))

        val requestedId = intent.getStringExtra(IntentExtras.STUDENT_ID).orEmpty()
        val effectiveStudentId = if (user.roleEnum() == UserRole.STUDENT) {
            user.referenceId.ifBlank { user.uid }
        } else {
            requestedId
        }

        if (effectiveStudentId.isBlank()) {
            showMessage("Student identifier missing.")
            finish()
            return
        }

        val isAdmin = user.roleEnum() == UserRole.FINANCE_ADMIN
        val isOwnStudent = user.roleEnum() == UserRole.STUDENT
        binding.etPhone.isEnabled = isAdmin || isOwnStudent
        binding.btnSavePhone.visibility = if (isAdmin || isOwnStudent) View.VISIBLE else View.GONE
        binding.btnAdminEditAcademic.visibility = if (isAdmin) View.VISIBLE else View.GONE
        binding.btnDeleteStudent.visibility = if (isAdmin) View.VISIBLE else View.GONE

        binding.btnSavePhone.setOnClickListener {
            val student = loadedStudent ?: return@setOnClickListener
            val phone = binding.etPhone.text?.toString().orEmpty().trim()
            if (!Validators.isValidPhone(phone)) {
                binding.etPhone.error = "Enter a valid phone number."
                return@setOnClickListener
            }
            if (isOwnStudent) {
                viewModel.updateOwnPhone(student.id, phone)
            } else if (isAdmin) {
                viewModel.updateStudentAcademicInfo(
                    studentId = student.id,
                    phone = phone,
                    departmentId = student.departmentId,
                    departmentName = student.departmentName,
                    semesterId = student.semesterId,
                    semesterName = student.semesterName,
                    semesterNumber = student.semesterNumber,
                    status = student.status
                )
            }
        }

        binding.btnApproveStudent.setOnClickListener {
            val student = loadedStudent ?: return@setOnClickListener
            DialogHelper.confirm(
                this,
                "Approve Student Account",
                "Activate ${student.fullName} (${student.registrationNumber}) so they can sign in?",
                positiveLabel = "Approve"
            ) {
                viewModel.approveStudent(student.id)
            }
        }

        binding.btnAdminEditAcademic.setOnClickListener {
            loadedStudent?.let { showAdminAcademicEditDialog(it) }
        }

        binding.btnDeleteStudent.setOnClickListener {
            val student = loadedStudent ?: return@setOnClickListener
            DialogHelper.confirm(
                this,
                "Remove Student Record",
                "Remove ${student.fullName} (${student.registrationNumber}) and deactivate their login account?",
                positiveLabel = "Remove"
            ) {
                viewModel.deleteStudent(student.id)
                finish()
            }
        }

        observeState()
        if (isAdmin) viewModel.loadLookups()
        viewModel.loadStudentById(effectiveStudentId)
    }

    private fun observeState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.studentDetailState.collect { state ->
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> bindStudent(state.data)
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

    private fun bindStudent(s: Student) {
        loadedStudent = s
        binding.tvHeaderName.text = s.fullName
        binding.tvHeaderReg.text = s.registrationNumber
        binding.tvHeaderStatus.text = s.status

        // Permanently locked identity fields
        binding.tvFullName.text = s.fullName
        binding.tvCnic.text = s.cnic
        binding.tvDob.text = DateTimeUtils.formatIsoToDisplay(s.dateOfBirth)
        binding.tvRegNumber.text = s.registrationNumber

        binding.tvDepartment.text = "Department: ${s.departmentName}"
        binding.tvSemester.text = "Semester: ${s.semesterName} (Term ${s.semesterNumber})"
        binding.tvEmail.text = "Email: ${s.email}"
        binding.etPhone.setText(s.phone)
        val isAdmin = currentUser?.roleEnum() == UserRole.FINANCE_ADMIN
        binding.btnApproveStudent.visibility =
            if (isAdmin && s.status == "PENDING") View.VISIBLE else View.GONE
    }

    private fun showAdminAcademicEditDialog(student: Student) {
        val depts = viewModel.departments.value
        val sems = viewModel.semesters.value
        val statuses = listOf("ACTIVE", "SUSPENDED", "INACTIVE")

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 16)
        }
        val actvDept = AutoCompleteTextView(this).apply {
            hint = "Department"
            inputType = 0
            setAdapter(ArrayAdapter(this@StudentProfileActivity, android.R.layout.simple_dropdown_item_1line, depts.map { it.name }))
            setText(student.departmentName, false)
        }
        val actvSem = AutoCompleteTextView(this).apply {
            hint = "Semester"
            inputType = 0
            setAdapter(ArrayAdapter(this@StudentProfileActivity, android.R.layout.simple_dropdown_item_1line, sems.map { it.name }))
            setText(student.semesterName, false)
        }
        val actvStatus = AutoCompleteTextView(this).apply {
            hint = "Account Status"
            inputType = 0
            setAdapter(ArrayAdapter(this@StudentProfileActivity, android.R.layout.simple_dropdown_item_1line, statuses))
            setText(student.status, false)
        }
        val etPhone = TextInputEditText(this).apply {
            hint = "Phone Number"
            setText(student.phone)
        }
        container.addView(actvDept)
        container.addView(actvSem)
        container.addView(actvStatus)
        container.addView(etPhone)

        var selectedDeptId = student.departmentId
        var selectedDeptName = student.departmentName
        var selectedSemId = student.semesterId
        var selectedSemName = student.semesterName
        var selectedSemNum = student.semesterNumber
        var selectedStatus = student.status

        actvDept.setOnItemClickListener { _, _, pos, _ ->
            selectedDeptId = depts[pos].id
            selectedDeptName = depts[pos].name
        }
        actvSem.setOnItemClickListener { _, _, pos, _ ->
            selectedSemId = sems[pos].id
            selectedSemName = sems[pos].name
            selectedSemNum = sems[pos].termNumber
        }
        actvStatus.setOnItemClickListener { _, _, pos, _ ->
            selectedStatus = statuses[pos]
        }

        MaterialAlertDialogBuilder(this)
            .setTitle("Edit Academic / Status")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Update") { _, _ ->
                viewModel.updateStudentAcademicInfo(
                    studentId = student.id,
                    phone = etPhone.text?.toString().orEmpty().trim().ifBlank { student.phone },
                    departmentId = selectedDeptId,
                    departmentName = selectedDeptName,
                    semesterId = selectedSemId,
                    semesterName = selectedSemName,
                    semesterNumber = selectedSemNum,
                    status = selectedStatus
                )
            }
            .show()
    }
}
