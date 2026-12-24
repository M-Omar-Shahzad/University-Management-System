package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Transaction(
    @DocumentId
    val id: String = "",
    val receiptNumber: String = "",
    val feeRecordId: String = "",
    val challanNumber: String = "",
    val studentId: String = "",
    val studentUserId: String = "",
    val studentName: String = "",
    val registrationNumber: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val semesterName: String = "",
    val amount: Double = 0.0,
    val paymentMethod: String = "Bank Transfer",
    val type: String = TYPE_PAYMENT,
    val referenceNote: String = "",
    val recordedByUid: String = "",
    val recordedByName: String = "",
    @ServerTimestamp
    val timestamp: Date? = null
) {
    companion object {
        const val TYPE_PAYMENT = "PAYMENT"
        const val TYPE_REVERSAL = "REVERSAL"
        const val TYPE_ADJUSTMENT = "ADJUSTMENT"
    }
}
