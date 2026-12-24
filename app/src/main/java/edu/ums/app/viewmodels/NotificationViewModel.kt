package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.AppNotification
import edu.ums.app.repositories.NotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class NotificationViewModel(
    private val repo: NotificationRepository = NotificationRepository()
) : ViewModel() {

    private val _state = MutableStateFlow<Resource<List<AppNotification>>>(Resource.Loading)
    val state: StateFlow<Resource<List<AppNotification>>> = _state.asStateFlow()

    fun loadNotifications(uid: String) {
        viewModelScope.launch {
            _state.value = Resource.Loading
            _state.value = repo.getNotificationsForUser(uid)
        }
    }

    fun markAsRead(notificationId: String, uid: String) {
        viewModelScope.launch {
            repo.markAsRead(notificationId)
            loadNotifications(uid)
        }
    }

    fun markAllAsRead(uid: String) {
        viewModelScope.launch {
            val current = (_state.value as? Resource.Success)?.data.orEmpty()
            repo.markAllAsRead(current)
            loadNotifications(uid)
        }
    }
}
