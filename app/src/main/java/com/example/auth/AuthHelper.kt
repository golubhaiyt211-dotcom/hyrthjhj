package com.example.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthMissingActivityForRecaptchaException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

private const val AUTH_TAG = "ReelPulseAuth"

/** Stores optional name & @handle chosen during phone sign-up until Firestore initialization runs. */
object PendingPhoneSignup {
    @Volatile
    var displayName: String? = null
    @Volatile
    var handle: String? = null

    fun set(name: String, rawHandle: String) {
        displayName = name.trim().take(60).ifBlank { null }
        handle = rawHandle.trim().take(40).ifBlank { null }
    }

    fun consume(): Pair<String?, String?> {
        val pair = displayName to handle
        displayName = null
        handle = null
        return pair
    }
}

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun normalizeE164Phone(countryCodeRaw: String, numberRaw: String): String? {
    val ccDigits = countryCodeRaw.filter { it.isDigit() }
    val numDigits = numberRaw.filter { it.isDigit() }
    if (ccDigits.isEmpty() || ccDigits.length > 4) return null
    if (numDigits.length < 7 || numDigits.length > 12) return null
    val full = "+$ccDigits$numDigits"
    return if (full.length in 9..16) full else null
}

private fun formatPhoneAuthError(exception: Exception): String {
    return when {
        exception is FirebaseAuthMissingActivityForRecaptchaException ->
            "Unable to open phone verification screen. Please try again."
        exception is FirebaseTooManyRequestsException ->
            "Too many OTP attempts from this device. Please wait a minute and try again."
        exception is FirebaseNetworkException ->
            "Network error. Check your internet connection and try again."
        exception is FirebaseAuthInvalidCredentialsException -> {
            when (exception.errorCode) {
                "ERROR_INVALID_VERIFICATION_CODE" -> "Incorrect OTP code. Please check the 6-digit SMS and try again."
                "ERROR_SESSION_EXPIRED" -> "OTP expired. Tap Resend OTP for a new code."
                else -> "Invalid phone number or verification code. Use country code (e.g. +919876543210)."
            }
        }
        exception is FirebaseAuthException -> {
            when (exception.errorCode) {
                "ERROR_OPERATION_NOT_ALLOWED" ->
                    "Phone Sign-In isn't enabled yet in Firebase Console. Enable Authentication → Sign-in method → Phone, or use Continue with Google below."
                "ERROR_QUOTA_EXCEEDED" ->
                    "SMS quota exceeded for today. Try again later or use Continue with Google."
                "ERROR_INVALID_PHONE_NUMBER" ->
                    "Please enter a valid phone number with country code."
                "ERROR_SESSION_EXPIRED" ->
                    "OTP expired. Tap Resend OTP to request a new code."
                "ERROR_TOO_MANY_REQUESTS" ->
                    "Too many requests. Please wait a few moments and try again."
                else -> exception.localizedMessage ?: "Phone verification failed. Please try again."
            }
        }
        else -> exception.localizedMessage ?: "Phone verification failed. Please try again."
    }
}

fun sendPhoneOtp(
    context: Context,
    phoneNumberE164: String,
    scope: CoroutineScope,
    resendToken: PhoneAuthProvider.ForceResendingToken? = null,
    onCodeSent: (verificationId: String, token: PhoneAuthProvider.ForceResendingToken) -> Unit,
    onAutoSignedIn: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError("Unable to start phone verification without an Activity context.")
        return
    }

    val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
        override fun onVerificationCompleted(credential: PhoneAuthCredential) {
            scope.launch {
                completePhoneCredentialSignIn(credential, onAutoSignedIn, onError)
            }
        }

        override fun onVerificationFailed(e: FirebaseException) {
            Log.w(AUTH_TAG, "Phone verification failed: ${e.message}", e)
            onError(formatPhoneAuthError(e))
        }

        override fun onCodeSent(
            verificationId: String,
            token: PhoneAuthProvider.ForceResendingToken
        ) {
            onCodeSent(verificationId, token)
        }
    }

    try {
        val builder = PhoneAuthOptions.newBuilder(Firebase.auth)
            .setPhoneNumber(phoneNumberE164)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
        if (resendToken != null) {
            builder.setForceResendingToken(resendToken)
        }
        PhoneAuthProvider.verifyPhoneNumber(builder.build())
    } catch (e: Exception) {
        Log.e(AUTH_TAG, "Failed to invoke verifyPhoneNumber", e)
        onError(formatPhoneAuthError(e))
    }
}

fun verifyPhoneOtp(
    verificationId: String,
    smsCode: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val cleanCode = smsCode.filter { it.isDigit() }
    if (cleanCode.length != 6) {
        onError("Please enter the 6-digit OTP code.")
        return
    }
    scope.launch {
        try {
            val credential = PhoneAuthProvider.getCredential(verificationId, cleanCode)
            completePhoneCredentialSignIn(credential, onAuthSuccess, onError)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(AUTH_TAG, "OTP verification failed", e)
            onError(formatPhoneAuthError(e))
        }
    }
}

private suspend fun completePhoneCredentialSignIn(
    credential: PhoneAuthCredential,
    onAuthSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    try {
        val result = Firebase.auth.signInWithCredential(credential).await()
        val chosenName = PendingPhoneSignup.displayName
        val user = result.user
        if (user != null && !chosenName.isNullOrBlank() && user.displayName.isNullOrBlank()) {
            try {
                user.updateProfile(
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(chosenName)
                        .build()
                ).await()
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Optional profile name update skipped: ${e.message}")
            }
        }
        onAuthSuccess()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(AUTH_TAG, "signInWithCredential (phone) failed", e)
        onError(formatPhoneAuthError(e))
    }
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    onAuthCancelled: () -> Unit
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()

    scope.launch {
        try {
            val credential = credentialManager.getCredential(activity, request).credential
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type received.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(AUTH_TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign-in failed. Please try again.")
        }
    }
}

fun performSignOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    PendingPhoneSignup.consume()
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(AUTH_TAG, "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}
