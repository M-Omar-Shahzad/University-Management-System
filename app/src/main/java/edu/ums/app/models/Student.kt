package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Student record.
 * SECURITY NOTE: fullName, cnic, dateOfBirth, and registrationNumber are immutable
 * after initial registration and enforced read-only for students in both UI and
 * Firestore Security Rules.
 */
data class Student(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val registrationNumber: String = "",
    val fullName: String = "",
    val cnic: String = "",
    val dateOfBirth: String = "", // Format: yyyy-MM-dd
    val email: String = "",
    val phone: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    val semesterId: String = "",
    val semesterName: String = "",
    val semesterNumber: Int = 1,
    val admissionYear: Int = 2026,
    val identityLocked: Boolean = true,
    val status: String = AccountStatus.ACTIVE.key,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
)
