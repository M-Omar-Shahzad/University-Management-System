package edu.ums.app.repositories

import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.Enrollment
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class EnrollmentRepository {

    private val collection get() = FirebaseProvider.firestore.collection(FirestoreCollections.ENROLLMENTS)

    suspend fun getEnrollmentsByCourse(courseId: String): Resource<List<Enrollment>> {
        return try {
            val snapshot = collection.whereEqualTo("courseId", courseId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Enrollment::class.java)?.copy(id = doc.id)
            }.sortedBy { it.studentName }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getEnrollmentsByStudent(studentUserId: String): Resource<List<Enrollment>> {
        return try {
            val snapshot = collection.whereEqualTo("studentUserId", studentUserId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Enrollment::class.java)?.copy(id = doc.id)
            }.sortedBy { it.courseCode }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getEnrollmentsByDepartment(departmentId: String): Resource<List<Enrollment>> {
        return try {
            val snapshot = collection.whereEqualTo("departmentId", departmentId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Enrollment::class.java)?.copy(id = doc.id)
            }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun enrollStudent(enrollment: Enrollment): Resource<Enrollment> {
        return try {
            // Deterministic composite ID prevents duplicate enrollment of same student in same course
            val docId = "${enrollment.studentId}_${enrollment.courseId}"
            val docRef = collection.document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Resource.Error("${enrollment.studentName} is already enrolled in ${enrollment.courseCode}.")
            }
            val saved = enrollment.copy(id = docId)
            docRef.set(saved).await()
            Resource.Success(saved)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun removeEnrollment(enrollmentId: String): Resource<Unit> {
        return try {
            collection.document(enrollmentId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
