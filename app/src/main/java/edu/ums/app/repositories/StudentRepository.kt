package edu.ums.app.repositories

import android.content.Context
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import edu.ums.app.authentication.AuthManager
import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.AccountStatus
import edu.ums.app.models.Student
import edu.ums.app.models.User
import edu.ums.app.models.UserRole
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class StudentRepository {

    private val firestore get() = FirebaseProvider.firestore
    private val collection get() = firestore.collection(FirestoreCollections.STUDENTS)

    suspend fun getAllStudents(): Resource<List<Student>> {
        return try {
            val snapshot = collection.orderBy("fullName", Query.Direction.ASCENDING).get().await()
            val students = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Student::class.java)?.copy(id = doc.id)
            }
            Resource.Success(students)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getStudentsByDepartment(departmentId: String): Resource<List<Student>> {
        return try {
            val snapshot = collection
                .whereEqualTo("departmentId", departmentId)
                .get()
                .await()
            val students = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Student::class.java)?.copy(id = doc.id)
            }.sortedBy { it.fullName }
            Resource.Success(students)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getStudentById(studentId: String): Resource<Student> {
        return try {
            val doc = collection.document(studentId).get().await()
            val student = doc.toObject(Student::class.java)?.copy(id = doc.id)
                ?: return Resource.Error("Student record not found.")
            Resource.Success(student)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getStudentByUserId(userId: String): Resource<Student> {
        return try {
            val snapshot = collection
                .whereEqualTo("userId", userId)
                .limit(1)
                .get()
                .await()
            val doc = snapshot.documents.firstOrNull()
                ?: return Resource.Error("Student profile is not linked to this account yet.")
            val student = doc.toObject(Student::class.java)?.copy(id = doc.id)
                ?: return Resource.Error("Unable to parse student profile.")
            Resource.Success(student)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    /**
     * Registers a new Student atomically in Auth (secondary app so Admin stays signed in),
     * `students`, and `users`. Prevents duplicate registration numbers and CNICs.
     */
    suspend fun registerStudent(
        context: Context,
        student: Student,
        initialPassword: String
    ): Resource<Student> {
        return try {
            // Check duplicate registration number
            val dupReg = collection
                .whereEqualTo("registrationNumber", student.registrationNumber.trim().uppercase())
                .limit(1)
                .get()
                .await()
            if (!dupReg.isEmpty) {
                return Resource.Error("A student with registration number ${student.registrationNumber} already exists.")
            }

            // Check duplicate CNIC
            val dupCnic = collection
                .whereEqualTo("cnic", student.cnic.trim())
                .limit(1)
                .get()
                .await()
            if (!dupCnic.isEmpty) {
                return Resource.Error("A student with CNIC ${student.cnic} is already registered.")
            }

            // Create Firebase Auth account via secondary app (keeps Admin logged in)
            val newUid = AuthManager.createSecondaryAuthAccount(
                context = context,
                email = student.email.trim(),
                password = initialPassword
            )

            val studentRef = collection.document(newUid)
            val userRef = firestore.collection(FirestoreCollections.USERS).document(newUid)

            val normalizedStudent = student.copy(
                id = newUid,
                userId = newUid,
                registrationNumber = student.registrationNumber.trim().uppercase(),
                fullName = student.fullName.trim(),
                cnic = student.cnic.trim(),
                dateOfBirth = student.dateOfBirth.trim(),
                email = student.email.trim().lowercase(),
                phone = student.phone.trim(),
                identityLocked = true,
                status = AccountStatus.ACTIVE.key
            )

            val userRecord = User(
                uid = newUid,
                fullName = normalizedStudent.fullName,
                email = normalizedStudent.email,
                phone = normalizedStudent.phone,
                role = UserRole.STUDENT.key,
                status = AccountStatus.ACTIVE.key,
                departmentId = normalizedStudent.departmentId,
                departmentName = normalizedStudent.departmentName,
                referenceId = newUid
            )

            val batch = firestore.batch()
            batch.set(studentRef, normalizedStudent)
            batch.set(userRef, userRecord)
            batch.commit().await()

            Resource.Success(normalizedStudent)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    /**
     * Finance Admin update: allows updating non-identity operational fields
     * (phone, department, semester, status). Full Name, CNIC, Date of Birth,
     * and Registration Number remain permanently locked once registered.
     */
    suspend fun updateStudentAcademicInfo(
        studentId: String,
        phone: String,
        departmentId: String,
        departmentName: String,
        semesterId: String,
        semesterName: String,
        semesterNumber: Int,
        status: String
    ): Resource<Unit> {
        return try {
            val batch = firestore.batch()
            val studentRef = collection.document(studentId)
            batch.update(
                studentRef,
                mapOf(
                    "phone" to phone.trim(),
                    "departmentId" to departmentId,
                    "departmentName" to departmentName,
                    "semesterId" to semesterId,
                    "semesterName" to semesterName,
                    "semesterNumber" to semesterNumber,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val userRef = firestore.collection(FirestoreCollections.USERS).document(studentId)
            batch.update(
                userRef,
                mapOf(
                    "phone" to phone.trim(),
                    "departmentId" to departmentId,
                    "departmentName" to departmentName,
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    /**
     * Student self-service update: strictly limited to phone number ONLY.
     * Protected fields (fullName, cnic, dateOfBirth, registrationNumber) are never touched.
     */
    suspend fun updateOwnPhone(studentId: String, phone: String): Resource<Unit> {
        return try {
            val batch = firestore.batch()
            batch.update(
                collection.document(studentId),
                mapOf(
                    "phone" to phone.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                firestore.collection(FirestoreCollections.USERS).document(studentId),
                mapOf(
                    "phone" to phone.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    /**
     * Public Student Self-Registration.
     * Security guarantees (also enforced server-side in firestore.rules):
     * - Role is ALWAYS forced to STUDENT.
     * - Status is ALWAYS forced to PENDING (cannot sign in until Finance Admin approves).
     * - Identity fields (fullName, cnic, dateOfBirth, registrationNumber) are locked immediately.
     * - Signs out after submission so no dashboard access is granted before approval.
     */
    suspend fun selfRegisterStudent(
        student: Student,
        password: String
    ): Resource<Student> {
        val auth = FirebaseProvider.auth
        return try {
            val result = auth
                .createUserWithEmailAndPassword(student.email.trim(), password)
                .await()
            val newUid = result.user?.uid
                ?: return Resource.Error("Failed to create authentication account.")

            val normalizedStudent = student.copy(
                id = newUid,
                userId = newUid,
                registrationNumber = student.registrationNumber.trim().uppercase(),
                fullName = student.fullName.trim(),
                cnic = student.cnic.trim(),
                dateOfBirth = student.dateOfBirth.trim(),
                email = student.email.trim().lowercase(),
                phone = student.phone.trim(),
                identityLocked = true,
                status = AccountStatus.PENDING.key
            )

            val userRecord = User(
                uid = newUid,
                fullName = normalizedStudent.fullName,
                email = normalizedStudent.email,
                phone = normalizedStudent.phone,
                role = UserRole.STUDENT.key,
                status = AccountStatus.PENDING.key,
                departmentId = normalizedStudent.departmentId,
                departmentName = normalizedStudent.departmentName,
                referenceId = newUid
            )

            val batch = firestore.batch()
            batch.set(collection.document(newUid), normalizedStudent)
            batch.set(firestore.collection(FirestoreCollections.USERS).document(newUid), userRecord)
            batch.commit().await()

            auth.signOut()
            Resource.Success(normalizedStudent)
        } catch (e: Exception) {
            try {
                auth.signOut()
            } catch (_: Exception) {
            }
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    /**
     * Finance Admin 1-tap approval for a self-registered PENDING student.
     */
    suspend fun approveStudent(studentId: String): Resource<Unit> {
        return try {
            val batch = firestore.batch()
            batch.update(
                collection.document(studentId),
                mapOf(
                    "status" to AccountStatus.ACTIVE.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                firestore.collection(FirestoreCollections.USERS).document(studentId),
                mapOf(
                    "status" to AccountStatus.ACTIVE.key,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun deleteStudent(studentId: String): Resource<Unit> {
        return try {
            val batch = firestore.batch()
            batch.delete(collection.document(studentId))
            batch.update(
                firestore.collection(FirestoreCollections.USERS).document(studentId),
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
