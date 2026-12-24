package edu.ums.app.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import edu.ums.app.data.Resource
import edu.ums.app.models.Department
import edu.ums.app.models.FeeRecord
import edu.ums.app.models.FeeStructure
import edu.ums.app.models.Semester
import edu.ums.app.models.Student
import edu.ums.app.models.Transaction
import edu.ums.app.repositories.DepartmentRepository
import edu.ums.app.repositories.FeeRepository
import edu.ums.app.repositories.SemesterRepository
import edu.ums.app.repositories.StudentRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FeeViewModel(
    private val feeRepo: FeeRepository = FeeRepository(),
    private val studentRepo: StudentRepository = StudentRepository(),
    private val departmentRepo: DepartmentRepository = DepartmentRepository(),
    private val semesterRepo: SemesterRepository = SemesterRepository()
) : ViewModel() {

    private val _feeRecordsState = MutableStateFlow<Resource<List<FeeRecord>>>(Resource.Loading)
    val feeRecordsState: StateFlow<Resource<List<FeeRecord>>> = _feeRecordsState.asStateFlow()

    private val _feeStructuresState = MutableStateFlow<Resource<List<FeeStructure>>>(Resource.Loading)
    val feeStructuresState: StateFlow<Resource<List<FeeStructure>>> = _feeStructuresState.asStateFlow()

    private val _transactionsState = MutableStateFlow<Resource<List<Transaction>>>(Resource.Loading)
    val transactionsState: StateFlow<Resource<List<Transaction>>> = _transactionsState.asStateFlow()

    private val _challanDetailState = MutableStateFlow<Resource<FeeRecord>>(Resource.Loading)
    val challanDetailState: StateFlow<Resource<FeeRecord>> = _challanDetailState.asStateFlow()

    private val _students = MutableStateFlow<List<Student>>(emptyList())
    val students: StateFlow<List<Student>> = _students.asStateFlow()

    private val _departments = MutableStateFlow<List<Department>>(emptyList())
    val departments: StateFlow<List<Department>> = _departments.asStateFlow()

    private val _semesters = MutableStateFlow<List<Semester>>(emptyList())
    val semesters: StateFlow<List<Semester>> = _semesters.asStateFlow()

    private val _actionState = MutableStateFlow<Resource<String>?>(null)
    val actionState: StateFlow<Resource<String>?> = _actionState.asStateFlow()

    fun loadAllFees() {
        viewModelScope.launch {
            _feeRecordsState.value = Resource.Loading
            _feeRecordsState.value = feeRepo.getAllFeeRecords()
            _feeStructuresState.value = feeRepo.getFeeStructures()
        }
    }

    fun loadStudentFees(studentUserId: String) {
        viewModelScope.launch {
            _feeRecordsState.value = Resource.Loading
            _feeRecordsState.value = feeRepo.getFeeRecordsForStudent(studentUserId)
        }
    }

    fun loadLookups() {
        viewModelScope.launch {
            _students.value = (studentRepo.getAllStudents() as? Resource.Success)?.data.orEmpty()
            _departments.value = (departmentRepo.getAllDepartments() as? Resource.Success)?.data.orEmpty()
            _semesters.value = (semesterRepo.getAllSemesters() as? Resource.Success)?.data.orEmpty()
        }
    }

    fun loadChallanById(feeRecordId: String) {
        viewModelScope.launch {
            _challanDetailState.value = Resource.Loading
            _challanDetailState.value = feeRepo.getFeeRecordById(feeRecordId)
        }
    }

    fun loadAllTransactions() {
        viewModelScope.launch {
            _transactionsState.value = Resource.Loading
            _transactionsState.value = feeRepo.getAllTransactions()
        }
    }

    fun loadStudentTransactions(studentUserId: String) {
        viewModelScope.launch {
            _transactionsState.value = Resource.Loading
            _transactionsState.value = feeRepo.getTransactionsForStudent(studentUserId)
        }
    }

    fun saveFeeStructure(structure: FeeStructure) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = feeRepo.saveFeeStructure(structure)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Fee structure saved.")
                    _feeStructuresState.value = feeRepo.getFeeStructures()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun deleteFeeStructure(structureId: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = feeRepo.deleteFeeStructure(structureId)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Fee structure deleted.")
                    _feeStructuresState.value = feeRepo.getFeeStructures()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun generateSingleChallan(student: Student, structure: FeeStructure, adminUid: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = feeRepo.generateChallan(student, structure, adminUid)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Challan ${res.data.challanNumber} generated.")
                    _feeRecordsState.value = feeRepo.getAllFeeRecords()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun generateBulkChallans(structure: FeeStructure, adminUid: String) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = feeRepo.generateBulkChallans(_students.value, structure, adminUid)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Generated ${res.data} fee challan(s).")
                    _feeRecordsState.value = feeRepo.getAllFeeRecords()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun recordPayment(
        feeRecordId: String,
        amount: Double,
        method: String,
        remarks: String,
        adminUid: String,
        adminName: String
    ) {
        viewModelScope.launch {
            _actionState.value = Resource.Loading
            when (val res = feeRepo.recordPayment(feeRecordId, amount, method, remarks, adminUid, adminName)) {
                is Resource.Success -> {
                    _actionState.value = Resource.Success("Payment recorded (Receipt ${res.data.receiptNumber}).")
                    _feeRecordsState.value = feeRepo.getAllFeeRecords()
                }
                is Resource.Error -> _actionState.value = res
                Resource.Loading -> Unit
            }
        }
    }

    fun clearActionState() {
        _actionState.value = null
    }
}
