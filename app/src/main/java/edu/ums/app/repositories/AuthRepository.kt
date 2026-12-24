package edu.ums.app.repositories

import android.content.Context
import android.net.Uri
import com.google.firebase.firestore.FieldValue
import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.User
import edu.ums.app.utils.ErrorMapper
import edu.ums.app.utils.LocalFileStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class AuthRepository {

    private val auth get() = FirebaseProvider.auth
    private val firestore get() = FirebaseProvider.firestore

    fun currentFirebaseUid(): String? = auth.currentUser?.uid

    suspend fun login(email: String, password: String): Resource<User> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val uid = result.user?.uid
                ?: return Resource.Error("Authentication failed. User ID unavailable.")
            val userResource = fetchVerifiedUser(uid)
            if (userResource is Resource.Error) {
                auth.signOut()
            }
            userResource
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun fetchVerifiedUser(uid: String): Resource<User> {
        return try {
            val snapshot = firestore.collection(FirestoreCollections.USERS)
                .document(uid)
                .get()
                .await()
            if (!snapshot.exists()) {
                return Resource.Error(
                    "Your account profile is not configured in the university directory. Contact Finance Admin."
                )
            }
            val user = snapshot.toObject(User::class.java)?.copy(uid = snapshot.id)
                ?: return Resource.Error("Unable to read account profile.")
            if (user.roleEnum() == null) {
                return Resource.Error("Invalid role assigned to this account. Contact administrator.")
            }
            if (!user.isActive()) {
                return Resource.Error("Your account is ${user.statusEnum().displayName}. Contact Finance Admin.")
            }
            Resource.Success(user)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun sendPasswordReset(email: String): Resource<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun updateOwnPhone(uid: String, phone: String): Resource<Unit> {
        return try {
            firestore.collection(FirestoreCollections.USERS)
                .document(uid)
                .update(
                    mapOf(
                        "phone" to phone.trim(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    /**
     * Saves profile avatar to Android internal storage (100% free, zero Blaze plan required).
     */
    suspend fun saveLocalProfileAvatar(context: Context, uid: String, imageUri: Uri): Resource<String> {
        return withContext(Dispatchers.IO) {
            try {
                val file = LocalFileStorage.saveAvatar(context, uid, imageUri)
                Resource.Success(file.absolutePath)
            } catch (e: Exception) {
                Resource.Error(ErrorMapper.toMessage(e), e)
            }
        }
    }

    fun logout() {
        auth.signOut()
    }
}
