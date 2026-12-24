package edu.ums.app.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.Department
import edu.ums.app.models.Teacher
import edu.ums.app.repositories.DepartmentRepository
import edu.ums.app.repositories.TeacherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class TeacherViewModel(
    private val teacherRepo: TeacherRepository = TeacherRepository(),
    private val departmentRepo: DepartmentRepository = DepartmentRepository()
) : ViewModel() {

    private val _teachersState = MutableStateFlow<Resource<List<Teacher>>>(Resource.Loading)
    val teachersState: StateFlow<Resource<List<Teacher>>> = _teachersState.asStateFlow()

    private val _departments = MutableStateFlow<List<Department>>(emptyList())
    val departments: StateFlow<List<Department>> = _departments.asStateFlow()

    private val _actionState = MutableStateFlow<Resource<String>?>(null)
    val actionState: StateFlow<Resource<String>?> = _actionState.asStateFlow()

    fun loadAllTeachers() {
        viewModelScope.launch {
            _teachersState.value = Resource.Loading
            _teachersState.value = teacherRepo.getAllTeachers()
        }
    }

    fun loadDepartmentTeachers(departmentId: String) {
        viewModelScope.launch {
            _teachersState.value = Resource.Loading
            _teachersState.value = teacherRepo.getTeachersByDepartment(departmentId)
        }
    }

    fun loadDepartments() {
        viewModelScope.launch {
            _departments.value = (departmentRepo.getAllDepartments() as? Resource.Success)?.data.orEmpty()
        }
    }

    fun registerTeacher(context: Context, teacher: Teacher, password: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = teacherRepo.registerTeacher(context, teacher, password)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Teacher ${res.data.fullName} registered.")
                    loadAllTeachers()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun updateTeacher(teacher: Teacher) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = teacherRepo.updateTeacher(teacher)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Teacher updated successfully.")
                    loadAllTeachers()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun deleteTeacher(teacher: Teacher) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = teacherRepo.deleteTeacher(teacher)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Teacher removed and account deactivated.")
                    loadAllTeachers()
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
