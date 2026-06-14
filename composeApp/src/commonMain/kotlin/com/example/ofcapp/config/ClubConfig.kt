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

    val CLUB_BANGERZ_73 = ClubDefinition(
        key = "club_bangerz_73",
        eaClubId = "703774",
        platform = "common-gen5",
        displayName = "Club Bangerz 73",
    )

    val all: List<ClubDefinition> =
        listOf(
            OTIS_PRO_CLUBS,
            SAYA_SQUAD,
            FC_JACKSON4LIFE,
            FC_SAYA,
            NOARDINOPARTYFC,
            CLUB_BANGERZ_73
        ).sortedBy { it.displayName }

    val default: ClubDefinition = OTIS_PRO_CLUBS

    fun findByKey(clubKey: String?): ClubDefinition? {
        val normalizedKey = clubKey?.trim().orEmpty()
        if (normalizedKey.isEmpty()) return null
        return all.firstOrNull { it.key == normalizedKey }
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
