# University Management System ProGuard / R8 Rules
-keepattributes *Annotation*
-keepattributes Signature

# Preserve Firestore data models for reflective serialization/deserialization
-keep class edu.ums.app.models.** { *; }

# Keep Firebase Auth & Firestore classes
-keepclassmembers class com.google.firebase.** { *; }
-dontwarn com.google.errorprone.annotations.**
