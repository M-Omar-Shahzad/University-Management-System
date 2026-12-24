package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.Course
import edu.ums.app.models.ResultRecord
import edu.ums.app.models.UserRole
import edu.ums.app.repositories.CourseRepository
import edu.ums.app.repositories.EnrollmentRepository
import edu.ums.app.repositories.ResultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ResultViewModel(
    private val resultRepo: ResultRepository = ResultRepository(),
    private val courseRepo: CourseRepository = CourseRepository(),
    private val enrollmentRepo: EnrollmentRepository = EnrollmentRepository()
) : ViewModel() {

    private val _courses = MutableStateFlow<List<Course>>(emptyList())
    val courses: StateFlow<List<Course>> = _courses.asStateFlow()

    private val _resultsState = MutableStateFlow<Resource<List<ResultRecord>>>(Resource.Loading)
    val resultsState: StateFlow<Resource<List<ResultRecord>>> = _resultsState.asStateFlow()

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

    fun loadCourseResultsSheet(course: Course) {
        viewModelScope.launch {
            _resultsState.value = Resource.Loading
            val existingRes = resultRepo.getResultsByCourse(course.id)
            val enrollRes = enrollmentRepo.getEnrollmentsByCourse(course.id)
            if (enrollRes is Resource.Error) {
                _resultsState.value = enrollRes
                return@launch
            }
            val enrollments = (enrollRes as Resource.Success).data
            val existingMap = (existingRes as? Resource.Success)?.data?.associateBy { it.studentId }.orEmpty()
            val merged = enrollments.map { enr ->
                existingMap[enr.studentId] ?: ResultRecord(
                    id = "${course.id}_${enr.studentId}",
                    studentId = enr.studentId,
                    studentUserId = enr.studentUserId,
                    studentName = enr.studentName,
                    registrationNumber = enr.registrationNumber,
                    courseId = course.id,
                    courseCode = course.code,
                    courseTitle = course.title,
                    creditHours = course.creditHours,
                    departmentId = course.departmentId,
                    semesterId = course.semesterId,
                    semesterName = course.semesterName,
                    teacherUserId = course.teacherUserId
                )
            }
            _resultsState.value = Resource.Success(merged)
        }
    }

    fun loadStudentResults(studentUserId: String) {
        viewModelScope.launch {
            _resultsState.value = Resource.Loading
            _resultsState.value = resultRepo.getResultsByStudent(studentUserId)
        }
    }

    fun saveResult(record: ResultRecord, course: Course?) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = resultRepo.saveResult(record)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success(
                        "Saved marks for ${res.data.studentName} (${res.data.grade}, ${res.data.totalMarks}/100)."
                    )
                    course?.let { loadCourseResultsSheet(it) }
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun clearActionState() {
        _actionState.value = null
    }
}
