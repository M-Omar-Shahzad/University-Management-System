package edu.ums.app.ui.fees

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.core.widget.doAfterTextChanged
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
import edu.ums.app.models.Transaction
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.AppNavigator
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.CsvReportExporter
import edu.ums.app.utils.CurrencyUtils
import edu.ums.app.utils.DateTimeUtils
import edu.ums.app.viewmodels.FeeViewModel
import kotlinx.coroutines.launch

class PaymentHistoryActivity : BaseActivity() {

    private lateinit var binding: ActivityListManagementBinding
    private val viewModel: FeeViewModel by viewModels()
    private lateinit var adapter: EntityRowAdapter
    private var transactions: List<Transaction> = emptyList()
    private lateinit var user: User

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        user = requireRoles(UserRole.FINANCE_ADMIN, UserRole.STUDENT) ?: return

        binding = ActivityListManagementBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_payment_history))

        adapter = EntityRowAdapter(onClick = { item ->
            val tx = transactions.firstOrNull { it.id == item.id } ?: return@EntityRowAdapter
            if (tx.feeRecordId.isNotBlank()) AppNavigator.openFeeChallan(this, tx.feeRecordId)
        })
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter

        if (user.roleEnum() == UserRole.FINANCE_ADMIN) {
            binding.actionBar.visibility = View.VISIBLE
            binding.btnActionPrimary.text = "Export Transactions CSV"
            binding.btnActionSecondary.visibility = View.GONE
            binding.btnActionPrimary.setOnClickListener {
                if (transactions.isEmpty()) {
                    showMessage("No transactions to export.")
                } else {
                    val file = CsvReportExporter.exportTransactionsReport(this, transactions)
                    CsvReportExporter.shareCsv(this, file, "Share Transaction Ledger")
                }
            }
        }

        binding.etSearch.doAfterTextChanged { render(it?.toString().orEmpty()) }
        binding.swipeRefresh.setOnRefreshListener { reload() }

        observe()
        reload()
    }

    private fun reload() {
        if (user.roleEnum() == UserRole.FINANCE_ADMIN) {
            viewModel.loadAllTransactions()
        } else {
            viewModel.loadStudentTransactions(user.uid)
        }
    }

    private fun observe() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.transactionsState.collect { state ->
                    binding.swipeRefresh.isRefreshing = state is Resource.Loading
                    binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                    when (state) {
                        is Resource.Success -> {
                            transactions = state.data
                            render(binding.etSearch.text?.toString().orEmpty())
                        }
                        is Resource.Error -> showMessage(state.message, binding.root)
                        Resource.Loading -> Unit
                    }
                }
            }
        }
    }

    private fun render(query: String) {
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) transactions else transactions.filter {
            it.receiptNumber.lowercase().contains(q) ||
                it.challanNumber.lowercase().contains(q) ||
                it.studentName.lowercase().contains(q) ||
                it.registrationNumber.lowercase().contains(q)
        }
        val total = filtered.sumOf { it.amount }
        binding.tvSummaryBanner.visibility = View.VISIBLE
        binding.tvSummaryBanner.text = "${filtered.size} transaction(s) • Total Volume: ${CurrencyUtils.formatPkr(total)}"
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
        adapter.submitList(
            filtered.map { t ->
                EntityRowItem(
                    id = t.id,
                    primary = "${t.receiptNumber} — ${CurrencyUtils.formatPkr(t.amount)}",
                    secondary = "${t.studentName} (${t.registrationNumber}) • ${t.paymentMethod}",
                    tertiary = "Challan ${t.challanNumber} • ${DateTimeUtils.formatDateTime(t.timestamp)}",
                    badge = t.type,
                    badgeTone = BadgeTone.SUCCESS
                )
            }
        )
    }
}
