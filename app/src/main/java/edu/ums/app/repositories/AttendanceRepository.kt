package edu.ums.app.repositories

import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.AttendanceRecord
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class AttendanceRepository {

    private val firestore get() = FirebaseProvider.firestore
    private val collection get() = firestore.collection(FirestoreCollections.ATTENDANCE)

    suspend fun saveAttendanceBatch(records: List<AttendanceRecord>): Resource<Int> {
        if (records.isEmpty()) return Resource.Error("No attendance records to save.")
        return try {
            val batch = firestore.batch()
            records.forEach { rec ->
                // Deterministic ID avoids duplicate attendance records for same student/course/date
                val docId = "${rec.courseId}_${rec.studentId}_${rec.date}"
                batch.set(collection.document(docId), rec.copy(id = docId))
            }
            batch.commit().await()
            Resource.Success(records.size)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getAttendanceByCourseAndDate(courseId: String, date: String): Resource<List<AttendanceRecord>> {
        return try {
            val snapshot = collection
                .whereEqualTo("courseId", courseId)
                .whereEqualTo("date", date)
                .get()
                .await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(AttendanceRecord::class.java)?.copy(id = doc.id)
            }.sortedBy { it.studentName }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getAttendanceByStudent(studentUserId: String): Resource<List<AttendanceRecord>> {
        return try {
            val snapshot = collection
                .whereEqualTo("studentUserId", studentUserId)
                .get()
                .await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(AttendanceRecord::class.java)?.copy(id = doc.id)
            }.sortedByDescending { it.date }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getAttendanceByDepartment(departmentId: String): Resource<List<AttendanceRecord>> {
        return try {
            val snapshot = collection
                .whereEqualTo("departmentId", departmentId)
                .get()
                .await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(AttendanceRecord::class.java)?.copy(id = doc.id)
            }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
