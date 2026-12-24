package edu.ums.app.ui.departments

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import androidx.activity.viewModels
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import edu.ums.app.R
import edu.ums.app.adapters.BadgeTone
import edu.ums.app.adapters.EntityRowAdapter
import edu.ums.app.adapters.EntityRowItem
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityListManagementBinding
import edu.ums.app.models.Department
import edu.ums.app.models.UserRole
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DialogHelper
import edu.ums.app.viewmodels.DepartmentViewModel
import kotlinx.coroutines.launch

class DepartmentManagementActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: DepartmentViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private var items: List<Department> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.FINANCE_ADMIN, UserRole.HOD) ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_departments))

        val isAdmin = user.roleEnum() == UserRole.FINANCE_ADMIN
        adapter = EntityRowAdapter(
            onClick = { row ->
                val dept = items.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                if (isAdmin) showDepartmentDialog(dept)
            },
            onLongClick = if (isAdmin) { row ->
                val dept = items.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                DialogHelper.confirm(this, "Delete Department", "Delete ${dept.name}?", "Delete") {
                    viewModel.deleteDepartment(dept.id)
                }
            } else null
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        if (isAdmin) {
            binding.fabAdd.visibility = View.VISIBLE
            binding.fabAdd.setOnClickListener { showDepartmentDialog(null) }
        }

        binding.etSearch.doAfterTextChanged { render(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { viewModel.loadDepartments() }

        observe()
        viewModel.loadDepartments()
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
            it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
        }
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { d ->
                EntityRowItem(
                    id = d.id,
                    primary = "${d.code} — ${d.name}",
                    secondary = d.description.ifBlank { "University academic department" },
                    tertiary = if (d.hodName.isNotBlank()) "HOD: ${d.hodName}" else "HOD: Not assigned",
                    badge = if (d.active) "ACTIVE" else "INACTIVE",
                    badgeTone = if (d.active) BadgeTone.SUCCESS else BadgeTone.WARNING
                )
            }
        )
    }

    private fun showDepartmentDialog(existing: Department?) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 16)
        }
        val etCode = TextInputEditText(this).apply {
            hint = "Department Code (e.g. CS) *"
            setText(existing?.code.orEmpty())
        }
        val etName = TextInputEditText(this).apply {
            hint = "Department Name *"
            setText(existing?.name.orEmpty())
        }
        val etDesc = TextInputEditText(this).apply {
            hint = "Description"
            setText(existing?.description.orEmpty())
        }
        container.addView(etCode)
        container.addView(etName)
        container.addView(etDesc)

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) "Add Department" else "Edit Department")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val code = etCode.text?.toString().orEmpty().trim().uppercase()
                val name = etName.text?.toString().orEmpty().trim()
                if (code.length < 2 || name.length < 3) {
                    showMessage("Please enter a valid department code and name.")
                    return@setPositiveButton
                }
                viewModel.saveDepartment(
                    (existing ?: Department()).copy(
                        code = code,
                        name = name,
                        description = etDesc.text?.toString().orEmpty().trim()
                    )
                )
            }
            .show()
    }
}
