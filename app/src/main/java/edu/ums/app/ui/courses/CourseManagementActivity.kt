package edu.ums.app.ui.courses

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
import edu.ums.app.databinding.DialogCourseFormBinding
import edu.ums.app.models.Course
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DialogHelper
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.CourseViewModel
import kotlinx.coroutines.launch

class CourseManagementActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: CourseViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private var courses: List<Course> = emptyList()
    private lateinit var currentRole: UserRole
    private lateinit var activeUser: User

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(
            UserRole.FINANCE_ADMIN,
            UserRole.HOD,
            UserRole.TEACHER,
            UserRole.STUDENT
        ) ?: return
        activeUser = user
        currentRole = user.roleEnum() ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_courses))

        val canManageCourses = currentRole == UserRole.HOD
        adapter = EntityRowAdapter(
            onClick = { row ->
                val course = courses.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                showCourseOptionsDialog(course)
            },
            onLongClick = if (canManageCourses) { row ->
                val course = courses.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                DialogHelper.confirm(this, "Delete Course", "Delete ${course.code} — ${course.title}?", "Delete") {
                    viewModel.deleteCourse(course.id, currentRole, activeUser.uid, activeUser.departmentId)
                }
            } else null
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        if (canManageCourses) {
            binding.fabAdd.visibility = View.VISIBLE
            binding.fabAdd.setOnClickListener { showCourseFormDialog(null) }
        }

        binding.etSearch.doAfterTextChanged { render(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadCoursesForRole(currentRole, activeUser.uid, activeUser.departmentId)
        }

        observe()
        viewModel.loadLookups(currentRole, activeUser.departmentId)
        viewModel.loadCoursesForRole(currentRole, activeUser.uid, activeUser.departmentId)
    }

    private fun observe() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.coursesState.collect { state ->
                        binding.swipeRefresh.isRefreshing = state is Resource.Loading
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> {
                                courses = state.data
                                render(binding.etSearch.text?.toString().orEmpty())
                            }
                            is Resource.Error -> showMessage(state.message, binding.root)
                            Resource.Loading -> Unit
                        }
                    }
                }
                launch {
                    viewModel.actionState.collect { state ->
                        if (state is Resource.Success) {
                            showMessage(state.data, binding.root)
                            viewModel.clearActionState()
                        } else if (state is Resource.Error) {
                            showMessage(state.message, binding.root)
                            viewModel.clearActionState()
                        }
                    }
                }
            }
        }
    }

    private fun render(query: String) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) courses else courses.filter {
            it.code.lowercase().contains(q) ||
                it.title.lowercase().contains(q) ||
                it.teacherName.lowercase().contains(q)
        }
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { c ->
                EntityRowItem(
                    id = c.id,
                    primary = "${c.code} — ${c.title}",
                    secondary = "Instructor: ${c.teacherName.ifBlank { "Unassigned" }} • ${c.creditHours} Cr",
                    tertiary = "${c.semesterName} • ${c.schedule.ifBlank { "Schedule TBD" }}",
                    badge = "${c.creditHours} CR",
                    badgeTone = if (c.teacherUserId.isNotBlank()) BadgeTone.SUCCESS else BadgeTone.WARNING
                )
            }
        )
    }

    private fun showCourseOptionsDialog(course: Course) {
        val options = mutableListOf<String>()
        if (currentRole == UserRole.HOD) {
            options.add("Edit Course / Assign Teacher")
            options.add("Enroll Student in Course")
        }
        if (currentRole == UserRole.HOD || currentRole == UserRole.TEACHER) {
            options.add("Open Attendance")
            options.add("Open Marks & Results")
        }
        options.add("View Course Details")

        MaterialAlertDialogBuilder(this)
            .setTitle("${course.code} — ${course.title}")
            .setItems(options.toTypedArray()) { _, which ->
                when (options[which]) {
                    "Edit Course / Assign Teacher" -> showCourseFormDialog(course)
                    "Enroll Student in Course" -> showEnrollStudentDialog(course)
                    "Open Attendance" -> AppNavigator.openAttendance(this, course.id)
                    "Open Marks & Results" -> AppNavigator.openMarksResults(this, course.id)
                    "View Course Details" -> DialogHelper.info(
                        this,
                        "${course.code} — ${course.title}",
                        "Department: ${course.departmentName}\nSemester: ${course.semesterName}\nCredit Hours: ${course.creditHours}\nTeacher: ${course.teacherName.ifBlank { "Unassigned" }}\nSchedule: ${course.schedule.ifBlank { "TBD" }}"
                    )
                }
            }
            .show()
    }

    private fun showEnrollStudentDialog(course: Course) {
        val students = viewModel.students.value
        if (students.isEmpty()) {
            showMessage("No students available in your department.")
            return
        }
        val labels = students.map { "${it.fullName} (${it.registrationNumber})" }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle("Enroll Student in ${course.code}")
            .setItems(labels) { _, which ->
                viewModel.enrollStudent(students[which], course)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showCourseFormDialog(existing: Course?) {
        val departments = viewModel.departments.value.let { list ->
            if (currentRole == UserRole.HOD) list.filter { it.id == activeUser.departmentId } else list
        }
        val semesters = viewModel.semesters.value
        val teachers = viewModel.teachers.value
        if (departments.isEmpty() || semesters.isEmpty()) {
            showMessage("Department and Semester must be configured first.")
            return
        }

        val d = DialogCourseFormBinding.inflate(LayoutInflater.from(this))
        d.actvDepartment.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, departments.map { it.name }))
        d.actvSemester.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, semesters.map { it.name }))
        val teacherLabels = listOf("Unassigned") + teachers.map { "${it.fullName} (${it.designation})" }
        d.actvTeacher.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, teacherLabels))

        var selectedDept = departments.firstOrNull { it.id == existing?.departmentId } ?: departments.first()
        var selectedSem = semesters.firstOrNull { it.id == existing?.semesterId } ?: semesters.first()
        var selectedTeacherIdx = existing?.teacherId?.let { id ->
            val idx = teachers.indexOfFirst { it.id == id }
            if (idx >= 0) idx + 1 else 0
        } ?: 0

        d.actvDepartment.setText(selectedDept.name, false)
        d.actvSemester.setText(selectedSem.name, false)
        d.actvTeacher.setText(teacherLabels[selectedTeacherIdx], false)

        d.actvDepartment.setOnItemClickListener { _, _, pos, _ -> selectedDept = departments[pos] }
        d.actvSemester.setOnItemClickListener { _, _, pos, _ -> selectedSem = semesters[pos] }
        d.actvTeacher.setOnItemClickListener { _, _, pos, _ -> selectedTeacherIdx = pos }

        if (existing != null) {
            d.etCode.setText(existing.code)
            d.etTitle.setText(existing.title)
            d.etCredits.setText(existing.creditHours.toString())
            d.etSchedule.setText(existing.schedule)
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) "Add Course" else "Edit Course")
            .setView(d.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val code = d.etCode.text?.toString().orEmpty().trim().uppercase()
                val title = d.etTitle.text?.toString().orEmpty().trim()
                val credits = d.etCredits.text?.toString().orEmpty().toIntOrNull() ?: 3
                if (!Validators.isValidCourseCode(code) || title.length < 3 || credits !in 1..6) {
                    showMessage("Enter a valid course code (e.g. CS-301), title, and credits (1-6).")
                    return@setPositiveButton
                }
                val teacher = if (selectedTeacherIdx > 0) teachers[selectedTeacherIdx - 1] else null
                viewModel.saveCourse(
                    (existing ?: Course()).copy(
                        code = code,
                        title = title,
                        creditHours = credits,
                        departmentId = selectedDept.id,
                        departmentName = selectedDept.name,
                        semesterId = selectedSem.id,
                        semesterName = selectedSem.name,
                        semesterNumber = selectedSem.termNumber,
                        teacherId = teacher?.id.orEmpty(),
                        teacherUserId = teacher?.userId.orEmpty(),
                        teacherName = teacher?.fullName.orEmpty(),
                        schedule = d.etSchedule.text?.toString().orEmpty().trim()
                    ),
                    currentRole,
                    activeUser.uid,
                    activeUser.departmentId
                )
            }
            .show()
    }
}
