package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.Department
import edu.ums.app.repositories.DepartmentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class DepartmentViewModel(
    private val repo: DepartmentRepository = DepartmentRepository()
) : ViewModel() {

    private val _state = MutableStateFlow<Resource<List<Department>>>(Resource.Loading)
    val state: StateFlow<Resource<List<Department>>> = _state.asStateFlow()

    private val _actionState = MutableStateFlow<Resource<String>?>(null)
    val actionState: StateFlow<Resource<String>?> = _actionState.asStateFlow()

    fun loadDepartments() {
        viewModelScope.launch {
            _state.value = Resource.Loading
            _state.value = repo.getAllDepartments()
        }
    }

    fun saveDepartment(department: Department) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = repo.saveDepartment(department)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Department ${res.data.name} saved.")
                    loadDepartments()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun deleteDepartment(id: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = repo.deleteDepartment(id)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Department deleted.")
                    loadDepartments()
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
