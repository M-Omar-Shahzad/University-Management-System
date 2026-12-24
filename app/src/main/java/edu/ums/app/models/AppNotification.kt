package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class AppNotification(
    @DocumentId
    val id: String = "",
    val recipientUid: String = "", // specific user UID or "ALL"
    val targetRole: String = "", // optional role broadcast filter
    val departmentId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = TYPE_GENERAL, // FEE, ACADEMIC, ATTENDANCE, RESULT, SYSTEM, GENERAL
    val isRead: Boolean = false,
    val referenceId: String = "",
    @ServerTimestamp
    val createdAt: Date? = null
) {
    companion object {
        const val TYPE_FEE = "FEE"
        const val TYPE_ACADEMIC = "ACADEMIC"
        const val TYPE_ATTENDANCE = "ATTENDANCE"
        const val TYPE_RESULT = "RESULT"
        const val TYPE_SYSTEM = "SYSTEM"
        const val TYPE_GENERAL = "GENERAL"
    }
}
