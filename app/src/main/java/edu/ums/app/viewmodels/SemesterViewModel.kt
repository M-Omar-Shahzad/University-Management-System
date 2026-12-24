package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.Semester
import edu.ums.app.repositories.SemesterRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SemesterViewModel(
    private val repo: SemesterRepository = SemesterRepository()
) : ViewModel() {

    private val _state = MutableStateFlow<Resource<List<Semester>>>(Resource.Loading)
    val state: StateFlow<Resource<List<Semester>>> = _state.asStateFlow()

    private val _actionState = MutableStateFlow<Resource<String>?>(null)
    val actionState: StateFlow<Resource<String>?> = _actionState.asStateFlow()

    fun loadSemesters() {
        viewModelScope.launch {
            _state.value = Resource.Loading
            _state.value = repo.getAllSemesters()
        }
    }

    fun saveSemester(semester: Semester) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = repo.saveSemester(semester)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Semester ${res.data.name} saved.")
                    loadSemesters()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun deleteSemester(id: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = repo.deleteSemester(id)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Semester deleted.")
                    loadSemesters()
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
