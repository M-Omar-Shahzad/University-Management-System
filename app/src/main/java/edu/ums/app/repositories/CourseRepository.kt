package edu.ums.app.repositories

import com.google.firebase.firestore.FieldValue
import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.Course
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class CourseRepository {

    private val collection get() = FirebaseProvider.firestore.collection(FirestoreCollections.COURSES)

    suspend fun getAllCourses(): Resource<List<Course>> {
        return try {
            val snapshot = collection.get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Course::class.java)?.copy(id = doc.id)
            }.sortedBy { it.code }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getCoursesByDepartment(departmentId: String): Resource<List<Course>> {
        return try {
            val snapshot = collection.whereEqualTo("departmentId", departmentId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Course::class.java)?.copy(id = doc.id)
            }.sortedBy { it.code }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getCoursesByTeacher(teacherUserId: String): Resource<List<Course>> {
        return try {
            val snapshot = collection.whereEqualTo("teacherUserId", teacherUserId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Course::class.java)?.copy(id = doc.id)
            }.sortedBy { it.code }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun saveCourse(course: Course): Resource<Course> {
        return try {
            val normalizedCode = course.code.trim().uppercase()
            if (course.id.isBlank()) {
                val dup = collection
                    .whereEqualTo("code", normalizedCode)
                    .whereEqualTo("departmentId", course.departmentId)
                    .limit(1)
                    .get()
                    .await()
                if (!dup.isEmpty) {
                    return Resource.Error("Course $normalizedCode already exists in this department.")
                }
                val docRef = collection.document()
                val saved = course.copy(id = docRef.id, code = normalizedCode, title = course.title.trim())
                docRef.set(saved).await()
                Resource.Success(saved)
            } else {
                collection.document(course.id)
                    .update(
                        mapOf(
                            "code" to normalizedCode,
                            "title" to course.title.trim(),
                            "description" to course.description.trim(),
                            "creditHours" to course.creditHours,
                            "departmentId" to course.departmentId,
                            "departmentName" to course.departmentName,
                            "semesterId" to course.semesterId,
                            "semesterName" to course.semesterName,
                            "semesterNumber" to course.semesterNumber,
                            "teacherId" to course.teacherId,
                            "teacherUserId" to course.teacherUserId,
                            "teacherName" to course.teacherName,
                            "schedule" to course.schedule.trim(),
                            "active" to course.active,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
                Resource.Success(course.copy(code = normalizedCode))
            }
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun assignTeacherToCourse(
        courseId: String,
        teacherId: String,
        teacherUserId: String,
        teacherName: String
    ): Resource<Unit> {
        return try {
            collection.document(courseId)
                .update(
                    mapOf(
                        "teacherId" to teacherId,
                        "teacherUserId" to teacherUserId,
                        "teacherName" to teacherName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun deleteCourse(courseId: String): Resource<Unit> {
        return try {
            collection.document(courseId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
