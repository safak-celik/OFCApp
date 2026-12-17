package com.example.clubsrating.feature.guidedtour.data

import com.example.clubsrating.feature.guidedtour.domain.GuidedTour
import com.example.clubsrating.feature.guidedtour.domain.GuidedTourRepository
import com.russhwolf.settings.Settings
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth

class SettingsGuidedTourRepository(private val settings: Settings) : GuidedTourRepository {
    // Only lives as long as the app process, which is what "later" means here.
    private val postponed = mutableSetOf<String>()

    override fun shouldOffer(tour: GuidedTour): Boolean {
        val key = completedKey(tour) ?: return false
        return key !in postponed && !settings.getBoolean(key, false)
    }

    override fun markCompleted(tour: GuidedTour) {
        completedKey(tour)?.let { settings.putBoolean(it, true) }
    }

    override fun postpone(tour: GuidedTour) {
        completedKey(tour)?.let(postponed::add)
    }

    private fun completedKey(tour: GuidedTour): String? {
        val uid = Firebase.auth.currentUser?.takeUnless { it.isAnonymous }?.uid ?: return null
        // Stored on devices: changing a key would offer that tour again to everyone who has seen it.
        val prefix = when (tour) {
            GuidedTour.HOST -> "host_tour_completed_"
            GuidedTour.PLAYER -> "player_tour_completed_"
        }
        return prefix + uid
    }
}
