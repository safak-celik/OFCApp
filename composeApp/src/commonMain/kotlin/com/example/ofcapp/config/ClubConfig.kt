package com.example.ofcapp.config

data class ClubDefinition(val key: String, val eaClubId: String, val platform: String, val displayName: String) {
    val firestoreId: String
        get() = key
}

/**
 * TODO Add hehre further Teams
 */
object ClubCatalog {
    val FC_SCHALKE_24 = ClubDefinition(
        key = "fc_schalke_24",
        eaClubId = "3906625",
        platform = "common-gen5",
        displayName = "FC Schalke 04",
    )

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

    val FC_SAMBA = ClubDefinition(
        key = "fc_samba",
        eaClubId = "124382",
        platform = "common-gen5",
        displayName = "FC Samba",
    )

    val FC_JACKSON4LIFE = ClubDefinition(
        key = "fc_jackson4life",
        eaClubId = "58662",
        platform = "common-gen5",
        displayName = "Fc Jackson4life",
    )

    val FC_KATALONIA = ClubDefinition(
        key = "fc_katalonia",
        eaClubId = "8632",
        platform = "common-gen5",
        displayName = "Fc Katalonia",
    )

    val FC_SAYA = ClubDefinition(
        key = "fc_saya",
        eaClubId = "2646022",
        platform = "common-gen5",
        displayName = "FC Saya",
    )

    val ASC_MALOCHER = ClubDefinition(
        key = "asc_malocher",
        eaClubId = "150438",
        platform = "common-gen5",
        displayName = "ASC Malocher",
    )

    val DANUBE_UNITED = ClubDefinition(
        key = "danube_united",
        eaClubId = "1054852",
        platform = "common-gen5",
        displayName = "Danube United",
    )

    val TIPICO_ELITE = ClubDefinition(
        key = "tipico_elite",
        eaClubId = "2720677",
        platform = "common-gen5",
        displayName = "Tipico Elite",
    )
    val REAL_LEGENDS_XI = ClubDefinition(
        key = "real_legends_xi",
        eaClubId = "6371311",
        platform = "common-gen5",
        displayName = "Real Legends XI",
    )

    val LKS_ELITE = ClubDefinition(
        key = "lks_elite",
        eaClubId = "5644336",
        platform = "common-gen5",
        displayName = "LKS Elite",
    )

    val all: List<ClubDefinition> =
        listOf(
            FC_SCHALKE_24,
            OTIS_PRO_CLUBS,
            SAYA_SQUAD,
            FC_SAMBA,
            FC_JACKSON4LIFE,
            FC_KATALONIA,
            FC_SAYA,
            ASC_MALOCHER,
            DANUBE_UNITED,
            TIPICO_ELITE,
            REAL_LEGENDS_XI,
            LKS_ELITE,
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
