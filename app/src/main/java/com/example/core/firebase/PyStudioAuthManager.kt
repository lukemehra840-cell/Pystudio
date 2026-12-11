package com.example.core.firebase

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val AUTH_TAG = "PyStudioAuth"
private const val INTERNAL_AUTH_DOMAIN = "pystudio.edu.local"

/**
 * Maps an administrator-issued User ID (e.g. "STU2026_01", "TEACHER_01", "ADMIN_01")
 * to an internal Firebase Auth account identifier without exposing it in the UI.
 */
fun userIdToInternalEmail(userId: String): String {
    val trimmed = userId.trim()
    if ('@' in trimmed) return trimmed.lowercase()
    val sanitized = trimmed.lowercase().replace(Regex("[^a-z0-9._-]"), "")
    return "$sanitized@$INTERNAL_AUTH_DOMAIN"
}

/**
 * Reactive Flow observing FirebaseAuth session changes cleanly without leaks.
 */
fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        trySend(firebaseAuth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

/**
 * Restores an existing persisted Firebase Auth session on startup if available.
 */
fun restorePersistedSession(
    onRestored: (FirebaseUser) -> Unit,
    onUnauthenticated: () -> Unit
) {
    val existing = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (existing != null) {
        onRestored(existing)
    } else {
        onUnauthenticated()
    }
}

/**
 * Signs in using an administrator-issued User ID and Password via Firebase Authentication.
 */
fun signInWithUserIdAndPassword(
    userId: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: (FirebaseUser) -> Unit,
    onAuthError: (String) -> Unit
) {
    val cleanId = userId.trim()
    if (cleanId.isEmpty() || password.isEmpty()) {
        onAuthError("Please enter both your User ID and Password.")
        return
    }
    val internalEmail = userIdToInternalEmail(cleanId)
    scope.launch {
        try {
            val result = Firebase.auth.signInWithEmailAndPassword(internalEmail, password).await()
            val user = result.user
            if (user != null) {
                onAuthSuccess(user)
            } else {
                onAuthError("Authentication succeeded but no account session was returned.")
            }
        } catch (e: FirebaseAuthInvalidUserException) {
            Log.w(AUTH_TAG, "Invalid or disabled user: ${e.errorCode}")
            val msg = if (e.errorCode == "ERROR_USER_DISABLED") {
                "This account has been disabled. Contact your administrator."
            } else {
                "Invalid User ID or Password. Please check your credentials."
            }
            onAuthError(msg)
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Log.w(AUTH_TAG, "Invalid credentials: ${e.errorCode}")
            onAuthError("Invalid User ID or Password. Please try again.")
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Sign-in failed", e)
            onAuthError(e.localizedMessage ?: "Unable to sign in right now. Check your connection.")
        }
    }
}

/**
 * Updates the current user's password (e.g. first-login temporary password change).
 */
fun updateCurrentUserPassword(
    newPassword: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    if (newPassword.length < 8) {
        onError("New password must be at least 8 characters.")
        return
    }
    val user = runCatching { Firebase.auth.currentUser }.getOrNull()
    if (user == null) {
        onError("No active session found. Please sign in again.")
        return
    }
    scope.launch {
        try {
            user.updatePassword(newPassword).await()
            onSuccess()
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Could not update password. Please sign in again and retry.")
        }
    }
}

/**
 * Safe sign-out clearing local session state inside NonCancellable before Firebase signOut.
 */
fun performSafeSignOut(
    scope: CoroutineScope,
    beforeFirebaseSignOut: () -> Unit = {},
    onSignOutComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                beforeFirebaseSignOut()
            } finally {
                runCatching { Firebase.auth.signOut() }
                onSignOutComplete()
            }
        }
    }
}
