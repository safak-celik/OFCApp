package com.example.ofcapp.firebase

import androidx.lifecycle.viewModelScope
import com.example.ofcapp.base.BaseViewModel
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.firestore.firestore
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Clock

class PollViewModel : BaseViewModel<PollViewState, PollEvent>(
    initialState = PollViewState() // Start-Zustand
) {
    private val db = Firebase.firestore
    private val auth = Firebase.auth
    private val pollDoc = db.collection("sessions").document("current_poll")

    private var countdownJob: Job? = null

    init {
        viewModelScope.launch {
            if (auth.currentUser == null) {
                auth.signInAnonymously()
            }
            observePollState()
        }
    }

    // Hier landen alle Events, die aus der UI (Compose) abgefeuert werden
    override fun onEvent(event: PollEvent) {
        when (event) {
            is PollEvent.StartPollAsHost -> startPollAsHost()
            is PollEvent.SubmitRatings -> submitRatings(event.ratings)
        }
    }

    private fun startPollAsHost() {
        viewModelScope.launch {
            try {
                // Wir berechnen das Ende: Jetzt + 3 Minuten
                val durationMs = 3 * 60 * 1000
                val nowMs = Clock.System.now().toEpochMilliseconds()
                val endTimeMs = nowMs + durationMs

                pollDoc.set(mapOf(
                    "isActive" to true,
                    "endTime" to endTimeMs
                ))

                println("Umfrage erfolgreich gestartet bis: $endTimeMs")
            } catch (e: Exception) {
                // Wichtig: Hier kannst du sehen, ob es an den Rechten liegt
                println("Fehler beim Starten der Umfrage: ${e.message}")
            }
        }
    }

    private fun submitRatings(ratingsMap: Map<String, Int>) {
        viewModelScope.launch {
            if (ratingsMap.isEmpty()) {
                println("Keine Bewertung zum Speichern vorhanden.")
                return@launch
            }

            val userId = ensureUserId()
            if (userId.isNullOrBlank()) {
                println("Bewertung konnte nicht gespeichert werden: kein eingeloggter User.")
                return@launch
            }

            try {
                val ratingDoc = pollDoc.collection("user_ratings").document(userId)
                ratingDoc.set(mapOf("ratings" to ratingsMap))

                // MVI-Way: State updaten!
                updateState { copy(hasUserVoted = true) }
            } catch (e: Exception) {
                println("Fehler beim Speichern der Bewertung für UID $userId: ${e.message}")
            }
        }
    }

    private suspend fun ensureUserId(): String? {
        auth.currentUser?.uid?.let { return it }

        return try {
            auth.signInAnonymously()
            auth.currentUser?.uid
        } catch (e: Exception) {
            println("Anonyme Anmeldung fehlgeschlagen: ${e.message}")
            null
        }
    }

    private fun observePollState() {
        viewModelScope.launch {
            pollDoc.snapshots.collect { snapshot ->
                if (snapshot.exists) {
                    val isActive = snapshot.get<Boolean>("isActive")
                    val endTimeMs = snapshot.get<Long>("endTime")

                    // MVI-Way: State updaten!
                    updateState { copy(isVotingActive = isActive) }

                    if (isActive) {
                        startLocalCountdown(endTimeMs)
                    } else {
                        updateState { copy(timeLeftSeconds = 0) }
                        countdownJob?.cancel()
                    }
                }
            }
        }
    }

    private fun startLocalCountdown(endTimeMs: Long) {
        countdownJob?.cancel()

        countdownJob = viewModelScope.launch {
            while (true) {
                val nowMs = Clock.System.now().toEpochMilliseconds()
                val remainingMs = endTimeMs - nowMs

                if (remainingMs > 0) {
                    // MVI-Way: Timer im State aktualisieren
                    updateState { copy(timeLeftSeconds = (remainingMs / 1000).toInt()) }
                    delay(1000)
                } else {
                    updateState { copy(timeLeftSeconds = 0) }
                    pollDoc.updateFields { "isActive" to false }
                    break
                }
            }
        }
    }
}