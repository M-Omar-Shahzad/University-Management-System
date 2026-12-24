package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.AttendanceRecord
import edu.ums.app.models.Course
import edu.ums.app.models.UserRole
import edu.ums.app.repositories.AttendanceRepository
import edu.ums.app.repositories.CourseRepository
import edu.ums.app.repositories.EnrollmentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AttendanceViewModel(
    private val attendanceRepo: AttendanceRepository = AttendanceRepository(),
    private val courseRepo: CourseRepository = CourseRepository(),
    private val enrollmentRepo: EnrollmentRepository = EnrollmentRepository()
) : ViewModel() {

    private val _courses = MutableStateFlow<List<Course>>(emptyList())
    val courses: StateFlow<List<Course>> = _courses.asStateFlow()

    private val _sheetState = MutableStateFlow<Resource<List<AttendanceRecord>>>(Resource.Loading)
    val sheetState: StateFlow<Resource<List<AttendanceRecord>>> = _sheetState.asStateFlow()

    private val _actionState = MutableStateFlow<Resource<String>?>(null)
    val actionState: StateFlow<Resource<String>?> = _actionState.asStateFlow()

    fun loadCourses(role: UserRole, userId: String, departmentId: String) {
        viewModelScope.launch {
            _courses.value = when (role) {
                UserRole.TEACHER -> (courseRepo.getCoursesByTeacher(userId) as? Resource.Success)?.data.orEmpty()
                UserRole.HOD -> (courseRepo.getCoursesByDepartment(departmentId) as? Resource.Success)?.data.orEmpty()
                UserRole.FINANCE_ADMIN -> (courseRepo.getAllCourses() as? Resource.Success)?.data.orEmpty()
                UserRole.STUDENT -> emptyList()
            }
        }
    }

    fun loadAttendanceSheet(course: Course, date: String) {
        viewModelScope.launch {
            _sheetState.value = Resource.Loading
            val existingRes = attendanceRepo.getAttendanceByCourseAndDate(course.id, date)
            val enrollRes = enrollmentRepo.getEnrollmentsByCourse(course.id)
            if (enrollRes is Resource.Error) {
                _sheetState.value = enrollRes
                return@launch
            }
            val enrollments = (enrollRes as Resource.Success).data
            val existingMap = (existingRes as? Resource.Success)?.data?.associateBy { it.studentId }.orEmpty()

            val merged = enrollments.map { enr ->
                existingMap[enr.studentId] ?: AttendanceRecord(
                    id = "${course.id}_${enr.studentId}_$date",
                    studentId = enr.studentId,
                    studentUserId = enr.studentUserId,
                    studentName = enr.studentName,
                    registrationNumber = enr.registrationNumber,
                    courseId = course.id,
                    courseCode = course.code,
                    courseTitle = course.title,
                    departmentId = course.departmentId,
                    semesterId = course.semesterId,
                    teacherUserId = course.teacherUserId,
                    date = date,
                    status = AttendanceRecord.STATUS_PRESENT
                )
            }
            _sheetState.value = Resource.Success(merged)
        }
    }

    fun loadStudentAttendance(studentUserId: String) {
        viewModelScope.launch {
            _sheetState.value = Resource.Loading
            _sheetState.value = attendanceRepo.getAttendanceByStudent(studentUserId)
        }
    }

    fun saveAttendance(records: List<AttendanceRecord>) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = attendanceRepo.saveAttendanceBatch(records)) {
                is Resource.Success -> _actionState.value = Resource.Success("Saved attendance for ${res.data} student(s).")
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun clearActionState() {
        _actionState.value = null
    }
}
