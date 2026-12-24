package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class User(
    @DocumentId
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.STUDENT.key,
    val status: String = AccountStatus.ACTIVE.key,
    val departmentId: String = "",
    val departmentName: String = "",
    val referenceId: String = "", // studentId or teacherId
    val avatarUrl: String = "",
    val fcmToken: String = "",
    val notificationsEnabled: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
) {
    fun roleEnum(): UserRole? = UserRole.fromKey(role)
    fun statusEnum(): AccountStatus = AccountStatus.fromKey(status)
    fun isActive(): Boolean = statusEnum() == AccountStatus.ACTIVE
}
