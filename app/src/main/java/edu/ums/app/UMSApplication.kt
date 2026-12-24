package edu.ums.app

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import edu.ums.app.utils.ThemePreferences

class UMSApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        ThemePreferences.applySavedTheme(this)
        initializeFirebaseSafely()
    }

    private fun initializeFirebaseSafely() {
        try {
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this)
            }
            if (FirebaseApp.getApps(this).isNotEmpty()) {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(50L * 1024L * 1024L) // 50 MB offline cache
                            .build()
                    )
                    .build()
                FirebaseFirestore.getInstance().firestoreSettings = settings
            }
        } catch (e: Exception) {
            // Do not crash on startup if google-services.json has not yet been provided
            Log.e(TAG, "Firebase initialization skipped or failed: ${e.message}", e)
        }
    }

    companion object {
        private const val TAG = "UMSApplication"
    }
}
