package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.Department
import edu.ums.app.models.User
import edu.ums.app.repositories.DepartmentRepository
import edu.ums.app.repositories.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UserManagementViewModel(
    private val userRepo: UserRepository = UserRepository(),
    private val departmentRepo: DepartmentRepository = DepartmentRepository()
) : ViewModel() {

    private val _usersState = MutableStateFlow<Resource<List<User>>>(Resource.Loading)
    val usersState: StateFlow<Resource<List<User>>> = _usersState.asStateFlow()

    private val _departments = MutableStateFlow<List<Department>>(emptyList())
    val departments: StateFlow<List<Department>> = _departments.asStateFlow()

    private val _actionState = MutableStateFlow<Resource<String>?>(null)
    val actionState: StateFlow<Resource<String>?> = _actionState.asStateFlow()

    fun loadUsers() {
        viewModelScope.launch {
            _usersState.value = Resource.Loading
            _usersState.value = userRepo.getAllUsers()
            _departments.value = (departmentRepo.getAllDepartments() as? Resource.Success)?.data.orEmpty()
        }
    }

    fun updateStatus(uid: String, status: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = userRepo.updateAccountStatus(uid, status)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Account status updated to $status.")
                    loadUsers()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun updateRole(uid: String, role: String, departmentId: String, departmentName: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = userRepo.updateUserRoleAndDepartment(uid, role, departmentId, departmentName)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("User permissions updated.")
                    loadUsers()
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
