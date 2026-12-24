package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class FeeStructure(
    @DocumentId
    val id: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val semesterId: String = "",
    val semesterName: String = "",
    val tuitionFee: Double = 0.0,
    val libraryFee: Double = 0.0,
    val labFee: Double = 0.0,
    val examinationFee: Double = 0.0,
    val otherFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val dueDate: String = "",
    val description: String = "",
    val createdBy: String = "",
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
) {
    fun computedTotal(): Double = tuitionFee + libraryFee + labFee + examinationFee + otherFee
}
