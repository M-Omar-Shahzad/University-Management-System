package edu.ums.app.ui.semesters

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
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.textfield.TextInputEditText
import edu.ums.app.R
import edu.ums.app.adapters.BadgeTone
import edu.ums.app.adapters.EntityRowAdapter
import edu.ums.app.adapters.EntityRowItem
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityListManagementBinding
import edu.ums.app.models.Semester
import edu.ums.app.models.UserRole
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.DialogHelper
import edu.ums.app.viewmodels.SemesterViewModel
import kotlinx.coroutines.launch

class SemesterManagementActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: SemesterViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private var semesters: List<Semester> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = requireRoles(UserRole.FINANCE_ADMIN, UserRole.HOD, UserRole.TEACHER) ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_semesters))

        val isAdmin = user.roleEnum() == UserRole.FINANCE_ADMIN
        adapter = EntityRowAdapter(
            onClick = { row ->
                val sem = semesters.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                if (isAdmin) showSemesterDialog(sem)
            },
            onLongClick = if (isAdmin) { row ->
                val sem = semesters.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                DialogHelper.confirm(this, "Delete Semester", "Delete ${sem.name}?", "Delete") {
                    viewModel.deleteSemester(sem.id)
                }
            } else null
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        if (isAdmin) {
            binding.fabAdd.visibility = View.VISIBLE
            binding.fabAdd.setOnClickListener { showSemesterDialog(null) }
        }

        binding.etSearch.doAfterTextChanged { render(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { viewModel.loadSemesters() }

        observe()
        viewModel.loadSemesters()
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
                                semesters = state.data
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
        val filtered = if (q.isEmpty()) semesters else semesters.filter {
            it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
        }
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { s ->
                EntityRowItem(
                    id = s.id,
                    primary = "${s.name} (${s.code})",
                    secondary = "Academic Year: ${s.academicYear} • Term ${s.termNumber}",
                    tertiary = "${s.startDate} to ${s.endDate}",
                    badge = if (s.active) "ACTIVE" else "CLOSED",
                    badgeTone = if (s.active) BadgeTone.SUCCESS else BadgeTone.INFO
                )
            }
        )
    }

    private fun showSemesterDialog(existing: Semester?) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 16)
        }
        val etName = TextInputEditText(this).apply {
            hint = "Semester Name (e.g. Fall 2026) *"
            setText(existing?.name.orEmpty())
        }
        val etCode = TextInputEditText(this).apply {
            hint = "Code (e.g. F2026) *"
            setText(existing?.code.orEmpty())
        }
        val etYear = TextInputEditText(this).apply {
            hint = "Academic Year (e.g. 2026-2027)"
            setText(existing?.academicYear.orEmpty())
        }
        val etTerm = TextInputEditText(this).apply {
            hint = "Term Number (1-8)"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setText((existing?.termNumber ?: 1).toString())
        }
        val etStart = TextInputEditText(this).apply {
            hint = "Start Date (yyyy-MM-dd)"
            setText(existing?.startDate.orEmpty())
        }
        val etEnd = TextInputEditText(this).apply {
            hint = "End Date (yyyy-MM-dd)"
            setText(existing?.endDate.orEmpty())
        }
        val swActive = MaterialSwitch(this).apply {
            text = "Active Semester"
            isChecked = existing?.active ?: true
        }
        listOf(etName, etCode, etYear, etTerm, etStart, etEnd, swActive).forEach { container.addView(it) }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) "Add Semester" else "Edit Semester")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val name = etName.text?.toString().orEmpty().trim()
                val code = etCode.text?.toString().orEmpty().trim().uppercase()
                if (name.isBlank() || code.isBlank()) {
                    showMessage("Name and code are required.")
                    return@setPositiveButton
                }
                viewModel.saveSemester(
                    (existing ?: Semester()).copy(
                        name = name,
                        code = code,
                        academicYear = etYear.text?.toString().orEmpty().trim(),
                        termNumber = etTerm.text?.toString().orEmpty().toIntOrNull() ?: 1,
                        startDate = etStart.text?.toString().orEmpty().trim(),
                        endDate = etEnd.text?.toString().orEmpty().trim(),
                        active = swActive.isChecked
                    )
                )
            }
            .show()
    }
}
