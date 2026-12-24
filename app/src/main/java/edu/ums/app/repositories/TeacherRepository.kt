package edu.ums.app.repositories

import android.content.Context
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import edu.ums.app.authentication.AuthManager
import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.AccountStatus
import edu.ums.app.models.Teacher
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class TeacherRepository {

    private val firestore get() = FirebaseProvider.firestore
    private val collection get() = firestore.collection(FirestoreCollections.TEACHERS)

    suspend fun getAllTeachers(): Resource<List<Teacher>> {
        return try {
            val snapshot = collection.orderBy("fullName", Query.Direction.ASCENDING).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Teacher::class.java)?.copy(id = doc.id)
            }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getTeachersByDepartment(departmentId: String): Resource<List<Teacher>> {
        return try {
            val snapshot = collection
                .whereEqualTo("departmentId", departmentId)
                .get()
                .await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Teacher::class.java)?.copy(id = doc.id)
            }.sortedBy { it.fullName }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun registerTeacher(
        context: Context,
        teacher: Teacher,
        initialPassword: String
    ): Resource<Teacher> {
        return try {
            val dupEmp = collection
                .whereEqualTo("employeeId", teacher.employeeId.trim().uppercase())
                .limit(1)
                .get()
                .await()
            if (!dupEmp.isEmpty) {
                return Resource.Error("Employee ID ${teacher.employeeId} already exists.")
            }

            val newUid = AuthManager.createSecondaryAuthAccount(
                context = context,
                email = teacher.email.trim(),
                password = initialPassword
            )

            val role = if (teacher.isHod) UserRole.HOD else UserRole.TEACHER
            val normalizedTeacher = teacher.copy(
                id = newUid,
                userId = newUid,
                employeeId = teacher.employeeId.trim().uppercase(),
                fullName = teacher.fullName.trim(),
                email = teacher.email.trim().lowercase(),
                phone = teacher.phone.trim(),
                status = AccountStatus.ACTIVE.key
            )

            val userRecord = User(
                uid = newUid,
                fullName = normalizedTeacher.fullName,
                email = normalizedTeacher.email,
                phone = normalizedTeacher.phone,
                role = role.key,
                status = AccountStatus.ACTIVE.key,
                departmentId = normalizedTeacher.departmentId,
                departmentName = normalizedTeacher.departmentName,
                referenceId = newUid
            )

            val batch = firestore.batch()
            batch.set(collection.document(newUid), normalizedTeacher)
            batch.set(firestore.collection(FirestoreCollections.USERS).document(newUid), userRecord)
            if (teacher.isHod && teacher.departmentId.isNotBlank()) {
                batch.update(
                    firestore.collection(FirestoreCollections.DEPARTMENTS).document(teacher.departmentId),
                    mapOf(
                        "hodUserId" to newUid,
                        "hodName" to normalizedTeacher.fullName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Resource.Success(normalizedTeacher)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun updateTeacher(teacher: Teacher): Resource<Unit> {
        return try {
            val role = if (teacher.isHod) UserRole.HOD else UserRole.TEACHER
            val batch = firestore.batch()
            batch.update(
                collection.document(teacher.id),
                mapOf(
                    "fullName" to teacher.fullName.trim(),
                    "phone" to teacher.phone.trim(),
                    "designation" to teacher.designation.trim(),
                    "qualification" to teacher.qualification.trim(),
                    "departmentId" to teacher.departmentId,
                    "departmentName" to teacher.departmentName,
                    "isHod" to teacher.isHod,
                    "status" to teacher.status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                firestore.collection(FirestoreCollections.USERS).document(teacher.userId),
                mapOf(
                    "fullName" to teacher.fullName.trim(),
                    "phone" to teacher.phone.trim(),
                    "role" to role.key,
                    "departmentId" to teacher.departmentId,
                    "departmentName" to teacher.departmentName,
                    "status" to teacher.status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun deleteTeacher(teacher: Teacher): Resource<Unit> {
        return try {
            val batch = firestore.batch()
            batch.delete(collection.document(teacher.id))
            batch.update(
                firestore.collection(FirestoreCollections.USERS).document(teacher.userId),
                mapOf(
                    "status" to AccountStatus.INACTIVE.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
