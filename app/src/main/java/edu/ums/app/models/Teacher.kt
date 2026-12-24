package edu.ums.app.models

import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Teacher(
    val id: String = "",
    val userId: String = "",
    val employeeId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val designation: String = "Lecturer",
    val qualification: String = "",
    val departmentId: String = "",
    val departmentName: String = "",
    @get:PropertyName("isHod")
    @set:PropertyName("isHod")
    var isHod: Boolean = false,
    val status: String = AccountStatus.ACTIVE.key,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
)
