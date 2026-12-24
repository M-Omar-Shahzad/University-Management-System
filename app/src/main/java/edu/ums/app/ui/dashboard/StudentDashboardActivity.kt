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
import edu.ums.app.adapters.AnnouncementAdapter
import edu.ums.app.adapters.QuickActionAdapter
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityDashboardBinding
import edu.ums.app.models.QuickAction
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.CurrencyUtils
import edu.ums.app.viewmodels.DashboardViewModel
import kotlinx.coroutines.launch
import java.util.Locale

class StudentDashboardActivity : BaseActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val viewModel: DashboardViewModel by viewModels()
    private lateinit var announcementAdapter: AnnouncementAdapter
    private var studentId: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.STUDENT) ?: return
        studentId = user.referenceId.ifBlank { user.uid }

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = getString(R.string.title_student_dashboard)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_notifications -> { AppNavigator.openNotifications(this); true }
                R.id.action_profile -> { AppNavigator.openUserProfile(this); true }
                else -> false
            }
        }

        binding.tvRoleBadge.text = "STUDENT PORTAL"
        binding.tvGreeting.text = "Welcome, ${user.fullName}"
        binding.tvHeroSubtitle.text = user.departmentName

        binding.tvStat1Label.text = "Enrolled Courses"
        binding.tvStat2Label.text = "Attendance"
        binding.tvStat3Label.text = "Fee Dues"
        binding.tvStat4Label.text = "CGPA"

        val actions = listOf(
            QuickAction("profile", "My Record", "Read-only identity", R.drawable.ic_lock, R.color.role_student),
            QuickAction("courses", "My Courses", "Enrolled subjects", R.drawable.ic_course, R.color.ums_primary),
            QuickAction("fees", "Fee Challans", "Paid & unpaid dues", R.drawable.ic_fees, R.color.status_warning),
            QuickAction("history", "Payments", "Receipt history", R.drawable.ic_history, R.color.status_success),
            QuickAction("attendance", "Attendance", "Presence percentage", R.drawable.ic_attendance, R.color.ums_secondary),
            QuickAction("results", "Marks & GPA", "Academic results", R.drawable.ic_results, R.color.role_teacher),
            QuickAction("announcements", "Announcements", "Academic notices", R.drawable.ic_announcement, R.color.ums_tertiary),
            QuickAction("settings", "Settings", "Theme & security", R.drawable.ic_settings, R.color.ums_text_secondary)
        )
        binding.rvQuickActions.layoutManager = GridLayoutManager(this, 2)
        binding.rvQuickActions.adapter = QuickActionAdapter(actions) { action ->
            when (action.id) {
                "profile" -> AppNavigator.openStudentProfile(this, studentId)
                "courses" -> AppNavigator.openCourseManagement(this)
                "fees" -> AppNavigator.openFeeManagement(this)
                "history" -> AppNavigator.openPaymentHistory(this)
                "attendance" -> AppNavigator.openAttendance(this)
                "results" -> AppNavigator.openMarksResults(this)
                "announcements" -> AppNavigator.openAnnouncements(this)
                "settings" -> AppNavigator.openSettings(this)
            }
        }

        binding.tvSecondaryTitle.visibility = View.VISIBLE
        binding.tvSecondaryTitle.text = "Latest Announcements"
        binding.rvSecondary.visibility = View.VISIBLE
        announcementAdapter = AnnouncementAdapter()
        binding.rvSecondary.layoutManager = LinearLayoutManager(this)
        binding.rvSecondary.adapter = announcementAdapter

        binding.bottomNav.inflateMenu(R.menu.menu_bottom_student)
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_courses -> { AppNavigator.openCourseManagement(this); false }
                R.id.nav_fees -> { AppNavigator.openFeeManagement(this); false }
                R.id.nav_results -> { AppNavigator.openMarksResults(this); false }
                R.id.nav_profile -> { AppNavigator.openStudentProfile(this, studentId); false }
                else -> false
            }
        }

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadStudentDashboard(user.uid, user.departmentId)
        }
        observeDashboard()
        viewModel.loadStudentDashboard(user.uid, user.departmentId)
    }

    private fun observeDashboard() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.studentState.collect { state ->
                    binding.swipeRefresh.isRefreshing = state is Resource.Loading
                    when (state) {
                        is Resource.Success -> {
                            val d = state.data
                            d.student?.let { s ->
                                studentId = s.id
                                binding.tvHeroSubtitle.text =
                                    "${s.registrationNumber} • ${s.departmentName} • ${s.semesterName}"
                            }
                            binding.tvStat1Value.text = d.enrolledCoursesCount.toString()
                            binding.tvStat2Value.text = String.format(Locale.US, "%.0f%%", d.attendancePercent)
                            binding.tvStat3Value.text = CurrencyUtils.formatCompactPkr(d.outstandingFees)
                            binding.tvStat4Value.text = String.format(Locale.US, "%.2f", d.cgpa)
                            announcementAdapter.submitList(d.latestAnnouncements)
                        }
                        is Resource.Error -> showMessage(state.message, binding.root)
                        Resource.Loading -> Unit
                    }
                }
            }
        }
    }
}
