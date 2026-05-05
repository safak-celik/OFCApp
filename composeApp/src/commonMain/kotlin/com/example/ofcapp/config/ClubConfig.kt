package com.example.ofcapp.config

data class ClubDefinition(
    val key: String,
    val eaClubId: String,
    val platform: String,
    val displayName: String
) {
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
        displayName = "FC Schalke 04"
    )

    val OTIS_PRO_CLUBS = ClubDefinition(
        key = "otis_pro_clubs",
        eaClubId = "454995",
        platform = "common-gen5",
        displayName = "Otis Pro Club"
    )

    val SAYA_SQUAD = ClubDefinition(
        key = "saya_squad",
        eaClubId = "700226",
        platform = "common-gen5",
        displayName = "SayaSquad"
    )

    val all: List<ClubDefinition> = listOf(
        FC_SCHALKE_24,
        OTIS_PRO_CLUBS,
        SAYA_SQUAD,
    )
}

object ActiveClub {
    // Team-Wechsel zentral an einer Stelle; später kann das auch per Remote Config/Login-Auswahl erfolgen.
    private var currentClub: ClubDefinition = ClubCatalog.OTIS_PRO_CLUBS

    val current: ClubDefinition
        get() = currentClub

    fun setCurrentByKey(clubKey: String) {
        val targetClub = ClubCatalog.all.firstOrNull { it.key == clubKey } ?: return
        currentClub = targetClub
    }
}

