# University Management System (UMS)

A production-quality Android **University Management System** built with **Kotlin**, **XML Layouts**, **Material Design 3**, **MVVM + Repository Pattern**, and **100% Free Firebase Spark Plan** (Authentication + Cloud Firestore) paired with **Android Internal Storage** for local documents and avatars.

> **Zero Budget Policy:** No Blaze Plan, no credit card, no Firebase Storage billing, no paid APIs or SDKs.

---

## Features by Role

### 1. Finance Department / Admin (`FINANCE_ADMIN`)
- Executive dashboard with real-time financial & enrollment KPIs
- Register & manage students (uses secondary `FirebaseApp` instance so admin stays signed in)
- Register & manage faculty/teachers and assign HODs
- Manage departments and academic semesters
- Configure semester fee structures & generate single or bulk fee challans
- Record full/partial payments atomically via Firestore transactions + append-only `transactions` ledger
- Export financial & transaction reports as **CSV**
- Manage user accounts (Active / Suspended / Inactive) and roles
- Publish campus-wide announcements

### 2. Head of Department (`HOD`)
- Department-scoped dashboard (students, teachers, courses, enrollments, average GPA & attendance)
- View department students & faculty roster
- Create/edit courses, assign teachers, and enroll students (scoped strictly to own department)
- Monitor attendance & academic performance
- Publish department announcements

### 3. Teacher (`TEACHER`)
- Faculty dashboard with assigned courses & schedules
- View enrolled students for assigned courses
- Mark & update daily attendance (`PRESENT` / `LATE` / `ABSENT`)
- Upload/update midterm (30), assignment/quiz (20), and final (50) marks with automatic grade & GPA calculation
- Publish notices and receive alerts

### 4. Student (`STUDENT`)
- Student dashboard with enrolled courses, attendance %, outstanding dues, CGPA, and latest announcements
- Official profile displaying **permanently locked read-only** Full Name, CNIC, Date of Birth, and Registration Number (phone number editable)
- View fee challans (paid/partial/unpaid) and **generate/share PDF fee challans**
- View payment receipt history, attendance records, marks/grades, and announcements

---

## Technology Stack (100% Free)
- **Language:** Kotlin (AGP 9.0 built-in Kotlin, Java 17 target)
- **UI:** XML Layouts + Material Design 3 + ViewBinding + Day/Night Themes
- **Architecture:** MVVM + Repository Pattern + Coroutines + StateFlow
- **Backend (Spark Free Tier):** Firebase Authentication + Cloud Firestore (50 MB persistent cache)
- **Local Files (Free):** Android Internal Storage (`filesDir`), Android `PdfDocument` (PDF challans), `FileProvider` (CSV/PDF sharing)
- **VCS:** Git + GitHub Free

---

## Project Structure
```text
UniversityManagementSystem/
├── app/
│   ├── src/main/java/edu/ums/app/
│   │   ├── UMSApplication.kt
│   │   ├── authentication/    # AuthManager (secondary app), SessionManager
│   │   ├── data/              # FirebaseProvider, FirestoreCollections, Resource
│   │   ├── models/            # 15+ Firestore domain models & enums
│   │   ├── navigation/        # AppNavigator, IntentExtras
│   │   ├── repositories/      # 13 repositories (transactions & batch writes)
│   │   ├── viewmodels/        # 12 lifecycle-safe StateFlow ViewModels
│   │   ├── adapters/          # Reusable DiffUtil ListAdapters
│   │   ├── ui/                # 22 required screens + UserAccountManagement
│   │   └── utils/             # Validators, GradeCalculator, PdfChallanGenerator,
│   │                          # CsvReportExporter, LocalFileStorage, ErrorMapper
│   ├── src/main/res/          # M3 themes (light/dark), drawables, menus, XML layouts
│   └── src/test/              # Unit tests for GradeCalculator & Validators
├── docs/
│   ├── FIREBASE_SETUP.md
│   ├── FIRESTORE_SCHEMA.md
│   ├── TESTING_REPORT.md
│   ├── google-services.json.template
│   └── screenshots/.gitkeep
├── firestore.rules            # Strict RBAC, dept/course scoping & immutable identity
├── firestore.indexes.json
├── firebase.json
├── CONTRIBUTING.md
├── LICENSE
└── .gitignore
```

---

## All 22+ Implemented Screens
1. Splash Screen (`SplashActivity`)
2. Login Screen (`LoginActivity`)
3. Forgot Password Screen (`ForgotPasswordActivity`)
4. Finance Dashboard (`FinanceDashboardActivity`)
5. HOD Dashboard (`HodDashboardActivity`)
6. Teacher Dashboard (`TeacherDashboardActivity`)
7. Student Dashboard (`StudentDashboardActivity`)
8. Student Management (`StudentManagementActivity`)
9. Student Profile (`StudentProfileActivity`)
10. Teacher Management (`TeacherManagementActivity`)
11. Department Management (`DepartmentManagementActivity`)
12. Course Management (`CourseManagementActivity`)
13. Semester Management (`SemesterManagementActivity`)
14. Fee Management (`FeeManagementActivity`)
15. Fee Challan (`FeeChallanActivity`)
16. Payment History (`PaymentHistoryActivity`)
17. Attendance Management (`AttendanceManagementActivity`)
18. Marks and Results (`MarksResultsActivity`)
19. Announcements (`AnnouncementsActivity`)
20. Notifications (`NotificationsActivity`)
21. Settings (`SettingsActivity`)
22. User Profile (`UserProfileActivity`)
23. *(Supporting)* User Account & Role Management (`UserAccountManagementActivity`)

---

## Installation & Firebase Configuration
1. Clone this repository:
   ```bash
   git clone https://github.com/M-Omar-Shahzad/University-Management-System.git
   ```
2. Open the folder in **Android Studio** (allow it to install Android SDK Platform 36 and sync Gradle).
3. Follow [`docs/FIREBASE_SETUP.md`](docs/FIREBASE_SETUP.md) to create a free **Spark Plan** Firebase project, enable Email/Password Auth & Cloud Firestore, deploy [`firestore.rules`](firestore.rules), and place your local `google-services.json` into `app/google-services.json`.
4. Bootstrap the first `FINANCE_ADMIN` document in Firestore as documented in [`docs/FIREBASE_SETUP.md`](docs/FIREBASE_SETUP.md).
5. Build & run on an Android 8.0+ (API 26+) emulator or physical device.

---

## Security & GitHub Hygiene
- **Never** commit `app/google-services.json`, keystores, service accounts, or real student PII.
- Client-side roles are never trusted; [`firestore.rules`](firestore.rules) verifies every request against `/users/{request.auth.uid}`.
- See [`docs/FIRESTORE_SCHEMA.md`](docs/FIRESTORE_SCHEMA.md) for collection details.

## Screenshots
Add emulator/device screenshots to `docs/screenshots/` after connecting Firebase and running the app.

## Contributing & License
See [`CONTRIBUTING.md`](CONTRIBUTING.md). Licensed under the [MIT License](LICENSE).
