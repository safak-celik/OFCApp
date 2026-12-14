package com.example.ofcapp.feature.clubstats.data.repository

import com.example.ofcapp.core.auth.withLegacyFirebaseGate
import com.example.ofcapp.demo.DemoTeam
import com.example.ofcapp.feature.clubstats.domain.model.FavoriteMatchSubscription
import com.example.ofcapp.feature.clubstats.domain.repository.FavoriteMatchSubscriptionsRepository
import com.example.ofcapp.feature.clubstats.domain.repository.RecentClubsRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds

class FirestoreFavoriteMatchSubscriptionsRepository(private val recentClubsRepository: RecentClubsRepository) :
    FavoriteMatchSubscriptionsRepository {
    private val mutex = Mutex()
    private var lastSyncedUserId: String? = null
    private var lastSyncedSubscriptions: List<FavoriteMatchSubscription>? = null

    override suspend fun synchronize(): Result<Unit> {
        try {
            if (DemoTeam.isSession) return Result.success(Unit)
            val originalUser = Firebase.auth.currentUser ?: error("Keine angemeldete Firebase-Session.")
            check(originalUser.isAnonymous) { "Ein persönliches Konto kann nicht für alte Team-Benachrichtigungen verwendet werden." }
            withTimeout(15_000.milliseconds) {
                withLegacyFirebaseGate {
                    mutex.withLock {
                        if (DemoTeam.isSession) return@withLock
                        val user = Firebase.auth.currentUser ?: error("Keine angemeldete Firebase-Session.")
                        check(user.isAnonymous && user.uid == originalUser.uid) { "Die Firebase-Sitzung hat sich geändert." }
                        val uid = user.uid
                        val subscriptions = recentClubsRepository.loadMatchSubscriptions().getOrThrow()
                        if (lastSyncedUserId == uid && lastSyncedSubscriptions == subscriptions) return@withLock
                        check(Firebase.firestore.collection("app_sessions").document(uid).get().exists) {
                            "Bitte anmelden, um Team-Benachrichtigungen zu synchronisieren."
                        }
                        Firebase.firestore.collection("favorite_match_subscriptions").document(uid).set(
                            mapOf(
                                "clubs" to subscriptions.associate {
                                    it.key to mapOf(
                                        "clubId" to it.clubId,
                                        "platform" to it.platform,
                                        "displayName" to it.displayName,
                                        "activationId" to it.activationId,
                                    )
                                },
                            ),
                        )
                        lastSyncedUserId = uid
                        lastSyncedSubscriptions = subscriptions
                    }
                }
            }
            return Result.success(Unit)
        } catch (error: TimeoutCancellationException) {
            return Result.failure(
                IllegalStateException(
                    "Team-Benachrichtigungen konnten nicht synchronisiert werden. Bitte erneut versuchen.",
                    error,
                ),
            )
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            return Result.failure(error)
        }
    }
}
