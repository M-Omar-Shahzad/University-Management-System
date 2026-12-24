package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class FeeRecord(
    @DocumentId
    val id: String = "",
    val challanNumber: String = "",
    val studentId: String = "",
    val studentUserId: String = "",
    val studentName: String = "",
    val registrationNumber: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val semesterId: String = "",
    val semesterName: String = "",
    val feeStructureId: String = "",
    val tuitionFee: Double = 0.0,
    val libraryFee: Double = 0.0,
    val labFee: Double = 0.0,
    val examinationFee: Double = 0.0,
    val otherFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paidAmount: Double = 0.0,
    val dueAmount: Double = 0.0,
    val status: String = STATUS_UNPAID,
    val issueDate: String = "",
    val dueDate: String = "",
    val paidDate: String = "",
    val paymentMethod: String = "",
    val remarks: String = "",
    val generatedBy: String = "",
    val updatedBy: String = "",
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
) {
    companion object {
        const val STATUS_UNPAID = "UNPAID"
        const val STATUS_PARTIAL = "PARTIAL"
        const val STATUS_PAID = "PAID"
        const val STATUS_OVERDUE = "OVERDUE"
    }
}
