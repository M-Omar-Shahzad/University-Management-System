package edu.ums.app.models

import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

data class Department(
    @DocumentId
    val id: String = "",
    val code: String = "",
    val name: String = "",
    val description: String = "",
    val hodUserId: String = "",
    val hodName: String = "",
    val active: Boolean = true,
    @ServerTimestamp
    val createdAt: Date? = null,
    @ServerTimestamp
    val updatedAt: Date? = null
)
