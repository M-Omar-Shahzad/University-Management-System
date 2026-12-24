package edu.ums.app.repositories

import com.google.firebase.firestore.FieldValue
import edu.ums.app.data.FirebaseProvider
import edu.ums.app.data.FirestoreCollections
import edu.ums.app.data.Resource
import edu.ums.app.models.AppNotification
import edu.ums.app.models.FeeRecord
import edu.ums.app.models.FeeStructure
import edu.ums.app.models.Student
import edu.ums.app.models.Transaction
import edu.ums.app.utils.DateTimeUtils
import edu.ums.app.utils.ErrorMapper
import kotlinx.coroutines.tasks.await

class FeeRepository {

    private val firestore get() = FirebaseProvider.firestore
    private val structuresCol get() = firestore.collection(FirestoreCollections.FEE_STRUCTURES)
    private val recordsCol get() = firestore.collection(FirestoreCollections.FEE_RECORDS)
    private val transactionsCol get() = firestore.collection(FirestoreCollections.TRANSACTIONS)
    private val notificationsCol get() = firestore.collection(FirestoreCollections.NOTIFICATIONS)

    suspend fun getFeeStructures(): Resource<List<FeeStructure>> {
        return try {
            val snapshot = structuresCol.get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(FeeStructure::class.java)?.copy(id = doc.id)
            }.sortedWith(compareBy({ it.departmentName }, { it.semesterName }))
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun saveFeeStructure(structure: FeeStructure): Resource<FeeStructure> {
        return try {
            val total = structure.computedTotal()
            val docId = if (structure.id.isBlank()) {
                "${structure.departmentId}_${structure.semesterId}"
            } else {
                structure.id
            }
            val saved = structure.copy(id = docId, totalAmount = total)
            structuresCol.document(docId).set(saved).await()
            Resource.Success(saved)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun deleteFeeStructure(structureId: String): Resource<Unit> {
        return try {
            structuresCol.document(structureId).delete().await()
            Resource.Success(Unit)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getAllFeeRecords(): Resource<List<FeeRecord>> {
        return try {
            val snapshot = recordsCol.get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(FeeRecord::class.java)?.copy(id = doc.id)
            }.sortedByDescending { it.createdAt }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getFeeRecordsForStudent(studentUserId: String): Resource<List<FeeRecord>> {
        return try {
            val snapshot = recordsCol.whereEqualTo("studentUserId", studentUserId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(FeeRecord::class.java)?.copy(id = doc.id)
            }.sortedByDescending { it.createdAt }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getFeeRecordById(feeRecordId: String): Resource<FeeRecord> {
        return try {
            val doc = recordsCol.document(feeRecordId).get().await()
            val record = doc.toObject(FeeRecord::class.java)?.copy(id = doc.id)
                ?: return Resource.Error("Fee challan not found.")
            Resource.Success(record)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    /**
     * Generates a single fee challan using a deterministic document ID to prevent duplicates.
     */
    suspend fun generateChallan(
        student: Student,
        structure: FeeStructure,
        generatedByUid: String
    ): Resource<FeeRecord> {
        return try {
            val docId = "${student.id}_${structure.semesterId}"
            val docRef = recordsCol.document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Resource.Error("A challan already exists for ${student.fullName} in ${structure.semesterName}.")
            }

            val total = structure.computedTotal()
            val record = FeeRecord(
                id = docId,
                challanNumber = DateTimeUtils.generateChallanNumber(student.registrationNumber),
                studentId = student.id,
                studentUserId = student.userId,
                studentName = student.fullName,
                registrationNumber = student.registrationNumber,
                departmentId = student.departmentId,
                departmentName = student.departmentName,
                semesterId = structure.semesterId,
                semesterName = structure.semesterName,
                feeStructureId = structure.id,
                tuitionFee = structure.tuitionFee,
                libraryFee = structure.libraryFee,
                labFee = structure.labFee,
                examinationFee = structure.examinationFee,
                otherFee = structure.otherFee,
                totalAmount = total,
                paidAmount = 0.0,
                dueAmount = total,
                status = FeeRecord.STATUS_UNPAID,
                issueDate = DateTimeUtils.todayIso(),
                dueDate = structure.dueDate,
                generatedBy = generatedByUid,
                updatedBy = generatedByUid
            )

            val notifRef = notificationsCol.document()
            val notif = AppNotification(
                id = notifRef.id,
                recipientUid = student.userId,
                targetRole = "STUDENT",
                departmentId = student.departmentId,
                title = "New Fee Challan Generated",
                body = "Challan ${record.challanNumber} for ${structure.semesterName} (PKR $total) is due on ${structure.dueDate}.",
                type = AppNotification.TYPE_FEE,
                referenceId = docId
            )

            val batch = firestore.batch()
            batch.set(docRef, record)
            batch.set(notifRef, notif)
            batch.commit().await()
            Resource.Success(record)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    /**
     * Generates challans in a Firestore batch for all eligible students in the structure's department.
     */
    suspend fun generateBulkChallans(
        students: List<Student>,
        structure: FeeStructure,
        generatedByUid: String
    ): Resource<Int> {
        return try {
            val matching = students.filter {
                it.departmentId == structure.departmentId && it.status == "ACTIVE"
            }
            if (matching.isEmpty()) {
                return Resource.Error("No active students found in ${structure.departmentName}.")
            }
            var created = 0
            val batch = firestore.batch()
            val total = structure.computedTotal()
            for (student in matching) {
                val docId = "${student.id}_${structure.semesterId}"
                val docRef = recordsCol.document(docId)
                if (!docRef.get().await().exists()) {
                    val record = FeeRecord(
                        id = docId,
                        challanNumber = DateTimeUtils.generateChallanNumber(student.registrationNumber),
                        studentId = student.id,
                        studentUserId = student.userId,
                        studentName = student.fullName,
                        registrationNumber = student.registrationNumber,
                        departmentId = student.departmentId,
                        departmentName = student.departmentName,
                        semesterId = structure.semesterId,
                        semesterName = structure.semesterName,
                        feeStructureId = structure.id,
                        tuitionFee = structure.tuitionFee,
                        libraryFee = structure.libraryFee,
                        labFee = structure.labFee,
                        examinationFee = structure.examinationFee,
                        otherFee = structure.otherFee,
                        totalAmount = total,
                        paidAmount = 0.0,
                        dueAmount = total,
                        status = FeeRecord.STATUS_UNPAID,
                        issueDate = DateTimeUtils.todayIso(),
                        dueDate = structure.dueDate,
                        generatedBy = generatedByUid,
                        updatedBy = generatedByUid
                    )
                    batch.set(docRef, record)
                    created++
                    if (created >= 400) break // stay safely within Firestore 500-op batch limit
                }
            }
            if (created == 0) {
                return Resource.Error("All active students already have challans for ${structure.semesterName}.")
            }
            batch.commit().await()
            Resource.Success(created)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    /**
     * Atomically records a fee payment and writes a matching transaction ledger entry
     * inside a Firestore Transaction for strict financial consistency.
     */
    suspend fun recordPayment(
        feeRecordId: String,
        paymentAmount: Double,
        paymentMethod: String,
        remarks: String,
        recordedByUid: String,
        recordedByName: String
    ): Resource<Transaction> {
        if (paymentAmount <= 0.0) {
            return Resource.Error("Payment amount must be greater than zero.")
        }
        return try {
            val feeRef = recordsCol.document(feeRecordId)
            val txRef = transactionsCol.document()
            val notifRef = notificationsCol.document()
            val today = DateTimeUtils.todayIso()

            val createdTx = firestore.runTransaction { transaction ->
                val snapshot = transaction.get(feeRef)
                val fee = snapshot.toObject(FeeRecord::class.java)?.copy(id = snapshot.id)
                    ?: throw IllegalStateException("Fee record does not exist.")

                if (paymentAmount > fee.dueAmount + 0.01) {
                    throw IllegalStateException("Payment exceeds remaining due amount (${fee.dueAmount}).")
                }

                val newPaid = fee.paidAmount + paymentAmount
                val newDue = (fee.totalAmount - newPaid).coerceAtLeast(0.0)
                val newStatus = when {
                    newDue <= 0.01 -> FeeRecord.STATUS_PAID
                    newPaid > 0.0 -> FeeRecord.STATUS_PARTIAL
                    else -> FeeRecord.STATUS_UNPAID
                }

                transaction.update(
                    feeRef,
                    mapOf(
                        "paidAmount" to newPaid,
                        "dueAmount" to newDue,
                        "status" to newStatus,
                        "paidDate" to today,
                        "paymentMethod" to paymentMethod,
                        "remarks" to remarks.trim(),
                        "updatedBy" to recordedByUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val txRecord = Transaction(
                    id = txRef.id,
                    receiptNumber = DateTimeUtils.generateReceiptNumber(),
                    feeRecordId = fee.id,
                    challanNumber = fee.challanNumber,
                    studentId = fee.studentId,
                    studentUserId = fee.studentUserId,
                    studentName = fee.studentName,
                    registrationNumber = fee.registrationNumber,
                    departmentId = fee.departmentId,
                    departmentName = fee.departmentName,
                    semesterName = fee.semesterName,
                    amount = paymentAmount,
                    paymentMethod = paymentMethod,
                    type = Transaction.TYPE_PAYMENT,
                    referenceNote = remarks.trim(),
                    recordedByUid = recordedByUid,
                    recordedByName = recordedByName
                )
                transaction.set(txRef, txRecord)

                val notification = AppNotification(
                    id = notifRef.id,
                    recipientUid = fee.studentUserId,
                    targetRole = "STUDENT",
                    departmentId = fee.departmentId,
                    title = "Fee Payment Recorded",
                    body = "Payment of PKR $paymentAmount received for challan ${fee.challanNumber}. Status: $newStatus.",
                    type = AppNotification.TYPE_FEE,
                    referenceId = fee.id
                )
                transaction.set(notifRef, notification)
                txRecord
            }.await()

            Resource.Success(createdTx)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getAllTransactions(): Resource<List<Transaction>> {
        return try {
            val snapshot = transactionsCol.get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Transaction::class.java)?.copy(id = doc.id)
            }.sortedByDescending { it.timestamp }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }

    suspend fun getTransactionsForStudent(studentUserId: String): Resource<List<Transaction>> {
        return try {
            val snapshot = transactionsCol.whereEqualTo("studentUserId", studentUserId).get().await()
            val list = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Transaction::class.java)?.copy(id = doc.id)
            }.sortedByDescending { it.timestamp }
            Resource.Success(list)
        } catch (e: Exception) {
            Resource.Error(ErrorMapper.toMessage(e), e)
        }
    }
}
