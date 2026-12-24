package edu.ums.app.repositories

import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.AppNotification
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class NotificationRepository {

    private val collection get() = FirebaseProvider.firestore.collection(FirestoreCollections.NOTIFICATIONS)

    suspend fun getNotificationsForUser(uid: String): Resource<List<AppNotification>> {
        return try {
            val snapshot = collection
                .whereEqualTo("recipientUid", uid)
                .get()
                .await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(AppNotification::class.java)?.copy(id = doc.id)
            }.sortedByDescending { it.createdAt }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun markAsRead(notificationId: String): Resource<Unit> {
        return try {
            collection.document(notificationId).update("isRead", true).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun markAllAsRead(notifications: List<AppNotification>): Resource<Unit> {
        return try {
            val unread = notifications.filter { !it.isRead }
            if (unread.isEmpty()) return Resource.Success(Unit)
            val batch = FirebaseProvider.firestore.batch()
            unread.forEach { n ->
                batch.update(collection.document(n.id), "isRead", true)
            }
            batch.commit().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
