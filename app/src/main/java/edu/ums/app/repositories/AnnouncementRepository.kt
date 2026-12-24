package edu.ums.app.repositories

import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.Announcement
import edu.ums.app.models.UserRole
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class AnnouncementRepository {

    private val collection get() = FirebaseProvider.firestore.collection(FirestoreCollections.ANNOUNCEMENTS)

    suspend fun getAnnouncementsForUser(role: UserRole, departmentId: String): Resource<List<Announcement>> {
        return try {
            val snapshot = collection.get().await()
            val all = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Announcement::class.java)?.copy(id = doc.id)
            }
            val filtered = when (role) {
                UserRole.FINANCE_ADMIN -> all
                UserRole.HOD, UserRole.TEACHER -> all.filter { ann ->
                    ann.targetAudience == Announcement.AUDIENCE_ALL ||
                        ann.targetAudience == Announcement.AUDIENCE_TEACHERS ||
                        (ann.targetAudience == Announcement.AUDIENCE_DEPARTMENT && ann.departmentId == departmentId)
                }
                UserRole.STUDENT -> all.filter { ann ->
                    ann.targetAudience == Announcement.AUDIENCE_ALL ||
                        ann.targetAudience == Announcement.AUDIENCE_STUDENTS ||
                        (ann.targetAudience == Announcement.AUDIENCE_DEPARTMENT && ann.departmentId == departmentId)
                }
            }.sortedByDescending { it.createdAt }
            Resource.Success(filtered)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun createAnnouncement(announcement: Announcement): Resource<Announcement> {
        return try {
            val docRef = collection.document()
            val saved = announcement.copy(id = docRef.id)
            docRef.set(saved).await()
            Resource.Success(saved)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun deleteAnnouncement(announcementId: String): Resource<Unit> {
        return try {
            collection.document(announcementId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
