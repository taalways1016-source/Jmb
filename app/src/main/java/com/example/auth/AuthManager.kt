package com.example.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class GoogleAuthAvailability(
    val isAvailable: Boolean,
    val clientId: String = "",
    val errorMessage: String? = null,
)

object AuthManager {
    private const val TAG = "Auth"

    fun checkGoogleAuthAvailability(context: Context): GoogleAuthAvailability {
        val clientId = try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (_: Exception) {
            ""
        }
        if (clientId.isBlank()) {
            return GoogleAuthAvailability(
                isAvailable = false,
                errorMessage = "Google Sign-In OAuth client ID (default_web_client_id) is missing from app configuration. Please verify google-services.json and Firebase Console setup."
            )
        }
        val playStatus = runCatching {
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context)
        }.getOrElse { ConnectionResult.SERVICE_MISSING }
        if (playStatus != ConnectionResult.SUCCESS) {
            return GoogleAuthAvailability(
                isAvailable = false,
                clientId = clientId,
                errorMessage = "Google Play Services is unavailable or outdated on this device (code $playStatus). Please update Google Play Services or sign in with email/username."
            )
        }
        return GoogleAuthAvailability(isAvailable = true, clientId = clientId)
    }

    fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            trySend(auth.currentUser)
        }
        addAuthStateListener(listener)
        awaitClose { removeAuthStateListener(listener) }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit,
        scope: CoroutineScope,
    ) {
        if (Firebase.auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val availability = checkGoogleAuthAvailability(context)
        if (!availability.isAvailable) {
            Log.w(TAG, "Silent Google Sign-In skipped: ${availability.errorMessage}")
            onUnauthenticated()
            return
        }

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(availability.clientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val result = credentialManager.getCredential(context, request)
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    Firebase.auth.signInWithCredential(authCredential).await()
                    onAuthSuccess()
                } else {
                    onUnauthenticated()
                }
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    private val signInInProgress = java.util.concurrent.atomic.AtomicBoolean(false)

    fun isSignInInProgress(): Boolean = signInInProgress.get()

    /**
     * Launches Google Sign-In via Credential Manager with:
     * - Duplicate-tap protection (atomic guard)
     * - 18-second timeout on Firebase Auth exchange
     * - Bilingual (Urdu/English) error formatting with retryable/network detection
     * - Guaranteed cleanup in `finally` so UI loading overlays never hang
     */
    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        onAuthSuccess: () -> Unit,
        onAuthError: (String) -> Unit,
        scope: CoroutineScope,
        onAuthCancelled: () -> Unit = {},
        onAuthFailureInfo: ((AuthFailureInfo) -> Unit)? = null,
        onFinished: () -> Unit = {},
        timeoutMillis: Long = AuthErrorFormatter.AUTH_TIMEOUT_MS,
    ) {
        if (!signInInProgress.compareAndSet(false, true)) {
            Log.w(TAG, "Ignoring duplicate sign-in tap while request is already in progress.")
            return
        }

        val availability = checkGoogleAuthAvailability(context)
        if (!availability.isAvailable) {
            signInInProgress.set(false)
            val msg = availability.errorMessage ?: "Google Sign-In is unavailable on this device."
            val info = AuthFailureInfo(message = msg, isRetryable = false, errorCode = "AUTH_UNAVAILABLE")
            onAuthFailureInfo?.invoke(info)
            onAuthError(msg)
            onFinished()
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = availability.clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            var completedCallback = false
            try {
                val activity = context as? Activity
                val result = if (activity != null) {
                    credentialManager.getCredential(activity, request)
                } else {
                    credentialManager.getCredential(context, request)
                }
                val credential = result.credential
                if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                    val authCredential = GoogleAuthProvider.getCredential(googleIdToken, null)
                    kotlinx.coroutines.withTimeout(timeoutMillis) {
                        Firebase.auth.signInWithCredential(authCredential).await()
                    }
                    completedCallback = true
                    onAuthSuccess()
                } else {
                    val info = AuthFailureInfo(
                        message = "Unexpected credential type returned by Google Sign-In.",
                        isRetryable = true,
                        errorCode = "UNEXPECTED_CREDENTIAL"
                    )
                    completedCallback = true
                    onAuthFailureInfo?.invoke(info)
                    onAuthError(info.message)
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
                completedCallback = true
                onAuthCancelled()
            } catch (e: NoCredentialException) {
                Log.w(TAG, "No Google account available: ${e.message}", e)
                val info = AuthFailureInfo(
                    message = if (AuthErrorFormatter.isUrduLocale()) {
                        "اس ڈیوائس پر کوئی گوگل اکاؤنٹ موجود نہیں ہے۔ براہِ کرم سیٹنگز میں اکاؤنٹ شامل کریں۔"
                    } else {
                        "No Google account found on this device. Add a Google account in Settings and try again."
                    },
                    isRetryable = true,
                    errorCode = "NO_CREDENTIAL",
                )
                completedCallback = true
                onAuthFailureInfo?.invoke(info)
                onAuthError(info.message)
            } catch (e: GetCredentialProviderConfigurationException) {
                Log.e(TAG, "Credential provider configuration error", e)
                val info = AuthFailureInfo(
                    message = "Google Sign-In provider is not configured on this device. Update Google Play Services and verify SHA-1/SHA-256 setup.",
                    errorCode = "PROVIDER_CONFIG",
                )
                completedCallback = true
                onAuthFailureInfo?.invoke(info)
                onAuthError(info.message)
            } catch (e: GetCredentialUnsupportedException) {
                Log.e(TAG, "Credential Manager unsupported", e)
                val info = AuthFailureInfo(
                    message = "Google Sign-In is not supported by this Android device.",
                    errorCode = "UNSUPPORTED",
                )
                completedCallback = true
                onAuthFailureInfo?.invoke(info)
                onAuthError(info.message)
            } catch (e: GetCredentialException) {
                Log.e(TAG, "Google credential error: ${e.type}", e)
                val isNet = AuthErrorFormatter.isNetworkThrowable(e)
                val info = if (isNet) {
                    AuthErrorFormatter.format(e)
                } else {
                    AuthFailureInfo(
                        message = e.errorMessage?.toString()?.takeIf { it.isNotBlank() }
                            ?: "Google Sign-In failed (${e.type}). Verify internet connection and try again.",
                        isNetworkError = false,
                        isRetryable = true,
                        errorCode = e.type,
                    )
                }
                completedCallback = true
                onAuthFailureInfo?.invoke(info)
                onAuthError(info.message)
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                Log.e(TAG, "Google Sign-In timed out after ${timeoutMillis}ms", e)
                val info = AuthErrorFormatter.format(e)
                completedCallback = true
                onAuthFailureInfo?.invoke(info)
                onAuthError(info.message)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                val info = AuthErrorFormatter.format(e)
                completedCallback = true
                onAuthFailureInfo?.invoke(info)
                onAuthError(info.message)
            } finally {
                signInInProgress.set(false)
                if (!completedCallback) {
                    onAuthCancelled()
                }
                onFinished()
            }
        }
    }

    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {},
    ) {
        scope.launch {
            withContext(NonCancellable) {
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    Firebase.auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }
}
