package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class ResultRecord(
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
    val departmentId: String = "",
    val semesterId: String = "",
    val semesterName: String = "",
    val teacherUserId: String = "",
    val midtermMarks: Double = 0.0, // out of 30
    val assignmentMarks: Double = 0.0, // out of 20
    val finalMarks: Double = 0.0, // out of 50
    val totalMarks: Double = 0.0, // out of 100
    val grade: String = "F",
    val gpaPoint: Double = 0.0,
    val status: String = STATUS_PUBLISHED,
    val remarks: String = "",
    @ServerTimestamp
    val updatedAt: Date? = null
) {
    companion object {
        const val STATUS_DRAFT = "DRAFT"
        const val STATUS_PUBLISHED = "PUBLISHED"
    }
}
