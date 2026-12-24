package edu.ums.app.ui.users

import android.os.Bundle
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
import edu.ums.app.models.AccountStatus
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.viewmodels.UserManagementViewModel
import kotlinx.coroutines.launch

class UserAccountManagementActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: UserManagementViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private var users: List<User> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requireRoles(UserRole.FINANCE_ADMIN) ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_user_accounts))

        adapter = EntityRowAdapter(onClick = { row ->
            val target = users.firstOrNull { it.uid == row.id } ?: return@EntityRowAdapter
            showManageAccountDialog(target)
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
        binding.etSearch.doAfterTextChanged { render(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { viewModel.loadUsers() }

        observe()
        viewModel.loadUsers()
    }

    private fun observe() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.usersState.collect { state ->
                        binding.swipeRefresh.isRefreshing = state is Resource.Loading
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> {
                                users = state.data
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
        val filtered = if (q.isEmpty()) users else users.filter {
            it.fullName.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.role.lowercase().contains(q)
        }
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { u ->
                EntityRowItem(
                    id = u.uid,
                    primary = u.fullName,
                    secondary = "${u.email} • ${u.departmentName.ifBlank { "Global" }}",
                    tertiary = "Role: ${u.roleEnum()?.displayName ?: u.role}",
                    badge = u.status,
                    badgeTone = if (u.isActive()) BadgeTone.SUCCESS else BadgeTone.ERROR
                )
            }
        )
    }

    private fun showManageAccountDialog(target: User) {
        val options = arrayOf(
            "Activate Account",
            "Suspend Account",
            "Deactivate Account",
            "Change Role"
        )
        MaterialAlertDialogBuilder(this)
            .setTitle("${target.fullName} (${target.role})")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> viewModel.updateStatus(target.uid, AccountStatus.ACTIVE.key)
                    1 -> viewModel.updateStatus(target.uid, AccountStatus.SUSPENDED.key)
                    2 -> viewModel.updateStatus(target.uid, AccountStatus.INACTIVE.key)
                    3 -> {
                        val roles = UserRole.entries.toTypedArray()
                        MaterialAlertDialogBuilder(this)
                            .setTitle("Select Role")
                            .setItems(roles.map { it.displayName }.toTypedArray()) { _, rIdx ->
                                viewModel.updateRole(
                                    target.uid,
                                    roles[rIdx].key,
                                    target.departmentId,
                                    target.departmentName
                                )
                            }
                            .show()
                    }
                }
            }
            .show()
    }
}
