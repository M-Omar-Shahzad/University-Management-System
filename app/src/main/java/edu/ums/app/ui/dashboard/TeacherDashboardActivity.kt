package edu.ums.app.ui.dashboard

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import edu.ums.app.R
import edu.ums.app.adapters.BadgeTone
import edu.ums.app.adapters.EntityRowAdapter
import edu.ums.app.adapters.EntityRowItem
import edu.ums.app.adapters.QuickActionAdapter
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityDashboardBinding
import edu.ums.app.models.QuickAction
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.viewmodels.DashboardViewModel
import kotlinx.coroutines.launch

class TeacherDashboardActivity : BaseActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val viewModel: DashboardViewModel by viewModels()
    private lateinit var scheduleAdapter: EntityRowAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.TEACHER) ?: return

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = getString(R.string.title_teacher_dashboard)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_notifications -> { AppNavigator.openNotifications(this); true }
                R.id.action_profile -> { AppNavigator.openUserProfile(this); true }
                else -> false
            }
        }

        binding.tvRoleBadge.text = "FACULTY / TEACHER"
        binding.tvGreeting.text = "Welcome, ${user.fullName}"
        binding.tvHeroSubtitle.text = user.departmentName.ifBlank { "Assigned Courses Only" }

        binding.tvStat1Label.text = "Assigned Courses"
        binding.tvStat2Label.text = "Enrolled Students"
        binding.tvStat3Label.text = "Unread Alerts"
        binding.tvStat4Label.text = "Department"

        val actions = listOf(
            QuickAction("courses", "My Courses", "Schedules & rosters", R.drawable.ic_course, R.color.role_teacher),
            QuickAction("attendance", "Mark Attendance", "Daily class register", R.drawable.ic_attendance, R.color.status_success),
            QuickAction("results", "Upload Marks", "Mid, quiz & final", R.drawable.ic_results, R.color.ums_tertiary),
            QuickAction("announcements", "Announcements", "Class & dept. notices", R.drawable.ic_announcement, R.color.ums_secondary),
            QuickAction("semesters", "Semesters", "Academic calendar", R.drawable.ic_calendar, R.color.role_student),
            QuickAction("settings", "Settings", "Theme & account", R.drawable.ic_settings, R.color.ums_text_secondary)
        )
        binding.rvQuickActions.layoutManager = GridLayoutManager(this, 2)
        binding.rvQuickActions.adapter = QuickActionAdapter(actions) { action ->
            when (action.id) {
                "courses" -> AppNavigator.openCourseManagement(this)
                "attendance" -> AppNavigator.openAttendance(this)
                "results" -> AppNavigator.openMarksResults(this)
                "announcements" -> AppNavigator.openAnnouncements(this)
                "semesters" -> AppNavigator.openSemesterManagement(this)
                "settings" -> AppNavigator.openSettings(this)
            }
        }

        binding.tvSecondaryTitle.visibility = View.VISIBLE
        binding.tvSecondaryTitle.text = "Assigned Course Schedules"
        binding.rvSecondary.visibility = View.VISIBLE
        scheduleAdapter = EntityRowAdapter(onClick = { item ->
            AppNavigator.openCourseManagement(this, item.id)
        })
        binding.rvSecondary.layoutManager = LinearLayoutManager(this)
        binding.rvSecondary.adapter = scheduleAdapter

        binding.bottomNav.inflateMenu(R.menu.menu_bottom_teacher)
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_courses -> { AppNavigator.openCourseManagement(this); false }
                R.id.nav_attendance -> { AppNavigator.openAttendance(this); false }
                R.id.nav_results -> { AppNavigator.openMarksResults(this); false }
                R.id.nav_profile -> { AppNavigator.openUserProfile(this); false }
                else -> false
            }
        }

        binding.swipeRefresh.setOnRefreshListener { viewModel.loadTeacherDashboard(user.uid) }
        observeDashboard(user.departmentName)
        viewModel.loadTeacherDashboard(user.uid)
    }

    private fun observeDashboard(deptName: String) {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.teacherState.collect { state ->
                    binding.swipeRefresh.isRefreshing = state is Resource.Loading
                    when (state) {
                        is Resource.Success -> {
                            val d = state.data
                            binding.tvStat1Value.text = d.assignedCoursesCount.toString()
                            binding.tvStat2Value.text = d.totalEnrolledStudents.toString()
                            binding.tvStat3Value.text = d.unreadNotifications.toString()
                            binding.tvStat4Value.text = deptName.ifBlank { "Faculty" }
                            binding.tvHeroSubtitle.text = d.todayClassesLabel
                            scheduleAdapter.submitList(
                                d.upcomingCourses.map { c ->
                                    EntityRowItem(
                                        id = c.id,
                                        primary = "${c.code} — ${c.title}",
                                        secondary = c.schedule.ifBlank { "Schedule pending" },
                                        tertiary = "${c.creditHours} credit hrs • ${c.semesterName}",
                                        badge = c.departmentName.take(6).uppercase(),
                                        badgeTone = BadgeTone.INFO
                                    )
                                }
                            )
                        }
                        is Resource.Error -> showMessage(state.message, binding.root)
                        Resource.Loading -> Unit
                    }
                }
            }
        }
    }
}
