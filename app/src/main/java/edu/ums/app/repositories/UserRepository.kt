package edu.ums.app.repositories

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.User
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class UserRepository {

    private val collection get() = FirebaseProvider.firestore.collection(FirestoreCollections.USERS)

    suspend fun getAllUsers(): Resource<List<User>> {
        return try {
            val snapshot = collection.orderBy("fullName", Query.Direction.ASCENDING).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(User::class.java)?.copy(uid = doc.id)
            }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun updateAccountStatus(uid: String, newStatus: String): Resource<Unit> {
        return try {
            collection.document(uid)
                .update(
                    mapOf(
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun updateUserRoleAndDepartment(
        uid: String,
        role: String,
        departmentId: String,
        departmentName: String
    ): Resource<Unit> {
        return try {
            collection.document(uid)
                .update(
                    mapOf(
                        "role" to role,
                        "departmentId" to departmentId,
                        "departmentName" to departmentName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
