package com.example.clubsrating.config

import com.example.clubsrating.demo.DemoTeam
import com.example.clubsrating.domain.model.config.DomainClubDefinition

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
    private var remoteClubs: List<ClubDefinition> = emptyList()

    val all: List<ClubDefinition>
        get() = withDemoClub(runtimeClubs)

    val registeredClubs: List<ClubDefinition>
        get() = withDemoClub(remoteClubs)

    private fun withDemoClub(clubs: List<ClubDefinition>): List<ClubDefinition> = if (DemoTeam.enabled) {
        (clubs.filterNot { it.key.equals(DemoTeam.club.key, ignoreCase = true) } + DemoTeam.club).sortedBy { it.displayName }
    } else {
        clubs
    }

    val default: ClubDefinition
        get() = all.firstOrNull() ?: fallbackClub

    /**
     * Aktualisiert den Laufzeit-Katalog aus Remote Config.
     * Built-in Clubs bleiben als Fallback erhalten; gleiche Keys werden remote ueberschrieben.
     */
    fun applyRemoteClubs(remoteClubs: List<ClubDefinition>) {
        val mergedByKey = linkedMapOf<String, ClubDefinition>()
        builtInClubs.forEach { club -> mergedByKey[club.key.lowercase()] = club }
        remoteClubs.forEach { club -> mergedByKey[club.key.trim().lowercase()] = club }
        this.remoteClubs = remoteClubs
        runtimeClubs = mergedByKey.values.sortedBy { it.displayName }
    }

    fun applyRemoteDomainClubs(remoteClubs: List<DomainClubDefinition>) {
        applyRemoteClubs(
            remoteClubs.map { club ->
                ClubDefinition(
                    key = club.key,
                    eaClubId = club.eaClubId,
                    platform = club.platform,
                    displayName = club.displayName,
                )
            },
        )
    }

    fun registerEaSearchResults(eaClubs: List<ClubDefinition>): List<ClubDefinition> {
        if (eaClubs.isEmpty()) return emptyList()

        val mergedByKey = linkedMapOf<String, ClubDefinition>()
        runtimeClubs.forEach { club -> mergedByKey[club.key.trim().lowercase()] = club }

        val registeredClubs =
            eaClubs.map { eaClub ->
                val existingClub =
                    runtimeClubs.firstOrNull { club ->
                        club.eaClubId == eaClub.eaClubId &&
                            club.platform.equals(eaClub.platform, ignoreCase = true)
                    }

                val clubToRegister = existingClub ?: eaClub
                mergedByKey[clubToRegister.key.trim().lowercase()] = clubToRegister
                clubToRegister
            }

        runtimeClubs = mergedByKey.values.sortedBy { it.displayName }
        return registeredClubs
    }

    fun findByKey(clubKey: String?): ClubDefinition? {
        val normalizedKey = clubKey?.trim().orEmpty()
        if (normalizedKey.isEmpty()) return null
        return all.firstOrNull { it.key.equals(normalizedKey, ignoreCase = true) }
    }

    fun isRegisteredClub(club: ClubDefinition): Boolean = DemoTeam.isClub(club.key) ||
        remoteClubs.any { registeredClub ->
            registeredClub.key.equals(club.key, ignoreCase = true) ||
                (
                    registeredClub.eaClubId == club.eaClubId &&
                        registeredClub.platform.equals(club.platform, ignoreCase = true)
                    )
        }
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

    fun setCurrentByKey(clubKey: String): Boolean {
        val targetClub = ClubCatalog.findByKey(clubKey) ?: return false
        setCurrent(targetClub)
        return true
    }

    fun resetToDefault() {
        setCurrent(ClubCatalog.default)
    }
}
