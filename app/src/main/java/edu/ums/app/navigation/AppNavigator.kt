package edu.ums.app.navigation

import android.content.Context
import android.content.Intent
import edu.ums.app.models.UserRole
import edu.ums.app.ui.announcements.AnnouncementsActivity
import edu.ums.app.ui.attendance.AttendanceManagementActivity
import edu.ums.app.ui.auth.ForgotPasswordActivity
import edu.ums.app.ui.auth.LoginActivity
import edu.ums.app.ui.auth.RegisterStudentActivity
import edu.ums.app.ui.courses.CourseManagementActivity
import edu.ums.app.ui.dashboard.FinanceDashboardActivity
import edu.ums.app.ui.dashboard.HodDashboardActivity
import edu.ums.app.ui.dashboard.StudentDashboardActivity
import edu.ums.app.ui.dashboard.TeacherDashboardActivity
import edu.ums.app.ui.departments.DepartmentManagementActivity
import edu.ums.app.ui.fees.FeeChallanActivity
import edu.ums.app.ui.fees.FeeManagementActivity
import edu.ums.app.ui.fees.PaymentHistoryActivity
import edu.ums.app.ui.notifications.NotificationsActivity
import edu.ums.app.ui.profile.UserProfileActivity
import edu.ums.app.ui.results.MarksResultsActivity
import edu.ums.app.ui.semesters.SemesterManagementActivity
import edu.ums.app.ui.settings.SettingsActivity
import edu.ums.app.ui.students.StudentManagementActivity
import edu.ums.app.ui.students.StudentProfileActivity
import edu.ums.app.ui.teachers.TeacherManagementActivity
import edu.ums.app.ui.users.UserAccountManagementActivity

object AppNavigator {

    fun openLoginClearTask(context: Context) {
        val intent = Intent(context, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
    }

    fun openForgotPassword(context: Context) {
        context.startActivity(Intent(context, ForgotPasswordActivity::class.java))
    }

    fun openRegisterStudent(context: Context) {
        context.startActivity(Intent(context, RegisterStudentActivity::class.java))
    }

    fun openDashboardForRole(context: Context, role: UserRole) {
        val targetClass = when (role) {
            UserRole.FINANCE_ADMIN -> FinanceDashboardActivity::class.java
            UserRole.HOD -> HodDashboardActivity::class.java
            UserRole.TEACHER -> TeacherDashboardActivity::class.java
            UserRole.STUDENT -> StudentDashboardActivity::class.java
        }
        val intent = Intent(context, targetClass).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
    }

    fun openStudentManagement(context: Context) {
        context.startActivity(Intent(context, StudentManagementActivity::class.java))
    }

    fun openStudentProfile(context: Context, studentId: String) {
        val intent = Intent(context, StudentProfileActivity::class.java).apply {
            putExtra(IntentExtras.STUDENT_ID, studentId)
        }
        context.startActivity(intent)
    }

    fun openTeacherManagement(context: Context) {
        context.startActivity(Intent(context, TeacherManagementActivity::class.java))
    }

    fun openDepartmentManagement(context: Context) {
        context.startActivity(Intent(context, DepartmentManagementActivity::class.java))
    }

    fun openCourseManagement(context: Context, courseId: String? = null) {
        val intent = Intent(context, CourseManagementActivity::class.java).apply {
            courseId?.let { putExtra(IntentExtras.COURSE_ID, it) }
        }
        context.startActivity(intent)
    }

    fun openSemesterManagement(context: Context) {
        context.startActivity(Intent(context, SemesterManagementActivity::class.java))
    }

    fun openFeeManagement(context: Context, initialTab: Int = 0) {
        val intent = Intent(context, FeeManagementActivity::class.java).apply {
            putExtra(IntentExtras.INITIAL_TAB, initialTab)
        }
        context.startActivity(intent)
    }

    fun openFeeChallan(context: Context, feeRecordId: String) {
        val intent = Intent(context, FeeChallanActivity::class.java).apply {
            putExtra(IntentExtras.FEE_RECORD_ID, feeRecordId)
        }
        context.startActivity(intent)
    }

    fun openPaymentHistory(context: Context) {
        context.startActivity(Intent(context, PaymentHistoryActivity::class.java))
    }

    fun openAttendance(context: Context, courseId: String? = null) {
        val intent = Intent(context, AttendanceManagementActivity::class.java).apply {
            courseId?.let { putExtra(IntentExtras.COURSE_ID, it) }
        }
        context.startActivity(intent)
    }

    fun openMarksResults(context: Context, courseId: String? = null) {
        val intent = Intent(context, MarksResultsActivity::class.java).apply {
            courseId?.let { putExtra(IntentExtras.COURSE_ID, it) }
        }
        context.startActivity(intent)
    }

    fun openAnnouncements(context: Context) {
        context.startActivity(Intent(context, AnnouncementsActivity::class.java))
    }

    fun openNotifications(context: Context) {
        context.startActivity(Intent(context, NotificationsActivity::class.java))
    }

    fun openSettings(context: Context) {
        context.startActivity(Intent(context, SettingsActivity::class.java))
    }

    fun openUserProfile(context: Context) {
        context.startActivity(Intent(context, UserProfileActivity::class.java))
    }

    fun openUserAccountManagement(context: Context) {
        context.startActivity(Intent(context, UserAccountManagementActivity::class.java))
    }
}
