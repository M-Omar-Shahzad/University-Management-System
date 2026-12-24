package edu.ums.app.ui.results

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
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
import edu.ums.app.databinding.DialogMarksEntryBinding
import edu.ums.app.models.Course
import edu.ums.app.models.ResultRecord
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.IntentExtras
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.Constants
import edu.ums.app.utils.GradeCalculator
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.ResultViewModel
import kotlinx.coroutines.launch
import java.util.Locale

class MarksResultsActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: ResultViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private var results: List<ResultRecord> = emptyList()
    private var selectedCourse: Course? = null
    private var isTeacher = false
    private var isStudent = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.TEACHER, UserRole.HOD, UserRole.STUDENT) ?: return
        isTeacher = user.roleEnum() == UserRole.TEACHER
        isStudent = user.roleEnum() == UserRole.STUDENT

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_results))

        adapter = EntityRowAdapter(onClick = { item ->
            val record = results.firstOrNull { it.id == item.id } ?: return@EntityRowAdapter
            if (isTeacher) {
                showMarksEntryDialog(record)
            }
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        if (!isStudent) {
            binding.actionBar.visibility = View.VISIBLE
            binding.btnActionPrimary.text = "Select Course"
            binding.btnActionSecondary.visibility = View.GONE
            binding.btnActionPrimary.setOnClickListener { showCoursePickerDialog() }
        }

        binding.etSearch.doAfterTextChanged { render(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener {
            if (isStudent) {
                viewModel.loadStudentResults(user.uid)
            } else {
                selectedCourse?.let { viewModel.loadCourseResultsSheet(it) }
            }
        }

        observe()
        if (isStudent) {
            viewModel.loadStudentResults(user.uid)
        } else {
            viewModel.loadCourses(user.roleEnum()!!, user.uid, user.departmentId)
        }
    }

    private fun observe() {
        val preselect = intent.getStringExtra(IntentExtras.COURSE_ID).orEmpty()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.courses.collect { list ->
                        if (list.isNotEmpty() && selectedCourse == null) {
                            selectedCourse = list.firstOrNull { it.id == preselect } ?: list.first()
                            binding.btnActionPrimary.text = "Course: ${selectedCourse?.code}"
                            selectedCourse?.let { viewModel.loadCourseResultsSheet(it) }
                        }
                    }
                }
                launch {
                    viewModel.resultsState.collect { state ->
                        binding.swipeRefresh.isRefreshing = state is Resource.Loading
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> {
                                results = state.data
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

    private fun showCoursePickerDialog() {
        val list = viewModel.courses.value
        if (list.isEmpty()) {
            showMessage("No courses available.")
            return
        }
        val labels = list.map { "${it.code} — ${it.title}" }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle("Select Course")
            .setItems(labels) { _, idx ->
                selectedCourse = list[idx]
                binding.btnActionPrimary.text = "Course: ${selectedCourse?.code}"
                viewModel.loadCourseResultsSheet(list[idx])
            }
            .show()
    }

    private fun render(query: String) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) results else results.filter {
            it.studentName.lowercase().contains(q) ||
                it.registrationNumber.lowercase().contains(q) ||
                it.courseCode.lowercase().contains(q)
        }
        binding.tvSummaryBanner.visibility = View.VISIBLE
        binding.tvSummaryBanner.text = if (isStudent) {
            "CGPA: ${String.format(Locale.US, "%.2f", GradeCalculator.calculateCgpa(results))} • ${filtered.size} course result(s)"
        } else {
            val avg = if (filtered.isEmpty()) 0.0 else filtered.map { it.totalMarks }.average()
            "${selectedCourse?.code.orEmpty()} • ${filtered.size} student(s) • Class Avg: ${String.format(Locale.US, "%.1f", avg)}/100"
        }
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { r ->
                val tone = when {
                    r.grade.startsWith("A") || r.grade.startsWith("B") -> BadgeTone.SUCCESS
                    r.grade.startsWith("C") || r.grade == "D" -> BadgeTone.WARNING
                    else -> BadgeTone.ERROR
                }
                EntityRowItem(
                    id = r.id,
                    primary = if (isStudent) "${r.courseCode} — ${r.courseTitle}" else "${r.studentName} (${r.registrationNumber})",
                    secondary = "Mid ${r.midtermMarks} • Quiz/Assg ${r.assignmentMarks} • Final ${r.finalMarks}",
                    tertiary = "Total: ${r.totalMarks}/100 • GPA ${String.format(Locale.US, "%.2f", r.gpaPoint)}",
                    badge = r.grade,
                    badgeTone = tone
                )
            }
        )
    }

    private fun showMarksEntryDialog(record: ResultRecord) {
        val d = DialogMarksEntryBinding.inflate(LayoutInflater.from(this))
        d.tvStudentHeader.text = "${record.studentName} (${record.registrationNumber})\n${record.courseCode}"
        d.etMidterm.setText(record.midtermMarks.toString())
        d.etAssignment.setText(record.assignmentMarks.toString())
        d.etFinal.setText(record.finalMarks.toString())
        d.etRemarks.setText(record.remarks)

        MaterialAlertDialogBuilder(this)
            .setTitle("Upload / Update Marks")
            .setView(d.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Publish") { _, _ ->
                val mid = d.etMidterm.text?.toString().orEmpty().toDoubleOrNull() ?: -1.0
                val assg = d.etAssignment.text?.toString().orEmpty().toDoubleOrNull() ?: -1.0
                val fin = d.etFinal.text?.toString().orEmpty().toDoubleOrNull() ?: -1.0
                if (!Validators.isValidMarks(mid, Constants.MAX_MIDTERM_MARKS) ||
                    !Validators.isValidMarks(assg, Constants.MAX_ASSIGNMENT_MARKS) ||
                    !Validators.isValidMarks(fin, Constants.MAX_FINAL_MARKS)
                ) {
                    showMessage("Marks out of range: Midterm 0-30, Assignment 0-20, Final 0-50.")
                    return@setPositiveButton
                }
                viewModel.saveResult(
                    record.copy(
                        midtermMarks = mid,
                        assignmentMarks = assg,
                        finalMarks = fin,
                        remarks = d.etRemarks.text?.toString().orEmpty().trim(),
                        status = ResultRecord.STATUS_PUBLISHED
                    ),
                    selectedCourse
                )
            }
            .show()
    }
}
