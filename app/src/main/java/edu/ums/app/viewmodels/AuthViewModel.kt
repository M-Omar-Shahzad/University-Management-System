package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.User
import edu.ums.app.repositories.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val authRepository: AuthRepository = AuthRepository()
) : ViewModel() {

    private val _authState = MutableStateFlow<Resource<User>?>(null)
    val authState: StateFlow<Resource<User>?> = _authState.asStateFlow()

    private val _resetState = MutableStateFlow<Resource<Unit>?>(null)
    val resetState: StateFlow<Resource<Unit>?> = _resetState.asStateFlow()

    fun checkExistingSession() {
        val uid = authRepository.currentFirebaseUid()
        if (uid == null) {
            _authState.value = Resource.Error("NO_SESSION")
            return
        }
        viewModelScope.launch {
            _authState.value = Resource.Loading
            _authState.value = authRepository.fetchVerifiedUser(uid)
        }
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.value = Resource.Loading
            _authState.value = authRepository.login(email, password)
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _resetState.value = Resource.Loading
            _resetState.value = authRepository.sendPasswordReset(email)
        }
    }

    fun clearResetState() {
        _resetState.value = null
    }

    fun logout() {
        authRepository.logout()
        _authState.value = null
    }
}
