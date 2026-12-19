package com.example.restaurantreviews.data.auth

import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** The signed-in user (#15). Data stays on the phone; this only says who is using the app. */
data class AuthUser(
    val uid: String,
    val name: String?,
    val email: String?,
    val photoUrl: String?,
    val isGoogle: Boolean,
    val emailVerified: Boolean,
) {
    val methodLabel: String get() = if (isGoogle) "Google account" else "Email and password"
    /** Email users must verify their address; Google accounts are already verified. */
    val needsVerification: Boolean get() = !isGoogle && !emailVerified
}

/** A sign-in problem with a message for the user. */
class AuthException(message: String) : Exception(message)

/**
 * Login with Firebase Authentication (free): Google account (Credential Manager) or email + password.
 * When the build has no google-services.json, [isConfigured] is false and the sign-in screen says so.
 */
class AuthRepository(private val context: Context) {

    /** False when the APK was built without the Firebase config (GitHub secret GOOGLE_SERVICES_JSON). */
    val isConfigured: Boolean = runCatching {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    }.getOrDefault(false)

    private val auth: FirebaseAuth? = if (isConfigured) runCatching { FirebaseAuth.getInstance() }.getOrNull() else null

    private val _user = MutableStateFlow(auth?.currentUser?.toAuthUser())
    val user: StateFlow<AuthUser?> = _user.asStateFlow()

    init {
        auth?.addAuthStateListener { _user.value = it.currentUser?.toAuthUser() }
    }

    /** OAuth web client ID that the google-services plugin writes into the resources. */
    private val webClientId: String? get() {
        val id = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (id == 0) null else context.getString(id).ifBlank { null }
    }

    /** "Continue with Google": shows the phone's Google accounts. [activityContext] must be an Activity. */
    suspend fun signInWithGoogle(activityContext: Context) {
        val auth = requireAuth()
        val clientId = webClientId ?: throw AuthException(
            "Google sign-in is not enabled in Firebase yet (Authentication → Sign-in method → Google), " +
                "or the app's SHA-1 is missing. Use email for now."
        )
        val option = GetSignInWithGoogleOption.Builder(clientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val result = try {
            CredentialManager.create(activityContext).getCredential(activityContext, request)
        } catch (e: GetCredentialCancellationException) {
            throw AuthException("Sign-in cancelled.")
        } catch (e: NoCredentialException) {
            throw AuthException("No Google account on this phone. Add one in phone Settings, or use email.")
        } catch (e: GetCredentialException) {
            throw AuthException("Google sign-in failed: ${e.message ?: e.type}")
        }
        val credential = result.credential
        if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw AuthException("Google sign-in failed: unexpected answer.")
        }
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        call { auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await() }
        refreshUser()
    }

    suspend fun signInWithEmail(email: String, password: String) {
        val auth = requireAuth()
        call { auth.signInWithEmailAndPassword(email.trim(), password).await() }
        refreshUser()
    }

    /** New account; a verification email is sent at once. */
    suspend fun signUpWithEmail(name: String, email: String, password: String) {
        val auth = requireAuth()
        val result = call { auth.createUserWithEmailAndPassword(email.trim(), password).await() }
        val user = result.user ?: return
        if (name.isNotBlank()) {
            val profile = com.google.firebase.auth.UserProfileChangeRequest.Builder().setDisplayName(name.trim()).build()
            runCatching { user.updateProfile(profile).await() }
        }
        runCatching { user.sendEmailVerification().await() }
        refreshUser()
    }

    suspend fun sendPasswordReset(email: String) {
        val auth = requireAuth()
        call { auth.sendPasswordResetEmail(email.trim()).await<Void>() }
    }

    suspend fun resendVerification() {
        val user = requireAuth().currentUser ?: return
        call { user.sendEmailVerification().await<Void>() }
    }

    /** Reloads the user (after they tapped the link in the verification email). */
    suspend fun refreshUser() {
        val user = auth?.currentUser
        if (user != null) runCatching { user.reload().await<Void>() }
        _user.value = auth?.currentUser?.toAuthUser()
    }

    suspend fun signOut() {
        auth?.signOut()
        runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) }
        _user.value = null
    }

    /** Deletes the Firebase account (not the restaurants and reviews on the phone). */
    suspend fun deleteAccount() {
        val user = requireAuth().currentUser ?: return
        try {
            user.delete().await<Void>()
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            signOut()
            throw AuthException("For your safety, please sign in again and then tap Delete my account once more.")
        } catch (e: Exception) {
            throw AuthException(message(e))
        }
        signOut()
    }

    private fun requireAuth(): FirebaseAuth = auth ?: throw AuthException(NOT_SET_UP)

    private suspend fun <T> call(block: suspend () -> T): T = try {
        block()
    } catch (e: AuthException) {
        throw e
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Exception) {
        throw AuthException(message(e))
    }

    private fun message(e: Exception): String = when (e) {
        is FirebaseAuthWeakPasswordException -> "Password is too weak: use at least 6 characters."
        is FirebaseAuthUserCollisionException -> "An account with this email already exists. Sign in instead."
        is FirebaseAuthInvalidUserException -> "No account found for this email, or it was disabled."
        is FirebaseAuthInvalidCredentialsException -> "Wrong email or password."
        is FirebaseNetworkException -> "No internet connection. Try again."
        else -> e.message ?: "Something went wrong. Try again."
    }

    private fun FirebaseUser.toAuthUser() = AuthUser(
        uid = uid,
        name = displayName?.ifBlank { null },
        email = email,
        photoUrl = photoUrl?.toString(),
        isGoogle = providerData.any { it.providerId == GoogleAuthProvider.PROVIDER_ID },
        emailVerified = isEmailVerified,
    )

    companion object {
        const val NOT_SET_UP = "Sign-in is not set up yet in this version of the app."
    }
}

/** Waits for a Play services Task without an extra library. */
private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnCompleteListener { task ->
        val error = task.exception
        if (error != null) cont.resumeWithException(error)
        else if (task.isCanceled) cont.cancel()
        else cont.resume(task.result)
    }
}
