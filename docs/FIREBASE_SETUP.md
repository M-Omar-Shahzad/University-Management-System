# Firebase Setup Guide (100% Free Spark Plan — No Credit Card)

This project is strictly built to run on the **Firebase Spark (Free) Plan** with **zero billing** and **zero credit card activation**.

## Why Firebase Storage is NOT Used
New Firebase Storage buckets require upgrading to the Blaze (pay-as-you-go) plan. To preserve the 100% free requirement, this app intentionally uses:
- **Firebase Authentication** (Free Spark tier)
- **Cloud Firestore** (Free Spark tier: 50,000 reads/day, 20,000 writes/day, 20,000 deletes/day, 1 GiB storage)
- **Android Internal Storage (`filesDir`)** for profile avatars and local exports (PDF fee challans & CSV reports)

## Step-by-Step Setup

1. **Create a Firebase Project**
   - Visit https://console.firebase.google.com/
   - Create a new project (e.g., `ums-university-portal`).
   - Keep it on the **Spark (Free)** plan — do **not** upgrade to Blaze.

2. **Register the Android App**
   - Click **Add app → Android**.
   - Package name: `edu.ums.app` (must match `applicationId` in `app/build.gradle.kts`).
   - Download `google-services.json`.
   - Place it at:
     ```
     app/google-services.json
     ```
   - Never commit `app/google-services.json` to GitHub (it is already listed in `.gitignore`).

3. **Enable Authentication**
   - Go to **Build → Authentication → Sign-in method**.
   - Enable **Email/Password**.

4. **Create Cloud Firestore Database**
   - Go to **Build → Firestore Database → Create database**.
   - Choose **Start in production mode** and select a nearby region.
   - Open the **Rules** tab and paste the full contents of [`firestore.rules`](../firestore.rules), then click **Publish**.
   - *(Optional CLI method)*: `firebase deploy --only firestore`

5. **Bootstrap the First Finance Admin Account**
   Because public self-registration is intentionally disabled for security, create the very first admin once in the Firebase Console:
   - Go to **Authentication → Users → Add user** and create an email + password (e.g. `finance.admin@university.edu`). Copy the generated **UID**.
   - Go to **Firestore Database → Start collection → `users`**.
   - Create a document with **Document ID = `<that UID>`** and fields:
     ```json
     {
       "uid": "<that UID>",
       "fullName": "Finance Administrator",
       "email": "finance.admin@university.edu",
       "phone": "+923001234567",
       "role": "FINANCE_ADMIN",
       "status": "ACTIVE",
       "departmentId": "",
       "departmentName": "Administration",
       "referenceId": "",
       "notificationsEnabled": true
     }
     ```
   - Now sign in to the Android app with this Finance Admin account! From inside the app you can create **Departments**, **Semesters**, **Teachers/HODs**, **Students**, **Fee Structures**, and **Fee Challans**.

## Spark Free-Tier Quota Optimization in This App
- Persistent 50 MB local Firestore cache (`PersistentCacheSettings`) reduces redundant network reads.
- On-demand `get()` queries with Swipe-to-Refresh instead of costly continuous real-time listeners.
- Deterministic composite IDs (`{studentId}_{courseId}`, `{studentId}_{semesterId}`, `{courseId}_{studentId}_{date}`) prevent duplicates without extra read-before-write scans.
- Bulk challan generation uses Firestore batched writes (capped safely under the 500-op limit).
