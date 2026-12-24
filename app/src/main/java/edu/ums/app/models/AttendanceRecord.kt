package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class AttendanceRecord(
    @DocumentId
    val id: String = "",
    val studentId: String = "",
    val studentUserId: String = "",
    val studentName: String = "",
    val registrationNumber: String = "",
    val courseId: String = "",
    val courseCode: String = "",
    val courseTitle: String = "",
    val departmentId: String = "",
    val semesterId: String = "",
    val teacherUserId: String = "",
    val date: String = "", // yyyy-MM-dd
    val status: String = STATUS_PRESENT,
    val remarks: String = "",
    @ServerTimestamp
    val recordedAt: Date? = null
) {
    companion object {
        const val STATUS_PRESENT = "PRESENT"
        const val STATUS_ABSENT = "ABSENT"
        const val STATUS_LATE = "LATE"
    }
}
