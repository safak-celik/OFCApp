package com.example.clubsrating.feature.clubstats.data.repository

import com.example.clubsrating.auth.LoginSessionStore
import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.demo.DemoTeam
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription
import com.example.clubsrating.feature.clubstats.domain.policy.MatchSubscriptionPolicy
import com.example.clubsrating.feature.clubstats.domain.repository.FavoriteMatchSubscriptionsRepository
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.DocumentSnapshot
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds
import kotlin.uuid.Uuid

class FirestoreFavoriteMatchSubscriptionsRepository : FavoriteMatchSubscriptionsRepository {
    private val db get() = Firebase.firestore

    override suspend fun load(): Result<List<FavoriteMatchSubscription>> = request { uid ->
        read(document(uid).get())
    }

    override suspend fun setEnabled(
        club: ClubDefinition,
        enabled: Boolean,
    ): Result<List<FavoriteMatchSubscription>> = request { uid ->
        val activationId = Uuid.random().toString()
        // Read and write in one transaction: another device may change the other subscription at the same time.
        db.runTransaction {
            val ref = document(uid)
            val current = read(get(ref))
            val updated = MatchSubscriptionPolicy.withSubscription(current, club, enabled) { activationId }
            if (updated != current) {
                set(
                    ref,
                    mapOf(
                        "clubs" to updated.associate {
                            it.key to mapOf(
                                "clubId" to it.clubId,
                                "platform" to it.platform,
                                "displayName" to it.displayName,
                                "activationId" to it.activationId,
                            )
                        },
                    ),
                )
            }
            updated
        }
    }

    private fun document(uid: String) = db.collection("favorite_match_subscriptions").document(uid)

    private fun read(snapshot: DocumentSnapshot): List<FavoriteMatchSubscription> = if (snapshot.exists) {
        snapshot.get<Map<String, FavoriteMatchSubscription>>("clubs").values.sortedBy { it.key }
    } else {
        emptyList()
    }

    private suspend fun request(block: suspend (uid: String) -> List<FavoriteMatchSubscription>): Result<List<FavoriteMatchSubscription>> = try {
        if (DemoTeam.isSession) {
            Result.success(emptyList())
        } else {
            val user = Firebase.auth.currentUser ?: error("Keine angemeldete Firebase-Session.")
            check(LoginSessionStore.personalSession != null && !user.isAnonymous) { "Bitte melde dich mit deinem Konto an." }
            Result.success(withTimeout(15.seconds) { block(user.uid) })
        }
    } catch (error: TimeoutCancellationException) {
        Result.failure(IllegalStateException("Team-Benachrichtigungen: Der Server hat nicht rechtzeitig geantwortet.", error))
    } catch (error: CancellationException) {
        throw error
    } catch (error: Exception) {
        Result.failure(error)
    }
}
