package com.example.ofcapp.config

data class ClubDefinition(val key: String, val eaClubId: String, val platform: String, val displayName: String) {
    val firestoreId: String
        get() = key
}

/**
 * TODO Add hehre further Teams
 */
object ClubCatalog {
    val OTIS_PRO_CLUBS =
        ClubDefinition(
            key = "otis_pro_clubs",
            eaClubId = "454995",
            platform = "common-gen5",
            displayName = "Otis Pro Club",
        )

    val SAYA_SQUAD = ClubDefinition(
        key = "saya_squad",
        eaClubId = "700226",
        platform = "common-gen5",
        displayName = "SayaSquad",
    )

    val FC_SAYA = ClubDefinition(
        key = "fc_saya",
        eaClubId = "2646022",
        platform = "common-gen5",
        displayName = "FC Saya",
    )

    val FC_JACKSON4LIFE = ClubDefinition(
        key = "fc_jackson4life",
        eaClubId = "58662",
        platform = "common-gen5",
        displayName = "Fc Jackson4life",
    )
    val NOARDINOPARTYFC = ClubDefinition(
        key = "noArdiNoPartyFC",
        eaClubId = "4848683",
        platform = "common-gen5",
        displayName = "NoArdiNoPartyFC",
    )

    private val builtInClubs: List<ClubDefinition> =
        listOf(
            OTIS_PRO_CLUBS,
            SAYA_SQUAD,
            FC_JACKSON4LIFE,
            FC_SAYA,
            NOARDINOPARTYFC,
        ).sortedBy { it.displayName }

    private var runtimeClubs: List<ClubDefinition> = builtInClubs

    val all: List<ClubDefinition>
        get() = runtimeClubs

    val default: ClubDefinition
        get() = findByKey(OTIS_PRO_CLUBS.key) ?: all.first()

    /**
     * Aktualisiert den Laufzeit-Katalog aus Remote Config.
     * Built-in Clubs bleiben als Fallback erhalten; gleiche Keys werden remote ueberschrieben.
     */
    fun applyRemoteClubs(remoteClubs: List<ClubDefinition>) {
        val mergedByKey = linkedMapOf<String, ClubDefinition>()
        builtInClubs.forEach { club -> mergedByKey[club.key.lowercase()] = club }
        remoteClubs.forEach { club -> mergedByKey[club.key.trim().lowercase()] = club }
        runtimeClubs = mergedByKey.values.sortedBy { it.displayName }
    }

    fun resetToBuiltIn() {
        runtimeClubs = builtInClubs
    }

    fun findByKey(clubKey: String?): ClubDefinition? {
        val normalizedKey = clubKey?.trim().orEmpty()
        if (normalizedKey.isEmpty()) return null
        return all.firstOrNull { it.key.equals(normalizedKey, ignoreCase = true) }
    }
}

object ActiveClub {
    private var currentClub: ClubDefinition = ClubCatalog.default

    val current: ClubDefinition
        get() = currentClub

    fun setCurrent(club: ClubDefinition) {
        currentClub = club
    }

    fun setCurrentByKey(clubKey: String): Boolean {
        val targetClub = ClubCatalog.findByKey(clubKey) ?: return false
        currentClub = targetClub
        return true
    }

    fun resetToDefault() {
        currentClub = ClubCatalog.default
    }
}
