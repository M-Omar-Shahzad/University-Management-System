package edu.ums.app.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.Department
import edu.ums.app.models.Semester
import edu.ums.app.models.Student
import edu.ums.app.repositories.DepartmentRepository
import edu.ums.app.repositories.SemesterRepository
import edu.ums.app.repositories.StudentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class StudentViewModel(
    private val studentRepo: StudentRepository = StudentRepository(),
    private val departmentRepo: DepartmentRepository = DepartmentRepository(),
    private val semesterRepo: SemesterRepository = SemesterRepository()
) : ViewModel() {

    private val _studentsState = MutableStateFlow<Resource<List<Student>>>(Resource.Loading)
    val studentsState: StateFlow<Resource<List<Student>>> = _studentsState.asStateFlow()

    private val _studentDetailState = MutableStateFlow<Resource<Student>>(Resource.Loading)
    val studentDetailState: StateFlow<Resource<Student>> = _studentDetailState.asStateFlow()

    private val _actionState = MutableStateFlow<Resource<String>?>(null)
    val actionState: StateFlow<Resource<String>?> = _actionState.asStateFlow()

    private val _departments = MutableStateFlow<List<Department>>(emptyList())
    val departments: StateFlow<List<Department>> = _departments.asStateFlow()

    private val _semesters = MutableStateFlow<List<Semester>>(emptyList())
    val semesters: StateFlow<List<Semester>> = _semesters.asStateFlow()

    fun loadAllStudents() {
        viewModelScope.launch {
            _studentsState.value = Resource.Loading
            _studentsState.value = studentRepo.getAllStudents()
        }
    }

    fun loadDepartmentStudents(departmentId: String) {
        viewModelScope.launch {
            _studentsState.value = Resource.Loading
            _studentsState.value = studentRepo.getStudentsByDepartment(departmentId)
        }
    }

    fun loadLookups() {
        viewModelScope.launch {
            (_departments as MutableStateFlow).value =
                (departmentRepo.getAllDepartments() as? Resource.Success)?.data.orEmpty()
            (_semesters as MutableStateFlow).value =
                (semesterRepo.getAllSemesters() as? Resource.Success)?.data.orEmpty()
        }
    }

    fun loadStudentById(studentId: String) {
        viewModelScope.launch {
            _studentDetailState.value = Resource.Loading
            _studentDetailState.value = studentRepo.getStudentById(studentId)
        }
    }

    fun registerStudent(context: Context, student: Student, password: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = studentRepo.registerStudent(context, student, password)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Student ${res.data.fullName} registered successfully.")
                    loadAllStudents()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun updateStudentAcademicInfo(
        studentId: String,
        phone: String,
        departmentId: String,
        departmentName: String,
        semesterId: String,
        semesterName: String,
        semesterNumber: Int,
        status: String
    ) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = studentRepo.updateStudentAcademicInfo(
                studentId, phone, departmentId, departmentName,
                semesterId, semesterName, semesterNumber, status
            )) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Student record updated (identity fields remain locked).")
                    loadStudentById(studentId)
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun updateOwnPhone(studentId: String, phone: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = studentRepo.updateOwnPhone(studentId, phone)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Phone number updated.")
                    loadStudentById(studentId)
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun approveStudent(studentId: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = studentRepo.approveStudent(studentId)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Student approved and activated.")
                    loadStudentById(studentId)
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun selfRegisterStudent(student: Student, password: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = studentRepo.selfRegisterStudent(student, password)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("SUBMITTED")
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun deleteStudent(studentId: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = studentRepo.deleteStudent(studentId)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Student record deactivated and removed.")
                    loadAllStudents()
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
