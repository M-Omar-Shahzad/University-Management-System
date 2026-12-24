package edu.ums.app.ui.fees

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.LinearLayout
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.textfield.TextInputEditText
import edu.ums.app.R
import edu.ums.app.adapters.BadgeTone
import edu.ums.app.adapters.applyBadgeTone
import edu.ums.app.data.Resource
import edu.ums.app.databinding.ActivityFeeChallanBinding
import edu.ums.app.models.FeeRecord
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.navigation.IntentExtras
import edu.ums.app.ui.base.BaseActivity
import edu.ums.app.utils.Constants
import edu.ums.app.utils.CurrencyUtils
import edu.ums.app.utils.DateTimeUtils
import edu.ums.app.utils.PdfChallanGenerator
import edu.ums.app.viewmodels.FeeViewModel
import kotlinx.coroutines.launch

class FeeChallanActivity : BaseActivity() {

    private lateinit var binding: ActivityFeeChallanBinding
    private val viewModel: FeeViewModel by viewModels()
    private var loadedFee: FeeRecord? = null
    private lateinit var user: User

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        user = requireRoles(UserRole.FINANCE_ADMIN, UserRole.STUDENT) ?: return

        binding = ActivityFeeChallanBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupToolbar(binding.toolbar, getString(R.string.title_challan))

        val feeId = intent.getStringExtra(IntentExtras.FEE_RECORD_ID).orEmpty()
        if (feeId.isBlank()) {
            showMessage("Fee challan ID missing.")
            finish()
            return
        }

        binding.btnSharePdf.setOnClickListener {
            val fee = loadedFee ?: return@setOnClickListener
            try {
                val pdf = PdfChallanGenerator.generateChallanPdf(this, fee)
                PdfChallanGenerator.sharePdf(this, pdf)
            } catch (e: Exception) {
                showMessage("Could not generate PDF: ${e.localizedMessage}")
            }
        }

        binding.btnRecordPayment.setOnClickListener {
            loadedFee?.let { showPaymentDialog(it) }
        }

        observe(feeId)
        viewModel.loadChallanById(feeId)
    }

    private fun observe(feeId: String) {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.challanDetailState.collect { state ->
                        binding.progressBar.visibility = if (state is Resource.Loading) View.VISIBLE else View.GONE
                        when (state) {
                            is Resource.Success -> bindFee(state.data)
                            is Resource.Error -> showMessage(state.message, binding.root)
                            Resource.Loading -> Unit
                        }
                    }
                }
                launch {
                    viewModel.actionState.collect { state ->
                        when (state) {
                            is Resource.Success -> {
                                showMessage(state.data, binding.root)
                                viewModel.clearActionState()
                                viewModel.loadChallanById(feeId)
                            }
                            is Resource.Error -> {
                                showMessage(state.message, binding.root)
                                viewModel.clearActionState()
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }

    private fun bindFee(fee: FeeRecord) {
        loadedFee = fee
        binding.tvChallanNumber.text = "Challan No: ${fee.challanNumber}"
        binding.tvStatusBadge.text = fee.status
        binding.tvStatusBadge.applyBadgeTone(
            when (fee.status) {
                FeeRecord.STATUS_PAID -> BadgeTone.SUCCESS
                FeeRecord.STATUS_PARTIAL -> BadgeTone.WARNING
                else -> BadgeTone.ERROR
            }
        )
        binding.tvStudentDetails.text = buildString {
            appendLine("Student: ${fee.studentName}")
            appendLine("Reg. No: ${fee.registrationNumber}")
            appendLine("Department: ${fee.departmentName}")
            appendLine("Semester: ${fee.semesterName}")
            appendLine("Issue Date: ${DateTimeUtils.formatIsoToDisplay(fee.issueDate)}")
            append("Due Date: ${DateTimeUtils.formatIsoToDisplay(fee.dueDate)}")
        }
        binding.tvFeeBreakdown.text = buildString {
            appendLine("Tuition Fee: ${CurrencyUtils.formatPkr(fee.tuitionFee)}")
            appendLine("Library Fee: ${CurrencyUtils.formatPkr(fee.libraryFee)}")
            appendLine("Laboratory Fee: ${CurrencyUtils.formatPkr(fee.labFee)}")
            appendLine("Examination Fee: ${CurrencyUtils.formatPkr(fee.examinationFee)}")
            append("Other Charges: ${CurrencyUtils.formatPkr(fee.otherFee)}")
        }
        binding.tvTotalsSummary.text = buildString {
            appendLine("Total Amount: ${CurrencyUtils.formatPkr(fee.totalAmount)}")
            appendLine("Paid Amount: ${CurrencyUtils.formatPkr(fee.paidAmount)}")
            append("Remaining Due: ${CurrencyUtils.formatPkr(fee.dueAmount)}")
        }
        binding.tvPaymentMeta.text = if (fee.paidDate.isNotBlank()) {
            "Last payment: ${DateTimeUtils.formatIsoToDisplay(fee.paidDate)} via ${fee.paymentMethod}\n${fee.remarks}"
        } else {
            "Bank: ${Constants.BANK_NAME} • Account: ${Constants.BANK_ACCOUNT}"
        }
        binding.btnRecordPayment.visibility =
            if (user.roleEnum() == UserRole.FINANCE_ADMIN && fee.dueAmount > 0.01) View.VISIBLE else View.GONE
    }

    private fun showPaymentDialog(fee: FeeRecord) {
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
            setAdapter(ArrayAdapter(this@FeeChallanActivity, android.R.layout.simple_dropdown_item_1line, Constants.PAYMENT_METHODS))
            setText(Constants.PAYMENT_METHODS.first(), false)
        }
        val etRemarks = TextInputEditText(this).apply { hint = "Reference / Remarks" }
        container.addView(etAmount)
        container.addView(actvMethod)
        container.addView(etRemarks)

        MaterialAlertDialogBuilder(this)
            .setTitle("Record Payment")
            .setView(container)
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Confirm") { _, _ ->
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
}
