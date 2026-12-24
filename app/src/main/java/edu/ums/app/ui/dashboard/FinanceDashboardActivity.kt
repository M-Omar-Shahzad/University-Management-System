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
import edu.ums.app.utils.CurrencyUtils
import edu.ums.app.viewmodels.DashboardViewModel
import kotlinx.coroutines.launch

class FinanceDashboardActivity : BaseActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val viewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.FINANCE_ADMIN) ?: return

        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.toolbar.title = getString(R.string.title_finance_dashboard)
        binding.toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_notifications -> { AppNavigator.openNotifications(this); true }
                R.id.action_profile -> { AppNavigator.openUserProfile(this); true }
                else -> false
            }
        }

        binding.tvRoleBadge.text = "FINANCE ADMIN"
        binding.tvGreeting.text = "Welcome, ${user.fullName}"
        binding.tvHeroSubtitle.text = "Highest administrative access for financial & institutional management"

        binding.tvStat1Label.text = "Total Students"
        binding.tvStat2Label.text = "Fees Collected"
        binding.tvStat3Label.text = "Outstanding Dues"
        binding.tvStat4Label.text = "Active Semester"

        val actions = listOf(
            QuickAction("students", "Students", "Register & manage", R.drawable.ic_students, R.color.ums_primary),
            QuickAction("fees", "Fee Records", "Challans & status", R.drawable.ic_fees, R.color.status_success),
            QuickAction("structures", "Fee Structures", "Per semester fees", R.drawable.ic_calendar, R.color.ums_secondary),
            QuickAction("history", "Transactions", "Ledger & CSV export", R.drawable.ic_history, R.color.ums_tertiary),
            QuickAction("departments", "Departments", "Manage faculties", R.drawable.ic_department, R.color.role_hod),
            QuickAction("teachers", "Faculty / HOD", "Manage staff", R.drawable.ic_school, R.color.role_teacher),
            QuickAction("semesters", "Semesters", "Academic terms", R.drawable.ic_calendar, R.color.role_student),
            QuickAction("courses", "Courses", "View catalog", R.drawable.ic_course, R.color.ums_primary),
            QuickAction("users", "User Accounts", "Roles & status", R.drawable.ic_security, R.color.status_error),
            QuickAction("announcements", "Announcements", "Broadcast notices", R.drawable.ic_announcement, R.color.ums_tertiary)
        )
        binding.rvQuickActions.layoutManager = GridLayoutManager(this, 2)
        binding.rvQuickActions.adapter = QuickActionAdapter(actions) { action ->
            when (action.id) {
                "students" -> AppNavigator.openStudentManagement(this)
                "fees" -> AppNavigator.openFeeManagement(this, 0)
                "structures" -> AppNavigator.openFeeManagement(this, 1)
                "history" -> AppNavigator.openPaymentHistory(this)
                "departments" -> AppNavigator.openDepartmentManagement(this)
                "teachers" -> AppNavigator.openTeacherManagement(this)
                "semesters" -> AppNavigator.openSemesterManagement(this)
                "courses" -> AppNavigator.openCourseManagement(this)
                "users" -> AppNavigator.openUserAccountManagement(this)
                "announcements" -> AppNavigator.openAnnouncements(this)
            }
        }

        binding.bottomNav.inflateMenu(R.menu.menu_bottom_finance)
        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_students -> { AppNavigator.openStudentManagement(this); false }
                R.id.nav_fees -> { AppNavigator.openFeeManagement(this, 0); false }
                R.id.nav_reports -> { AppNavigator.openPaymentHistory(this); false }
                R.id.nav_settings -> { AppNavigator.openSettings(this); false }
                else -> false
            }
        }

        binding.swipeRefresh.setOnRefreshListener { viewModel.loadFinanceDashboard(user.uid) }
        observeDashboard()
        viewModel.loadFinanceDashboard(user.uid)
    }

    private fun observeDashboard() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.financeState.collect { state ->
                    binding.swipeRefresh.isRefreshing = state is Resource.Loading
                    when (state) {
                        is Resource.Success -> {
                            val d = state.data
                            binding.tvStat1Value.text = d.totalStudents.toString()
                            binding.tvStat2Value.text = CurrencyUtils.formatCompactPkr(d.totalCollected)
                            binding.tvStat3Value.text = CurrencyUtils.formatCompactPkr(d.totalOutstanding)
                            binding.tvStat4Value.text = d.activeSemesterName
                            binding.tvHeroSubtitle.text =
                                "${d.paidChallans} paid • ${d.partialChallans} partial • ${d.unpaidChallans} unpaid • ${d.departmentCount} departments"
                        }
                        is Resource.Error -> showMessage(state.message, binding.root)
                        Resource.Loading -> Unit
                    }
                }
            }
        }
    }
}
