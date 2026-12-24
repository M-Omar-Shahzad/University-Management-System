package edu.ums.app.models

data class FinanceDashboardSummary(
    val totalStudents: Int = 0,
    val totalCollected: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val paidChallans: Int = 0,
    val unpaidChallans: Int = 0,
    val partialChallans: Int = 0,
    val departmentCount: Int = 0,
    val activeSemesterName: String = "Not Set",
    val unreadNotifications: Int = 0
)

data class HodDashboardSummary(
    val departmentName: String = "",
    val departmentCode: String = "",
    val totalStudents: Int = 0,
    val totalTeachers: Int = 0,
    val totalCourses: Int = 0,
    val totalEnrollments: Int = 0,
    val averageGpa: Double = 0.0,
    val averageAttendancePercent: Double = 0.0,
    val unreadNotifications: Int = 0
)

data class TeacherDashboardSummary(
    val assignedCoursesCount: Int = 0,
    val totalEnrolledStudents: Int = 0,
    val todayClassesLabel: String = "",
    val upcomingCourses: List<Course> = emptyList(),
    val unreadNotifications: Int = 0
)

data class StudentDashboardSummary(
    val student: Student? = null,
    val enrolledCoursesCount: Int = 0,
    val attendancePercent: Double = 0.0,
    val cgpa: Double = 0.0,
    val outstandingFees: Double = 0.0,
    val paidFees: Double = 0.0,
    val latestAnnouncements: List<Announcement> = emptyList(),
    val unreadNotifications: Int = 0
)

data class QuickAction(
    val id: String,
    val title: String,
    val subtitle: String,
    val iconRes: Int,
    val accentColorRes: Int
)

data class AttendanceSummaryItem(
    val courseId: String,
    val courseCode: String,
    val courseTitle: String,
    val totalClasses: Int,
    val presentCount: Int,
    val lateCount: Int,
    val absentCount: Int
) {
    val percentage: Double
        get() = if (totalClasses == 0) 0.0 else ((presentCount + lateCount) * 100.0) / totalClasses
}
