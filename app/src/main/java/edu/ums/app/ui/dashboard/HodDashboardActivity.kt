package edu.ums.app.ui.dashboard

import android.os.Bundle
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import edu.ums.app.R
import edu.ums.app.adapters.QuickActionAdapter
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityDashboardBinding
import edu.ums.app.models.QuickAction
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.viewmodels.DashboardViewModel
import kotlinx.coroutines.launch
import java.util.Locale

class HodDashboardActivity : BaseActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.HOD) ?: return

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = getString(R.string.title_hod_dashboard)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_notifications -> { AppNavigator.openNotifications(this); true }
                R.id.action_profile -> { AppNavigator.openUserProfile(this); true }
                else -> false
            }
        }

        binding.tvRoleBadge.text = "HEAD OF DEPARTMENT"
        binding.tvGreeting.text = "Welcome, ${user.fullName}"
        binding.tvHeroSubtitle.text = user.departmentName.ifBlank { "Assigned Department Scope" }

        binding.tvStat1Label.text = "Dept. Students"
        binding.tvStat2Label.text = "Dept. Teachers"
        binding.tvStat3Label.text = "Courses"
        binding.tvStat4Label.text = "Avg. GPA"

        val actions = listOf(
            QuickAction("courses", "Manage Courses", "Assign faculty & enroll", R.drawable.ic_course, R.color.role_hod),
            QuickAction("students", "Dept. Students", "Profiles & roster", R.drawable.ic_students, R.color.ums_primary),
            QuickAction("teachers", "Dept. Teachers", "Faculty directory", R.drawable.ic_school, R.color.role_teacher),
            QuickAction("attendance", "Attendance", "Monitor records", R.drawable.ic_attendance, R.color.status_success),
            QuickAction("results", "Academic Records", "Grades & GPA", R.drawable.ic_results, R.color.ums_tertiary),
            QuickAction("semesters", "Semesters", "Term overview", R.drawable.ic_calendar, R.color.role_student),
            QuickAction("announcements", "Announcements", "Dept. notices", R.drawable.ic_announcement, R.color.ums_secondary),
            QuickAction("settings", "Settings", "Theme & account", R.drawable.ic_settings, R.color.ums_text_secondary)
        )
        binding.rvQuickActions.layoutManager = GridLayoutManager(this, 2)
        binding.rvQuickActions.adapter = QuickActionAdapter(actions) { action ->
            when (action.id) {
                "courses" -> AppNavigator.openCourseManagement(this)
                "students" -> AppNavigator.openStudentManagement(this)
                "teachers" -> AppNavigator.openTeacherManagement(this)
                "attendance" -> AppNavigator.openAttendance(this)
                "results" -> AppNavigator.openMarksResults(this)
                "semesters" -> AppNavigator.openSemesterManagement(this)
                "announcements" -> AppNavigator.openAnnouncements(this)
                "settings" -> AppNavigator.openSettings(this)
            }
        }

        binding.bottomNav.inflateMenu(R.menu.menu_bottom_hod)
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_courses -> { AppNavigator.openCourseManagement(this); false }
                R.id.nav_students -> { AppNavigator.openStudentManagement(this); false }
                R.id.nav_results -> { AppNavigator.openMarksResults(this); false }
                R.id.nav_settings -> { AppNavigator.openSettings(this); false }
                else -> false
            }
        }

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadHodDashboard(user.uid, user.departmentId, user.departmentName)
        }
        observeDashboard()
        viewModel.loadHodDashboard(user.uid, user.departmentId, user.departmentName)
    }

    private fun observeDashboard() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.hodState.collect { state ->
                    binding.swipeRefresh.isRefreshing = state is Resource.Loading
                    when (state) {
                        is Resource.Success -> {
                            val d = state.data
                            binding.tvStat1Value.text = d.totalStudents.toString()
                            binding.tvStat2Value.text = d.totalTeachers.toString()
                            binding.tvStat3Value.text = d.totalCourses.toString()
                            binding.tvStat4Value.text = String.format(Locale.US, "%.2f", d.averageGpa)
                            binding.tvHeroSubtitle.text =
                                "${d.departmentName} • ${d.totalEnrollments} enrollments • ${String.format(Locale.US, "%.0f%%", d.averageAttendancePercent)} avg attendance"
                        }
                        is Resource.Error -> showMessage(state.message, binding.root)
                        Resource.Loading -> Unit
                    }
                }
            }
        }
    }
}
