package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.Course
import edu.ums.app.models.Department
import edu.ums.app.models.Enrollment
import edu.ums.app.models.Semester
import edu.ums.app.models.Student
import edu.ums.app.models.Teacher
import edu.ums.app.models.UserRole
import edu.ums.app.repositories.CourseRepository
import edu.ums.app.repositories.DepartmentRepository
import edu.ums.app.repositories.EnrollmentRepository
import edu.ums.app.repositories.SemesterRepository
import edu.ums.app.repositories.StudentRepository
import edu.ums.app.repositories.TeacherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CourseViewModel(
    private val courseRepo: CourseRepository = CourseRepository(),
    private val departmentRepo: DepartmentRepository = DepartmentRepository(),
    private val semesterRepo: SemesterRepository = SemesterRepository(),
    private val teacherRepo: TeacherRepository = TeacherRepository(),
    private val studentRepo: StudentRepository = StudentRepository(),
    private val enrollmentRepo: EnrollmentRepository = EnrollmentRepository()
) : ViewModel() {

    private val _coursesState = MutableStateFlow<Resource<List<Course>>>(Resource.Loading)
    val coursesState: StateFlow<Resource<List<Course>>> = _coursesState.asStateFlow()

    private val _enrollmentsState = MutableStateFlow<Resource<List<Enrollment>>>(Resource.Loading)
    val enrollmentsState: StateFlow<Resource<List<Enrollment>>> = _enrollmentsState.asStateFlow()

    private val _departments = MutableStateFlow<List<Department>>(emptyList())
    val departments: StateFlow<List<Department>> = _departments.asStateFlow()

    private val _semesters = MutableStateFlow<List<Semester>>(emptyList())
    val semesters: StateFlow<List<Semester>> = _semesters.asStateFlow()

    private val _teachers = MutableStateFlow<List<Teacher>>(emptyList())
    val teachers: StateFlow<List<Teacher>> = _teachers.asStateFlow()

    private val _students = MutableStateFlow<List<Student>>(emptyList())
    val students: StateFlow<List<Student>> = _students.asStateFlow()

    private val _actionState = MutableStateFlow<Resource<String>?>(null)
    val actionState: StateFlow<Resource<String>?> = _actionState.asStateFlow()

    fun loadCoursesForRole(role: UserRole, userId: String, departmentId: String) {
        viewModelScope.launch {
            _coursesState.value = Resource.Loading
            _coursesState.value = when (role) {
                UserRole.FINANCE_ADMIN -> courseRepo.getAllCourses()
                UserRole.HOD -> courseRepo.getCoursesByDepartment(departmentId)
                UserRole.TEACHER -> courseRepo.getCoursesByTeacher(userId)
                UserRole.STUDENT -> {
                    val enrollments = enrollmentRepo.getEnrollmentsByStudent(userId)
                    if (enrollments is Resource.Success) {
                        val allCourses = (courseRepo.getCoursesByDepartment(departmentId) as? Resource.Success)?.data.orEmpty()
                        val enrolledIds = enrollments.data.map { it.courseId }.toSet()
                        Resource.Success(allCourses.filter { enrolledIds.contains(it.id) })
                    } else {
                        enrollments as Resource.Error
                    }
                }
            }
        }
    }

    fun loadLookups(role: UserRole, departmentId: String) {
        viewModelScope.launch {
            _departments.value = (departmentRepo.getAllDepartments() as? Resource.Success)?.data.orEmpty()
            _semesters.value = (semesterRepo.getAllSemesters() as? Resource.Success)?.data.orEmpty()
            _teachers.value = if (role == UserRole.HOD && departmentId.isNotBlank()) {
                (teacherRepo.getTeachersByDepartment(departmentId) as? Resource.Success)?.data.orEmpty()
            } else {
                (teacherRepo.getAllTeachers() as? Resource.Success)?.data.orEmpty()
            }
            _students.value = if (role == UserRole.HOD && departmentId.isNotBlank()) {
                (studentRepo.getStudentsByDepartment(departmentId) as? Resource.Success)?.data.orEmpty()
            } else if (role == UserRole.FINANCE_ADMIN) {
                (studentRepo.getAllStudents() as? Resource.Success)?.data.orEmpty()
            } else {
                emptyList()
            }
        }
    }

    fun loadEnrollmentsForCourse(courseId: String) {
        viewModelScope.launch {
            _enrollmentsState.value = Resource.Loading
            _enrollmentsState.value = enrollmentRepo.getEnrollmentsByCourse(courseId)
        }
    }

    fun saveCourse(course: Course, role: UserRole, userId: String, departmentId: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = courseRepo.saveCourse(course)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Course ${res.data.code} saved.")
                    loadCoursesForRole(role, userId, departmentId)
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun deleteCourse(courseId: String, role: UserRole, userId: String, departmentId: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = courseRepo.deleteCourse(courseId)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Course deleted.")
                    loadCoursesForRole(role, userId, departmentId)
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun enrollStudent(student: Student, course: Course) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            val enrollment = Enrollment(
                studentId = student.id,
                studentUserId = student.userId,
                studentName = student.fullName,
                registrationNumber = student.registrationNumber,
                courseId = course.id,
                courseCode = course.code,
                courseTitle = course.title,
                creditHours = course.creditHours,
                teacherUserId = course.teacherUserId,
                teacherName = course.teacherName,
                departmentId = course.departmentId,
                semesterId = course.semesterId,
                semesterName = course.semesterName
            )
            when (val res = enrollmentRepo.enrollStudent(enrollment)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("${student.fullName} enrolled in ${course.code}.")
                    loadEnrollmentsForCourse(course.id)
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun removeEnrollment(enrollmentId: String, courseId: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = enrollmentRepo.removeEnrollment(enrollmentId)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Enrollment removed.")
                    loadEnrollmentsForCourse(courseId)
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
