package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Semester(
    @DocumentId
    val id: String = "",
    val name: String = "", // e.g. "Fall 2026"
    val code: String = "", // e.g. "F2026"
    val academicYear: String = "", // e.g. "2026-2027"
    val termNumber: Int = 1,
    val startDate: String = "",
    val endDate: String = "",
    val active: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
)
