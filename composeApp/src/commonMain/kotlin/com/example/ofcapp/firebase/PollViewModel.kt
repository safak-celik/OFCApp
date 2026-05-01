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
                val endTimeMs = Clock.System.now().toEpochMilliseconds() + (3 * 60 * 1000)
                pollDoc.set(mapOf(
                    "isActive" to true,
                    "endTime" to endTimeMs
                ))
            } catch (e: Exception) {
                println("Fehler beim Starten der Umfrage: ${e.message}")
            }
        }
    }

    private fun submitRatings(ratingsMap: Map<String, Int>) {
        val userId = auth.currentUser?.uid ?: return

        viewModelScope.launch {
            try {
                val ratingDoc = pollDoc.collection("user_ratings").document(userId)
                ratingDoc.set(mapOf("ratings" to ratingsMap))

                // MVI-Way: State updaten!
                updateState { copy(hasUserVoted = true) }
            } catch (e: Exception) {
                println("Fehler beim Speichern der Bewertung: ${e.message}")
            }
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
                    pollDoc.update("isActive" to false)
                    break
                }
            }
        }
    }
}