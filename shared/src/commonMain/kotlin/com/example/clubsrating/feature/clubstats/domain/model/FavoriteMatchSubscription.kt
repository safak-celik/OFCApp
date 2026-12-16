package com.example.clubsrating.feature.clubstats.domain.model

import com.example.clubsrating.config.ClubDefinition
import kotlinx.serialization.Serializable

@Serializable
data class FavoriteMatchSubscription(val clubId: String, val platform: String, val displayName: String, val activationId: String) {
    val key: String get() = ClubDefinition.eaSearchKey(platform, clubId)
}
