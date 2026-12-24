package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Course(
    @DocumentId
    val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val creditHours: Int = 3,
    val departmentId: String = "",
    val departmentName: String = "",
    val semesterId: String = "",
    val semesterName: String = "",
    val semesterNumber: Int = 1,
    val teacherId: String = "",
    val teacherUserId: String = "",
    val teacherName: String = "",
    val schedule: String = "", // e.g. "Mon/Wed 09:00 - 10:30, Room 204"
    val active: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
)
