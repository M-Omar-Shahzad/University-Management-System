package edu.ums.app.repositories

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.Department
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class DepartmentRepository {

    private val collection get() = FirebaseProvider.firestore.collection(FirestoreCollections.DEPARTMENTS)

    suspend fun getAllDepartments(): Resource<List<Department>> {
        return try {
            val snapshot = collection.orderBy("name", Query.Direction.ASCENDING).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Department::class.java)?.copy(id = doc.id)
            }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun saveDepartment(department: Department): Resource<Department> {
        return try {
            val normalizedCode = department.code.trim().uppercase()
            if (department.id.isBlank()) {
                val dup = collection.whereEqualTo("code", normalizedCode).limit(1).get().await()
                if (!dup.isEmpty) {
                    return Resource.Error("Department code $normalizedCode already exists.")
                }
                val docRef = collection.document()
                val saved = department.copy(id = docRef.id, code = normalizedCode, name = department.name.trim())
                docRef.set(saved).await()
                Resource.Success(saved)
            } else {
                collection.document(department.id)
                    .update(
                        mapOf(
                            "code" to normalizedCode,
                            "name" to department.name.trim(),
                            "description" to department.description.trim(),
                            "hodUserId" to department.hodUserId,
                            "hodName" to department.hodName,
                            "active" to department.active,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
                Resource.Success(department.copy(code = normalizedCode))
            }
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun deleteDepartment(departmentId: String): Resource<Unit> {
        return try {
            collection.document(departmentId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
