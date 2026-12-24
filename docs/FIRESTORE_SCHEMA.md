# Cloud Firestore Database Schema

All collections use server timestamps, explicit ownership keys, and role-scoped security rules.

| Collection | Document ID | Key Fields | Purpose |
| :--- | :--- | :--- | :--- |
| `users` | `{authUid}` | `uid`, `fullName`, `email`, `phone`, `role`, `status`, `departmentId`, `departmentName`, `referenceId`, `notificationsEnabled`, `createdAt`, `updatedAt` | Authoritative role & account status record read by Security Rules |
| `students` | `{authUid}` | `id`, `userId`, `registrationNumber`, `fullName` 🔒, `cnic` 🔒, `dateOfBirth` 🔒, `email`, `phone`, `departmentId`, `departmentName`, `semesterId`, `semesterName`, `semesterNumber`, `admissionYear`, `identityLocked`, `status` | Student profile (🔒 immutable identity fields) |
| `teachers` | `{authUid}` | `id`, `userId`, `employeeId`, `fullName`, `email`, `phone`, `designation`, `qualification`, `departmentId`, `departmentName`, `isHod`, `status` | Faculty & HOD directory |
| `departments` | auto ID | `id`, `code`, `name`, `description`, `hodUserId`, `hodName`, `active` | University departments |
| `semesters` | auto ID | `id`, `name`, `code`, `academicYear`, `termNumber`, `startDate`, `endDate`, `active` | Academic semesters |
| `courses` | auto ID | `id`, `code`, `title`, `creditHours`, `departmentId`, `departmentName`, `semesterId`, `semesterName`, `teacherId`, `teacherUserId`, `teacherName`, `schedule`, `active` | Courses assigned to teachers by HOD |
| `enrollments` | `{studentId}_{courseId}` | `id`, `studentId`, `studentUserId`, `studentName`, `registrationNumber`, `courseId`, `courseCode`, `courseTitle`, `creditHours`, `teacherUserId`, `departmentId`, `semesterId`, `status` | Prevents duplicate enrollments |
| `fee_structures` | `{departmentId}_{semesterId}` | `id`, `departmentId`, `departmentName`, `semesterId`, `semesterName`, `tuitionFee`, `libraryFee`, `labFee`, `examinationFee`, `otherFee`, `totalAmount`, `dueDate` | Semester fee schedule |
| `fee_records` | `{studentId}_{semesterId}` | `id`, `challanNumber`, `studentId`, `studentUserId`, `studentName`, `registrationNumber`, `departmentId`, `semesterId`, `totalAmount`, `paidAmount`, `dueAmount`, `status`, `issueDate`, `dueDate`, `paidDate`, `paymentMethod`, `remarks` | Generated student fee challans |
| `transactions` | auto ID | `id`, `receiptNumber`, `feeRecordId`, `challanNumber`, `studentId`, `studentUserId`, `amount`, `paymentMethod`, `type`, `recordedByUid`, `recordedByName`, `timestamp` | Append-only atomic payment ledger |
| `attendance` | `{courseId}_{studentId}_{yyyy-MM-dd}` | `id`, `studentId`, `studentUserId`, `courseId`, `courseCode`, `departmentId`, `teacherUserId`, `date`, `status` | Daily class attendance |
| `results` | `{courseId}_{studentId}` | `id`, `studentId`, `studentUserId`, `courseId`, `courseCode`, `creditHours`, `departmentId`, `teacherUserId`, `midtermMarks`, `assignmentMarks`, `finalMarks`, `totalMarks`, `grade`, `gpaPoint`, `status` | Marks, grade & GPA points |
| `announcements` | auto ID | `id`, `title`, `message`, `targetAudience`, `departmentId`, `priority`, `authorUid`, `authorName`, `authorRole`, `createdAt` | Campus/department notices |
| `notifications` | auto ID | `id`, `recipientUid`, `targetRole`, `departmentId`, `title`, `body`, `type`, `isRead`, `referenceId`, `createdAt` | Targeted in-app alerts |

## Atomic Financial Consistency
`FeeRepository.recordPayment()` executes inside `firestore.runTransaction`:
1. Reads current `fee_records/{id}` and rejects overpayments.
2. Updates `paidAmount`, `dueAmount`, `status` (`UNPAID` → `PARTIAL` → `PAID`).
3. Inserts an append-only receipt into `transactions`.
4. Inserts an in-app payment notification for the student.
