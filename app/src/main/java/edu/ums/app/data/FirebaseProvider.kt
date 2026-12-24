package edu.ums.app.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Provides Firebase services compatible with the 100% free Firebase Spark Plan.
 * Firebase Storage is intentionally excluded because new Storage buckets require
 * Blaze Plan billing activation. Local files (avatars, PDF challans, CSV reports)
 * are stored securely in Android internal storage via [edu.ums.app.utils.LocalFileStorage].
 */
object FirebaseProvider {
    val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance()

    val firestore: FirebaseFirestore
        get() = FirebaseFirestore.getInstance()
}
