package com.example.clubsrating.feature.account.data

import com.example.clubsrating.core.auth.firebaseAuthResult
import com.example.clubsrating.core.data.network.FirebaseCallableClient
import com.example.clubsrating.core.data.network.FirebaseCallableException
import com.example.clubsrating.feature.account.domain.AccountDeletionPreview
import com.example.clubsrating.feature.account.domain.AccountDeletionRepository
import com.example.clubsrating.feature.account.domain.ProviderCredential
import com.example.clubsrating.feature.account.domain.ReauthMethod
import com.example.clubsrating.feature.account.domain.RecentSignInRequiredException
import com.example.clubsrating.feature.account.domain.SoleHostTeam
import com.example.clubsrating.feature.account.domain.SoleHostTeamsChangedException
import com.example.clubsrating.feature.account.domain.WrongPasswordException
import com.example.clubsrating.notifications.PersonalPushRegistration
import com.example.clubsrating.notifications.PushNotificationsBridge
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.EmailAuthProvider
import dev.gitlive.firebase.auth.FirebaseAuthInvalidCredentialsException
import dev.gitlive.firebase.auth.FirebaseUser
import dev.gitlive.firebase.auth.auth
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class FirebaseAccountDeletionRepository(private val callable: FirebaseCallableClient) : AccountDeletionRepository {
    private val auth get() = Firebase.auth

    override suspend fun preview(): Result<AccountDeletionPreview> = firebaseAuthResult {
        val result = callable.call("previewAccountDeletion", buildJsonObject { }).jsonObject
        AccountDeletionPreview(
            soleHostTeams = result["soleHostTeams"]?.jsonArray.orEmpty().map { entry ->
                val team = entry.jsonObject
                SoleHostTeam(
                    teamId = team["teamId"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    displayName = team["displayName"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                    memberCount = team["memberCount"]?.jsonPrimitive?.intOrNull ?: 0,
                )
            },
            membershipCount = result["membershipCount"]?.jsonPrimitive?.intOrNull ?: 0,
        )
    }

    override suspend fun reauthMethods(): Result<List<ReauthMethod>> = firebaseAuthResult {
        requireUser().providerData.mapNotNull { info ->
            when (info.providerId) {
                "password" -> ReauthMethod.PASSWORD
                "google.com" -> ReauthMethod.GOOGLE
                "apple.com" -> ReauthMethod.APPLE
                else -> null
            }
        }.distinct()
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> = firebaseAuthResult {
        val user = requireUser()
        val email = checkNotNull(user.email) { "The account has no email address." }
        try {
            user.reauthenticate(EmailAuthProvider.credential(email, password))
        } catch (_: FirebaseAuthInvalidCredentialsException) {
            throw WrongPasswordException()
        }
    }

    override suspend fun reauthenticate(credential: ProviderCredential): Result<Unit> = firebaseAuthResult {
        when (credential) {
            is ProviderCredential.FirebaseWebFlow -> runFirebaseWebFlow(credential.provider.firebaseId, WebFlowMode.REAUTHENTICATE)
            else -> requireUser().reauthenticate(credential.toFirebaseCredential())
        }
    }

    override suspend fun deleteAccount(soleHostTeamIds: List<String>): Result<Unit> = firebaseAuthResult {
        val uid = requireUser().uid
        try {
            callable.call(
                "deleteAccount",
                buildJsonObject { put("deleteTeams", JsonArray(soleHostTeamIds.map(::JsonPrimitive))) },
                forceRefreshToken = true,
            )
        } catch (error: FirebaseCallableException) {
            throw when (error.reason) {
                "recent-sign-in-required" -> RecentSignInRequiredException()
                "last-host" -> SoleHostTeamsChangedException()
                else -> error
            }
        }
        // The server deleted the Firebase user; drop the cached session on this device.
        if (auth.currentUser?.uid == uid) {
            auth.signOut()
            PersonalPushRegistration.renewDeviceId()
            PushNotificationsBridge.clearDeliveredNotifications()
        }
    }

    private fun requireUser(): FirebaseUser {
        val user = checkNotNull(auth.currentUser) { "No personal account is signed in." }
        check(!user.isAnonymous) { "No personal account is signed in." }
        return user
    }
}
