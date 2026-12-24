package edu.ums.app.ui.announcements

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
import edu.ums.app.adapters.AnnouncementAdapter
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityListManagementBinding
import edu.ums.app.databinding.DialogAnnouncementFormBinding
import edu.ums.app.models.Announcement
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DialogHelper
import edu.ums.app.viewmodels.AnnouncementViewModel
import kotlinx.coroutines.launch

class AnnouncementsActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: AnnouncementViewModel by viewModels()
    private lateinit var adapter: AnnouncementAdapter
    private var items: List<Announcement> = emptyList()
    private lateinit var user: User
    private lateinit var role: UserRole

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        user = requireRoles(UserRole.FINANCE_ADMIN, UserRole.HOD, UserRole.TEACHER, UserRole.STUDENT) ?: return
        role = user.roleEnum() ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_announcements))

        val canPublish = role != UserRole.STUDENT
        adapter = AnnouncementAdapter(onLongClick = if (canPublish) { ann ->
            if (role == UserRole.FINANCE_ADMIN || ann.authorUid == user.uid) {
                DialogHelper.confirm(this, "Delete Announcement", "Delete \"${ann.title}\"?", "Delete") {
                    viewModel.deleteAnnouncement(ann.id, role, user.departmentId)
                }
            }
        } else null)
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        if (canPublish) {
            binding.fabAdd.visibility = View.VISIBLE
            binding.fabAdd.setOnClickListener { showCreateDialog() }
        }

        binding.etSearch.doAfterTextChanged { render(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { viewModel.loadAnnouncements(role, user.departmentId) }

        observe()
        viewModel.loadAnnouncements(role, user.departmentId)
    }

    private fun observe() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.state.collect { state ->
                        binding.swipeRefresh.isRefreshing = state is Resource.Loading
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> {
                                items = state.data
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
        val filtered = if (q.isEmpty()) items else items.filter {
            it.title.lowercase().contains(q) || it.message.lowercase().contains(q)
        }
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(filtered)
    }

    private fun showCreateDialog() {
        val d = DialogAnnouncementFormBinding.inflate(LayoutInflater.from(this))
        val audiences = listOf(
            Announcement.AUDIENCE_ALL,
            Announcement.AUDIENCE_STUDENTS,
            Announcement.AUDIENCE_TEACHERS,
            Announcement.AUDIENCE_DEPARTMENT
        )
        val priorities = listOf(
            Announcement.PRIORITY_NORMAL,
            Announcement.PRIORITY_IMPORTANT,
            Announcement.PRIORITY_URGENT
        )
        d.actvAudience.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, audiences))
        d.actvPriority.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, priorities))
        d.actvAudience.setText(if (role == UserRole.FINANCE_ADMIN) Announcement.AUDIENCE_ALL else Announcement.AUDIENCE_DEPARTMENT, false)
        d.actvPriority.setText(Announcement.PRIORITY_NORMAL, false)

        MaterialAlertDialogBuilder(this)
            .setTitle("New Announcement")
            .setView(d.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Publish") { _, _ ->
                val title = d.etTitle.text?.toString().orEmpty().trim()
                val msg = d.etMessage.text?.toString().orEmpty().trim()
                if (title.length < 3 || msg.length < 5) {
                    showMessage("Please enter a title and message.")
                    return@setPositiveButton
                }
                val ann = Announcement(
                    title = title,
                    message = msg,
                    targetAudience = d.actvAudience.text?.toString().orEmpty().ifBlank { Announcement.AUDIENCE_ALL },
                    departmentId = user.departmentId,
                    departmentName = user.departmentName,
                    priority = d.actvPriority.text?.toString().orEmpty().ifBlank { Announcement.PRIORITY_NORMAL },
                    authorUid = user.uid,
                    authorName = user.fullName,
                    authorRole = role.key
                )
                viewModel.createAnnouncement(ann, role, user.departmentId)
            }
            .show()
    }
}
