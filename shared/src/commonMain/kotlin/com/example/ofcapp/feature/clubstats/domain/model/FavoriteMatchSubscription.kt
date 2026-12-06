package com.example.ofcapp.feature.clubstats.domain.model

import com.example.ofcapp.config.ClubDefinition
import kotlinx.serialization.Serializable

@Serializable
data class FavoriteMatchSubscription(val clubId: String, val platform: String, val displayName: String, val activationId: String) {
    val key: String get() = ClubDefinition.eaSearchKey(platform, clubId)
}
