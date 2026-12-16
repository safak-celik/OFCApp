package com.safakcelik.clubsrating.auth

import android.app.Activity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ProviderResult
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException

sealed interface GoogleSignInResult {
    class Success(val credential: ProviderCredential.Google) : GoogleSignInResult {
        override fun toString(): String = "Success([redacted])"
    }

    data object Cancelled : GoogleSignInResult
    data object NoCredential : GoogleSignInResult
    data object InvalidConfiguration : GoogleSignInResult
    data object InvalidCredential : GoogleSignInResult
    data object ProviderFailure : GoogleSignInResult
}

suspend fun requestGoogleCredential(
    activity: Activity,
    webClientId: String,
): GoogleSignInResult {
    if (!webClientId.trim().matches(Regex("^[0-9]+-[A-Za-z0-9_-]+\\.apps\\.googleusercontent\\.com$"))) {
        return GoogleSignInResult.InvalidConfiguration
    }
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(GetSignInWithGoogleOption.Builder(webClientId.trim()).build())
        .build()
    val response = try {
        CredentialManager.create(activity).getCredential(context = activity, request = request)
    } catch (_: GetCredentialCancellationException) {
        return GoogleSignInResult.Cancelled
    } catch (_: NoCredentialException) {
        return GoogleSignInResult.NoCredential
    } catch (_: GetCredentialException) {
        return GoogleSignInResult.ProviderFailure
    }
    val credential = response.credential
    if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        return GoogleSignInResult.InvalidCredential
    }
    val token = try {
        GoogleIdTokenCredential.createFrom(credential.data).idToken
    } catch (_: GoogleIdTokenParsingException) {
        return GoogleSignInResult.InvalidCredential
    }
    if (token.isBlank()) return GoogleSignInResult.InvalidCredential
    return GoogleSignInResult.Success(ProviderCredential.Google(token))
}

fun GoogleSignInResult.toProviderResult(): ProviderResult = when (this) {
    is GoogleSignInResult.Success -> ProviderResult.Success(credential)
    GoogleSignInResult.Cancelled -> ProviderResult.Cancelled
    GoogleSignInResult.NoCredential,
    GoogleSignInResult.InvalidConfiguration,
    GoogleSignInResult.InvalidCredential,
    GoogleSignInResult.ProviderFailure,
    -> ProviderResult.Failure
}
