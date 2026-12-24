package edu.ums.app.ui.attendance

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import edu.ums.app.R
import edu.ums.app.adapters.AttendanceMarkingAdapter
import edu.ums.app.adapters.BadgeTone
import edu.ums.app.adapters.EntityRowAdapter
import edu.ums.app.adapters.EntityRowItem
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityAttendanceBinding
import edu.ums.app.models.AttendanceRecord
import edu.ums.app.models.Course
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.IntentExtras
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DateTimeUtils
import edu.ums.app.viewmodels.AttendanceViewModel
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

class AttendanceManagementActivity : BaseActivity() {

    private lateinit var binding: ActivityAttendanceBinding
    private val viewModel: AttendanceViewModel by viewModels()
    private lateinit var markingAdapter: AttendanceMarkingAdapter
    private lateinit var viewAdapter: EntityRowAdapter
    private var selectedDate = DateTimeUtils.todayIso()
    private var selectedCourse: Course? = null
    private var isTeacher = false
    private var isStudent = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.TEACHER, UserRole.HOD, UserRole.STUDENT) ?: return
        isTeacher = user.roleEnum() == UserRole.TEACHER
        isStudent = user.roleEnum() == UserRole.STUDENT

        binding = ActivityAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_attendance))

        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        markingAdapter = AttendanceMarkingAdapter(emptyList())
        viewAdapter = EntityRowAdapter(onClick = {})

        if (isStudent) {
            binding.controlsPanel.visibility = View.GONE
            binding.btnSaveAttendance.visibility = View.GONE
            binding.recyclerView.adapter = viewAdapter
            viewModel.loadStudentAttendance(user.uid)
        } else {
            binding.recyclerView.adapter = if (isTeacher) markingAdapter else viewAdapter
            binding.btnSaveAttendance.visibility = if (isTeacher) View.VISIBLE else View.GONE
            binding.btnPickDate.text = selectedDate
            binding.btnPickDate.setOnClickListener { openDatePicker() }
            binding.btnLoadSheet.setOnClickListener {
                val course = selectedCourse
                if (course == null) showMessage("Select a course first.") else viewModel.loadAttendanceSheet(course, selectedDate)
            }
            binding.btnSaveAttendance.setOnClickListener {
                val records = markingAdapter.getCurrentRecords()
                if (records.isEmpty()) showMessage("No students enrolled in this course.") else viewModel.saveAttendance(records)
            }
            viewModel.loadCourses(user.roleEnum()!!, user.uid, user.departmentId)
        }

        observe()
    }

    private fun openDatePicker() {
        val cal = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, year, month, day ->
                selectedDate = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
                binding.btnPickDate.text = selectedDate
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun observe() {
        val preselectCourseId = intent.getStringExtra(IntentExtras.COURSE_ID).orEmpty()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.courses.collect { list ->
                        if (list.isEmpty()) return@collect
                        binding.actvCourse.setAdapter(
                            ArrayAdapter(
                                this@AttendanceManagementActivity,
                                android.R.layout.simple_dropdown_item_1line,
                                list.map { "${it.code} — ${it.title}" }
                            )
                        )
                        val initial = list.firstOrNull { it.id == preselectCourseId } ?: list.first()
                        selectedCourse = initial
                        binding.actvCourse.setText("${initial.code} — ${initial.title}", false)
                        binding.actvCourse.setOnItemClickListener { _, _, pos, _ ->
                            selectedCourse = list[pos]
                        }
                        viewModel.loadAttendanceSheet(initial, selectedDate)
                    }
                }
                launch {
                    viewModel.sheetState.collect { state ->
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> renderRecords(state.data)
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

    private fun renderRecords(records: List<AttendanceRecord>) {
        binding.tvEmpty.visibility = if (records.isEmpty()) View.VISIBLE else View.GONE
        if (isTeacher) {
            markingAdapter.updateList(records)
            binding.tvSummaryBanner.visibility = View.VISIBLE
            binding.tvSummaryBanner.text = "${records.size} student(s) loaded for $selectedDate"
        } else {
            val total = records.size
            val attended = records.count { it.status == AttendanceRecord.STATUS_PRESENT || it.status == AttendanceRecord.STATUS_LATE }
            val pct = if (total == 0) 0.0 else attended * 100.0 / total
            binding.tvSummaryBanner.visibility = View.VISIBLE
            binding.tvSummaryBanner.text =
                "Overall Attendance: ${String.format(Locale.US, "%.1f%%", pct)} ($attended / $total classes)"
            viewAdapter.submitList(
                records.map { r ->
                    val tone = when (r.status) {
                        AttendanceRecord.STATUS_PRESENT -> BadgeTone.SUCCESS
                        AttendanceRecord.STATUS_LATE -> BadgeTone.WARNING
                        else -> BadgeTone.ERROR
                    }
                    EntityRowItem(
                        id = r.id,
                        primary = if (isStudent) "${r.courseCode} — ${r.courseTitle}" else "${r.studentName} (${r.registrationNumber})",
                        secondary = "Date: ${DateTimeUtils.formatIsoToDisplay(r.date)}",
                        badge = r.status,
                        badgeTone = tone
                    )
                }
            )
        }
    }
}
