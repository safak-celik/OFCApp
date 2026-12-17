package com.example.clubsrating.feature.clubstats.domain.policy

import com.example.clubsrating.config.ClubDefinition
import com.example.clubsrating.feature.clubstats.domain.model.FavoriteMatchSubscription
import com.example.clubsrating.feature.clubstats.domain.repository.RecentClubsRepository

object MatchSubscriptionPolicy {
    /**
     * Returns [current] with the subscription of [club] switched on or off and every other one untouched. A club that
     * is already subscribed keeps its activation id: the collector treats a new id as a new subscription and would
     * skip the matches it finds next.
     */
    fun withSubscription(
        current: List<FavoriteMatchSubscription>,
        club: ClubDefinition,
        enabled: Boolean,
        newActivationId: () -> String,
    ): List<FavoriteMatchSubscription> {
        val key = ClubDefinition.eaSearchKey(club.platform, club.eaClubId)
        if (!enabled) return current.filterNot { it.key == key }
        if (current.any { it.key == key }) return current
        require(
            club.eaClubId.matches(Regex("[0-9]{1,20}")) &&
                club.platform.lowercase() in listOf("common-gen5", "common-gen4", "nx") &&
                club.displayName.isNotBlank() &&
                club.displayName.length <= 120,
        ) { "Ungültige Mannschaft für Team-Benachrichtigungen." }
        check(current.size < RecentClubsRepository.MATCH_NOTIFICATIONS_LIMIT) {
            "Benachrichtigungen sind für maximal zwei Mannschaften möglich."
        }
        return current + FavoriteMatchSubscription(
            clubId = club.eaClubId,
            platform = club.platform.lowercase(),
            displayName = club.displayName,
            activationId = newActivationId(),
        )
    }
}
