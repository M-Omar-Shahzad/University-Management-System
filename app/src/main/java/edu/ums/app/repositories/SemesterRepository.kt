package edu.ums.app.repositories

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.Semester
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class SemesterRepository {

    private val collection get() = FirebaseProvider.firestore.collection(FirestoreCollections.SEMESTERS)

    suspend fun getAllSemesters(): Resource<List<Semester>> {
        return try {
            val snapshot = collection.orderBy("termNumber", Query.Direction.ASCENDING).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Semester::class.java)?.copy(id = doc.id)
            }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun saveSemester(semester: Semester): Resource<Semester> {
        return try {
            val normalizedCode = semester.code.trim().uppercase()
            if (semester.id.isBlank()) {
                val dup = collection.whereEqualTo("code", normalizedCode).limit(1).get().await()
                if (!dup.isEmpty) {
                    return Resource.Error("Semester code $normalizedCode already exists.")
                }
                val docRef = collection.document()
                val saved = semester.copy(id = docRef.id, code = normalizedCode, name = semester.name.trim())
                docRef.set(saved).await()
                Resource.Success(saved)
            } else {
                collection.document(semester.id)
                    .update(
                        mapOf(
                            "name" to semester.name.trim(),
                            "code" to normalizedCode,
                            "academicYear" to semester.academicYear.trim(),
                            "termNumber" to semester.termNumber,
                            "startDate" to semester.startDate.trim(),
                            "endDate" to semester.endDate.trim(),
                            "active" to semester.active,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
                Resource.Success(semester.copy(code = normalizedCode))
            }
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun deleteSemester(semesterId: String): Resource<Unit> {
        return try {
            collection.document(semesterId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
