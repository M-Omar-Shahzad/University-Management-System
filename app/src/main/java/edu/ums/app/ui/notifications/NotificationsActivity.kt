package edu.ums.app.ui.notifications

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import edu.ums.app.R
import edu.ums.app.adapters.BadgeTone
import edu.ums.app.adapters.EntityRowAdapter
import edu.ums.app.adapters.EntityRowItem
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityListManagementBinding
import edu.ums.app.models.AppNotification
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DateTimeUtils
import edu.ums.app.viewmodels.NotificationViewModel
import kotlinx.coroutines.launch

class NotificationsActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: NotificationViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private var items: List<AppNotification> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles() ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_notifications))

        binding.tilSearch.visibility = View.GONE
        binding.actionBar.visibility = View.VISIBLE
        binding.btnActionPrimary.text = "Mark All as Read"
        binding.btnActionSecondary.visibility = View.GONE
        binding.btnActionPrimary.setOnClickListener { viewModel.markAllAsRead(user.uid) }

        adapter = EntityRowAdapter(onClick = { row ->
            val n = items.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
            if (!n.isRead) viewModel.markAsRead(n.id, user.uid)
            when (n.type) {
                AppNotification.TYPE_FEE -> if (n.referenceId.isNotBlank()) AppNavigator.openFeeChallan(this, n.referenceId)
                AppNotification.TYPE_RESULT -> AppNavigator.openMarksResults(this)
                AppNotification.TYPE_ATTENDANCE -> AppNavigator.openAttendance(this)
                else -> Unit
            }
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
        binding.swipeRefresh.setOnRefreshListener { viewModel.loadNotifications(user.uid) }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { state ->
                    binding.swipeRefresh.isRefreshing = state is Resource.Loading
                    when (state) {
                        is Resource.Success -> {
                            items = state.data
                            binding.emptyState.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
                            adapter.submitList(
                                items.map { n ->
                                    EntityRowItem(
                                        id = n.id,
                                        primary = n.title,
                                        secondary = n.body,
                                        tertiary = DateTimeUtils.formatDateTime(n.createdAt),
                                        badge = if (n.isRead) "READ" else "NEW",
                                        badgeTone = if (n.isRead) BadgeTone.INFO else BadgeTone.WARNING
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
        viewModel.loadNotifications(user.uid)
    }
}
