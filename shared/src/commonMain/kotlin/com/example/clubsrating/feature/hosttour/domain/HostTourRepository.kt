package com.example.clubsrating.feature.hosttour.domain

/** Remembers per account whether the guided tour for hosts still has to be offered. */
interface HostTourRepository {
    /** True while the signed-in account has neither finished, skipped nor postponed the tour. */
    fun shouldOffer(): Boolean

    /** Finished or skipped: never offered again on its own. */
    fun markCompleted()

    /** Not now: offered again after the next app start. */
    fun postpone()
}
