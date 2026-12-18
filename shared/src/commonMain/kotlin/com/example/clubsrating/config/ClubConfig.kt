package com.example.clubsrating.config

data class ClubDefinition(val key: String, val eaClubId: String, val platform: String, val displayName: String) {
    val firestoreId: String
        get() = key

    companion object {
        fun eaSearchKey(
            platform: String,
            eaClubId: String,
        ): String {
            val normalizedPlatform = platform.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
            val normalizedClubId = eaClubId.trim().lowercase().replace(Regex("[^a-z0-9_-]"), "_")
            return "ea_${normalizedPlatform}_$normalizedClubId"
        }
    }
}

object ClubCatalog {
    private val builtInClubs: List<ClubDefinition> = emptyList()
    private val fallbackClub =
        ClubDefinition(
            key = "remote_config_pending",
            eaClubId = "",
            platform = "common-gen5",
            displayName = "Club wird geladen",
        )

    private var runtimeClubs: List<ClubDefinition> = builtInClubs

    val all: List<ClubDefinition>
        get() = runtimeClubs

    val default: ClubDefinition
        get() = all.firstOrNull() ?: fallbackClub
}

object ActiveClub {
    private var currentClub: ClubDefinition = ClubCatalog.default

    internal var revision: Long = 0
        private set

    val current: ClubDefinition
        get() = currentClub

    fun setCurrent(club: ClubDefinition) {
        if (currentClub != club) revision++
        currentClub = club
    }

    fun resetToDefault() {
        setCurrent(ClubCatalog.default)
    }
}
