package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.Announcement
import edu.ums.app.models.UserRole
import edu.ums.app.repositories.AnnouncementRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AnnouncementViewModel(
    private val repo: AnnouncementRepository = AnnouncementRepository()
) : ViewModel() {

    private val _state = MutableStateFlow<Resource<List<Announcement>>>(Resource.Loading)
    val state: StateFlow<Resource<List<Announcement>>> = _state.asStateFlow()

    private val _actionState = MutableStateFlow<Resource<String>?>(null)
    val actionState: StateFlow<Resource<String>?> = _actionState.asStateFlow()

    fun loadAnnouncements(role: UserRole, departmentId: String) {
        viewModelScope.launch {
            _state.value = Resource.Loading
            _state.value = repo.getAnnouncementsForUser(role, departmentId)
        }
    }

    fun createAnnouncement(announcement: Announcement, role: UserRole, departmentId: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = repo.createAnnouncement(announcement)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Announcement published.")
                    loadAnnouncements(role, departmentId)
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun deleteAnnouncement(id: String, role: UserRole, departmentId: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = repo.deleteAnnouncement(id)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Announcement deleted.")
                    loadAnnouncements(role, departmentId)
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
