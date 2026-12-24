package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.FinanceDashboardSummary
import edu.ums.app.models.HodDashboardSummary
import edu.ums.app.models.StudentDashboardSummary
import edu.ums.app.models.TeacherDashboardSummary
import edu.ums.app.models.UserRole
import edu.ums.app.repositories.AnnouncementRepository
import edu.ums.app.repositories.AttendanceRepository
import edu.ums.app.repositories.CourseRepository
import edu.ums.app.repositories.DepartmentRepository
import edu.ums.app.repositories.EnrollmentRepository
import edu.ums.app.repositories.FeeRepository
import edu.ums.app.repositories.NotificationRepository
import edu.ums.app.repositories.ResultRepository
import edu.ums.app.repositories.SemesterRepository
import edu.ums.app.repositories.StudentRepository
import edu.ums.app.repositories.TeacherRepository
import edu.ums.app.utils.GradeCalculator
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DashboardViewModel(
    private val studentRepo: StudentRepository = StudentRepository(),
    private val teacherRepo: TeacherRepository = TeacherRepository(),
    private val departmentRepo: DepartmentRepository = DepartmentRepository(),
    private val courseRepo: CourseRepository = CourseRepository(),
    private val semesterRepo: SemesterRepository = SemesterRepository(),
    private val enrollmentRepo: EnrollmentRepository = EnrollmentRepository(),
    private val feeRepo: FeeRepository = FeeRepository(),
    private val attendanceRepo: AttendanceRepository = AttendanceRepository(),
    private val resultRepo: ResultRepository = ResultRepository(),
    private val announcementRepo: AnnouncementRepository = AnnouncementRepository(),
    private val notificationRepo: NotificationRepository = NotificationRepository()
) : ViewModel() {

    private val _financeState = MutableStateFlow<Resource<FinanceDashboardSummary>>(Resource.Loading)
    val financeState: StateFlow<Resource<FinanceDashboardSummary>> = _financeState.asStateFlow()

    private val _hodState = MutableStateFlow<Resource<HodDashboardSummary>>(Resource.Loading)
    val hodState: StateFlow<Resource<HodDashboardSummary>> = _hodState.asStateFlow()

    private val _teacherState = MutableStateFlow<Resource<TeacherDashboardSummary>>(Resource.Loading)
    val teacherState: StateFlow<Resource<TeacherDashboardSummary>> = _teacherState.asStateFlow()

    private val _studentState = MutableStateFlow<Resource<StudentDashboardSummary>>(Resource.Loading)
    val studentState: StateFlow<Resource<StudentDashboardSummary>> = _studentState.asStateFlow()

    fun loadFinanceDashboard(adminUid: String) {
        viewModelScope.launch {
            _financeState.value = Resource.Loading
            try {
                val studentsD = async { studentRepo.getAllStudents() }
                val feesD = async { feeRepo.getAllFeeRecords() }
                val deptsD = async { departmentRepo.getAllDepartments() }
                val semsD = async { semesterRepo.getAllSemesters() }
                val notifsD = async { notificationRepo.getNotificationsForUser(adminUid) }

                val students = (studentsD.await() as? Resource.Success)?.data.orEmpty()
                val fees = (feesD.await() as? Resource.Success)?.data.orEmpty()
                val depts = (deptsD.await() as? Resource.Success)?.data.orEmpty()
                val sems = (semsD.await() as? Resource.Success)?.data.orEmpty()
                val notifs = (notifsD.await() as? Resource.Success)?.data.orEmpty()

                val activeSem = sems.firstOrNull { it.active }?.name ?: "Not Set"
                _financeState.value = Resource.Success(
                    FinanceDashboardSummary(
                        totalStudents = students.size,
                        totalCollected = fees.sumOf { it.paidAmount },
                        totalOutstanding = fees.sumOf { it.dueAmount },
                        paidChallans = fees.count { it.status == "PAID" },
                        unpaidChallans = fees.count { it.status == "UNPAID" || it.status == "OVERDUE" },
                        partialChallans = fees.count { it.status == "PARTIAL" },
                        departmentCount = depts.size,
                        activeSemesterName = activeSem,
                        unreadNotifications = notifs.count { !it.isRead }
                    )
                )
            } catch (e: Exception) {
                _financeState.value = Resource.Error(e.localizedMessage ?: "Failed to load dashboard.")
            }
        }
    }

    fun loadHodDashboard(hodUid: String, departmentId: String, departmentName: String) {
        viewModelScope.launch {
            _hodState.value = Resource.Loading
            try {
                val studentsD = async { studentRepo.getStudentsByDepartment(departmentId) }
                val teachersD = async { teacherRepo.getTeachersByDepartment(departmentId) }
                val coursesD = async { courseRepo.getCoursesByDepartment(departmentId) }
                val enrollD = async { enrollmentRepo.getEnrollmentsByDepartment(departmentId) }
                val resultsD = async { resultRepo.getResultsByDepartment(departmentId) }
                val attendD = async { attendanceRepo.getAttendanceByDepartment(departmentId) }
                val notifsD = async { notificationRepo.getNotificationsForUser(hodUid) }

                val students = (studentsD.await() as? Resource.Success)?.data.orEmpty()
                val teachers = (teachersD.await() as? Resource.Success)?.data.orEmpty()
                val courses = (coursesD.await() as? Resource.Success)?.data.orEmpty()
                val enrollments = (enrollD.await() as? Resource.Success)?.data.orEmpty()
                val results = (resultsD.await() as? Resource.Success)?.data.orEmpty()
                val attendance = (attendD.await() as? Resource.Success)?.data.orEmpty()
                val notifs = (notifsD.await() as? Resource.Success)?.data.orEmpty()

                val avgGpa = if (results.isEmpty()) 0.0 else results.map { it.gpaPoint }.average()
                val avgAttendance = if (attendance.isEmpty()) 0.0 else {
                    attendance.count { it.status == "PRESENT" || it.status == "LATE" } * 100.0 / attendance.size
                }
                _hodState.value = Resource.Success(
                    HodDashboardSummary(
                        departmentName = departmentName.ifBlank { "Assigned Department" },
                        departmentCode = "",
                        totalStudents = students.size,
                        totalTeachers = teachers.size,
                        totalCourses = courses.size,
                        totalEnrollments = enrollments.size,
                        averageGpa = avgGpa,
                        averageAttendancePercent = avgAttendance,
                        unreadNotifications = notifs.count { !it.isRead }
                    )
                )
            } catch (e: Exception) {
                _hodState.value = Resource.Error(e.localizedMessage ?: "Failed to load HOD dashboard.")
            }
        }
    }

    fun loadTeacherDashboard(teacherUid: String) {
        viewModelScope.launch {
            _teacherState.value = Resource.Loading
            try {
                val coursesRes = courseRepo.getCoursesByTeacher(teacherUid)
                if (coursesRes is Resource.Error) {
                    _teacherState.value = coursesRes
                    return@launch
                }
                val courses = (coursesRes as Resource.Success).data
                var totalStudents = 0
                courses.forEach { course ->
                    val enroll = enrollmentRepo.getEnrollmentsByCourse(course.id)
                    if (enroll is Resource.Success) {
                        totalStudents += enroll.data.size
                    }
                }
                val notifs = (notificationRepo.getNotificationsForUser(teacherUid) as? Resource.Success)?.data.orEmpty()
                _teacherState.value = Resource.Success(
                    TeacherDashboardSummary(
                        assignedCoursesCount = courses.size,
                        totalEnrolledStudents = totalStudents,
                        todayClassesLabel = if (courses.isEmpty()) "No classes assigned yet" else "${courses.size} active course(s)",
                        upcomingCourses = courses.take(5),
                        unreadNotifications = notifs.count { !it.isRead }
                    )
                )
            } catch (e: Exception) {
                _teacherState.value = Resource.Error(e.localizedMessage ?: "Failed to load Teacher dashboard.")
            }
        }
    }

    fun loadStudentDashboard(studentUid: String, departmentId: String) {
        viewModelScope.launch {
            _studentState.value = Resource.Loading
            try {
                val studentD = async { studentRepo.getStudentByUserId(studentUid) }
                val enrollD = async { enrollmentRepo.getEnrollmentsByStudent(studentUid) }
                val feesD = async { feeRepo.getFeeRecordsForStudent(studentUid) }
                val attendD = async { attendanceRepo.getAttendanceByStudent(studentUid) }
                val resultsD = async { resultRepo.getResultsByStudent(studentUid) }
                val annD = async { announcementRepo.getAnnouncementsForUser(UserRole.STUDENT, departmentId) }
                val notifsD = async { notificationRepo.getNotificationsForUser(studentUid) }

                val student = (studentD.await() as? Resource.Success)?.data
                val enrollments = (enrollD.await() as? Resource.Success)?.data.orEmpty()
                val fees = (feesD.await() as? Resource.Success)?.data.orEmpty()
                val attendance = (attendD.await() as? Resource.Success)?.data.orEmpty()
                val results = (resultsD.await() as? Resource.Success)?.data.orEmpty()
                val announcements = (annD.await() as? Resource.Success)?.data.orEmpty()
                val notifs = (notifsD.await() as? Resource.Success)?.data.orEmpty()

                val attendPercent = if (attendance.isEmpty()) 0.0 else {
                    attendance.count { it.status == "PRESENT" || it.status == "LATE" } * 100.0 / attendance.size
                }
                _studentState.value = Resource.Success(
                    StudentDashboardSummary(
                        student = student,
                        enrolledCoursesCount = enrollments.size,
                        attendancePercent = attendPercent,
                        cgpa = GradeCalculator.calculateCgpa(results),
                        outstandingFees = fees.sumOf { it.dueAmount },
                        paidFees = fees.sumOf { it.paidAmount },
                        latestAnnouncements = announcements.take(3),
                        unreadNotifications = notifs.count { !it.isRead }
                    )
                )
            } catch (e: Exception) {
                _studentState.value = Resource.Error(e.localizedMessage ?: "Failed to load Student dashboard.")
            }
        }
    }
}
