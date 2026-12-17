package com.example.clubsrating.feature.hosttour.data

import com.example.clubsrating.feature.hosttour.domain.HostTourRepository
import com.russhwolf.settings.Settings
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth

class SettingsHostTourRepository(private val settings: Settings) : HostTourRepository {
    // Only lives as long as the app process, which is what "later" means here.
    private val postponedAccounts = mutableSetOf<String>()

    override fun shouldOffer(): Boolean {
        val uid = accountId() ?: return false
        return uid !in postponedAccounts && !settings.getBoolean(key(uid), false)
    }

    override fun markCompleted() {
        accountId()?.let { settings.putBoolean(key(it), true) }
    }

    override fun postpone() {
        accountId()?.let(postponedAccounts::add)
    }

    private fun accountId(): String? = Firebase.auth.currentUser?.takeUnless { it.isAnonymous }?.uid

    private fun key(uid: String) = "host_tour_completed_$uid"
}
