package edu.ums.app.ui.fees

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.LinearLayout
import androidx.activity.viewModels
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import edu.ums.app.R
import edu.ums.app.adapters.BadgeTone
import edu.ums.app.adapters.EntityRowAdapter
import edu.ums.app.adapters.EntityRowItem
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityListManagementBinding
import edu.ums.app.databinding.DialogFeeStructureBinding
import edu.ums.app.models.FeeRecord
import edu.ums.app.models.FeeStructure
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.navigation.IntentExtras
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.Constants
import edu.ums.app.utils.CsvReportExporter
import edu.ums.app.utils.CurrencyUtils
import edu.ums.app.utils.DateTimeUtils
import edu.ums.app.utils.DialogHelper
import edu.ums.app.utils.Validators
import edu.ums.app.viewmodels.FeeViewModel
import kotlinx.coroutines.launch

class FeeManagementActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: FeeViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private lateinit var user: User
    private var isAdmin = false
    private var showingStructures = false
    private var selectedStatusFilter = "ALL"
    private var feeRecords: List<FeeRecord> = emptyList()
    private var feeStructures: List<FeeStructure> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        user = requireRoles(UserRole.FINANCE_ADMIN, UserRole.STUDENT) ?: return
        isAdmin = user.roleEnum() == UserRole.FINANCE_ADMIN
        showingStructures = isAdmin && intent.getIntExtra(IntentExtras.INITIAL_TAB, 0) == 1

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_fees))

        adapter = EntityRowAdapter(
            onClick = { row ->
                if (showingStructures) {
                    val structure = feeStructures.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                    showStructureActionsDialog(structure)
                } else {
                    val record = feeRecords.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                    AppNavigator.openFeeChallan(this, record.id)
                }
            },
            onLongClick = if (isAdmin) { row ->
                if (showingStructures) {
                    val s = feeStructures.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                    DialogHelper.confirm(this, "Delete Structure", "Delete fee structure for ${s.departmentName} - ${s.semesterName}?", "Delete") {
                        viewModel.deleteFeeStructure(s.id)
                    }
                } else {
                    val rec = feeRecords.firstOrNull { it.id == row.id } ?: return@EntityRowAdapter
                    if (rec.dueAmount > 0.0) showRecordPaymentDialog(rec)
                }
            } else null
        )
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        if (isAdmin) {
            binding.actionBar.visibility = View.VISIBLE
            binding.btnActionPrimary.text = if (showingStructures) "Show Challans" else "Fee Structures"
            binding.btnActionSecondary.text = "Export Report"
            binding.btnActionPrimary.setOnClickListener {
                showingStructures = !showingStructures
                binding.btnActionPrimary.text = if (showingStructures) "Show Challans" else "Fee Structures"
                binding.filterScroll.visibility = if (showingStructures) View.GONE else View.VISIBLE
                render()
            }
            binding.btnActionSecondary.setOnClickListener { exportFinancialReport() }

            binding.fabAdd.visibility = View.VISIBLE
            binding.fabAdd.setOnClickListener {
                if (showingStructures) showFeeStructureDialog(null) else showGenerateChallanMenu()
            }
        }

        setupStatusFilters()
        binding.etSearch.doAfterTextChanged { render() }
        binding.swipeRefresh.setOnRefreshListener { reload() }

        observe()
        if (isAdmin) viewModel.loadLookups()
        reload()
    }

    private fun setupStatusFilters() {
        val statuses = listOf("ALL", "UNPAID", "PARTIAL", "PAID")
        binding.filterScroll.visibility = if (showingStructures) View.GONE else View.VISIBLE
        binding.chipGroupFilters.removeAllViews()
        statuses.forEach { status ->
            val chip = Chip(this).apply {
                text = status
                isCheckable = true
                isChecked = status == selectedStatusFilter
                setOnClickListener {
                    selectedStatusFilter = status
                    render()
                }
            }
            binding.chipGroupFilters.addView(chip)
        }
    }

    private fun reload() {
        if (isAdmin) viewModel.loadAllFees() else viewModel.loadStudentFees(user.uid)
    }

    private fun observe() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.feeRecordsState.collect { state ->
                        binding.swipeRefresh.isRefreshing = state is Resource.Loading
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> { feeRecords = state.data; render() }
                            is Resource.Error -> showMessage(state.message, binding.root)
                            Resource.Loading -> Unit
                        }
                    }
                }
                launch {
                    viewModel.feeStructuresState.collect { state ->
                        if (state is Resource.Success) {
                            feeStructures = state.data
                            if (showingStructures) render()
                        }
                    }
                }
                launch {
                    viewModel.actionState.collect { state ->
                        when (state) {
                            is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                            is Resource.Success -> {
                                binding.progressBar.visibility = View.GONE
                                showMessage(state.data, binding.root)
                                viewModel.clearActionState()
                            }
                            is Resource.Error -> {
                                binding.progressBar.visibility = View.GONE
                                showMessage(state.message, binding.root)
                                viewModel.clearActionState()
                            }
                            null -> Unit
                        }
                    }
                }
            }
        }
    }

    private fun render() {
        val q = binding.etSearch.text?.toString().orEmpty().trim().lowercase()
        binding.tvSummaryBanner.visibility = View.VISIBLE

        if (showingStructures) {
            val filtered = if (q.isEmpty()) feeStructures else feeStructures.filter {
                it.departmentName.lowercase().contains(q) || it.semesterName.lowercase().contains(q)
            }
            binding.tvSummaryBanner.text = "${filtered.size} semester fee structure(s)"
            binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            adapter.submitList(
                filtered.map { s ->
                    EntityRowItem(
                        id = s.id,
                        primary = "${s.departmentName} — ${s.semesterName}",
                        secondary = "Total: ${CurrencyUtils.formatPkr(s.totalAmount)}",
                        tertiary = "Tuition ${CurrencyUtils.formatPkr(s.tuitionFee)} • Due ${s.dueDate}",
                        badge = "STRUCTURE",
                        badgeTone = BadgeTone.INFO
                    )
                }
            )
            return
        }

        val filtered = feeRecords.filter { rec ->
            val matchesStatus = selectedStatusFilter == "ALL" || rec.status == selectedStatusFilter
            val matchesQuery = q.isEmpty() ||
                rec.studentName.lowercase().contains(q) ||
                rec.registrationNumber.lowercase().contains(q) ||
                rec.challanNumber.lowercase().contains(q) ||
                rec.departmentName.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
        val totalPaid = filtered.sumOf { it.paidAmount }
        val totalDue = filtered.sumOf { it.dueAmount }
        binding.tvSummaryBanner.text =
            "${filtered.size} challan(s) • Paid: ${CurrencyUtils.formatCompactPkr(totalPaid)} • Due: ${CurrencyUtils.formatCompactPkr(totalDue)}"
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { f ->
                val tone = when (f.status) {
                    FeeRecord.STATUS_PAID -> BadgeTone.SUCCESS
                    FeeRecord.STATUS_PARTIAL -> BadgeTone.WARNING
                    else -> BadgeTone.ERROR
                }
                EntityRowItem(
                    id = f.id,
                    primary = "${f.studentName} (${f.registrationNumber})",
                    secondary = "${f.semesterName} • Total ${CurrencyUtils.formatPkr(f.totalAmount)} • Due ${CurrencyUtils.formatPkr(f.dueAmount)}",
                    tertiary = "Challan: ${f.challanNumber} • Due Date: ${f.dueDate}",
                    badge = f.status,
                    badgeTone = tone
                )
            }
        )
    }

    private fun showStructureActionsDialog(structure: FeeStructure) {
        val options = arrayOf("Edit Fee Structure", "Generate Challans for Department", "Delete Structure")
        MaterialAlertDialogBuilder(this)
            .setTitle("${structure.departmentName} • ${structure.semesterName}")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showFeeStructureDialog(structure)
                    1 -> DialogHelper.confirm(
                        this,
                        "Generate Bulk Challans",
                        "Create fee challans for all active students in ${structure.departmentName} for ${structure.semesterName}?",
                        "Generate"
                    ) { viewModel.generateBulkChallans(structure, user.uid) }
                    2 -> DialogHelper.confirm(this, "Delete Structure", "Delete this fee structure?", "Delete") {
                        viewModel.deleteFeeStructure(structure.id)
                    }
                }
            }
            .show()
    }

    private fun showGenerateChallanMenu() {
        val options = arrayOf("Generate Single Student Challan", "Generate Bulk Department Challans", "Add Fee Structure")
        MaterialAlertDialogBuilder(this)
            .setTitle("Finance Actions")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showSingleChallanDialog()
                    1 -> showBulkChallanDialog()
                    2 -> showFeeStructureDialog(null)
                }
            }
            .show()
    }

    private fun showSingleChallanDialog() {
        val students = viewModel.students.value
        if (students.isEmpty() || feeStructures.isEmpty()) {
            showMessage("Ensure at least one Student and Fee Structure exist.")
            return
        }
        val studentLabels = students.map { "${it.fullName} (${it.registrationNumber})" }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle("Select Student")
            .setItems(studentLabels) { _, sIdx ->
                val student = students[sIdx]
                val matching = feeStructures.filter { it.departmentId == student.departmentId }
                    .ifEmpty { feeStructures }
                val structLabels = matching.map { "${it.semesterName} — ${CurrencyUtils.formatPkr(it.totalAmount)}" }.toTypedArray()
                MaterialAlertDialogBuilder(this)
                    .setTitle("Select Fee Structure")
                    .setItems(structLabels) { _, stIdx ->
                        viewModel.generateSingleChallan(student, matching[stIdx], user.uid)
                    }
                    .show()
            }
            .show()
    }

    private fun showBulkChallanDialog() {
        if (feeStructures.isEmpty()) {
            showMessage("Please create a Fee Structure first.")
            return
        }
        val labels = feeStructures.map { "${it.departmentName} — ${it.semesterName} (${CurrencyUtils.formatPkr(it.totalAmount)})" }.toTypedArray()
        MaterialAlertDialogBuilder(this)
            .setTitle("Select Structure for Bulk Generation")
            .setItems(labels) { _, idx ->
                viewModel.generateBulkChallans(feeStructures[idx], user.uid)
            }
            .show()
    }

    private fun showFeeStructureDialog(existing: FeeStructure?) {
        val depts = viewModel.departments.value
        val sems = viewModel.semesters.value
        if (depts.isEmpty() || sems.isEmpty()) {
            showMessage("Create a Department and Semester first.")
            return
        }
        val d = DialogFeeStructureBinding.inflate(LayoutInflater.from(this))
        d.actvDepartment.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, depts.map { it.name }))
        d.actvSemester.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, sems.map { it.name }))

        var selectedDept = depts.firstOrNull { it.id == existing?.departmentId } ?: depts.first()
        var selectedSem = sems.firstOrNull { it.id == existing?.semesterId } ?: sems.first()
        d.actvDepartment.setText(selectedDept.name, false)
        d.actvSemester.setText(selectedSem.name, false)
        d.actvDepartment.setOnItemClickListener { _, _, pos, _ -> selectedDept = depts[pos] }
        d.actvSemester.setOnItemClickListener { _, _, pos, _ -> selectedSem = sems[pos] }

        if (existing != null) {
            d.etTuition.setText(existing.tuitionFee.toString())
            d.etLibrary.setText(existing.libraryFee.toString())
            d.etLab.setText(existing.labFee.toString())
            d.etExam.setText(existing.examinationFee.toString())
            d.etOther.setText(existing.otherFee.toString())
            d.etDueDate.setText(existing.dueDate)
        } else {
            d.etDueDate.setText(DateTimeUtils.todayIso())
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(if (existing == null) "Add Fee Structure" else "Edit Fee Structure")
            .setView(d.root)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Save") { _, _ ->
                val dueDate = d.etDueDate.text?.toString().orEmpty().trim()
                if (!Validators.isValidDate(dueDate)) {
                    showMessage("Enter due date in yyyy-MM-dd format.")
                    return@setPositiveButton
                }
                val structure = (existing ?: FeeStructure()).copy(
                    departmentId = selectedDept.id,
                    departmentName = selectedDept.name,
                    semesterId = selectedSem.id,
                    semesterName = selectedSem.name,
                    tuitionFee = d.etTuition.text?.toString().orEmpty().toDoubleOrNull() ?: 0.0,
                    libraryFee = d.etLibrary.text?.toString().orEmpty().toDoubleOrNull() ?: 0.0,
                    labFee = d.etLab.text?.toString().orEmpty().toDoubleOrNull() ?: 0.0,
                    examinationFee = d.etExam.text?.toString().orEmpty().toDoubleOrNull() ?: 0.0,
                    otherFee = d.etOther.text?.toString().orEmpty().toDoubleOrNull() ?: 0.0,
                    dueDate = dueDate,
                    createdBy = user.uid
                )
                viewModel.saveFeeStructure(structure)
            }
            .show()
    }

    private fun showRecordPaymentDialog(fee: FeeRecord) {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 32, 48, 16)
        }
        val etAmount = TextInputEditText(this).apply {
            hint = "Payment Amount (Due: ${fee.dueAmount})"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(fee.dueAmount.toString())
        }
        val actvMethod = AutoCompleteTextView(this).apply {
            hint = "Payment Method"
            inputType = 0
            setAdapter(ArrayAdapter(this@FeeManagementActivity, android.R.layout.simple_dropdown_item_1line, Constants.PAYMENT_METHODS))
            setText(Constants.PAYMENT_METHODS.first(), false)
        }
        val etRemarks = TextInputEditText(this).apply { hint = "Reference / Remarks" }
        container.addView(etAmount)
        container.addView(actvMethod)
        container.addView(etRemarks)

        MaterialAlertDialogBuilder(this)
            .setTitle("Record Payment — ${fee.challanNumber}")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Record") { _, _ ->
                val amount = etAmount.text?.toString().orEmpty().toDoubleOrNull() ?: 0.0
                if (amount <= 0.0) {
                    showMessage("Enter a valid positive amount.")
                    return@setPositiveButton
                }
                viewModel.recordPayment(
                    feeRecordId = fee.id,
                    amount = amount,
                    method = actvMethod.text?.toString().orEmpty().ifBlank { "Bank Transfer" },
                    remarks = etRemarks.text?.toString().orEmpty(),
                    adminUid = user.uid,
                    adminName = user.fullName
                )
            }
            .show()
    }

    private fun exportFinancialReport() {
        if (feeRecords.isEmpty()) {
            showMessage("No fee records to export.")
            return
        }
        try {
            val file = CsvReportExporter.exportFeeReport(this, feeRecords)
            CsvReportExporter.shareCsv(this, file, "Share Financial Report CSV")
        } catch (e: Exception) {
            showMessage("Export failed: ${e.localizedMessage}")
        }
    }
}
