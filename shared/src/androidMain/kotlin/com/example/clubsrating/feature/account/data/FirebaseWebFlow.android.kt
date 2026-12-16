package com.example.clubsrating.feature.account.data

import android.app.Activity
import com.example.clubsrating.feature.account.domain.ProviderFlowCancelledException
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.OAuthProvider
import kotlinx.coroutines.suspendCancellableCoroutine
import java.lang.ref.WeakReference
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** The activity that hosts Firebase web flows; attached and detached by `MainActivity`. */
object FirebaseWebFlowActivity {
    private var current: WeakReference<Activity>? = null

    fun attach(activity: Activity) {
        current = WeakReference(activity)
    }

    fun detach(activity: Activity) {
        if (current?.get() === activity) current = null
    }

    internal fun require(): Activity = checkNotNull(current?.get()?.takeUnless { it.isFinishing }) {
        "No activity is available for the provider flow."
    }
}

internal actual suspend fun runFirebaseWebFlow(
    providerId: String,
    mode: WebFlowMode,
) {
    val activity = FirebaseWebFlowActivity.require()
    val provider = OAuthProvider.newBuilder(providerId).setScopes(listOf("email")).build()
    val auth = FirebaseAuth.getInstance()
    val task = when (mode) {
        WebFlowMode.SIGN_IN -> auth.startActivityForSignInWithProvider(activity, provider)
        WebFlowMode.LINK -> checkNotNull(auth.currentUser) { "No personal account is signed in." }
            .startActivityForLinkWithProvider(activity, provider)
        WebFlowMode.REAUTHENTICATE -> checkNotNull(auth.currentUser) { "No personal account is signed in." }
            .startActivityForReauthenticateWithProvider(activity, provider)
    }
    try {
        task.awaitResult()
    } catch (error: FirebaseAuthException) {
        if (error.errorCode == "ERROR_WEB_CONTEXT_CANCELED") throw ProviderFlowCancelledException()
        throw error
    }
}

private suspend fun Task<AuthResult>.awaitResult(): AuthResult = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { continuation.resume(it) }
    addOnFailureListener { continuation.resumeWithException(it) }
    addOnCanceledListener { continuation.cancel() }
}
