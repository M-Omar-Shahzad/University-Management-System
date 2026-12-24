package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Enrollment(
    @DocumentId
    val id: String = "",
    val studentId: String = "",
    val studentUserId: String = "",
    val studentName: String = "",
    val registrationNumber: String = "",
    val courseId: String = "",
    val courseCode: String = "",
    val courseTitle: String = "",
    val creditHours: Int = 3,
    val teacherUserId: String = "",
    val teacherName: String = "",
    val departmentId: String = "",
    val semesterId: String = "",
    val semesterName: String = "",
    val status: String = STATUS_ENROLLED,
    @ServerTimestamp
    val enrolledAt: Date? = null
) {
    companion object {
        const val STATUS_ENROLLED = "ENROLLED"
        const val STATUS_DROPPED = "DROPPED"
        const val STATUS_COMPLETED = "COMPLETED"
    }
}
