package edu.ums.app.repositories

import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.AppNotification
import edu.ums.app.models.ResultRecord
import edu.ums.app.utils.ErrorMapper
import edu.ums.app.utils.GradeCalculator
import kotlinx.coroutines.tasks.await

class ResultRepository {

    private val firestore get() = FirebaseProvider.firestore
    private val collection get() = firestore.collection(FirestoreCollections.RESULTS)
    private val notificationsCol get() = firestore.collection(FirestoreCollections.NOTIFICATIONS)

    suspend fun getResultsByCourse(courseId: String): Resource<List<ResultRecord>> {
        return try {
            val snapshot = collection.whereEqualTo("courseId", courseId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(ResultRecord::class.java)?.copy(id = doc.id)
            }.sortedBy { it.studentName }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getResultsByStudent(studentUserId: String): Resource<List<ResultRecord>> {
        return try {
            val snapshot = collection.whereEqualTo("studentUserId", studentUserId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(ResultRecord::class.java)?.copy(id = doc.id)
            }.sortedBy { it.courseCode }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getResultsByDepartment(departmentId: String): Resource<List<ResultRecord>> {
        return try {
            val snapshot = collection.whereEqualTo("departmentId", departmentId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(ResultRecord::class.java)?.copy(id = doc.id)
            }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun saveResult(record: ResultRecord): Resource<ResultRecord> {
        return try {
            val computed = GradeCalculator.calculate(
                midterm = record.midtermMarks,
                assignment = record.assignmentMarks,
                finalExam = record.finalMarks
            )
            val docId = "${record.courseId}_${record.studentId}"
            val saved = record.copy(
                id = docId,
                totalMarks = computed.totalMarks,
                grade = computed.grade,
                gpaPoint = computed.gpaPoint
            )
            val batch = firestore.batch()
            batch.set(collection.document(docId), saved)
            if (saved.status == ResultRecord.STATUS_PUBLISHED) {
                val notifRef = notificationsCol.document()
                batch.set(
                    notifRef,
                    AppNotification(
                        id = notifRef.id,
                        recipientUid = saved.studentUserId,
                        targetRole = "STUDENT",
                        departmentId = saved.departmentId,
                        title = "Result Updated: ${saved.courseCode}",
                        body = "Marks uploaded for ${saved.courseTitle}. Total: ${saved.totalMarks}/100 (Grade ${saved.grade}).",
                        type = AppNotification.TYPE_RESULT,
                        referenceId = docId
                    )
                )
            }
            batch.commit().await()
            Resource.Success(saved)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
