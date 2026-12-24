package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Announcement(
    @DocumentId
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val targetAudience: String = AUDIENCE_ALL, // ALL, STUDENTS, TEACHERS, DEPARTMENT
    val departmentId: String = "",
    val departmentName: String = "",
    val priority: String = PRIORITY_NORMAL, // NORMAL, IMPORTANT, URGENT
    val authorUid: String = "",
    val authorName: String = "",
    val authorRole: String = "",
    @ServerTimestamp
    val createdAt: Date? = null
) {
    companion object {
        const val AUDIENCE_ALL = "ALL"
        const val AUDIENCE_STUDENTS = "STUDENTS"
        const val AUDIENCE_TEACHERS = "TEACHERS"
        const val AUDIENCE_DEPARTMENT = "DEPARTMENT"

        const val PRIORITY_NORMAL = "NORMAL"
        const val PRIORITY_IMPORTANT = "IMPORTANT"
        const val PRIORITY_URGENT = "URGENT"
    }
}
