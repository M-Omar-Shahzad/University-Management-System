package edu.ums.app.utils

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException

object ErrorMapper {

    fun toMessage(throwable: Throwable?): String {
        if (throwable == null) return "An unexpected error occurred."
        return when (throwable) {
            is FirebaseAuthInvalidUserException ->
                "No active account found with this email address."
            is FirebaseAuthInvalidCredentialsException ->
                "Invalid email or password. Please check your credentials."
            is FirebaseAuthUserCollisionException ->
                "An account with this email address already exists."
            is FirebaseAuthWeakPasswordException ->
                "Password is too weak. Please use at least 6 characters."
            is FirebaseNetworkException ->
                "No internet connection. Please check your network and try again."
            is FirebaseFirestoreException -> when (throwable.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Access denied. You do not have permission to perform this action."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Service temporarily unavailable. Check your internet connection."
                FirebaseFirestoreException.Code.NOT_FOUND ->
                    "The requested record could not be found."
                FirebaseFirestoreException.Code.ALREADY_EXISTS ->
                    "A duplicate record already exists."
                FirebaseFirestoreException.Code.FAILED_PRECONDITION ->
                    "Operation cannot be completed in the current state."
                else -> throwable.localizedMessage ?: "Database error occurred."
            }
            is IllegalStateException ->
                throwable.message ?: "Operation failed due to invalid configuration."
            else -> throwable.localizedMessage ?: "Something went wrong. Please try again."
        }
    }
}
