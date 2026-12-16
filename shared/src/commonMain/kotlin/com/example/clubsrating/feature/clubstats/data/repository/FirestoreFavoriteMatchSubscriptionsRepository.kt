package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.demo.DemoTeam
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription
import com.example.clubsrating.feature.clubstats.domain.repository.FavoriteMatchSubscriptionsRepository
import com.example.clubsrating.feature.clubstats.domain.repository.RecentClubsRepository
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
            check(LoginSessionStore.personalSession != null && !originalUser.isAnonymous) { "Bitte melde dich mit deinem Konto an." }
            withTimeout(15_000.milliseconds) {
                run {
                    mutex.withLock {
                        if (DemoTeam.isSession) return@withLock
                        val user = Firebase.auth.currentUser ?: error("Keine angemeldete Firebase-Session.")
                        check(user.uid == originalUser.uid) { "Die Firebase-Sitzung hat sich geändert." }
                        val uid = user.uid
                        val subscriptions = recentClubsRepository.loadMatchSubscriptions().getOrThrow()
                        if (lastSyncedUserId == uid && lastSyncedSubscriptions == subscriptions) return@withLock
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
