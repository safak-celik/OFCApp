package com.example.clubsrating.feature.guidedtour.domain

/** Remembers per account and tour whether it still has to be offered. */
interface GuidedTourRepository {
    /** True while the signed-in account has neither finished, skipped nor postponed the [tour]. */
    fun shouldOffer(tour: GuidedTour): Boolean

    /** Finished or skipped: never offered again on its own. */
    fun markCompleted(tour: GuidedTour)

    /** Not now: offered again after the next app start. */
    fun postpone(tour: GuidedTour)
}
